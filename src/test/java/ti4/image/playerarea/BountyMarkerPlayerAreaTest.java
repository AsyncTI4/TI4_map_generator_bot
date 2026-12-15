package ti4.image.playerarea;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionBountyHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.image.draw.WebsiteOverlays;
import ti4.model.Mapper;
import ti4.service.fow.FogViewer;
import ti4.settings.users.PlayerAreaLayout;
import ti4.settings.users.PlayerAreaStyle;
import ti4.testUtils.BaseTi4Test;

class BountyMarkerPlayerAreaTest extends BaseTi4Test {

    // set -DplayerAreaPreviewDir=<folder> to look at the rendered markers
    private static final String PREVIEW_DIR = System.getProperty("playerAreaPreviewDir");

    @Test
    void bountyIsReadFromTheStoredValueTheBountyButtonsWrite() {
        Game game = twoSeatGame();
        Player hacan = game.getPlayer("user1");
        assertThat(ZephyrionBountyHandler.hasBounty(game, hacan, UnitType.Destroyer))
                .isFalse();

        placeBounty(game, hacan, UnitType.Destroyer);

        assertThat(ZephyrionBountyHandler.hasBounty(game, hacan, UnitType.Destroyer))
                .isTrue();
        assertThat(ZephyrionBountyHandler.hasBounty(game, hacan, UnitType.Carrier))
                .isFalse();
        // a bounty belongs to one player's ships, not to every player's ships of that type
        assertThat(ZephyrionBountyHandler.hasBounty(game, game.getPlayer("user0"), UnitType.Destroyer))
                .isFalse();
        assertThat(ZephyrionBountyHandler.hasBounty(game, hacan, null)).isFalse();
    }

    @Test
    void classicUnitSheetMarksOnlyTheBountiedShipSlot() throws Exception {
        Game game = twoSeatGame();
        Player hacan = game.getPlayer("user1");
        BufferedImage plain = classicSheet(game, hacan);

        placeBounty(game, hacan, UnitType.Destroyer);
        placeBounty(game, hacan, UnitType.Warsun);
        BufferedImage marked = classicSheet(game, hacan);
        preview(marked, "bounty_classic");

        // the destroyer sits at (52, 99) and the war sun at (191, 4) on the 256 x 152 sheet, drawn at (20, 20)
        assertThat(differs(plain, marked, new Rectangle(64, 115, 28, 28))).isTrue();
        assertThat(differs(plain, marked, new Rectangle(203, 20, 28, 28))).isTrue();
        // the carrier slot at (82, 11) has no bounty and stays untouched
        assertThat(differs(plain, marked, new Rectangle(98, 27, 28, 28))).isFalse();
    }

    @Test
    void dossierUnitGridMarksTheBountiedShip() throws Exception {
        Game game = twoSeatGame();
        Player hacan = game.getPlayer("user1");
        BufferedImage plain = dossier(game);

        placeBounty(game, hacan, UnitType.Carrier);
        BufferedImage marked = dossier(game);
        preview(marked, "bounty_dossier");

        assertThat(differs(plain, marked, new Rectangle(0, 0, plain.getWidth(), plain.getHeight())))
                .isTrue();
    }

    private static void placeBounty(Game game, Player owner, UnitType ship) {
        // the same key ZephyrionBountyHandler.bountyPickShip stores when the Zephyrion player places a bounty
        String unitTypeString = ship.humanReadableName().toLowerCase();
        game.setStoredValue("bounties" + owner.getFaction() + unitTypeString, unitTypeString);
    }

    private static BufferedImage classicSheet(Game game, Player player) {
        BufferedImage canvas = new BufferedImage(300, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = canvas.createGraphics();
        try {
            PlayerAreaContext ctx = PlayerAreaContext.of(
                    g2, game, FogViewer.unfogged(game), new WebsiteOverlays(), new NeighbourMap(game));
            UnitUpgradeSheet.draw(ctx, player, player.getTechs(), 20, 20);
        } finally {
            g2.dispose();
        }
        return canvas;
    }

    private static BufferedImage dossier(Game game) {
        BufferedImage canvas = new BufferedImage(3000, 1600, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = canvas.createGraphics();
        int bottom;
        try {
            PlayerAreaContext ctx = PlayerAreaContext.of(
                    g2, game, FogViewer.unfogged(game), new WebsiteOverlays(), new NeighbourMap(game));
            bottom = DossierAreas.drawAll(
                    ctx, PlayerAreaStyle.DRAWN, PlayerAreaLayout.SIDE_BY_SIDE, new Point(20, 20), 2980);
        } finally {
            g2.dispose();
        }
        return canvas.getSubimage(0, 0, 3000, Math.min(1600, bottom));
    }

    private static boolean differs(BufferedImage a, BufferedImage b, Rectangle area) {
        for (int x = area.x; x < area.x + area.width; x++) {
            for (int y = area.y; y < area.y + area.height; y++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Game twoSeatGame() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("bountyTest");
        Player sol = game.addPlayer("user0", "Sol Player");
        sol.setFaction("sol");
        sol.setColor("blue");
        sol.getUnitsOwned().addAll(Mapper.getFaction("sol").getUnits());
        Player hacan = game.addPlayer("user1", "Hacan Player");
        hacan.setFaction("hacan");
        hacan.setColor("yellow");
        hacan.getTechs().addAll(List.of("dd2", "cv2"));
        hacan.getUnitsOwned().addAll(Mapper.getFaction("hacan").getUnits());
        return game;
    }

    private static void preview(BufferedImage image, String name) throws Exception {
        if (PREVIEW_DIR != null) {
            ImageIO.write(image, "png", new File(PREVIEW_DIR, name + ".png"));
        }
    }
}
