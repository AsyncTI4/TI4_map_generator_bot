package ti4.image.playerarea;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.FoWHelper;
import ti4.i18n.DataTranslations;
import ti4.i18n.Lang;
import ti4.i18n.LocalizedText;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.WebsiteOverlays;
import ti4.image.map.MapFrame;
import ti4.model.Mapper;
import ti4.service.fow.FogViewer;
import ti4.testUtils.BaseTi4Test;
import ti4.website.model.WebsiteOverlay;

class FogSafePlayerAreaTest extends BaseTi4Test {

    private Game game;
    private Player holder;
    private Player owner;
    private Player onlooker;
    private String factionNote;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("fog-safe-player-area-test");
        MapFrame.positionsWithin("000", 3).forEach(position -> game.setTile(new Tile("19", position)));
        holder = seat("p1", "mahact", "blue");
        owner = seat("p2", "hacan", "yellow");
        onlooker = seat("p3", "sol", "red");
        factionNote = Mapper.getFaction("hacan").getPromissoryNotes().getFirst();
        owner.addOwnedPromissoryNoteByID(factionNote);
        holder.addPromissoryNoteToPlayArea(factionNote);
        holder.addMahactCC(owner.getColor());
    }

    private Player seat(String userID, String faction, String color) {
        Player player = game.addPlayer(userID, faction);
        player.setFaction(game, faction);
        player.setColor(color);
        player.setUnitsOwned(new HashSet<>(Mapper.getFaction(faction).getUnits()));
        return player;
    }

    private List<WebsiteOverlay> drawHolderArea(boolean fogPrivate, Player viewer) {
        BufferedImage image = new BufferedImage(3000, 450, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        WebsiteOverlays overlays = new WebsiteOverlays();
        PlayerAreaContext ctx = PlayerAreaContext.of(
                graphics, game, new FogViewer(game, fogPrivate, viewer), overlays, new NeighbourMap(game));
        PlayerAreas.drawSingle(ctx, holder, new Point(5, 5), 3000);
        graphics.dispose();
        return overlays.asList();
    }

    // The viewer can see the holder's stats but not the note's owner.
    private List<WebsiteOverlay> drawHolderAreaWithOwnerHidden(Player viewer) {
        try (MockedStatic<FoWHelper> fog = mockStatic(FoWHelper.class, Mockito.CALLS_REAL_METHODS)) {
            fog.when(() -> FoWHelper.canSeeStatsOfPlayerInCurrentFog(any(), eq(holder), any()))
                    .thenReturn(true);
            fog.when(() -> FoWHelper.canSeeStatsOfPlayerInCurrentFog(any(), eq(owner), any()))
                    .thenReturn(false);
            return drawHolderArea(true, viewer);
        }
    }

    private static boolean hasModelOverlay(List<WebsiteOverlay> overlays, String modelID) {
        return overlays.stream().anyMatch(overlay -> modelID.equals(overlay.getDataModelID()));
    }

    private static boolean hasTitledOverlay(List<WebsiteOverlay> overlays, String title) {
        return overlays.stream().anyMatch(overlay -> title.equals(overlay.getTitle()));
    }

    @Test
    void publicViewNamesTheFactionNoteAndBorrowedCommander() {
        List<WebsiteOverlay> overlays = drawHolderArea(false, holder);

        assertTrue(hasModelOverlay(overlays, factionNote));
        assertTrue(hasModelOverlay(overlays, "hacancommander"));
    }

    // The holder knows who gave them the note and whose commander they hold, even with the owner out of sight.
    @Test
    void holderSeesOwnFactionNoteAndImperiaCommander() {
        List<WebsiteOverlay> overlays = drawHolderAreaWithOwnerHidden(holder);

        assertTrue(hasModelOverlay(overlays, factionNote));
        assertTrue(hasModelOverlay(overlays, "hacancommander"));
    }

    @Test
    void russianOverlayDoesNotRevealTheHiddenPromissoryNote(@TempDir Path overlays) throws IOException {
        Path notes = Files.createDirectories(overlays.resolve("ru/promissory_notes"));
        Files.writeString(notes.resolve("test.json"), """
                {"%s": {"name": "Проверка фракции", "shortName": "Фракция"}}
                """.formatted(factionNote));
        var localized = new LocalizedText(DataTranslations.load(overlays));
        try (var mapper = mockStatic(Mapper.class, Mockito.CALLS_REAL_METHODS);
                var lang = mockStatic(Lang.class, Mockito.CALLS_REAL_METHODS)) {
            mapper.when(Mapper::getLocalizedText).thenReturn(localized);
            lang.when(() -> Lang.of(game)).thenReturn(SupportedLanguage.RU);

            var hidden = drawHolderAreaWithOwnerHidden(onlooker);
            assertFalse(hasModelOverlay(hidden, factionNote));
            assertTrue(hasTitledOverlay(hidden, "Promissory Note"));
        }
    }

    @Test
    void onlookerSeesFactionNoteAndImperiaCommanderAnonymous() {
        List<WebsiteOverlay> overlays = drawHolderAreaWithOwnerHidden(onlooker);

        assertFalse(hasModelOverlay(overlays, factionNote));
        assertTrue(hasTitledOverlay(overlays, "Promissory Note"));
        assertFalse(hasModelOverlay(overlays, "hacancommander"));
        assertTrue(hasTitledOverlay(overlays, "Commander"));
    }
}
