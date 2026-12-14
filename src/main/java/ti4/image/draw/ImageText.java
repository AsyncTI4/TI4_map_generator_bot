package ti4.image.draw;

import java.awt.AWTError;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Shape;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.text.AttributedCharacterIterator;
import java.text.AttributedString;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import javax.annotation.Nullable;

public final class ImageText {

    private static final String PREFERRED_FALLBACK_FAMILY = "DejaVu Sans";
    private static final Map<Long, Font> FALLBACKS = new ConcurrentHashMap<>();
    private static final LongAdder UNDRAWABLE_CODE_POINTS = new LongAdder();
    private static volatile String fallbackFamily;

    private ImageText() {}

    public static void drawString(Graphics2D g2, @Nullable String text, int x, int y) {
        if (text == null) return;
        AttributedString runs = fallbackRuns(g2.getFont(), text);
        if (runs == null) {
            g2.drawString(text, x, y);
            return;
        }
        g2.drawString(runs.getIterator(), x, y);
    }

    public static void drawString(Graphics2D g2, @Nullable String text, float x, float y) {
        if (text == null) return;
        AttributedString runs = fallbackRuns(g2.getFont(), text);
        if (runs == null) {
            g2.drawString(text, x, y);
            return;
        }
        g2.drawString(runs.getIterator(), x, y);
    }

    public static int stringWidth(Graphics2D g2, String text) {
        AttributedString runs = fallbackRuns(g2.getFont(), text);
        if (runs == null) {
            return g2.getFontMetrics().stringWidth(text);
        }
        return Math.round(layout(g2, runs.getIterator()).getAdvance());
    }

    public static int stringWidth(Graphics2D g2, Font font, String text) {
        Font previous = g2.getFont();
        g2.setFont(font);
        try {
            return stringWidth(g2, text);
        } finally {
            g2.setFont(previous);
        }
    }

    public static String trimToWidth(Graphics2D g2, String text, int maxPixels) {
        String trimmed = text;
        while (!trimmed.isEmpty() && stringWidth(g2, trimmed) > maxPixels) {
            trimmed = trimmed.substring(0, trimmed.offsetByCodePoints(trimmed.length(), -1));
        }
        return trimmed;
    }

    public static Shape outline(Graphics2D g2, String text) {
        AttributedString runs = fallbackRuns(g2.getFont(), text);
        if (runs == null) {
            return g2.getFont()
                    .createGlyphVector(g2.getFontRenderContext(), text)
                    .getOutline();
        }
        return layout(g2, runs.getIterator()).getOutline(null);
    }

    public static boolean canDraw(Font primary, String text) {
        Font fallback = fallbackFor(primary);
        return text.codePoints()
                .allMatch(codePoint ->
                        isIgnorable(codePoint) || primary.canDisplay(codePoint) || fallback.canDisplay(codePoint));
    }

    public static Font fallbackFor(Font primary) {
        int style = primary.getStyle();
        float size = primary.getSize2D();
        long key = ((long) style << 32) | (Float.floatToIntBits(size) & 0xFFFF_FFFFL);
        return FALLBACKS.computeIfAbsent(
                key, ignored -> new Font(fallbackFamily(), style, Math.max(1, Math.round(size))).deriveFont(size));
    }

    public static LongAdder undrawableCodePoints() {
        return UNDRAWABLE_CODE_POINTS;
    }

    @Nullable
    private static AttributedString fallbackRuns(Font primary, String text) {
        if (primary == null || primary.canDisplayUpTo(text) == -1) return null;
        Font fallback = fallbackFor(primary);
        Font[] fonts = new Font[text.length()];
        boolean usesFallback = false;
        Font previous = primary;
        for (int index = 0; index < text.length(); ) {
            int codePoint = text.codePointAt(index);
            Font font = fontFor(codePoint, primary, fallback, previous);
            usesFallback |= font == fallback;
            int next = index + Character.charCount(codePoint);
            Arrays.fill(fonts, index, next, font);
            previous = font;
            index = next;
        }
        if (!usesFallback) return null;
        AttributedString runs = new AttributedString(text);
        int start = 0;
        for (int index = 1; index <= text.length(); index++) {
            if (index == text.length() || fonts[index] != fonts[start]) {
                runs.addAttribute(TextAttribute.FONT, fonts[start], start, index);
                start = index;
            }
        }
        return runs;
    }

    private static Font fontFor(int codePoint, Font primary, Font fallback, Font previous) {
        if (isIgnorable(codePoint)) return previous;
        if (primary.canDisplay(codePoint)) return primary;
        if (fallback.canDisplay(codePoint)) return fallback;
        UNDRAWABLE_CODE_POINTS.increment();
        return primary;
    }

    private static boolean isIgnorable(int codePoint) {
        if (Character.isISOControl(codePoint)) return true;
        int type = Character.getType(codePoint);
        return type == Character.FORMAT
                || type == Character.NON_SPACING_MARK
                || type == Character.ENCLOSING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.PRIVATE_USE
                || type == Character.SURROGATE
                || type == Character.UNASSIGNED;
    }

    private static TextLayout layout(Graphics2D g2, AttributedCharacterIterator iterator) {
        return new TextLayout(iterator, g2.getFontRenderContext());
    }

    private static String fallbackFamily() {
        String family = fallbackFamily;
        if (family != null) return family;
        family = hasFontFamily(PREFERRED_FALLBACK_FAMILY) ? PREFERRED_FALLBACK_FAMILY : Font.SANS_SERIF;
        fallbackFamily = family;
        return family;
    }

    private static boolean hasFontFamily(String family) {
        try {
            return Arrays.asList(
                            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames(Locale.ROOT))
                    .contains(family);
        } catch (RuntimeException | AWTError e) {
            return false;
        }
    }
}
