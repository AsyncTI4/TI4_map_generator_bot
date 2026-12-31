package ti4.helpers.twilightsfall;

import java.util.List;
import java.util.Objects;
import ti4.helpers.Helper;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.AbilityModel;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TileEmojis;

public final class TwilightsFallInfoHelper {

    /**
     * Get the string representation of the setup info a faction's reference card
     * provides during Twilight's Fall setup. This includes Priority Number,
     * Starting Units and Home System.
     */
    public static String getFactionSetupInfo(FactionModel faction, SupportedLanguage lang) {
        return getFactionSetupInfo(faction, true, true, true, lang);
    }

    public static String getFactionSetupInfo(
            FactionModel faction,
            boolean includeUnits,
            boolean includeSystem,
            boolean includePriority,
            SupportedLanguage lang) {
        if (faction == null) {
            throw new IllegalArgumentException("FactionModel cannot be null");
        }

        boolean keleres = faction.getAlias().toLowerCase().contains("keleres");
        StringBuilder setupInfo = new StringBuilder();

        // Display name
        setupInfo.append(faction.getFactionEmoji()).append(' ');
        if (keleres) {
            setupInfo.append(Msg.of("tf.referenceCard.councilKeleres").build(lang));
        } else {
            setupInfo.append(Mapper.getLocalizedText().name(ModelType.FACTION, faction.getAlias(), lang));
        }
        setupInfo.append(System.lineSeparator());

        // Starting units
        if (includeUnits) {
            setupInfo
                    .append(Msg.of("tf.referenceCard.startingUnits")
                            .with("units", Helper.getOrderedUnitListEmojis(faction.getStartingFleet(), true))
                            .build(lang))
                    .append(System.lineSeparator());
        }

        // Home system tile
        if (includeSystem) {
            if (keleres) {
                setupInfo
                        .append(Msg.of("tf.referenceCard.randomHomeSystem").build(lang))
                        .append(System.lineSeparator());
            } else {
                setupInfo.append(buildHomeSystemString(faction, lang));
            }
        }

        // Priority Number
        if (includePriority) {
            if (faction.getPriorityNumber() != null) {
                setupInfo
                        .append(Msg.of("tf.referenceCard.priorityNumber")
                                .with("number", faction.getPriorityNumber())
                                .build(lang))
                        .append(System.lineSeparator());
            }
        }

        return setupInfo.toString();
    }

    private static String buildHomeSystemString(FactionModel faction, SupportedLanguage lang) {
        StringBuilder homeInfo = new StringBuilder();

        TileModel homeTile = TileHelper.getTileById(faction.getHomeSystem());
        String homeAttributes = buildHomeSystemAttributes(homeTile, lang);
        List<String> planetNames = faction.getHomePlanets();
        List<PlanetModel> planets = planetNames.stream()
                .map(Mapper::getPlanet)
                .filter(Objects::nonNull)
                .toList();
        List<String> planetRepresentations =
                planets.stream().map(p -> "> - " + buildPlanetString(p, lang)).toList();
        homeInfo.append(Msg.of("tf.referenceCard.homeSystem")
                        .with("attributes", homeAttributes)
                        .build(lang))
                .append(System.lineSeparator());
        homeInfo.append(String.join(System.lineSeparator(), planetRepresentations))
                .append(System.lineSeparator());
        List<String> legendaryAbilities = planets.stream()
                .filter(PlanetModel::isLegendary)
                .map(p -> "**"
                        + Mapper.getLocalizedText().shortName(ModelType.PLANET, p.getId(), p.getShortName(), lang)
                        + "**: " + p.localizedLegendaryAbilityText(lang))
                .toList();
        for (String ability : legendaryAbilities) {
            homeInfo.append("> ").append(ability).append(System.lineSeparator());
        }
        if (homeTile.getAliases().contains("creussgate")) {
            homeInfo.append(buildAbilityString("echo_of_sacrifice", lang));
        }
        if (homeTile.getAliases().contains("crimsongate")) {
            homeInfo.append(buildAbilityString("echo_of_divergence", lang));
        }

        return homeInfo.toString();
    }

    private static String buildAbilityString(String abilityId, SupportedLanguage lang) {
        AbilityModel ability = Mapper.getAbility(abilityId);
        String effect = Mapper.getLocalizedText()
                .field(
                        ModelType.ABILITY,
                        abilityId,
                        "text",
                        ability.getPermanentEffect().orElse("(missing ability text)"),
                        lang);
        return "> **" + ability.localizedName(lang) + "**: " + effect + System.lineSeparator();
    }

    private static String buildHomeSystemAttributes(TileModel homeTile, SupportedLanguage lang) {
        if (homeTile == null) {
            return "";
        }
        StringBuilder attributes = new StringBuilder();
        if (homeTile.isAsteroidField()) {
            attributes.append(TileEmojis.Asteroids_44);
        }
        if (homeTile.isSupernova()) {
            attributes.append(TileEmojis.Supernova_43);
        }
        if (homeTile.isNebula()) {
            attributes.append(TileEmojis.Nebula_42);
        }
        if (homeTile.isGravityRift()) {
            attributes.append(TileEmojis.GravityRift_41);
        }
        if (homeTile.isScar()) {
            // TODO: Scar
            attributes.append(TileEmojis.TileRedBack);
        }
        if (homeTile.getAliases().contains("creussgate")
                || homeTile.getAliases().contains("crimsongate")) {
            attributes.append(Msg.of("tf.referenceCard.offBoard").build(lang));
        }
        return attributes.toString().trim();
    }

    private static String buildPlanetString(PlanetModel planet, SupportedLanguage lang) {
        StringBuilder sb = new StringBuilder();
        sb.append(planet.localizedNameNullSafe(lang));
        sb.append(" (");
        sb.append(planet.getResources()).append('/').append(planet.getInfluence());
        if (planet.isLegendary()) {
            sb.append('/').append(MiscEmojis.LegendaryPlanet);
        }
        if (planet.getTechSpecialties() != null) {
            for (var spec : planet.getTechSpecialties()) {
                sb.append('/').append(spec.getEmoji());
            }
        }
        sb.append(") ");
        return sb.toString();
    }
}
