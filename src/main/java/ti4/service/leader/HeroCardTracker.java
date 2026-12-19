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
    YSSARIL("Yssaril");

    private final String faction;

    HeroCardTracker(String faction) {
        this.faction = faction;
    }

    String key(Player owner) {
        return "heroCards" + faction + "_" + owner.getFaction();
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

    public void sent(Game game, Player owner, Player sender) {
        String value = game.getStoredValue(key(owner));
        if (value.isEmpty()) return;
        Progress progress = Progress.parse(value);
        if (!progress.record(sender.getFaction())) return;
        if (!progress.messageId().isEmpty()) {
            owner.getCorrectChannel()
                    .editMessageById(progress.messageId(), status(game, progress))
                    .setAllowedMentions(List.of())
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
        if (progress.pending().isEmpty()) {
            game.removeStoredValue(key(owner));
        } else {
            game.setStoredValue(key(owner), progress.encode());
        }
    }

    String status(Game game, Progress progress) {
        String status = Msg.of("common.heroCards.status")
                .with("faction", faction)
                .with("sent", names(game, progress.sent()))
                .with("pending", names(game, progress.pending()))
                .build(game);
        if (!progress.pending().isEmpty()) return status;
        return status + "\n"
                + Msg.of("common.heroCards.finished").with("faction", faction).build(game);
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
            return new Progress(parts[0], factions(parts[1]), factions(parts[2]));
        }

        private static List<String> factions(String list) {
            return list.isEmpty() ? List.of() : List.of(list.split(","));
        }
    }
}
