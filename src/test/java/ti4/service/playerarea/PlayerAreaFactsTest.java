package ti4.service.playerarea;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import net.dv8tion.jda.api.components.ActionComponent;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.tree.MessageComponentTree;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.model.Mapper;
import ti4.service.playerarea.PlayerAreaFacts.Category;
import ti4.service.playerarea.PlayerAreaFacts.Item;
import ti4.service.playerarea.PlayerAreaFacts.State;
import ti4.service.playerarea.PlayerAreaPanel.View;
import ti4.testUtils.BaseTi4Test;

class PlayerAreaFactsTest extends BaseTi4Test {

    @Test
    void russianAreaKeepsThePlanetIdAndLocalizesTheSummary() {
        Game game = new Game();
        game.newGameSetup();
        game.setLanguage("ru");
        game.setFowMode(true);
        Player player = game.addPlayer("user1", "User 1");
        player.setFaction("sol");
        player.setColor("red");
        player.getPlanets().add("jord");
        PlayerAreaFacts facts = PlayerAreaFacts.of(game, player, PlayerAreaFacts.NOTHING_HIDDEN);
        Item planet = facts.in(Category.PLANETS).getFirst();
        assertThat(PlayerAreaText.itemName(game, planet)).isEqualTo("Земра");
        assertThat(PlayerAreaPanel.optionValue(planet)).isEqualTo("PLANET:jord");
        assertThat(PlayerAreaText.summary(game, facts.header()))
                .contains("Жетоны приказов", "Товары", "Секретные цели")
                .doesNotContain("Command tokens");
        assertThat(PlayerStatsPanel.openButton(game).orElseThrow().getLabel()).isEqualTo("Статистика игрока");
    }

    @Test
    void itemsCarryTheirStateAndSortReadyFirst() {
        Game game = new Game();
        game.newGameSetup();
        Player player = game.addPlayer("user0", "User 0");
        player.setFaction("jolnar");
        player.setColor("blue");
        // list access avoids the lore/exhaust side effects of addPlanet/exhaustPlanet
        player.getTechs().addAll(List.of("gd", "amd"));
        player.getExhaustedTechs().add("gd");
        player.getPlanets().addAll(List.of("jord", "mr"));
        player.getExhaustedPlanets().add("jord");
        player.addLeader(new Leader("jolnarhero", "hero", 0, false, true, false));
        player.addLeader(new Leader("jolnaragent", "agent", 0, true, false, false));
        player.addLeader(new Leader("jolnarcommander", "commander", 0, false, false, true));

        player.getSecretsScored().put("dyp", 4);

        PlayerAreaFacts facts = PlayerAreaFacts.of(game, player, PlayerAreaFacts.NOTHING_HIDDEN);

        assertThat(facts.in(Category.TECH))
                .extracting(Item::id, Item::state)
                .containsExactly(tuple("amd", State.READY), tuple("gd", State.EXHAUSTED));
        assertThat(facts.in(Category.PLANETS)).extracting(Item::id).containsExactly("mr", "jord");
        assertThat(facts.in(Category.LEADERS))
                .extracting(Item::state)
                .containsExactly(State.EXHAUSTED, State.ACTIVE, State.LOCKED);
        assertThat(facts.in(Category.SECRETS))
                .extracting(Item::id, Item::amount)
                .containsExactly(tuple("dyp", 4));
        assertThat(facts.header().victoryGoal()).isEqualTo(game.getVp());
    }

    @Test
    void factionTechsNotYetResearchedAreListedAfterTheOwnedOnes() {
        Game game = new Game();
        game.newGameSetup();
        Player player = game.addPlayer("user0", "User 0");
        player.setFaction("jolnar");
        player.setColor("blue");
        List.of("scc", "ers", "ac2").forEach(player::addFactionTech);
        player.getTechs().add("scc");

        List<Item> techs =
                PlayerAreaFacts.of(game, player, PlayerAreaFacts.NOTHING_HIDDEN).in(Category.TECH);

        // like the classic area: researched ones stay normal techs, unit upgrades are left out
        assertThat(techs)
                .extracting(Item::kind, Item::id, Item::state)
                .containsExactly(
                        tuple(PlayerAreaFacts.Kind.TECH, "scc", State.READY),
                        tuple(PlayerAreaFacts.Kind.FACTION_TECH_NOT_RESEARCHED, "ers", State.LOCKED));
        assertThat(PlayerAreaText.stateLabel(techs.getLast())).isEqualTo("Not researched");
        assertThat(PlayerAreaText.line(game, techs.getLast())).contains("(not researched)");
    }

