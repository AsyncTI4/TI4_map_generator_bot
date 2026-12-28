package ti4.model;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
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
import ti4.service.emoji.CardEmojis;

@Data
public class SecretObjectiveModel implements ColorableModelInterface<SecretObjectiveModel>, EmbeddableModel {
    private String alias;
    private String name;
    private String phase;
    private String text;
    private String notes;
    private AutomationStatus automation;
    private String automationNotes;
    private int points;
    private String homebrewReplacesID;
    private String imageURL;
    private ComponentSource source;
    private List<String> searchTags = new ArrayList<>();
    private SecretObjectiveModel sourceModel; // used for duped promissory notes, to know their source

    /**
     * @return true if this is duplicated from a generic colour promissory note
     */
    public boolean isDupe() {
        return sourceModel != null;
    }

    @Override
    public String baseAlias() {
        return sourceModel == null ? getAlias() : sourceModel.getAlias();
    }

    public boolean isColorable() {
        return alias != null && alias.contains("<color>");
    }

    @Override
    public SecretObjectiveModel duplicateAndSetColor(ColorModel newColor) {
        SecretObjectiveModel so = new SecretObjectiveModel();
        so.alias = alias.replace("<color>", newColor.getName());
        so.name = name.replace("<color>", newColor.getDisplayName());
        so.phase = phase;
        so.text = text.replace("<color>", newColor.getName());
        so.points = points;
        so.homebrewReplacesID = homebrewReplacesID;
        so.automation = automation;
        so.automationNotes = automationNotes;
        so.imageURL = imageURL;
        so.source = source;
        so.searchTags = new ArrayList<>(searchTags);
        so.sourceModel = this;
        return so;
    }

    public boolean isValid() {
        return alias != null && name != null && phase != null && text != null && points != 0 && source != null;
    }

    public static final Comparator<SecretObjectiveModel> sortByPointsAndName = (po1, po2) -> {
        if (po1.points == po2.points) {
            return po1.name.compareTo(po2.name);
        } else {
            return po1.points < po2.points ? -1 : 1;
        }
    };

    public String getNameRepresentation() {
        return CardEmojis.SecretObjective + " _" + name + "_ " + source.emoji();
    }

    public String getRepresentation() {
        return getRepresentation(true);
    }

    public String getRepresentation(boolean vps) {
        return CardEmojis.SecretObjective + "_" + name + "_ - " + text + (vps ? " (" + points + " VP)" : "");
    }

    public String getRepresentation(boolean vps, SupportedLanguage language) {
        return CardEmojis.SecretObjective + "_" + localizedName(language) + "_ - " + localizedText(language)
                + (vps
                        ? " "
                                + Msg.of("cardsinfo.progress.vp")
                                        .with("points", points)
                                        .build(language)
                        : "");
    }

    public String localizedText(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.SECRET_OBJECTIVE, alias, "text", text, language);
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false);
    }

    public String localizedNotes(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.SECRET_OBJECTIVE, alias, "notes", notes, language);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.SECRET_OBJECTIVE, alias, "name", name, language);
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
        String prefix = CardEmojis.SecretObjective + "__**";
        String suffix = "**__" + source.emoji();
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(localizedName(language)), nameLimit) + suffix);

        // DESCRIPTION
        eb.setDescription(localizedText(language));
        if (notes != null) {
            eb.setDescription(localizedText(language) + "\n-# [" + localizedNotes(language) + "]");
        }
        if (automation != null) eb.appendDescription("\n" + automation.cardLine(automationNotes));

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
            case 2 -> Color.BLACK;
            default -> Color.RED;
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
