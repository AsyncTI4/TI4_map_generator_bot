package ti4.service.tactical;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.model.PlanetModel;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TechEmojis;

public final class LandingPlanetNotes {

    private static final List<String> TRAIT_ORDER = List.of("cultural", "hazardous", "industrial");
    private static final List<String> ATTACHMENT_OBJECTIVES =
            List.of("lost_outposts", "ancient_monuments", "ancient_monuments_omegaphase", "bsp_ancient_monuments");

    private LandingPlanetNotes() {}

    public static String forTile(Game game, Player player, Tile tile) {
        boolean showAttachments = ATTACHMENT_OBJECTIVES.stream()
                .filter(game.getRevealedPublicObjectives()::containsKey)
                .map(id -> game.getScoredPublicObjectives().getOrDefault(id, List.of()))
                .anyMatch(scorers -> !scorers.contains(player.getUserID()));
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> !isDemilitarized(planet))
                .map(planet -> forPlanet(planet, showAttachments, Lang.of(game)))
                .collect(Collectors.joining());
    }

    static String forPlanet(Planet planet, boolean showAttachments) {
        return forPlanet(planet, showAttachments, SupportedLanguage.EN);
    }

    static String forPlanet(Planet planet, boolean showAttachments, SupportedLanguage language) {
        return "\n-# " + displayName(planet, language) + " "
                + MiscEmojis.getResourceEmoji(planet.getResources())
                + MiscEmojis.getInfluenceEmoji(planet.getInfluence())
                + (planet.isLegendary() ? MiscEmojis.LegendaryPlanet.toString() : "")
                + traitEmojis(planet)
                + techSpecialtyEmojis(planet)
                + (showAttachments && planet.hasAttachment() ? " (attachment)" : "");
    }

    private static boolean isDemilitarized(Planet planet) {
        return planet.getTokenList().stream().anyMatch(token -> token.contains(Constants.DMZ_LARGE));
    }

    private static String displayName(Planet planet, SupportedLanguage language) {
        PlanetModel model = planet.getPlanetModel();
        return model == null ? planet.getName() : model.localizedNameNullSafe(language);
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
