package ti4.discord.interactions.buttons.handlers.other;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.service.button.ReactionService;
import ti4.service.game.StartPhaseService;
import ti4.service.player.StatusTokenGainService;

@UtilityClass
class ReactionButtonHandler {

    @ButtonHandler(Constants.GENERIC_BUTTON_ID_PREFIX)
    public static void reactToGenericButton(ButtonInteractionEvent event, Game game, Player player) {
        ReactionService.addReaction(event, game, player);
    }

    @ButtonHandler("pass_on_abilities")
    public static void passOnAbilities(ButtonInteractionEvent event, Game game, Player player) {
        if (StatusTokenGainService.refusesReadyForNextPhase(event, game, player)) return;
        ReactionService.addStatusDoneReaction(event, game, player, readyForNextPhaseText(game, player));
    }

    static String readyForNextPhaseText(Game game, Player player) {
        Msg msg = Msg.of("status.end.readyFor.reaction").with("phase", StartPhaseService.statusEndNextPhase(game));
        return msg.build(Lang.of(player));
    }
}
