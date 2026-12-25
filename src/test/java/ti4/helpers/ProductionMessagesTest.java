package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.emoji.UnitEmojis;
import ti4.testUtils.BaseTi4Test;

/**
 * Byte-identity oracles for the production texts and Done buttons moved to tactical.* and common.* keys. Each
 * assertion copies the string-building expression the code used before the move and compares it with the English
 * rendering. Where the move changed the English on purpose, the test says so.
 */
class ProductionMessagesTest extends BaseTi4Test {

    private static final String SYSTEM = "Jord/Sol (001)";
    private static final String PLANET = "Jord";

    private Game game;
    private Player player;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("production");
        player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
    }

    private String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    private Msg withPlayer(String key, PlayerForm form) {
        return Msg.of(key).with("player", Arg.player(player, form));
    }

    private void inBothFogModes(Runnable check) {
        game.setFowMode(false);
        check.run();
        game.setFowMode(true);
        check.run();
        game.setFowMode(false);
    }

    @Test
    void doneButtonsKeepTheirLabelsAndIds() {
        for (DoneButtonKind kind : DoneButtonKind.values()) {
            Button legacy = kind.red("factionsol_", "tacticalAction_001");
            Button localized = kind.red("factionsol_", "tacticalAction_001", SupportedLanguage.EN);
            assertThat(localized.getLabel()).isEqualTo(legacy.getLabel()).isEqualTo(kind.label());
            assertThat(localized.getCustomId()).isEqualTo(legacy.getCustomId());
            assertThat(kind.bareRed("", SupportedLanguage.EN).getCustomId())
                    .isEqualTo(kind.bareRed("").getCustomId());
            assertThat(kind.bareBlue("x_", SupportedLanguage.EN).getLabel()).isEqualTo(kind.label());
            // Buttons already posted in live games still resolve by their English label.
            assertThat(DoneButtonKind.legacyKindFromLabel(localized.getLabel())).isEqualTo(kind);
        }
        assertThat(Buttons.doneExhaustingPlanets(SupportedLanguage.EN).getCustomId())
                .isEqualTo(Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS.getCustomId());
        assertThat(Buttons.doneExhaustingPlanetsSpitItOut(SupportedLanguage.EN).getCustomId())
                .isEqualTo(Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT.getCustomId());
        Button finish = Buttons.doneExhaustingPlanetsFinishComponentAction(SupportedLanguage.EN);
        assertThat(finish.getCustomId())
                .isEqualTo(Buttons.DONE_EXHAUSTING_PLANETS_FINISH_COMPONENT_ACTION.getCustomId());
        assertThat(finish.getLabel()).isEqualTo(Buttons.DONE_EXHAUSTING_PLANETS_FINISH_COMPONENT_ACTION.getLabel());
    }

    @Test
    void produceButtonLabelsMatch() {
        int remaining = 3;
        String suffix = " (" + remaining + ")";
        for (String[] pair : List.of(
                new String[] {"tactical.production.produceWarSun.button", "Produce War Sun"},
                new String[] {"tactical.production.produceFlagship.button", "Produce Flagship"},
                new String[] {"tactical.production.produceDreadnought.button", "Produce Dreadnought"},
                new String[] {"tactical.production.produceCarrier.button", "Produce Carrier"},
                new String[] {"tactical.production.produceCruiser.button", "Produce Cruiser"},
                new String[] {"tactical.production.produceDestroyer.button", "Produce Destroyer"})) {
            assertThat(en(Msg.of(pair[0]).with("remaining", String.valueOf(remaining))))
                    .isEqualTo(pair[1] + suffix);
        }
        assertThat(en(Msg.of("tactical.production.produceOneFighter.button"))).isEqualTo("Produce 1 Fighter");
        assertThat(en(Msg.of("tactical.production.produceTwoFighters.button"))).isEqualTo("Produce 2 Fighters");
        for (String[] pair : List.of(
                new String[] {"common.blueReverieTech.place1SpaceDock.button", "Place 1 Space Dock on "},
                new String[] {"common.blueReverieTech.place1PdsOn.button", "Place 1 PDS on "},
                new String[] {"common.argent.infantry.button", "Produce 1 Infantry on "},
                new String[] {"tactical.production.produceTwoInfantryOn.button", "Produce 2 Infantry on "},
                new String[] {"common.argent.mech.button", "Produce Mech on "})) {
            assertThat(en(Msg.of(pair[0]).with("planet", Arg.raw(PLANET)))).isEqualTo(pair[1] + PLANET);
        }
        assertThat(en(Msg.of("tactical.production.produceOneInfantryInSpace.button")))
                .isEqualTo("Produce 1 Infantry in space");
        assertThat(en(Msg.of("tactical.production.produceTwoInfantryInSpace.button")))
                .isEqualTo("Produce 2 Infantry in space");
        assertThat(en(Msg.of("tactical.production.produceMechInSpace.button"))).isEqualTo("Produce Mech in space");
        assertThat(en(Msg.of("tactical.production.resetBuild.button"))).isEqualTo("Reset Build");
        assertThat(en(Msg.of("tactical.production.aiDevelopmentAlgorithm.button")
                        .with("count", "2")))
                .isEqualTo("Exhaust AI Development Algorithm (" + 2 + "r)");
        assertThat(en(Msg.of("tactical.production.bellumGloriosum.button").with("limit", "4")))
                .isEqualTo("Build Up To " + 4 + " Ground Forces and Fighters");
    }

    @Test
    void productionSummaryMatches() {
        inBothFogModes(() -> {
            assertThat(en(withPlayer("tactical.production.summary.firstSpace", PlayerForm.REPRESENTATION_NO_PING)
                            .with("system", Arg.raw(SYSTEM))))
                    .isEqualTo(player.getRepresentationNoPing() + " is producing units in " + SYSTEM
                            + " in the space area.");
            assertThat(en(withPlayer("tactical.production.summary.firstPlanet", PlayerForm.REPRESENTATION_NO_PING)
                            .with("system", Arg.raw(SYSTEM))
                            .with("planet", Arg.raw(PLANET))))
                    .isEqualTo(player.getRepresentationNoPing() + " is producing units in " + SYSTEM + " on the planet "
                            + PLANET + ".");
        });
        assertThat(en(Msg.of("tactical.production.summary.nextSpace").with("system", Arg.raw(SYSTEM))))
                .isEqualTo("And is producing units in " + SYSTEM + " in the space area.");
        assertThat(en(Msg.of("tactical.production.summary.nextPlanet")
                        .with("system", Arg.raw(SYSTEM))
                        .with("planet", Arg.raw(PLANET))))
                .isEqualTo("And is producing units in " + SYSTEM + " on the planet " + PLANET + ".");
        for (int cost : new int[] {0, 1, 2, 15}) {
            String resources = " resource" + (cost == 1 ? "" : "s");
            assertThat(en(Msg.of("tactical.production.summary.cost").with("cost", Arg.count(cost))))
                    .isEqualTo("For a cost of " + cost + resources + ".");
            int units = 5;
            assertThat(en(total("tactical.production.summary.total", units, cost)))
                    .isEqualTo(
                            "Producing a total of " + units + " units for a total cost of " + cost + resources + ".");
            assertThat(en(total("tactical.production.summary.totalProductionLimit", units, cost)
                            .with("limit", "4")))
                    .isEqualTo("Producing a total of " + units + " units (PRODUCTION limit is " + 4 + ")"
                            + " for a total cost of " + cost + resources + ".");
            assertThat(en(total("tactical.production.summary.totalBellumLimit", units, cost)
                            .with("limit", "4")))
                    .isEqualTo("Producing a total of " + units + " units (_Bellum Gloriosum_ limit is " + 4 + ")"
                            + " for a total cost of " + cost + resources + ".");
        }
        assertThat(en(Msg.of("tactical.production.summary.overProductionLimit").with("limit", "4")))
                .isEqualTo("### Warning! Exceeding PRODUCTION limit of " + 4 + "!");
        assertThat(en(Msg.of("tactical.production.summary.overBellumLimit").with("limit", "4")))
                .isEqualTo("### Warning! Exceeding _Bellum Gloriosum_ limit of " + 4 + "!");
    }

    private static Msg total(String key, int units, int cost) {
        return Msg.of(key).with("count", Arg.count(units)).with("cost", Arg.count(cost));
    }

    @Test
    void placedUnitNoticesMatch() {
        String fighter = UnitEmojis.fighter.toString();
        String infantry = UnitEmojis.infantry.toString();
        inBothFogModes(() -> {
            for (boolean placed : new boolean[] {true, false}) {
                String verb = placed ? "placed" : "produced";
                assertThat(en(placedMsg("tactical.production.placed.onPlanet", placed, "2", infantry)
                                .with("planet", Arg.raw(PLANET))))
                        .isEqualTo(player.getRepresentation() + " " + verb + " " + 2 + " " + infantry + " on " + PLANET
                                + ".");
                assertThat(en(placedMsg("tactical.production.placed.inSpaceArea", placed, "2", infantry)
                                .with("system", Arg.raw(SYSTEM))))
                        .isEqualTo(player.getRepresentation() + " " + verb + " " + 2 + " " + infantry
                                + " in the space area of " + SYSTEM + ".");
                assertThat(en(placedMsg("tactical.production.placed.inSystem", placed, "2", fighter)
                                .with("system", Arg.raw(SYSTEM))))
                        .isEqualTo(
                                player.getRepresentation() + " " + verb + " 2 " + fighter + " in tile " + SYSTEM + ".");
            }
            // Single units used to read "produced a <emoji>"; they now read "produced 1 <emoji>".
            assertThat(en(placedMsg("tactical.production.placed.inSystem", false, "1", fighter)
                            .with("system", Arg.raw(SYSTEM))))
                    .isEqualTo(player.getRepresentation() + " produced 1 " + fighter + " in tile " + SYSTEM + ".");
            // Structures placed in a planet's system. These notices used to start with a capital "Placed" after the
            // mention, and the Mirveda PDS used to say "space dock" in the Construction notice; it now names the PDS.
            assertThat(en(withPlayer("tactical.production.placed.inPlanetSystem", PlayerForm.REPRESENTATION)
                            .with("count", "1")
                            .with("unit", Arg.raw(UnitEmojis.pds.toString()))
                            .with("planet", Arg.raw(PLANET))))
                    .isEqualTo(player.getRepresentation() + " placed 1 " + UnitEmojis.pds + " in the space area of the "
                            + PLANET + " system.");
        });
    }

    @Test
    void commandTokenAllocationMatches() {
        String initial = "3/3/2";
        String fin = "4/3/3";
        int gain = 2;
        String withGain = fin + ". You gained a net total of " + StringHelper.pluralize(gain, "command token");
        inBothFogModes(() -> {
            String rep = player.getRepresentationNoPing();
            assertThat(en(allocation("tactical.done.tokens.redistributed", initial, fin, false, 0)))
                    .isEqualTo(rep + ", your initial command token allocation was " + initial
                            + ". Your final command token allocation is " + fin + ".");
            assertThat(en(allocation("tactical.done.tokens.redistributed", initial, fin, true, gain)))
                    .isEqualTo(rep + ", your initial command token allocation was " + initial
                            + ". Your final command token allocation is " + withGain + ".");
            // The final-only notice used to say "command tokens allocation"; it now says "command token allocation".
            assertThat(en(allocation("tactical.done.tokens.final", initial, fin, true, 1)))
                    .isEqualTo(rep + ", your final command token allocation is " + fin + ". You gained a net total of "
                            + StringHelper.pluralize(1, "command token") + ".");
            for (int properGain : new int[] {1, 3}) {
                // The old text said "bot thinks"; it now says "the bot thinks".
                assertThat(en(withPlayer("tactical.done.tokens.expectedGain", PlayerForm.UNFOGGED)
                                .with("count", Arg.count(properGain))
                                .with("reasons", Arg.raw("**Versatile**"))))
                        .isEqualTo(player.getRepresentationUnfogged()
                                + ", heads up, the bot thinks you should have gained "
                                + (properGain == 1 ? "only " : "")
                                + StringHelper.pluralize(properGain, "command token") + " due to " + "**Versatile**"
                                + ".");
            }
        });
        for (boolean custodians : new boolean[] {true, false}) {
            String url = "https://discord.com/channels/1/2";
            assertThat(en(Msg.of("tactical.done.homeworkReminder")
                            .with("agenda", custodians ? "yes" : "no")
                            .with("url", Arg.raw(url))))
                    .isEqualTo("## Remember to click \"Ready for " + (custodians ? "Agenda" : "Strategy Phase")
                            + "\" when done with homework!\n" + url);
        }
    }

    private Msg allocation(String key, String initial, String fin, boolean showGain, int gain) {
        return withPlayer(key, PlayerForm.REPRESENTATION_NO_PING)
                .with("initial", Arg.raw(initial))
                .with("final", Arg.raw(fin))
                .with("showGain", showGain ? "yes" : "no")
                .with("gain", Arg.count(gain));
    }

    private Msg placedMsg(String key, boolean placed, String count, String unit) {
        return withPlayer(key, PlayerForm.REPRESENTATION)
                .with("placed", placed ? "yes" : "no")
                .with("count", count)
                .with("unit", Arg.raw(unit));
    }
}
