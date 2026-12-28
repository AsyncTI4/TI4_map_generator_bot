package ti4.image.playerarea;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.ImageLabels;
import ti4.image.draw.ImageText;
import ti4.image.draw.PlayerTokens;
import ti4.image.io.Fonts;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.settings.users.PlayerAreaStyle;

public final class ScoringBand {

    private static final int PAD = 14;
    private static final int GAP = 16;
    private static final int BOX_HEIGHT = 104;
    private static final int BOX_MIN = 64;
    private static final int BOX_MAX = 140;
    private static final int TOKENS_TOP = 34;
    private static final double TRACK_SHARE = 0.42;
    private static final float TRACK_TOKEN_SCALE = 0.45f;
    private static final int TRACK_TOKEN_PERCENT_MAX = 80;
    private static final int TRACK_TOKEN_PERCENT_STEP = 5;
    private static final int CONTROL_TOKEN_WIDTH = 73;
    private static final int CONTROL_TOKEN_HEIGHT = 48;
    private static final int TOKEN_SPACING = 4;
    private static final float SMALL_TRACK_TOKEN_SCALE = 0.32f;
    private static final int LARGE_TOKEN_STEP = 36;
    private static final int LARGE_TOKEN_ROW = 24;
    private static final int LARGE_TOKEN_MAX_ROWS = 3;
    private static final int SMALL_TOKEN_STEP = 27;
    private static final int SMALL_TOKEN_ROW = 18;
    private static final int TOKEN_GAP = 5;
    private static final int CARD_MIN_WIDTH = 250;
    private static final int CARD_MAX_WIDTH = 420;
    private static final int CARD_HEIGHT = 108;
    private static final int CARD_GAP = 12;
    private static final int CARD_TOKENS_TOP = 80;
    private static final int CARD_TOKEN_ROW = 24;
    private static final int CARD_TOKEN_STEP = 32;
    private static final float CARD_TOKEN_SCALE = 0.4f;
    private static final int STRIPE = 5;
    private static final Color STAGE_ONE = new Color(0xe67e22);
    private static final Color STAGE_TWO = new Color(0x5dade2);
    private static final Color CUSTOM = new Color(0xc3c9d4);
    private static final Color EXTENDED_GOAL = new Color(0xe58fb8);
    private static final Color SPEAKER = new Color(0xc8342f);
    private static final int SEAT_MIN = 46;
    private static final int SEAT_MAX = 76;
    private static final int SEAT_HEIGHT = 58;
    private static final int SEAT_HEIGHT_MAX = 116;
    private static final int READY_TEXT_MIN = 10;
    private static final int SEAT_GAP = 5;
    private static final int SEAT_ICON = 28;
    private static final int ORDER_CAPTION = 20;
    private static final int ROW_LABEL = 18;
    private static final float PASSED_ALPHA = 0.35f;

    public enum Stage {
        STAGE_ONE,
        STAGE_TWO,
        CUSTOM
    }

    public record Token(String controlId, @Nullable Player owner, boolean generic, boolean viewer) {}

    public record Card(Stage stage, int number, String title, int worth, boolean revealed, List<Token> scorers) {}

    public record Seat(
            Token token,
            @Nullable BufferedImage icon,
            int initiative,
            Color initiativeColour,
            boolean passed,
            boolean speaker,
            boolean active,
            @Nullable Ready ready) {}

    public record Ready(int resources, int influence) {}

    public record OrderRow(String label, List<Seat> seats) {}

    public record Data(
            int goal,
            int extendedGoal,
            int highestScore,
            Map<Integer, List<Token>> track,
            List<Card> cards,
            List<OrderRow> turnOrder,
            SupportedLanguage language) {

        public Data(int goal, int extendedGoal, int highestScore, Map<Integer, List<Token>> track, List<Card> cards) {
            this(goal, extendedGoal, highestScore, track, cards, List.of(), SupportedLanguage.EN);
        }
    }

    public record Drawn(int bottom, List<Rectangle> cardBounds) {}

    private record TrackTokens(float scale, int step, int rowStep, int columns, int boxHeight) {}

