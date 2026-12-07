package ti4.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import ti4.service.emoji.ExploreEmojis;
import ti4.testUtils.BaseTi4Test;

class PlanetModelTest extends BaseTi4Test {

    @Test
    void testPlanets() {
        for (PlanetModel model : TileHelper.getAllPlanetModels()) {
            assertTrue(model.isValid(), model.getAlias() + ": invalid");
            assertTrue(validateTileId(model), model.getAlias() + ": invalid TileID: (" + model.getTileId() + ")");
            assertTrue(
                    validateTileContainsPlanet(model),
                    model.getAlias() + ": invalid TileID - tile does not contain planet: " + model.getTileId());
            assertTrue(
                    validateFactionHomeworld(model),
                    model.getAlias() + ": invalid Faction Homeworld: " + model.getTileId());
        }
    }

    @Test
    void nameRepresentationShowsEveryTraitOfADualTraitPlanet() {
        String representation = TileHelper.getPlanetById("tinnes").getNameRepresentation();

        assertTrue(representation.contains(ExploreEmojis.Industrial.toString()), representation);
        assertTrue(representation.contains(ExploreEmojis.Hazardous.toString()), representation);
    }

    private static boolean validateTileId(PlanetModel model) {
        if (model.getTileId() == null) return true;
        return TileHelper.isValidTile(model.getTileId());
    }

    private static boolean validateTileContainsPlanet(PlanetModel model) {
        if (model.getTileId() == null) return true;
        return TileHelper.getTileById(model.getTileId()).getPlanets().contains(model.getAlias());
    }

    private static boolean validateFactionHomeworld(PlanetModel model) {
        if (model.getFactionHomeworld() == null) return true;
        return Mapper.isValidFaction(model.getFactionHomeworld());
    }
}
