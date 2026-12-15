package ti4.discord.interactions.commands.search;

import java.util.Comparator;
import java.util.List;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.Subcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.model.UnitModel;
import ti4.service.info.ComponentCards;

class SearchMonumentsSubcommand extends Subcommand {

    SearchMonumentsSubcommand() {
        super(Constants.SEARCH_MONUMENTS, "List all monuments");
        addOptions(new OptionData(OptionType.STRING, Constants.SOURCE, "Limit results to a specific source.")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));
        List<UnitModel> monuments = Mapper.getUnits().values().stream()
                .filter(UnitModel::getIsMonument)
                .filter(monument -> source == null || source == monument.getSecondarySource())
                .sorted(Comparator.comparing(UnitModel::getId))
                .toList();
        List<MessageEmbed> messageEmbeds =
                ComponentCards.units(monuments, ComponentCards.View.search(Lang.of(event, null)));
        SearchHelper.sendSearchEmbedsToEventChannel(event, messageEmbeds);
    }
}
