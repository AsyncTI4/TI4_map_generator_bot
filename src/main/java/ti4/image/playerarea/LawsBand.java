package ti4.image.playerarea;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.FactionIcons;
import ti4.image.draw.ImageText;
import ti4.image.io.Fonts;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.settings.users.PlayerAreaStyle;

public final class LawsBand {

    private static final int PAD = 14;
    private static final int GAP = 12;
    private static final int CARD_MIN_WIDTH = 520;
    private static final int MAX_COLUMNS = 4;
    private static final int STRIPE = 5;
    private static final int INSET = 10;
    private static final int CAPTION_BASELINE = 24;
    private static final int TITLE_BASELINE = 50;
    private static final int TITLE_SIZE = 19;
    private static final int TITLE_LINE = 22;
    private static final int BODY_SIZE = 15;
    private static final int BODY_LINE = 19;
    private static final int BODY_GAP = 8;
    private static final int ICON = 40;
    private static final int TOKEN_ROW = 28;
    private static final int TOKEN_STEP = 32;
    private static final float TOKEN_SCALE = 0.4f;
    private static final Color LAW = new Color(0xd4c22a);
    private static final Color EVENT = new Color(0x4f7cff);
    private static final String AGENDA_ICON = "agenda.png";

    public enum Kind {
        LAW,
        EVENT
    }

    public record Card(
            Kind kind,
            int number,
            String title,
            String text,
            @Nullable String electedLabel,
            @Nullable Player electedPlayer,
            boolean electedHidden,
            List<ScoringBand.Token> tokens) {

        boolean hasIcon() {
            return electedHidden || electedPlayer != null;
        }
    }

    public record Drawn(int bottom, List<Rectangle> cardBounds) {}

    private LawsBand() {}

    public static Drawn draw(
            Graphics2D g2,
            PlayerAreaStyle style,
            List<Card> cards,
            int x,
            int y,
            int width,
            SupportedLanguage language) {
        if (cards.isEmpty()) {
            return new Drawn(y, List.of());
        }
        DossierPaint.smooth(g2);
        int inner = width - 2 * PAD;
        int columns = Math.clamp((inner + GAP) / (CARD_MIN_WIDTH + GAP), 1, MAX_COLUMNS);
        int cardWidth = (inner - (columns - 1) * GAP) / columns;
        List<Rectangle> bounds = new ArrayList<>();
        int rowTop = y + PAD;
        for (int start = 0; start < cards.size(); start += columns) {
            int end = Math.min(start + columns, cards.size());
            int rowHeight = 0;
            for (int index = start; index < end; index++) {
                rowHeight = Math.max(rowHeight, height(g2, cards.get(index), cardWidth));
            }
            for (int index = start; index < end; index++) {
                int cardX = x + PAD + (index - start) * (cardWidth + GAP);
                bounds.add(new Rectangle(cardX, rowTop, cardWidth, rowHeight));
            }
            rowTop += rowHeight + GAP;
        }
        int height = rowTop - GAP + PAD - y;
        ScoringBand.drawBackground(g2, style, x, y, width, height);
        for (int index = 0; index < cards.size(); index++) {
            drawCard(g2, style, cards.get(index), bounds.get(index), language);
        }
        return new Drawn(y + height, bounds);
    }

    static int height(Graphics2D g2, Card card, int cardWidth) {
        int titleLines = titleLines(g2, card, cardWidth).size();
        int bodyLines = bodyLines(g2, card, cardWidth).size();
        int tokens = card.tokens().isEmpty() ? 0 : tokenRows(card, cardWidth) * TOKEN_ROW + BODY_GAP;
        return TITLE_BASELINE + (titleLines - 1) * TITLE_LINE + BODY_GAP + bodyLines * BODY_LINE + tokens + PAD;
    }