    private record CardGrid(int left, int top, int columns, int width, int height) {}

    private ScoringBand() {}

    public static Color background() {
        return DossierPaint.BACKGROUND;
    }

    public static Drawn draw(Graphics2D g2, PlayerAreaStyle style, Data data, int x, int y, int width) {
        DossierPaint.smooth(g2);
        int boxes = 1 + Math.max(data.goal(), Math.max(data.extendedGoal(), data.highestScore()));
        int cardsNeed = longestStage(data.cards()) * (CARD_MIN_WIDTH + CARD_GAP) + 2 * PAD + GAP;
        int trackRoom = Math.min((int) (width * TRACK_SHARE), Math.max(0, width - cardsNeed));
        int boxWidth = Math.clamp(trackRoom / boxes, BOX_MIN, BOX_MAX);
        TrackTokens trackTokens = trackTokens(data, boxWidth);
        CardGrid grid = cardGrid(data.cards(), x, y, width, boxes * boxWidth, trackTokens.boxHeight());
        List<Rectangle> bounds = placeCards(data.cards(), grid);
        int cardsBottom =
                bounds.stream().mapToInt(box -> box.y + box.height).max().orElse(grid.top());
        int trackBottom = y + PAD + trackTokens.boxHeight();
        int contentBottom = Math.max(trackBottom, cardsBottom);
        boolean cardsBeside = grid.left() > x + PAD;
        Rectangle strip =
                stripBounds(data.turnOrder(), x, width, boxes * boxWidth, cardsBeside, trackBottom, contentBottom);
        if (strip != null) {
            contentBottom = Math.max(contentBottom, strip.y + strip.height);
        }
        int height = contentBottom + PAD - y;

        drawBackground(g2, style, x, y, width, height);
        drawTrack(g2, style, data, x + PAD, y + PAD, boxWidth, boxes, trackTokens);
        for (int index = 0; index < data.cards().size(); index++) {
            Rectangle box = bounds.get(index);
            drawCard(g2, style, data.cards().get(index), box, data.language());
        }
        if (strip != null) {
            drawTurnOrder(g2, data.turnOrder(), strip, data.language());
        }
        return new Drawn(y + height, bounds);
    }

    @Nullable
    private static Rectangle stripBounds(
            List<OrderRow> rows,
            int x,
            int width,
            int trackWidth,
            boolean cardsBeside,
            int trackBottom,
            int contentBottom) {
        if (rows.stream().allMatch(row -> row.seats().isEmpty())) {
            return null;
        }
        int underTrack = trackBottom + GAP;
        int besideCards = stripHeight(rows, trackWidth);
        if (cardsBeside && underTrack + besideCards <= contentBottom) {
            return new Rectangle(x + PAD, underTrack, trackWidth, contentBottom - underTrack);
        }
        int fullWidth = width - 2 * PAD;
        return new Rectangle(x + PAD, contentBottom + GAP, fullWidth, stripHeight(rows, fullWidth));
    }

    static int stripHeight(List<OrderRow> rows, int width) {
        int height = ORDER_CAPTION;
        for (OrderRow row : rows) {
            if (row.seats().isEmpty()) {
                continue;
            }
            int lines = ceilDiv(row.seats().size(), seatsPerLine(width));
            height += (row.label().isEmpty() ? 0 : ROW_LABEL) + lines * (SEAT_HEIGHT + SEAT_GAP) - SEAT_GAP;
        }
        return height;
    }

    private static int seatsPerLine(int width) {
        return Math.max(1, (width + SEAT_GAP) / (SEAT_MIN + SEAT_GAP));
    }

