package ti4.discord.interactions.commands.tech;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.AliasHandler;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.leader.CommanderUnlockCheckService;

abstract class TechAddRemove extends GameStateSubcommand {

    TechAddRemove(String id, String description) {
        super(id, description, true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.TECH, "Technology")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TECH2, "2nd technology").setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TECH3, "3rd technology").setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TECH4, "4th technology").setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color with the technology")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();

        parseParameter(event, player, event.getOption(Constants.TECH));
        parseParameter(event, player, event.getOption(Constants.TECH2));
        parseParameter(event, player, event.getOption(Constants.TECH3));
        parseParameter(event, player, event.getOption(Constants.TECH4));

        CommanderUnlockCheckService.checkPlayer(player, "nekro", "netrunners", "jolnar");
    }

    private void parseParameter(SlashCommandInteractionEvent event, Player player, OptionMapping techOption) {
        if (techOption != null) {
            String techID = AliasHandler.resolveTech(techOption.getAsString());
            if (Mapper.isValidTech(techID)) {
                doAction(player, techID, event);
            } else {
                Map<String, TechnologyModel> techs = Mapper.getTechs();
                List<String> possibleTechs = techs.entrySet().stream()
                        .filter(value ->
                                value.getValue().getName().toLowerCase().contains(techID))
                        .map(Map.Entry::getKey)
                        .toList();
                List<String> mutableList = new ArrayList<>(possibleTechs);
                if (possibleTechs.isEmpty()) {
                    for (String tech : player.getTechs()) {
                        if (tech.equalsIgnoreCase(techID)) {
                            mutableList.add(techID);
                        }
                    }
                }
                if (mutableList.isEmpty()) {
                    MessageHelper.sendMessageToEventChannel(
                            event,
                            Texts.getBean()
                                    .render(
                                            Msg.of("common.game.techMissing"),
                                            Lang.of(player.getGame()),
                                            player.getGame()));
                    return;
                } else if (mutableList.size() > 1) {
                    MessageHelper.sendMessageToEventChannel(
                            event,
                            Texts.getBean()
                                    .render(
                                            Msg.of("common.game.techMultiple"),
                                            Lang.of(player.getGame()),
                                            player.getGame()));
                    return;
                }
                doAction(player, mutableList.getFirst(), event);
            }
        }
    }

    protected abstract void doAction(Player player, String techID, SlashCommandInteractionEvent event);
}
