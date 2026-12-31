package ti4.i18n.leak;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AgendaWhensAftersHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.twilightsfall.TwilightsFallInfoHelper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.FactionModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.RelicModel;
import ti4.model.UnitModel;
import ti4.service.player.PlayerStatsService;
import ti4.service.tactical.TacticalMessages;
import ti4.service.unit.UnitMessages;
import ti4.testUtils.BaseTi4Test;

/** Text that helper methods used to return as ready-made English. */
class RussianReturnedTextTest extends BaseTi4Test {

    private static final SupportedLanguage EN = SupportedLanguage.EN;
    private static final SupportedLanguage RU = SupportedLanguage.RU;

    @Test
    void countedUnitsAgreeWithTheirNumberAndState() {
        assertThat(UnitMessages.counted(1, UnitState.dmg, UnitType.Dreadnought).build(RU))
                .isEqualTo("1 дредноут (повреждён)");
        assertThat(UnitMessages.counted(2, UnitState.dmg, UnitType.Dreadnought).build(RU))
                .isEqualTo("2 дредноута (повреждены)");
        assertThat(UnitMessages.counted(5, UnitState.none, UnitType.Fighter).build(RU))
                .isEqualTo("5 истребителей");
        assertThat(UnitMessages.counted(21, UnitState.dmg_glv, UnitType.Mech).build(RU))
                .isEqualTo("21 мех (повреждён, гальванизирован)");

        assertThat(UnitMessages.counted(2, UnitState.dmg, UnitType.Dreadnought).build(EN))
                .isEqualTo("2 Damaged dreadnoughts");
        assertThat(UnitMessages.counted(3, UnitState.none, UnitType.Infantry).build(EN))
                .isEqualTo("3 infantry");
    }

    @Test
    void everyUnitAndStateIsRussian() {
        for (UnitState state : UnitState.values()) {
            for (UnitType type : List.of(
                    UnitType.Infantry,
                    UnitType.Mech,
                    UnitType.Pds,
                    UnitType.Spacedock,
                    UnitType.Fighter,
                    UnitType.Destroyer,
                    UnitType.Cruiser,
                    UnitType.Carrier,
                    UnitType.Dreadnought,
                    UnitType.Flagship,
                    UnitType.Warsun)) {
                assertThat(UnitMessages.withState(state, type).build(RU)).doesNotContainPattern("[A-Za-z]");
                assertThat(UnitMessages.counted(2, state, type).build(RU)).doesNotContainPattern("[A-Za-z]");
                String english = (state == UnitState.none ? "" : state.humanDescr() + " ") + type.humanReadableName();
                assertThat(UnitMessages.withState(state, type).build(EN)).isEqualTo(english);
                assertThat(UnitMessages.counted(1, state, type).build(EN)).isEqualToIgnoringCase("1 " + english);
            }
        }
    }

    @Test
    void landingAnAllysUnitNamesTheirColorInRussian() {
        String label = TacticalMessages.landButton(2, "red", UnitState.dmg, UnitType.Mech, "Йорд")
                .build(RU);

        assertThat(label).startsWith("Высадить 2 ").contains("повреждён").doesNotContainPattern("[A-Za-z]");
    }

    @Test
    void strategyCardNotesAreRussian() {
        Game game = game("returnedcards", "ru");
        Player player = player(game, "1", "sol");
        game.setScTradeGood(2, 2);
        game.setStoredValue("deflectedSC", "2");

        String diplomacy = Helper.getRemainingSCButtons(game, player).stream()
                .filter(button -> button.getCustomId().endsWith("_2"))
                .map(Button::getLabel)
                .findFirst()
                .orElseThrow();

        assertThat(diplomacy).contains("2 товара").doesNotContain("Trade Good");
    }

    @Test
    void agendaReactionNamesFollowTheLanguage() {
        assertThat(agendaReactions("en"))
                .contains("Red Political Secret", "Quash")
                .anyMatch(name -> name.contains("Keleres Hero") || name.contains("Galactic Threat"));
        assertThat(agendaReactions("ru"))
                .hasSameSizeAs(agendaReactions("en"))
                .anyMatch(name -> name.startsWith("Закулисные Интриги ("))
                .noneMatch(EnglishText::isEnglishLabel);
    }

    private static List<String> agendaReactions(String language) {
        Game game = game("returnedagenda" + language, language);
        Player player = player(game, "1", "xxcha");
        Player rival = player(game, "2", "nekro");
        rival.addOwnedPromissoryNoteByID("red_ps");
        player.setPromissoryNote("red_ps");
        player.setStrategicCC(3);
        List<String> names = new ArrayList<>(AgendaWhensAftersHelper.getPossibleWhenNames(player));
        names.addAll(AgendaWhensAftersHelper.getPossibleAfterNames(rival));
        return names;
    }

    @Test
    void statChangesKeepTheirEnglishAndAreRussian() {
        Msg set = PlayerStatsService.valueSet("tg", 1500, 3, "");
        Msg decreased = PlayerStatsService.valueChanged("tg", -2, 3, 1, "a deal");
        Msg changed = PlayerStatsService.valueChanged("tg", 0, 3, 3, null);

        assertThat(set.build(EN)).isEqualTo("Set __tg__ to 1500 (was 3, a change of 1497).");
        assertThat(decreased.build(EN)).isEqualTo("Decreased __tg__ by 2 (was 3, now 1) for the reason of: a deal.");
        assertThat(changed.build(EN)).isEqualTo("Changed __tg__ by 0 (was 3, now 3).");
        assertThat(set.build(RU)).isEqualTo("__tg__: теперь 1500 (было 3, изменение: 1497).");
        assertThat(changed.build(RU)).isEqualTo("__tg__: изменено на 0 (было 3, стало 3).");
        assertThat(PlayerStatsService.valueChanged("trade_goods", 2, 7, 9, "").build(RU))
                .isEqualTo("__Товары__: увеличено на 2 (было 7, стало 9).");
    }

