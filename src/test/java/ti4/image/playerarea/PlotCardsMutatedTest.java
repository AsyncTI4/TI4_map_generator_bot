package ti4.image.playerarea;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.ImageText;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class PlotCardsMutatedTest extends BaseTi4Test {

    @Test
    void aliasPredicateMatchesTheOldNameCheckForEveryPlot() {
        assertThat(Mapper.getPlots()).isNotEmpty();
        Mapper.getPlots()
                .forEach((alias, plot) -> assertThat(PlotCards.isMutatedPlot(alias))
                        .as(alias)
                        .isEqualTo(plot.getName().contains("Mutated ")));
    }

    @Test
    void someMutatedPlotsExist() {
        assertThat(Mapper.getPlots().keySet()).anyMatch(PlotCards::isMutatedPlot);
    }

    @Test
    void faceUpNamesMatchTheOldEnglishAndUseTheBaseCardsRussianName() {
        Mapper.getPlots()
                .forEach((alias, plot) -> assertThat(PlotCards.faceUpName(alias, SupportedLanguage.EN))
                        .as(alias)
                        .isEqualTo(plot.getName().replace("Mutated ", "")));
        assertThat(PlotCards.faceUpName("mutated_seethe", SupportedLanguage.RU)).isEqualTo("Вскипеть");
    }

    // Control tokens start 95 px right of the name, so a longer name would be drawn over.
    @Test
    void russianNamesEndBeforeTheControlTokens() {
        Graphics2D g2 = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB).createGraphics();
        for (String alias : List.of("enervate", "siphon", "seethe", "assail", "extract")) {
            String name = PlotCards.faceUpName(alias, SupportedLanguage.RU);
            var font = PlotCards.nameFont(g2, name, SupportedLanguage.RU);
            assertThat(ImageText.stringWidth(g2, font, name)).as(name).isLessThanOrEqualTo(90);
        }
        g2.dispose();
    }
}
