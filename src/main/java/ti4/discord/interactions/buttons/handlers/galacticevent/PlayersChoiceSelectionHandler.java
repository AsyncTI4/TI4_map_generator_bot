package ti4.discord.interactions.buttons.handlers.galacticevent;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.SelectionHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.service.option.PlayersChoiceEventService;

@UtilityClass
class PlayersChoiceSelectionHandler {

    @SelectionHandler(PlayersChoiceEventService.PICK_SELECT)
    static void pick(StringSelectInteractionEvent event, Game game, Player player) {
        if (event.getValues().isEmpty()) return;
        String reply = PlayersChoiceEventService.recordPick(
                game, player, event.getValues().getFirst());
        MessageHelper.sendEphemeralMessageToEventChannel(event, reply);
    }

    @ButtonHandler(PlayersChoiceEventService.PICK_RANDOM)
    static void pickRandom(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendEphemeralMessageToEventChannel(
                event, PlayersChoiceEventService.recordRandomPick(game, player));
    }
}
