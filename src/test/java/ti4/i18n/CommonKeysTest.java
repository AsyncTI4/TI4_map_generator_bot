package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ti4.message.MessageHelper;
import ti4.message.componentsV2.ComponentPanel;

class CommonKeysTest {

    private static final Map<String, String> OLD_LITERALS = Map.of(
            "common.done.button", "Done",
            "common.cancel.button", "Cancel",
            "common.decline.button", "Decline",
            "common.deleteButtons.button", "Delete Buttons",
            "common.yes.button", "Yes",
            "common.no.button", "No");

    static Stream<Arguments> literalKeys() {
        return OLD_LITERALS.entrySet().stream().map(e -> Arguments.of(e.getKey(), e.getValue()));
    }

    @ParameterizedTest
    @MethodSource("literalKeys")
    void keyRendersTheOldLiteralInEnglish(String key, String oldLiteral) {
        assertThat(Texts.getBean().render(Msg.of(key), SupportedLanguage.EN, null))
                .isEqualTo(oldLiteral);
    }

    static Stream<Arguments> labelPairs() {
        return Stream.of(
                Arguments.of("Arborec", "Yssaril"),
                Arguments.of("Dok 'N Pic's", "Mentak's"),
                Arguments.of("'quoted'", "''"),
                Arguments.of("{brace}", "}{"),
                Arguments.of("{0}", "{last}"),
                Arguments.of("#1", "#25"),
                Arguments.of("1000", "1234567"),
                Arguments.of("Same", "Same"),
                Arguments.of("It's {one}", "It's {one}"),
                Arguments.of(" padded ", "x"),
                Arguments.of("", ""));
    }

    @ParameterizedTest
    @MethodSource("labelPairs")
    void pagingSuffixMatchesTheOldConcatenation(String first, String last) {
        // Oracle: the expression MessageHelper.pageRangeLabel and ComponentPanel.rangeLabel used before migration.
        String old = first.equals(last) ? " (" + first + ")" : " (" + first + " - " + last + ")";

        String rendered = first.equals(last)
                ? MessageHelper.pageLabel(first, SupportedLanguage.EN)
                : MessageHelper.pageRangeLabel(first, last, SupportedLanguage.EN);

        assertThat(rendered).isEqualTo(old);
    }

    @ParameterizedTest
    @MethodSource("labelPairs")
    void singleAndRangeKeysRenderTheOldShapesEvenForEqualLabels(String first, String last) {
        assertThat(MessageHelper.pageLabel(first, SupportedLanguage.EN)).isEqualTo(" (" + first + ")");
        assertThat(MessageHelper.pageRangeLabel(first, last, SupportedLanguage.EN))
                .isEqualTo(" (" + first + " - " + last + ")");
    }

    @Test
    void componentPanelPlaceholdersMatchTheOldConcatenation() {
        List<SelectOption> options = new ArrayList<>();
        for (int i = 0; i < 51; i++) {
            options.add(SelectOption.of("Label '" + i + "' {" + i + "}", "v" + i));
        }

        List<ActionRow> rows = ComponentPanel.selectPages("pfx_", options, 0, 3, "Pick one");
        List<ActionRow> rowsEn = ComponentPanel.selectPages("pfx_", options, 0, 3, "Pick one", SupportedLanguage.EN);

        assertThat(rows).hasSize(3);
        List<String> placeholders = placeholders(rows);
        assertThat(placeholders)
                .containsExactly(
                        "Pick one" + " (" + "Label '0' {0}" + " - " + "Label '24' {24}" + ")",
                        "Pick one" + " (" + "Label '25' {25}" + " - " + "Label '49' {49}" + ")",
                        // The last menu holds a single option, so first equals last.
                        "Pick one" + " (" + "Label '50' {50}" + ")");
        assertThat(placeholders(rowsEn)).isEqualTo(placeholders);
    }

    @Test
    void componentPanelSingleMenuHasNoSuffix() {
        List<SelectOption> options = List.of(SelectOption.of("Only", "only"), SelectOption.of("Other", "other"));

        List<ActionRow> rows = ComponentPanel.selectPages("pfx_", options, 0, 3, "Pick one");

        assertThat(placeholders(rows)).containsExactly("Pick one");
    }

    @Test
    void russianSharedLabelsRenderAlongsideEnglishFallback() {
        var language = SupportedLanguage.RU;
        Texts texts = Texts.getBean();
        assertThat(texts.render(Msg.of("common.done.button"), language, null)).isEqualTo("Готово");
        assertThat(texts.render(Msg.of("fow.someone"), language, null)).isEqualTo("кто-то");
        assertThat(MessageHelper.pageRangeLabel("Мекатол", "Эллара", language)).isEqualTo(" (Мекатол – Эллара)");
        assertThat(texts.render(Msg.of("turn.end.endTurn.button"), language, null))
                .isEqualTo("Завершить ход");
        assertThat(texts.render(
                        Msg.of("turn.start.strategyPool")
                                .with("count", Arg.count(22))
                                .with("countNum", "22"),
                        language,
                        null))
                .isEqualTo("Сейчас в вашем стратегическом резерве 22 жетона приказа.");
        assertThat(texts.render(Msg.of("combat.buttons.bombardment.button"), language, null))
                .isEqualTo("Бросок БОМБАРДИРОВКИ");
    }

    @Test
    void pseudoRenderingDiffersFromEnglish() {
        assertThat(MessageHelper.pageRangeLabel("A", "M", SupportedLanguage.PSEUDO))
                .isNotEqualTo(MessageHelper.pageRangeLabel("A", "M", SupportedLanguage.EN));
        assertThat(Texts.getBean().render(Msg.of("common.done.button"), SupportedLanguage.PSEUDO, null))
                .isNotEqualTo("Done");
    }

    private static List<String> placeholders(List<ActionRow> rows) {
        return rows.stream()
                .map(row -> ((StringSelectMenu) row.getComponents().getFirst()).getPlaceholder())
                .toList();
    }
}
