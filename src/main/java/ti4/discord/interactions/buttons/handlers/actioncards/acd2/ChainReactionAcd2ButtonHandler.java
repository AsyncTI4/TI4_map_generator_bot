package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.DiceHelper;
import ti4.helpers.RandomHelper;
import ti4.i18n.Arg;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

@UtilityClass
class ChainReactionAcd2ButtonHandler {

    @ButtonHandler("resolveChainReaction")
    public static void resolveChainReaction(Player player, ButtonInteractionEvent event) {
        List<Button> combatValueButtons = new ArrayList<>();
        for (int combatValue = 1; combatValue <= 10; combatValue++) {
            combatValueButtons.add(
                    Buttons.gray("resolveChainReactionAt_" + combatValue, Integer.toString(combatValue)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("ac.chainReactionAcd2.chooseCombatValue")
                        .withPlayer(player)
                        .build(player.getGame()),
                combatValueButtons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("resolveChainReactionAt_")
    public static void resolveChainReactionAt(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String combatValueText = buttonID.replace("resolveChainReactionAt_", "");
        int combatValue;
        try {
            combatValue = Integer.parseInt(combatValueText);
        } catch (NumberFormatException e) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("ac.effect.combat").with("card", Arg.model(ModelType.ACTION_CARD, "chain_reaction")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (combatValue < 1 || combatValue > 10) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("ac.effect.combat").with("card", Arg.model(ModelType.ACTION_CARD, "chain_reaction")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        int hits = 0;
        int pendingRolls = 3;
        List<DiceHelper.Die> rolls = new ArrayList<>();
        while (pendingRolls > 0 && hits < 3) {
            pendingRolls--;
            DiceHelper.Die roll = new DiceHelper.Die(combatValue);
            rolls.add(roll);
            if (roll.isSuccess()) {
                hits++;
                if (hits < 3) {
                    pendingRolls++;
                }
            }
        }

        String activeSystem = game.getActiveSystem();
        boolean hasActiveSystem = activeSystem != null && !activeSystem.isEmpty();
        String message = Msg.of("ac.chainReactionAcd2.rolled")
                .withPlayer(player)
                .with("combatValue", combatValue)
                .with("dice", DiceHelper.formatDiceOutput(rolls))
                .with("maximum", Arg.yesNo(hits == 3))
                .with("quip", getChainReactionLoreQuip(hits))
                .with("manualHits", Arg.yesNo(hits > 0 && !hasActiveSystem))
                .build(game);
        if (hits > 0 && hasActiveSystem) {
            List<Button> buttons = List.of(Buttons.red(
                    "getDamageButtons_" + activeSystem + "_spacecombat",
                    Msg.of("combat.hits.assign.button").with("count", hits),
                    game));
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
            ButtonHelper.deleteMessage(event);
            return;
        }

        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    private static Msg getChainReactionLoreQuip(int hits) {
        List<Msg> quips = switch (hits) {
            case 0 -> List.of(Msg.of("ac.chainReactionAcd2.quip.kaboom"));
            case 1 -> List.of(Msg.of("ac.chainReactionAcd2.quip.pow"), Msg.of("ac.chainReactionAcd2.quip.bangZoom"));
            case 2 -> List.of(Msg.of("ac.chainReactionAcd2.quip.battleStation"));
            default -> List.of(Msg.of("ac.chainReactionAcd2.quip.greatShot"));
        };
        return quips.get(RandomHelper.current().nextInt(quips.size()));
    }
}
