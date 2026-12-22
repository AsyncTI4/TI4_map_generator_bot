package ti4.service.transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.apache.commons.lang3.function.Consumers;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;

public record CardSendTracker(String keyPrefix, Msg statusTemplate, Msg completion) {

    public static final CardSendTracker NAALU_HERO =
            heroTracker("Naalu", Msg.of("faction.heroCards.finished").with("faction", "Naalu"));
    public static final CardSendTracker YSSARIL_HERO = heroTracker("Yssaril", Msg.of("faction.heroCards.allOffersIn"));
    public static final CardSendTracker CONCORD =
            new CardSendTracker("concordPendingSenders_", Msg.of("homebrew.concord.status"), Msg.EMPTY);

    private static CardSendTracker heroTracker(String faction, Msg completion) {
        return new CardSendTracker("heroCards" + faction + "_", Msg.of("faction.heroCards.status"), completion);
    }

    String key(Player owner) {
        return keyPrefix + owner.getFaction();
    }

    public void start(Game game, Player owner, List<Player> senders) {
        List<String> pending =
                senders.stream().map(Player::getFaction).distinct().toList();
        Progress progress = new Progress("", pending, List.of());
        store(game, owner, progress.withMessageId(postStatus(game, owner, progress)));
    }

    private String postStatus(Game game, Player owner, Progress progress) {
        try {
            return owner.getCorrectChannel()
                    .sendMessage(status(game, progress))
                    .setAllowedMentions(List.of())
                    .complete()
                    .getId();
        } catch (RuntimeException e) {
            BotLogger.catchRestError(e);
            return "";
        }
    }

    private void store(Game game, Player owner, Progress progress) {
        if (progress.pending().isEmpty()) {
            game.removeStoredValue(key(owner));
        } else {
            game.setStoredValue(key(owner), progress.encode());
        }
    }

    public boolean sent(Game game, Player owner, Player sender) {
        String value = game.getStoredValue(key(owner));
        if (value.isEmpty()) return false;
        Progress progress = Progress.parse(value);
        if (!progress.record(sender.getFaction())) return false;
        store(game, owner, progress);
        if (!progress.messageId().isEmpty()) {
            try {
                owner.getCorrectChannel()
                        .editMessageById(progress.messageId(), status(game, progress))
                        .setAllowedMentions(List.of())
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            } catch (RuntimeException e) {
                BotLogger.catchRestError(e);
            }
        }
        return progress.pending().isEmpty();
    }

    String status(Game game, Progress progress) {
        String status = statusTemplate
                .with("sent", names(game, progress.sent()))
                .with("pending", names(game, progress.pending()))
                .build(game);
        if (completion.isEmpty() || !progress.pending().isEmpty()) return status;
        return status + "\n" + completion.build(game);
    }

    private static String names(Game game, List<String> factions) {
        if (factions.isEmpty()) return "—";
        return factions.stream()
                .map(game::getPlayerFromColorOrFaction)
                .filter(Objects::nonNull)
                .map(player -> game.isFowMode()
                        ? player.getFactionEmojiOrColor()
                        : player.getRepresentation(false, false, true))
                .collect(Collectors.joining(", "));
    }

    record Progress(String messageId, List<String> pending, List<String> sent) {
        Progress {
            pending = new ArrayList<>(pending);
            sent = new ArrayList<>(sent);
        }

        Progress withMessageId(String id) {
            return new Progress(id, pending, sent);
        }

        boolean record(String sender) {
            if (!pending.remove(sender)) return false;
            sent.add(sender);
            return true;
        }

        String encode() {
            return messageId + "|" + String.join(",", pending) + "|" + String.join(",", sent);
        }

        static Progress parse(String value) {
            String[] parts = value.split("\\|", -1);
            if (parts.length == 1) return new Progress("", factions(value), List.of());
            return new Progress(parts[0], factions(parts[1]), factions(parts[2]));
        }

        private static List<String> factions(String list) {
            return list.isEmpty() ? List.of() : List.of(list.split(","));
        }
    }
}
