package ti4.discord.interactions.commands.search;

import java.util.Comparator;
import java.util.List;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.model.UnitModel;
import ti4.service.info.ComponentCards;

class SearchUnitsSubcommand extends SearchComponentModelSubcommand {

    public SearchUnitsSubcommand() {
        super(Constants.SEARCH_UNITS, "List all units");
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.INCLUDE_ALIASES,
                "Set to true to also include common aliases, the ID, and source of the unit."));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        SupportedLanguage language = Lang.of(event, null);
        String searchString = event.getOption(Constants.SEARCH, null, OptionMapping::getAsString);
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));
        boolean includeAliases = event.getOption(Constants.INCLUDE_ALIASES, Boolean.FALSE, OptionMapping::getAsBoolean);

        if (Mapper.isValidUnit(searchString)) {
            MessageHelper.sendMessageToChannelWithEmbeds(
                    event.getChannel(),
                    "",
                    ComponentCards.unitIds(
                            List.of(searchString),
                            ComponentCards.View.search(language).withIncludeID(includeAliases)));
            return;
        }

        List<UnitModel> matches = Mapper.getUnits().values().stream()
                .filter(model -> model.search(searchString, source))
                .sorted(Comparator.comparing(UnitModel::getId))
                .toList();
        List<MessageEmbed> messageEmbeds = ComponentCards.units(matches, ComponentCards.View.search(language));
        SearchHelper.sendSearchEmbedsToEventChannel(event, messageEmbeds);
    }
}
