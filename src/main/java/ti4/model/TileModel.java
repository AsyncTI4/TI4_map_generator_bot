package ti4.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonValue;
import java.awt.Point;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.CRC32;
import javax.annotation.Nullable;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.emoji.CustomEmoji;
import org.apache.commons.lang3.StringUtils;
import ti4.ResourceHelper;
import ti4.i18n.ModelType;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TileEmojis;

@Data
public class TileModel implements ModelInterface, EmbeddableModel {

    private static final Map<String, String> IMAGE_VERSIONS = new ConcurrentHashMap<>();

    public enum TileBack {
        GREEN,
        BLUE,
        RED,
        FRACTURE,
        BLACK;

        @JsonCreator
        public static TileBack fromString(String value) {
            return value == null ? BLACK : valueOf(value.toUpperCase());
        }

        @JsonValue
        public String toValue() {
            return name().toLowerCase();
        }
    }

    private String id;
    private String name;
    private List<String> aliases;
    private String imagePath;
    private List<String> planets;

    @Nullable
    private ShipPositionModel.ShipPosition shipPositionsType;

    private List<Point> spaceTokenLocations;
    private Set<WormholeModel.Wormhole> wormholes;
    private @JsonProperty("isHyperlane") boolean hyperlane;
    private @JsonProperty("isAsteroidField") boolean asteroidField;
    private @JsonProperty("isSupernova") boolean supernova;
    private @JsonProperty("isNebula") boolean nebula;
    private @JsonProperty("isGravityRift") boolean gravityRift;
    private @JsonProperty("isScar") boolean isScar;
    private @JsonProperty("isFowVision") boolean fowVision;
    private @JsonProperty("isFracture") boolean fracture;
    private @JsonProperty("hasEgress") boolean hasEgress;
    private @JsonProperty("hasIngress") boolean hasIngress;
    private String imageURL;
    private ComponentSource source;
    private TileBack tileBack = TileBack.BLACK;

    @Override
    @JsonIgnore
    public boolean isValid() {
        return id != null && imagePath != null && source != null;
    }

    @JsonIgnore
    public String getNameNullSafe() {
        return Optional.ofNullable(name).orElse("");
    }

