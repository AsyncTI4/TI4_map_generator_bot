package ti4.model;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import ti4.helpers.PatternHelper;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Source.ComponentSource;
import ti4.model.enums.AutomationStatus;
import ti4.service.emoji.ExploreEmojis;

@Data
public class ExploreModel implements ModelInterface, EmbeddableModel {
    private String id;
    private String name;
    private String type;
    private String resolution;
    private String text;
    private String notes;
    private AutomationStatus automation;
    private String automationNotes;
    private String attachmentId;
    private String flavorText;
    private String imageURL;
    private ComponentSource source;
    private List<String> searchTags = new ArrayList<>();

    @Override
    public boolean isValid() {
        return id != null
                && name != null
                && type != null
                && resolution != null
                && List.of("Fragment", "Attach", "Instant", "Token", "Leader").contains(resolution)
                && text != null
                && source != null;
    }

    @Override
    public String getAlias() {
        return id;
    }

    public Optional<String> getAttachmentId() {
        return Optional.ofNullable(attachmentId);
    }

    /**
     * @deprecated This only exists to support legacy code reliant on String.split(";")
     */
    @Deprecated
    public String getRepresentation() {
        return String.format(
                "%s;%s;%s;%s;%s;%s;%s",
                name,
                type.toLowerCase(),
                -1,
                resolution,
                text,
                getAttachmentId().orElse(""),
                source);
    }

    public String getNameRepresentation() {
        return getNameRepresentation(SupportedLanguage.EN);
    }

    public String getNameRepresentation(SupportedLanguage language) {
        return getTypeEmoji() + " _" + localizedName(language) + "_ " + source.emoji();
    }

    public String textRepresentation() {
        return textRepresentation(SupportedLanguage.EN);
    }

    public String textRepresentation(SupportedLanguage language) {
        StringBuilder sb = new StringBuilder(getTypeEmoji()).append(' ');
        if (source != null) sb.append(source.emoji()).append(' ');
        sb.append("_").append(localizedName(language)).append("_\n> ");
        sb.append(PatternHelper.NEWLINE_OPTIONAL_GT_PATTERN
                .matcher(localizedText(language))
                .replaceAll("\n> "));
        if (notes != null) {
            sb.append("\n> -# [").append(notes).append("]");
        }
        if (automation != null) {
            sb.append("\n> ").append(automation.cardLine(automationNotes));
        }
        return sb.toString();
    }

    public boolean search(String searchString) {
        searchString = searchString.toLowerCase();
        return name.toLowerCase().contains(searchString)
                || text.toLowerCase().contains(searchString)
                || id.toLowerCase().contains(searchString)
                || type.toLowerCase().contains(searchString)
                || searchTags.contains(searchString);
    }

    public String getAutoCompleteName() {
        return name + " (" + type + ") [" + source + "]";
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false, false);
    }

    public String localizedText(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.EXPLORE, id, "text", text, language);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.EXPLORE, id, "name", name, language);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, boolean showFlavorText) {
        return getRepresentationEmbed(includeID, showFlavorText, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(SupportedLanguage language) {
        return getRepresentationEmbed(false, false, language);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, boolean showFlavorText, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();
        String prefix = getTypeEmoji() + "__";
        String suffix = "__" + source.emoji();
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(localizedName(language)), nameLimit) + suffix, null);
        eb.setColor(getEmbedColor());
        eb.setDescription(localizedText(language));
        if (notes != null) {
            eb.setDescription(localizedText(language) + "\n-# [" + notes + "]");
        }
        if (automation != null) eb.appendDescription("\n" + automation.cardLine(automationNotes));

        if (includeID) {
            StringBuilder sb = new StringBuilder();
            if (getAttachmentId().isPresent())
                sb.append("Attachment: ").append(getAttachmentId().get()).append('\n');
            sb.append(Msg.of("common.embed.source")
                    .with("id", String.valueOf(id))
                    .with("source", String.valueOf(source))
                    .build(language));
            eb.setFooter(sb.toString());
        }

        if (showFlavorText) {
            String flavor = localizedFlavorText(language);
            if (flavor != null) eb.addField("", flavor, false);
        }

        return eb.build();
    }

    @Nullable
    private String localizedFlavorText(SupportedLanguage language) {
        if (flavorText == null || language.isEnglish()) return flavorText;
        String translated = Mapper.getLocalizedText().field(ModelType.EXPLORE, id, "flavorText", flavorText, language);
        boolean cardIsTranslated = !localizedText(language).equals(text);
        return translated.equals(flavorText) && cardIsTranslated ? null : translated;
    }

    private Color getEmbedColor() {
        return switch (type.toLowerCase()) {
            case "cultural" -> Color.blue;
            case "hazardous" -> Color.red;
            case "industrial" -> Color.green;
            case "frontier" -> Color.black;
            default -> Color.white;
        };
    }

    private String getTypeEmoji() {
        return switch (type.toLowerCase()) {
            case "cultural" -> ExploreEmojis.Cultural.toString();
            case "hazardous" -> ExploreEmojis.Hazardous.toString();
            case "industrial" -> ExploreEmojis.Industrial.toString();
            case "frontier" -> ExploreEmojis.Frontier.toString();
            default -> "";
        };
    }
}
