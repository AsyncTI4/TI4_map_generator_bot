package ti4.discord.interactions.buttons.handlers.planet;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;

@UtilityClass
class PrismButtonHandler {

    @ButtonHandler("newPrism@")
    public static void newPrismPart2(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String techOut = buttonID.split("@")[1];
        player.purgeTech(techOut);
        TechnologyModel techM1 = Mapper.getTech(techOut);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("planet.prism.purged")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("tech", techM1.getNameRepresentation())
                        .build(game));
        MessageHelper.sendMessageToChannelWithButton(
                event.getMessageChannel(),
                Msg.of("planet.prism.chooseTech")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("count", techM1.getRequirements().orElse("").length())
                        .build(game),
                Buttons.getAFreeTech(Lang.of(game)));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
        TurnMessages.sendEndTurnPrompt(
                event.getChannel(), player, TurnMessages.endTurnPromptAnotherAction(), systemButtons);
    }
}
