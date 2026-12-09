package ti4.image.draw;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;
import ti4.image.io.Fonts;
import ti4.testUtils.BaseTi4Test;

class ImageTextGlyphTest extends BaseTi4Test {

    // Single Cyrillic capital letters A..ZE, used only as glyph-coverage data (not a word or a translation).
    private static final String CYRILLIC_LETTERS = "АБВГДЕЖЗ";

    @Test
    void fallbackIsASystemSansFont() {
        Font fallback = ImageText.fallbackFor(ti(20));
        assertTrue(Set.of("DejaVu Sans", Font.SANS_SERIF).contains(fallback.getName()), fallback.getName());
        assertEquals(20f, fallback.getSize2D());
        assertEquals(ti(20).getStyle(), fallback.getStyle());
        assertSame(fallback, ImageText.fallbackFor(ti(20)));
        assertNotEquals(fallback, ImageText.fallbackFor(ti(32)));
    }

    @Test
    void cyrillicLettersAreDrawableThroughTheFallback() {
        Font primary = ti(20);
        assumeTrue(primary.canDisplayUpTo(CYRILLIC_LETTERS) != -1, "the TI font gained Cyrillic glyphs");
        assertTrue(ImageText.canDraw(primary, CYRILLIC_LETTERS));

        long before = ImageText.undrawableCodePoints().sum();
        BufferedImage image = paint(400, 60, primary, g2 -> ImageText.drawString(g2, CYRILLIC_LETTERS, 5, 40));
        assertEquals(before, ImageText.undrawableCodePoints().sum());
        assertTrue(paintedPixels(image, 0, image.getWidth()) > 0);
    }

    @Test
    void russianMapLabelsHaveDrawableCyrillicGlyphs() {
        var language = SupportedLanguage.RU;
        var labels = List.of(
                ImageLabels.passed(language),
                ImageLabels.active(language),
                ImageLabels.afk(language),
                ImageLabels.afkAside(language),
                ImageLabels.eliminated(language),
                ImageLabels.dummy(language),
                ImageLabels.npc(language),
                ImageLabels.out(language),
                ImageLabels.victoryPoints(language),
                ImageLabels.faceDownPlot(language, 12));
        Font primary = ti(20);
        for (String label : labels) {
            assertTrue(
                    label.codePoints()
                            .anyMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.CYRILLIC),
                    label);
            assertTrue(ImageText.canDraw(primary, label), label);
        }
    }

    @Test
    void fallbackGlyphsAreRealShapesNotMissingGlyphBoxes() {
        Font primary = ti(32);
        assumeTrue(primary.canDisplayUpTo(CYRILLIC_LETTERS) != -1, "the TI font gained Cyrillic glyphs");
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = probe.createGraphics();
        try {
            g2.setFont(primary);
            Shape withFallback = ImageText.outline(g2, CYRILLIC_LETTERS);
            Shape boxes = primary.createGlyphVector(g2.getFontRenderContext(), CYRILLIC_LETTERS)
                    .getOutline();
            assertNotEquals(boxes.getBounds2D(), withFallback.getBounds2D());
            assertTrue(ImageText.stringWidth(g2, CYRILLIC_LETTERS) > 0);
        } finally {
            g2.dispose();
        }
    }

    @Test
    void asciiRunsOfAMixedStringStillUseThePrimaryFont() {
        Font primary = ti(24);
        assumeTrue(primary.canDisplayUpTo(CYRILLIC_LETTERS) != -1, "the TI font gained Cyrillic glyphs");
        String ascii = "MECATOL";
        BufferedImage asciiOnly = paint(600, 60, primary, g2 -> g2.drawString(ascii, 5, 40));
        BufferedImage mixed =
                paint(600, 60, primary, g2 -> ImageText.drawString(g2, ascii + " " + CYRILLIC_LETTERS, 5, 40));
        BufferedImage asciiInFallback =
                paint(600, 60, ImageText.fallbackFor(primary), g2 -> g2.drawString(ascii, 5, 40));

        int asciiWidth = measure(primary, ascii);
        assertArrayEquals(columns(asciiOnly, 0, 5 + asciiWidth), columns(mixed, 0, 5 + asciiWidth));
        assertTrue(paintedPixels(mixed, 5 + asciiWidth, mixed.getWidth()) > 0);
        assertNotEquals(
                Arrays.hashCode(columns(asciiOnly, 0, 5 + asciiWidth)),
                Arrays.hashCode(columns(asciiInFallback, 0, 5 + asciiWidth)),
                "the fallback font drew the ASCII run identically, so this test cannot tell the fonts apart");
    }

    @Test
    void codePointsNoFontCanDrawAreCounted() {
        Font primary = ti(20);
        Font fallback = ImageText.fallbackFor(primary);
        int missing = IntStream.of(0x1F9E9, 0x16A0, 0x1D11E, 0x13000, 0x1F600)
                .filter(codePoint -> !primary.canDisplay(codePoint) && !fallback.canDisplay(codePoint))
                .findFirst()
                .orElse(-1);
        assumeTrue(missing != -1, "every candidate code point has a glyph on this machine");
        String text = "A" + new String(Character.toChars(missing)) + CYRILLIC_LETTERS;

        long before = ImageText.undrawableCodePoints().sum();
        paint(400, 60, primary, g2 -> ImageText.drawString(g2, text, 5, 40));
        assertTrue(ImageText.undrawableCodePoints().sum() > before);
    }

    @Test
    void nullTextDrawsNothing() {
        BufferedImage image = paint(100, 40, ti(20), g2 -> ImageText.drawString(g2, null, 5, 30));
        assertEquals(0, paintedPixels(image, 0, image.getWidth()));
    }

    private static Font ti(int size) {
        Font font = Fonts.ti(size);
        assertNotNull(font, "TI font did not load");
        return font;
    }

    private static int measure(Font font, String text) {
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = probe.createGraphics();
        try {
            return g2.getFontMetrics(font).stringWidth(text);
        } finally {
            g2.dispose();
        }
    }

    private static BufferedImage paint(int width, int height, Font font, Consumer<Graphics2D> drawing) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try {
            g2.setFont(font);
            g2.setColor(Color.WHITE);
            drawing.accept(g2);
        } finally {
            g2.dispose();
        }
        return image;
    }

    private static int[] columns(BufferedImage image, int from, int to) {
        return image.getRGB(from, 0, to - from, image.getHeight(), null, 0, to - from);
    }

    private static int paintedPixels(BufferedImage image, int from, int to) {
        return (int) Arrays.stream(columns(image, from, to))
                .filter(argb -> argb != 0)
                .count();
    }
}
