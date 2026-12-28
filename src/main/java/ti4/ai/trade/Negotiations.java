package ti4.ai.trade;

import java.util.Optional;
import java.util.OptionalLong;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiTurnContext;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
class Negotiations {

    private static final String COUNTERS_KEY = "tradeCounters|";
    private static final String LAST_OFFER_KEY = "tradeLastOffer|";
    private static final String ROUND_SCOPE = "round|";
    private static final String KEY_SEPARATOR = "|";
    private static final String FIELD = "~";
    private static final int FIELDS = 3;
    private static final int MAX_COUNTERS = 2;
    private static final double SAME_VALUE = 1e-6;

    static boolean mayCounter(AiTurnContext context, Player partner) {
        return TradeMemory.count(context.memory(), countersKey(context.game(), partner)) < MAX_COUNTERS;
    }

    static void countered(AiTurnContext context, Player partner) {
        TradeMemory.increment(context.memory(), countersKey(context.game(), partner));
    }

    static void sent(AiTurnContext context, Player partner, Purpose purpose, Deal deal) {
        if (!purpose.bargains()) {
            forget(context, partner);
            return;
        }
        String value = String.join(FIELD, scope(context.game()), String.valueOf(context.now()), deal.encode());
        TradeMemory.rewrite(context.memory(), lastOfferKey(partner), value);
    }

    static void forget(AiTurnContext context, Player partner) {
        context.memory().remove(lastOfferKey(partner));
    }

    static boolean concedes(AiTurnContext context, Player partner, Deal counter, long answeredOfferAt) {
        Optional<Deal> last = openOffer(context, partner, answeredOfferAt);
        if (last.isEmpty()) return true;
        double trust = Trust.of(context, partner);
        double asked = TradeValue.of(context.game(), context.seat(), partner, counter, trust)
                .utility();
        double askedBefore = TradeValue.of(context.game(), context.seat(), partner, last.get(), trust)
                .utility();
        return asked < askedBefore - SAME_VALUE;
    }

    private static Optional<Deal> openOffer(AiTurnContext context, Player partner, long answeredOfferAt) {
        String[] fields = StringUtils.splitPreserveAllTokens(
                context.memory().get(lastOfferKey(partner)).orElse(""), FIELD, FIELDS);
        if (fields == null || fields.length != FIELDS) return Optional.empty();
        if (!scope(context.game()).equals(fields[0])) return Optional.empty();
        OptionalLong sentAt = TradeMemory.parseLong(fields[1]);
        if (sentAt.isEmpty() || answeredOfferAt < sentAt.getAsLong()) return Optional.empty();
        return Deal.decode(fields[2]);
    }

    private static String scope(Game game) {
        return TradeLegality.isAgendaPhase(game) ? TradeLegality.window(game) : ROUND_SCOPE + game.getRound();
    }

    private static String countersKey(Game game, Player partner) {
        return COUNTERS_KEY + scope(game) + KEY_SEPARATOR + partner.getFaction();
    }

    private static String lastOfferKey(Player partner) {
        return LAST_OFFER_KEY + partner.getFaction();
    }
}
