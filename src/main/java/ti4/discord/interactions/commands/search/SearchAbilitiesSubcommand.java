package ti4.discord.interactions.commands.search;

import java.util.List;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.AbilityModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.info.ComponentCards;

class SearchAbilitiesSubcommand extends SearchComponentModelSubcommand {

    public SearchAbilitiesSubcommand() {
        super(Constants.SEARCH_ABILITIES, "List all abilities");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        SupportedLanguage language = Lang.of(event, null);
        String searchString = event.getOption(Constants.SEARCH, null, OptionMapping::getAsString);
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));

        if (Mapper.isValidAbility(searchString)) {
            MessageHelper.sendMessageToChannelWithEmbeds(
                    event.getChannel(),
                    "",
                    ComponentCards.abilities(List.of(searchString), ComponentCards.View.search(language)));
            return;
        }

        List<String> matches = Mapper.getAbilities().values().stream()
                .filter(model -> model.search(searchString, source))
                .map(AbilityModel::getAlias)
                .toList();
        List<MessageEmbed> messageEmbeds = ComponentCards.abilities(matches, ComponentCards.View.search(language));
        SearchHelper.sendSearchEmbedsToEventChannel(event, messageEmbeds);
    }
}