    private static void drawTurnOrder(Graphics2D g2, List<OrderRow> rows, Rectangle strip, SupportedLanguage language) {
        DossierPaint.caption(g2, Msg.of("image.scoring.turnOrder").build(language), strip.x, strip.y + 15);
        int top = strip.y + ORDER_CAPTION;
        int perLine = seatsPerLine(strip.width);
        int seatHeight = seatHeight(rows, strip, perLine);
        int seatMax = SEAT_MAX * seatHeight / SEAT_HEIGHT;
        for (OrderRow row : rows) {
            List<Seat> seats = row.seats();
            if (seats.isEmpty()) {
                continue;
            }
            if (!row.label().isEmpty()) {
                DossierPaint.text(g2, row.label().toUpperCase(Locale.ROOT), 14, DossierPaint.MUTED, strip.x, top + 13);
                top += ROW_LABEL;
            }
            int inLine = Math.min(seats.size(), perLine);
            int seatWidth = Math.clamp((strip.width + SEAT_GAP) / inLine - SEAT_GAP, SEAT_MIN, seatMax);
            for (int index = 0; index < seats.size(); index++) {
                int seatX = strip.x + (index % perLine) * (seatWidth + SEAT_GAP);
                int seatY = top + (index / perLine) * (seatHeight + SEAT_GAP);
                drawSeat(g2, seats.get(index), new Rectangle(seatX, seatY, seatWidth, seatHeight));
            }
            top += ceilDiv(seats.size(), perLine) * (seatHeight + SEAT_GAP);
        }
    }

    private static int seatHeight(List<OrderRow> rows, Rectangle strip, int perLine) {
        int lines = 0;
        int labels = 0;
        for (OrderRow row : rows) {
            if (row.seats().isEmpty()) {
                continue;
            }
            lines += ceilDiv(row.seats().size(), perLine);
            labels += row.label().isEmpty() ? 0 : ROW_LABEL;
        }
        int room = (strip.height - ORDER_CAPTION - labels + SEAT_GAP) / Math.max(1, lines) - SEAT_GAP;
        return Math.clamp(room, SEAT_HEIGHT, SEAT_HEIGHT_MAX);
    }

