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
import ti4.draft.DraftCategory;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.franken.FrankenAlternateTextService;

@Data
public class PromissoryNoteModel implements ColorableModelInterface<PromissoryNoteModel>, EmbeddableModel {
    private String alias;
    private String name;
    private String shortName;
    private Boolean shrinkName;
    private String faction;
    private String color;
    private Boolean playArea;
    private Boolean playImmediately;
    private String attachment;
    private ComponentSource source;
    private String text;
    private String notes;
    private String homebrewReplacesID;
    private String imageURL;
    private List<String> searchTags = new ArrayList<>();
    private PromissoryNoteModel sourcePNModel; // used for duped promissory notes, to know their source

    /**
     * @return true if this is duplicated from a generic colour promissory note
     */
    public boolean isDupe() {
        return sourcePNModel != null;
    }

    @Override
    public String baseAlias() {
        return sourcePNModel == null ? getAlias() : sourcePNModel.getAlias();
    }

    public boolean isColorable() {
        return "<color>".equals(color);
    }

    @Override
    public PromissoryNoteModel duplicateAndSetColor(ColorModel newColor) {
        PromissoryNoteModel pn = new PromissoryNoteModel();
        pn.alias = alias.replace("<color>", newColor.getName());
        pn.name = name;
        pn.shortName = shortName;
        pn.shrinkName = shrinkName;
        pn.faction = faction;
        pn.color = newColor.getName();
        pn.playArea = playArea;
        pn.playImmediately = playImmediately;
        pn.attachment = attachment;
        pn.source = source;
        String newText = text.replace("<color>", "<" + newColor.getName() + ">");
        pn.text = newText;
        pn.homebrewReplacesID = homebrewReplacesID;
        pn.searchTags = new ArrayList<>(searchTags);
        pn.sourcePNModel = this;
        return pn;
    }

    public boolean isValid() {
        return alias != null && name != null && (faction != null || color != null) && text != null && source != null;
    }

