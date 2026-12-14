package ti4.helpers;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
class ButtonHelperTexts {

    static String render(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }

    static void sendToCorrectChannel(Player player, Msg msg) {
        MessageHelper.sendMessageToCorrectChannel(player, msg);
    }

    static void sendToCorrectChannel(Player player, Msg msg, List<Button> buttons) {
        MessageHelper.sendMessageToCorrectChannelWithButtons(player, msg, buttons);
    }

    static void sendToCardsInfo(Player player, Msg msg) {
        MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msg, Lang.of(player), player.getGame());
    }

    static void sendToCardsInfo(Player player, Msg msg, List<Button> buttons) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), msg, Lang.of(player), player.getGame(), buttons);
    }

    static Arg.Value planetArg(String planet, Game game) {
        return Arg.raw(Helper.getPlanetRepresentation(planet, game));
    }

    static Arg.Value systemArg(Tile tile, Game game, Player player) {
        return Arg.raw(tile.getRepresentationForButtons(game, player));
    }

    static Arg.Value nameArg(Player player) {
        return Arg.raw(player.getRepresentation());
    }

    static Arg.Value unfoggedArg(Player player) {
        return Arg.raw(player.getRepresentationUnfogged());
    }

    static Arg.Value emojiOrColorArg(Player player) {
        return Arg.raw(player.getFactionEmojiOrColor());
    }

    static Arg.Value emojiArg(Player player) {
        return Arg.raw(player.getFactionEmoji());
    }
}
