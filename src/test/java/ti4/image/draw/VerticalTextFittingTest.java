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
    @Test
    void hyphenIsDroppedBeforeAnyLetterIsLost() {
        var graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            var label = VerticalText.fitLabel(graphics, "Бактериологическое Оружие X-89 ΩΩ", 116, 46, Fonts.ti(18));
            assertThat(label.second()).endsWith("ΩΩ");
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
