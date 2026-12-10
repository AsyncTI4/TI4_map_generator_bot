package ti4.discord.interactions.commands.search;

import java.util.List;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.apache.commons.lang3.function.Consumers;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.model.Mapper;
import ti4.model.SecretObjectiveModel;
import ti4.model.Source.ComponentSource;

class SearchSecretObjectivesSubcommand extends SearchComponentModelSubcommand {

    public SearchSecretObjectivesSubcommand() {
        super(Constants.SEARCH_SECRET_OBJECTIVES, "List all secret objectives the bot can use");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        SupportedLanguage language = Lang.of(event, null);
        String searchString = event.getOption(Constants.SEARCH, null, OptionMapping::getAsString);
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));

        if (Mapper.isValidSecretObjective(searchString)) {
            event.getChannel()
                    .sendMessageEmbeds(Mapper.getSecretObjective(searchString).getRepresentationEmbed(true, language))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        List<MessageEmbed> messageEmbeds = Mapper.getSecretObjectives().values().stream()
                .sorted(SecretObjectiveModel.sortByPointsAndName)
                .filter(model -> model.search(searchString, source))
                .map(model -> model.getRepresentationEmbed(true, language))
                .toList();
        SearchHelper.sendSearchEmbedsToEventChannel(event, messageEmbeds);
    }
}
