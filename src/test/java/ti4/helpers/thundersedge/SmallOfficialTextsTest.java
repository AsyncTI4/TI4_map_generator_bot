package ti4.helpers.thundersedge;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the Ral Nel commander, Yssaril hero, Trade Station, Thunder's Edge placement, round summary and ping
 * interval texts, written as the old English expressions.
 */
class SmallOfficialTextsTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void ralNelAndYssarilMatch() {
        assertThat(en(Msg.of("faction.ralnelCommander.noRetreat")))
                .isEqualTo("## There are no valid systems to retreat to!");
        assertThat(en(Msg.of("faction.ralnelCommander.using").with("player", P)))
                .isEqualTo(
                        P
                                + ", is using Watchful Ojz, the Ral Nel commander, to immediately retreat 2 ships (and maybe transport).\nReminder: You need a valid retreat location before you can announce retreats and use this commander, but after you clear that hurdle, the system this commander retreats to does not have to follow a conventionally valid retreat path.");
        assertThat(en(Msg.of("faction.ralnelCommander.chooseSystem").with("player", P)))
                .isEqualTo(P + ", please choose which system you wish to move units to.");
        assertThat(en(Msg.of("common.applicableRiftRetreatingUnitsBeforeChoosing")
                        .with("player", P)))
                .isEqualTo(
                        "## " + P
                                + ", if applicable, use this button to rift retreating units __before__ choosing where to retreat. It needs to be before you actually select where to retreat.");
        assertThat(en(Msg.of("combat.retreat.riftUnits.button"))).isEqualTo("Rift Units");
        String card = "Sabotage";
        assertThat(en(Msg.of("faction.yssaril.hero.take.button").with("card", card)))
                .isEqualTo("Take " + card);
        assertThat(en(Msg.of("faction.yssaril.hero.reject.button").with("card", card)))
                .isEqualTo("Reject " + card + " and Force Discard");
        assertThat(en(Msg.of("faction.yssaril.hero.offered")
                        .with("player", P)
                        .with("offerer", "Sol")
                        .with("card", card)))
                .isEqualTo(
                        P + " " + "Sol" + " has offered you the action card " + card
                                + " for Kyver, Blade and Key, the Yssaril hero. Use buttons to accept it, or to reject it and force them to discard 3 random action cards.");
        assertThat(en(Msg.of("faction.yssaril.ministerOfPolicy").with("player", ":yssaril:")))
                .isEqualTo(":yssaril:" + " is drawing their _Minister of Policy_ action card.");
        assertThat(en(Msg.of("faction.yssaril.hero.rejected").with("player", P)))
                .isEqualTo(
                        P
                                + " Kyver, Blade and Key, the Yssaril hero, has rejected your offering and so is forcing you to discard 3 random action cards. The action cards have been automatically discarded.");
    }

    @Test
    void tradeStationAndThundersEdgeMatch() {
        assertThat(en(Msg.of("planet.tradeStation.none").with("player", P)))
                .isEqualTo(P + ", you have no readied space stations.");
        for (int c : new int[] {0, 1, 3}) {
            assertThat(en(Msg.of("planet.tradeStation.choose").with("player", P).with("count", c)))
                    .isEqualTo(P + ", please choose the space station you wish to exhaust to wash your commodit"
                            + (c == 1 ? "y" : "ies")
                            + ". A reminder that the space station must be readied in order to exhaust it this way.");
            assertThat(en(Msg.of("planet.tradeStation.used")
                            .with("player", P)
                            .with("station", "Oluz")
                            .with("count", c)))
                    .isEqualTo(P + " exhausted " + "Oluz" + ", washing their commodit" + (c == 1 ? "y" : "ies") + ".");
        }
        assertThat(en(Msg.of("common.teGeneral.stationAcquired")
                        .with("player", P)
                        .with("station", "Oluz")))
                .isEqualTo(P + " acquired control of the " + "Oluz" + " space station.");
        assertThat(en(Msg.of("common.teGeneral.thundersEdge.chooseSystem").with("player", P)))
                .isEqualTo(P + ", please choose which system you wish to place Thunder's Edge in.");
        // The old text doubled a word: "you are placing place Thunder's Edge".
        assertThat(en(Msg.of("common.teGeneral.thundersEdge.choosePlayer")
                        .with("player", P)
                        .with("tile", "305")
                        .with("count", 2)))
                .isEqualTo(P + ", you are placing Thunder's Edge in " + "305" + "."
                        + "\nYou must select one of the players with the most completed expeditions to place " + 2
                        + " infantry on Thunder's Edge.");
        assertThat(en(Msg.of("common.teGeneral.thundersEdge.placed")
                        .with("tile", "305")
                        .with("count", 2)
                        .with("player", "Sol")))
                .isEqualTo("Placed Thunder's Edge in " + "305" + " and added " + 2 + " " + "Sol" + " infantry.");
        assertThat(en(Msg.of("common.teGeneral.thundersEdge.ability.button")))
                .isEqualTo("Use Thunder Edge's legendary ability");
    }

    @Test
    void roundSummaryAndPingIntervalMatch() {
        assertThat(en(Msg.of("game.roundSummary.create.button").with("round", 3)))
                .isEqualTo("Create round 3 summary");
        assertThat(en(Msg.of("game.roundSummary.edit.button").with("round", 3))).isEqualTo("Edit round 3 summary");
        assertThat(en(Msg.of("game.roundSummary.modal.placeholder")))
                .isEqualTo("Edit your round summary here. Or, leave blank to delete it");
        assertThat(en(Msg.of("game.roundSummary.modal.title").with("round", "3")))
                .isEqualTo("End of Round " + "3" + " Summary");
        assertThat(en(Msg.of("game.roundSummary.modal.label"))).isEqualTo("Edit summary");
        assertThat(en(Msg.of("game.roundSummary.stored").with("player", ":sol:")))
                .isEqualTo(":sol:" + " stored a round summary.");
        for (boolean gm : new boolean[] {true, false}) {
            assertThat(en(Msg.of("game.roundSummary.storedNotice").with("gm", gm ? "yes" : "no")))
                    .isEqualTo((gm ? "GM" : "A player") + " has stored a round summary.");
        }
        assertThat(en(Msg.of("common.pingInterval.choose").with("user", P).with("interval", "8")))
                .isEqualTo(P
                        + ", please choose the number of hours you would like the bot to wait before it pings you that it is your turn."
                        + "\nThis will apply to __all__ of your games.\nYour current interval is `" + "8" + "`.");
        assertThat(en(Msg.of("common.pingInterval.off.button"))).isEqualTo("Turn Off");
        assertThat(en(Msg.of("common.pingInterval.error").with("value", "x")))
                .isEqualTo("Error - could not set ping interval to: `" + "x" + "`");
    }
}
