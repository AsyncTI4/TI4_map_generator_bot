package ti4.image.playerarea;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.ColorUtil;
import ti4.image.draw.OutlinedText;
import ti4.image.draw.Strokes;
import ti4.image.draw.WebsiteOverlays;
import ti4.image.io.Fonts;
import ti4.testUtils.BaseTi4Test;

class PlayerStatusStampTest extends BaseTi4Test {

    private Game game;
    private Player player;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("player-status-stamp-test");
        player = game.addPlayer("p1", "sol");
        player.setFaction(game, "sol");
        player.setColor("blue");
    }

    // The stamp text is drawn on the image, so in English it must stay exactly the text it was before
    // (the old englishLabel of each constant).
    @Test
    void englishLabelsAreTheOldEnglishText() {
        Map<PlayerStatusStamp, String> oldEnglishLabels = Map.of(
                PlayerStatusStamp.ELIMINATED, "ELIMINATED",
                PlayerStatusStamp.DUMMY, "DUMMY",
                PlayerStatusStamp.NPC, "NPC",
                PlayerStatusStamp.PASSED, "PASSED",
                PlayerStatusStamp.ACTIVE, "ACTIVE");
        assertThat(oldEnglishLabels).containsOnlyKeys(PlayerStatusStamp.values());
        oldEnglishLabels.forEach(
                (stamp, old) -> assertThat(stamp.label(SupportedLanguage.EN)).isEqualTo(old));
    }

    @Test
    void pseudoLabelsDifferFromEnglish() {
        for (PlayerStatusStamp stamp : PlayerStatusStamp.values()) {
            assertThat(stamp.label(SupportedLanguage.PSEUDO)).isNotEqualTo(stamp.label(SupportedLanguage.EN));
        }
    }

    // Draws the stamp through IdentityBlock and, as the oracle, the old code path with the old literal; the pixels
    // must be identical.
    @Test
    void drawnStampIsPixelIdenticalToTheOldLiteral() {
        game.setPhaseOfGame("action");
        player.setPassed(true);

        BufferedImage migrated = canvas();
        Graphics2D migratedGraphics = migrated.createGraphics();
        IdentityBlock.drawStatus(
                PlayerAreaContext.publicView(migratedGraphics, game, new WebsiteOverlays()), player, 10, 10);
        migratedGraphics.dispose();

        BufferedImage old = canvas();
        Graphics2D oldGraphics = old.createGraphics();
        oldGraphics.translate(10 + 47 - 3, 10 + 47 - 6);
        oldGraphics.rotate(-Math.PI / 4);
        oldGraphics.setFont(Fonts.ti(20));
        OutlinedText.drawCentered(oldGraphics, "PASSED", 0, 0, ColorUtil.PassedColor, Strokes.STROKE_4, Color.BLACK);
        oldGraphics.dispose();

        assertThat(pixels(migrated)).isEqualTo(pixels(old)).isNotEqualTo(pixels(canvas()));
    }

    private static BufferedImage canvas() {
        return new BufferedImage(140, 140, BufferedImage.TYPE_INT_ARGB);
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    // Old rule: PASSED and ACTIVE had their own colours; every other label fell through to the eliminated colour.
    @Test
    void coloursMatchTheOldLabelComparison() {
        assertThat(PlayerStatusStamp.PASSED.color()).isEqualTo(ColorUtil.PassedColor);
        assertThat(PlayerStatusStamp.ACTIVE.color()).isEqualTo(ColorUtil.ActiveColor);
        assertThat(PlayerStatusStamp.ELIMINATED.color()).isEqualTo(ColorUtil.EliminatedColor);
        assertThat(PlayerStatusStamp.DUMMY.color()).isEqualTo(ColorUtil.EliminatedColor);
        assertThat(PlayerStatusStamp.NPC.color()).isEqualTo(ColorUtil.EliminatedColor);
    }

    @Test
    void activePlayerInTheActionPhaseIsActive() {
        game.setPhaseOfGame("action");
        game.setActivePlayerID(player.getUserID());

        assertThat(PlayerStatusStamp.of(game, player)).isEqualTo(PlayerStatusStamp.ACTIVE);

        game.setPhaseOfGame("status");
        assertThat(PlayerStatusStamp.of(game, player)).isNull();
    }

    @Test
    void passedWinsOverActiveAndEliminatedWinsOverPassed() {
        game.setPhaseOfGame("action");
        game.setActivePlayerID(player.getUserID());
        player.setPassed(true);
        assertThat(PlayerStatusStamp.of(game, player)).isEqualTo(PlayerStatusStamp.PASSED);

        player.setEliminated(true);
        assertThat(PlayerStatusStamp.of(game, player)).isEqualTo(PlayerStatusStamp.ELIMINATED);
    }

    @Test
    void anOrdinaryPlayerHasNoStamp() {
        assertThat(PlayerStatusStamp.of(game, player)).isNull();
    }
}
