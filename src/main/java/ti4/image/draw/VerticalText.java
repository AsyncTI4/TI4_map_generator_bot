package ti4.image.draw;

import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static org.apache.commons.lang3.StringUtils.substringBefore;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.Locale;
import javax.annotation.Nullable;

public final class VerticalText {

    private static final double NEGATIVE_NINETY_DEGREES_RADIANS = -1.570_796_326_794_896_6;
    private static final int MAX_WRAPPED_COLUMNS = 9;
    private static final int MIN_FITTED_FONT_SIZE = 11;
    private static final String ELLIPSIS = "…";
    private static final String HYPHEN = "-";

    private VerticalText() {}

    public static void draw(Graphics2D g2, String text, int x, int y, Font font) {
        draw(g2, text, x, y, font, false);
    }

    public static void draw(Graphics2D g2, String text, int x, int y, Font font, boolean rightAlign) {
        AffineTransform originalTransform = g2.getTransform();
        g2.rotate(NEGATIVE_NINETY_DEGREES_RADIANS);
        g2.setFont(font);
        if (rightAlign) {
            y += ImageText.stringWidth(g2, text);
        }
        int baseline = x + g2.getFontMetrics().getHeight() / 2;

        Color originalColor = g2.getColor();
        g2.setColor(Color.BLACK);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                ImageText.drawString(g2, text, -(y + dy), baseline + dx);
            }
        }
        g2.setColor(originalColor);
        ImageText.drawString(g2, text, -y, baseline);
        g2.setTransform(originalTransform);
    }

    public static void drawTwoLines(Graphics2D g2, String text, int x, int y, int maxWidth) {
        drawTwoLines(g2, text, x, y, maxWidth, false);
    }

    public static void drawOneOrTwoLines(Graphics2D g2, String text, int x, int y, int maxWidth) {
        drawOneOrTwoLines(g2, text, x, y, maxWidth, false);
    }

    public static void drawOneOrTwoLines(Graphics2D g2, String text, int x, int y, int maxWidth, boolean rightAlign) {
        if (text.contains("\n")) {
            drawTwoLines(g2, text, x, y, maxWidth, rightAlign);
            return;
        }
        String upper = text.toUpperCase(Locale.ROOT);
        FontMetrics metrics = g2.getFontMetrics();
        if (upper.equals(TextWrap.trimToWidth(upper, metrics, maxWidth))) {
            draw(g2, upper, x + lineSpacing(metrics) / 2, y, g2.getFont(), rightAlign);
            return;
        }
        drawTwoLines(g2, breakNearestTheMiddle(upper), x, y, maxWidth, rightAlign);
    }

    public static void drawFitted(
            Graphics2D g2, String text, int x, int y, int length, int thickness, Font preferredFont) {
        drawFitted(g2, text, x, y, length, thickness, preferredFont, false);
    }

    public static void drawFitted(
            Graphics2D g2,
            String text,
            int x,
            int y,
            int length,
            int thickness,
            Font preferredFont,
            boolean rightAlign) {
        Graphics2D graphics = (Graphics2D) g2.create();
        try {
            int top = rightAlign ? y : y - length;
            int anchor = rightAlign ? y + 1 : y - 1;
            graphics.clipRect(x, top, thickness, length + 1);
            FittedLabel label = fitLabel(graphics, text, length, thickness, preferredFont);
            FontMetrics metrics = graphics.getFontMetrics(label.font());
            int firstX = x + metrics.getAscent() + 1 - metrics.getHeight() / 2;
            draw(graphics, label.first(), firstX, anchor, label.font(), rightAlign);
            if (label.second() != null) {
                draw(graphics, label.second(), firstX + lineSpacing(metrics), anchor, label.font(), rightAlign);
            }
        } finally {
            graphics.dispose();
        }
    }

    static FittedLabel fitLabel(Graphics2D g2, String text, int length, int thickness, Font preferredFont) {
        String upper = text.strip().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        Font font = preferredFont.canDisplayUpTo(upper) == -1 ? preferredFont : ImageText.fallbackFor(preferredFont);
        int minimumSize = Math.min(font.getSize(), MIN_FITTED_FONT_SIZE);
        int availableLength = length - 2;
        for (int size = font.getSize(); size >= minimumSize; size--) {
            g2.setFont(font.deriveFont((float) size));
            if (ImageText.stringWidth(g2, upper) <= availableLength) {
                return new FittedLabel(g2.getFont(), upper, null);
            }
            if (fitsTwoColumns(g2, thickness)) {
                FittedLabel split = splitBetweenWords(g2, upper, availableLength);
                if (split != null) return split;
            }
        }
        for (int size = font.getSize(); size >= minimumSize; size--) {
            g2.setFont(font.deriveFont((float) size));
            if (fitsTwoColumns(g2, thickness)) {
                FittedLabel split = splitInsideWord(g2, upper, availableLength, HYPHEN);
                if (split != null) return split;
            }
        }
        if (!fitsTwoColumns(g2, thickness)) {
            return new FittedLabel(g2.getFont(), abbreviate(g2, upper, availableLength), null);
        }
        FittedLabel withoutHyphen = splitInsideWord(g2, upper, availableLength, "");
        if (withoutHyphen != null) return withoutHyphen;
        String first = ImageText.trimToWidth(g2, upper, availableLength);
        String remainder = upper.substring(first.length()).stripLeading();
        return new FittedLabel(g2.getFont(), first.stripTrailing(), abbreviate(g2, remainder, availableLength));
    }

    @Nullable
    private static FittedLabel splitBetweenWords(Graphics2D g2, String upper, int length) {
        String prefix = ImageText.trimToWidth(g2, upper, length);
        int space = upper.lastIndexOf(' ', prefix.length());
        int hyphen = prefix.lastIndexOf('-');
        int secondStart = Math.max(space, hyphen) + 1;
        if (secondStart <= 1 || secondStart >= upper.length()) return null;
        String second = upper.substring(secondStart);
        if (ImageText.stringWidth(g2, second) > length) return null;
        return new FittedLabel(g2.getFont(), upper.substring(0, secondStart).stripTrailing(), second);
    }

    @Nullable
    private static FittedLabel splitInsideWord(Graphics2D g2, String upper, int length, String joiner) {
        String prefix = ImageText.trimToWidth(g2, upper, length - ImageText.stringWidth(g2, joiner));
        String remainder = upper.substring(prefix.length());
        if (prefix.isEmpty() || ImageText.stringWidth(g2, remainder) > length) return null;
        boolean insideWord = Character.isLetter(prefix.codePointBefore(prefix.length()))
                && Character.isLetter(remainder.codePointAt(0));
        String first = insideWord ? prefix + joiner : prefix.stripTrailing();
        return new FittedLabel(g2.getFont(), first, remainder.stripLeading());
    }

    private static boolean fitsTwoColumns(Graphics2D g2, int thickness) {
        return 2 * lineSpacing(g2.getFontMetrics()) + 2 <= thickness;
    }

    private static String abbreviate(Graphics2D g2, String text, int length) {
        int width = length - ImageText.stringWidth(g2, ELLIPSIS);
        return ImageText.trimToWidth(g2, text, width).stripTrailing() + ELLIPSIS;
    }

    record FittedLabel(Font font, String first, @Nullable String second) {}

    public static void drawWrappedColumns(Graphics2D g2, String text, int x, int y, int maxWidth) {
        FontMetrics metrics = g2.getFontMetrics();
        int spacing = lineSpacing(metrics);
        String remaining = text.toUpperCase(Locale.ROOT);
        for (int column = 0; column < MAX_WRAPPED_COLUMNS; column++) {
            String fitting = TextWrap.trimToWidth(remaining, metrics, maxWidth);
            if (remaining.equals(fitting)) {
                draw(g2, remaining, x + spacing / 2, y, g2.getFont());
                return;
            }
            int space = fitting.lastIndexOf(' ');
            if (space == -1) {
                draw(g2, fitting, x + spacing / 2, y, g2.getFont());
                remaining = remaining.substring(fitting.length());
            } else {
                draw(g2, remaining.substring(0, space), x + spacing / 2, y, g2.getFont());
                remaining = remaining.substring(space + 1);
            }
            x += spacing;
        }
    }

    private static void drawTwoLines(Graphics2D g2, String text, int x, int y, int maxWidth, boolean rightAlign) {
        FontMetrics metrics = g2.getFontMetrics();
        String upper = text.toUpperCase(Locale.ROOT);
        String firstRow = TextWrap.trimToWidth(substringBefore(upper, "\n"), metrics, maxWidth);
        String secondRow =
                TextWrap.trimToWidth(upper.substring(firstRow.length()).replace("\n", ""), metrics, maxWidth);
        draw(g2, firstRow, x, y, g2.getFont(), rightAlign);
        if (isNotBlank(secondRow)) {
            draw(g2, secondRow, x + lineSpacing(metrics), y, g2.getFont(), rightAlign);
        }
    }

    private static String breakNearestTheMiddle(String text) {
        if (!text.contains(" ")) return text;
        float center = text.length() / 2.0f + 0.5f;
        int before = text.substring(0, (int) center).lastIndexOf(' ');
        int after = text.indexOf(' ', (int) (center - 0.5f));
        boolean breakBefore = before != -1 && (after == -1 || center - before - 1 <= after - center + 1);
        int at = breakBefore ? before : after;
        return text.substring(0, at) + "\n" + text.substring(at + 1);
    }

    private static int lineSpacing(FontMetrics metrics) {
        return metrics.getAscent() + metrics.getLeading();
    }
}
