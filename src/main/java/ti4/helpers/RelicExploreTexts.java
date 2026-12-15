package ti4.helpers;

import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;

@UtilityClass
public class RelicExploreTexts {

    public static SupportedLanguage lang(Player player) {
        return Lang.forCorrectChannel(player);
    }

    public static String text(Msg msg, Player player) {
        return msg.build(lang(player));
    }

    public static String text(Msg msg, Game game) {
        return msg.build(game);
    }

    public static Msg withPlayer(Msg msg, Player player, PlayerForm form) {
        return msg.with("player", Arg.player(player, form));
    }

    public static Msg withRaw(Msg msg, String name, String value) {
        return msg.with(name, Arg.raw(value));
    }
}
