package ti4.image.draw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

public final class BountyMarker {

    private static final Color RETICLE = new Color(0xe0262b);
    private static final Color OUTLINE = new Color(0x111111);
    private static final Color FILL = new Color(0, 0, 0, 150);

    private BountyMarker() {}

    public static void draw(Graphics2D g2, int x, int y, int size) {
        GraphicsState state = GraphicsState.capture(g2);
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float stroke = Math.max(2f, size / 9f);
            int inset = Math.round(stroke);
            int ring = size - 2 * inset;
            g2.setColor(FILL);
            g2.fillOval(x + inset, y + inset, ring, ring);
            paintReticle(g2, x, y, size, inset, ring, stroke + 2f, OUTLINE);
            paintReticle(g2, x, y, size, inset, ring, stroke, RETICLE);
        } finally {
            state.applyTo(g2);
        }
    }

    private static void paintReticle(
            Graphics2D g2, int x, int y, int size, int inset, int ring, float stroke, Color colour) {
        g2.setColor(colour);
        g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawOval(x + inset, y + inset, ring, ring);
        int centreX = x + size / 2;
        int centreY = y + size / 2;
        int gap = Math.max(2, size / 6);
        g2.drawLine(x, centreY, centreX - gap, centreY);
        g2.drawLine(centreX + gap, centreY, x + size, centreY);
        g2.drawLine(centreX, y, centreX, centreY - gap);
        g2.drawLine(centreX, centreY + gap, centreX, y + size);
        int dot = Math.max(2, size / 8);
        g2.fillOval(centreX - dot / 2, centreY - dot / 2, dot, dot);
    }
}
