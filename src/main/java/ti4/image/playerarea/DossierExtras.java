package ti4.image.playerarea;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import ti4.game.Player;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.model.Mapper;
import ti4.service.VeiledHeartService.VeiledCardType;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.playerarea.PlayerAreaExtras;
import ti4.service.playerarea.PlayerAreaExtras.CapturedUnit;
import ti4.service.playerarea.PlayerAreaExtras.ColorToken;
import ti4.service.playerarea.PlayerAreaExtras.Extra;
import ti4.service.playerarea.PlayerAreaExtras.Icon;
import ti4.service.playerarea.PlayerAreaExtras.Part;
import ti4.service.playerarea.PlayerAreaExtras.Token;
import ti4.settings.users.PlayerAreaStyle;

final class DossierExtras {

    private static final int GAP = 14;
    private static final int PAD = 12;
    private static final int CAPTION_HEIGHT = 26;
    private static final int CAPTION_SIZE = 13;
    private static final int ENTRY_HEIGHT = 40;
    private static final int ICON = 28;
    private static final int ICON_STEP = 32;
    private static final int LABEL_SIZE = 17;
    private static final int VALUE_SIZE = 22;
    private static final int ENTRY_SPACING = 14;
    private static final int LEGACY_HEIGHT = 110;
    private static final float DIM_ALPHA = 0.35f;
    private static final int PROBE_PADDING = 60;
    private static final int PROBE_HEIGHT = 420;
    private static final int PROBE_RIGHT_EDGE = 100_000;

    private interface LegacyRender {
        @Nullable
        BufferedImage render(PlayerAreaContext ctx, Player player);
    }

    private record Fallback(String caption, LegacyRender render) {}

    private static final List<Fallback> FALLBACKS = List.of(
            strip("Blueprints", HomebrewStripCards::drawBentorBlueprints),
            strip("Omen dice", HomebrewStripCards::drawOmenDice),
            strip("Borrowed commanders", LeaderCards::drawBorrowedCommanders),
            strip("Veiled cards", DossierExtras::drawVeiledCards),
            strip("Faction tech not researched", FactionTechCards::draw),
            right("Monument", MonumentSlot::draw),
            right("Gen synthesis", StasisCards::drawGenSynthesis),
            right("Corsairs cove", StasisCards::drawCorsairsCove),
            right("Tyrant & group", DossierExtras::drawTyrantAndGroups),
            right("Counters", HonorAndPathCounters::draw),
            right("Vault", WinnuVault::draw),
            right("Breach & sever", CrimsonRebellionTokens::draw),
            right("Hive tokens", TheodisiTokenSupplies::draw),
            right("Dream nexus", DreamNexusTokens::draw),
            right("Valefar Z", ValefarZTokens::draw));

    private record Placed(BufferedImage image, int x, int y) {}

    private final PlayerAreaStyle style;
    private final List<Placed> placed = new ArrayList<>();
    private final int height;

    private DossierExtras(PlayerAreaContext ctx, Player player, PlayerAreaStyle style, int width) {
        this.style = style;
        List<BufferedImage> tiles = new ArrayList<>();
        for (Extra extra : PlayerAreaExtras.of(ctx.game(), player)) {
            tiles.add(tile(extra));
        }
        for (Fallback fallback : FALLBACKS) {
            BufferedImage legacy = fallback.render().render(ctx, player);
            if (legacy != null) {
                tiles.add(legacyTile(fallback.caption(), legacy));
            }
        }
        height = flow(tiles, width);
    }

    static DossierExtras of(PlayerAreaContext ctx, Player player, PlayerAreaStyle style, int width) {
        return new DossierExtras(ctx, player, style, width);
    }

    int height() {
        return height;
    }

    void draw(Graphics2D g2, int x, int y) {
        for (Placed tile : placed) {
            g2.drawImage(tile.image(), x + tile.x(), y + tile.y(), null);
        }
    }

    private int flow(List<BufferedImage> tiles, int width) {
        int cursorX = 0;
        int rowTop = 0;
        int rowHeight = 0;
        for (BufferedImage tile : tiles) {
            if (cursorX > 0 && cursorX + tile.getWidth() > width) {
                rowTop += rowHeight + GAP;
                cursorX = 0;
                rowHeight = 0;
            }
            placed.add(new Placed(tile, cursorX, rowTop));
            cursorX += tile.getWidth() + GAP;
            rowHeight = Math.max(rowHeight, tile.getHeight());
        }
        return tiles.isEmpty() ? 0 : rowTop + rowHeight;
    }

