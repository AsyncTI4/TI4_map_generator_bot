package ti4.service.combat;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.StringHelper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the notes around a combat roll in CombatRollService moved to combat.notes.* keys. Each expected value is
 * the English string the code built before the move, written as the old expression.
 */
class CombatRollNotesTextTest extends BaseTi4Test {

    private static final String P = "<:sol:1>";
    private static final String UNIT = "Destroyer";
    private static final int[] COUNTS = {0, 1, 2, 3, 12};

    private static String en(Msg msg) {
        return Texts.getBean().build(msg, SupportedLanguage.EN);
    }

    private static String en(String key, int count) {
        return en(Msg.of(key).with("player", Arg.raw(P)).with("count", Arg.count(count)));
    }

    private static String enUnit(String key, int count) {
        return en(Msg.of(key)
                .with("player", Arg.raw(P))
                .with("count", Arg.count(count))
                .with("unit", Arg.raw(UNIT)));
    }

    @Test
    void errorNoticesMatch() {
        assertThat(en(Msg.of("combat.notes.noBombardmentTarget")))
                .isEqualTo(
                        "No valid bombardment target found. Please assign bombardment to a planet using the buttons and try again.");
        assertThat(en(Msg.of("common.cannotFindPlanetTile")
                        .with("planet", Arg.raw("jord"))
                        .with("tile", Arg.raw("101"))))
                .isEqualTo("Cannot find the planet " + "jord" + " on tile " + "101" + ".");
        assertThat(en(Msg.of("combat.notes.spaceCannonNeedsPlanet").with("tile", Arg.raw("101"))))
                .isEqualTo("Planet needs to be specified to fire SPACE CANNON against ships on tile " + "101" + ".");
        assertThat(en(Msg.of("combat.notes.noUnits")
                        .with("place", Arg.spaceOrPlanet(false))
                        .with("planet", Arg.raw("Jord"))
                        .with("tile", Arg.raw("101"))
                        .with("color", Arg.raw("red"))
                        .with("player", Arg.raw(P))
                        .with("type", Arg.raw("combatround"))))
                .isEqualTo("There are no units in " + "Jord" + " on tile " + "101" + " for player " + "red" + " " + P
                        + " for the combat roll type " + "combatround" + "\n"
                        + "Ping bothelper if this seems to be in error.");
    }

    @Test
    void articlesOfWarNoticesMatch() {
        assertThat(en(Msg.of("combat.notes.articlesOfWar.naazMech")))
                .isEqualTo("Skipping Z-Grav Eidolon (Naaz-Rokha mech) combat rolls due to _Articles of War_.");
        assertThat(en(Msg.of("combat.notes.articlesOfWar.xxchaMech")))
                .isEqualTo("Skipping Indomitus (Xxcha mech) SPACE CANNON rolls due to _Articles of War_.");
        assertThat(en(Msg.of("combat.notes.articlesOfWar.l1z1xMech")))
                .isEqualTo("Skipping Annihilator (L1Z1X mech) BOMBARDMENT rolls due to _Articles of War_.");
    }

    @Test
    void dragonBombardmentMatches() {
        String planet = "Jord";
        for (int h : COUNTS) {
            assertThat(en(Msg.of("combat.notes.dragonBombardment")
                            .with("player", Arg.raw(P))
                            .with("count", Arg.count(h))
                            .with("planet", Arg.raw(planet))))
                    .isEqualTo(P + ", please assign the Dragon BOMBARDMENT hit" + (h == 1 ? "" : "s") + " on " + planet
                            + ".");
            assertThat(en(Msg.of("combat.notes.dragonBombardmentForDummy")
                            .with("player", Arg.raw(P))
                            .with("count", Arg.count(h))
                            .with("planet", Arg.raw(planet))))
                    .isEqualTo(P + ", please assign the Dragon BOMBARDMENT hit" + (h == 1 ? "" : "s")
                            + " for the dummy player on " + planet + ".");
        }
    }

    @Test
    void rollModifierNotesMatch() {
        assertThat(en(Msg.of("combat.notes.arcSecundusRepaired")))
                .isEqualTo("Repaired the Arc Secundus at start of this combat round with its ability.");
        assertThat(en(Msg.of("combat.notes.eidolonMaximumRepaired")))
                .isEqualTo("The Eidolon Maximum self-repaired at the start of this combat round.");
        assertThat(en(Msg.of("combat.notes.supercharge")))
                .isEqualTo("Applied +2 to the rolls of 1 unit with _Supercharge_.");
        for (int boost : new int[] {1, 2, 3}) {
            assertThat(en(Msg.of("combat.notes.gravleash").with("modifier", Arg.count(boost))))
                    .isEqualTo("Applied +" + boost + " to the rolls of 1 unit with _Gravleash Maneuvers_.");
        }
    }

    @Test
    void rerollNotesMatch() {
        for (int n : COUNTS) {
            assertThat(en("combat.notes.taZernRerollHits", n))
                    .isEqualTo("Rerolling " + n + " hit" + (n == 1 ? "" : "s")
                            + " due to Ta Zern, the Jol-Nar Commander:");
            assertThat(en("combat.notes.taZernRerollMisses", n))
                    .isEqualTo("Rerolling " + n + " miss" + (n == 1 ? "" : "es")
                            + " due to Ta Zern, the Jol-Nar Commander:");
            // The old code appended ": " and the roll; the key keeps the colon and the code adds the space.
            assertThat(en("combat.notes.munitionsReserve", n))
                    .isEqualTo("**Munitions Reserve** rerolling " + n + " miss" + (n == 1 ? "" : "es") + ":");
        }
    }

    @Test
    void thalnosNotesMatch() {
        for (int m : COUNTS) {
            assertThat(enUnit("combat.notes.thalnosDestroyed", m))
                    .isEqualTo(P + " destroyed " + m + " of their own " + UNIT + (m == 1 ? "" : "s") + " due to "
                            + (m == 1 ? "a Thalnos miss" : "Thalnos misses") + ".");
            assertThat(enUnit("combat.notes.thalnosMissesKept", m))
                    .isEqualTo(
                            P + " had " + m + " " + UNIT + (m == 1 ? "" : "s") + " miss" + (m == 1 ? "" : "es")
                                    + " on a Thalnos roll, but no units were removed due to extra rolls being unaccounted for.");
            assertThat(en("combat.notes.crownOfThalnos", m))
                    .isEqualTo(P + " You have _The Crown of Thalnos_ and may reroll " + (m == 1 ? "the miss" : "misses")
                            + ", adding +1, at the risk of your " + (m == 1 ? "troop's life" : "troops' lives") + ".");
        }
    }

    @Test
    void afterTotalNotesMatch() {
        String opponent = "**Sol** (red)";
        String tech = "_X-89 Bacterial Weapon Ω_";
        for (int n : COUNTS) {
            assertThat(en(Msg.of("combat.notes.strikeWingAlpha")
                            .with("count", Arg.count(n))
                            .with("opponent", Arg.raw(opponent))))
                    .isEqualTo("Due to the Strike Wing Alpha II destroyer ability, " + n + " of " + opponent
                            + " infantry were destroyed");
            assertThat(en(Msg.of("combat.notes.x89Hits")
                            .with("player", Arg.raw(P))
                            .with("count", Arg.count(n))
                            .with("tech", Arg.raw(tech))))
                    .isEqualTo(P + " produced " + StringHelper.pluralize(n, "additional hit") + " using " + tech + ".");
        }
    }
}
