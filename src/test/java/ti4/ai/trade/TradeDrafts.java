package ti4.ai.trade;

import ti4.ai.brain.AiMemory;
import ti4.game.Game;
import ti4.game.Player;

// Lets self-play harnesses outside this package ask what the AI's trade rules see: whether a seat is in the middle of
// building a trade offer, and whether an incoming offer can still be accepted.
public final class TradeDrafts {

    private TradeDrafts() {}

    public static boolean inProgress(AiMemory memory) {
        return Draft.read(memory).isPresent();
    }

    // The engine only accepts the latest offer number, and a rescinded offer has no items left; either way its
    // Accept and Reject buttons stay on the receiver's post, and the AI ignores them.
    public static boolean offerIsCurrent(Game game, Player offerer, Player receiver, String offerNumber) {
        return offerNumber.equals(game.getStoredValue(IncomingOffer.offerNumberKey(offerer, receiver)))
                && !Deal.between(offerer, receiver).isEmpty();
    }
}
