package ti4.discord.interactions.commands.search;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.model.TechnologyModel;
import ti4.service.info.ComponentCards;

class SearchTechsSubcommand extends SearchComponentModelSubcommand {

    public SearchTechsSubcommand() {
        super(Constants.SEARCH_TECHS, "List all technologies the bot can use");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        SupportedLanguage language = Lang.of(event, null);
        String searchString = event.getOption(Constants.SEARCH, null, OptionMapping::getAsString);
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));

        if (Mapper.isValidTech(searchString)) {
            MessageHelper.sendMessageToChannelWithEmbeds(
                    event.getChannel(),
                    "",
                    ComponentCards.techs(List.of(searchString), ComponentCards.View.search(language)));
            return;
        }

        List<String> matches = Mapper.getTechs().values().stream()
                .sorted(TechnologyModel.sortByTechRequirements)
                .sorted(TechnologyModel.sortByType)
                .filter(model -> model.search(searchString, source))
                .map(TechnologyModel::getAlias)
                .toList();
        SearchHelper.sendSearchEmbedsToEventChannel(
                event, ComponentCards.techs(matches, ComponentCards.View.search(language)));
    }
}
