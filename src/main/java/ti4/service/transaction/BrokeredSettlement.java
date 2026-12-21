package ti4.service.transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.TransactionHelper;

@UtilityClass
public class BrokeredSettlement {

    private static final String TRADE_GOODS = "TGs";
    private static final String COMMODITIES = "Comms";
    private static final String PROMISSORY_NOTES = "PNs";
    private static final String ACTION_CARDS = "ACs";
    private static final Set<String> RELAYED =
            Set.of(TRADE_GOODS, COMMODITIES, PROMISSORY_NOTES, ACTION_CARDS, "Frags", "Relics");
    private static final Set<String> DEBT = Set.of("SendDebt", "ClearDebt");
    private static final String DEAL_TERMS = "details";
    private static final String UNSPECIFIED = "generic";

    record RelayedItem(Player origin, String type, String id) {}

    public static boolean canRelay(Player sender, Player receiver) {
        return sender.getTransactionItemsWithPlayer(receiver).stream().allMatch(BrokeredSettlement::isRelayable);
    }

    private static boolean isRelayable(String item) {
        String[] parts = item.split("_", 4);
        if (parts.length < 4) return false;
        String type = parts[2];
        if (DEBT.contains(type) || DEAL_TERMS.equals(type)) return true;
        return RELAYED.contains(type) && !parts[3].startsWith(UNSPECIFIED);
    }

    public static void settle(
            Game game, Player sender, List<Player> brokers, Player receiver, ButtonInteractionEvent event) {
        TransactionHelper.closeOffer(game, sender, receiver);
        List<String> offer = sender.getTransactionItemsWithPlayer(receiver);
        List<RelayedItem> toReceiver = new ArrayList<>();
        List<RelayedItem> toSender = new ArrayList<>();
        List<String> debt = new ArrayList<>();
        for (String item : offer) {
            String[] parts = item.split("_", 4);
            if (parts.length < 4) continue;
            if (DEBT.contains(parts[2])) {
                debt.add(item);
                continue;
            }
            boolean towardReceiver = item.startsWith("sending" + sender.getFaction() + "_");
            relayedItem(towardReceiver ? sender : receiver, parts[2], parts[3])
                    .ifPresent(relayed -> (towardReceiver ? toReceiver : toSender).add(relayed));
        }
        sender.clearTransactionItemsWithPlayer(receiver);

        List<Player> chain = new ArrayList<>();
        chain.add(sender);
        chain.addAll(brokers);
        chain.add(receiver);
        for (Step step : steps(chain, toReceiver, toSender)) {
            settleStep(game, step, event);
        }
        if (!debt.isEmpty()) {
            debt.forEach(sender::addTransactionItem);
            TransactionHelper.acceptTransactionOffer(sender, receiver, game, event);
        }
    }

    record Step(Player giver, Player taker, List<RelayedItem> forward, List<RelayedItem> back) {}

    static List<Step> steps(List<Player> chain, List<RelayedItem> toReceiver, List<RelayedItem> toSender) {
        List<Step> steps = new ArrayList<>();
        int last = chain.size() - 2;
        for (int i = 0; i < last; i++) {
            if (!toReceiver.isEmpty()) steps.add(new Step(chain.get(i), chain.get(i + 1), toReceiver, List.of()));
        }
        steps.add(new Step(chain.get(last), chain.get(last + 1), toReceiver, toSender));
        for (int i = last - 1; i >= 0; i--) {
            if (!toSender.isEmpty()) steps.add(new Step(chain.get(i), chain.get(i + 1), List.of(), toSender));
        }
        return steps;
    }

    private static void settleStep(Game game, Step step, ButtonInteractionEvent event) {
        Player giver = step.giver();
        Player taker = step.taker();
        List<String> draft = giver.getTransactionItemsWithPlayer(taker);
        giver.clearTransactionItemsWithPlayer(taker);
        List<String> items = new ArrayList<>();
        step.forward().forEach(item -> stepItem(item, giver, taker).ifPresent(items::add));
        step.back().forEach(item -> stepItem(item, taker, giver).ifPresent(items::add));
        if (!items.isEmpty()) {
            items.forEach(giver::addTransactionItem);
            TransactionHelper.acceptTransactionOffer(giver, taker, game, event);
            giver.clearTransactionItemsWithPlayer(taker);
        }
        draft.forEach(giver::addTransactionItem);
    }

    static Optional<String> stepItem(RelayedItem item, Player from, Player to) {
        return detailFor(item, from)
                .map(detail -> "sending" + from.getFaction() + "_receiving" + to.getFaction() + "_"
                        + typeFor(item, from) + "_" + detail);
    }

    private static String typeFor(RelayedItem item, Player from) {
        return COMMODITIES.equals(item.type()) && from != item.origin() ? TRADE_GOODS : item.type();
    }

    private static Optional<String> detailFor(RelayedItem item, Player holder) {
        return switch (item.type()) {
            case PROMISSORY_NOTES -> indexIn(holder.getPromissoryNotes(), item.id());
            case ACTION_CARDS -> indexIn(holder.getActionCards(), item.id());
            default -> Optional.of(item.id());
        };
    }

    private static Optional<String> indexIn(Map<String, Integer> hand, String id) {
        return Optional.ofNullable(hand.get(id)).map(String::valueOf);
    }

    private static Optional<RelayedItem> relayedItem(Player origin, String type, String detail) {
        Optional<String> id = switch (type) {
            case PROMISSORY_NOTES -> keyFor(origin.getPromissoryNotes(), detail);
            case ACTION_CARDS -> keyFor(origin.getActionCards(), detail);
            case DEAL_TERMS -> Optional.empty();
            default -> Optional.of(detail);
        };
        return id.map(stableId -> new RelayedItem(origin, type, stableId));
    }

    private static Optional<String> keyFor(Map<String, Integer> hand, String detail) {
        if (!NumberUtils.isDigits(detail)) return Optional.of(detail.replace("fin9", "_"));
        int number = Integer.parseInt(detail);
        return hand.entrySet().stream()
                .filter(card -> card.getValue() == number)
                .map(Map.Entry::getKey)
                .findFirst();
    }
}
