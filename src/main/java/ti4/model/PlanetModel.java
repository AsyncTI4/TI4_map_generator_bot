package ti4.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.awt.Color;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.emoji.CustomEmoji;
import net.dv8tion.jda.api.entities.sticker.Sticker;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.JdaService;
import ti4.helpers.Stickers;
import ti4.i18n.ModelType;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.PlanetTypeModel.PlanetType;
import ti4.model.Source.ComponentSource;
import ti4.model.TechSpecialtyModel.TechSpecialty;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;

@Data
public class PlanetModel implements ModelInterface, EmbeddableModel {
    private String id;
    private String tileId;
    private String name;
    private String shortName;
    private Boolean shrinkName;
    private String shortNamePNAttach;
    private Boolean shrinkNamePNAttach;
    private List<String> aliases = new ArrayList<>();
    private Point positionInTile;
    private Float radius;
    private int resources;
    private int influence;
    private String factionHomeworld;
    private PlanetTypeModel.PlanetType planetType;
    private List<PlanetTypeModel.PlanetType> planetTypes;
    private String cardImagePath;
    private List<TechSpecialtyModel.TechSpecialty> techSpecialties;
    private String legendaryAbilityName;
    private String legendaryAbilityText;
    private String legendaryNotes;
    private String legendaryAbilityFlavourText;
    private String basicAbilityText;
    private String flavourText;
    private UnitTokenPosition unitPositions; // phase this out
    private PlanetLayoutModel planetLayout;
    private int spaceCannonDieCount;
    private int spaceCannonHitsOn;
    private List<String> searchTags = new ArrayList<>();
    private String contrastColor;
    private ComponentSource source;

    private String cachedStickerUrl;

    @JsonIgnore
    public boolean isValid() {
        return id != null && name != null && source != null;
    }

    @JsonIgnore
    public boolean isSpaceStation() {
        return getPlanetTypes().contains(PlanetType.SPACESTATION);
    }

    @JsonIgnore
    public boolean isFake() {
        return getPlanetTypes().contains(PlanetType.FAKE);
    }

    @JsonIgnore
    public String getAlias() {
        return id;
    }

    public String getShortName() {
        return Optional.ofNullable(shortName).orElse(name);
    }

    private boolean getShrinkName() {
        return Optional.ofNullable(shrinkName).orElse(false);
    }

    public String getShortNamePNAttach() {
        return Optional.ofNullable(shortNamePNAttach).orElse(getShortName());
    }

    @JsonIgnore
    public String getLegendaryNameRepresentation() {
        return getLegendaryNameRepresentation(SupportedLanguage.EN);
    }

    public String getLegendaryNameRepresentation(SupportedLanguage language) {
        return MiscEmojis.LegendaryPlanet + " _" + localizedLegendaryAbilityName(language) + "_";
    }

    public boolean getShrinkNamePNAttach() {
        return Optional.ofNullable(shrinkNamePNAttach).orElse(getShrinkName());
    }

    @Deprecated
    public Point getPositionInTile() {
        if (positionInTile != null) return positionInTile;
        else if (planetLayout != null && planetLayout.getCenterPosition() != null) {
            return planetLayout.getCenterPosition();
        }
        return null;
    }

    public float getRadius() {
        if (radius != null) {
            return radius;
        }
        if (planetLayout != null && planetLayout.getPlanetRadius() != null) {
            return 1.0f * planetLayout.getPlanetRadius();
        }
        if (legendaryAbilityName != null) {
            return 95.0f;
        }
        return 55.0f;
    }

    @Deprecated
    public PlanetTypeModel.PlanetType getPlanetType() {
        if (planetType != null) {
            return planetType;
        }
        if (!getPlanetTypes().isEmpty()) {
            return getPlanetTypes().getFirst();
        }
        return PlanetTypeModel.PlanetType.NONE;
    }

    public List<PlanetTypeModel.PlanetType> getPlanetTypes() {
        List<PlanetType> types = new ArrayList<>();
        if (planetTypes != null) types.addAll(planetTypes);
        if (planetType != null) types.add(planetType);
        return types;
    }

    @JsonIgnore
    public String getNameNullSafe() {
        return Optional.ofNullable(name).orElse("");
    }

    private String getImageAltText() {
        return Optional.ofNullable(name).orElse(id);
    }

