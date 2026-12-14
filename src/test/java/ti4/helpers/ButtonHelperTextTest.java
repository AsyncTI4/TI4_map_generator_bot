package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.service.emoji.TechEmojis;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the ButtonHelper texts moved to bundle keys. Each expected value is the English string the code built
 * before the move, written as the old expression, so quirks (double spaces, trailing spaces, lower-case words) stay.
 */
class ButtonHelperTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String SYSTEM = "Mecatol Rex (18)";
    private static final String PLANET = "Jord";
    private static final String INF = "<:infantry:2>";

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }

    private static Msg p(String key) {
        return Msg.of(key).with("player", Arg.raw(P));
    }

    @Test
    void infantryRevivalTextsMatch() {
        String dice = "<:g:3><:r:4>";
        assertThat(en(Msg.of("combat.infantry.revive.one")
                        .with("unit", Arg.raw(INF))
                        .with("die", Arg.raw("<:g:3>"))
                        .with("result", Arg.raw("success"))))
                .isEqualTo(
                        INF + " died. Rolling for resurrection. " + "<:g:3>"
                                + " Success. You will be prompted to place them on a planet in your home system at the start of your next turn.");
        assertThat(en(Msg.of("combat.infantry.revive.one")
                        .with("unit", Arg.raw(INF))
                        .with("die", Arg.raw("<:r:4>"))
                        .with("result", Arg.raw("failure"))))
                .isEqualTo(INF + " died. Rolling for resurrection. " + "<:r:4>" + " Failure.");
        assertThat(en(Msg.of("combat.infantry.revive.forgotten")
                        .with("pronoun", Arg.raw("her"))
                        .with("feature", Arg.raw("face"))))
                .isEqualTo(
                        " That infantry is now permanently dead, destined to be forgotten as just one more amongst untold billions who will die in this war."
                                + " Already, you can't even remember " + "her" + " " + "face" + ".");
        String revived =
                " revived. You will be prompted to place them on a planet in your home system at the start of your next turn.";
        assertThat(many(INF + INF, dice, "none", ""))
                .isEqualTo(
                        INF + INF + " died. Rolling for resurrection.\n" + dice + "\nNone of your infantry revived.");
        assertThat(many(INF + INF, dice, "all", INF + INF))
                .isEqualTo(
                        INF + INF + " died. Rolling for resurrection.\n" + dice + "\n" + "All " + INF + INF + revived);
        assertThat(many(INF + INF, dice, "some", INF))
                .isEqualTo(INF + INF + " died. Rolling for resurrection.\n" + dice + "\n" + "" + INF + revived);
        assertThat(en(Msg.of("combat.infantry.placeRevived.button")
                        .with("count", Arg.raw("3"))
                        .with("planet", Arg.raw(PLANET))))
                .isEqualTo("Place " + 3 + " Infantry on " + PLANET);
    }

    @Test
    void movementAndCombatTextsMatch() {
        assertThat(move("infantry", "planet", "Arc Prime"))
                .isEqualTo("Move Infantry from " + "Arc Prime" + " to " + PLANET);
        assertThat(move("infantry", "spaceTo", "305"))
                .isEqualTo("Move Infantry from Space of " + "305" + " To " + PLANET);
        assertThat(move("mech", "space", "305")).isEqualTo("Move Mech from Space of " + "305" + " to " + PLANET);
        assertThat(move("pds", "space", SYSTEM)).isEqualTo("Move PDS from Space of " + SYSTEM + " to " + PLANET);
        assertThat(en(p("combat.entropicScar.noUnitAbility").with("roll", Arg.raw("spacecannonoffence"))))
                .isEqualTo(
                        P
                                + ", you cannot use SPACE CANNON (or any other unit abilities) in or against an entropic scar.");
        assertThat(en(p("combat.thalnos.chooseUnitsRerolling")))
                .isEqualTo(P
                        + ", please choose the units for which you wish to reroll. Units that fail and did not have extra rolls will be automatically removed.\n"
                        + "Currently you are rerolling: \n");
        assertThat(thalnos("damagedOnPlanet", PLANET)).isEqualTo("Roll 1 Damaged " + "mech" + " from " + PLANET);
        assertThat(thalnos("damaged", "")).isEqualTo("Roll 1 damaged " + "mech");
        assertThat(thalnos("healthy", "")).isEqualTo("Roll 1 " + "mech");
    }

    @Test
    void fleetWarningsMatch() {
        assertThat(supply(0))
                .isEqualTo(P + ", you are violating fleet pool limits in the system " + SYSTEM
                        + ". Specifically, you have 3 command tokens in your fleet pool,"
                        + " and you currently are filling 5 of that.");
        assertThat(supply(2))
                .isEqualTo(P + ", you are violating fleet pool limits in the system " + SYSTEM
                        + ". Specifically, you have 3 command tokens in your fleet pool,"
                        + " plus the ability to hold 2 additional ships, for a total of 4"
                        + " and you currently are filling 5 of that.");
        assertThat(capacity(1)).endsWith("you have 4 capacity, and you are trying to carry 1 thing.");
        assertThat(capacity(6)).endsWith("you have 4 capacity, and you are trying to carry 6 things.");
    }

    @Test
    void statusActionCardTextsMatch() {
        assertThat(slumberstate(1)).isEqualTo("E _Slumberstate Computing_ (+1 action card)");
        assertThat(slumberstate(2)).isEqualTo("E _Slumberstate Computing_ (+2 action cards)");
        assertThat(en(p("status.actionCards.politicalStability.tooLate")))
                .isEqualTo(P + ", you drew _Political Stability_ off of _Minister of Policy_."
                        + " However, as _Minister of Policy_ triggers __after__ strategy cards are returned, this means "
                        + "you can't play _Political Stability_ this round.");
    }

    @Test
    void newSystemTextsMatch() {
        assertThat(en(p("explore.newSystem.rolled").with("roll", 7).with("back", "blue")))
                .isEqualTo(P + " rolled a 7 and will thus place a blue backed tile.");
        assertThat(en(p("explore.newSystem.rolled").with("roll", 2).with("back", "blueNoRedLeft")))
                .isEqualTo(P + " rolled a 2 and will thus place a blue backed tile"
                        + " (all red backed tiles were already placed).");
        assertThat(en(p("explore.newSystem.rolled").with("roll", 2).with("back", "red")))
                .isEqualTo(P + " rolled a 2 and will thus place a red backed tile.");
        assertThat(en(p("explore.newSystem.drew").with("back", "red").with("tiles", Arg.raw("[41, 42]"))))
                .isEqualTo(P + " drew 1 red back tile from this list:\n> [41, 42]");
    }

    @Test
    void strategyCardTextsMatch() {
        Msg chose = p("scs.diplomacy.chose").with("system", Arg.raw(SYSTEM));
        assertThat(en(chose.with("action", "diplomacy"))).isEqualTo(P + " chose to Diplo the " + SYSTEM + " system.");
        assertThat(en(chose.with("action", "sanctuary")))
                .isEqualTo(P + " chose to make _Sanctuary_ in the " + SYSTEM + " system.");
        assertThat(en(p("tactical.reclaimer.placeStructures").with("count", 1)))
                .isEqualTo(P + ", please place 1 structure (equal to the number of mech you have here).");
        assertThat(en(p("tactical.reclaimer.placeStructures").with("count", 2)))
                .isEqualTo(P + ", please place 2 structures (equal to the number of mechs you have here).");
    }

    @Test
    void spendableListKeepsItsEnglishLayout() {
        Game game = new Game();
        Player player = game.addPlayer("1", "one");
        player.setTg(1);
        assertThat(ButtonHelper.getListOfStuffAvailableToSpend(player, game, null))
                .isEqualTo("You have available to you to spend:  No readied planets and 1 trade good.");
        player.setTg(3);
        player.addTech("st");
        assertThat(ButtonHelper.getListOfStuffAvailableToSpend(player, game, null, true))
                .isEqualTo("You have available to you to spend:  No readied planets and 3 trade goods."
                        + " You also have " + TechEmojis.CyberneticTech + "_Sarween Tools_."
                        + " As such, you may spend up to 4 during the PRODUCTION.");
    }

    private static String supply(int extra) {
        return en(p("tactical.fleet.supplyViolated")
                .with("system", Arg.raw(SYSTEM))
                .with("tokens", 3)
                .with("extra", extra)
                .with("total", 4)
                .with("filled", 5));
    }

    private static String capacity(int count) {
        return en(p("tactical.fleet.capacityViolated")
                .with("system", Arg.raw(SYSTEM))
                .with("capacity", 4)
                .with("count", count));
    }

    private static String slumberstate(int count) {
        return en(Msg.of("status.actionCards.modifier.slumberstate")
                .with("emoji", Arg.raw("E"))
                .with("count", count));
    }

    private static String many(String units, String dice, String outcome, String survivors) {
        return en(Msg.of("combat.infantry.revive.many")
                .with("units", Arg.raw(units))
                .with("dice", Arg.raw(dice))
                .with("outcome", Arg.raw(outcome))
                .with("survivors", Arg.raw(survivors)));
    }

    private static String move(String unit, String from, String source) {
        return en(Msg.of("tactical.groundForceMove.button")
                .with("unit", Arg.raw(unit))
                .with("from", Arg.raw(from))
                .with("source", Arg.raw(source))
                .with("planet", Arg.raw(PLANET)));
    }

    private static String thalnos(String state, String planet) {
        return en(Msg.of("combat.thalnos.rollUnit.button")
                .with("unit", Arg.raw("mech"))
                .with("state", Arg.raw(state))
                .with("where", Arg.raw(planet.isEmpty() ? "space" : "planet"))
                .with("planet", Arg.raw(planet)));
    }
}
