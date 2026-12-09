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

class ShufflePublicBack extends GameStateSubcommand {

    ShufflePublicBack() {
        super(Constants.SHUFFLE_OBJECTIVE_BACK, "Shuffle Public Objective back into deck", true, false);
        addOptions(new OptionData(OptionType.INTEGER, Constants.PO_ID, "Public Objective ID that is between ()")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        OptionMapping option = event.getOption(Constants.PO_ID);
        if (option == null) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.choosePoToShuffle"), game);
            return;
        }
        boolean shuffled = game.shuffleObjectiveBackIntoDeck(option.getAsInt());
        if (!shuffled) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.poNotFound"), game);
        } else {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("status.command.poShuffledBack").with("id", Arg.raw(String.valueOf(option.getAsInt()))),
                    game);
        }
    }
}
