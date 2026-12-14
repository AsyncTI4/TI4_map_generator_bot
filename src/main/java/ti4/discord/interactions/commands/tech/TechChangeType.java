package ti4.discord.interactions.commands.tech;

import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.AliasHandler;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;

class TechChangeType extends GameStateSubcommand {

    public TechChangeType() {
        super(Constants.CHANGE_TYPE, "Change what color a technology displays as", true, false);
        addOptions(new OptionData(OptionType.STRING, Constants.TECH, "Technology")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TECH_TYPE, "The type you're setting the technology to")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TECH2, "2nd technology").setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TECH3, "3rd technology").setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TECH4, "4th technology").setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        parseParameter(event, event.getOption(Constants.TECH), event.getOption(Constants.TECH_TYPE), game);
        parseParameter(event, event.getOption(Constants.TECH2), event.getOption(Constants.TECH_TYPE), game);
        parseParameter(event, event.getOption(Constants.TECH3), event.getOption(Constants.TECH_TYPE), game);
        parseParameter(event, event.getOption(Constants.TECH4), event.getOption(Constants.TECH_TYPE), game);
    }

    private static void parseParameter(
            SlashCommandInteractionEvent event, OptionMapping techOption, OptionMapping techType, Game game) {
        if (techOption == null || techType == null) {
            return;
        }

        String techID = AliasHandler.resolveTech(techOption.getAsString());
        if (Mapper.isValidTech(techID)) {
            game.setStoredValue("colorChange" + techID, techType.getAsString());
            return;
        }

        Map<String, TechnologyModel> techs = Mapper.getTechs();
        List<String> possibleTechs = techs.entrySet().stream()
                .filter(value -> value.getValue().getName().toLowerCase().contains(techID))
                .map(Map.Entry::getKey)
                .toList();
        if (possibleTechs.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.techMissing"), Lang.of(game), game));
            return;
        }
        if (possibleTechs.size() > 1) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.techMultiple"), Lang.of(game), game));
            return;
        }
        game.setStoredValue("colorChange" + techID, techType.getAsString());
    }
}
