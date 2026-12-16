package ti4.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.VeiledHeartService.VeiledCardAction;
import ti4.service.VeiledHeartService.VeiledCardType;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the VeiledHeartService texts with variants. Each expected value is the English string the code built
 * before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class VeiledHeartServiceTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String T = "<@2>";

    private static String type(VeiledCardType type) {
        return type.name().toLowerCase(Locale.ROOT);
    }

    @Test
    void typeButtonsMatchForEveryType() {
        for (VeiledCardType type : VeiledCardType.values()) {
            assertThat(Msg.of("common.veiled.type.button")
                            .with("type", type(type))
                            .build(SupportedLanguage.EN))
                    .isEqualTo(
                            "Veiled " + StringUtils.capitalize(type.toString().toLowerCase()));
            assertThat(Msg.of("common.veiled.foreign.button")
                            .with("type", type(type))
                            .build(SupportedLanguage.EN))
                    .isEqualTo("Veiled " + type);
            assertThat(Msg.of("common.veiled.foreign.numbered.button")
                            .with("type", type(type))
                            .with("number", "3")
                            .build(SupportedLanguage.EN))
                    .isEqualTo("Veiled " + type + " " + 3);
            assertThat(Msg.of("common.veiled.foreign.line")
                            .with("type", type(type))
                            .with("number", "3")
                            .with("card", "C")
                            .build(SupportedLanguage.EN))
                    .isEqualTo(String.format("Veiled %s %d: %s", type, 3, "C"));
        }
    }

    @Test
    void actionMessagesMatchForEveryTypeAndAction() {
        for (VeiledCardType type : VeiledCardType.values()) {
            for (VeiledCardAction action : VeiledCardAction.values()) {
                String a = action.name().toLowerCase(Locale.ROOT);
                assertThat(Msg.of("common.veiled.choose")
                                .with("player", P)
                                .with("type", type(type))
                                .with("action", a)
                                .build(SupportedLanguage.EN))
                        .isEqualTo(P + " select a veiled " + type.toString().toLowerCase() + " to "
                                + action.toString().toLowerCase() + ":");
                assertThat(Msg.of("common.veiled.failed")
                                .with("player", P)
                                .with("type", type(type))
                                .with("action", a)
                                .build(SupportedLanguage.EN))
                        .isEqualTo(P + " tried to " + action.toString().toLowerCase() + " a veiled "
                                + type.toString().toLowerCase() + ", but was unable to.");
                assertThat(Msg.of("common.veiled.forced.public")
                                .with("player", P)
                                .with("target", T)
                                .with("type", type(type))
                                .with("action", a)
                                .build(SupportedLanguage.EN))
                        .isEqualTo(P + " made " + T + " " + action.toString().toLowerCase() + " a veiled "
                                + type.toString().toLowerCase() + "!");
            }
        }
    }

    @Test
    void keepButtonsMatchForEveryState() {
        assertThat(Msg.of("common.veiled.keep.button")
                        .with("unit", "U")
                        .with("state", "unveiled")
                        .build(SupportedLanguage.EN))
                .isEqualTo("Keep _" + "U" + "_ (Unveiled)");
        assertThat(Msg.of("common.veiled.keep.button")
                        .with("unit", "U")
                        .with("state", "veiled")
                        .build(SupportedLanguage.EN))
                .isEqualTo("Keep _" + "U" + "_ (Veiled)");
        assertThat(Msg.of("common.veiled.keep.button")
                        .with("unit", "U")
                        .with("state", "new")
                        .build(SupportedLanguage.EN))
                .isEqualTo("Keep _" + "U" + "_ (New, Veiled)");
    }

    @Test
    void duplicateMessagesMatchForOneAndMany() {
        for (int count : new int[] {1, 2}) {
            String plural = count > 1 ? "s" : "";
            assertThat(Msg.of("common.veiled.duplicate.private")
                            .with("player", P)
                            .with("unit", "U")
                            .with("count", count)
                            .build(SupportedLanguage.EN))
                    .isEqualTo(String.format(
                            "%s, you just gained the veiled unit upgrade _'%s'_, but you already have %s unit upgrade%s of that type. Click one of the buttons below to choose which of these unit upgrades to keep. The other one%s will be discarded.",
                            P, "U", count, plural, plural));
            assertThat(Msg.of("common.veiled.duplicate.public")
                            .with("player", P)
                            .with("count", count)
                            .build(SupportedLanguage.EN))
                    .isEqualTo(String.format(
                            "%s has gained a unit upgrade, but they already have %s unit upgrade%s of that type. They are currently choosing which unit upgrade to keep.",
                            P, count, plural));
        }
    }

    @Test
    void coercePublicMatchesVeiledAndNamed() {
        for (boolean givingVeiled : new boolean[] {false, true}) {
            String expected = String.format(
                    "%s made %s give them %s.\n",
                    P, T, givingVeiled ? "a veiled ability" : ("the ability _'" + "A" + "'_"));
            if (givingVeiled) {
                expected +=
                        "The ability remains veiled and may be put into play with a button in the `#cards-info` thread.";
            } else {
                expected +=
                        "Because receiving abilities counts as gaining them, the ability has been turned face-down as if it had just been drawn. It may be put into play with a button in the `#cards-info` thread.";
            }
            Msg ability = givingVeiled
                    ? Msg.of("common.veiled.ability.hidden")
                    : Msg.of("common.veiled.ability.named").with("ability", "A");
            assertThat(Msg.of("common.veiled.coerce.public")
                            .with("player", P)
                            .with("target", T)
                            .with("ability", ability)
                            .with("veiled", givingVeiled ? "yes" : "no")
                            .build(SupportedLanguage.EN))
                    .isEqualTo(expected);
        }
    }

    @Test
    void transposePublicMatchesAllFourOutcomes() {
        String n1 = "N1";
        String n2 = "N2";
        for (boolean givingVeiled : new boolean[] {false, true}) {
            for (boolean takingVeiled : new boolean[] {false, true}) {
                String expected = String.format(
                        "%s has used _Transpose_ to give %s to %s and to take %s from %s in return.\n",
                        P,
                        givingVeiled ? "a veiled ability" : ("the ability _'" + "G" + "'_"),
                        T,
                        takingVeiled ? "a veiled ability" : ("the ability _'" + "K" + "'_"),
                        n2);
                Msg outcome;
                if (givingVeiled && takingVeiled) {
                    expected += "Both abilities remain veiled.";
                    outcome = Msg.of("common.veiled.transpose.bothVeiled");
                } else if (givingVeiled) {
                    expected += String.format(
                            "The veiled ability %s gave to %s remains veiled. Also, because taking abilities counts as gaining them, the _'%s'_ ability %s took from %s has been turned face-down as if it had just been drawn.",
                            n1, n2, "K", n1, n2);
                    outcome = Msg.of("common.veiled.transpose.takenRevealed")
                            .with("player", n1)
                            .with("target", n2)
                            .with("ability", "K");
                } else if (takingVeiled) {
                    expected += String.format(
                            "The veiled ability %s took from %s remains veiled. Also, because being given abilities counts as gaining them, the _'%s'_ ability %s gave to %s has been turned face-down as if it had just been drawn.",
                            n1, n2, "G", n1, n2);
                    outcome = Msg.of("common.veiled.transpose.givenRevealed")
                            .with("player", n1)
                            .with("target", n2)
                            .with("ability", "G");
                } else {
                    expected +=
                            "Because taking abilities counts as gaining them, both abilities have been turned face-down as if they had just been drawn.";
                    outcome = Msg.of("common.veiled.transpose.bothRevealed");
                }
                expected +=
                        "\nEach involved player may put their new ability into play using a button in their `#cards-info` thread.";
                assertThat(Msg.of("common.veiled.transpose.public")
                                .with("player", P)
                                .with(
                                        "given",
                                        givingVeiled
                                                ? Msg.of("common.veiled.ability.hidden")
                                                : Msg.of("common.veiled.ability.named")
                                                        .with("ability", "G"))
                                .with("target", T)
                                .with(
                                        "taken",
                                        takingVeiled
                                                ? Msg.of("common.veiled.ability.hidden")
                                                : Msg.of("common.veiled.ability.named")
                                                        .with("ability", "K"))
                                .with("targetName", n2)
                                .with("outcome", outcome)
                                .build(SupportedLanguage.EN))
                        .isEqualTo(expected);
            }
        }
    }

    @Test
    void telepathicOfferMatches() {
        assertThat(Msg.of("common.veiled.telepathic.offer").with("player", P).build(SupportedLanguage.EN))
                .isEqualTo(P
                        + ", you have the option to pre-reveal your veiled _Telepathic_ ability (Zero Token)."
                        + " The end of the strategy phase is an awkward timing window for async, so if you intend to reveal it at the end of this strategy phase, it's best to pre-play it now."
                        + " Feel free to ignore this message if you don't intend to reveal it any time soon.");
    }
}
