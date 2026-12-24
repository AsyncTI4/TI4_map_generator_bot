package ti4.discord.interactions.buttons.handlers.combat;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the combat button handler texts moved to combat.* keys (1-5i): RetreatButtonHandler,
 * CombatButtonHandler, BombardmentButtonHandler, SpaceCannonDefenceHitButtons and AssignHitsButtonHandlers. Each
 * expected value is the English string the code built before the move, written as the old expression.
 */
class CombatHandlersTextTest extends BaseTi4Test {

    private static final String P = "<:naalu:1>";
    private static final String T = "<@2>";
    private static final String SYSTEM = "Mecatol Rex (18)";
    private static final String PLANET = "Jord";
    private static final int[] COUNTS = {1, 2, 3, 12};

    private static String en(Msg msg) {
        return Texts.getBean().build(msg, SupportedLanguage.EN);
    }

    private static Msg p(String key) {
        return Msg.of(key).with("player", Arg.raw(P));
    }

    @Test
    void retreatTextsMatch() {
        String naalu = "<:Naalu:3>";
        assertThat(en(p("combat.retreat.foresight").with("emoji", Arg.raw(naalu))))
                .isEqualTo(P + ", you placed 1 command token from your strategy pool to resolve your " + naalu
                        + "**Foresight** ability.");
        assertThat(en(p("combat.retreat.chooseSystem"))).isEqualTo(P + ", please choose a system to move to.");
        assertThat(en(p("combat.retreat.noValidSystems"))).isEqualTo(P + ", there are no valid systems to retreat to.");
        assertThat(en(Msg.of("combat.retreat.riftUnits.button"))).isEqualTo("Rift Units");
        assertThat(en(p("common.applicableRiftRetreatingUnitsBeforeChoosing")))
                .isEqualTo(
                        "## " + P
                                + ", if applicable, use this button to rift retreating units __before__ choosing where to retreat. It needs to be before you actually select where to retreat.");
        assertThat(en(p("combat.retreat.retreatedSpaceTo").with("system", Arg.raw(SYSTEM))))
                .isEqualTo(P + " retreated all units in space to " + SYSTEM + ".");
        assertThat(en(p("combat.mirror.retreatedSpace"))).isEqualTo(P + " retreated all units in space.");
        assertThat(en(p("combat.retreat.chooseGroundForces")))
                .isEqualTo(P + ", please choose which ground forces you wish to retreat.");
        assertThat(en(Msg.of("combat.retreat.avernus.button"))).isEqualTo("Retreat Avernus");
        assertThat(en(p("combat.retreat.moveAvernus").with("system", Arg.raw(SYSTEM))))
                .isEqualTo(P + ", you may move Avernus into " + SYSTEM + ".");
        assertThat(en(Msg.of("combat.retreat.buildIn.button").with("tile", Arg.raw("305"))))
                .isEqualTo("Build in " + "305");
        assertThat(en(p("combat.retreat.buildWhereFlagshipLeft")))
                .isEqualTo(P + ", you may build in the system your flagship is retreating from.");
        assertThat(en(p("combat.retreat.paidToAnnounce").with("tradeGoods", Arg.raw("(3->2)"))))
                .isEqualTo(P + " paid 1 trade good to announce a retreat " + "(3->2)" + ".");
        String announced = "## " + P + " has announced a retreat.";
        assertThat(en(p("combat.retreat.announced"))).isEqualTo(announced);
        assertThat(en(p("combat.mirror.retreatAnnounced"))).isEqualTo(announced.replace("## ", ""));
        assertThat(en(p("combat.retreat.atCommandTokenLimit")))
                .isEqualTo(
                        P + ", a reminder that you are at the command token limit right now,"
                                + " so may need to pull a command token off your command sheet in order to retreat (unless you retreat to a system that already has one).");
        assertThat(en(Msg.of("combat.retreat.noValidSystemsAfterAnnouncing")))
                .isEqualTo("## However, there are no valid systems to retreat to!");
    }

