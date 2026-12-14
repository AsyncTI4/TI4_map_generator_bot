package ti4.service.game;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
public class EndedGameScoringGuardService {

    public static final String CONTINUE_PLAYING_BUTTON_ID = "continuePlayingAfterEnd";

    public static boolean sendPromptIfGameEnded(Game game, MessageChannel channel) {
        if (!game.isHasEnded()) {
            return false;
        }
        if (game.getHighestScore() < game.getVp()) {
            game.reopen();
            return false;
        }
        if (channel != null) {
            MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                    channel,
                    Texts.getBean().render(Msg.of("setup.endedGame.blocked"), Lang.of(game), game),
                    getButtons(game));
        }
        return true;
    }

    static List<Button> getButtons() {
        return getButtons(null);
    }

    static List<Button> getButtons(Game game) {
        return List.of(
                Buttons.green(CONTINUE_PLAYING_BUTTON_ID, Msg.of("setup.endedGame.continue.button"), Lang.of(game)),
                Buttons.gray(
                        "deleteButtons",
                        Msg.of("setup.endedGameScoringGuard.deleteTheseButtons.button"),
                        Lang.of(game)));
    }
}
