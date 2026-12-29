package ti4.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.Data;
import lombok.Getter;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import ti4.helpers.Constants;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.TI4Emoji;

@Data
public class AgendaModel implements ModelInterface, EmbeddableModel {
    @Getter
    private String alias;

    @Getter
    private String name;

    private String category;
    private String categoryDescription;
    private String type;
    private String target;
    private String text1;
    private String text2;
    private String notes;
    private String forEmoji;
    private String againstEmoji;
    private String mapText;
    private String imageURL;
    private ComponentSource source;
    private List<String> searchTags = new ArrayList<>();

    public boolean isValid() {
        return alias != null && name != null && validateCategory() && type != null && text1 != null && source != null;
    }

    private boolean validateCategory() {
        switch (getCategory()) {
            case "faction" -> {
                return Mapper.isValidFaction(getCategoryDescription());
            }
            case "event" -> {
                return Stream.of("immediate", "permanent", "temporary")
                        .anyMatch(s -> s.equalsIgnoreCase(getCategoryDescription()));
            }
            default -> {
                return true;
            }
        }
    }

    public String getNameRepresentation() {
        return getEmoji() + " _" + name + "_ " + source.emoji();
    }

    @JsonIgnore
    public TI4Emoji getEmoji() {
        return switch (getCategory()) {
            case "edict" -> FactionEmojis.Mahact;
            default -> CardEmojis.Agenda;
        };
    }

    private String getCategory() {
        return Optional.ofNullable(category).orElse("");
    }

    private String getCategoryDescription() {
        return Optional.ofNullable(categoryDescription).orElse("");
    }

    public String getType() {
        return Optional.ofNullable(type).orElse("");
    }

    public String getTarget() {
        return Optional.ofNullable(target).orElse("");
    }

    public String getText1() {
        return Optional.ofNullable(text1).orElse("");
    }

    public String getText2() {
        return Optional.ofNullable(text2).orElse("");
    }

    public String getForEmoji() {
        return Optional.ofNullable(forEmoji).orElse("👍");
    }

    public String getAgainstEmoji() {
        return Optional.ofNullable(againstEmoji).orElse("👎");
    }

    public String getMapText() {
        return Optional.ofNullable(mapText).orElse("");
    }

    public String localizedMapText(SupportedLanguage language) {
        String translated = Mapper.getLocalizedText().field(ModelType.AGENDA, alias, "text1", null, language);
        return translated == null ? getMapText() : translated.replace('\n', ' ');
    }

    public String footnote() {
        return switch (alias) {
            case "mutiny" ->
                "Use this command to add the objective: `/status po_add_custom public_name:Mutiny public_vp_worth:1`\n";
            case "seed_empire" ->
                "Use this command to add the objective: `/status po_add_custom public_name:Seed of an Empire public_vp_worth:1`\n";
            case "censure" ->
                "Use this command to add the objective: `/status po_add_custom public_name:Political Censure public_vp_worth:1`\n";
            case Constants.VOICE_OF_THE_COUNCIL_ID ->
                "Use this command to change the electee: `/homebrew omegaphase elect_voice_of_the_council`\n";
            default -> null;
        };
    }

    private String localizedTarget(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.AGENDA, alias, "target", String.valueOf(target), language);
    }

    public String localizedNotes(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.AGENDA, alias, "notes", notes, language);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.AGENDA, alias, "name", name, language);
    }

    public String getRepresentation(@Nullable Integer uniqueID) {
        return getRepresentation(uniqueID, SupportedLanguage.EN);
    }

    public String getRepresentation(@Nullable Integer uniqueID, SupportedLanguage language) {
        StringBuilder sb = new StringBuilder();

        sb.append("**__");
        if (uniqueID != null) {
            sb.append("(").append(uniqueID).append(") - ");
        }
        sb.append(localizedName(language)).append("__** ");
        sb.append(source.emoji());
        sb.append('\n');

        sb.append("> ")
                .append(heading(String.valueOf(type), localizedTarget(language), language))
                .append('\n');
        if (!getText1().isEmpty()) {
            sb.append("> ").append(displayText1(language, "**")).append('\n');
        }
        if (!getText2().isEmpty()) {
            sb.append("> ").append(displayText2(language, "**")).append('\n');
        }
        if (notes != null) {
            sb.append("> -# [").append(localizedNotes(language)).append("]\n");
        }
        if (footnote() != null) sb.append(footnote());

        return sb.toString();
    }

    public boolean displayElectedFaction() {
        return target.contains("Elect Player");
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID) {
        return getRepresentationEmbed(includeID, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(SupportedLanguage language) {
        return getRepresentationEmbed(false, language);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();
        String prefix = getEmoji() + "__";
        String suffix = "__" + source.emoji();
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        String name = StringUtils.defaultString(localizedName(language));
        eb.setTitle(prefix + StringUtils.abbreviate(name, nameLimit) + suffix, null);
        switch (getCategory()) {
            case "edict" -> eb.setColor(Color.yellow);
            default -> eb.setColor(Color.blue);
        }

        // DESCRIPTION
        StringBuilder text = new StringBuilder(heading(getType(), localizedTarget(language), language)).append('\n');
        if (!getText1().isEmpty()) {
            text.append(displayText1(language, "__**")).append('\n');
        }
        if (!getText2().isEmpty()) {
            text.append(displayText2(language, "__**")).append('\n');
        }
        if (notes != null) {
            text.append("-# [").append(localizedNotes(language)).append("]\n");
        }
        eb.setDescription(text.toString());

        if (includeID)
            eb.setFooter(Msg.of("common.embed.source")
                    .with("id", alias)
                    .with("source", String.valueOf(source))
                    .build(language));
        return eb.build();
    }

    private String displayText1(SupportedLanguage language, String bold) {
        return displayOutcome(getText1(), "text1", "For:", "agenda.card.for", language, bold);
    }

    private String displayText2(SupportedLanguage language, String bold) {
        return displayOutcome(getText2(), "text2", "Against:", "agenda.card.against", language, bold);
    }

    private String displayOutcome(
            String english, String field, String label, String labelKey, SupportedLanguage language, String bold) {
        String closing = new StringBuilder(bold).reverse().toString();
        String translated = Mapper.getLocalizedText().field(ModelType.AGENDA, alias, field, null, language);
        if (translated == null) {
            return english.replace(label, bold + label + closing);
        }
        if (!english.startsWith(label)) {
            return translated;
        }
        return bold + Msg.of(labelKey).build(language) + closing + " " + translated;
    }

    private static String heading(String type, String target, SupportedLanguage language) {
        String typeKey = type.toLowerCase(Locale.ROOT).replace(' ', '_');
        String targetKey = target.toLowerCase(Locale.ROOT).replace('/', '_').replace(' ', '_');
        return Texts.getBean()
                .format(
                        "agenda.card.heading",
                        Map.of("typeKey", typeKey, "targetKey", targetKey, "type", type, "target", target),
                        language);
    }

    public static MessageEmbed agendaIsInSomeonesHandEmbed() {
        return agendaIsInSomeonesHandEmbed(SupportedLanguage.EN);
    }

    public static MessageEmbed agendaIsInSomeonesHandEmbed(SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();
        Texts texts = Texts.getBean();
        String name = texts.format("agenda.card.hiddenTitle", null, language);
        eb.setTitle(CardEmojis.Agenda + "__" + name + "__", null);
        eb.setColor(Color.blue);

        // DESCRIPTION
        eb.setDescription(texts.format("agenda.card.hiddenDescription", null, language));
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
