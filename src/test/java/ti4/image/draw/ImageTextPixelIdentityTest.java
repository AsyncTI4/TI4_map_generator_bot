package ti4.image.draw;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import ti4.image.io.Fonts;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.TechnologyModel;
import ti4.model.TileHelper;
import ti4.testUtils.BaseTi4Test;

/**
 * Every string the TI font can already draw must come out of ImageText (and the OutlinedText that now routes through
 * it) with exactly the pixels the raw Graphics2D calls produced before. Both sides draw on the same machine with the
 * same hints, so the comparison is exact, unlike a stored cross-platform hash.
 */
class ImageTextPixelIdentityTest extends BaseTi4Test {

    private static final int[] SIZES = {12, 14, 16, 18, 20, 22, 24, 28, 30, 32, 35, 36, 40, 48, 50, 64};
    private static final int CORPUS_LIMIT = 200;

    private static List<String> corpus;

    @BeforeAll
    static void buildCorpus() {
        TreeSet<String> names = new TreeSet<>();
        Stream.of(
                        TileHelper.getAllPlanetModels().stream().map(PlanetModel::getName),
                        Mapper.getFactionsValues().stream().map(FactionModel::getFactionName),
                        Mapper.getTechs().values().stream().map(TechnologyModel::getName))
                .flatMap(s -> s)
                .filter(Objects::nonNull)
                .filter(name -> !name.isBlank())
                .filter(name -> name.chars().allMatch(c -> c >= 32 && c < 127))
                .forEach(names::add);
        List<String> strings = new ArrayList<>();
        int step = Math.max(1, names.size() / CORPUS_LIMIT);
        int index = 0;
        for (String name : names) {
            if (index++ % step == 0) strings.add(name);
        }
        strings.add("0123456789");
        strings.add("VP: 10");
        strings.add("+3 FS");
        strings.add("T/F/S");
        strings.add("(AFK)");
        strings.add("!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~");
        strings.add("ROUND ONE  - 2000.01.01 - 00.00.00");
        strings.add("the quick brown fox jumps over the lazy dog");
        corpus = strings;
        assertTrue(corpus.size() > 150, "corpus too small: " + corpus.size());
    }

    @Test
    void corpusIsDrawableByTheTiFont() {
        Font font = tiFont(20);
        for (String text : corpus) {
            assertEquals(-1, font.canDisplayUpTo(text), text);
        }
    }

    @Test
    void drawStringMatchesRawDrawStringPixelForPixel() {
        for (int size : SIZES) {
            Font font = tiFont(size);
            for (boolean antialias : new boolean[] {false, true}) {
                for (String text : corpus) {
                    assertSameRaster(
                            font,
                            text,
                            antialias,
                            (g2, s) -> g2.drawString(s, 10, size + 5),
                            (g2, s) -> ImageText.drawString(g2, s, 10, size + 5));
                    assertSameRaster(
                            font,
                            text,
                            antialias,
                            (g2, s) -> g2.drawString(s, 10.5f, size + 5.25f),
                            (g2, s) -> ImageText.drawString(g2, s, 10.5f, size + 5.25f));
                }
            }
        }
    }

    @Test
    void stringWidthMatchesFontMetrics() {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try {
            for (int size : SIZES) {
                g2.setFont(tiFont(size));
                for (String text : corpus) {
                    assertEquals(g2.getFontMetrics().stringWidth(text), ImageText.stringWidth(g2, text), text);
                }
            }
        } finally {
            g2.dispose();
        }
    }

    @Test
    void outlineMatchesTheGlyphVectorOutline() {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try {
            for (int size : SIZES) {
                g2.setFont(tiFont(size));
                for (String text : corpus) {
                    Shape expected = g2.getFont()
                            .createGlyphVector(g2.getFontRenderContext(), text)
                            .getOutline();
                    assertEquals(
                            expected.getBounds2D(), ImageText.outline(g2, text).getBounds2D(), text);
                }
            }
        } finally {
            g2.dispose();
        }
    }

