package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import com.ibm.icu.text.MessageFormat;
import com.ibm.icu.text.MessagePattern;
import com.ibm.icu.util.ULocale;
import java.awt.Font;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.image.draw.ImageText;
import ti4.image.io.Fonts;
import ti4.testUtils.BaseTi4Test;

/**
 * PSEUDO (en-XA) accents the literal text of each English pattern, keeps every ICU argument, keyword and Discord token
 * intact, and decorates the rendered text with brackets and padding so unmigrated literals and overflow stand out. The
 * padding characters are glyph-coverage data, not words.
 */
class PseudoLocalizerTest extends BaseTi4Test {

    private static final Locale PSEUDO = SupportedLanguage.PSEUDO.locale();

    @Test
    void literalTextIsAccentedAndArgumentsSurvive() {
        String pattern = "Hello {player}, you drew {count, plural, one{# card} other{# cards}}.";

        String transformed = PseudoLocalizer.transformPattern(pattern);

        assertThat(transformed).isEqualTo("Hélló {player}, yóú dréw {count, plural, one{# çárd} other{# çárds}}.");
        assertThat(argumentNames(transformed)).containsExactly("player", "count");
        assertThat(format(transformed, Map.of("player", "Sol", "count", 3))).isEqualTo("Hélló Sol, yóú dréw 3 çárds.");
        assertThat(format(transformed, Map.of("player", "Sol", "count", 1))).endsWith("dréw 1 çárd.");
    }

    @Test
    void selectAndOrdinalBodiesAreAccentedButNotTheirKeywords() {
        String pattern = "{kind, select, action{Action card} other{Other card}} {n, selectordinal, one{{num}st}"
                + " other{{num}th}}";

        String transformed = PseudoLocalizer.transformPattern(pattern);

        assertThat(transformed)
                .isEqualTo("{kind, select, action{Áçtíóñ çárd} other{Óthér çárd}} {n, selectordinal, one{{num}st}"
                        + " other{{num}th}}");
        assertThat(format(transformed, Map.of("kind", "action", "n", 2, "num", "2")))
                .isEqualTo("Áçtíóñ çárd 2th");
    }

    @Test
    void doubledApostropheStillRendersOneApostrophe() {
        String transformed = PseudoLocalizer.transformPattern("You don''t have _Dok ''N Pic''s Salvage Yard_.");

        assertThat(format(transformed, Map.of())).isEqualTo("Yóú dóñ't hávé _Dók 'Ñ Píç's Sálvágé Yárd_.");
    }

    @Test
    void quotedBracesAndHashStayLiteral() {
        String transformed = PseudoLocalizer.transformPattern("Literal '{'braces'}' and # around {name}");

        assertThat(format(transformed, Map.of("name", "x"))).isEqualTo("Lítérál {bráçés} áñd # áróúñd x");
    }

    @Test
    void discordTokensCodeAndUrlsAreUntouched() {
        String pattern = "Use `/map add_tile` on <@123456> with :cross_mark: <:sol:987> at https://example.com/rules"
                + " or ```code block``` now";

        String transformed = PseudoLocalizer.transformPattern(pattern);

        assertThat(transformed)
                .contains("`/map add_tile`")
                .contains("<@123456>")
                .contains(":cross_mark:")
                .contains("<:sol:987>")
                .contains("https://example.com/rules")
                .contains("```code block```")
                .startsWith("Úsé ")
                .endsWith(" ñów");
    }

    @Test
    void anUnparseablePatternIsReturnedUnchanged() {
        assertThat(PseudoLocalizer.transformPattern("broken {name")).isEqualTo("broken {name");
    }

    @Test
    void decorateWrapsInBracketsAfterMarkdownPrefixes() {
        assertThat(PseudoLocalizer.decorate("-# small print"))
                .startsWith("-# [")
                .endsWith("]");
        assertThat(PseudoLocalizer.decorate("## Heading")).startsWith("## [");
        assertThat(PseudoLocalizer.decorate("# Heading")).startsWith("# [");
        assertThat(PseudoLocalizer.decorate("> quoted")).startsWith("> [");
        assertThat(PseudoLocalizer.decorate("plain")).startsWith("[plain ");
        assertThat(PseudoLocalizer.decorate("")).isEqualTo("[]");
        // A '#' that is not a heading prefix is just text.
        assertThat(PseudoLocalizer.decorate("#hashtag")).startsWith("[#hashtag");
    }

