package ti4.discord.interactions.commands.status;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class RemoveCustomPO extends GameStateSubcommand {

    public RemoveCustomPO() {
        super(Constants.REMOVE_CUSTOM, "Remove custom Public Objective", true, false);
        addOptions(new OptionData(OptionType.INTEGER, Constants.PO_ID, "Public Objective ID that is between ()")
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();

        OptionMapping option = event.getOption(Constants.PO_ID);
        if (option == null) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.choosePoToRemove"), game);
            return;
        }
        boolean removedCustomPO = game.removeCustomPO(option.getAsInt());
        if (!removedCustomPO) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.poNotFound"), game);
        }
    }
}