    public String getId() {
        return alias;
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.PROMISSORY_NOTE, alias, "name", name, language);
    }

    public String getShortName() {
        if (getHomebrewReplacesID().isEmpty()) {
            return Optional.ofNullable(shortName).orElse(name);
        }
        return Optional.ofNullable(shortName)
                .orElse(Mapper.getPromissoryNote(getHomebrewReplacesID().get()).getShortName());
    }

    public boolean getShrinkName() {
        if (getHomebrewReplacesID().isEmpty()) {
            return Optional.ofNullable(shrinkName).orElse(false);
        }
        return Optional.ofNullable(shrinkName)
                .orElse(Mapper.getPromissoryNote(getHomebrewReplacesID().get()).getShrinkName());
    }

    public Optional<String> getFaction() {
        return Optional.ofNullable(faction);
    }

    public Optional<String> getColor() {
        return Optional.ofNullable(color);
    }

    private String getFactionOrColor() {
        if (!StringUtils.isBlank(getFaction().orElse(""))) return faction;
        if (!StringUtils.isBlank(getColor().orElse(""))) {
            if ("<color>".equals(color)) return "generic";
            return color;
        }
        return faction + "_" + color;
    }

    public Optional<String> getAttachment() {
        return Optional.ofNullable(attachment);
    }

    public Optional<String> getHomebrewReplacesID() {
        return Optional.ofNullable(homebrewReplacesID);
    }

    public String getOwner() {
        if (faction == null || faction.isEmpty()) return color;
        return faction;
    }

    public boolean getPlayArea() {
        return Optional.ofNullable(playArea).orElse(false);
    }

    @JsonIgnore
    public boolean returnsAtStartOfStatusPhase() {
        return getText().contains("eturn this card")
                && (getText().contains("start of the status phase")
                        || getText().contains("beginning of the status phase"));
    }

    @JsonIgnore
    public boolean returnsAtEndOfStatusPhase() {
        return getText().toLowerCase().contains("return this card")
                && getText().toLowerCase().contains("end of the status phase");
    }

    @JsonIgnore
    public boolean returnsWhenActivatingSystemWithOwnerUnits() {
        return getText().contains("return this card") && getText().contains("you activate a system that contains");
    }

    public boolean isPlayedDirectlyToPlayArea() {
        if (playArea == null) {
            return false;
        }
        if (playImmediately != null) return playArea && playImmediately;

        return playArea;
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false, false, false);
    }

    public MessageEmbed getRepresentationEmbed(boolean justShowName, boolean includeID, boolean includeHelpfulText) {
        return getRepresentationEmbed(justShowName, includeID, includeHelpfulText, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(SupportedLanguage language) {
        return getRepresentationEmbed(false, false, false, language);
    }

    public MessageEmbed getRepresentationEmbed(
            boolean justShowName, boolean includeID, boolean includeHelpfulText, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();

        // TITLE
        StringBuilder prefix = new StringBuilder().append(CardEmojis.PN);
        if (!StringUtils.isBlank(getFaction().orElse("")))
            prefix.append(FactionEmojis.getFactionIcon(getFaction().get()));
        prefix.append('_');

        StringBuilder suffix = new StringBuilder("_");
        if (StringUtils.isNotBlank(color)) {
            suffix.append(" (")
                    .append("<color>".equals(color) ? "generic" : color)
                    .append(')');
        }
        suffix.append(source.emoji());
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(localizedName(language)), nameLimit) + suffix);

        if (justShowName) return eb.build();

        // DESCRIPTION
        eb.setDescription(localizedText(language));
        if (notes != null) {
            eb.setDescription(localizedText(language) + "\n-# [" + localizedNotes(language) + "]");
        }

        // FOOTER
        StringBuilder footer = new StringBuilder();
        if (includeHelpfulText) {
            if (!StringUtils.isBlank(getAttachment().orElse("")))
                footer.append(Msg.of("common.embed.attachment")
                                .with("name", getAttachment().orElse(""))
                                .build(language))
                        .append('\n');
            if (getPlayArea()) {
                footer.append(
                        isPlayedDirectlyToPlayArea()
                                ? Msg.of("common.embed.direct").build(language)
                                : Msg.of("common.embed.hand").build(language));
                footer.append('\n');
            }
        }
        if (includeID) {
            footer.append(Msg.of("common.embed.cardSource")
                            .with("id", String.valueOf(alias))
                            .with("source", String.valueOf(source))
                            .build(language))
                    .append('\n');
        }
        eb.setFooter(footer.toString());

        eb.setColor(Color.blue);
        return eb.build();
    }

    public String getNameRepresentation() {
        return getNameRepresentation(SupportedLanguage.EN);
    }

    public String getNameRepresentation(SupportedLanguage language) {
        StringBuilder sb = new StringBuilder();
        if (!StringUtils.isBlank(getFaction().orElse("")))
            sb.append(FactionEmojis.getFactionIcon(getFaction().get()));
        sb.append(CardEmojis.PN);
        sb.append(' ').append(localizedName(language));
        if (!StringUtils.isBlank(getColor().orElse(""))) {
            sb.append(" (");
            if ("<color>".equals(color)) {
                sb.append("generic");
            } else {
                sb.append(Mapper.getLocalizedText().field(ModelType.COLOR, color, "name", color, language));
            }
            sb.append(")");
        }
        sb.append(source.emoji());
        return sb.toString();
    }

    public String localizedText(SupportedLanguage language) {
        String translated =
                Mapper.getLocalizedText().field(ModelType.PROMISSORY_NOTE, baseAlias(), "text", null, language);
        if (translated == null) {
            return text;
        }
        return isDupe() ? translated.replace("<color>", "<" + color + ">") : translated;
    }

    public String localizedNotes(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.PROMISSORY_NOTE, baseAlias(), "notes", notes, language);
    }

    public String getTextFormatted(Game game) {
        boolean useAlternateText = FrankenAlternateTextService.hasAlternateText(game, DraftCategory.PN, alias);
        String formattedText = useAlternateText
                ? FrankenAlternateTextService.getAlternateText(DraftCategory.PN, alias)
                : localizedText(Lang.of(game));
        formattedText = formattedText.replace("\n", "\n> ");
        StringBuilder replaceText = new StringBuilder();
        Player pnOwner = game.getPNOwner(alias);
        if (pnOwner != null && pnOwner.isRealPlayer()) {
            if (!game.isFowMode()) replaceText.append(pnOwner.getFactionEmoji()); // add Owner's Faction Emoji
            replaceText.append(pnOwner.getColor());
            formattedText = formattedText.replaceAll("<" + pnOwner.getColor() + ">", replaceText.toString());
        }
        if (notes != null && !useAlternateText) {
            formattedText += "\n> -# [" + localizedNotes(Lang.of(game)) + "]";
        }
        return formattedText;
    }

    public boolean isNotWellKnown() {
        return getFaction().isPresent() || (source != ComponentSource.base && source != ComponentSource.pok);
    }

    /**
     * @deprecated This only exists to simulate the old text based promissory note .property files
     */
    @Deprecated
    public String getShortText() {
        String promStr = text;
        // if we would break trying to split the note, just return whatever is there
        if (promStr == null || !promStr.contains(";")) {
            return promStr;
        }
        return name + ";" + getFaction() + getColor();
    }

    public boolean search(String searchString) {
        return alias.toLowerCase().contains(searchString)
                || name.toLowerCase().contains(searchString)
                || getFactionOrColor().toLowerCase().contains(searchString)
                || searchTags.contains(searchString);
    }

    public String getAutoCompleteName() {
        return name + " (" + getFactionOrColor() + ") [" + source + "]";
    }

    public boolean getPlayImmediately() {
        return Optional.ofNullable(playImmediately).orElse(false);
    }
}