    private BufferedImage tile(Extra extra) {
        Graphics2D measuring = scratchGraphics();
        List<Integer> widths = new ArrayList<>();
        try {
            for (Part part : extra.parts()) {
                widths.add(partWidth(measuring, part));
            }
        } finally {
            measuring.dispose();
        }
        int partsWidth = extra.stacked()
                ? widths.stream().mapToInt(Integer::intValue).max().orElse(0)
                : widths.stream().mapToInt(Integer::intValue).sum();
        String caption = extra.caption().toUpperCase(Locale.ROOT);
        int contentWidth = Math.max(partsWidth, captionWidth(caption));
        int rows = extra.stacked() ? extra.parts().size() : 1;
        int tileWidth = contentWidth + 2 * PAD;
        int tileHeight = CAPTION_HEIGHT + rows * ENTRY_HEIGHT + PAD;
        BufferedImage image = new BufferedImage(tileWidth, tileHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try {
            DossierPaint.smooth(g2);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawTileFrame(g2, tileWidth, tileHeight, caption);
            int x = PAD;
            int y = CAPTION_HEIGHT;
            for (int index = 0; index < extra.parts().size(); index++) {
                int partWidth = extra.stacked() ? contentWidth : widths.get(index);
                drawPart(g2, extra.parts().get(index), x, y, partWidth);
                if (extra.stacked()) {
                    y += ENTRY_HEIGHT;
                } else {
                    x += partWidth;
                }
            }
        } finally {
            g2.dispose();
        }
        return image;
    }

    private BufferedImage legacyTile(String caption, BufferedImage legacy) {
        String upper = caption.toUpperCase(Locale.ROOT);
        int legacyHeight = Math.min(LEGACY_HEIGHT, legacy.getHeight());
        int legacyWidth = legacy.getWidth() * legacyHeight / legacy.getHeight();
        int tileWidth = Math.max(legacyWidth, captionWidth(upper)) + 2 * PAD;
        int tileHeight = CAPTION_HEIGHT + legacyHeight + PAD;
        BufferedImage image = new BufferedImage(tileWidth, tileHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try {
            DossierPaint.smooth(g2);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawTileFrame(g2, tileWidth, tileHeight, upper);
            g2.drawImage(legacy, PAD, CAPTION_HEIGHT, legacyWidth, legacyHeight, null);
        } finally {
            g2.dispose();
        }
        return image;
    }

    private void drawTileFrame(Graphics2D g2, int tileWidth, int tileHeight, String caption) {
        if (style == PlayerAreaStyle.DRAWN) {
            DossierPaint.panel(g2, 0, 0, tileWidth - 1, tileHeight - 1);
        } else if (style == PlayerAreaStyle.EMOJI_LABELLED) {
            g2.setColor(DossierPaint.EDGE);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(0, 0, tileWidth - 1, tileHeight - 1, 12, 12);
        }
        DossierPaint.caption(g2, caption, PAD, 19);
    }

    private static int captionWidth(String caption) {
        Graphics2D measuring = scratchGraphics();
        try {
            return DossierPaint.width(measuring, caption, CAPTION_SIZE);
        } finally {
            measuring.dispose();
        }
    }

    private static int partWidth(Graphics2D measuring, Part part) {
        int width = part.icons().size() * ICON_STEP;
        if (!part.label().isEmpty()) {
            width += DossierPaint.width(measuring, part.label().toUpperCase(Locale.ROOT), LABEL_SIZE) + 8;
        }
        if (!part.value().isEmpty()) {
            width += DossierPaint.width(measuring, part.value().toUpperCase(Locale.ROOT), VALUE_SIZE) + 6;
        }
        return width + ENTRY_SPACING;
    }

    private void drawPart(Graphics2D g2, Part part, int x, int y, int partWidth) {
        if (style == PlayerAreaStyle.DRAWN) {
            g2.setColor(part.dim() ? DossierPaint.CHIP_SPENT : DossierPaint.CHIP);
            g2.fill(DossierPaint.roundRect(x - 4, y + 2, partWidth - 6, ENTRY_HEIGHT - 6, 10));
        }
        int cursor = x;
        Composite normal = g2.getComposite();
        if (part.dim()) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, DIM_ALPHA));
        }
        for (Icon icon : part.icons()) {
            BufferedImage image = iconImage(icon);
            if (image != null) {
                g2.drawImage(image, cursor, y + 6, ICON, ICON, null);
            }
            cursor += ICON_STEP;
        }
        g2.setComposite(normal);
        Color colour = part.dim() ? DossierPaint.DIM : DossierPaint.TEXT;
        if (!part.label().isEmpty()) {
            cursor = DossierPaint.text(g2, part.label().toUpperCase(Locale.ROOT), LABEL_SIZE, colour, cursor, y + 26)
                    + 8;
        }
        if (!part.value().isEmpty()) {
            DossierPaint.text(g2, part.value().toUpperCase(Locale.ROOT), VALUE_SIZE, colour, cursor, y + 28);
        }
    }

    @Nullable
    private static BufferedImage iconImage(Icon icon) {
        String path = switch (icon) {
            case ColorToken token -> ImageResources.commandToken(Mapper.getControlID(token.color()));
            case CapturedUnit unit -> ImageResources.unit(unit.key());
            case Token token -> token.imagePath();
        };
        return path == null ? null : ImageHelper.readScaled(path, ICON, ICON);
    }

    private static Graphics2D scratchGraphics() {
        return new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
    }

    private static Fallback strip(String caption, StripBlock block) {
        return new Fallback(caption, (ctx, player) -> renderStrip(ctx, player, block));
    }

    private static Fallback right(String caption, RightBlock block) {
        return new Fallback(caption, (ctx, player) -> renderRight(ctx, player, block));
    }

    @Nullable
    private static BufferedImage renderStrip(PlayerAreaContext ctx, Player player, StripBlock block) {
        int width = probe(ctx, probeContext -> block.draw(probeContext, player, 0, PROBE_PADDING));
        if (width <= 0) {
            return null;
        }
        return renderCropped(
                ctx, width, canvasContext -> block.draw(canvasContext, player, PROBE_PADDING, PROBE_PADDING));
    }

    @Nullable
    private static BufferedImage renderRight(PlayerAreaContext ctx, Player player, RightBlock block) {
        AreaSlot probeSlot = new AreaSlot(0, PROBE_RIGHT_EDGE);
        int width = probe(ctx, probeContext -> block.draw(probeContext, probeSlot, player, 0, PROBE_PADDING));
        if (width <= 0) {
            return null;
        }
        AreaSlot slot = new AreaSlot(PROBE_PADDING, PROBE_PADDING + width);
        return renderCropped(ctx, width, canvasContext -> block.draw(canvasContext, slot, player, 0, PROBE_PADDING));
    }

    private interface Drawing {
        int draw(PlayerAreaContext ctx);
    }

    private static int probe(PlayerAreaContext ctx, Drawing drawing) {
        Graphics2D g2 = scratchGraphics();
        try {
            return drawing.draw(ctx.drawingOn(g2));
        } finally {
            g2.dispose();
        }
    }

    @Nullable
    private static BufferedImage renderCropped(PlayerAreaContext ctx, int width, Drawing drawing) {
        BufferedImage canvas = new BufferedImage(width + 2 * PROBE_PADDING, PROBE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = canvas.createGraphics();
        try {
            DossierPaint.smooth(g2);
            drawing.draw(ctx.drawingOn(g2));
        } finally {
            g2.dispose();
        }
        Rectangle drawn = drawnBounds(canvas);
        return drawn == null ? null : canvas.getSubimage(drawn.x, drawn.y, drawn.width, drawn.height);
    }

    @Nullable
    private static Rectangle drawnBounds(BufferedImage image) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            return null;
        }
        return new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    private static int drawVeiledCards(PlayerAreaContext ctx, Player player, int x, int y) {
        if (!ctx.game().isVeiledHeartMode()) {
            return x;
        }
        int deltaX = 0;
        for (VeiledCardType type : VeiledCardType.values()) {
            deltaX = VeiledCards.draw(ctx.g2(), x, y, type, deltaX, player);
        }
        return x + deltaX;
    }

    private static int drawTyrantAndGroups(
            PlayerAreaContext ctx, AreaSlot slot, Player player, int xDeltaFromRight, int y) {
        if (!player.isTyrant() && !MegagameGroupService.isActive(ctx.game())) {
            return xDeltaFromRight;
        }
        return SpeakerAndTyrant.draw(ctx, slot, player, xDeltaFromRight, y);
    }
}
