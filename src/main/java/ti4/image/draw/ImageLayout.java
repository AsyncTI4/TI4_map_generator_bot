package ti4.image.draw;

import java.awt.Font;
import java.awt.Graphics2D;
import ti4.i18n.SupportedLanguage;

public final class ImageLayout {

    private ImageLayout() {}

    public static int atLeast(int legacyPixels, Graphics2D g2, Font font, String text, int padding) {
        return Math.max(legacyPixels, ImageText.stringWidth(g2, font, text) + padding);
    }

    public static int atLeast(
            SupportedLanguage language, int legacyPixels, Graphics2D g2, Font font, String text, int padding) {
        if (language.isEnglish()) return legacyPixels;
        return atLeast(legacyPixels, g2, font, text, padding);
    }

    public static String cutToLength(
            SupportedLanguage language, Graphics2D g2, String text, int legacyChars, int maxPixels) {
        if (language.isEnglish() || language == SupportedLanguage.PSEUDO) {
            return text.substring(0, Math.min(text.length(), legacyChars));
        }
        return ImageText.trimToWidth(g2, text, maxPixels);
    }
}
