package ti4.image.draw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;
import ti4.image.io.Fonts;
import ti4.testUtils.BaseTi4Test;

class ImageLayoutTest extends BaseTi4Test {

    private Graphics2D g2;

    @BeforeEach
    void setUp() {
        g2 = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB).createGraphics();
        g2.setFont(Fonts.ti(32));
    }

    @AfterEach
    void tearDown() {
        g2.dispose();
    }

    @Test
    void atLeastNeverGoesBelowTheLegacyValue() {
        assertEquals(500, ImageLayout.atLeast(500, g2, Fonts.ti(20), "ACTIVE", 10));
        int measured = ImageText.stringWidth(g2, Fonts.ti(20), "ACTIVE ACTIVE ACTIVE ACTIVE");
        assertEquals(measured + 10, ImageLayout.atLeast(20, g2, Fonts.ti(20), "ACTIVE ACTIVE ACTIVE ACTIVE", 10));
    }

    @Test
    void englishIsPinnedToTheLegacyValueWithoutMeasuring() {
        String wide = "ACTIVE ACTIVE ACTIVE ACTIVE";
        assertEquals(20, ImageLayout.atLeast(SupportedLanguage.EN, 20, g2, Fonts.ti(20), wide, 10));
        assertTrue(ImageLayout.atLeast(SupportedLanguage.RU, 20, g2, Fonts.ti(20), wide, 10) > 20);
        assertTrue(ImageLayout.atLeast(SupportedLanguage.PSEUDO, 20, g2, Fonts.ti(20), wide, 10) > 20);
    }

    @Test
    void measuringWithAnotherFontLeavesTheGraphicsFontAlone() {
        ImageText.stringWidth(g2, Fonts.ti(64), "SPEAKER:");
        assertEquals(Fonts.ti(32), g2.getFont());
    }

    @Test
    void englishAndPseudoKeepTheOldCharacterCut() {
        String name = "abcdefghijklmnopqrstuvwxyz";
        assertEquals("abcdefghijk", ImageLayout.cutToLength(SupportedLanguage.EN, g2, name, 11, 1));
        assertEquals("abcdefghijk", ImageLayout.cutToLength(SupportedLanguage.PSEUDO, g2, name, 11, 1));
        assertEquals("abc", ImageLayout.cutToLength(SupportedLanguage.EN, g2, "abc", 11, 1));
    }

    @Test
    void otherLanguagesTrimByPixelsInsteadOfCharacters() {
        String name = "abcdefghijklmnopqrstuvwxyz";
        int maxPixels = ImageText.stringWidth(g2, "abcdefgh");

        String trimmed = ImageLayout.cutToLength(SupportedLanguage.RU, g2, name, 11, maxPixels);

        assertEquals("abcdefgh", trimmed);
        assertEquals(name, ImageLayout.cutToLength(SupportedLanguage.RU, g2, name, 11, 10_000));
    }

    @Test
    void trimToWidthDropsWholeCodePointsAndAddsNoEllipsis() {
        // U+1F600 is a surrogate pair; trimming must never leave half of it behind.
        String text = "ab\uD83D\uDE00\uD83D\uDE00";
        String trimmed = ImageText.trimToWidth(g2, text, ImageText.stringWidth(g2, "ab\uD83D\uDE00") - 1);

        assertEquals("ab", trimmed);
        assertEquals("", ImageText.trimToWidth(g2, "abc", 0));
    }
}
