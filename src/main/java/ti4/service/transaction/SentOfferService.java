package ti4.service.transaction;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class SentOfferService {

    public static int moveDraftToSentOffer(Game game, Player offerer, Player receiver) {
        int offerNumber = advanceOfferNumber(game, offerer, receiver);
        List<String> numberedItems = new ArrayList<>();
        numberedItems.add(String.valueOf(offerNumber));
        numberedItems.addAll(offerer.getTransactionItemsWithPlayer(receiver));
        offerer.removeStoredValue(sentItemsKey(receiver));
        offerer.addToStoredList(sentItemsKey(receiver), numberedItems.toArray(String[]::new));
        offerer.replaceTransactionItemsWithPlayer(receiver, List.of());
        return offerNumber;
    }

    public static boolean isLatestOffer(Game game, Player offerer, Player receiver, String offerNumber) {
        return offerNumber.equals(game.getStoredValue(offerNumberKey(offerer, receiver)));
    }

    public static boolean hasSentItems(Player offerer, Player receiver) {
        return offerer.hasStoredValue(sentItemsKey(receiver));
    }

    public static List<String> getSentItems(Player offerer, Player receiver) {
        if (!hasSentItems(offerer, receiver)) {
            return offerer.getTransactionItemsWithPlayer(receiver);
        }
        List<String> numberedItems = offerer.getStoredList(sentItemsKey(receiver));
        return numberedItems.subList(1, numberedItems.size());
    }

    public static List<String> getUnsentItems(Player offerer, Player receiver) {
        return hasSentItems(offerer, receiver) ? offerer.getTransactionItemsWithPlayer(receiver) : List.of();
    }

    public static void closeSentOffer(Game game, Player offerer, Player receiver) {
        advanceOfferNumber(game, offerer, receiver);
        offerer.removeStoredValue(sentItemsKey(receiver));
    }

    private static int advanceOfferNumber(Game game, Player offerer, Player receiver) {
        String key = offerNumberKey(offerer, receiver);
        String current = game.getStoredValue(key);
        int next = current.isEmpty() ? 1 : Integer.parseInt(current) + 1;
        game.setStoredValue(key, String.valueOf(next));
        return next;
    }

    private static String offerNumberKey(Player offerer, Player receiver) {
        return "offerFrom" + offerer.getFaction() + "To" + receiver.getFaction();
    }

    private static String sentItemsKey(Player receiver) {
        return "sentOfferTo" + receiver.getFaction();
    }
}
