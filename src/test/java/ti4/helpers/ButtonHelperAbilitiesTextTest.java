package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the ButtonHelperAbilities texts with variants. Each expected value is the English string the code built
 * before the text moved to a bundle key, so its quirks stay.
 */
class ButtonHelperAbilitiesTextTest extends BaseTi4Test {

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
    void pillageAmountsMatch() {
        assertThat(en("faction.pillageResolve.gained", Map.of("before", 2, "after", 3)))
                .isEqualTo(P + " you successfully **Pillage**'d, so your trade goods have gone from 2 to 3.");
        assertThat(en("faction.pillageResolve.gainedPirate", Map.of("before", 2, "after", 3)))
                .isEqualTo(
                        P + " you succesfully **Pillage**'d, so your ~~doubloons~~ trade goods have gone from 2 to 3.");
        assertThat(en("faction.pillageResolve.lostCommodity", Map.of("before", 4, "after", 3)))
                .isEqualTo("Arrr, " + P + ", it do seem ye have been **Pillage**'d "
                        + ", so your worthless commodities went from 4 to 3.");
        assertThat(en("faction.pillageResolve.lostTradeGood", Map.of("before", 4, "after", 3)))
                .isEqualTo("Arrr, " + P + ", it do seem ye have been **Pillage**'d "
                        + ", so your trade goods went from 4 to 3.");
        assertThat(en("faction.pillageResolve.timesPillaged", Map.of("count", 5)))
                .isEqualTo("The number of times you have been **Pillage**'d this game is 5.");
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "unknown|, which is not enough to be well-known yet, keep trying young matey.",
                "small|, which is a small but significant amount, you'll be an infamous pirate yet, just keep at it for 10, maybe 20, more rounds.",
                "hoard|, which is quite the treasure hoard of ill-gotten goods. Hope you didn't spend it all in one place.",
                "notorious|, which is starting to be a bit legendary. Sort of surprised the table hasn't united against you yet",
                "legend|, which is enough to ensure your name goes down in async history as one of the most successful pirates ever to sail the intergalactic seas.",
            },
            quoteCharacter = '"')
    void pirateFameMatches(String fame, String oldEnding) {
        assertThat(en("faction.pillageResolve.shipsLooted", Map.of("count", 7, "fame", fame)))
                .isEqualTo("The number of innocent merchant ships you have looted this game is 7" + oldEnding);
    }

    @Test
    void mentakAgentOffersMatch() {
        assertThat(en("faction.pillageResolve.useMentakAgent", Map.of("yssaril", "no")))
                .isEqualTo("Wanna use Suffi An, the Mentak Agent?");
        assertThat(en("faction.pillageResolve.useMentakAgent", Map.of("yssaril", "yes")))
                .isEqualTo("Wanna use Clever Clever Suffi An, the Mentak/Yssaril Agent?");
        assertThat(en("faction.pillageResolve.useYssarilAgent", Map.of()))
                .isEqualTo(P + "Wanna use Clever Clever Suffi An, the Mentak/Yssaril agent?");
    }

    @ParameterizedTest
    @CsvSource({"mitosis,**Mitosis**", "refit,_Refit Troops_", "l1z1x,L1Z1X Agent", "bestow,_Bestow_"})
    void mechReplacementsNameTheirSource(String source, String oldName) {
        assertThat(en(
                        "faction.mitosis.replacedInSpace",
                        Map.of("system", SYSTEM, "source", source, "sourceName", "Bestow")))
                .isEqualTo(P + " replaced 1 infantry with 1 mech in the space area of " + SYSTEM + " with " + oldName
                        + ".");
        assertThat(en(
                        "faction.mitosis.replacedOnPlanet",
                        Map.of("planet", "Jord", "source", source, "sourceName", "Bestow")))
                .isEqualTo(P + " replaced 1 infantry with 1 mech on Jord with " + oldName + ".");
    }

    @Test
    void indoctrinationTextsMatch() {
        assertThat(en(
                        "faction.indoctrination.replaced",
                        Map.of("opponent", "unnamed", "opponentName", "", "unit", "mech", "planet", "Jord")))
                .isEqualTo(
                        P + " replaced 1 of their opponent's infantry with 1 mech on Jord using **Indoctrination**.");
        assertThat(en(
                        "faction.indoctrination.replaced",
                        Map.of("opponent", "named", "opponentName", OTHER, "unit", "infantry", "planet", "Jord")))
                .isEqualTo(
                        P + " replaced 1 of " + OTHER + " infantry with 1 infantry on Jord using **Indoctrination**.");
        assertThat(ru(
                        "faction.indoctrination.replaced",
                        Map.of("opponent", "named", "opponentName", OTHER, "unit", "mech", "planet", "Jord")))
                .contains("игрока " + OTHER, "заменена на 1 меха");
    }

    @ParameterizedTest
    @CsvSource({
        "roses,Roses are red",
        "blueViolets,Violets are blue",
        "purpleViolets,Violets are purple",
        "daffodils,Daffodils are yellow",
        "daisies,Daisies are white",
        "marigolds,Marigolds are orange",
        "carnations,Carnations are pink",
        "lilacs,Lilacs are lilac"
    })
    void poemOpeningsMatch(String flowers, String oldLine) {
        assertThat(en("faction.indoctrination.poem.flowers", Map.of("flowers", flowers)))
                .isEqualTo("\\> " + oldLine);
    }

    @Test
    void poemExcuseMatches() {
        assertThat(en("faction.indoctrination.poem.excuse", Map.of("count", 90)))
                .isEqualTo("-# Yes, it doesn't rhyme (probably), but there's like, " + 90
                        + " available colours, and I'm not writing a unique poem for every possible pair.");
    }

    @Test
    void resourceAmountsMatch() {
        assertThat(en(
                        "faction.councilPatronage.triggered",
                        Map.of("commodity", "C", "tradeGood", "T", "before", 0, "after", 1)))
                .isEqualTo(P + " your **Council Patronage** ability was triggered. Your C commodities have been"
                        + " replenished and you have gained 1 T trade good (0 -> 1)");
        assertThat(en("faction.munitions.notEnough", Map.of("count", 1)))
                .isEqualTo(P + ", you only have 1 trade goods and thus can't use **Munitions Reserve**.");
        assertThat(ru("faction.munitions.notEnough", Map.of("count", 0))).contains("у вас нет товаров");
        assertThat(ru("faction.munitions.notEnough", Map.of("count", 1))).contains("только 1 товар,");
        assertThat(en("faction.starForge.tokenSpent", Map.of("before", 3, "after", 2)))
                .isEqualTo(P + " spent 1 strategy token (3 -> 2)");
        assertThat(en("faction.oceans.increased", Map.of("count", 3)))
                .isEqualTo(P + " your number of Oceans has increased, and is now 3. The new Oceans were also readied.");
    }
}