    public String getNameRepresentation() {
        return getEmoji() + " _" + name + "_ " + getPlanetTypeEmoji();
    }

    @JsonIgnore
    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.PLANET, id, "name", name, language);
    }

    public String localizedNameNullSafe(SupportedLanguage language) {
        return Optional.ofNullable(localizedName(language)).orElse("");
    }

    public String localizedLegendaryAbilityName(SupportedLanguage language) {
        return Mapper.getLocalizedText()
                .field(ModelType.PLANET, id, "legendaryAbilityName", legendaryAbilityName, language);
    }

    public String localizedLegendaryAbilityText(SupportedLanguage language) {
        return Mapper.getLocalizedText()
                .field(ModelType.PLANET, id, "legendaryAbilityText", legendaryAbilityText, language);
    }

    private String localizedFlavorText(String field, String english, SupportedLanguage language) {
        return Mapper.getLocalizedText().flavorText(ModelType.PLANET, id, field, "name", english, language);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeAliases) {
        return getRepresentationEmbed(includeAliases, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeAliases, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();

        String prefix = getEmoji() + "__";
        String suffix = "__";
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(localizedName(language)), nameLimit) + suffix);

        if (getPlanetType() != null) {
            switch (getPlanetType()) {
                case HAZARDOUS -> eb.setColor(Color.red);
                case INDUSTRIAL -> eb.setColor(Color.green);
                case CULTURAL -> eb.setColor(Color.blue);
                default -> eb.setColor(Color.white);
            }
        }

        TileModel tile = TileHelper.getTileById(tileId);
        Texts texts = Texts.getBean();
        StringBuilder sb = new StringBuilder();
        sb.append(getInfResEmojis()).append(getPlanetTypeEmoji()).append(getTechSpecialtyEmoji());
        if (tile != null) {
            String systemName =
                    Mapper.getLocalizedText().field(ModelType.SYSTEM, tile.getId(), "name", tile.getName(), language);
            sb.append('\n')
                    .append(texts.format(
                            "data_vocab.system.label", Map.of("name", String.valueOf(systemName)), language));
        }
        eb.setDescription(sb.toString());
        if (basicAbilityText != null)
            eb.addField(texts.format("data_vocab.planet.ability", null, language), basicAbilityText, false);
        String legendaryTitle = localizedLegendaryAbilityName(language);
        if (legendaryTitle != null) {
            String label =
                    StringUtils.abbreviate(MiscEmojis.LegendaryPlanet + legendaryTitle, MessageEmbed.TITLE_MAX_LENGTH);
            String ability = legendaryNotes == null
                    ? localizedLegendaryAbilityText(language)
                    : localizedLegendaryAbilityText(language) + "\n-# [" + legendaryNotes + "]";
            eb.addField(label, ability, false);
        }
        String legendaryFlavor =
                localizedFlavorText("legendaryAbilityFlavorText", legendaryAbilityFlavourText, language);
        if (legendaryFlavor != null) eb.addField("", legendaryFlavor, false);
        String flavor = localizedFlavorText("flavorText", flavourText, language);
        if (flavor != null) eb.addField("", flavor, false);

        sb = new StringBuilder();
        if (language.isEnglish()) sb.append("ID: ").append(id).append('\n');
        if (includeAliases)
            sb.append(
                    texts.format("data_vocab.component.aliases", Map.of("aliases", String.valueOf(aliases)), language));
        eb.setFooter(sb.toString().stripTrailing());

        if (getStickerOrEmojiURL() != null) eb.setThumbnail(getStickerOrEmojiURL(), getImageAltText());

        return eb.build();
    }

    @JsonIgnore
    public MessageEmbed getLegendaryEmbed() {
        return getLegendaryEmbed(SupportedLanguage.EN);
    }

    public MessageEmbed getLegendaryEmbed(SupportedLanguage language) {
        String title = localizedLegendaryAbilityName(language);
        if (StringUtils.isBlank(title) || StringUtils.isBlank(legendaryAbilityText)) return null;

        EmbedBuilder eb = new EmbedBuilder();

        String prefix = MiscEmojis.LegendaryPlanet + "__";
        int titleLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - 2;
        eb.setTitle(prefix + StringUtils.abbreviate(title, titleLimit) + "__");
        eb.setColor(Color.black);

        eb.setDescription(localizedLegendaryAbilityText(language));
        if (legendaryNotes != null) {
            eb.setDescription(localizedLegendaryAbilityText(language) + "\n-# [" + legendaryNotes + "]");
        }
        if (getStickerOrEmojiURL() != null) eb.setThumbnail(getStickerOrEmojiURL(), getImageAltText());
        return eb.build();
    }

    @JsonIgnore
    private String getInfResEmojis() {
        return MiscEmojis.getResourceEmoji(resources) + MiscEmojis.getInfluenceEmoji(influence);
    }

    @JsonIgnore
    private String getPlanetTypeEmoji() {
        return getPlanetTypes().stream()
                .distinct()
                .map(PlanetModel::getTraitEmoji)
                .collect(Collectors.joining());
    }

    private static String getTraitEmoji(PlanetType type) {
        return switch (type) {
            case HAZARDOUS -> ExploreEmojis.Hazardous.toString();
            case INDUSTRIAL -> ExploreEmojis.Industrial.toString();
            case CULTURAL -> ExploreEmojis.Cultural.toString();
            default -> "";
        };
    }

    @JsonIgnore
    private String getTechSpecialtyEmoji() {
        if (techSpecialties == null || techSpecialties.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (TechSpecialty techSpecialty : techSpecialties) {
            switch (techSpecialty) {
                case BIOTIC -> sb.append(TechEmojis.BioticTech);
                case CYBERNETIC -> sb.append(TechEmojis.CyberneticTech);
                case PROPULSION -> sb.append(TechEmojis.PropulsionTech);
                case WARFARE -> sb.append(TechEmojis.WarfareTech);
                case UNITSKIP -> sb.append(TechEmojis.UnitTechSkip);
                case NONUNITSKIP -> sb.append(TechEmojis.NonUnitTechSkip);
            }
        }
        return sb.toString();
    }

    @JsonIgnore
    private String getTechSpecialtyStringRepresentation() {
        if (techSpecialties == null || techSpecialties.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (TechSpecialty techSpecialty : techSpecialties) {
            switch (techSpecialty) {
                case BIOTIC -> sb.append("G");
                case CYBERNETIC -> sb.append("Y");
                case PROPULSION -> sb.append("B");
                case WARFARE -> sb.append("R");
                case UNITSKIP -> sb.append("U");
                case NONUNITSKIP -> sb.append("?");
            }
        }
        return sb.toString();
    }

    @JsonIgnore
    public boolean isLegendary() {
        return legendaryAbilityName != null;
    }

    @JsonIgnore
    public TI4Emoji getEmoji() {
        return PlanetEmojis.getPlanetEmoji(id);
    }

    @JsonIgnore
    private String getEmojiURL() {
        TI4Emoji emoji = getEmoji();
        if (getEmoji().equals(PlanetEmojis.SemLore) && !"semlore".equals(id)) {
            return null;
        }
        if (emoji.asEmoji() instanceof CustomEmoji customEmoji) {
            return customEmoji.getImageUrl();
        }
        return null;
    }

    @JsonIgnore
    private String getStickerOrEmojiURL() {
        if (cachedStickerUrl != null) {
            return cachedStickerUrl;
        }

        long ident = Stickers.getPlanetSticker(id);
        if (ident == -1) {
            cachedStickerUrl = getEmojiURL();
        } else {
            cachedStickerUrl = JdaService.jda
                    .retrieveSticker(Sticker.fromId(ident))
                    .complete()
                    .getIconUrl();
        }

        return cachedStickerUrl;
    }

    public boolean search(String searchString) {
        return name.toLowerCase().contains(searchString)
                || id.toLowerCase().contains(searchString)
                || source.toString().contains(searchString)
                || searchTags.contains(searchString);
    }

    @JsonIgnore
    public String getAutoCompleteName() {
        StringBuilder sb = new StringBuilder();
        sb.append(name).append(" (").append(resources).append('/').append(influence);
        String techSpecialtyStringRepresentation = getTechSpecialtyStringRepresentation();
        if (!techSpecialtyStringRepresentation.isBlank()) sb.append(' ').append(techSpecialtyStringRepresentation);
        sb.append(")");
        return sb.toString();
    }
}
