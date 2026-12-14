package ti4.discord.interactions.buttons.handlers.agenda;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
public class AgendaTexts {

    public static SupportedLanguage lang(Player player) {
        return Lang.forCorrectChannel(player);
    }

    public static SupportedLanguage lang(Game game, Player player) {
        return player == null ? Lang.of(game) : Lang.forCorrectChannel(player);
    }

    public static String text(Msg msg, Player player) {
        return Texts.getBean().render(msg, lang(player), player.getGame());
    }

    public static String text(Msg msg, Game game) {
        return Texts.getBean().render(msg, Lang.of(game), game);
    }

    public static String text(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }

    public static Msg withPlayer(Msg msg, Player player, PlayerForm form) {
        return msg.with("player", Arg.player(player, form));
    }

    public static Msg withRaw(Msg msg, String name, String value) {
        return msg.with(name, Arg.raw(value));
    }

    public static void toGame(Game game, Msg msg) {
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msg, Lang.of(game), game);
    }

    public static void toChannel(MessageChannel channel, Game game, Msg msg) {
        MessageHelper.sendMessageToChannel(channel, msg, Lang.of(game), game);
    }
}
