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
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;

class SearchFactionsSubcommand extends SearchComponentModelSubcommand {

    private static final String INCLUDE_LORE = "include_lore";

    public SearchFactionsSubcommand() {
        super(Constants.SEARCH_FACTIONS, "List all factions the bot can use");
        addOptions(new OptionData(
                OptionType.BOOLEAN, INCLUDE_LORE, "Also show the lore of the faction. Needs a single faction."));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        SupportedLanguage language = Lang.of(event, null);
        String searchString = event.getOption(Constants.SEARCH, null, OptionMapping::getAsString);
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));

        if (Mapper.isValidFaction(searchString)) {
            event.getChannel()
                    .sendMessageEmbeds(Mapper.getFaction(searchString).getRepresentationEmbed(true, false, language))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            if (event.getOption(INCLUDE_LORE, false, OptionMapping::getAsBoolean)) {
                Mapper.getFaction(searchString)
                        .loreEmbeds(language)
                        .forEach(embed -> event.getChannel()
                                .sendMessageEmbeds(embed)
                                .queue(Consumers.nop(), BotLogger::catchRestError));
            }
            return;
        }

        List<MessageEmbed> messageEmbeds = Mapper.getFactionsValues().stream()
                .filter(model -> model.search(searchString, source))
                .sorted(Comparator.comparing(FactionModel::getAlias))
                .map(model -> model.getRepresentationEmbed(true, false, language))
                .toList();
        SearchHelper.sendSearchEmbedsToEventChannel(event, messageEmbeds);
    }
}
