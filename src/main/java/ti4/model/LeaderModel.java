package ti4.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.emoji.CustomEmoji;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;

@Data
public class LeaderModel implements ModelInterface, EmbeddableModel {

    private static final Set<String> SSRUU_IDS = Set.of("yssarilagent", "yssarilagent_br");

    private String id;
    private String type;
    private String faction;
    private String name;
    private String shortName;
    private Boolean shrinkName;
    private String tfName;
    private String tfShortName;
    private Boolean tfShrinkName;
    private String title;
    private String tfTitle;
    private String abilityName;
    private String abilityWindow;
    private String tfAbilityWindow;
    private String abilityText;
    private String notes;
    private String tfAbilityText;
    private String tfNotes;
    private String unlockCondition;
    private String flavourText;
    private String imageURL;
    private String imageBackURL;
    private String tfImageURL;
    private String portraitPath;
    private ComponentSource source;
    private List<String> searchTags = new ArrayList<>();
    private String homebrewReplacesID;

    @Override
    public boolean isValid() {
        return id != null
                && type != null
                && faction != null
                && name != null
                && title != null
                && abilityWindow != null
                && abilityText != null
                && unlockCondition != null
                && source != null;
    }

    @Override
    public String getAlias() {
        return id;
    }

    public String getShortName() {
        return Optional.ofNullable(shortName).orElse(name);
    }

    public boolean getShrinkName() {
        return Optional.ofNullable(shrinkName).orElse(false);
    }

    public TI4Emoji getLeaderEmoji() {
        return LeaderEmojis.getLeaderEmoji(getHomebrewReplacesID().orElse(id));
    }

    public String getName(Game game) {
        return game != null && game.isTwilightsFallMode() ? getTFNameIfAble() : name;
    }

    public Optional<String> getTFName() {
        return Optional.ofNullable(tfName);
    }

    public String getTFNameIfAble() {
        if (tfName != null) {
            return tfName;
        }
        return name;
    }

    public String localizedTFName(SupportedLanguage language) {
        return tfName == null
                ? localizedName(language)
                : Mapper.getLocalizedText().field(ModelType.LEADER, id, "tfName", tfName, language);
    }

    public String getTFShortName() {
        return Optional.ofNullable(tfShortName).orElse(getTFNameIfAble());
    }

