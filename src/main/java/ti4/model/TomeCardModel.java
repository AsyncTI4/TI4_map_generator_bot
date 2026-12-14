package ti4.model;

import java.awt.Color;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.FactionEmojis;

@Data
public class TomeCardModel implements ModelInterface, EmbeddableModel {
    private String alias;
    private String name;
    private String firstRoundText;
    private String text;
    private ComponentSource source;

    @Override
    public boolean isValid() {
        return alias != null && name != null && firstRoundText != null && text != null && source != null;
    }

    @Override
    public String getNameRepresentation() {
        return FactionEmojis.xyrix + " _" + name + "_";
    }

    @Override
    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(SupportedLanguage language) {
        return new EmbedBuilder()
                .setTitle(FactionEmojis.xyrix + " " + name)
                .setDescription(Texts.getBean()
                        .render(
                                Msg.of("common.embed.tome")
                                        .with("first", firstRoundText)
                                        .with("other", text),
                                language,
                                null))
                .setColor(new Color(95, 80, 44))
                .setFooter(alias)
                .build();
    }

    @Override
    public boolean search(String searchString) {
        String lowerCaseSearch = searchString.toLowerCase();
        return alias.toLowerCase().contains(lowerCaseSearch)
                || name.toLowerCase().contains(lowerCaseSearch)
                || firstRoundText.toLowerCase().contains(lowerCaseSearch)
                || text.toLowerCase().contains(lowerCaseSearch);
    }

    @Override
    public String getAutoCompleteName() {
        return name + " (" + source + ")";
    }
}
