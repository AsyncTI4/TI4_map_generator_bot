package ti4.discord.interactions.commands.search;

import java.util.Comparator;
import java.util.List;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.function.Consumers;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.Source.ComponentSource;
import ti4.model.TileHelper;

class SearchPlanetsSubcommand extends SearchComponentModelSubcommand {

    public SearchPlanetsSubcommand() {
        super(Constants.SEARCH_PLANETS, "List all planets");
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.INCLUDE_ALIASES,
                "Set to true to also include common aliases, the ID, and source of the unit."));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String searchString = event.getOption(Constants.SEARCH, null, OptionMapping::getAsString);
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));
        SupportedLanguage language = Lang.of(event, null);
        boolean includeAliases = event.getOption(Constants.INCLUDE_ALIASES, Boolean.FALSE, OptionMapping::getAsBoolean);

        if (Mapper.isValidPlanet(searchString)) {
            event.getChannel()
                    .sendMessageEmbeds(Mapper.getPlanet(searchString).getRepresentationEmbed(includeAliases, language))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        List<MessageEmbed> messageEmbeds = TileHelper.getAllPlanetModels().stream()
                .filter(model -> model.search(searchString, source))
                .sorted(Comparator.comparing(PlanetModel::getId))
                .map(model -> model.getRepresentationEmbed(true, language))
                .toList();
        SearchHelper.sendSearchEmbedsToEventChannel(event, messageEmbeds);
    }
}