    @Test
    void combatThreadTextsMatch() {
        assertThat(en(Msg.of("combat.automate.onlyParticipants")))
                .isEqualTo("This button is only for combat participants.");
        assertThat(en(Msg.of("combat.automate.confirm.button"))).isEqualTo("Automate Combat");
        assertThat(en(p("combat.automate.opponentVoted")))
                .isEqualTo(P + " Your opponent has voted to automate the entire combat. Press to confirm:");

        String declined = P + " officially declines to fire SPACE CANNON";
        String declinedAt = declined + " at " + SYSTEM;
        assertThat(en(p("combat.spaceCannon.declined"))).isEqualTo(declined + ".");
        assertThat(en(p("combat.spaceCannon.declinedAt").with("system", Arg.raw(SYSTEM))))
                .isEqualTo(declinedAt + ".");
        assertThat(en(p("combat.spaceCannon.declinedToTarget").with("target", Arg.raw(T))))
                .isEqualTo(T + " " + declined + ".");
        assertThat(en(p("combat.spaceCannon.declinedAtToTarget")
                        .with("target", Arg.raw(T))
                        .with("system", Arg.raw(SYSTEM))))
                .isEqualTo(T + " " + declinedAt + ".");

        assertThat(en(Msg.of("common.combatModifierAppliedNextTime")))
                .isEqualTo("Combat modifier will be applied next time you push the combat roll button.");
        assertThat(en(p("combat.tempMod.supercharge")))
                .isEqualTo(
                        P
                                + ", +1 modifier will be applied the next time you push the combat roll button due to _Supercharge_.");
        assertThat(en(Msg.of("combat.readyForDice.unknownPlayer").with("color", Arg.raw("red"))))
                .isEqualTo("Unable to determine player for color or faction `" + "red" + "`.");
        assertThat(en(p("combat.readyForDice.notYourButton")))
                .isEqualTo(P + ", don't press buttons that aren't meant for you.");
        assertThat(en(p("combat.readyForDice.opponentReady")))
                .isEqualTo(
                        P
                                + ", your opponent has declared they have no more abilities to resolve at this step and are ready to proceed to dice rolling when you are.");
        assertThat(en(p("combat.hits.canceledOne"))).isEqualTo(P + " canceled 1 hit with an ability.");
        assertThat(en(p("combat.hits.useButtons"))).isEqualTo(P + " Use buttons to resolve");
    }

    @Test
    void cancelAHitTextsMatch() {
        for (int h : COUNTS) {
            assertThat(en(Msg.of("combat.hits.mayAutomaticallyAssignAfbCount").with("count", Arg.count(h))))
                    .isEqualTo("You may automatically assign " + h + " ANTI-FIGHTER BARRAGE hit" + (h == 1 ? "" : "s")
                            + ".");
            assertThat(en(p("combat.hits.mayAutomaticallyAssign").with("count", Arg.count(h))))
                    .isEqualTo(P + ", you may automatically assign " + (h == 1 ? "the hit" : "hits") + ".");
            assertThat(en(p("combat.hits.mayAutoassign").with("count", Arg.count(h))))
                    .isEqualTo(P + " you may autoassign " + h + " hit" + (h == 1 ? "" : "s") + ".");
            assertThat(en(Msg.of("combat.hits.autoAssign.button").with("count", Arg.count(h))))
                    .isEqualTo("Auto-assign Hit" + (h == 1 ? "" : "s"));
            assertThat(en(Msg.of("combat.hits.manualAssign.button").with("count", Arg.count(h))))
                    .isEqualTo("Manually Assign Hit" + (h == 1 ? "" : "s"));
        }
        assertThat(en(Msg.of("common.cancelHit.button"))).isEqualTo("Cancel a Hit");
    }

