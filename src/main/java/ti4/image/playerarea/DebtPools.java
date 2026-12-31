package ti4.image.playerarea;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.dv8tion.jda.api.entities.emoji.CustomEmoji;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.entities.emoji.UnicodeEmoji;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.image.draw.ImageText;
import ti4.image.draw.OutlinedText;
import ti4.image.draw.PaImage;
import ti4.image.draw.PlayerTokens;
import ti4.image.draw.Strokes;
import ti4.image.draw.VerticalText;
import ti4.image.io.Fonts;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.image.io.RemoteImages;
import ti4.model.Mapper;
import ti4.service.emoji.TI4Emoji;
import ti4.service.transaction.DebtPoolIconService;

final class DebtPools {

    private static final String DEFAULT_BANK_IMAGE = "pa_debtaccount.png";
    private static final int TOKEN_ROWS = 5;
    private static final int NAME_COLUMN_WIDTH = 24;

    private DebtPools() {}

    static int draw(PlayerAreaContext ctx, Player player, int x, int y) {
        int startX = x;
        Graphics2D g2 = ctx.g2();
        g2.setStroke(Strokes.STROKE_2);
        g2.setColor(Color.WHITE);

        for (Entry<String, Map<String, Integer>> pool :
                player.getAllDebtTokens().entrySet()) {
            if (pool.getValue().values().stream().noneMatch(i -> i > 0)) {
                continue;
            }
            x = drawPool(ctx, player, pool, x, y);
        }
        return x + (startX == x ? 0 : 20);
    }

    private static int drawPool(
            PlayerAreaContext ctx, Player player, Entry<String, Map<String, Integer>> pool, int x, int y) {
        Game game = ctx.game();
        Graphics2D g2 = ctx.g2();
        String bankSource = game.getDebtPoolIcon(pool.getKey());
        if (bankSource == null) {
            if (Constants.DEBT_DEFAULT_POOL.equalsIgnoreCase(pool.getKey())) {
                bankSource = DEFAULT_BANK_IMAGE;
                PaImage.draw(g2, x, y, bankSource);
            } else {
                bankSource = DebtPoolIconService.defaultIcon(game, pool.getKey());
            }
        }
        if (!DEFAULT_BANK_IMAGE.equals(bankSource)) {
            g2.drawImage(bankImage(bankSource), x + 20, y + 15, null);
        }

        int deltaX = NAME_COLUMN_WIDTH;
        drawPoolName(ctx, pool.getKey(), x, y);

        int tokenDeltaY = 0;
        int playerCount = 0;
        int maxTokenDeltaX = 0;
        for (Entry<String, Integer> debtToken : pool.getValue().entrySet()) {
            int numTokens = debtToken.getValue();
            if (numTokens == 0) continue;
            String controlID = Mapper.getControlID(debtToken.getKey());
            if (controlID.contains("null")) {
                continue;
            }
            int tokenDeltaX =
                    drawTokenRow(ctx, player, debtToken.getKey(), controlID, numTokens, x + deltaX, y + tokenDeltaY);

            tokenDeltaY += 29;
            maxTokenDeltaX = Math.max(maxTokenDeltaX, tokenDeltaX + 35);
            playerCount++;
            if (playerCount % TOKEN_ROWS == 0) {
                tokenDeltaY = 0;
                deltaX += maxTokenDeltaX;
                maxTokenDeltaX = 0;
            }
        }
        deltaX = Math.max(deltaX + maxTokenDeltaX, 152);
        g2.drawRect(x - 2, y - 2, deltaX, 152);
        return x + deltaX + 4;
    }

    private static void drawPoolName(PlayerAreaContext ctx, String pool, int x, int y) {
        Graphics2D g2 = ctx.g2();
        String name = Constants.DEBT_DEFAULT_POOL.equalsIgnoreCase(pool)
                ? Msg.of("command.debtPool.default").build(ctx.language())
                : pool;
        if (name.equalsIgnoreCase(pool)) {
            g2.setFont(Fonts.ti(18));
            VerticalText.drawWrappedColumns(g2, pool.toUpperCase(Locale.ROOT), x - 4, y + 148, 146);
        } else {
            VerticalText.drawFitted(g2, name, x, y + 148, 146, NAME_COLUMN_WIDTH, Fonts.ti(18));
        }
    }

    private static int drawTokenRow(
            PlayerAreaContext ctx, Player player, String debtColor, String controlID, int numTokens, int x, int y) {
        Game game = ctx.game();
        Graphics2D g2 = ctx.g2();
        Player debtPlayer =
                game.getPlayerByColorID(Mapper.getColorID(debtColor)).orElse(null);
        int overflow = 0;
        if (numTokens > 12) {
            overflow = numTokens - 10;
            numTokens = 10;
        }
        boolean hideFactionIcon = debtPlayer != null && ctx.hidesStatsInArea(player, debtPlayer);

        float scale = 0.60f;
        BufferedImage controlTokenImage = ImageHelper.readScaled(ImageResources.commandToken(controlID), scale);
        int tokenDeltaX = 0;
        for (int i = 0; i < numTokens; i++) {
            PlayerTokens.drawControlToken(
                    g2,
                    controlTokenImage,
                    PlayerTokens.ownerOfToken(game.getPlayers().values(), controlID),
                    x + tokenDeltaX,
                    y + 2,
                    hideFactionIcon,
                    scale);
            tokenDeltaX += 15;
        }

        if (overflow > 0) {
            g2.setColor(Color.WHITE);
            g2.setFont(Fonts.ti(18));
            ImageText.drawString(g2, "+" + overflow, x + tokenDeltaX + 29, y + 22);
            tokenDeltaX += 2 + ImageText.stringWidth(g2, "+" + overflow);
        }
        return tokenDeltaX;
    }

    private static BufferedImage bankImage(String bankSource) {
        Emoji bankEmoji = Emoji.fromFormatted(bankSource);
        if (bankEmoji instanceof CustomEmoji customEmoji) {
            BufferedImage bankImage = RemoteImages.readScaled(customEmoji.getImageUrl(), 120, 120);
            if (bankImage != null) {
                return bankImage;
            }
            Emoji replacement =
                    TI4Emoji.findEmojiFromJustName(customEmoji.getName()).asEmoji();
            if (replacement instanceof CustomEmoji replacementCustom) {
                return RemoteImages.readScaled(replacementCustom.getImageUrl(), 120, 120);
            }
            return null;
        }
        if (bankEmoji instanceof UnicodeEmoji unicodeEmoji) {
            return unicodeEmojiImage(unicodeEmoji);
        }
        return null;
    }

    private static BufferedImage unicodeEmojiImage(UnicodeEmoji emoji) {
        BufferedImage img = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g3 = img.createGraphics();
        g3.setFont(Fonts.emoji());
        OutlinedText.draw(
                g3, emoji.getFormatted(), 20, 60, Color.white, null, null, new BasicStroke(4.0f), Color.black);
        GlyphVector gv = g3.getFont().createGlyphVector(g3.getFontRenderContext(), emoji.getFormatted());
        Rectangle rect = gv.getGlyphPixelBounds(0, g3.getFontRenderContext(), 20, 60);
        int pad = 5;
        BufferedImage cropped =
                img.getSubimage(rect.x - pad, rect.y - pad, rect.width + pad * 2, rect.height + pad * 2);
        return ImageHelper.scale(ImageHelper.square(cropped), 120, 120);
    }
}
