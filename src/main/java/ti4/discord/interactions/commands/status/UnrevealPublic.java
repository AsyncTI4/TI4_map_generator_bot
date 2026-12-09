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

class UnrevealPublic extends GameStateSubcommand {

    UnrevealPublic() {
        super(Constants.UNREVEAL_OBJECTIVE, "Unreveal a Public Objective", true, false);
        addOptions(new OptionData(OptionType.INTEGER, Constants.PO_ID, "Public Objective ID that is between ()")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        OptionMapping option = event.getOption(Constants.PO_ID);
        if (option == null) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.choosePoToUnreveal"), game);
            return;
        }

        boolean unrevealed = game.unrevealPublicObjective(option.getAsInt());
        if (!unrevealed) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.poNotFound"), game);
        } else {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("status.command.poUnrevealed").with("id", Arg.raw(String.valueOf(option.getAsInt()))),
                    game);
        }
    }
}
