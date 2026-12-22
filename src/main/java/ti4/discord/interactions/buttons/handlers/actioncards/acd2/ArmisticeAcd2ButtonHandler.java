package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.RemoveCommandCounterService;

@UtilityClass
class ArmisticeAcd2ButtonHandler {

    @ButtonHandler("resolveArmistice")
    public static void resolveArmistice(Player player, Game game, ButtonInteractionEvent event) {
        Player target = game.getActivePlayer();
        if (target == null || target == player) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("common.targetPlayerNotFound"), game);
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        String activeSystem = game.getActiveSystem();
        Tile tile = StringUtils.isBlank(activeSystem) ? null : game.getTileByPosition(activeSystem);
        if (tile == null) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("common.activeSystemNotFound"), game);
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        if (CommandCounterHelper.hasCC(target, tile)) {
            RemoveCommandCounterService.fromTile(target.getColor(), tile, game);
            target.setTacticalCC(target.getTacticalCC() + 1);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.armistice")
                            .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                            .with("target", Arg.player(target, PlayerForm.FACTION_EMOJI_OR_COLOR))
                            .with("system", tile.getRepresentationForButtons(game, player))
                            .build(game));
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.noToken")
                            .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                            .with("target", Arg.player(target, PlayerForm.FACTION_EMOJI_OR_COLOR))
                            .with("system", tile.getRepresentationForButtons(game, player))
                            .build(game));
        }

        List<Button> conclusionButtons = new ArrayList<>();
        conclusionButtons.add(ButtonHelper.getEndTurnButton(game, target));
        MessageHelper.sendMessageToChannelWithButtons(
                target.getCorrectChannel(),
                Msg.of("ac.effect.ended")
                        .withPlayer(target, PlayerForm.UNFOGGED)
                        .build(game),
                conclusionButtons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
