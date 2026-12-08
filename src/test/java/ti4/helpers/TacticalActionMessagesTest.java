package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.emoji.UnitEmojis;
import ti4.service.tactical.TacticalMessages;
import ti4.testUtils.BaseTi4Test;

/**
 * Byte-identity oracles for the tactical action texts in ButtonHelperTacticalAction. Each assertion copies the
 * string-building expression the class used before it moved to tactical.* keys, and compares it with the English
 * rendering. Player forms change in a private game, so the player cases run with Fog of War off and on.
 */
class TacticalActionMessagesTest extends BaseTi4Test {

    private Game game;
    private Player player;
    private Player other;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("tactical");
        player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
        other = game.addPlayer("hacan-user", "hacan-user");
        other.setFaction("hacan");
        other.setColor("yellow");
    }

    private String en(Msg msg) {
        return TacticalMessages.render(msg, SupportedLanguage.EN, game);
    }

    // PlayerForm.FACTION_EMOJI renders fogSafeEmoji(): the faction emoji outside fog, the color chip in fog.
    private void inBothFogModes(Runnable check) {
        game.setFowMode(false);
        check.run();
        game.setFowMode(true);
        check.run();
        game.setFowMode(false);
    }

    @Test
    void representationTextsMatch() {
        Map<String, String> texts = Map.ofEntries(
                Map.entry(
                        "tactical.end.miniaturization",
                        ", you may use _Miniaturization_ to land any of your structures in the space area onto planets you control in this system."),
                Map.entry(
                        "tactical.end.wingTransfer",
                        ", you may use _Wing Transfer_ to move ships (and things they transport) between the active system and any adjacent system with only your units and your command tokens."),
                Map.entry(
                        "tactical.end.emphidia",
                        ", you may use the button to explore a planet using _The Crown of Emphidia_."),
                Map.entry("scs.production.promptUnits", " Use the buttons to produce units. "),
                Map.entry(
                        "scs.production.productionBiomes",
                        ", you have the Production Biomes space dock unit upgrade, and so may spend a command token to gain 4 trade goods that you can spend on this build."
                                + " If you do, you will also choose another player, who will gain 2 trade goods."),
                Map.entry(
                        "tactical.afterMove.guildAgents",
                        " use this button to resolve the ability of your Guild Agents."),
                Map.entry("tactical.afterMove.voidwatchTriggered", ", your _Voidwatch_ has been triggered."),
                Map.entry(
                        "tactical.afterMove.voidwatchOweUnknown",
                        ", you owe a promissory note to the player with units here."),
                Map.entry("tactical.activation.unitsPresent", " has units in the system."),
                Map.entry(
                        "tactical.activation.harnessEnergy",
                        ", you activated an anomaly, and so could now play _Harness Energy_."),
                Map.entry(
                        "tactical.activation.rally",
                        ", you activated a system containing another player's ships. You may now play _Rally_."),
                Map.entry(
                        "tactical.activation.wingTransfer",
                        ", you can use this button to place command tokens down via _Wing Transfer_."),
                Map.entry("tactical.activation.wavelength", ", please resolve a _Wavelength_ exploration."),
                Map.entry("tactical.activation.scanlink", ", please resolve _Scanlink Drone Network_."),
                Map.entry(
                        "tactical.activation.flipBreach",
                        ", you may use the buttons to flip the Breach in the active system."),
                Map.entry(
                        "tactical.activation.nanoLink",
                        ", you may use _Nano-Link Permit_ to move your structures from adjacent systems that do not contain your command tokens onto planets you control in this system."),
                Map.entry(
                        "tactical.activation.courierTransport",
                        ", you may use _Courier Transport_ to move your structures from adjacent systems that do not contain your command tokens onto planets you control in this system."));
        inBothFogModes(() ->
                texts.forEach((key, tail) -> assertThat(en(TacticalActionMessages.representation(key, player)))
                        .as(key)
                        .isEqualTo(player.getRepresentation() + tail)));
    }

    @Test
    void otherPlayerFormsMatch() {
        inBothFogModes(() -> {
            assertThat(en(TacticalActionMessages.unfogged("tactical.end.warfareDone", player)))
                    .isEqualTo(player.getRepresentationUnfogged()
                            + ", your **Warfare** action is finished, you may redistribute your command tokens again.");
            assertThat(en(TacticalActionMessages.unfogged("tactical.end.endTurn", player)))
                    .isEqualTo(player.getRepresentationUnfogged() + ", use buttons to end turn, or do another action.");
            assertThat(en(TacticalActionMessages.unfogged("tactical.afterMove.voidwatchChoose", player)))
                    .isEqualTo(player.getRepresentationUnfogged()
                            + ", you have triggered _Voidwatch_. Please choose the promissory note you wish to send.");
            assertThat(en(TacticalActionMessages.unfogged("tactical.activation.awaken", player)))
                    .isEqualTo(player.getRepresentationUnfogged()
                            + ", you can use these buttons to change an infantry into a PDS using _Awaken_.");
            assertThat(en(TacticalActionMessages.factionEmoji("tactical.start.notActive", player)))
                    .isEqualTo("## " + player.fogSafeEmoji() + " is not the active player.");
            assertThat(en(TacticalActionMessages.factionEmoji("tactical.start.noTacticTokens", player)))
                    .isEqualTo(player.fogSafeEmoji() + " does not have any command tokens in their tactic pool.");
            assertThat(en(TacticalActionMessages.noPing("tactical.activation.chooseFirstSystem", player)))
                    .isEqualTo(player.getRepresentationNoPing()
                            + ", please choose the first system you wish to move from.");
            for (boolean yssaril : List.of(false, true)) {
                assertThat(en(TacticalActionMessages.empyreanAgent(player, yssaril)))
                        .isEqualTo(player.getRepresentationUnfogged() + ", use button to exhaust "
                                + (yssaril ? "Clever Clever " : "")
                                + "Acamar, the Empyrean" + (yssaril ? "/Yssaril" : "")
                                + " agent.");
            }
            assertThat(en(TacticalActionMessages.voidwatchOwe(player, other)))
                    .isEqualTo(player.getRepresentation()
                            + ", you owe a promissory note to " + other.getRepresentation()
                            + " from triggering _Voidwatch_.");
            String agent = "I48S, the L1Z1X agent";
            assertThat(en(TacticalActionMessages.l1z1xAgent(player, agent)))
                    .isEqualTo(player.getRepresentationUnfogged() + ", you can use buttons to resolve " + agent
                            + ", if you so wish.");
        });
    }

    @Test
    void buildTextsMatch() {
        for (int value : List.of(0, 3)) {
            assertThat(en(Msg.of("scs.production.value").with("value", String.valueOf(value))) + "\n")
                    .isEqualTo("You have " + value + " PRODUCTION value in this system.\n");
        }
        assertThat(en(TacticalActionMessages.cabalCommander(
                                UnitEmojis.fighter.toString(), UnitEmojis.infantry.toString()))
                        + "\n")
                .isEqualTo(
                        "You also have That Which Molds Flesh, the Vuil'raith commander, which allows you to produce 2 "
                                + UnitEmojis.fighter + "/" + UnitEmojis.infantry
                                + " that don't count towards PRODUCTION limit.\n");
        assertThat(en(Msg.of("tactical.build.prophecy")) + "\n")
                .isEqualTo(
                        "Reminder that you have _Prophecy of Ixth_ and should produce at least 2 fighters if you wish to keep it. Its removal is not automated.\n");
    }

    @Test
    void spaceCannonTextsMatch() {
        String title = "### Space Cannon Offense " + UnitEmojis.pds + "\n";
        assertThat(en(TacticalActionMessages.spaceCannonTitle(UnitEmojis.pds.toString())) + "\n")
                .isEqualTo(title);
        for (int count : List.of(1, 2, 3)) {
            assertThat(en(TacticalActionMessages.spaceCannonPlayerCount(count)))
                    .isEqualTo("There " + (count == 1 ? "is " : "are ")
                            + StringHelper.pluralize(count, "player")
                            + " with Space Cannon Offense coverage in this system.\n"
                            + "Please resolve those before continuing, or float the window if irrelevant.");
        }
        String system = "Jord (Sol)";
        String position = "305";
        inBothFogModes(() -> assertThat(en(TacticalActionMessages.spaceCannonCoverage(other, system, position)))
                .isEqualTo(other.getRepresentationUnfogged() + ", you have SPACE CANNON coverage in " + system + "("
                        + position + "), use buttons to resolve:"));
        for (boolean neutral : List.of(true, false)) {
            String owner = neutral ? "The neutral units have" : "A dummy player has";
            assertThat(en(TacticalActionMessages.dummySpaceCannonCoverage(neutral, system, position)))
                    .isEqualTo(owner + " SPACE CANNON coverage in " + system + " (" + position
                            + "). Use the button to roll for them:");
        }
        assertThat(en(Msg.of("tactical.spaceCannon.decline.button"))).isEqualTo("Decline PDS");
        assertThat(en(Msg.of("tactical.spaceCannon.roll.button"))).isEqualTo("Roll Space Cannon Offense");
    }

    @Test
    void activationTextsMatch() {
        String system = "Jord (Sol)";
        inBothFogModes(() -> {
            assertThat(en(TacticalActionMessages.activated(player, system)))
                    .isEqualTo(player.getRepresentationNoPing() + " activated " + system + ".");
            assertThat(en(TacticalActionMessages.activationFogNotice(other, system, player)))
                    .isEqualTo(other.getRepresentationUnfogged() + " - System " + system + " has been activated by "
                            + player.getFactionEmojiOrColor() + ".");
            for (int dice : List.of(1, 2)) {
                assertThat(en(TacticalActionMessages.spaceCannonDice(other, dice)))
                        .isEqualTo(other.getRepresentationNoPing() + " (" + dice + (dice == 1 ? " die)" : " dice)"));
            }
            String mentions = other.getRepresentationNoPing() + " (2 dice), " + player.getRepresentationNoPing();
            for (int totalDice : List.of(0, 1, 3)) {
                for (int mentionCount : List.of(1, 2)) {
                    StringBuilder old = new StringBuilder();
                    old.append(player.getRepresentationNoPing())
                            .append(" the activated system is in range of SPACE CANNON units owned by ")
                            .append(mentions);
                    if (mentionCount > 1 && totalDice > 0) {
                        old.append(", for a total of ").append(totalDice).append(totalDice == 1 ? " die" : " dice");
                    }
                    old.append(".");
                    String total = mentionCount > 1 && totalDice > 0
                            ? en(TacticalActionMessages.spaceCannonTotal(totalDice))
                            : "";
                    assertThat(en(TacticalActionMessages.spaceCannonRange(player, mentions, total)))
                            .isEqualTo(old.toString());
                }
            }
        });
        String summary = "2 <:dd:1> (capacity 0/0)";
        assertThat("\n" + en(TacticalActionMessages.activeSystemFleet(summary)))
                .isEqualTo("\n-# Active system: " + summary);
    }

    @Test
    void startTextsMatch() {
        assertThat(en(Msg.of("tactical.start.chooseRing")))
                .isEqualTo(
                        "Doing a tactical action. Please choose the ring of the map that the system you wish to activate is located in.");
        String nearby = "Doing a tactical action. Please choose the system you wish to activate. ";
        assertThat(en(Msg.of("tactical.start.chooseNearbySystem")))
                .isEqualTo(nearby + "Showing systems at distance 0.");
        assertThat(en(Msg.of("tactical.start.chooseNearbyOrAdjacentSystem")))
                .isEqualTo(nearby + "Showing systems within 1 tile.");
        assertThat(en(Msg.of("tactical.start.chooseSystem")))
                .isEqualTo("Doing a tactical action. Please choose the system you wish to activate.");
        for (int distance : List.of(1, 2, 7)) {
            assertThat(en(TacticalActionMessages.tilesAwayButton(distance)))
                    .isEqualTo("Get Tiles " + distance + " Spaces Away");
        }
        assertThat(en(Msg.of("tactical.start.farAway.button"))).isEqualTo("Get Tiles Far Far Away");
    }

    @Test
    void buttonLabelsMatch() {
        for (boolean active : List.of(true, false)) {
            String label = active ? "inactive" : "active";
            assertThat(en(TacticalActionMessages.flipBreachButton(active))).isEqualTo("Flip breach to " + label);
        }
        assertThat(en(TacticalActionMessages.takeActionCardButton("yellow"))).isEqualTo("Take AC from " + "yellow");
        Map<String, String> labels = Map.ofEntries(
                Map.entry("tactical.end.emphidia.button", "Use Crown of Emphidia To Explore"),
                Map.entry("tactical.end.redistribute.button", "Redistribute Command Tokens"),
                Map.entry("tactical.activation.nanoLink.button", "Play Nano-Link Permit"),
                Map.entry("tactical.activation.courierTransport.button", "Use Courier Transport"),
                Map.entry("common.noThanks.button", "No Thanks"),
                Map.entry("combat.unitPick.removeAllShips.button", "Remove All Ships"),
                Map.entry("combat.unitPick.removeAllUnits.button", "Remove All Units"),
                Map.entry("tactical.units.doneRemoving.button", "Done removing units"),
                Map.entry("tactical.units.moveAll.button", "Move All Units"),
                Map.entry("tactical.units.doneWithSystem.button", "Done Moving Units From This System"),
                Map.entry("tactical.units.undoAll.button", "Undo All"));
        labels.forEach((key, old) -> assertThat(en(Msg.of(key))).as(key).isEqualTo(old));
    }
}
