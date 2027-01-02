package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.emoji.CardEmojis;

@UtilityClass
class ReengineerAcd2ButtonHandler {

    @ButtonHandler("resolveReengineer")
    public static void resolveReengineer(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        String lastDiscard = lastDiscard(game, player);
        if (lastDiscard != null) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "reengineerTakeDiscard",
                    Msg.of("ac.reengineerAcd2.takeDiscarded.button")
                            .with("card", Arg.model(ModelType.ACTION_CARD, lastDiscard)),
                    game,
                    CardEmojis.getACEmoji(game)));
        }
        buttons.add(Buttons.blue(
                player.factionButtonChecker() + "reengineerDraw2",
                Msg.of("common.draw2ActionCards.button"),
                game,
                CardEmojis.getACEmoji(game)));
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("ac.reengineerAcd2.choose")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("reengineerTakeDiscard")
    public static void resolveReengineerTakeDiscard(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        String lastDiscard = lastDiscard(game, player);
        if (lastDiscard == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.effect.noDiscard").with("card", Arg.model(ModelType.ACTION_CARD, "reengineer")),
                    game);
        } else {
            game.pickActionCard(player.getUserID(), game.getDiscardActionCards().get(lastDiscard));
            ActionCardHelper.sendActionCardInfo(game, player);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.reengineerAcd2.took")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("card", Arg.model(ModelType.ACTION_CARD, lastDiscard))
                            .build(game));
        }
        sendReengineerDiscardStep(player);
    }

    @ButtonHandler("reengineerDraw2")
    public static void resolveReengineerDraw2(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        ActionCardHelper.drawActionCards(player, 2);
        sendReengineerDiscardStep(player);
    }

    private static void sendReengineerDiscardStep(Player player) {
        List<Button> buttons = ActionCardHelper.getDiscardActionCardButtons(player, false);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.reengineerAcd2.noActionCards")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player.getGame()));
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("ac.reengineerAcd2.discardCard")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player.getGame()),
                buttons);
    }

    private static String lastDiscard(Game game, Player player) {
        Map<String, Integer> discard = game.getDiscardActionCards();
        if (discard == null || discard.isEmpty()) {
            return null;
        }
        boolean hideUnplayed = ActionCardHelper.hidesUnplayedDiscards(game, player);
        String last = null;
        for (String acID : discard.keySet()) {
            if (game.getDiscardACStatus().get(acID) == null
                    && ActionCardHelper.isDiscardVisible(game, hideUnplayed, acID)) {
                last = acID;
            }
        }
        return last;
    }
}