    public String localizedNotes(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.LEADER, id, "notes", notes, language);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.LEADER, id, "name", name, language);
    }

    public String localizedShortName(boolean useTwilightsFallText, SupportedLanguage language) {
        var localized = Mapper.getLocalizedText();
        if (useTwilightsFallText && (tfShortName != null || tfName != null)) {
            return localized.field(ModelType.LEADER, id, "tfShortName", getTFShortName(), language);
        }
        String shortName = useTwilightsFallText ? getTFShortName() : getShortName();
        return localized.shortName(ModelType.LEADER, id, shortName, language);
    }

    public boolean getTFShrinkName() {
        return Optional.ofNullable(tfShrinkName).orElse(false);
    }

    public String getLeaderPositionAndFaction() {
        return StringUtils.capitalize(faction) + " " + StringUtils.capitalize(type);
    }

    public Optional<String> getTFTitle() {
        return Optional.ofNullable(tfTitle);
    }

    public String getTFTitleIfAble() {
        return getTFTitle().orElse(title);
    }

    public Optional<String> getAbilityName() {
        return Optional.ofNullable(abilityName);
    }

    public Optional<String> getTFAbilityWindow() {
        return Optional.ofNullable(tfAbilityWindow);
    }

    public String getTFAbilityWindowIfAble() {
        return getTFAbilityWindow().orElse(abilityWindow);
    }

    public Optional<String> getTFAbilityText() {
        return Optional.ofNullable(tfAbilityText);
    }

    public String getTFAbilityTextIfAble() {
        return getTFAbilityText().orElse(abilityText);
    }

    @JsonIgnore
    public boolean hasActionWindow() {
        return "ACTION:".equalsIgnoreCase(getAbilityWindow());
    }

    @JsonIgnore
    public boolean isSsruu() {
        return SSRUU_IDS.contains(id);
    }

    public boolean isTfCard() {
        return source.isTwilightFallish()
                || getTFName().isPresent()
                || getTFTitle().isPresent()
                || getTFAbilityWindow().isPresent()
                || getTFAbilityText().isPresent();
    }

    public boolean isGenome() {
        return Constants.AGENT.equals(type) && isTfCard();
    }

    public boolean isParadigm() {
        return Constants.HERO.equals(type) && isTfCard();
    }

    public TI4Emoji getTFEmoji() {
        if (isGenome()) {
            return MiscEmojis.tf_genome;
        }
        if (isParadigm()) {
            return MiscEmojis.tf_paradigm;
        }
        return LeaderEmojis.getLeaderTypeEmoji(type);
    }

    public Optional<String> getHomebrewReplacesID() {
        return Optional.ofNullable(homebrewReplacesID);
    }

    public String getRepresentation(boolean includeTitle, boolean includeAbility, boolean includeUnlockCondition) {
        StringBuilder representation = new StringBuilder();
        representation.append(getLeaderEmoji()).append(" **").append(name).append("**");

        if (includeTitle) representation.append(": ").append(title); // add title
        if (includeAbility && Constants.HERO.equals(type))
            representation
                    .append(" - ")
                    .append("__**")
                    .append(getAbilityName())
                    .append("**__"); // add hero ability name
        if (includeAbility)
            representation.append(" - *").append(abilityWindow).append("* ").append(abilityText); // add ability
        if (includeUnlockCondition) representation.append(" *Unlock:* ").append(unlockCondition);

        return representation.toString();
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false, true, false, false);
    }

    public MessageEmbed getTfRepresentationEmbed() {
        return getRepresentationEmbed(false, true, false, false, true);
    }

    public MessageEmbed getRepresentationEmbed(boolean useTwilightsFallText) {
        return getRepresentationEmbed(false, true, false, false, useTwilightsFallText);
    }

    public MessageEmbed getRepresentationEmbed(
            boolean includeID, boolean includeFactionType, boolean showUnlockConditions, boolean includeFlavourText) {
        return getRepresentationEmbed(includeID, includeFactionType, showUnlockConditions, includeFlavourText, false);
    }

    public MessageEmbed getRepresentationEmbed(
            boolean includeID,
            boolean includeFactionType,
            boolean showUnlockConditions,
            boolean includeFlavourText,
            boolean useTwilightsFallText) {
        return getRepresentationEmbed(
                includeID,
                includeFactionType,
                showUnlockConditions,
                includeFlavourText,
                useTwilightsFallText,
                SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(
            boolean includeID,
            boolean includeFactionType,
            boolean showUnlockConditions,
            boolean includeFlavourText,
            boolean useTwilightsFallText,
            SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();
        FactionModel factionModel = Mapper.getFaction(faction);
        String factionEmoji = FactionEmojis.getFactionIcon(faction).toString();
        if (factionModel != null)
            factionEmoji = FactionEmojis.getFactionIcon(factionModel.getAlias()).toString();

        var localized = Mapper.getLocalizedText();

        // TITLE
        boolean alternateName = useTwilightsFallText && StringUtils.isNotBlank(tfName);
        String displayName = localized.field(
                ModelType.LEADER, id, alternateName ? "tfName" : "name", alternateName ? tfName : name, language);
        String subtitle = useTwilightsFallText && StringUtils.isNotBlank(tfTitle)
                ? tfTitle
                : localized.field(ModelType.LEADER, id, "title", title, language);
        String prefix = factionEmoji + " __**";
        String suffix = "**__ " + LeaderEmojis.getLeaderTypeEmoji(type) + " " + subtitle + source.emoji();
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(displayName), nameLimit) + suffix);

        Emoji emoji = getLeaderEmoji().asEmoji();
        if (emoji instanceof CustomEmoji customEmoji) {
            eb.setThumbnail(customEmoji.getImageUrl(), name);
        }

        // DESCRIPTION
        StringBuilder description = new StringBuilder();
        if (includeFactionType) {
            String factionName = factionModel == null
                    ? faction
                    : localized.field(
                            ModelType.FACTION,
                            factionModel.getAlias(),
                            "name",
                            factionModel.getFactionName(),
                            language);
            description
                    .append(factionEmoji)
                    .append(' ')
                    .append(Msg.of("leader.card.factionAndType")
                            .with("faction", factionName)
                            .with("type", type)
                            .with("typeName", StringUtils.capitalize(type))
                            .build(language));
        }
        if (showUnlockConditions && !"agent".equals(type))
            description
                    .append(Msg.of("cardsinfo.leader.unlock").build(language) + " ")
                    .append(localized.field(ModelType.LEADER, id, "unlock", unlockCondition, language))
                    .append("*");
        eb.setDescription(description.toString());

        // FIELDS
        String translatedText =
                useTwilightsFallText ? null : localized.field(ModelType.LEADER, id, "text", null, language);
        String abilityName = useTwilightsFallText
                ? " "
                : localized.field(
                        ModelType.LEADER, id, "abilityName", getAbilityName().orElse(" "), language);
        String abilityWindow;
        if (translatedText != null) {
            abilityWindow = null;
        } else {
            abilityWindow = useTwilightsFallText ? getTFAbilityWindowIfAble() : this.abilityWindow;
        }
        String fieldTitle =
                abilityName + (abilityWindow == null || abilityWindow.isBlank() ? "" : "\n**" + abilityWindow + "**");
        String fieldContent;
        if (translatedText != null) {
            fieldContent = translatedText;
        } else {
            fieldContent = useTwilightsFallText ? getTFAbilityTextIfAble() : abilityText;
        }
        if (useTwilightsFallText && (tfNotes != null)) {
            fieldContent += "\n-# [" + tfNotes + "]";
        } else if (notes != null) {
            fieldContent += "\n-# [" + localizedNotes(language) + "]";
        }
        eb.addField(fieldTitle, fieldContent, false);
        String flavor = localized.flavorText(ModelType.LEADER, id, flavourText, language);
        if (includeFlavourText && flavor != null) {
            eb.addField(" ", "*" + flavor + "*", false);
        }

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

    public String getTFNameRepresentation() {
        return FactionEmojis.getFactionIcon(faction) + " " + getTFEmoji()
                + getLeaderEmoji() + " " + getTFNameIfAble() + " (" + getTFTitleIfAble() + ") "
                + source.emoji();
    }

    public String getNameRepresentation() {
        return getNameRepresentation(SupportedLanguage.EN);
    }

    public String getNameRepresentation(SupportedLanguage language) {
        return FactionEmojis.getFactionIcon(faction) + " " + LeaderEmojis.getLeaderTypeEmoji(type)
                + getLeaderEmoji() + " " + localizedName(language) + " " + " (" + localizedTitle(language) + ") "
                + source.emoji();
    }

    public String localizedTitle(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.LEADER, id, "title", title, language);
    }

    public Optional<String> translatedAbilityText(SupportedLanguage language) {
        return Optional.ofNullable(Mapper.getLocalizedText().field(ModelType.LEADER, id, "text", null, language));
    }

    public String localizedAbilityName(SupportedLanguage language) {
        return Mapper.getLocalizedText()
                .field(ModelType.LEADER, id, "abilityName", getAbilityName().orElse(""), language);
    }

    public String localizedUnlockCondition(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.LEADER, id, "unlock", unlockCondition, language);
    }

    public boolean search(String searchString) {
        if (searchString == null) return true;
        searchString = searchString.toLowerCase();
        return id.toLowerCase().contains(searchString)
                || name.toLowerCase().contains(searchString)
                || getTFName().orElse("").toLowerCase().contains(searchString)
                || title.toLowerCase().contains(searchString)
                || getTFTitle().orElse("").toLowerCase().contains(searchString)
                || getAbilityName().orElse("").toLowerCase().contains(searchString)
                || abilityWindow.toLowerCase().contains(searchString)
                || getTFAbilityWindow().orElse("").toLowerCase().contains(searchString)
                || abilityText.toLowerCase().contains(searchString)
                || getTFAbilityText().orElse("").toLowerCase().contains(searchString)
                || unlockCondition.toLowerCase().contains(searchString)
                || getAutoCompleteName().toLowerCase().contains(searchString)
                || source.toString().toLowerCase().contains(searchString)
                || searchTags.contains(searchString);
    }

    public String getAutoCompleteName() {
        return name + " (" + faction + " " + type + ") [" + source.toString() + "]";
    }
}
