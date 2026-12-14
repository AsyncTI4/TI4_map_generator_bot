package ti4.model;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.Data;
import lombok.Getter;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import software.amazon.awssdk.utils.StringUtils;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Source.ComponentSource;

@Data
public class EventModel implements ModelInterface, EmbeddableModel {
    @Getter
    private String alias;

    @Getter
    private String name;

    private String category;
    private String categoryDescription;
    private String type;
    private String target;
    private String text;
    private String mapText;
    private String imageURL;
    private ComponentSource source;
    private List<String> searchTags = new ArrayList<>();

    public boolean isValid() {
        return alias != null && name != null && validateCategory() && type != null && text != null && source != null;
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

    public boolean staysInPlay() {
        return "permanent".equalsIgnoreCase(getCategoryDescription())
                || "temporary".equalsIgnoreCase(getCategoryDescription());
    }

    public String getNameRepresentation() {
        return "_" + name + "_ " + source.emoji();
    }

    private String getCategory() {
        return Optional.ofNullable(category).orElse("");
    }

    private String getCategoryDescription() {
        return Optional.ofNullable(categoryDescription).orElse("");
    }

    private String getType() {
        return Optional.ofNullable(type).orElse("");
    }

    public String getTarget() {
        return Optional.ofNullable(target).orElse("");
    }

    private String getText() {
        return Optional.ofNullable(text).orElse("");
    }

    public String getMapText() {
        return Optional.ofNullable(mapText).orElse(getText());
    }

    public String getRepresentation() {
        return getRepresentation(null);
    }

    public String getRepresentation(@Nullable Integer uniqueID) {
        StringBuilder sb = new StringBuilder();

        sb.append("**__");
        if (uniqueID != null) {
            sb.append("(").append(uniqueID).append(") - ");
        }
        sb.append(name).append("__** ");
        sb.append(source.emoji());
        sb.append('\n');

        sb.append("> **").append(type).append(":** *").append(target).append("*\n");
        if (!getText().isEmpty()) {
            String arg = getText().replace("For:", "**For:**");
            sb.append("> ").append(arg).append('\n');
        }

        return sb.toString();
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false, null);
    }

    public MessageEmbed getRepresentationEmbed(int numericalID) {
        return getRepresentationEmbed(false, numericalID);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, Integer numericalID) {
        return getRepresentationEmbed(includeID, numericalID, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, Integer numericalID, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();

        StringBuilder sb = new StringBuilder();
        if (numericalID != null) sb.append("(").append(numericalID).append(") ");
        sb.append("__**").append(name).append("**__").append(source.emoji());
        eb.setTitle(sb.toString());

        eb.setColor(Color.black);
        String heading = switch (getCategoryDescription()) {
            case "immediate" -> Texts.getBean().render(Msg.of("common.embed.event.immediate"), language, null);
            case "temporary" -> Texts.getBean().render(Msg.of("common.embed.event.temporary"), language, null);
            case "permanent" -> Texts.getBean().render(Msg.of("common.embed.event.permanent"), language, null);
            default -> StringUtils.capitalize(getCategoryDescription()) + " " + getType();
        };
        eb.addField(heading, getText(), false);
        if (includeID)
            eb.setFooter(Texts.getBean()
                    .render(
                            Msg.of("common.embed.source").with("id", alias).with("source", String.valueOf(source)),
                            language,
                            null));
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
