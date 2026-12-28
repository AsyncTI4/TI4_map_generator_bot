package ti4.image.playerarea;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import ti4.game.Game;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.playerarea.PlayerAreaExtras.Extra;
import ti4.service.playerarea.PlayerAreaExtras.Icon;
import ti4.service.playerarea.PlayerAreaExtras.Part;
import ti4.service.playerarea.PlayerAreaFacts.Item;
import ti4.service.playerarea.PlayerAreaText;

final class DossierFooter {

    private static final int TOP = 6;
    private static final int BOTTOM = 4;
    private static final int TEXT_LINE = 30;
    private static final int ICON_LINE = 40;
    private static final int ICON = 30;
    private static final int ICON_STEP = 33;
    private static final int CAPTION_SIZE = 14;
    private static final int LABEL_SIZE = 17;
    private static final int VALUE_SIZE = 20;
    private static final int ABILITY_SIZE = 17;
    private static final int EXTRA_GAP = 30;
    private static final int LABEL_GAP = 12;
    private static final int PART_GAP = 10;
    private static final float DIM_ALPHA = 0.35f;
    private static final String SEPARATOR = "  ·  ";

    private enum Kind {
        EXTRA,
        LABEL,
        ABILITY
    }

    private interface Drawer {
        void draw(Graphics2D g2, int x, int lineTop, int lineHeight);
    }

    private record Piece(Kind kind, int width, boolean tall, Drawer drawer) {}

    private record Placed(Piece piece, int x, boolean separator) {}

    private record Line(List<Placed> pieces, boolean tall) {
        int height() {
            return tall ? ICON_LINE : TEXT_LINE;
        }
    }

    private final DossierExtras extras;
    private final List<Line> lines;
    private final int separatorWidth;

    private DossierFooter(
            Graphics2D measuring,
            Game game,
            DossierExtras extras,
            List<Item> abilities,
            int width,
            SupportedLanguage language) {
        this.extras = extras;
        this.separatorWidth = DossierPaint.width(measuring, SEPARATOR, ABILITY_SIZE);
        List<Piece> extraPieces = new ArrayList<>();
        for (Extra extra : extras.inline()) {
            extraPieces.add(extraPiece(measuring, extra));
        }
        List<Piece> abilityPieces = new ArrayList<>();
        if (!abilities.isEmpty()) {
            abilityPieces.add(labelPiece(measuring, language));
            for (Item ability : abilities) {
                abilityPieces.add(abilityPiece(measuring, game, ability));
            }
        }
        this.lines = layout(extraPieces, abilityPieces, width);
    }

    private List<Line> layout(List<Piece> extraPieces, List<Piece> abilityPieces, int width) {
        int extrasWidth = rowWidth(extraPieces);
        boolean shareOneLine = !extraPieces.isEmpty()
                && !abilityPieces.isEmpty()
                && extrasWidth + EXTRA_GAP + rowWidth(abilityPieces) <= width;
        if (shareOneLine) {
            List<Placed> placed = new ArrayList<>(
                    flow(extraPieces, 0, width, false).getFirst().pieces());
            placed.addAll(flow(abilityPieces, extrasWidth + EXTRA_GAP, width, true)
                    .getFirst()
                    .pieces());
            return List.of(line(placed));
        }
        List<Line> stacked = new ArrayList<>(flow(extraPieces, 0, width, false));
        stacked.addAll(flow(abilityPieces, 0, width, true));
        return List.copyOf(stacked);
    }

    private int rowWidth(List<Piece> pieces) {
        int total = 0;
        Kind previous = null;
        for (Piece piece : pieces) {
            total += gapBetween(previous, piece.kind()) + piece.width();
            previous = piece.kind();
        }
        return total;
    }

    static DossierFooter of(
            Graphics2D measuring,
            Game game,
            DossierExtras extras,
            List<Item> abilities,
            int width,
            SupportedLanguage language) {
        return new DossierFooter(measuring, game, extras, abilities, width, language);
    }

    int height() {
        if (lines.isEmpty()) {
            return 0;
        }
        return TOP + lines.stream().mapToInt(Line::height).sum() + BOTTOM;
    }

    void draw(Graphics2D g2, int x, int y) {
        int lineTop = y + TOP;
        for (Line line : lines) {
            for (Placed placed : line.pieces()) {
                if (placed.separator()) {
                    int baseline = lineTop + line.height() / 2 + 7;
                    DossierPaint.text(
                            g2, SEPARATOR, ABILITY_SIZE, DossierPaint.DIM, x + placed.x() - separatorWidth, baseline);
                }
                placed.piece().drawer().draw(g2, x + placed.x(), lineTop, line.height());
            }
            lineTop += line.height();
        }
    }

