package ti4.discord.interactions.commands.status;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.objectives.CustomObjective;

class AddCustomPO extends GameStateSubcommand {

    AddCustomPO() {
        super(
                Constants.ADD_CUSTOM,
                "Add a custom public objective (as a arbitrary source of victory points)",
                true,
                false);
        addOptions(new OptionData(OptionType.STRING, Constants.PO_NAME, "Public objective name").setRequired(true));
        addOptions(new OptionData(
                        OptionType.INTEGER, Constants.PO_VP_WORTH, "Victory points the public objective is worth")
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();

        OptionMapping poNameOption = event.getOption(Constants.PO_NAME);
        if (poNameOption == null || poNameOption.getName().trim().isEmpty()) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.customPo.noName"), game);
            return;
        }

        if (poNameOption.getName().contains(",") || poNameOption.getName().contains(";")) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.customPo.badCharacters"), game);
            return;
        }
        OptionMapping vpOption = event.getOption(Constants.PO_VP_WORTH);
        if (vpOption == null || vpOption.getName().trim().isEmpty()) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.customPo.noName"), game);
            return;
        }
        String poName = poNameOption.getAsString();
        if (poName.contains(",")) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.customPo.badCharacters"), game);
            return;
        }
        int vp = vpOption.getAsInt();

        Integer poIndex = CustomObjective.fromKey(poName)
                .map(objective -> game.addCustomPO(objective, vp))
                .orElseGet(() -> game.addCustomPO(poName, vp));
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("status.command.customPo.added")
                        .with("index", Arg.raw(String.valueOf(poIndex)))
                        .with("name", Arg.raw(poName)),
                game);
    }
}
