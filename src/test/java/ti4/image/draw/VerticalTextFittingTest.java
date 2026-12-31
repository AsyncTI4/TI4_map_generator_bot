package ti4.image.draw;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Font;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;
import ti4.image.io.Fonts;
import ti4.testUtils.BaseTi4Test;

class VerticalTextFittingTest extends BaseTi4Test {
    @Test
    void longCyrillicWordFitsTwoColumnsWithoutLosingLetters() {
        var graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            Font font = Fonts.ti(18);
            String word = "СВЕРХДАЛЬНЕЕПРОСТРАНСТВО";

            var label = VerticalText.fitLabel(graphics, word, 116, 46, font);

            assertThat(label.second()).isNotBlank();
            assertThat(label.first()).endsWith("-");
            assertThat(label.first().replace("-", "") + label.second()).isEqualTo(word);
            assertThat(ImageText.stringWidth(graphics, label.font(), label.first()))
                    .isLessThanOrEqualTo(114);
            assertThat(ImageText.stringWidth(graphics, label.font(), label.second()))
                    .isLessThanOrEqualTo(114);
            assertThat(ImageText.canDraw(label.font(), word)).isTrue();
        } finally {
            graphics.dispose();
        }
    }

    @Test
    void wordsStayWholeWhenASmallerFontMakesThemFit() {
        var graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            var company = VerticalText.fitLabel(graphics, "Холдинговая Компания", 116, 46, Fonts.ti(18));
            assertThat(company.first()).isEqualTo("ХОЛДИНГОВАЯ");
            assertThat(company.second()).isEqualTo("КОМПАНИЯ");

            var hyphenated = VerticalText.fitLabel(graphics, "Сверхдальний-Наблюдатель", 116, 46, Fonts.ti(18));
            assertThat(hyphenated.first()).isEqualTo("СВЕРХДАЛЬНИЙ-");
            assertThat(hyphenated.second()).isEqualTo("НАБЛЮДАТЕЛЬ");
        } finally {
            graphics.dispose();
        }
    }

    // The trailing omegas tell card versions apart, so they matter more than the hyphen.
    // Text widths differ between machines, so this tries many texts and lengths instead of relying on one.
    @Test
    void hyphenIsDroppedBeforeAnyLetterIsLost() {
        var graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            String longestWord = "БАКТЕРИОЛОГИЧЕСКОЕОРУЖИЕΩΩ";
            Font smallest = ImageText.fallbackFor(Fonts.ti(18)).deriveFont(11f);
            int labelsWithoutHyphen = 0;
            for (int start = 0; start <= 12; start++) {
                String word = longestWord.substring(start);
                for (int length = 40; length <= 130; length++) {
                    graphics.setFont(smallest);
                    String firstColumn = ImageText.trimToWidth(graphics, word, length - 2);
                    String secondColumn = word.substring(firstColumn.length());
                    if (ImageText.stringWidth(graphics, secondColumn) > length - 2) continue;

                    var label = VerticalText.fitLabel(graphics, word, length, 46, Fonts.ti(18));

                    String second = label.second() == null ? "" : label.second();
                    assertThat(label.first().replace("-", "") + second)
                            .as("%s at length %d", word, length)
                            .isEqualTo(word);
                    if (!second.isEmpty() && !label.first().endsWith("-")) labelsWithoutHyphen++;
                }
            }
            assertThat(labelsWithoutHyphen).isPositive();
        } finally {
            graphics.dispose();
        }
    }

    @Test
    void veryLongLabelUsesAnEllipsisWithinTheAvailableLength() {
        var graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            String text = "МЕЖЗВЁЗДНОЕ ПРОСТРАНСТВО ".repeat(7);
            var label = VerticalText.fitLabel(graphics, text, 144, 26, Fonts.ti(18));
            String last = label.second() == null ? label.first() : label.second();

            assertThat(last).endsWith("…");
            assertThat(ImageText.stringWidth(graphics, label.font(), last)).isLessThanOrEqualTo(142);
        } finally {
            graphics.dispose();
        }
    }
}
