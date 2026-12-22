package ti4.discord.interactions.buttons.handlers.faction.base.yssaril;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.ActionCardModel;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.transaction.CardSendTracker;

@UtilityClass
public class YssarilButtonHandler {

    public static final CardSendTracker HERO_TRACKER = new CardSendTracker(
            "heroCardsYssaril_",
            Msg.of("faction.heroCards.status"),
            Msg.of("faction.heroCards.finished").with("faction", "Yssaril"));

    @ButtonHandler("yssarilHeroInitialOffering_")
    public static void yssarilHeroInitialOffering(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String buttonLabel = event.getButton().getLabel();
        List<Button> acButtons = new ArrayList<>();
        buttonID = buttonID.replace("yssarilHeroInitialOffering_", "");
        String acID = buttonID.split("_")[0];
        String yssarilFaction = buttonID.split("_")[1];
        Player yssaril = game.getPlayerFromColorOrFaction(yssarilFaction);
        if (yssaril == null) {
            return;
        }

        String acStringID = null;
        for (String acStrId : player.getActionCards().keySet()) {
            if ((player.getActionCards().get(acStrId) + "").equalsIgnoreCase(acID)) {
                acStringID = acStrId;
            }
        }
        if (acStringID == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("faction.yssaril.unableFindAcId")
                            .with("acID", String.valueOf(acID))
                            .with("player", String.valueOf(player.getUserName()))
                            .build(game));
            return;
        }
        String offerName = player.getRepresentationNoPing();
        if (game.isFowMode()) {
            offerName = player.getColor();
        }
        ButtonHelper.deleteMessage(event);
        acButtons.add(Buttons.green(
                "takeAC_" + acID + "_" + player.getFaction(),
                Msg.of("faction.yssaril.hero.take.button").with("card", buttonLabel),
                Lang.of(yssaril),
                CardEmojis.getACEmoji(game)));
        acButtons.add(Buttons.red(
                "yssarilHeroRejection_" + player.getFaction(),
                Msg.of("faction.yssaril.hero.reject.button").with("card", buttonLabel),
                Lang.of(yssaril)));
        String message = Msg.of("faction.yssaril.hero.offered")
                .withPlayer(yssaril, PlayerForm.UNFOGGED)
                .with("offerer", offerName)
                .with("card", buttonLabel)
                .build(yssaril);
        MessageHelper.sendMessageToChannelWithButtons(yssaril.getCardsInfoThread(), message, acButtons);
        HERO_TRACKER.sent(game, yssaril, player);
        ActionCardModel ac = Mapper.getActionCard(acStringID);
        MessageHelper.sendMessageToChannelWithEmbed(
                yssaril.getCardsInfoThread(),
                Msg.of("faction.yssaril.referenceTextActionCardsOffered").build(game),
                ac.getRepresentationEmbed(false, false, game, Lang.of(yssaril)));
    }

    @ButtonHandler("yssarilMinisterOfPolicy")
    public static void yssarilMinisterOfPolicy(ButtonInteractionEvent event, Player player, Game game) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("faction.yssaril.ministerOfPolicy")
                        .with("player", player.getFactionEmoji())
                        .build(game));
        ActionCardHelper.drawActionCards(player, 1);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("yssarilHeroRejection_")
    public static void yssarilHeroRejection(Game game, ButtonInteractionEvent event, String buttonID) {
        String playerFaction = buttonID.replace("yssarilHeroRejection_", "");
        Player notYssaril = game.getPlayerFromColorOrFaction(playerFaction);
        if (notYssaril != null) {
            String message = Msg.of("faction.yssaril.hero.rejected")
                    .withPlayer(notYssaril, PlayerForm.UNFOGGED)
                    .build(notYssaril);
            MessageHelper.sendMessageToChannel(notYssaril.getCardsInfoThread(), message);
            ActionCardHelper.discardRandomAC(event, game, notYssaril, 3);
            ButtonHelper.deleteMessage(event);
        }
    }
}