    @Test
    void extrasGroupDebtPerPoolAndSkipEmptyOnes() {
        Game game = new Game();
        game.newGameSetup();
        Player player = game.addPlayer("user0", "User 0");
        player.setFaction("sol");
        player.setColor("blue");
        player.addDebtTokens("red", 2);
        player.addDebtTokens("yellow", 1, "Vault");
        player.addDebtTokens("green", 1, "Empty");
        player.removeDebtTokens("green", 1, "Empty");

        List<PlayerAreaExtras.Extra> extras = PlayerAreaExtras.of(game, player, false);

        assertThat(extras).extracting(PlayerAreaExtras.Extra::caption).containsExactly("Debt", "Debt · Vault");
        assertThat(extras.getFirst().parts())
                .extracting(PlayerAreaExtras.Part::value)
                .containsExactly("2");
        assertThat(PlayerAreaText.extras(extras)).contains("**Debt:**", "**Debt · Vault:**", "**2**");
        assertThat(PlayerAreaText.extras(List.of())).contains("Nothing here yet");
    }

    @Test
    void planetDetailsPurgedTechsAndPlotTargetsFollowTheClassicArea() {
        Game game = new Game();
        game.newGameSetup();
        game.setTile(new Tile("01", "101"));
        game.setTile(new Tile("65", "102"));
        Player sol = game.addPlayer("user0", "User 0");
        sol.setFaction("sol");
        sol.setColor("blue");
        Player hacan = game.addPlayer("user1", "User 1");
        hacan.setFaction("hacan");
        hacan.setColor("yellow");
        sol.getPlanets().addAll(List.of("jord", "primor"));
        hacan.getPlanets().add("jord");
        sol.exhaustPlanetAbility("primor");
        sol.getTechs().add("gd");
        sol.purgeTech("gd");

        PlayerAreaFacts facts = PlayerAreaFacts.of(game, sol, PlayerAreaFacts.NOTHING_HIDDEN);

        assertThat(facts.planet("jord").homeFaction()).isEqualTo("sol");
        assertThat(facts.planet("jord").coexistFaction()).isEqualTo("hacan");
        assertThat(facts.planet("primor").markers()).contains(PlanetDetails.Marker.LEGENDARY_EXHAUSTED);
        // a planet held by another player too shows as spent, as in the classic planet card
        assertThat(facts.in(Category.PLANETS))
                .filteredOn(planet -> "jord".equals(planet.id()))
                .extracting(Item::state)
                .containsExactly(State.EXHAUSTED);
        assertThat(facts.in(Category.TECH))
                .filteredOn(tech -> "gd".equals(tech.id()))
                .extracting(Item::state)
                .containsExactly(State.PURGED);
        // a hidden sharer never names its faction
        assertThat(PlayerAreaFacts.of(game, sol, owner -> true).planet("jord").coexistFaction())
                .isNull();

        sol.addAbility("plotsplots");
        sol.setPlotCard("plot_a", 1);
        sol.getPlotCardsFactionsRaw().put("plot_a", new ArrayList<>(List.of("hacan")));
        // like the classic plot cards in a private fog view: targets become grey tokens
        assertThat(PlayerAreaExtras.of(game, sol, true)
                        .getFirst()
                        .parts()
                        .getFirst()
                        .icons())
                .containsExactly(new PlayerAreaExtras.ColorToken("gray"));
        assertThat(PlayerAreaExtras.of(game, sol, false)
                        .getFirst()
                        .parts()
                        .getFirst()
                        .icons())
                .containsExactly(new PlayerAreaExtras.ColorToken("yellow"));
    }

