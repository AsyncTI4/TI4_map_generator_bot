package ti4.model;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.TI4Emoji;

@Data
public class AbilityModel implements ModelInterface, EmbeddableModel {

    private String id;
    private String name;
    private String shortName;
    private Boolean shrinkName;
    private String faction;
    private String permanentEffect;
    private String window;
    private String windowEffect;
    private String notes;
    private String imageURL;
    private ComponentSource source;
    private List<String> searchTags = new ArrayList<>();
    private String homebrewReplacesID;

    @Override
    public boolean isValid() {
        return id != null && name != null && faction != null && source != null;
    }

    @Override
    public String getAlias() {
        return id;
    }

    public String getShortName() {
        if (getHomebrewReplacesID().isEmpty()) {
            return Optional.ofNullable(shortName).orElse(name);
        }
        return Optional.ofNullable(shortName)
                .orElse(Mapper.getAbility(getHomebrewReplacesID().get()).getShortName());
    }

    public boolean getShrinkName() {
        if (getHomebrewReplacesID().isEmpty()) {
            return Optional.ofNullable(shrinkName).orElse(false);
        }
        return Optional.ofNullable(shrinkName)
                .orElse(Mapper.getAbility(getHomebrewReplacesID().get()).getShrinkName());
    }

    public Optional<String> getPermanentEffect() {
        return Optional.ofNullable(permanentEffect);
    }

    public Optional<String> getWindow() {
        return Optional.ofNullable(window);
    }

    public Optional<String> getWindowEffect() {
        return Optional.ofNullable(windowEffect);
    }

    public Optional<String> getHomebrewReplacesID() {
        return Optional.ofNullable(homebrewReplacesID);
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID) {
        return getRepresentationEmbed(includeID, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();

        // TITLE
        String prefix = getFactionEmoji() + " __**";
        String suffix = "**__" + source.emoji();
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        String displayName = Mapper.getLocalizedText().field(ModelType.ABILITY, id, "name", name, language);
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(displayName), nameLimit) + suffix);

        String description = "";
        // DESCRIPTION
        if (getPermanentEffect().isPresent()) {
            description += getPermanentEffect().get();
        }

        // FIELDS
        if (getWindow().isPresent()) {
            if (!description.isEmpty()) description += "\n\n";
            description += getWindow().get() + "\n" + getWindowEffect().orElse("");
        }

        description = Mapper.getLocalizedText().field(ModelType.ABILITY, id, "text", description, language);
        if (notes != null) {
            description += "\n-# [" + localizedNotes(language) + "]";
        }

        eb.setDescription(description);

        // FOOTER
        StringBuilder footer = new StringBuilder();
        if (includeID)
            footer.append(Msg.of("common.embed.cardSource")
                    .with("id", String.valueOf(id))
                    .with("source", String.valueOf(source))
                    .build(language));
        eb.setFooter(footer.toString());

        eb.setColor(Color.black);
        return eb.build();
    }

    public String localizedNotes(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.ABILITY, id, "notes", notes, language);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.ABILITY, id, "name", name, language);
    }

    public String getNameRepresentation() {
        return getNameRepresentation(SupportedLanguage.EN);
    }

    public String getNameRepresentation(SupportedLanguage language) {
        return getFactionEmoji() + " " + localizedName(language) + " " + source.emoji();
    }

    public String getRepresentation() {
        return getRepresentation(SupportedLanguage.EN);
    }

    public String getRepresentation(SupportedLanguage language) {
        String title = getFactionEmoji() + "__**" + localizedName(language) + "**__";
        String translated = Mapper.getLocalizedText().field(ModelType.ABILITY, id, "text", null, language);
        if (translated != null) return title + ": " + translated.replace("\n", "\n> ");
        String abilityRawModifier = getPermanentEffect().orElse("");
        String abilityWindow = getWindow().orElse("");
        String abilityText = getWindowEffect().orElse("");

        StringBuilder sb = new StringBuilder(title);
        if (!abilityRawModifier.isBlank()) sb.append(": ").append(abilityRawModifier);
        if (!abilityWindow.isBlank() || !abilityText.isBlank())
            sb.append("\n> *").append(abilityWindow).append("*:\n> ").append(abilityText);

        return sb.toString();
    }

    @Override
    public boolean search(String searchString) {
        return id.contains(searchString)
                || name.toLowerCase().contains(searchString)
                || faction.toLowerCase().contains(searchString)
                || (source != null && source.toString().toLowerCase().contains(searchString))
                || searchTags.contains(searchString);
    }

    @Override
    public String getAutoCompleteName() {
        return name + " (" + faction + ")" + " [" + source + "]";
    }

    public TI4Emoji getFactionEmoji() {
        return FactionEmojis.getFactionIcon(faction);
    }
}
