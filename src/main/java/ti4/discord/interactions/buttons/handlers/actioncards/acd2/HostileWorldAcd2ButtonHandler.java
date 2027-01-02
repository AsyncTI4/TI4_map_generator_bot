package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.DiceHelper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

@UtilityClass
class HostileWorldAcd2ButtonHandler {

    @ButtonHandler("resolveHostileWorld")
    public static void resolveHostileWorld(Player player, Game game, ButtonInteractionEvent event) {
        List<DiceHelper.Die> rolls = DiceHelper.rollDice(6, 3);
        int hits = DiceHelper.countSuccesses(rolls);
        String activeSystem = game.getActiveSystem();
        boolean hasActiveSystem = activeSystem != null && !activeSystem.isEmpty();
        String message = Msg.of("ac.hostileWorldAcd2.rolled")
                .withPlayer(player)
                .with("dice", DiceHelper.formatDiceOutput(rolls))
                .with("quip", getHostileWorldLoreQuip(hits))
                .with("manualHits", Arg.yesNo(hits > 0 && !hasActiveSystem))
                .build(game);
        if (hits > 0 && hasActiveSystem) {
            List<Button> buttons = List.of(Buttons.red(
                    "getDamageButtons_" + activeSystem + "_groundcombat",
                    Msg.of("combat.hits.assign.button").with("count", hits),
                    game));
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static Msg getHostileWorldLoreQuip(int hits) {
        return switch (hits) {
            case 0 -> Msg.of("ac.hostileWorldAcd2.quip.wind");
            case 1 -> Msg.of("ac.hostileWorldAcd2.quip.lawn");
            case 2 -> Msg.of("ac.hostileWorldAcd2.quip.firstStep");
            default -> Msg.of("ac.hostileWorldAcd2.quip.mordor");
        };
    }
}
