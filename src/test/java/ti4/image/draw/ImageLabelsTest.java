package ti4.image.draw;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;

/**
 * Status words drawn on the map and the player areas used to be English literals. Each label must render in English to
 * exactly the literal it replaced, so the drawn pixels and every width measured from the label stay the same.
 */
class ImageLabelsTest {

    private static final Map<String, Function<SupportedLanguage, String>> OLD_LITERALS = Map.of(
            "PASSED", ImageLabels::passed,
            "ACTIVE", ImageLabels::active,
            "AFK", ImageLabels::afk,
            "(AFK)", ImageLabels::afkAside,
            "ELIMINATED", ImageLabels::eliminated,
            "DUMMY", ImageLabels::dummy,
            "NPC", ImageLabels::npc,
            "OUT", ImageLabels::out,
            "VP", ImageLabels::victoryPoints);

    @Test
    void everyStatusLabelRendersTheOldEnglishLiteral() {
        OLD_LITERALS.forEach((literal, label) ->
                assertThat(label.apply(SupportedLanguage.EN)).isEqualTo(literal));
    }

    // Old expression in PlotCards.drawPlot: "Plot " + plot.getValue(). 1000 must not gain a grouping comma.
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 12, 1000, 12_345})
    void faceDownPlotKeepsTheNumberUngrouped(int number) {
        assertThat(ImageLabels.faceDownPlot(SupportedLanguage.EN, number)).isEqualTo("Plot " + number);
        assertThat(ImageLabels.faceDownPlot(SupportedLanguage.RU, number)).isEqualTo("План " + number);
    }

    @Test
    void pseudoLocaleChangesEveryLabel() {
        OLD_LITERALS.forEach((literal, label) ->
                assertThat(label.apply(SupportedLanguage.PSEUDO)).isNotEqualTo(literal));
        assertThat(ImageLabels.faceDownPlot(SupportedLanguage.PSEUDO, 3))
                .isNotEqualTo("Plot 3")
                .contains("3");
    }

    @Test
    void russianStatusLabelsRenderWithTheLocalizedTerms() {
        var language = SupportedLanguage.RU;
        assertThat(ImageLabels.passed(language)).isEqualTo("ПАС");
        assertThat(ImageLabels.active(language)).isEqualTo("ХОД");
        assertThat(ImageLabels.afk(language)).isEqualTo("АФК");
        assertThat(ImageLabels.afkAside(language)).isEqualTo("(АФК)");
        assertThat(ImageLabels.eliminated(language)).isEqualTo("ВЫБЫТИЕ");
        assertThat(ImageLabels.dummy(language)).isEqualTo("ДУБЛЁР");
        assertThat(ImageLabels.npc(language)).isEqualTo("НИП");
        assertThat(ImageLabels.out(language)).isEqualTo("ВНЕ ИГРЫ");
        assertThat(ImageLabels.victoryPoints(language)).isEqualTo("ПО");
    }

    @Test
    void mapAndPlayerAreaLabelsRenderTheOldEnglishText() {
        assertThat(Msg.of("image.header.round").with("round", "4").build(SupportedLanguage.EN))
                .isEqualTo("ROUND: 4");
        assertThat(Msg.of("image.dossier.tokens").build(SupportedLanguage.EN))
                .isEqualTo("COMMAND TOKENS T/F/S · SUPPLY");
        assertThat(Msg.of("image.tile.corsairsCove").build(SupportedLanguage.EN))
                .isEqualTo("Corsairs' Cove");
    }
}
