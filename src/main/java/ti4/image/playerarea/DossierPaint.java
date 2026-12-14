package ti4.image.playerarea;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Locale;
import ti4.game.Game;
import ti4.image.draw.ImageText;
import ti4.image.io.Fonts;
import ti4.model.ExploreModel;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;

final class DossierPaint {

    static final Color BACKGROUND = new Color(0x0b0d12);
    static final Color PANEL = new Color(0x12161e);
    static final Color EDGE = new Color(0x283042);
    static final Color CHIP = new Color(0x1c2230);
    static final Color CHIP_SPENT = new Color(0x111419);
    static final Color TEXT = new Color(0xe9edf3);
    static final Color MUTED = new Color(0x8a93a4);
    static final Color DIM = new Color(0x5a6272);
    static final Color TRADE_GOODS = new Color(0xf2a93b);
    static final Color ACTIVE = new Color(0xffd166);
    static final Color READY = new Color(0x3fbf6a);
    static final Color WARNING = new Color(0xe5484d);
    static final Color RESOURCES = new Color(0xd5bd4f);
    static final Color INFLUENCE = new Color(0x57b9d9);
    static final Color BREAKTHROUGH = new Color(19, 249, 236);
    private static final Color HATCH = new Color(255, 255, 255, 20);
    private static final Color LOCKED_EDGE = new Color(0x4a5366);

    private DossierPaint() {}

    static void smooth(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    static Color techColour(TechnologyType type) {
        return switch (type) {
            case PROPULSION -> new Color(0x4aa3ff);
            case WARFARE -> new Color(0xe5484d);
            case CYBERNETIC -> new Color(0xf5c542);
            case BIOTIC -> new Color(0x3fbf6a);
            default -> new Color(0xc3c9d4);
        };
    }

    static void hatch(Graphics2D g2, Shape shape) {
        Shape clip = g2.getClip();
        g2.clip(shape);
        Rectangle bounds = shape.getBounds();
        g2.setColor(HATCH);
        g2.setStroke(new BasicStroke(2f));
        for (int offset = -bounds.height; offset < bounds.width; offset += 9) {
            g2.drawLine(bounds.x + offset, bounds.y + bounds.height, bounds.x + offset + bounds.height, bounds.y);
        }
        g2.setClip(clip);
    }

    static void padlock(Graphics2D g2, int x, int y, Color color) {
        g2.setColor(color);
        g2.setStroke(new BasicStroke(2f));
        g2.drawArc(x + 3, y - 2, 10, 12, 0, 180);
        g2.fillRoundRect(x, y + 4, 16, 12, 3, 3);
    }

    static void lockedOutline(Graphics2D g2, Shape shape) {
        g2.setColor(LOCKED_EDGE);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] {7, 6}, 0));
        g2.draw(shape);
    }

    static void glow(Graphics2D g2, Shape shape) {
        for (int width = 6; width >= 1; width--) {
            g2.setColor(withAlpha(ACTIVE, 22));
            g2.setStroke(new BasicStroke(width * 2f));
            g2.draw(shape);
        }
        g2.setStroke(new BasicStroke(2.5f));
        g2.setColor(ACTIVE);
        g2.draw(shape);
    }

    static RoundRectangle2D roundRect(int x, int y, int width, int height, int arc) {
        return new RoundRectangle2D.Float(x, y, width, height, arc, arc);
    }

    static void panel(Graphics2D g2, int x, int y, int width, int height) {
        g2.setColor(PANEL);
        g2.fillRoundRect(x, y, width, height, 16, 16);
        g2.setColor(EDGE);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(x, y, width, height, 16, 16);
    }

    static void caption(Graphics2D g2, String text, int x, int baseline) {
        g2.setFont(Fonts.ti(14));
        g2.setColor(MUTED);
        ImageText.drawString(g2, text, x, baseline);
    }

    static int text(Graphics2D g2, String text, int size, Color color, int x, int baseline) {
        g2.setFont(Fonts.ti(size));
        g2.setColor(color);
        ImageText.drawString(g2, text, x, baseline);
        return x + ImageText.stringWidth(g2, text);
    }

    static int centredBaseline(Graphics2D g2, int size, int middle) {
        Rectangle2D digit =
                Fonts.ti(size).createGlyphVector(g2.getFontRenderContext(), "0").getVisualBounds();
        return middle + (int) Math.round(-digit.getY() - digit.getHeight() / 2);
    }

    static int centredText(Graphics2D g2, String text, int size, Color color, int x, int middle) {
        return text(g2, text, size, color, x, centredBaseline(g2, size, middle));
    }

    static void textCentredOn(Graphics2D g2, String text, int size, Color color, double centreX, double centreY) {
        Rectangle2D bounds = Fonts.ti(size)
                .createGlyphVector(g2.getFontRenderContext(), text)
                .getVisualBounds();
        g2.setFont(Fonts.ti(size));
        g2.setColor(color);
        g2.drawString(text, (float) (centreX - bounds.getX() - bounds.getWidth() / 2), (float)
                (centreY - bounds.getY() - bounds.getHeight() / 2));
    }

    static int width(Graphics2D g2, String text, int size) {
        g2.setFont(Fonts.ti(size));
        return ImageText.stringWidth(g2, text);
    }

    static TechnologyType techType(Game game, TechnologyModel model) {
        String changed = game.getStoredValue("colorChange" + model.getAlias());
        if (changed == null || changed.isBlank()) {
            return model.getFirstType();
        }
        try {
            return TechnologyType.valueOf(changed.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return model.getFirstType();
        }
    }

    static String fragmentIcon(String fragmentId) {
        ExploreModel fragment = Mapper.getExplore(fragmentId);
        String type = fragment == null || fragment.getType() == null
                ? fragmentId.substring(0, Math.min(3, fragmentId.length()))
                : fragment.getType();
        return switch (type.toLowerCase(Locale.ROOT)) {
            case "cultural", "crf" -> "CFrag";
            case "hazardous", "hrf" -> "HFrag";
            case "industrial", "irf" -> "IFrag";
            default -> "UFrag";
        };
    }

    static String fit(FontMetrics metrics, String text, int maxWidth) {
        if (metrics.stringWidth(text) <= maxWidth) {
            return text;
        }
        String shortened = text;
        while (shortened.length() > 1 && metrics.stringWidth(shortened + "...") > maxWidth) {
            shortened = shortened.substring(0, shortened.length() - 1);
        }
        return shortened + "...";
    }

    static void divider(Graphics2D g2, int x, int top, int bottom) {
        g2.setColor(EDGE);
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(x, top, x, bottom);
    }
}
