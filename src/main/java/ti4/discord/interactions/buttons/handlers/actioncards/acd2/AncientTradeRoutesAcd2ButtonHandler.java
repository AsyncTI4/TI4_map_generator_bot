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
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

@UtilityClass
class AncientTradeRoutesAcd2ButtonHandler {

    @ButtonHandler("resolveAncientTradeRoutes")
    public static void resolveAncientTradeRoutes(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        player.setCommodities(player.getCommodities() + 2);
        ButtonHelperAgents.toldarAgentInitiation(game, player, 2);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.effect.commodities")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                        .build(game));
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("ancientTradeRoutesStep2_" + p2.getFaction(), "gray", p2));
        }
        buttons.add(Buttons.red("deleteButtons", Msg.of("ac.effect.give.button"), Lang.of(game)));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.recipient")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.different")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("ancientTradeRoutesStep2_")
    public static void resolveAncientTradeRoutesStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String faction = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        if (p2 == null) return;
        p2.setCommodities(p2.getCommodities() + 2);
        ButtonHelperAgents.toldarAgentInitiation(game, p2, 2);
        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(),
                Msg.of("ac.effect.trade")
                        .withPlayer(p2, PlayerForm.FACTION_EMOJI)
                        .with("partner", Arg.player(player, PlayerForm.FACTION_EMOJI_OR_COLOR))
                        .build(game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
