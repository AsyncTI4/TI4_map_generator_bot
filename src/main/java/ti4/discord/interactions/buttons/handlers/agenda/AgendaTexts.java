package ti4.discord.interactions.buttons.handlers.agenda;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import ti4.game.Game;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
public class AgendaTexts {

    public static void toGame(Game game, Msg msg) {
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msg, game);
    }

    public static void toChannel(MessageChannel channel, Game game, Msg msg) {
        MessageHelper.sendMessageToChannel(channel, msg, game);
    }
}
