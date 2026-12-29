package ti4.model;

import java.util.Optional;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import ti4.i18n.ModelType;
import ti4.i18n.SupportedLanguage;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.FactionEmojis;

@Data
public class GenericCardModel implements ModelInterface, EmbeddableModel {
    public enum CardType {
        plot,
        trap
    }

    String alias;
    String name;
    String text;
    private String notes;
    CardType cardType;
    ComponentSource source;
    private String homebrewReplacesID;

    public boolean isValid() {
        return alias != null && name != null && text != null && cardType != null && source != null;
    }

    public Optional<String> getHomebrewReplacesID() {
        return Optional.ofNullable(homebrewReplacesID);
    }

    public String autoCompleteString() {
        return alias + ": " + name + " [" + source.toString() + "]";
    }

    public String getAutoCompleteName() {
        return alias + ": " + name + " [" + source.toString() + "]";
    }

    public boolean search(String searchString) {
        searchString = searchString.toLowerCase();
        return alias.toLowerCase().contains(searchString)
                || name.toLowerCase().contains(searchString)
                || cardType.toString().contains(searchString);
    }

    public String localizedNotes(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.GENERIC_CARD, alias, "notes", notes, language);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.GENERIC_CARD, alias, "name", name, language);
    }

    public String localizedText(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.GENERIC_CARD, alias, "text", text, language);
    }

    public String getNameRepresentation() {
        return getNameRepresentation(SupportedLanguage.EN);
    }

    public String getNameRepresentation(SupportedLanguage language) {
        return cardTypeEmoji() + " _" + localizedName(language) + "_";
    }

    public String getRepresentation() {
        return getRepresentation(SupportedLanguage.EN);
    }

    public String getRepresentation(SupportedLanguage language) {
        StringBuilder sb = new StringBuilder();
        String cardEmojis = cardTypeEmoji();

        sb.append(cardEmojis).append(" **__").append(localizedName(language)).append("__**");
        sb.append("> ").append(localizedText(language));
        if (notes != null) {
            sb.append("\n> -# [").append(localizedNotes(language)).append("]");
        }
        return sb.toString();
    }

    private String cardTypeEmoji() {
        return switch (cardType) {
            case trap -> FactionEmojis.lizho.toString();
            case plot -> FactionEmojis.Firma_Obs.toString();
        };
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();
        String title = cardTypeEmoji() + " " + localizedName(language);
        eb.setTitle(title);
        eb.setAuthor(cardType.toString());
        eb.setDescription(localizedText(language));
        if (notes != null) {
            eb.setDescription(localizedText(language) + "\n-# [" + localizedNotes(language) + "]");
        }
        eb.setFooter(alias);
        return eb.build();
    }
}
