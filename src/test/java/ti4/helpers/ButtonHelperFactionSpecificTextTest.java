package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the ButtonHelperFactionSpecific texts with plurals or variants. Each expected value is the English string
 * the code built before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class ButtonHelperFactionSpecificTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String OTHER = "<@2>";
    private static final String SYSTEM = "Mecatol Rex (18)";

    private static String text(SupportedLanguage lang, String key, Map<String, Object> args) {
        Msg msg = Msg.of(key).with("player", Arg.raw(P));
        for (Map.Entry<String, Object> arg : args.entrySet()) {
            msg = arg.getValue() instanceof Integer number
                    ? msg.with(arg.getKey(), number)
                    : msg.with(arg.getKey(), Arg.raw(arg.getValue().toString()));
        }
        return Texts.getBean().build(msg, lang);
    }

    private static String en(String key, Map<String, Object> args) {
        return text(SupportedLanguage.EN, key, args);
    }

    private static String ru(String key, Map<String, Object> args) {
        return text(SupportedLanguage.RU, key, args);
    }

    @Test
    void commodityWashMatches() {
        for (int wash = 1; wash <= 2; wash++) {
            assertThat(en("faction.creussWash.all", Map.of("count", wash, "tradeGoods", "(0->2)", "other", OTHER)))
                    .isEqualTo(P + " has washed all " + wash + " of their commodit" + (wash == 1 ? "y" : "ies") + " "
                            + "(0->2)" + " with " + OTHER + ".");
        }
        assertThat(en(
                        "faction.creussWash.some",
                        Map.of("washed", 1, "total", 3, "remaining", 2, "tradeGoods", "(0->1)", "other", OTHER)))
                .isEqualTo(P + " has washed " + 1 + " of their " + 3 + " commodit" + "ies" + " " + "(0->1)" + " with "
                        + OTHER + ", leaving them with " + 2 + ".");
    }

    @Test
    void devourTextsMatch() {
        assertThat(devour("eaten", 2, "fighter"))
                .isEqualTo(P + " has **Devour**'d " + 2 + " of the " + "fighter" + "s" + " owned by " + OTHER
                        + ". Chomp chomp.");
        // "infantrys" was corrected for eaten units, but not for blockaded ones.
        assertThat(devour("eaten", 2, "infantry"))
                .isEqualTo(P + " has **Devour**'d 2 of the infantry owned by " + OTHER + ". Chomp chomp.");
        assertThat(devour("blockaded", 1, "cruiser"))
                .isEqualTo(P + " has failed to eat " + 1 + " of the " + "cruiser" + " owned by " + OTHER
                        + " because they were blockaded. Womp Womp.");
    }

    private static String devour(String key, int count, String unit) {
        return en("faction.devour." + key, Map.of("count", count, "unit", unit, "owner", OTHER));
    }

    @Test
    void commodityAndHitCountsMatch() {
        assertThat(en("faction.totalWar.gained", Map.of("count", 1, "planet", "Jord", "total", 3, "owner", OTHER)))
                .isEqualTo(P + " added " + 1 + " commodity" + " to the planet of " + "Jord" + " (which now has " + 3
                        + " commodities" + " on it) by destroying units owned by " + OTHER + ".");
        assertThat(en("faction.mechReroll.assignHits", Map.of("count", 2)))
                .isEqualTo(P + ", you may use this to assign " + StringHelper.pluralize(2, "hit") + ".");
        assertThat(en("faction.mechReroll.assignHits.button", Map.of("count", 1)))
                .isEqualTo("Manually Assign Hit");
        assertThat(en("faction.mechReroll.assignHits.button", Map.of("count", 2)))
                .isEqualTo("Manually Assign Hits");
        assertThat(en("faction.ambush.assignHits", Map.of("count", 1)))
                .isEqualTo(P + ", please use the buttons to assign the hit.");
        assertThat(en("faction.mechRepair.repaired", Map.of("count", 2, "system", SYSTEM)))
                .isEqualTo(P + " has repaired " + StringHelper.pluralize(2, "damaged mech") + " on " + SYSTEM + ".");
    }

    @Test
    void promissoryNoteOffersMatch() {
        assertThat(en("faction.researchAgreement.offer", Map.of("owner", "jolnar", "tech", "T")))
                .isEqualTo(P + ", the " + "Jol-Nar player" + " has researched the technology " + "T"
                        + ". Use the below button if you wish to play _Research Agreement_ to gain it.");
        assertThat(en("faction.researchAgreement.offer", Map.of("owner", "other", "tech", "T")))
                .contains(", the _Research Agreement_ owner has researched");
        assertThat(en("faction.militarySupport.offer", Map.of("owner", "sol")))
                .isEqualTo(P + ", the " + "Sol player"
                        + " has started their turn, use this button to play _Military Support_ if you so wish.");
        assertThat(en("faction.militarySupport.offer", Map.of("owner", "other")))
                .contains(", the _Military Support_ owner has started");
        assertThat(en("faction.giftOfPrescience.prePlay", Map.of()))
                .contains("best to pre-play it now." + "Feel free to ignore this message if you don't intend");
    }

    @Test
    void wormholeMovesMatch() {
        Map<String, Object> placed =
                Map.of("token", "W", "type", "alpha", "system", SYSTEM, "from", "none", "origin", "");
        Map<String, Object> moved =
                Map.of("token", "W", "type", "alpha", "system", SYSTEM, "from", "yes", "origin", "305");
        assertThat(en("faction.creussWormhole.moved", placed))
                .isEqualTo(P + " moved " + "W" + " " + "alpha" + " wormhole to " + SYSTEM + ".");
        assertThat(en("faction.creussWormhole.moved", moved))
                .isEqualTo(
                        P + " moved " + "W" + " " + "alpha" + " wormhole to " + SYSTEM + " (from " + "305" + ")" + ".");
        assertThat(en("faction.creussIff.moved", placed)).isEqualTo(P + " moved " + "W" + " to " + SYSTEM);
        assertThat(en("faction.creussIff.moved", moved))
                .isEqualTo(P + " moved " + "W" + " to " + SYSTEM + " (from " + "305" + ").");
        assertThat(en("faction.creussIff.scar", moved))
                .isEqualTo(P + " attempted to move " + "W" + " to " + SYSTEM
                        + " but it was immediately discarded because the tile is a scar. " + " (from " + "305" + ").");
    }

    @Test
    void mutagenAndRepairOwnersMatch() {
        assertThat(en(
                        "faction.greyfireMutagen.replaced",
                        Map.of("opponent", "unnamed", "opponentName", "", "planet", "Jord")))
                .isEqualTo(P + " replaced 1 of their opponent's infantry with 1 " + "infantry" + " on " + "Jord"
                        + " using _Greyfire Mutagen_.");
        assertThat(en(
                        "faction.greyfireMutagen.replaced",
                        Map.of("opponent", "named", "opponentName", OTHER, "planet", "Jord")))
                .isEqualTo(P + " replaced 1 of " + OTHER + " infantry with 1 " + "infantry" + " on " + "Jord"
                        + " using _Greyfire Mutagen_.");
        assertThat(en(
                        "faction.empyreanFlagship.repaired",
                        Map.of("unit", "cruiser", "owner", "self", "ownerName", OTHER)))
                .isEqualTo(P + " repaired a " + "cruiser" + " owned by " + "themselves."
                        + " The influence spent will be posted in the main channel when finished.");
    }

    @Test
    void russianNamesUnitsAndTraits() {
        assertThat(ru("faction.prison.releasedToken", Map.of("unit", "fighter")))
                .contains("истребитель");
        assertThat(ru("faction.prison.releasedToken", Map.of("unit", "plenaryorbital")))
                .contains("plenaryorbital");
        assertThat(ru("faction.vortex.capture.button", Map.of("color", "red", "unit", "Infantry")))
                .isEqualTo("Захватить: пехота (red)");
        assertThat(ru("faction.exploreLook.empty", Map.of("emoji", "E", "trait", "cultural")))
                .contains("культурных планет");
        assertThat(ru("faction.creussIff.position.modalLabel", Map.of("type", "gamma")))
                .isEqualTo("Позиция (гамма)");
    }
}
