package ti4.discord.interactions.commands.search;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.BreakthroughModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.info.ComponentCards;

class SearchBreakthroughs extends SearchComponentModelSubcommand {

    SearchBreakthroughs() {
        super(Constants.SEARCH_BREAKTHROUGHS, "List all breakthroughs the bot can use");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String searchString = event.getOption(Constants.SEARCH, null, OptionMapping::getAsString);
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));

        SupportedLanguage language = Lang.of(event, null);
        if (Mapper.isValidBreakthrough(searchString)) {
            MessageHelper.sendMessageToChannelWithEmbeds(
                    event.getChannel(),
                    "",
                    ComponentCards.breakthroughs(
                            List.of(Mapper.getBreakthrough(searchString)), ComponentCards.View.search(language)));
            return;
        }

        List<BreakthroughModel> matches = Mapper.getBreakthroughs().values().stream()
                .filter(model -> model.search(searchString, source))
                .toList();
        SearchHelper.sendSearchEmbedsToEventChannel(
                event, ComponentCards.breakthroughs(matches, ComponentCards.View.search(language)));
    }
}
