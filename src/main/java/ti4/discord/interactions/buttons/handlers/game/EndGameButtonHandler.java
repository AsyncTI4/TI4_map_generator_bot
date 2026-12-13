package ti4.discord.interactions.buttons.handlers.game;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.game.EndGameService;
import ti4.service.game.EndedGameScoringGuardService;

@UtilityClass
class EndGameButtonHandler {

    @ButtonHandler("gameEnd")
    public static void gameEnd(ButtonInteractionEvent event, Game game) {
        if (refusedBecauseAlreadyEnded(event, game)) return;
        EndGameService.secondHalfOfGameEnd(event, game, true, true, false);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(EndGameService.MOST_POINTS_END_GAME_BUTTON_ID)
    public static void gameEndWithMostPointsWinner(ButtonInteractionEvent event, Game game) {
        if (refusedBecauseAlreadyEnded(event, game)) return;
        EndGameService.recordMostPointsWinner(game, event.getMessageChannel());
        gameEnd(event, game);
    }

    private static boolean refusedBecauseAlreadyEnded(ButtonInteractionEvent event, Game game) {
        if (!game.isHasEnded()) return false;
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.gameEnd.already"), Lang.of(game), game));
        return true;
    }

    @ButtonHandler("gameEndConfirmation")
    public static void gameEndConfirmation(ButtonInteractionEvent event, Game game) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red("gameEnd", Msg.of("common.gameEnd.confirm.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Texts.getBean().render(Msg.of("common.gameEnd.confirm"), Lang.of(game), game),
                buttons);
    }

    @ButtonHandler(EndedGameScoringGuardService.CONTINUE_PLAYING_BUTTON_ID)
    public static void continuePlayingAfterEnd(ButtonInteractionEvent event, Game game) {
        game.reopen();
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.gameEnd.reopen"), Lang.of(game), game));
        ButtonHelper.deleteMessage(event);
    }
}