    @Test
    void pingAnnouncementsKeepTheirEnglishAndAreRussian() {
        Msg planet = ping("yes").with("toReader", "no").with("target", "🪐 Jord");
        Msg reader = ping("no").with("toReader", "yes").with("target", "🎯");

        assertThat(planet.build(EN)).isEqualTo("Someone's action card _Plague_ is targeting 🪐 Jord.");
        assertThat(reader.build(EN)).isEqualTo("Someone is targeting you 🎯.");
        assertThat(planet.build(RU)).isEqualTo("Someone выбирает цель карты действия _«Plague»_: 🪐 Jord.");
        assertThat(reader.build(RU)).isEqualTo("Someone выбирает вас 🎯 целью.");
    }

    private static Msg ping(String hasCard) {
        return Msg.of("ac.ping.targeting")
                .with("actor", Arg.raw("Someone"))
                .with("hasCard", hasCard)
                .with("card", "Plague");
    }

    @Test
    void factionSetupInfoFollowsTheLanguage() {
        for (String alias : List.of("sol", "ghost", "crimson", "cabal")) {
            FactionModel faction = Mapper.getFaction(alias);
            assertThat(TwilightsFallInfoHelper.getFactionSetupInfo(faction, EN))
                    .contains("> Home System: ", "> Starting Units: ", "> Priority Number: **");
            assertThat(TwilightsFallInfoHelper.getFactionSetupInfo(faction, RU))
                    .contains("> Родная система: ", "> Начальный флот: ", "> Номер приоритета: **")
                    .doesNotContain("Home System", "Starting Units", "Priority Number", "The Council");
        }
    }

    @Test
    void councilKeleresHasItsOwnSetupLines() {
        FactionModel keleres = Mapper.getFaction("keleresa");

        assertThat(TwilightsFallInfoHelper.getFactionSetupInfo(keleres, EN))
                .contains("The Council Keleres", "> Home System: Random unused home system");
        assertThat(TwilightsFallInfoHelper.getFactionSetupInfo(keleres, RU))
                .contains("Келеры Совета", "> Родная система: случайная неиспользованная")
                .doesNotContain("Keleres ", "Random");
    }

    @Test
    void tileDescriptionFollowsTheLanguage() {
        Tile tile = new Tile("18", "000");

        assertThat(tile.getDetailedDescription(EN).build(EN)).isEqualTo("000 (Mecatol Rex)");
        assertThat(tile.getDetailedDescription(RU).build(RU))
                .startsWith("000 (")
                .doesNotContain("Mecatol");
    }

    private static Game game(String name, String language) {
        Game game = new Game();
        game.setName(name);
        game.newGameSetup();
        game.setLanguage(language);
        return game;
    }

    private static Player player(Game game, String id, String faction) {
        Player player = game.addPlayer(id, "user" + id);
        player.setFaction(game, faction);
        player.setColor(List.of("blue", "red").get(Integer.parseInt(id) - 1));
        return player;
    }

    /** Cards named, or shown whole, inside a translated message. */
    @Test
    void cardsAreNamedInRussianAndUnchangedInEnglish() {
        LeaderModel leader = Mapper.getLeader("solhero");
        assertThat(leader.getNameRepresentation(EN)).isEqualTo(leader.getNameRepresentation());
        assertThat(leader.getNameRepresentation(RU)).containsPattern("[А-Яа-я]");

        RelicModel relic = Mapper.getRelic("shard");
        assertThat(relic.getSimpleRepresentation(true, EN)).isEqualTo(relic.getSimpleRepresentation());
        assertThat(withoutEmoji(relic.getSimpleRepresentation(true, RU))).doesNotContainPattern("[A-Za-z]");

        PromissoryNoteModel alliance = Mapper.getPromissoryNote("blue_an");
        assertThat(alliance.getNameRepresentation(EN)).isEqualTo(alliance.getNameRepresentation());
        assertThat(withoutEmoji(alliance.getNameRepresentation(RU))).doesNotContainPattern("[A-Za-z]");
    }

    @Test
    void wholeLeaderTextIsRussian() {
        Leader leader = new Leader("solhero");

        assertThat(Helper.getLeaderFullRepresentation(leader, EN))
                .isEqualTo(Helper.getLeaderFullRepresentation(leader));
        assertThat(withoutEmoji(Helper.getLeaderLockedRepresentation(leader, RU)))
                .contains("Условие разблокировки")
                .doesNotContainPattern("[A-Za-z]{3,}");
    }

    @Test
    void unitRulesTextIsRussian() {
        UnitModel mech = Mapper.getUnit("sol_mech");

        assertThat(mech.getRulesText(EN)).isEqualTo(mech.getRulesText());
        assertThat(withoutEmoji(mech.getRulesText(RU))).doesNotContainPattern("[A-Za-z]{3,}");
    }

    @Test
    void factionSummaryIsRussian() {
        FactionModel sol = Mapper.getFaction("sol");

        String summary = sol.fancyEmbeds(RU).stream()
                .flatMap(embed -> embed.getFields().stream())
                .map(field -> field.getName() + "\n" + field.getValue())
                .collect(Collectors.joining("\n"));

        assertThat(withoutEmoji(summary)).doesNotContainPattern("[A-Za-z]{3,} [A-Za-z]{2,}");
    }

    private static String withoutEmoji(String text) {
        return text.replaceAll("<\\w+>", "");
    }
}
