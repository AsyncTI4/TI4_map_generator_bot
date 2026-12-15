package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the ButtonHelperTwilightsFall texts with variants. Each expected value is the English string the code
 * built before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class ButtonHelperTwilightsFallTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(String key, Map<String, Object> args) {
        Msg msg = Msg.of("common.twilightsFall." + key).with("player", Arg.raw(P));
        for (Map.Entry<String, Object> arg : args.entrySet()) {
            msg = msg.with(
                    arg.getKey(),
                    arg.getValue() instanceof Integer n
                            ? n
                            : Arg.raw(arg.getValue().toString()));
        }
        return Texts.getBean().build(msg, SupportedLanguage.EN);
    }

    @Test
    void queueStatusMatches() {
        int number = 3;
        int numQueued = 1;
        assertThat(en("queue.status", Map.of("ahead", number - 1, "limit", number, "queued", numQueued)))
                .isEqualTo(P + " you have " + (number - 1)
                        + " people ahead of you to pick in this splice and so can queue " + number + " cards."
                        + " So far you have queued " + numQueued + " cards. ");
    }

    @Test
    void cardChangesMatch() {
        assertThat(en("card.discarded", Map.of("kind", "ability", "card", "C")))
                .isEqualTo(P + " has discarded the ability: " + "C");
        assertThat(en("card.lost", Map.of("kind", "genome", "card", "C")))
                .isEqualTo(P + " has lost the genome: " + "C");
        assertThat(en("card.lost", Map.of("kind", "unitUpgrade", "card", "C")))
                .isEqualTo(P + " has lost the unit upgrade: " + "C");
        assertThat(en("card.reacquired", Map.of("kind", "unitUpgrade", "card", "C")))
                .isEqualTo(P + " has reacquired the unit upgrade: " + "C");
        assertThat(en("card.acquired", Map.of("kind", "ability", "card", "C")))
                .isEqualTo(P + " has acquired the ability: " + "C");
    }

    @Test
    void splicedInMatches() {
        assertThat(en("splice.splicedIn", Map.of("kind", "ability", "card", "C")))
                .isEqualTo(P + " has spliced in the _" + "C" + "_ ability.");
        assertThat(en("splice.splicedIn", Map.of("kind", "genome", "card", "C")))
                .isEqualTo(P + " has spliced in the " + "C" + ".");
        assertThat(en("splice.splicedIn", Map.of("kind", "unitUpgrade", "card", "C")))
                .isEqualTo(P + " has spliced in the " + "C" + " unit upgrade.");
        assertThat(en("splice.complete", Map.of("remaining", "no"))).isEqualTo(P + ", the splice is complete.");
        assertThat(en("splice.complete", Map.of("remaining", "yes")))
                .isEqualTo(P + ", the splice is complete. The remaining splice cards were as follows");
    }

    @Test
    void forbiddenKnowledgeButtonsMatch() {
        for (String type : new String[] {"ability", "genome", "units"}) {
            assertThat(en("forbiddenKnowledge.discard.button", Map.of("type", type)))
                    .isEqualTo("Discard 1 " + StringUtils.capitalize(type) + " Card");
            assertThat(en("forbiddenKnowledge.draw.button", Map.of("type", type)))
                    .isEqualTo("Draw 1 " + StringUtils.capitalize(type) + " Card");
        }
    }

    @Test
    void deckMessagesMatch() {
        String type = "genome";
        assertThat(en("deck.empty", Map.of("type", type)))
                .isEqualTo("There are no more cards in the " + type + " deck.");
        assertThat(en("deck.left", Map.of("count", 4, "type", type)))
                .isEqualTo(String.format("These %d cards are left in the %s deck:", 4, type));
        String withVeiled = """
                There are %d cards left in the %s deck.
                However, there are also %d veiled %s cards among players.
                So, the %d cards in the deck could be any of these %d cards:""";
        assertThat(en("deck.withVeiled", Map.of("deck", 2, "veiled", 3, "total", 5, "type", type)))
                .isEqualTo(String.format(withVeiled, 2, type, 3, type, 2, 5));
        assertThat(en("deck.threadName", Map.of("type", type))).isEqualTo("Remaining cards of type: " + type);
        assertThat(en("deck.onlyVeiled", Map.of("veiled", 3, "type", type)))
                .isEqualTo(String.format(
                        "The %s deck is empty. These are the %d veiled %s cards among players:", type, 3, type));
    }

    @Test
    void radicalAdvancementSearchMatches() {
        assertThat(en("radicalAdvancement.searched", Map.of("found", "no", "card", "")))
                .isEqualTo(P + " searched through the following cards and found: " + "nothing applicable");
        assertThat(en("radicalAdvancement.searched", Map.of("found", "yes", "card", "T")))
                .isEqualTo(P + " searched through the following cards and found: " + "T"
                        + "\nIt has been automatically gained.");
    }
}