    @Test
    void outlinedTextMatchesTheOldAlgorithm() {
        Stroke stroke = new BasicStroke(2);
        for (int size : SIZES) {
            Font font = tiFont(size);
            for (String text : corpus) {
                for (HorizontalAlign horizontal : new HorizontalAlign[] {null, HorizontalAlign.Center}) {
                    assertSameRaster(
                            font,
                            text,
                            false,
                            (g2, s) -> LegacyOutlinedText.draw(
                                    g2,
                                    s,
                                    widthFor(g2, s) / 2,
                                    size + 5,
                                    Color.WHITE,
                                    horizontal,
                                    VerticalAlign.Bottom,
                                    stroke,
                                    Color.BLACK),
                            (g2, s) -> OutlinedText.draw(
                                    g2,
                                    s,
                                    widthFor(g2, s) / 2,
                                    size + 5,
                                    Color.WHITE,
                                    horizontal,
                                    VerticalAlign.Bottom,
                                    stroke,
                                    Color.BLACK));
                }
                assertSameRaster(
                        font,
                        text,
                        true,
                        (g2, s) -> LegacyOutlinedText.draw(g2, s, 10, size + 5, Color.RED, null, null, null, null),
                        (g2, s) -> OutlinedText.draw(g2, s, 10, size + 5, Color.RED, null, null, null, null));
            }
        }
    }

    private static int widthFor(Graphics2D g2, String text) {
        return g2.getFontMetrics().stringWidth(text) + 20;
    }

    private static Font tiFont(int size) {
        Font font = Fonts.ti(size);
        assertNotNull(font, "TI font did not load");
        return font;
    }

    private static void assertSameRaster(
            Font font,
            String text,
            boolean antialias,
            BiConsumer<Graphics2D, String> expected,
            BiConsumer<Graphics2D, String> actual) {
        int width = measure(font, text) + 40;
        int height = font.getSize() * 2 + 20;
        int[] expectedPixels = paint(width, height, font, text, antialias, expected);
        int[] actualPixels = paint(width, height, font, text, antialias, actual);
        assertArrayEquals(expectedPixels, actualPixels, () -> font.getSize() + "pt \"" + text + "\"");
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

    private static int[] paint(
            int width, int height, Font font, String text, boolean antialias, BiConsumer<Graphics2D, String> drawing) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try {
            if (antialias) {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            }
            g2.setFont(font);
            g2.setColor(Color.ORANGE);
            drawing.accept(g2, text);
        } finally {
            g2.dispose();
        }
        return ((DataBufferInt) image.getRaster().getDataBuffer()).getData().clone();
    }

    /** A copy of OutlinedText as it was before ImageText existed, kept as the pixel reference. */
    private static final class LegacyOutlinedText {

        static void draw(
                Graphics2D g2,
                String text,
                int x,
                int y,
                Color fill,
                HorizontalAlign horizontal,
                VerticalAlign vertical,
                Stroke outline,
                Color outlineColor) {
            if (text == null) return;
            FontMetrics metrics = g2.getFontMetrics();
            int left = alignX(x, metrics.stringWidth(text), horizontal);
            int baseline = alignY(y, metrics.getAscent() - metrics.getDescent(), vertical);
            if (outlineColor == null && fill == null) {
                outlineColor = Color.BLACK;
                fill = Color.WHITE;
            }
            if (outlineColor == null) {
                g2.drawString(text, left, baseline);
                return;
            }
            drawOutlined(g2, text, left, baseline, outline == null ? Strokes.STROKE_2 : outline, outlineColor, fill);
        }

        private static int alignX(int x, int width, HorizontalAlign horizontal) {
            if (horizontal == null) return x;
            return switch (horizontal) {
                case Center -> x - (int) (width / 2.0);
                case Right -> x - width;
                case Left -> x;
            };
        }

        private static int alignY(int y, int height, VerticalAlign vertical) {
            if (vertical == null) return y;
            return switch (vertical) {
                case Center -> y + height / 2;
                case Top -> y + height;
                case Bottom -> y;
            };
        }

        private static void drawOutlined(
                Graphics2D g2, String text, int x, int y, Stroke outline, Color outlineColor, Color fill) {
            Color originalColor = g2.getColor();
            AffineTransform originalTransform = g2.getTransform();
            Stroke originalStroke = g2.getStroke();
            RenderingHints originalHints = g2.getRenderingHints();

            Shape glyphs = g2.getFont()
                    .createGlyphVector(g2.getFontRenderContext(), text)
                    .getOutline();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(outlineColor);
            g2.setStroke(outline);
            g2.draw(glyphs);
            g2.setColor(fill);
            g2.fill(glyphs);

            g2.setColor(originalColor);
            g2.setStroke(originalStroke);
            g2.setTransform(originalTransform);
            g2.setRenderingHints(originalHints);
        }
    }
}
