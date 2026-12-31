package ti4.discord.interactions.buttons.handlers.objective;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.objectives.ScoreForOthersService;

@UtilityClass
class ScoreForOthersButtonHandler {

    @ButtonHandler(value = ScoreForOthersService.START, save = false)
    public static void offerPlayers(ButtonInteractionEvent event, Player player, Game game) {
        List<Button> buttons = ScoreForOthersService.getPlayerButtons(game, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, Msg.of("status.scoring.forOthers.noPlayers"), game);
            return;
        }
        MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                event, Msg.of("status.scoring.forOthers.choosePlayer").build(game), buttons);
    }

    @ButtonHandler(value = ScoreForOthersService.CHOOSE_PLAYER, save = false)
    public static void offerObjectives(ButtonInteractionEvent event, String buttonID, Game game) {
        ButtonHelper.deleteMessage(event);
        Player target = game.getPlayerFromColorOrFaction(
                StringUtils.removeStart(buttonID, ScoreForOthersService.CHOOSE_PLAYER));
        List<Button> buttons = target == null ? List.of() : ScoreForOthersService.getObjectiveButtons(game, target);
        if (buttons.isEmpty()) {
            sendUnavailable(event, game);
            return;
        }
        MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                event,
                Msg.of("status.scoring.forOthers.chooseObjective")
                        .withPlayer(target, PlayerForm.REPRESENTATION_NO_PING)
                        .build(game),
                buttons);
    }

    @ButtonHandler(ScoreForOthersService.CHOOSE_OBJECTIVE)
    public static void scoreObjective(ButtonInteractionEvent event, String buttonID, Player player, Game game) {
        ButtonHelper.deleteMessage(event);
        String choice = StringUtils.removeStart(buttonID, ScoreForOthersService.CHOOSE_OBJECTIVE);
        int objectiveIndex = Integer.parseInt(StringUtils.substringBefore(choice, "_"));
        Player target = game.getPlayerFromColorOrFaction(StringUtils.substringAfter(choice, "_"));
        if (target == null || !ScoreForOthersService.score(game, player, target, objectiveIndex)) {
            sendUnavailable(event, game);
        }
    }

    private static void sendUnavailable(ButtonInteractionEvent event, Game game) {
        MessageHelper.sendEphemeralMessageToEventChannel(event, Msg.of("status.scoring.forOthers.unavailable"), game);
    }
}