    @Test
    void bombardmentTextsMatch() {
        assertThat(en(p("combat.bombard.inEntropicScar")))
                .isEqualTo(P + ", you cannot use BOMBARDMENT (or any other unit abilities) in an entropic scar.");
        String noPlanets = P + ", there are no planets in this system that you can legally use BOMBARDMENT against. "
                + "You cannot use BOMBARDMENT against planets you own";
        assertThat(en(p("combat.bombard.noPlanets"))).isEqualTo(noPlanets + ".");
        assertThat(en(p("combat.bombard.noPlanetsConventions")))
                .isEqualTo(noPlanets
                        + ", and you cannot bombard cultural planets while the _Conventions of War_ law is in play.");
        String summary = "### x BOMBARDMENT of Jord:\n";
        assertThat(en(p("combat.bombard.assigning").with("summary", Arg.raw(summary))))
                .isEqualTo(P + " is assigning units to bombard as follows:\n" + summary);

        String unit = "Dreadnought";
        assertThat(en(Msg.of("combat.bombard.unassign.button")
                        .with("unit", Arg.raw(unit))
                        .with("planet", Arg.raw(PLANET))))
                .isEqualTo("Unassign " + "" + unit + " From " + PLANET);
        assertThat(en(Msg.of("combat.bombard.unassignGalvanized.button")
                        .with("unit", Arg.raw(unit))
                        .with("planet", Arg.raw(PLANET))))
                .isEqualTo("Unassign " + "Galvanized " + unit + " From " + PLANET);
        assertThat(en(Msg.of("combat.bombard.assign.button")
                        .with("unit", Arg.raw(unit))
                        .with("planet", Arg.raw(PLANET))))
                .isEqualTo("Assign " + unit + " To " + PLANET);
        assertThat(en(Msg.of("combat.bombard.assignGalvanized.button")
                        .with("unit", Arg.raw(unit))
                        .with("planet", Arg.raw(PLANET))))
                .isEqualTo("Assign Galvanized " + unit + " To " + PLANET);
        assertThat(en(Msg.of("combat.bombard.unassignPlasmaScoring.button").with("planet", Arg.raw(PLANET))))
                .isEqualTo("Unassign Plasma Scoring Die From " + PLANET);
        assertThat(en(Msg.of("combat.bombard.assignPlasmaScoring.button").with("planet", Arg.raw(PLANET))))
                .isEqualTo("Assign Plasma Scoring Die To " + PLANET);
        assertThat(en(Msg.of("combat.bombard.unassignArgentCommander.button").with("planet", Arg.raw(PLANET))))
                .isEqualTo("Unassign Argent Commander Die from " + PLANET);
        assertThat(en(Msg.of("combat.bombard.assignArgentCommander.button").with("planet", Arg.raw(PLANET))))
                .isEqualTo("Assign Argent Commander Die to " + PLANET);
        assertThat(en(Msg.of("combat.bombard.doneAssigning.button"))).isEqualTo("Done Assigning");

        assertThat(en(p("combat.bombard.summaryPlanet").with("planet", Arg.raw(PLANET))))
                .isEqualTo("### " + P + " BOMBARDMENT of " + PLANET + ":");
        assertThat(en(Msg.of("combat.bombard.summaryDefender")
                        .with("owner", Arg.raw(P))
                        .with("units", Arg.raw("<:inf:4><:inf:4>"))))
                .isEqualTo("-# " + P + " currently has " + "<:inf:4><:inf:4>");
        assertThat(en(Msg.of("combat.bombard.summaryPlasmaScoring"))).isEqualTo("- _Plasma Scoring_ die");
        assertThat(en(Msg.of("combat.bombard.summaryArgentCommander"))).isEqualTo("- Trrakan Aun Zulok die");
    }

    @Test
    void assignHitsTextsMatch() {
        String units = "2 Damaged dreadnoughts";
        String on = " on " + PLANET + ".";
        String in = " in tile " + SYSTEM + ".";
        assertThat(unitLine("combat.assignHits.destroyedOn", units)).isEqualTo(P + " destroyed " + units + on);
        assertThat(unitLine("combat.assignHits.destroyedIn", units)).isEqualTo(P + " destroyed " + units + in);
        assertThat(unitLine("combat.assignHits.removedOn", units)).isEqualTo(P + " removed " + units + on);
        assertThat(unitLine("combat.assignHits.removedIn", units)).isEqualTo(P + " removed " + units + in);
        assertThat(unitLine("combat.assignHits.repairedOn", units)).isEqualTo(P + " repaired " + units + on);
        assertThat(unitLine("combat.assignHits.repairedIn", units)).isEqualTo(P + " repaired " + units + in);
        assertThat(unitLine("combat.assignHits.sustainedOn", units)).isEqualTo(P + " sustained " + units + on);
        assertThat(unitLine("combat.assignHits.sustainedIn", units)).isEqualTo(P + " sustained " + units + in);

        assertThat(en(p("combat.assignHits.destroyedAll").with("system", Arg.raw(SYSTEM))))
                .isEqualTo(P + " destroyed all of their units in " + SYSTEM);
        assertThat(en(p("combat.assignHits.destroyedAllShips").with("system", Arg.raw(SYSTEM))))
                .isEqualTo(
                        P + " destroyed all of their units in " + "the space area of " + SYSTEM
                                + ".\n-# Ground forces that were in space were removed, instead of destroyed. If this is not correct, please resolve it manually.");
        assertThat(en(Msg.of("combat.assignHits.sustainCancelsTwoNes")))
                .isEqualTo("> These SUSTAIN DAMAGE uses cancel 2 hits due to " + "_Non-Euclidean Shielding_" + ".");
        String kryxos = "the Ultimate Evolution III (the Kryxos flagship)";
        assertThat(en(Msg.of("combat.assignHits.sustainCancelsTwo").with("source", Arg.raw(kryxos))))
                .isEqualTo("> These SUSTAIN DAMAGE uses cancel 2 hits due to " + kryxos + ".");
        assertThat(en(Msg.of("combat.assignHits.refreshedAfterError")))
                .isEqualTo("Encountered error. The buttons have been refreshed, please try again.");
    }

    private static String unitLine(String key, String units) {
        return en(p(key).with("units", Arg.raw(units))
                .with("holder", Arg.raw(PLANET))
                .with("system", Arg.raw(SYSTEM)));
    }
}
