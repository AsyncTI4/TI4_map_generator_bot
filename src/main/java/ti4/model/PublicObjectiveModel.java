package ti4.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.TI4Emoji;

@Data
public class PublicObjectiveModel implements ModelInterface, EmbeddableModel {
    private String alias;
    private String name;
    private String phase;
    private String text;
    private String notes;
    private Integer points;
    private String homebrewReplacesID;
    private String imageURL;
    private ComponentSource source;
    private List<String> searchTags = new ArrayList<>();

    public boolean isValid() {
        return alias != null && name != null && phase != null && text != null && source != null;
    }

    @JsonIgnore
    private TI4Emoji getObjectiveEmoji() {
        return CardEmojis.getObjectiveEmoji(Integer.toString(points));
    }

    @JsonIgnore
    public String getRepresentation() {
        return getRepresentation(true);
    }

    @JsonIgnore
    public String getRepresentation(boolean vps) {
        return getObjectiveEmoji() + "_" + name + "_ - " + text + (vps ? " (" + points + " VP)" : "");
    }

    public String getRepresentation(boolean vps, SupportedLanguage language) {
        return getObjectiveEmoji() + "_" + localizedName(language) + "_ - " + localizedText(language)
                + (vps
                        ? " "
                                + Msg.of("cardsinfo.progress.vp")
                                        .with("points", points)
                                        .build(language)
                        : "");
    }

    public String localizedText(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.PUBLIC_OBJECTIVE, alias, "text", text, language);
    }

    private String localizedNotes(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.PUBLIC_OBJECTIVE, alias, "notes", notes, language);
    }

    public static final Comparator<PublicObjectiveModel> sortByPointsAndName = (po1, po2) -> {
        if (Objects.equals(po1.points, po2.points)) {
            return po1.name.compareTo(po2.name);
        } else {
            return po1.points < po2.points ? -1 : 1;
        }
    };

    public String getNameRepresentation() {
        return getObjectiveEmoji() + " _" + name + "_ " + source.emoji();
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.PUBLIC_OBJECTIVE, alias, "name", name, language);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID) {
        return getRepresentationEmbed(includeID, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(SupportedLanguage language) {
        return getRepresentationEmbed(false, language);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();

        // TITLE
        String prefix = getObjectiveEmoji() + "__**";
        String suffix = "**__" + source.emoji();
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(localizedName(language)), nameLimit) + suffix);

        // DESCRIPTION
        eb.setDescription(localizedText(language));
        if (notes != null) {
            eb.setDescription(localizedText(language) + "\n-# [" + localizedNotes(language) + "]");
        }

        // FOOTER
        StringBuilder footer = new StringBuilder();
        if (includeID)
            footer.append(Msg.of("common.embed.cardSource")
                    .with("id", String.valueOf(alias))
                    .with("source", String.valueOf(source))
                    .build(language));
        eb.setFooter(footer.toString());

        eb.setColor(getEmbedColor());
        return eb.build();
    }

    private Color getEmbedColor() {
        return switch (points) {
            case 1 -> Color.ORANGE;
            case 2 -> Color.BLUE;
            default -> Color.WHITE;
        };
    }

    public boolean search(String searchString) {
        return alias.toLowerCase().contains(searchString)
                || name.toLowerCase().contains(searchString)
                || searchTags.contains(searchString);
    }

    public String getAutoCompleteName() {
        return name + " (" + source + ")";
    }

    public Optional<String> getHomebrewReplacesID() {
        return Optional.ofNullable(homebrewReplacesID);
    }
}
