package ti4.discord.interactions.commands.search;

import java.util.List;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.apache.commons.lang3.function.Consumers;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.logging.BotLogger;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;

class SearchEventsSubcommand extends SearchComponentModelSubcommand {

    public SearchEventsSubcommand() {
        super(Constants.SEARCH_EVENTS, "List all events the bot can use");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        var language = Lang.of(event, null);
        String searchString = event.getOption(Constants.SEARCH, null, OptionMapping::getAsString);
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));

        if (Mapper.isValidEvent(searchString)) {
            event.getChannel()
                    .sendMessageEmbeds(Mapper.getEvent(searchString).getRepresentationEmbed(true, null, language))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        List<MessageEmbed> messageEmbeds = Mapper.getEvents().values().stream()
                .filter(model -> model.search(searchString, source))
                .map(model -> model.getRepresentationEmbed(true, null, language))
                .toList();
        SearchHelper.sendSearchEmbedsToEventChannel(event, messageEmbeds);
    }
}