    @Test
    void stasisExtrasShowOnlyWhenSomethingIsWaiting() {
        Game game = new Game();
        game.newGameSetup();
        Player player = game.addPlayer("user0", "User 0");
        player.setFaction("arborec");
        player.setColor("green");
        player.getTechs().add("inf2");

        // the classic Gen Synthesis card shows even at 0; the new look leaves it out until infantry wait
        assertThat(PlayerAreaExtras.of(game, player, false)).isEmpty();

        player.setStasisInfantry(3);
        player.setStasisFighters(2);
        assertThat(PlayerAreaExtras.of(game, player, false))
                .extracting(
                        extra -> extra.caption(),
                        extra -> extra.parts().getFirst().value())
                .containsExactly(tuple("Gen synthesis", "3 to revive"), tuple("Corsairs' Cove", "2 in stasis"));
    }

    @Test
    void pagesRespectItemAndCharacterLimits() {
        assertThat(PlayerAreaPanel.paginate(Collections.nCopies(30, "x"), entry -> 10, 25, 2200))
                .extracting(List::size)
                .containsExactly(25, 5);
        assertThat(PlayerAreaPanel.paginate(Collections.nCopies(5, "x"), entry -> 1000, 25, 2200))
                .extracting(List::size)
                .containsExactly(2, 2, 1);
        // an empty category still gets one (empty) page so the panel can say so
        assertThat(PlayerAreaPanel.paginate(List.<String>of(), entry -> 1, 25, 2200))
                .containsExactly(List.of());
    }

    @Test
    void statsPanelViewRoundTripsAndEverySectionHasText() {
        PlayerStatsPanel.View view =
                new PlayerStatsPanel.View("light_blue", PlayerStatsPanel.Section.LEADERS_AND_CARDS);
        assertThat(PlayerStatsPanel.View.decode(view.encode())).contains(view);
        assertThat(PlayerStatsPanel.View.decode("NOPE_blue")).isEmpty();
        // the id stays well inside Discord's 100-character custom_id limit
        assertThat(PlayerStatsPanel.VIEW_PREFIX + view.encode()).hasSizeLessThan(100);

        Game game = new Game();
        game.newGameSetup();
        Player player = game.addPlayer("user0", "User 0");
        player.setFaction("sol");
        player.setColor("blue");
        player.getTechs().add("amd");
        PlayerAreaFacts facts = PlayerAreaFacts.of(game, player, PlayerAreaFacts.NOTHING_HIDDEN);
        for (PlayerStatsPanel.Section section : PlayerStatsPanel.Section.values()) {
            assertThat(PlayerStatsPanel.sectionText(game, player, facts, section))
                    .isNotBlank();
        }
    }

    @Test
    void panelsNeverRepeatACustomId() {
        // Discord rejects a whole message when two components share a custom_id, so the panel silently never shows
        Game game = new Game();
        game.newGameSetup();
        Player sol = game.addPlayer("user0", "User 0");
        sol.setFaction("sol");
        sol.setColor("blue");
        sol.getPlanets().add("jord");
        Player hacan = game.addPlayer("user1", "User 1");
        hacan.setFaction("hacan");
        hacan.setColor("yellow");
        List<Player> seats = List.of(sol, hacan);
        for (PlayerStatsPanel.Section section : PlayerStatsPanel.Section.values()) {
            assertUniqueIds(PlayerStatsPanel.components(
                    game, seats, sol, new PlayerStatsPanel.View("blue", section), PlayerAreaFacts.NOTHING_HIDDEN));
        }
        sol.getTechs().addAll(Mapper.getTechs().keySet().stream().limit(60).toList());
        for (int page = 0; page < 3; page++) {
            assertUniqueIds(PlayerAreaPanel.components(
                    game, seats, sol, new View("blue", Category.TECH, page), PlayerAreaFacts.NOTHING_HIDDEN));
        }
    }

