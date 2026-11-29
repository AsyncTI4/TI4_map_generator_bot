package ti4.service.playerarea;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.service.playerarea.PlayerAreaFacts.Category;
import ti4.service.playerarea.PlayerAreaFacts.Item;
import ti4.service.playerarea.PlayerAreaFacts.State;
import ti4.service.playerarea.PlayerAreaPanel.View;
import ti4.testUtils.BaseTi4Test;

class PlayerAreaFactsTest extends BaseTi4Test {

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

        PlayerAreaFacts facts = PlayerAreaFacts.of(game, player);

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

        List<PlayerAreaExtras.Extra> extras = PlayerAreaExtras.of(game, player);

        assertThat(extras).extracting(PlayerAreaExtras.Extra::caption).containsExactly("Debt", "Debt · Vault");
        assertThat(extras.getFirst().parts())
                .extracting(PlayerAreaExtras.Part::value)
                .containsExactly("2");
        assertThat(PlayerAreaText.extras(extras)).contains("**Debt:**", "**Debt · Vault:**", "**2**");
        assertThat(PlayerAreaText.extras(List.of())).contains("Nothing here yet");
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
        PlayerAreaFacts facts = PlayerAreaFacts.of(game, player);
        for (PlayerStatsPanel.Section section : PlayerStatsPanel.Section.values()) {
            assertThat(PlayerStatsPanel.sectionText(game, player, facts, section))
                    .isNotBlank();
        }
    }

    @Test
    void viewSurvivesTheCustomIdRoundTrip() {
        View view = new View("light_blue", Category.PLANETS, 2);
        assertThat(View.decode(view.encode())).contains(view);
        assertThat(View.decode("NOPE_0_blue")).isEmpty();
        assertThat(View.decode("TECH_x_blue")).isEmpty();
    }
}
