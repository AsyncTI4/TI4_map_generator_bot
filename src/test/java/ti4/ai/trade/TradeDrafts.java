package ti4.ai.trade;

import ti4.ai.brain.AiMemory;

// Lets self-play harnesses outside this package ask whether an AI seat is in the middle of building a trade offer.
public final class TradeDrafts {

    private TradeDrafts() {}

    public static boolean inProgress(AiMemory memory) {
        return Draft.read(memory).isPresent();
    }
}
