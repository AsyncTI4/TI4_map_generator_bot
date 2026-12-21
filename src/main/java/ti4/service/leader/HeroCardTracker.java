package ti4.service.leader;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.lang3.function.Consumers;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;

public enum HeroCardTracker {
    NAALU("Naalu"),
    YSSARIL("Yssaril"),
    CONCORD("Concord");

    private final String source;

    HeroCardTracker(String source) {
        this.source = source;
    }

    String key(Player owner) {
        if (this == CONCORD) return "concordPendingSenders_" + owner.getFaction();
        return "heroCards" + source + "_" + owner.getFaction();
    }

    public void start(Game game, Player owner, List<Player> senders) {
        List<String> pending = senders.stream().map(Player::getFaction).toList();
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
        String status = Msg.of(this == CONCORD ? "common.concord.status" : "common.heroCards.status")
                .with("sent", names(game, progress.sent()))
                .with("pending", names(game, progress.pending()))
                .build(game);
        if (this == CONCORD || !progress.pending().isEmpty()) return status;
        return status + "\n"
                + Msg.of("common.heroCards.finished").with("faction", source).build(game);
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
