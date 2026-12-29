package ti4.model;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.Data;
import lombok.Getter;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;
import ti4.helpers.Helper;
import ti4.helpers.Storage;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.CardEmojis;

@Data
public class GalacticEventModel implements ModelInterface, EmbeddableModel {
    @Getter
    private String alias;

    @Getter
    private String name;

    private String text;
    private String notes;
    private String mapText;
    private Integer complexity;
    private String errata;
    private String flavorText;
    private ComponentSource source;
    private List<String> searchTags = new ArrayList<>();

    public boolean isValid() {
        return alias != null && name != null && text != null && complexity != null && source != null;
    }

    public String getText() {
        return Optional.ofNullable(text).orElse("");
    }

    public String localizedNotes(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.GALACTIC_EVENT, alias, "notes", notes, language);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.GALACTIC_EVENT, alias, "name", name, language);
    }

    public String localizedText(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.GALACTIC_EVENT, alias, "text", getText(), language);
    }

    public String getMapText() {
        return Optional.ofNullable(mapText).orElse(getText());
    }

    public String getFlavorText() {
        return Optional.ofNullable(flavorText).orElse("");
    }

    public String flavorQuote(SupportedLanguage language) {
        String flavor = Mapper.getLocalizedText().flavorText(ModelType.GALACTIC_EVENT, alias, flavorText, language);
        return StringUtils.isBlank(flavor) ? "" : "\n> *" + flavor.strip().replaceAll("\n+", "*\n> *") + "*";
    }

    public String getNameRepresentation() {
        return CardEmojis.Event + " _" + name + "_ " + complexityString();
    }

    public String getRepresentation() {
        return getRepresentation(null);
    }

    public int getComplexity() {
        return complexity == null ? 1 : complexity;
    }

    public String complexityImagePath() {
        String basepath = Storage.getResourcePath() + "/extra/complexity";
        int complexity = Math.clamp(getComplexity(), 1, 3);
        return basepath + complexity + ".png";
    }

    public String complexityString() {
        if (complexity <= 0) return "⬛⬛⬛";
        return switch (getComplexity()) {
            case 1 -> "🟩⬛⬛";
            case 2 -> "🟨🟨⬛";
            default -> StringUtils.repeat("🟥", getComplexity());
        };
    }

    public String getRepresentation(@Nullable Integer uniqueID) {
        StringBuilder sb = new StringBuilder();

        if (uniqueID != null) {
            sb.append("`(")
                    .append(Helper.leftpad(Integer.toString(uniqueID), 3))
                    .append(")` - ");
        }
        sb.append(CardEmojis.Event);
        sb.append("**__").append(name).append("__** ");
        sb.append(source.emoji());
        sb.append('\n');

        if (!getText().isEmpty()) {
            String arg = getText().replace("For:", "**For:**");
            sb.append("> ").append(arg).append('\n');
        }
        if (notes != null) {
            sb.append("\n> -# [").append(notes).append("]");
        }

        return sb.toString();
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID) {
        return getRepresentationEmbed(includeID, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();

        String displayName = localizedName(language);
        eb.setTitle(StringUtils.abbreviate(
                CardEmojis.Event + "__**" + displayName + "**__" + source.emoji(), MessageEmbed.TITLE_MAX_LENGTH));

        String description = localizedText(language);
        eb.setDescription((notes == null ? description : description + "\n-# [" + localizedNotes(language) + "]")
                + flavorQuote(language));

        eb.setColor(Color.black);
        if (includeID)
            eb.setFooter(Msg.of("common.embed.source")
                    .with("id", alias)
                    .with("source", String.valueOf(source))
                    .build(language));
        return eb.build();
    }

    public boolean search(String searchString) {
        return alias.toLowerCase().contains(searchString)
                || name.toLowerCase().contains(searchString)
                || searchTags.contains(searchString);
    }

    public String getAutoCompleteName() {
        return name + " [" + source + "]";
    }
}
