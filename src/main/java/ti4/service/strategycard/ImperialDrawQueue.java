package ti4.service.strategycard;

import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class ImperialDrawQueue {

    private static final String AWAITING_RESPONSE = "awaitingImperialResponse";
    private static final String MUST_DISCARD_AFTER_DRAWING = "potentialBlockers";
    private static final String QUEUED_TO_DRAW = "queueToDrawSOs";

    public static void clearAwaitedResponses(Game game) {
        game.setStoredValue(AWAITING_RESPONSE, "");
    }

    public static void awaitResponseFrom(Game game, Player player) {
        if (!isAwaitingResponseFrom(game, player)) {
            game.setStoredValue(AWAITING_RESPONSE, game.getStoredValue(AWAITING_RESPONSE) + entry(player));
        }
    }

    public static void recordResponse(Game game, Player player) {
        game.setStoredValue(
                AWAITING_RESPONSE, game.getStoredValue(AWAITING_RESPONSE).replace(entry(player), ""));
    }

    public static boolean isAwaitingResponseFrom(Game game, Player player) {
        return game.getStoredValue(AWAITING_RESPONSE).contains(entry(player));
    }

    public static boolean mustDiscardAfterDrawing(Game game, Player player) {
        return game.getStoredValue(MUST_DISCARD_AFTER_DRAWING).contains(entry(player));
    }

    public static Optional<Player> playerHoldingUp(Game game, List<Player> followOrder, Player drawer) {
        boolean drawerReshufflesDeck = mustDiscardAfterDrawing(game, drawer);
        for (Player earlier : followOrder) {
            if (earlier == drawer) {
                break;
            }
            if (mustDiscardAfterDrawing(game, earlier)
                    || (drawerReshufflesDeck && isAwaitingResponseFrom(game, earlier))) {
                return Optional.of(earlier);
            }
        }
        return Optional.empty();
    }

    public static Optional<Player> playerToWaitOn(Game game, List<Player> followOrder, Player drawer) {
        return playerHoldingUp(game, followOrder, drawer)
                .map(holdingUp -> isQueuedToDraw(game, holdingUp)
                        ? playerToWaitOn(game, followOrder, holdingUp).orElse(holdingUp)
                        : holdingUp);
    }

    private static boolean isQueuedToDraw(Game game, Player player) {
        return game.getStoredValue(QUEUED_TO_DRAW).contains(entry(player));
    }

    private static String entry(Player player) {
        return player.getFaction() + "*";
    }
}
