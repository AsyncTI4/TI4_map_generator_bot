package ti4.service.tactical;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Point;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.testUtils.BaseTi4Test;

class LandingPlanetNotesTest extends BaseTi4Test {

    @Test
    void noteShowsNameValuesBothTraitsAndTechSpecialty() {
        // Tinnes is a 2/1 Industrial + Hazardous planet with a biotic specialty.
        Planet tinnes = new Planet("tinnes", new Point(0, 0));

        String expected = "\n-# Tinnes "
                + MiscEmojis.getResourceEmoji(2)
                + MiscEmojis.getInfluenceEmoji(1)
                + ExploreEmojis.Hazardous
                + ExploreEmojis.Industrial
                + TechEmojis.BioticTech;
        assertEquals(expected, LandingPlanetNotes.forPlanet(tinnes, true));
    }

    @Test
    void planetWithoutTraitOrSpecialtyShowsOnlyNameAndValues() {
        Planet mecatol = new Planet("mr", new Point(0, 0));

        String note = LandingPlanetNotes.forPlanet(mecatol, true);

        assertEquals("\n-# Mecatol Rex " + MiscEmojis.getResourceEmoji(1) + MiscEmojis.getInfluenceEmoji(6), note);
    }

    @Test
    void sleeperTokenDoesNotMarkPlanetAsAttached() {
        Planet mecatol = new Planet("mr", new Point(0, 0));
        String original = LandingPlanetNotes.forPlanet(mecatol, true);

        mecatol.addToken("token_sleeper.png");

        assertEquals(original, LandingPlanetNotes.forPlanet(mecatol, true));
    }

    @Test
    void legendaryPlanetWithAttachmentShowsLegendaryBeforeTraitsAndAttachmentLast() {
        // Primor is a 2/1 legendary Cultural planet; Paradise World adds 2 influence.
        Planet primor = new Planet("primor", new Point(0, 0));
        primor.addToken("attachment_paradiseworld.png");

        String expected = "\n-# Primor "
                + MiscEmojis.getResourceEmoji(2)
                + MiscEmojis.getInfluenceEmoji(3)
                + MiscEmojis.LegendaryPlanet
                + ExploreEmojis.Cultural
                + " (attachment)";
        assertEquals(expected, LandingPlanetNotes.forPlanet(primor, true));
    }

    @Test
    void attachmentLabelRequiresARevealedObjectiveTheLandingPlayerHasYetToScore() {
        Game game = new Game();
        Player player = game.addPlayer("1", "Alice");
        Player other = game.addPlayer("2", "Bob");
        Tile tile = new Tile("65", "101");
        Planet primor = tile.getPlanetUnitHolders().getFirst();
        primor.addToken("attachment_paradiseworld.png");
        String note = LandingPlanetNotes.forPlanet(primor, false);

        game.getRevealedPublicObjectives().put("raise_fleet", 1);
        assertEquals(note, LandingPlanetNotes.forTile(game, player, tile));

        game.getRevealedPublicObjectives().put("lost_outposts", 2);
        game.getScoredPublicObjectives().put("lost_outposts", List.of(other.getUserID()));
        assertEquals(note + " (attachment)", LandingPlanetNotes.forTile(game, player, tile));
        assertEquals(note, LandingPlanetNotes.forTile(game, other, tile));

        game.getRevealedPublicObjectives().put("ancient_monuments", 3);
        assertEquals(note + " (attachment)", LandingPlanetNotes.forTile(game, other, tile));
    }
}
