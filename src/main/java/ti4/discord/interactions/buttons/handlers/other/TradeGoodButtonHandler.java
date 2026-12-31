package ti4.discord.interactions.buttons.handlers.other;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.listeners.context.ButtonContext;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.button.ReactionService;

@UtilityClass
class TradeGoodButtonHandler {

    @ButtonHandler("gain_1_tg")
    public static void gain1TG(ButtonContext context) {
        ButtonInteractionEvent event = context.getEvent();
        Game game = context.getGame();
        Player player = context.getPlayer();
        String label = event.getButton().getLabel();

        if (label.contains("inf") && label.contains("mech")) {
            String message = Msg.of("common.tradeGoods.removeInfantryManually").build(game);
            ReactionService.addReaction(event, game, player, message);
            return;
        }

        String message = Msg.of("common.tradeGoods.gainedOne")
                .with("gain", player.gainTG(1, true))
                .build(game);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        ReactionService.addReaction(event, game, player, message);

        ButtonHelper.deleteMessage(event);

        if (!game.isFowMode() && event.getChannel() != game.getActionsChannel()) {
            MessageHelper.sendMessageToChannel(context.getMainGameChannel(), player.getFactionEmoji() + " " + message);
        }
    }

    @ButtonHandler("gain1tgFromLetnevCommander")
    public static void gain1tgFromLetnevCommander(ButtonInteractionEvent event, Player player, Game game) {
        String message = gainFromCommander(player, game, "letnev");
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("gain1tgFromMuaatCommander")
    public static void gain1tgFromMuaatCommander(ButtonInteractionEvent event, Player player, Game game) {
        String message = gainFromCommander(player, game, "muaat");
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    @Deprecated
    @ButtonHandler("gain1tgFromCommander")
    public static void gain1tgFromCommander(ButtonContext context) {
        Player player = context.getPlayer();
        String message = gainFromCommander(player, context.getGame(), "unnamed");
        ButtonHelperAbilities.pillageCheck(player, context.getGame());
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        MessageHelper.sendMessageToChannel(context.getMainGameChannel(), message);
        ButtonHelper.deleteMessage(context.getEvent());
    }

    private static String gainFromCommander(Player player, Game game, String commander) {
        return Msg.of("leader.commanderTradeGood.gained")
                .withPlayer(player)
                .with("commander", commander)
                .with("gain", player.gainTG(1))
                .build(game);
    }
}
