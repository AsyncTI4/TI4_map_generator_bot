package ti4.service.transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.lang3.function.Consumers;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;

public enum CardSendTracker {
    NAALU(
            "heroCardsNaalu_",
            Msg.of("common.heroCards.status"),
            Msg.of("common.heroCards.finished").with("faction", "Naalu")),
    YSSARIL(
            "heroCardsYssaril_",
            Msg.of("common.heroCards.status"),
            Msg.of("common.heroCards.finished").with("faction", "Yssaril")),
    CONCORD("concordPendingSenders_", Msg.of("common.concord.status"), Msg.EMPTY);

    private final String keyPrefix;
    private final Msg statusTemplate;
    private final Msg completion;

    CardSendTracker(String keyPrefix, Msg statusTemplate, Msg completion) {
        this.keyPrefix = keyPrefix;
        this.statusTemplate = statusTemplate;
        this.completion = completion;
    }

    String key(Player owner) {
        return keyPrefix + owner.getFaction();
    }

    public void start(Game game, Player owner, List<Player> senders) {
        List<String> pending =
                senders.stream().map(Player::getFaction).distinct().toList();
        Progress progress = new Progress("", pending, List.of());
        String id = "";
        try {
            id = owner.getCorrectChannel()
                    .sendMessage(status(game, progress))
                    .setAllowedMentions(List.of())
                    .complete()
                    .getId();
        } catch (RuntimeException e) {
            BotLogger.catchRestError(e);
        }
        if (pending.isEmpty()) {
            game.removeStoredValue(key(owner));
        } else {
            game.setStoredValue(key(owner), new Progress(id, pending, List.of()).encode());
        }
    }

    public boolean sent(Game game, Player owner, Player sender) {
        String value = game.getStoredValue(key(owner));
        if (value.isEmpty()) return false;
        Progress progress = Progress.parse(value);
        if (!progress.record(sender.getFaction())) return false;
        boolean finished = progress.pending().isEmpty();
        if (finished) {
            game.removeStoredValue(key(owner));
        } else {
            game.setStoredValue(key(owner), progress.encode());
        }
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
        return finished;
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
                .filter(java.util.Objects::nonNull)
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