    private static void drawSeat(Graphics2D g2, Seat seat, Rectangle box) {
        int x = box.x;
        int y = box.y;
        int seatWidth = box.width;
        int seatHeight = box.height;
        float scale = (float) seatHeight / SEAT_HEIGHT;
        RoundRectangle2D chip = DossierPaint.roundRect(x, y, seatWidth, seatHeight, 10);
        g2.setColor(seat.passed() ? DossierPaint.CHIP_SPENT : DossierPaint.CHIP);
        g2.fill(chip);
        if (seat.speaker()) {
            g2.setColor(SPEAKER);
            g2.fill(DossierPaint.roundRect(x, y, Math.round(6 * scale), seatHeight, 6));
        }
        Composite normal = g2.getComposite();
        if (seat.passed()) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, PASSED_ALPHA));
        }
        String initiative = seat.initiative() < 100 ? String.valueOf(seat.initiative()) : "-";
        DossierPaint.text(
                g2,
                initiative,
                Math.round(17 * scale),
                seat.initiativeColour(),
                x + Math.round(10 * scale),
                y + Math.round(18 * scale));
        int iconSize = Math.min(Math.round(SEAT_ICON * scale), seatWidth - 12);
        int iconX = x + (seatWidth - iconSize) / 2;
        int iconY = y + Math.round(19 * scale) + (Math.round(SEAT_ICON * scale) - iconSize) / 2;
        if (seat.icon() != null) {
            g2.drawImage(seat.icon(), iconX, iconY, iconSize, iconSize, null);
        } else {
            drawToken(g2, seat.token(), iconX, iconY + 1, 0.32f * iconSize / SEAT_ICON);
        }
        if (seat.ready() != null) {
            String ready = seat.ready().resources() + "/" + seat.ready().influence();
            int readySize = Math.round(12 * scale);
            while (readySize > READY_TEXT_MIN && DossierPaint.width(g2, ready, readySize) > seatWidth - 6) {
                readySize--;
            }
            int readyWidth = DossierPaint.width(g2, ready, readySize);
            DossierPaint.text(
                    g2,
                    ready,
                    readySize,
                    DossierPaint.READY,
                    x + (seatWidth - readyWidth) / 2,
                    y + seatHeight - Math.round(4 * scale));
        }
        g2.setComposite(normal);
        if (seat.passed()) {
            g2.setColor(DossierPaint.DIM);
            g2.setStroke(new BasicStroke(2f * scale));
            g2.drawLine(x + 6, y + seatHeight - Math.round(8 * scale), x + seatWidth - 6, y + Math.round(8 * scale));
        }
        if (seat.active()) {
            g2.setColor(DossierPaint.ACTIVE);
            g2.setStroke(new BasicStroke(2.5f));
            g2.draw(chip);
        }
    }

    private static TrackTokens trackTokens(Data data, int boxWidth) {
        int crowd = data.track().values().stream().mapToInt(List::size).max().orElse(0);
        int inner = boxWidth - 12;
        TrackTokens roomy = roomyTrackTokens(crowd, inner);
        if (roomy != null) {
            return roomy;
        }
        boolean large = ceilDiv(crowd, tokenColumns(inner, LARGE_TOKEN_STEP)) <= LARGE_TOKEN_MAX_ROWS;
        int step = large ? LARGE_TOKEN_STEP : SMALL_TOKEN_STEP;
        int rowStep = large ? LARGE_TOKEN_ROW : SMALL_TOKEN_ROW;
        int columns = tokenColumns(inner, step);
        int boxHeight = Math.max(BOX_HEIGHT, TOKENS_TOP + ceilDiv(crowd, columns) * rowStep + 4);
        float scale = large ? TRACK_TOKEN_SCALE : SMALL_TRACK_TOKEN_SCALE;
        return new TrackTokens(scale, step, rowStep, columns, boxHeight);
    }

    @Nullable
    private static TrackTokens roomyTrackTokens(int crowd, int inner) {
        int room = BOX_HEIGHT - TOKENS_TOP - 6;
        for (int percent = TRACK_TOKEN_PERCENT_MAX;
                percent > TRACK_TOKEN_SCALE * 100;
                percent -= TRACK_TOKEN_PERCENT_STEP) {
            float scale = percent / 100f;
            int tokenWidth = Math.round(CONTROL_TOKEN_WIDTH * scale);
            int step = tokenWidth + TOKEN_SPACING;
            int rowStep = Math.round(CONTROL_TOKEN_HEIGHT * scale) + TOKEN_SPACING;
            int columns = Math.max(1, (inner + TOKEN_SPACING) / step);
            boolean fits =
                    tokenWidth <= inner && ceilDiv(Math.max(1, crowd), columns) * rowStep - TOKEN_SPACING <= room;
            if (fits) {
                return new TrackTokens(scale, step, rowStep, columns, BOX_HEIGHT);
            }
        }
        return null;
    }

    static int tokenColumns(int innerWidth, int step) {
        return Math.max(1, (innerWidth + TOKEN_GAP) / step);
    }

    private static CardGrid cardGrid(List<Card> cards, int x, int y, int width, int trackWidth, int boxHeight) {
        int besideLeft = x + PAD + trackWidth + GAP;
        int besideWidth = x + width - PAD - besideLeft;
        boolean beside = besideWidth >= 2 * CARD_MIN_WIDTH + CARD_GAP;
        int left = beside ? besideLeft : x + PAD;
        int available = beside ? besideWidth : width - 2 * PAD;
        int top = beside ? y + PAD : y + PAD + boxHeight + GAP;
        int fitting = Math.max(1, (available + CARD_GAP) / (CARD_MIN_WIDTH + CARD_GAP));
        int columns = Math.clamp(longestStage(cards), 1, fitting);
        int cardWidth = Math.clamp((available - (columns - 1) * CARD_GAP) / columns, CARD_MIN_WIDTH, CARD_MAX_WIDTH);
        int crowd = cards.stream().mapToInt(card -> card.scorers().size()).max().orElse(0);
        int tokenRows = Math.max(1, ceilDiv(crowd, cardTokenColumns(cardWidth)));
        return new CardGrid(left, top, columns, cardWidth, CARD_HEIGHT + (tokenRows - 1) * CARD_TOKEN_ROW);
    }

    private static int longestStage(List<Card> cards) {
        int longest = 0;
        int run = 0;
        Stage previous = null;
        for (Card card : cards) {
            boolean newStage = previous != null && card.stage() != previous && card.stage() != Stage.CUSTOM;
            run = newStage ? 1 : run + 1;
            longest = Math.max(longest, run);
            previous = card.stage();
        }
        return longest;
    }

    private static int cardTokenColumns(int cardWidth) {
        return Math.max(1, (cardWidth - 20) / CARD_TOKEN_STEP);
    }

    private static int ceilDiv(int value, int divisor) {
        return (value + divisor - 1) / divisor;
    }

    private static List<Rectangle> placeCards(List<Card> cards, CardGrid grid) {
        List<Rectangle> bounds = new ArrayList<>();
        int row = 0;
        int column = 0;
        Stage previous = null;
        for (Card card : cards) {
            boolean newStage = previous != null && card.stage() != previous && card.stage() != Stage.CUSTOM;
            if (column > 0 && (column >= grid.columns() || newStage)) {
                row++;
                column = 0;
            }
            int cardX = grid.left() + column * (grid.width() + CARD_GAP);
            int cardY = grid.top() + row * (grid.height() + CARD_GAP);
            bounds.add(new Rectangle(cardX, cardY, grid.width(), grid.height()));
            column++;
            previous = card.stage();
        }
        return List.copyOf(bounds);
    }

    static void drawBackground(Graphics2D g2, PlayerAreaStyle style, int x, int y, int width, int height) {
        g2.setColor(DossierPaint.BACKGROUND);
        g2.fillRect(x, y, width, height);
        g2.setColor(DossierPaint.EDGE);
        if (style == PlayerAreaStyle.DRAWN) {
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(x + 1, y + 1, width - 3, height - 3, 22, 22);
        } else {
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRect(x + 1, y + 1, width - 3, height - 3);
        }
    }

    private static void drawTrack(
            Graphics2D g2,
            PlayerAreaStyle style,
            Data data,
            int x,
            int y,
            int boxWidth,
            int boxes,
            TrackTokens trackTokens) {
        for (int score = 0; score < boxes; score++) {
            int boxX = x + score * boxWidth;
            Shape box = shape(style, boxX + 2, y, boxWidth - 4, trackTokens.boxHeight(), 12);
            if (style == PlayerAreaStyle.DRAWN) {
                g2.setColor(score <= data.goal() ? DossierPaint.CHIP : DossierPaint.CHIP_SPENT);
                g2.fill(box);
            }
            g2.setStroke(new BasicStroke(score == data.goal() ? 2.5f : 1.2f));
            g2.setColor(boxEdge(data, score));
            g2.draw(box);
            Color number = score <= data.goal() ? DossierPaint.TEXT : DossierPaint.DIM;
            DossierPaint.text(g2, String.valueOf(score), 26, number, boxX + 10, y + 26);
            List<Token> tokens = data.track().getOrDefault(score, List.of());
            drawTrackTokens(g2, tokens, boxX + 6, y + TOKENS_TOP, trackTokens);
        }
    }

    private static Color boxEdge(Data data, int score) {
        if (score == data.goal()) return DossierPaint.ACTIVE;
        if (score > data.goal() && score <= data.extendedGoal()) return EXTENDED_GOAL;
        return score <= data.goal() ? DossierPaint.EDGE : DossierPaint.withAlpha(DossierPaint.EDGE, 120);
    }

    private static void drawTrackTokens(Graphics2D g2, List<Token> tokens, int x, int y, TrackTokens layout) {
        for (int index = 0; index < tokens.size(); index++) {
            int tokenX = x + (index % layout.columns()) * layout.step();
            int tokenY = y + (index / layout.columns()) * layout.rowStep();
            drawToken(g2, tokens.get(index), tokenX, tokenY, layout.scale());
        }
    }

    private static void drawCard(
            Graphics2D g2, PlayerAreaStyle style, Card card, Rectangle box, SupportedLanguage language) {
        Color accent = switch (card.stage()) {
            case STAGE_ONE -> STAGE_ONE;
            case STAGE_TWO -> STAGE_TWO;
            case CUSTOM -> CUSTOM;
        };
        RoundRectangle2D outline = DossierPaint.roundRect(box.x, box.y, box.width, box.height, 12);
        Shape frame = shape(style, box.x, box.y, box.width, box.height, 12);
        if (style == PlayerAreaStyle.DRAWN) {
            g2.setColor(card.revealed() ? DossierPaint.PANEL : DossierPaint.CHIP_SPENT);
            g2.fill(frame);
        }
        if (!card.revealed()) {
            DossierPaint.hatch(g2, outline);
        }
        g2.setColor(DossierPaint.withAlpha(accent, card.revealed() ? 255 : 90));
        g2.fillRect(box.x, box.y, box.width, STRIPE);
        if (style != PlayerAreaStyle.EMOJI) {
            g2.setStroke(new BasicStroke(1.5f));
            g2.setColor(card.revealed() ? DossierPaint.withAlpha(accent, 150) : DossierPaint.EDGE);
            g2.draw(frame);
        }
        String caption = stageLabel(card, language) + " · " + card.worth() + " " + ImageLabels.victoryPoints(language);
        DossierPaint.caption(g2, caption.toUpperCase(Locale.ROOT), box.x + 10, box.y + 24);
        drawTitle(g2, card, box.x + 10, box.y + 50, box.width - 20);
        drawCardTokens(g2, card.scorers(), box.x + 10, box.y + CARD_TOKENS_TOP, cardTokenColumns(box.width));
    }

    private static String stageLabel(Card card, SupportedLanguage language) {
        String number = card.number() > 0 ? " (" + card.number() + ")" : "";
        return switch (card.stage()) {
            case STAGE_ONE -> Msg.of("image.scoring.stageOne").build(language) + number;
            case STAGE_TWO -> Msg.of("image.scoring.stageTwo").build(language) + number;
            case CUSTOM -> Msg.of("image.scoring.other").build(language);
        };
    }

    private static void drawTitle(Graphics2D g2, Card card, int x, int baseline, int maxWidth) {
        g2.setFont(Fonts.ti(19));
        g2.setColor(card.revealed() ? DossierPaint.TEXT : DossierPaint.DIM);
        FontMetrics metrics = g2.getFontMetrics();
        List<String> lines = wrap(metrics, card.title().toUpperCase(Locale.ROOT), maxWidth);
        for (int line = 0; line < lines.size(); line++) {
            ImageText.drawString(g2, lines.get(line), x, baseline + line * 22);
        }
    }

    static List<String> wrap(FontMetrics metrics, String text, int maxWidth) {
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
        if (lines.size() > 2) {
            String rest = String.join(" ", lines.subList(1, lines.size()));
            lines = List.of(lines.getFirst(), rest);
        }
        return lines.stream()
                .map(line -> DossierPaint.fit(metrics, line, maxWidth))
                .toList();
    }

    private static void drawCardTokens(Graphics2D g2, List<Token> tokens, int x, int y, int columns) {
        List<Token> ordered =
                new ArrayList<>(tokens.stream().filter(Token::viewer).toList());
        ordered.addAll(tokens.stream().filter(token -> !token.viewer()).toList());
        for (int index = 0; index < ordered.size(); index++) {
            int tokenX = x + (index % columns) * CARD_TOKEN_STEP;
            int tokenY = y + (index / columns) * CARD_TOKEN_ROW;
            drawToken(g2, ordered.get(index), tokenX, tokenY, CARD_TOKEN_SCALE);
        }
    }

    static void drawToken(Graphics2D g2, Token token, int x, int y, float scale) {
        BufferedImage image = ImageHelper.readScaled(ImageResources.commandToken(token.controlId()), scale);
        if (image == null) {
            return;
        }
        if (token.viewer()) {
            g2.setColor(DossierPaint.ACTIVE);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(x - 3, y - 3, image.getWidth() + 6, image.getHeight() + 6, 8, 8);
        }
        PlayerTokens.drawControlToken(g2, image, token.owner(), x, y, token.generic(), scale);
    }

    static Shape shape(PlayerAreaStyle style, int x, int y, int width, int height, int arc) {
        if (style == PlayerAreaStyle.EMOJI) {
            return new Rectangle(x, y, width, height);
        }
        return DossierPaint.roundRect(x, y, width, height, arc);
    }
}