    private static void drawCard(
            Graphics2D g2, PlayerAreaStyle style, Card card, Rectangle box, SupportedLanguage language) {
        Color accent = card.kind() == Kind.LAW ? LAW : EVENT;
        Shape frame = ScoringBand.shape(style, box.x, box.y, box.width, box.height, 12);
        if (style == PlayerAreaStyle.DRAWN) {
            g2.setColor(DossierPaint.PANEL);
            g2.fill(frame);
        }
        g2.setColor(accent);
        g2.fillRect(box.x, box.y, box.width, STRIPE);
        if (style != PlayerAreaStyle.EMOJI) {
            g2.setStroke(new BasicStroke(1.5f));
            g2.setColor(DossierPaint.withAlpha(accent, 150));
            g2.draw(frame);
        }
        DossierPaint.caption(g2, caption(card, language), box.x + INSET, box.y + CAPTION_BASELINE);
        drawIcon(g2, card, box);
        int baseline = box.y + TITLE_BASELINE;
        g2.setFont(Fonts.ti(TITLE_SIZE));
        g2.setColor(DossierPaint.TEXT);
        List<String> title = titleLines(g2, card, box.width);
        for (int line = 0; line < title.size(); line++) {
            ImageText.drawString(g2, title.get(line), box.x + INSET, baseline + line * TITLE_LINE);
        }
        baseline += (title.size() - 1) * TITLE_LINE + BODY_GAP;
        g2.setFont(Fonts.ti(BODY_SIZE));
        g2.setColor(DossierPaint.MUTED);
        for (String line : bodyLines(g2, card, box.width)) {
            baseline += BODY_LINE;
            ImageText.drawString(g2, line, box.x + INSET, baseline);
        }
        drawTokens(g2, card, box, baseline + BODY_GAP);
    }

    private static String caption(Card card, SupportedLanguage language) {
        String kind = (card.kind() == Kind.LAW ? Msg.of("image.law.law") : Msg.of("image.law.event")).build(language);
        String number = card.number() > 0 ? " (" + card.number() + ")" : "";
        String elected = card.electedLabel() == null
                ? ""
                : " · "
                        + Msg.of("image.law.elected")
                                .with("elected", card.electedLabel())
                                .build(language);
        return (kind + number + elected).toUpperCase(Locale.ROOT);
    }

    private static void drawIcon(Graphics2D g2, Card card, Rectangle box) {
        if (!card.hasIcon()) {
            return;
        }
        int iconX = box.x + box.width - INSET - ICON;
        int iconY = box.y + STRIPE + 6;
        if (card.electedHidden() || card.electedPlayer() == null) {
            BufferedImage agenda = ImageHelper.readScaled(ImageResources.faction(AGENDA_ICON), ICON, ICON);
            if (agenda != null) {
                g2.drawImage(agenda, iconX, iconY, null);
            }
            return;
        }
        FactionIcons.draw(g2, card.electedPlayer(), iconX, iconY, ICON, ICON);
    }

    private static void drawTokens(Graphics2D g2, Card card, Rectangle box, int top) {
        int columns = tokenColumns(box.width);
        for (int index = 0; index < card.tokens().size(); index++) {
            int tokenX = box.x + INSET + (index % columns) * TOKEN_STEP;
            int tokenY = top + (index / columns) * TOKEN_ROW;
            ScoringBand.drawToken(g2, card.tokens().get(index), tokenX, tokenY, TOKEN_SCALE);
        }
    }

    private static int tokenRows(Card card, int cardWidth) {
        int columns = tokenColumns(cardWidth);
        return (card.tokens().size() + columns - 1) / columns;
    }

    private static int tokenColumns(int cardWidth) {
        return Math.max(1, (cardWidth - 2 * INSET) / TOKEN_STEP);
    }

    private static List<String> titleLines(Graphics2D g2, Card card, int cardWidth) {
        g2.setFont(Fonts.ti(TITLE_SIZE));
        int maxWidth = cardWidth - 2 * INSET - (card.hasIcon() ? ICON + INSET : 0);
        return ScoringBand.wrap(g2.getFontMetrics(), card.title().toUpperCase(Locale.ROOT), maxWidth);
    }

    private static List<String> bodyLines(Graphics2D g2, Card card, int cardWidth) {
        g2.setFont(Fonts.ti(BODY_SIZE));
        FontMetrics metrics = g2.getFontMetrics();
        int maxWidth = cardWidth - 2 * INSET;
        List<String> lines = new ArrayList<>();
        for (String paragraph : card.text().split("\\R")) {
            lines.addAll(wrapAll(metrics, paragraph.trim(), maxWidth));
        }
        return lines;
    }

    private static List<String> wrapAll(FontMetrics metrics, String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String current = "";
        for (String word : text.split(" ")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (current.isEmpty() || metrics.stringWidth(candidate) <= maxWidth) {
                current = candidate;
            } else {
                lines.add(current);
                current = word;
            }
        }
        if (!current.isEmpty()) {
            lines.add(current);
        }
        return lines;
    }
}
