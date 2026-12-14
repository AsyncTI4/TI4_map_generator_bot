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
import ti4.game.Game;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Source.ComponentSource;
import ti4.model.enums.AutomationStatus;
import ti4.service.emoji.CardEmojis;

@Data
public class ActionCardModel implements ModelInterface, EmbeddableModel {

    public enum PlayTiming {
        NONE, // Catch-all for cards without a modeled play timing restriction; this is currently most cards.
        AGENDA_AFTER,
        AGENDA_WHEN;

        public boolean isDuringAgendaReveal() {
            return this == AGENDA_AFTER || this == AGENDA_WHEN;
        }
    }

    private String alias;
    private String name;
    private String phase;
    private String window;
    private String text;
    private String notes;
    private AutomationStatus automation;
    private String automationNotes;
    private String flavorText;
    private String imageURL;
    private String automationID;
    private PlayTiming playTiming = PlayTiming.NONE;
    private ComponentSource source;
    private ComponentSource actualSource;
    private List<String> searchTags = new ArrayList<>();
    private boolean affectedByWildWildGalaxy;
    private String wildWildWindow;
    private String wildWildText;

    public boolean isValid() {
        return alias != null && name != null && phase != null && window != null && text != null && source != null;
    }

    public String getNameRepresentation(Game game) {
        return getNameRepresentation(game, SupportedLanguage.EN);
    }

    private String getNameRepresentation(Game game, SupportedLanguage language) {
        return CardEmojis.getACEmoji(game) + (isWild(game) ? "" + CardEmojis.Event : "") + "_" + localizedName(language)
                + "_";
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.ACTION_CARD, alias, "name", name, language);
    }

    public String getNameRepresentation() {
        return getNameRepresentation(null);
    }

    public String getRepresentation(Game game) {
        return getRepresentation(game, SupportedLanguage.EN);
    }

    public String getRepresentation(Game game, SupportedLanguage language) {
        return getNameRepresentation(game, language) + " - " + getRepresentationJustText(game, language) + "\n";
    }

    public String getRepresentation() {
        return getRepresentation(null);
    }

    public String getRepresentationJustText(Game game) {
        return getRepresentationJustText(game, SupportedLanguage.EN);
    }

    public String getRepresentationJustText(Game game, SupportedLanguage language) {
        String cardWindow = hasWildText(game) ? wildWildWindow : window;
        return cardWindow + ": " + displayText(game, language);
    }

    private String displayText(Game game, SupportedLanguage language) {
        if (game != null && game.isTwilightKart() && "tf-starflare".equalsIgnoreCase(alias)) {
            return Texts.getBean().format("ac.card.twilightKartStarflare", null, language);
        }
        return hasWildText(game) ? wildWildText : text;
    }

    public String getRepresentationJustText() {
        return getRepresentationJustText(null);
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false, false);
    }

    public String getAutomationID() {
        if (automationID == null) return alias;
        return automationID;
    }

    @JsonIgnore
    public boolean isActionWindow() {
        return "action".equalsIgnoreCase(window);
    }

    @JsonIgnore
    public boolean hasWindowStartingWithAction() {
        return window.toLowerCase().startsWith("action");
    }

    @JsonIgnore
    public boolean isCancelable() {
        return !text.contains("cannot be canceled");
    }

    public PlayTiming getPlayTiming() {
        return playTiming == null ? PlayTiming.NONE : playTiming;
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, boolean includeFlavourText) {
        return getRepresentationEmbed(includeID, includeFlavourText, null);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, boolean includeFlavourText, Game game) {
        return getRepresentationEmbed(includeID, includeFlavourText, game, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(
            boolean includeID, boolean includeFlavourText, Game game, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();

        // TITLE
        String prefix = CardEmojis.getACEmoji(game) + (isWild(game) ? "" + CardEmojis.Event : "") + "__**";
        String suffix = "**__" + source.emoji();
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(localizedName(language)), nameLimit) + suffix);

        String cardText = displayText(game, language);
        String cardWindow = hasWildText(game) ? wildWildWindow : window;

        // DESCRIPTION
        if (notes == null) {
            eb.setDescription("\n***" + cardWindow + ":***\n" + cardText);
        } else {
            eb.setDescription("\n***" + cardWindow + ":***\n" + cardText + "\n-# [" + notes + "]");
        }
        if (automation != null) eb.appendDescription("\n" + automation.cardLine(automationNotes));

        // FLAVOUR TEXT
        if (includeFlavourText && getFlavorText().isPresent())
            eb.addField("", "*" + getFlavorText().get() + "*", true);

        // FOOTER
        StringBuilder footer = new StringBuilder();
        if (includeID)
            footer.append(Texts.getBean()
                    .render(
                            Msg.of("common.embed.cardSource")
                                    .with("id", String.valueOf(alias))
                                    .with("source", String.valueOf(source)),
                            language,
                            null));
        eb.setFooter(footer.toString());

        eb.setColor(Color.orange);
        return eb.build();
    }

    public boolean search(String searchString) {
        return alias.toLowerCase().contains(searchString)
                || name.toLowerCase().contains(searchString)
                || searchTags.contains(searchString);
    }

    public String getAutoCompleteName() {
        return name + " (" + source + ")";
    }

    public Optional<String> getFlavorText() {
        return Optional.ofNullable(flavorText);
    }

    public boolean isWild(Game game) {
        return (game != null) && affectedByWildWildGalaxy && game.isWildWildGalaxyMode();
    }

    private boolean hasWildText(Game game) {
        return (game != null)
                && affectedByWildWildGalaxy
                && game.isWildWildGalaxyMode()
                && wildWildText != null
                && wildWildWindow != null;
    }
}
