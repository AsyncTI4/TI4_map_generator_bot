package ti4.ai.promissory;

import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.ai.deal.HumanAiDeal;
import ti4.ai.deal.HumanAiDealRunner;
import ti4.ai.promissory.CombatNoteSale.Offer;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.GameClock;
import ti4.message.MessageHelper;

@UtilityClass
class CombatNoteSaleButtons {

    private static final String SEPARATOR = "_";

    @ButtonHandler(CombatNoteSale.BUY_PREFIX)
    public static void buy(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Optional<Offer> offer = offerOf(player, buttonID);
        if (offer.isEmpty()) return;
        String title = offer.get().note().title;
        Player seller = game.getPNOwner(offer.get().note().alias);
        if (seller == null
                || !CombatNoteSale.holdsOwn(seller, offer.get().note())
                || !CombatNoteSale.stillBeforeTheRoll(game, offer.get())) {
            ButtonHelper.deleteAllButtons(event);
            MessageHelper.sendMessageToChannel(event.getChannel(), title + " is no longer on offer for this combat.");
            return;
        }
        long now = GameClock.currentTimeMillis();
        HumanAiDeal deal = saleTo(game, seller, player, offer.get(), now);
        Optional<String> failure = HumanAiDealRunner.validate(game, deal, now);
        if (failure.isPresent()) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "The sale is off: " + failure.get() + ".");
            return;
        }
        ButtonHelper.deleteAllButtons(event);
        HumanAiDealRunner.run(event, game, deal);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                player.getFactionEmojiOrColor() + " bought " + title + " from " + seller.getFactionEmojiOrColor()
                        + " for " + CombatNoteSale.PRICE + " trade good.");
    }

    @ButtonHandler(CombatNoteSale.DECLINE_PREFIX)
    public static void decline(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Optional<Offer> offer = offerOf(player, buttonID);
        if (offer.isEmpty()) return;
        ButtonHelper.deleteButtonsWithPartialID(event, SEPARATOR + offer.get().suffix());
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                player.getFactionEmojiOrColor() + " does not want "
                        + offer.get().note().title + ".");
    }

    private static Optional<Offer> offerOf(Player player, String buttonID) {
        if (player == null) return Optional.empty();
        return Offer.parse(buttonID).filter(offer -> player.getFaction().equals(offer.buyer()));
    }

    private static HumanAiDeal saleTo(Game game, Player seller, Player buyer, Offer offer, long now) {
        return new HumanAiDeal(
                Long.toString(now, Character.MAX_RADIX),
                seller.getFaction(),
                buyer.getFaction(),
                offer.note().title + " for " + CombatNoteSale.PRICE + " trade good",
                game.getRound(),
                now + CombatNoteSale.PATIENCE_MILLIS,
                HumanAiDeal.Status.PENDING,
                "",
                "",
                List.of(
                        HumanAiDeal.Step.note(seller.getFaction(), buyer.getFaction(), offer.note().alias),
                        HumanAiDeal.Step.transfer(
                                buyer.getFaction(),
                                seller.getFaction(),
                                HumanAiDeal.Item.TRADE_GOODS,
                                CombatNoteSale.PRICE)));
    }
}