    public List<String> getAliases() {
        return aliases == null ? List.of() : aliases;
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.SYSTEM, id, "name", name, language);
    }

    public String localizedNameNullSafe(SupportedLanguage language) {
        return Optional.ofNullable(localizedName(language)).orElse("");
    }

    public String getNameRepresentation() {
        StringBuilder sb = new StringBuilder();
        TileEmojis emoji = TileEmojis.getTileEmojiFromTileID(id);
        sb.append(emoji);

        if (emoji.isGeneric()) {
            if (isEmpty()) sb.append(ExploreEmojis.Frontier);
            if (asteroidField) sb.append(MiscEmojis.Asteroids);
            if (supernova) sb.append(MiscEmojis.Supernova);
            if (nebula) sb.append(MiscEmojis.Nebula);
            if (gravityRift) sb.append(MiscEmojis.GravityRift);
        }
        sb.append(' ').append(name);
        return sb.toString();
    }

    public MessageEmbed getRepresentationEmbed(boolean includeAliases) {
        return getRepresentationEmbed(includeAliases, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeAliases, SupportedLanguage language) {
        String displayName = Mapper.getLocalizedText().field(ModelType.SYSTEM, id, "name", name, language);
        EmbedBuilder eb = new EmbedBuilder();

        // TITLE
        eb.setTitle(getEmbedTitle(displayName));

        StringBuilder sb = new StringBuilder();
        if (isEmpty()) sb.append(ExploreEmojis.Frontier);
        if (asteroidField) sb.append(MiscEmojis.Asteroids);
        if (supernova) sb.append(MiscEmojis.Supernova);
        if (nebula) sb.append(MiscEmojis.Nebula);
        if (gravityRift) sb.append(MiscEmojis.GravityRift);
        Texts texts = Texts.getBean();
        if (hasPlanets()) {
            List<String> displayedPlanets = language.isEnglish()
                    ? planets
                    : planets.stream()
                            .map(planet -> Mapper.getLocalizedText().name(ModelType.PLANET, planet, language))
                            .toList();
            sb.append('\n')
                    .append(texts.format(
                            "data_vocab.system.planets", Map.of("names", displayedPlanets.toString()), language));
        }
        eb.setDescription(sb.toString());

        // Image
        TI4Emoji emoji = getEmoji();
        if (emoji != null && emoji.asEmoji() instanceof CustomEmoji customEmoji) {
            String altText = Optional.ofNullable(displayName).orElse(id);
            if (emoji.name().endsWith("Back") && !StringUtils.isEmpty(imagePath)) {
                eb.setThumbnail(buildGithubImageUrl(), altText);
            } else {
                eb.setThumbnail(customEmoji.getImageUrl(), altText);
            }
        }

        if (includeAliases)
            eb.setFooter(
                    texts.format("data_vocab.component.aliases", Map.of("aliases", String.valueOf(aliases)), language));
        return eb.build();
    }

    public String getEmbedTitle() {
        return getEmbedTitle(name);
    }

    private String getEmbedTitle(@Nullable String displayName) {
        StringBuilder sb = new StringBuilder();
        sb.append("(").append(id).append(") ");
        if (getEmoji() != null) sb.append(getEmoji().emojiString()).append(' ');
        if (StringUtils.isNotEmpty(displayName))
            sb.append("__").append(StringUtils.abbreviate(displayName, 180)).append("__");
        return sb.toString();
    }

    private String buildGithubImageUrl() {
        String url = "https://github.com/AsyncTI4/TI4_map_generator_bot/blob/master/src/main/resources/tiles/"
                + imagePath + "?raw=true";
        String version = IMAGE_VERSIONS.computeIfAbsent(imagePath, TileModel::computeImageVersion);
        return version.isEmpty() ? url : url + "&v=" + version;
    }

    private static String computeImageVersion(String imagePath) {
        String filePath = ResourceHelper.getResourceFromFolder("tiles/", imagePath);
        if (filePath == null) return "";
        try {
            CRC32 crc = new CRC32();
            crc.update(Files.readAllBytes(Path.of(filePath)));
            return Long.toHexString(crc.getValue());
        } catch (IOException e) {
            return "";
        }
    }

    @JsonIgnore
    public boolean hasWormhole() {
        return wormholes != null && !wormholes.isEmpty();
    }

    @JsonIgnore
    private boolean hasPlanets() {
        return planets != null && !planets.isEmpty();
    }

    @JsonIgnore
    public int getNumPlanets() {
        return planets == null ? 0 : planets.size();
    }

    @JsonIgnore
    public boolean isEmpty() {
        return !hasPlanets();
    }

    @JsonIgnore
    public boolean isAsteroidField() {
        return asteroidField;
    }

    @JsonIgnore
    public boolean isSupernova() {
        return supernova;
    }

    @JsonIgnore
    public boolean isNebula() {
        return nebula;
    }

    @JsonIgnore
    public boolean isGravityRift() {
        return gravityRift;
    }

    @JsonIgnore
    public boolean isScar() {
        return isScar;
    }

    @JsonIgnore
    public boolean isFowVision() {
        return fowVision;
    }

    @JsonIgnore
    public boolean isFracture() {
        return fracture;
    }

    @JsonIgnore
    public boolean hasEgress() {
        return hasEgress;
    }

    @JsonIgnore
    public boolean hasIngress() {
        return hasIngress;
    }

    @JsonIgnore
    public boolean isAnomaly() {
        return asteroidField || gravityRift || nebula || supernova || isScar;
    }

    @JsonIgnore
    public String getAutoCompleteName() {
        StringBuilder sb = new StringBuilder();
        sb.append(id).append(' ');
        if (name != null) sb.append(name);
        return sb.toString();
    }

    @JsonIgnore
    public boolean search(String searchString) {
        return id.toLowerCase().contains(searchString)
                || getNameNullSafe().toLowerCase().contains(searchString)
                || (aliases != null
                        && aliases.stream().anyMatch(a -> a.toLowerCase().contains(searchString)));
    }

    @JsonIgnore
    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false);
    }

    @JsonIgnore
    public String getAlias() {
        return id;
    }

    @JsonIgnore
    @Nullable
    public TI4Emoji getEmoji() {
        return TileEmojis.getTileEmojiFromTileID(id);
    }
}
