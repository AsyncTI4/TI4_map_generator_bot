package ti4.image.playerarea;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.ModelType;
import ti4.image.draw.FactionIcons;
import ti4.image.draw.PaImage;
import ti4.image.draw.Strokes;
import ti4.image.draw.VerticalText;
import ti4.image.io.Fonts;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.Source.ComponentSource;

final class OwnedPromissoryNotes {

    private static final int CARD_STEP = 48;
    private static final Comparator<String> BY_NAME = (id1, id2) -> Mapper.getPromissoryNote(id1)
            .getName()
            .compareToIgnoreCase(Mapper.getPromissoryNote(id2).getName());

    private OwnedPromissoryNotes() {}

    static int draw(PlayerAreaContext ctx, Player player, int x, int y) {
        if (player.getPromissoryNotesOwned().isEmpty()) {
            return x;
        }
        ctx.g2().setStroke(Strokes.STROKE_2);
        List<String> ownedPNs = new ArrayList<>(player.getPromissoryNotesOwned());
        ownedPNs.sort(BY_NAME);

        int deltaX = 0;
        boolean addedPNs = false;
        for (String pnID : ownedPNs) {
            PromissoryNoteModel promissoryNote = Mapper.getPromissoryNote(pnID);
            if (!ctx.game().isShowOwnedPNsInPlayerArea()
                    && promissoryNote.getFaction().isEmpty()
                    && !promissoryNote.getPlayImmediately()) {
                continue;
            }
            drawNote(ctx, pnID, promissoryNote, x + deltaX, y);
            deltaX += CARD_STEP;
            addedPNs = true;
        }
        return x + deltaX + (addedPNs ? 20 : 0);
    }

    private static void drawNote(PlayerAreaContext ctx, String pnID, PromissoryNoteModel promissoryNote, int x, int y) {
        Game game = ctx.game();
        Graphics2D g2 = ctx.g2();
        String light = promissoryNote.getSource() == ComponentSource.promises_promises
                ? "pa_promissory_light_pp.png"
                : "pa_promissory_light.png";
        PaImage.drawScaled(g2, x + 1, y + 1, light, 38, 28);
        if (game.isFrankenGame() && promissoryNote.getFaction().isPresent()) {
            FactionIcons.drawFaction(g2, promissoryNote.getFaction().get(), x - 1, y + 108, 42, 42);
        }
        Player holder = !game.isFowMode() && promissoryNote.getPlayArea() ? holderOf(game, pnID) : null;
        g2.setColor(holder != null ? Color.GRAY : Color.WHITE);

        drawName(ctx, promissoryNote, x, y);
        CardRect.draw(ctx, x - 2, y - 2, CardRect.WIDTH, CardRect.HEIGHT, promissoryNote);
        FactionIcons.drawFaded(g2, holder, x - 1, y + 25, 42, 42, 0.5f);
    }

    static void drawName(PlayerAreaContext ctx, PromissoryNoteModel note, int x, int y) {
        Graphics2D g2 = ctx.g2();
        boolean plots = "dspntnel".equals(note.getAlias());
        String english = plots ? "Plots Within Plots" : note.getShortName();
        String name = Mapper.getLocalizedText()
                .shortName(ModelType.PROMISSORY_NOTE, note.getAlias(), english, ctx.language());
        boolean shrink = plots || note.getShrinkName();
        Font font = Fonts.ti(shrink ? 16 : 18);
        int length = plots ? 150 : 120;
        if (english.equals(name)) {
            g2.setFont(font);
            VerticalText.drawOneOrTwoLines(g2, english, x + (shrink ? 9 : 7), y + 144, length);
        } else {
            VerticalText.drawFitted(g2, name, x, y + 144, Math.min(length, 144), CARD_STEP - 2, font);
        }
    }

    private static Player holderOf(Game game, String pnID) {
        for (Player player : game.getRealPlayers()) {
            if (player.getPromissoryNotesInPlayArea().contains(pnID)) {
                return player;
            }
        }
        return null;
    }
}
