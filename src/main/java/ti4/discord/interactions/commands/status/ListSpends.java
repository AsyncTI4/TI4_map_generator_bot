package ti4.discord.interactions.commands.status;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class ListSpends extends GameStateSubcommand {

    public ListSpends() {
        super(Constants.SPENDS, "List value of plastic and tokens gained by players this game", false, false);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        if (FoWHelper.isPrivateGame(event)) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.notInFogPrivate"), game);
            return;
        }

        StringBuilder message = new StringBuilder();
        message.append("**__Total Spends in ").append(game.getName());
        if (!game.getCustomName().isEmpty()) {
            message.append(" - ").append(game.getCustomName());
        }
        message.append("__**");

        for (Player player : game.getPlayers().values()) {
            if (!player.isRealPlayer()) continue;
            String turnString = playerSpends(player);
            message.append('\n').append(turnString);
        }

        MessageHelper.replyToMessage(event, message.toString());
    }

    private static String playerSpends(Player player) {
        return "> " + player.getUserName() + ": " + player.getTotalExpenses()
                + " total combined influence and resources spend collectively on units built and command tokens gained.";
    }
}
