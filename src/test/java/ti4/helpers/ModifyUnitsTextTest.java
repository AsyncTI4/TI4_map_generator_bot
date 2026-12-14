package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the official ButtonHelperModifyUnits texts moved to combat.* keys in 1-5h (Devotion, opposing-unit
 * hits, Magen Defense Grid, Wild Wild Galaxy retreat, Crimson hero, Gravleash, Assault Cannon, Dimensional Splicer,
 * Exotrireme). Each expected value is the English string the code built before the move, written as the old
 * expression.
 */
class ModifyUnitsTextTest extends BaseTi4Test {

    private static final String P = "<@123>";
    private static final String OPP = "<@456>";
    private static final String UNIT = "<:dreadnought:2>";
    private static final String TILE = "Mecatol Rex (000)";
    private static final String[] STATES = {"", "Damaged", "Galvanized", "Dmg+Galv"};

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }

    private static Msg withPlayer(String key) {
        return Msg.of(key).with("player", Arg.raw(P));
    }

    @Test
    void devotionMatches() {
        String prettyName = "Cruiser II";
        assertThat(en(Msg.of("combat.devotion.destroyUnit.button").with("unit", Arg.raw(prettyName))))
                .isEqualTo("Destroy " + " " + prettyName);
        assertThat(en(withPlayer("combat.devotion.chooseOwnUnit")))
                .isEqualTo(P + ", please choose which unit of yours to destroy.");
        assertThat(en(withPlayer("combat.hitOpponent.chooseOpposingUnit")))
                .isEqualTo(P + ", please choose which opposing unit to hit.");
        // The missing space before "used" is the old output, kept on purpose.
        assertThat(en(withPlayer("combat.devotion.destroyedOwnUnit")
                        .with("unit", Arg.raw(UNIT))
                        .with("tile", Arg.raw(TILE))))
                .isEqualTo(P + " used **Devotion** to destroy one of their " + UNIT + " in tile " + TILE + ".");
    }

    @Test
    void opposingUnitButtonsMatch() {
        String prettyName = "Carrier";
        String color = "blue";
        for (String state : STATES) {
            assertThat(en(Msg.of("combat.hitOpponent.sustain.button")
                            .with("state", Arg.raw(state))
                            .with("unit", Arg.raw(prettyName))))
                    .isEqualTo("Sustain 1 " + state + " " + prettyName);
            assertThat(en(Msg.of("combat.hitOpponent.destroy.button")
                            .with("state", Arg.raw(state))
                            .with("unit", Arg.raw(prettyName))))
                    .isEqualTo("Destroy 1 " + state + " " + prettyName);
            String groundPrettyName = color + " " + "Mech";
            assertThat(en(Msg.of("combat.hitOpponentGround.sustain.button")
                            .with("state", Arg.raw(state))
                            .with("color", Arg.raw(color))
                            .with("unit", Arg.raw("Mech"))))
                    .isEqualTo("Sustain 1 " + state + " " + groundPrettyName);
            assertThat(en(Msg.of("combat.hitOpponentGround.destroy.button")
                            .with("state", Arg.raw(state))
                            .with("color", Arg.raw(color))
                            .with("unit", Arg.raw("Mech"))))
                    .isEqualTo("Destroy 1 " + state + " " + groundPrettyName);
            // No space between state and unit: old output ("Damagedcarrier").
            assertThat(en(withPlayer("combat.hitOpponent.lostToAbility")
                            .with("state", Arg.raw(state))
                            .with("unit", Arg.raw("carrier"))))
                    .isEqualTo(P + " lost a " + state + "carrier" + " to your opponent's ability.");
        }
    }

    @Test
    void hitAssignedMessagesMatch() {
        String unit = "mf";
        assertThat(en(withPlayer("combat.hitOpponent.assigned")))
                .isEqualTo(P + ", you have had one of your units assigned a hit."
                        + " Please either cancel the hit somehow, or accept the loss of the unit.");
        for (String source : new String[] {"magen", "other"}) {
            String old = P
                    + ", one of your " + unit + " units has been assigned a hit"
                    + ("magen".equals(source) ? " with _Magen Defense Grid_" : "")
                    + ". Please either cancel the hit somehow, or accept the loss of the unit.";
            String key = "magen".equals(source)
                    ? "combat.hitOpponentGround.assignedMagen"
                    : "combat.hitOpponentGround.assigned";
            assertThat(en(withPlayer(key).with("unit", Arg.raw(unit)))).isEqualTo(old);
        }
        assertThat(en(withPlayer("combat.magen.resolving"))).isEqualTo(P + " is resolving _Magen Defense Grid_.");
        assertThat(en(withPlayer("combat.magen.chooseOpposingUnit")))
                .isEqualTo(P + ", please choose the opposing unit to hit.");
    }

    @Test
    void retreatMatches() {
        assertThat(en(withPlayer("combat.retreat.wildWildGalaxyNoToken")))
                .isEqualTo(
                        P
                                + " did not place a command token in system they retreated to due to _Skilled Retreat_ being buffed by _Wild, Wild Galaxy_ galactic event.");
    }

    @Test
    void crimsonHeroMatches() {
        assertThat(en(Msg.of("combat.crimsonHero.captureFighter.button"))).isEqualTo("Capture 1 Fighter");
        for (String unit : new String[] {"Destroyer", "destroyer", "Fighter"}) {
            assertThat(en(Msg.of("combat.crimsonHero.capture.button").with("unit", Arg.raw(unit))))
                    .isEqualTo("Capture 1 " + unit);
        }
        assertThat(en(Msg.of("combat.crimsonHero.placeShip")))
                .isEqualTo("You may place this produced ship on Homesick Phantom, the Rebellion Hero.");
        assertThat(en(Msg.of("combat.crimsonHero.placeShipLowercaseHero")))
                .isEqualTo("You may place this produced ship on Homesick Phantom, the Rebellion hero.");
        // The rendered text keeps the literal backslash before the asterisk.
        assertThat(en(withPlayer("combat.crimsonHero.captured")
                        .with("unit", Arg.raw(UNIT))
                        .with("system", Arg.raw(TILE))))
                .isEqualTo(
                        P + " captured\\* 1 newly produced "
                                + UNIT
                                + " in " + TILE
                                + " using the Crimson hero ability. They will be able to mobilize all ships that are on the hero (represented as captured in async) later in a space combat of their choosing.");
    }

    @Test
    void gravleashMatches() {
        assertThat(en(withPlayer("combat.gravleash.chooseShip").with("system", Arg.raw(TILE))))
                .isEqualTo(
                        P + ", please choose which of your ships in "
                                + TILE
                                + " will be affected by _Gravleash Maneuvers_. This is not strictly necessary -- if left unchosen, the bot will give it to the ship with the most dice (and then best combat value if most dice is tied).");
        assertThat(en(withPlayer("combat.gravleash.chosen").with("unit", Arg.raw("Dreadnought"))))
                .isEqualTo(
                        P
                                + ", you have chosen a "
                                + "Dreadnought"
                                + " to be affected by _Gravleash Maneuvers_. This assignment will last for one round of combat.");
    }

    @Test
    void assaultCannonAndFriendsMatch() {
        String rep = "Sol (blue)";
        assertThat(en(Msg.of("combat.assaultCannon.noOpponent"))).isEqualTo("No opponent found");
        assertThat(en(Msg.of("combat.assaultCannon.used").with("player", Arg.raw(rep))))
                .isEqualTo(rep + " used _Assault Cannon_.");
        assertThat(en(Msg.of("combat.assaultCannon.assignHit").with("opponent", Arg.raw(OPP))))
                .isEqualTo(
                        OPP
                                + ", your opponent used _Assault Cannon_, forcing you to destroy a non-fighter ship. Please assign it with buttons.");
        assertThat(en(Msg.of("combat.dimensionalSplicer.used").with("player", Arg.raw(rep))))
                .isEqualTo(rep + " used _Dimensional Splicer_.");
        assertThat(en(withPlayer("combat.hitOpponent.chooseOpposingUnitToDestroy")))
                .isEqualTo(P + ", please choose which opposing unit to destroy.");
        assertThat(en(Msg.of("combat.exotrireme.dreadnoughtDestroyed").with("player", Arg.raw(rep))))
                .isEqualTo(rep
                        + " has chosen to destroy one of their dreadnoughts in order to destroy 2 opposing ships of their choice."
                        + " This occurs after any retreats. The dread has been removed.");
    }
}
