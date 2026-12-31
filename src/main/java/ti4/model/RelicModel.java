package ti4.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.awt.Color;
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
import ti4.model.enums.AutomationStatus;
import ti4.service.emoji.ExploreEmojis;

@Data
public class RelicModel implements ModelInterface, EmbeddableModel {
    private String alias;
    private String name;
    private String shortName;
    private Boolean shrinkName;
    private String text;
    private String notes;
    private AutomationStatus automation;
    private String automationNotes;
    private String flavourText;
    private String flavourTextFormatted;
    private Boolean isFakeRelic;
    private String imageURL;
    private ComponentSource source;
    private ComponentSource actualSource;
    private List<String> searchTags = new ArrayList<>();
    private String homebrewReplacesID;

    public boolean isValid() {
        return alias != null && name != null && text != null && source != null;
    }

    public String getNameRepresentation() {
        return getNameRepresentation(SupportedLanguage.EN);
    }

    public String getNameRepresentation(SupportedLanguage language) {
        String displayName = "_" + localizedName(language) + "_ " + source.emoji();
        return isFakeRelic() ? displayName : ExploreEmojis.Relic + " " + displayName;
    }

    public String getSimpleRepresentation() {
        return getSimpleRepresentation(true);
    }

    public String getSimpleRepresentation(boolean includeCardText) {
        return getSimpleRepresentation(includeCardText, SupportedLanguage.EN);
    }

    public String getSimpleRepresentation(boolean includeCardText, SupportedLanguage language) {
        String displayName = source.emoji() + "_" + localizedName(language) + "_";
        if (!includeCardText) return displayName;
        String cardText = displayName + " - " + localizedText(language);
        return language.isEnglish() ? cardText + " (" + source + ")" : cardText;
    }

    /**
     * @return whether this object is implemented as a relic, but is not actually a relic
     */
    public boolean isFakeRelic() {
        return getIsFakeRelic();
    }

    @JsonIgnore
    public boolean hasActionAbility() {
        return getText().contains("Action:") || getText().contains("ACTION:");
    }

    public String localizedText(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.RELIC, alias, "text", text, language);
    }

    public String localizedNotes(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.RELIC, alias, "notes", notes, language);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.RELIC, alias, "name", name, language);
    }

    public String getShortName() {
        if (getHomebrewReplacesID().isEmpty()) {
            return Optional.ofNullable(shortName).orElse(name);
        }
        return Optional.ofNullable(shortName)
                .orElse(Mapper.getRelic(getHomebrewReplacesID().get()).getShortName());
    }

    public boolean getShrinkName() {
        if (getHomebrewReplacesID().isEmpty()) {
            return Optional.ofNullable(shrinkName).orElse(false);
        }
        return Optional.ofNullable(shrinkName)
                .orElse(Mapper.getRelic(getHomebrewReplacesID().get()).getShrinkName());
    }

    public Optional<String> getHomebrewReplacesID() {
        return Optional.ofNullable(homebrewReplacesID);
    }

    private boolean getIsFakeRelic() {
        return Optional.ofNullable(isFakeRelic).orElse(false);
    }

    private Optional<String> getImageURL() {
        return Optional.ofNullable(imageURL);
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false, false);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, boolean includeFlavourText) {
        return getRepresentationEmbed(includeID, includeFlavourText, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(SupportedLanguage language) {
        return getRepresentationEmbed(false, false, language);
    }

    public MessageEmbed getRepresentationEmbed(
            boolean includeID, boolean includeFlavourText, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();
        String prefix = (isFakeRelic() ? "" : ExploreEmojis.Relic.toString()) + "__";
        String suffix = "__" + source.emoji();
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(localizedName(language)), nameLimit) + suffix, null);

        eb.setDescription(localizedText(language));
        if (notes != null) {
            eb.setDescription(localizedText(language) + "\n-# [" + localizedNotes(language) + "]");
        }
        if (automation != null) eb.appendDescription("\n" + automation.cardLine(automationNotes));
        String flavor = Mapper.getLocalizedText().flavorText(ModelType.RELIC, alias, flavourText, language);
        if (includeFlavourText && flavor != null) eb.addField("", flavor, false);

        // Colour
        if (isFakeRelic()) {
            eb.setColor(Color.gray);
        } else {
            eb.setColor(Color.yellow);
        }

        // getImageURL().ifPresent(eb::setImage);
        getImageURL().ifPresent(eb::setUrl);

        // Footer
        StringBuilder footer = new StringBuilder();
        if (includeID) {
            footer.append(Msg.of("common.embed.source")
                    .with("id", String.valueOf(alias))
                    .with("source", String.valueOf(source))
                    .build(language));
        }
        if (isFakeRelic())
            footer.append('\n').append(Msg.of("common.embed.notARelic").build(language));
        if (!footer.isEmpty()) eb.setFooter(footer.toString());

        return eb.build();
    }

    public boolean search(String searchString) {
        return alias.toLowerCase().contains(searchString)
                || name.toLowerCase().contains(searchString)
                || text.toLowerCase().contains(searchString)
                || searchTags.contains(searchString);
    }

    public String getAutoCompleteName() {
        return name + " (" + source + ")";
    }
}