    private List<Line> flow(List<Piece> pieces, int start, int end, boolean centred) {
        int width = end - start;
        List<Line> flowed = new ArrayList<>();
        List<Placed> current = new ArrayList<>();
        int cursor = 0;
        for (int index = 0; index < pieces.size(); index++) {
            Piece piece = pieces.get(index);
            Kind previous = current.isEmpty() ? null : current.getLast().piece().kind();
            int gap = gapBetween(previous, piece.kind());
            int needed = piece.width();
            if (piece.kind() == Kind.LABEL && index + 1 < pieces.size()) {
                needed += LABEL_GAP + pieces.get(index + 1).width();
            }
            if (!current.isEmpty() && cursor + gap + needed > width) {
                flowed.add(line(shifted(current, start, width, cursor, centred)));
                current = new ArrayList<>();
                cursor = 0;
                gap = 0;
            }
            boolean separator = gap == separatorWidth && previous == Kind.ABILITY;
            current.add(new Placed(piece, cursor + gap, separator));
            cursor += gap + piece.width();
        }
        if (!current.isEmpty()) {
            flowed.add(line(shifted(current, start, width, cursor, centred)));
        }
        return List.copyOf(flowed);
    }

    private static List<Placed> shifted(List<Placed> pieces, int start, int width, int used, boolean centred) {
        int offset = start + (centred ? Math.max(0, (width - used) / 2) : 0);
        return pieces.stream()
                .map(placed -> new Placed(placed.piece(), placed.x() + offset, placed.separator()))
                .toList();
    }

    private static Line line(List<Placed> pieces) {
        boolean tall = pieces.stream().anyMatch(placed -> placed.piece().tall());
        return new Line(List.copyOf(pieces), tall);
    }

    private int gapBetween(Kind previous, Kind next) {
        if (previous == null) return 0;
        if (previous == Kind.ABILITY && next == Kind.ABILITY) return separatorWidth;
        if (previous == Kind.LABEL) return LABEL_GAP;
        return EXTRA_GAP;
    }

    private static int baseline(int lineTop, int lineHeight) {
        return lineTop + lineHeight / 2 + 7;
    }

    private static Piece labelPiece(Graphics2D measuring, SupportedLanguage language) {
        String label = Msg.of("image.dossier.abilities").build(language);
        int width = DossierPaint.width(measuring, label, 15);
        return new Piece(
                Kind.LABEL,
                width,
                false,
                (g2, x, lineTop, lineHeight) ->
                        DossierPaint.text(g2, label, 15, DossierPaint.MUTED, x, baseline(lineTop, lineHeight)));
    }

    private static Piece abilityPiece(Graphics2D measuring, Game game, Item ability) {
        String name = PlayerAreaText.itemName(game, ability).toUpperCase(Locale.ROOT);
        Color colour = ability.isSpent() ? DossierPaint.DIM : DossierPaint.TEXT;
        int width = DossierPaint.width(measuring, name, ABILITY_SIZE);
        return new Piece(
                Kind.ABILITY,
                width,
                false,
                (g2, x, lineTop, lineHeight) ->
                        DossierPaint.text(g2, name, ABILITY_SIZE, colour, x, baseline(lineTop, lineHeight)));
    }

    private Piece extraPiece(Graphics2D measuring, Extra extra) {
        String caption = extra.caption().toUpperCase(Locale.ROOT);
        int width = DossierPaint.width(measuring, caption, CAPTION_SIZE) + LABEL_GAP;
        boolean tall = false;
        for (Part part : extra.parts()) {
            width += partWidth(measuring, part) + PART_GAP;
            tall |= !part.icons().isEmpty();
        }
        return new Piece(
                Kind.EXTRA,
                width - PART_GAP,
                tall,
                (g2, x, lineTop, lineHeight) -> drawExtra(g2, caption, extra.parts(), x, lineTop, lineHeight));
    }

    private static int partWidth(Graphics2D measuring, Part part) {
        int width = part.icons().size() * ICON_STEP;
        if (!part.label().isEmpty()) {
            width += DossierPaint.width(measuring, part.label().toUpperCase(Locale.ROOT), LABEL_SIZE) + 6;
        }
        if (!part.value().isEmpty()) {
            width += DossierPaint.width(measuring, part.value().toUpperCase(Locale.ROOT), VALUE_SIZE);
        }
        return width;
    }

    private void drawExtra(Graphics2D g2, String caption, List<Part> parts, int x, int lineTop, int lineHeight) {
        int baseline = baseline(lineTop, lineHeight);
        int cursor = DossierPaint.text(g2, caption, CAPTION_SIZE, DossierPaint.MUTED, x, baseline - 2) + LABEL_GAP;
        for (Part part : parts) {
            cursor = drawPart(g2, part, cursor, lineTop + (lineHeight - ICON) / 2, baseline) + PART_GAP;
        }
    }

    private int drawPart(Graphics2D g2, Part part, int x, int iconTop, int baseline) {
        int cursor = x;
        Composite normal = g2.getComposite();
        if (part.dim()) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, DIM_ALPHA));
        }
        for (Icon icon : part.icons()) {
            BufferedImage image = extras.iconImage(icon);
            if (image != null) {
                g2.drawImage(image, cursor, iconTop, ICON, ICON, null);
            }
            cursor += ICON_STEP;
        }
        g2.setComposite(normal);
        Color colour = part.dim() ? DossierPaint.DIM : DossierPaint.TEXT;
        if (!part.label().isEmpty()) {
            cursor = DossierPaint.text(g2, part.label().toUpperCase(Locale.ROOT), LABEL_SIZE, colour, cursor, baseline)
                    + 6;
        }
        if (!part.value().isEmpty()) {
            cursor = DossierPaint.text(g2, part.value().toUpperCase(Locale.ROOT), VALUE_SIZE, colour, cursor, baseline);
        }
        return cursor;
    }
}
