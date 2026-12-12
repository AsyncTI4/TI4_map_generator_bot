package ti4.service.tactical;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import ti4.game.Planet;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.model.PlanetModel;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TechEmojis;

public final class LandingPlanetNotes {

    static final String ATTACHMENTS_EMOJI = "🇦";

    private static final List<String> TRAIT_ORDER = List.of("cultural", "hazardous", "industrial");

    private LandingPlanetNotes() {}

    public static String forTile(Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> !isDemilitarized(planet))
                .map(LandingPlanetNotes::forPlanet)
                .collect(Collectors.joining());
    }

    static String forPlanet(Planet planet) {
        return "\n-# " + displayName(planet) + " "
                + MiscEmojis.getResourceEmoji(planet.getResources())
                + MiscEmojis.getInfluenceEmoji(planet.getInfluence())
                + (planet.isLegendary() ? MiscEmojis.LegendaryPlanet.toString() : "")
                + traitEmojis(planet)
                + techSpecialtyEmojis(planet)
                + (planet.getAttachments().isEmpty() ? "" : ATTACHMENTS_EMOJI);
    }

    private static boolean isDemilitarized(Planet planet) {
        return planet.getTokenList().stream().anyMatch(token -> token.contains(Constants.DMZ_LARGE));
    }

    private static String displayName(Planet planet) {
        PlanetModel model = planet.getPlanetModel();
        return model == null ? planet.getName() : model.getNameNullSafe();
    }

    private static String traitEmojis(Planet planet) {
        return TRAIT_ORDER.stream()
                .filter(planet.getPlanetTypes()::contains)
                .map(trait -> ExploreEmojis.getTraitEmoji(trait).toString())
                .collect(Collectors.joining());
    }

    private static String techSpecialtyEmojis(Planet planet) {
        return planet.getTechSpecialities().stream()
                .map(LandingPlanetNotes::techSpecialtyEmoji)
                .collect(Collectors.joining());
    }

    private static String techSpecialtyEmoji(String specialty) {
        return switch (specialty.toLowerCase(Locale.ROOT)) {
            case "biotic" -> TechEmojis.BioticTech.toString();
            case "cybernetic" -> TechEmojis.CyberneticTech.toString();
            case "propulsion" -> TechEmojis.PropulsionTech.toString();
            case "warfare" -> TechEmojis.WarfareTech.toString();
            case "unitskip" -> TechEmojis.UnitTechSkip.toString();
            case "nonunitskip" -> TechEmojis.NonUnitTechSkip.toString();
            default -> "";
        };
    }
}
