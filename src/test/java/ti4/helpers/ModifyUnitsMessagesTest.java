package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.tactical.TacticalMessages;
import ti4.testUtils.BaseTi4Test;

/**
 * Byte-identity oracles for the movement, landing and retreat texts of ButtonHelperModifyUnits. Each assertion copies
 * the string-building expression the class used before it moved to tactical.* keys, and compares it with the English
 * rendering, with Fog of War off and on where a player is named.
 */
class ModifyUnitsMessagesTest extends BaseTi4Test {

    private static final String SYSTEM = "Jord/Sol (001)";
    private static final String PLANET = "Jord";

    private Game game;
    private Player player;
    private Player other;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("modifyunits");
        player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
        other = game.addPlayer("cabal-user", "cabal-user");
        other.setFaction("cabal");
        other.setColor("red");
    }

    private String en(Msg msg) {
        return TacticalMessages.render(msg, SupportedLanguage.EN, game);
    }

    private void inBothFogModes(Runnable check) {
        game.setFowMode(false);
        check.run();
        game.setFowMode(true);
        check.run();
        game.setFowMode(false);
    }

    @Test
    void removalTextsMatch() {
        assertThat(en(TacticalActionMessages.removeUnitButton("Infantry", SYSTEM, null)))
                .isEqualTo("Infantry" + " from " + SYSTEM + " In Space");
        assertThat(en(TacticalActionMessages.removeUnitButton("Infantry", SYSTEM, PLANET)))
                .isEqualTo("Infantry" + " from " + SYSTEM + " On " + PLANET);
        for (String holder : List.of("space", "jord")) {
            assertThat(en(TacticalActionMessages.captureUnitButton("Fighter", SYSTEM, holder)))
                    .isEqualTo("Fighter" + " from " + SYSTEM + " "
                            + ("space".equals(holder) ? "in Space" : "on " + StringUtils.capitalize(holder)));
            inBothFogModes(() -> {
                assertThat(en(TacticalActionMessages.removedUnit(player, "blue", "fighter", holder, SYSTEM)))
                        .isEqualTo(player.getRepresentationNoPing() + " removed 1 " + "blue" + " " + "fighter"
                                + " from "
                                + ("space".equals(holder)
                                        ? "the space area of"
                                        : StringUtils.capitalize(holder) + ", in")
                                + " tile " + SYSTEM + ".");
                assertThat(en(TacticalActionMessages.capturedUnit(player, "fighter", holder, SYSTEM, other)))
                        .isEqualTo(player.getRepresentationNoPing() + " removed 1 " + "fighter" + " from "
                                + ("space".equals(holder)
                                        ? "the space area of"
                                        : StringUtils.capitalize(holder) + ", in")
                                + " tile " + SYSTEM + "; it has been captured by " + other.getRepresentation() + ".");
            });
        }
    }

    @Test
    void infiltrateTextsMatch() {
        inBothFogModes(() -> {
            for (int pdsAmount : List.of(0, 1, 2)) {
                for (int sdAmount : List.of(0, 1, 2)) {
                    assertThat(en(TacticalActionMessages.infiltrated(player, pdsAmount, sdAmount, PLANET)))
                            .isEqualTo(player.getRepresentationNoPing() + " replaced " + pdsAmount + " PDS and "
                                    + StringHelper.pluralize(sdAmount, "space dock") + " on " + PLANET
                                    + " with their own unit" + (pdsAmount + sdAmount == 1 ? "" : "s") + ".");
                }
            }
            assertThat(en(TacticalActionMessages.infiltrateBuild(player, PLANET)))
                    .isEqualTo(player.getRepresentationNoPing()
                            + ", if you just replaced a space dock, you may now use the button below to build using your PRODUCTION value on "
                            + PLANET + ".");
        });
    }

    @Test
    void retreatTextsMatch() {
        assertThat(en(TacticalActionMessages.retreatToButton(SYSTEM))).isEqualTo("Retreat to " + SYSTEM);
        for (int x : List.of(1, 2)) {
            assertThat(en(TacticalActionMessages.retreatGroundButton("infantry", x, PLANET)))
                    .isEqualTo("Retreat " + x + " Infantry on " + PLANET);
            assertThat(en(TacticalActionMessages.retreatGroundButton("mech", x, PLANET)))
                    .isEqualTo("Retreat " + StringHelper.pluralize(x, "Mech") + " on " + PLANET);
            assertThat(en(TacticalActionMessages.retreatGroundButton("pds", x, PLANET)))
                    .isEqualTo("Retreat " + StringHelper.pluralize(x, "PDS") + " on " + PLANET);
            assertThat(en(TacticalActionMessages.retreatGroundButton("spacedock", x, PLANET)))
                    .isEqualTo("Retreat " + StringHelper.pluralize(x, "Spacedock") + " on " + PLANET);
        }
        assertThat(en(Msg.of("tactical.retreat.done.button"))).isEqualTo("Done Retreating troops");
        inBothFogModes(() -> {
            assertThat(en(TacticalActionMessages.retreatedGround(player, 2, "infantry", PLANET, SYSTEM)))
                    .isEqualTo(player.getFactionEmojiOrColor() + " retreated " + 2 + " " + "infantry" + " on " + PLANET
                            + " to " + SYSTEM + ".");
            assertThat(en(TacticalActionMessages.retreatedGroundMirror(player, 1, "mech", "jord")))
                    .isEqualTo(player.getRepresentationNoPing() + " retreated " + 1 + " " + "mech" + " on " + "jord"
                            + ".");
            assertThat(en(TacticalActionMessages.factionEmoji("tactical.retreat.feint", player)))
                    .isEqualTo(
                            player.getFactionEmoji()
                                    + " did not place a command token in system they retreated to due to the _Feint_ action card.");
        });
    }

    @Test
    void landingTextsMatch() {
        assertThat(en(Msg.of("tactical.landing.finished")))
                .isEqualTo("Landed troops. Use buttons to decide if you wish to build or finish the activation.");
        inBothFogModes(() -> {
            assertThat(en(TacticalActionMessages.combatOrCoexistence(player, PLANET)))
                    .isEqualTo(
                            player.getRepresentation()
                                    + " the bot is unsure if a combat should occur on " + PLANET
                                    + " or if you wish to allow coexisting (or be forced into). Please inform it with the buttons.\n\n");
            assertThat(en(TacticalActionMessages.offerCoexistence(other, PLANET)))
                    .isEqualTo(other.getRepresentation()
                            + " if you wish to enter coexistence on " + PLANET
                            + " please tell the bot with the buttons.\n\n");
            for (int mechCount : List.of(1, 2, 3)) {
                assertThat(en(TacticalActionMessages.keleresMech(player, mechCount)))
                        .isEqualTo(player.getRepresentationUnfogged()
                                + ", you must pay 1 influence" + (mechCount > 1 ? ", " + mechCount + " times," : "")
                                + " due to "
                                + (mechCount == 1 ? "a" : mechCount) + " Omniopiare"
                                + (mechCount == 1 ? "s" : "tis") + " (Keleres mech" + (mechCount == 1 ? "" : "s")
                                + ").");
            }
            assertThat(en(TacticalActionMessages.unfogged("tactical.landing.returnFighters", player)))
                    .isEqualTo(
                            player.getRepresentation(true, true)
                                    + " you may use this button to return fighters to space after combat concludes. This only needs to be done once.");
            assertThat(en(TacticalActionMessages.convertedFighter(player, PLANET)))
                    .isEqualTo(player.getRepresentation() + " converted 1 Fighter into 1 Infantry on " + PLANET + ".");
        });
        assertThat(en(TacticalActionMessages.convertFighterButton(PLANET)))
                .isEqualTo("Convert 1 Fighter to Infantry on " + PLANET);
        Map<String, String> labels = Map.of(
                "tactical.landing.engageInCombat.button", "Engage in Combat",
                "tactical.landing.enterCoexistence.button", "Enter Into Coexistence",
                "tactical.landing.coexistence.button", "Coexistence",
                "tactical.landing.combat.button", "Combat",
                "tactical.landing.choosePlanetsToExhaust", "Please choose the planets you wish to exhaust.",
                "tactical.landing.returnFighters.button", "Return Fighters to Space",
                "common.deleteTheseButtons.button", "Delete These Buttons");
        labels.forEach((key, old) -> assertThat(en(Msg.of(key))).as(key).isEqualTo(old));
    }
}