    @Test
    void decorateExpandsByAboutFortyPercentOfTheLetters() {
        for (String text : List.of(
                "Action Card Info",
                "Use Transit Rider",
                "a",
                "**Tsao** has finished resolving.",
                "You may whisper to people from here by starting a message with `to[color]`.")) {
            long letters = text.codePoints().filter(Character::isLetter).count();
            String decorated = PseudoLocalizer.decorate(text);

            assertThat((double) decorated.length()).as("decorated '%s'", text).isGreaterThanOrEqualTo(1.35 * letters);
            assertThat(decorated).contains(text);
        }
    }

    @Test
    void everyProducedCodePointCanBeDrawnOnImages() {
        Font ti = Fonts.ti(20);
        StringBuilder produced = new StringBuilder();
        produced.append(PseudoLocalizer.transformPattern(
                "abcdefghijklmnopqrstuvwxyz ABCDEFGHIJKLMNOPQRSTUVWXYZ 0123456789 .,;:!?-_*#'"));
        produced.append(PseudoLocalizer.decorate("x".repeat(PseudoLocalizer.PADDING.length() * 3)));

        List<String> undrawable = new ArrayList<>();
        produced.codePoints().forEach(codePoint -> {
            String glyph = new String(Character.toChars(codePoint));
            if (!ImageText.canDraw(ti, glyph)) {
                undrawable.add(String.format(Locale.ROOT, "U+%04X", codePoint));
            }
        });
        assertThat(undrawable).isEmpty();
    }

    @Test
    void icuSourceRendersPseudoFromTheEnglishBaseAndCachesSeparately() {
        IcuMessageSource source = IcuMessageSources.create(List.of("i18n/test/sample"));

        // Same key, English first, then PSEUDO: the cache must not hand the English format to PSEUDO or vice versa.
        assertThat(source.format("sample.count", Map.of("n", 2), Locale.ENGLISH))
                .isEqualTo("2 items");
        assertThat(source.format("sample.count", Map.of("n", 2), PSEUDO)).isEqualTo("2 ítéms");
        assertThat(source.format("sample.count", Map.of("n", 1), PSEUDO)).isEqualTo("1 ítém");
        assertThat(source.format("sample.count", Map.of("n", 2), Locale.ENGLISH))
                .isEqualTo("2 items");
        // English plural rules and number grouping, not a language with few/many.
        assertThat(source.format("sample.count", Map.of("n", 21), PSEUDO)).isEqualTo("21 ítéms");
        assertThat(source.format("sample.apostrophe", Map.of(), PSEUDO)).isEqualTo("Dók 'Ñ Píç's Sálvágé Yárd");
        assertThat(source.format("sample.braces", Map.of("name", "Sol"), PSEUDO))
                .isEqualTo("Lítérál {bráçés} áróúñd Sol");
    }

    @Test
    void textsRenderDecoratesPseudoButNotTheArguments() {
        Texts texts = new Texts(IcuMessageSources.create(List.of("i18n/test/sample")));
        Msg msg = Msg.of("sample.braces").with("name", Arg.raw("Jol-Nar Ordinance"));

        String pseudo = texts.render(msg, SupportedLanguage.PSEUDO, null);
        String english = texts.render(msg, SupportedLanguage.EN, null);

        assertThat(english).isEqualTo("Literal {braces} around Jol-Nar Ordinance");
        assertThat(pseudo)
                .startsWith("[Lítérál {bráçés} áróúñd Jol-Nar Ordinance ")
                .endsWith("]");
    }

    private static String format(String pattern, Map<String, ?> args) {
        return new MessageFormat(pattern, ULocale.ENGLISH).format(new LinkedHashMap<>(args));
    }

    private static List<String> argumentNames(String pattern) {
        MessagePattern parsed = new MessagePattern(pattern);
        List<String> names = new ArrayList<>();
        for (int i = 0; i < parsed.countParts(); i++) {
            if (parsed.getPart(i).getType() == MessagePattern.Part.Type.ARG_NAME) {
                names.add(parsed.getSubstring(parsed.getPart(i)));
            }
        }
        return names;
    }
}
