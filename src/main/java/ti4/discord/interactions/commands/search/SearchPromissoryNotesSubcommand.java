package ti4.discord.interactions.commands.search;

import java.util.List;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.Source.ComponentSource;
import ti4.service.info.ComponentCards;

class SearchPromissoryNotesSubcommand extends SearchComponentModelSubcommand {

    public SearchPromissoryNotesSubcommand() {
        super(Constants.SEARCH_PROMISSORY_NOTES, "List all promissory notes the bot can use");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        SupportedLanguage language = Lang.of(event, null);
        String searchString = event.getOption(Constants.SEARCH, null, OptionMapping::getAsString);
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));

        if (Mapper.isValidPromissoryNote(searchString)) {
            MessageHelper.sendMessageToChannelWithEmbeds(
                    event.getChannel(),
                    "",
                    ComponentCards.promissoryNotes(List.of(searchString), ComponentCards.View.search(language)));
            return;
        }

        List<String> matches = Mapper.getPromissoryNotes().values().stream()
                .filter(model -> model.search(searchString, source))
                .map(PromissoryNoteModel::getAlias)
                .toList();
        List<MessageEmbed> messageEmbeds =
                ComponentCards.promissoryNotes(matches, ComponentCards.View.search(language));
        SearchHelper.sendSearchEmbedsToEventChannel(event, messageEmbeds);
    }
}