    @Test
    void notesFromHiddenOwnersNeverNameTheirFaction() {
        Game game = new Game();
        game.newGameSetup();
        Player sol = game.addPlayer("user0", "User 0");
        sol.setFaction("sol");
        sol.setColor("blue");
        Player hacan = game.addPlayer("user1", "User 1");
        hacan.setFaction("hacan");
        hacan.setColor("yellow");
        hacan.getPromissoryNotesOwned().addAll(List.of("convoys", "yellow_an"));
        hacan.addLeader(new Leader("hacancommander", "commander", 0, false, false, false));
        sol.getPromissoryNotesInPlayArea().addAll(List.of("convoys", "yellow_an"));

        // the viewer cannot see Hacan: both faction-revealing notes turn into anonymous entries, as in the classic area
        List<Item> hidden =
                PlayerAreaFacts.of(game, sol, owner -> owner == hacan).in(Category.CARDS);
        assertThat(hidden)
                .extracting(Item::name)
                .containsOnly(PlayerAreaFacts.HIDDEN_NOTE_NAME)
                .hasSize(2);
        // ids end up in select-menu values, so they must not carry the real note id either
        assertThat(hidden).extracting(Item::id).doesNotHaveDuplicates().doesNotContain("convoys", "yellow_an");
        assertThat(hidden)
                .allMatch(item -> PlayerAreaText.embeds(game, sol, item).isEmpty());

        // the viewer can see Hacan: the alliance shows the commander it grants
        List<Item> shown =
                PlayerAreaFacts.of(game, sol, PlayerAreaFacts.NOTHING_HIDDEN).in(Category.CARDS);
        assertThat(shown).extracting(Item::name).contains("Trade Convoys");
        assertThat(shown)
                .filteredOn(item -> "yellow_an".equals(item.id()))
                .singleElement()
                .satisfies(alliance -> {
                    assertThat(alliance.name()).startsWith("Alliance: ");
                    assertThat(PlayerAreaText.embeds(game, sol, alliance)).isNotEmpty();
                });
    }

    @Test
    void borrowedCommandersFollowTheOwnersVisibility() {
        Game game = new Game();
        game.newGameSetup();
        Player mahact = game.addPlayer("user0", "User 0");
        mahact.setFaction("mahact");
        mahact.setColor("orange");
        mahact.addAbility("imperia");
        Player hacan = game.addPlayer("user1", "User 1");
        hacan.setFaction("hacan");
        hacan.setColor("yellow");
        hacan.addLeader(new Leader("hacancommander", "commander", 0, false, false, false));
        mahact.getMahactCC().add("yellow");

        // Imperia lends Hacan's commander; it is listed with the area's own leaders
        assertThat(PlayerAreaFacts.of(game, mahact, PlayerAreaFacts.NOTHING_HIDDEN)
                        .in(Category.LEADERS))
                .filteredOn(item -> item.kind() == PlayerAreaFacts.Kind.BORROWED_COMMANDER)
                .extracting(Item::id)
                .containsExactly("hacancommander");
        // with Hacan hidden from the viewer, the entry is anonymous, as in the classic area
        assertThat(PlayerAreaFacts.of(game, mahact, owner -> owner == hacan).in(Category.LEADERS))
                .filteredOn(item -> item.kind() == PlayerAreaFacts.Kind.BORROWED_COMMANDER)
                .singleElement()
                .satisfies(item -> {
                    assertThat(item.name()).isEqualTo(PlayerAreaFacts.HIDDEN_COMMANDER_NAME);
                    assertThat(item.id()).doesNotContain("hacan");
                });
    }

    private static void assertUniqueIds(List<MessageTopLevelComponent> components) {
        List<String> ids = MessageComponentTree.of(components).findAll(ActionComponent.class).stream()
                .map(ActionComponent::getCustomId)
                .filter(Objects::nonNull)
                .toList();
        assertThat(ids).doesNotHaveDuplicates();
    }

    @Test
    void viewSurvivesTheCustomIdRoundTrip() {
        View view = new View("light_blue", Category.PLANETS, 2);
        assertThat(View.decode(view.encode())).contains(view);
        assertThat(View.decode("NOPE_0_blue")).isEmpty();
        assertThat(View.decode("TECH_x_blue")).isEmpty();
    }
}
