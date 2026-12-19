package ti4.service.leader;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.lang3.function.Consumers;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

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
        Progress progress = new Progress("", System.currentTimeMillis(), pending, List.of());
        String id = "";
        try {
            id = owner.getCorrectChannel()
                    .sendMessage(status(game, progress))
                    .complete()
                    .getId();
        } catch (RuntimeException e) {
            BotLogger.catchRestError(e);
        }
        if (pending.isEmpty()) {
            finish(game, owner);
        } else {
            game.setStoredValue(key(owner), new Progress(id, progress.lastPing(), pending, List.of()).encode());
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
            finish(game, owner);
        } else {
            game.setStoredValue(key(owner), progress.encode());
        }
    }

    private void finish(Game game, Player owner) {
        game.removeStoredValue(key(owner));
        MessageHelper.sendMessageToChannel(
                owner.getCorrectChannel(),
                Msg.of("common.heroCards.finished")
                        .with("player", owner.getRepresentationUnfogged())
                        .with("faction", faction)
                        .build(game));
    }

    String status(Game game, Progress progress) {
        return Msg.of("common.heroCards.status")
                .with("faction", faction)
                .with("sent", names(game, progress.sent()))
                .with("pending", names(game, progress.pending()))
                .build(game);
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

    public static boolean hasDueReminder(Game game, long cutoff) {
        if (game.getStoredValueMap().keySet().stream().noneMatch(k -> k.startsWith("heroCards"))) return false;
        for (Player owner : game.getRealPlayers()) {
            for (HeroCardTracker hero : values()) {
                String value = game.getStoredValue(hero.key(owner));
                if (!value.isEmpty() && Progress.parse(value).lastPing() <= cutoff) return true;
            }
        }
        return false;
    }

    public static boolean remind(Game game, long cutoff, long now) {
        boolean changed = false;
        for (Player owner : game.getRealPlayers()) {
            for (HeroCardTracker hero : values()) {
                String key = hero.key(owner);
                String value = game.getStoredValue(key);
                if (value.isEmpty()) continue;
                Progress progress = Progress.parse(value);
                if (progress.lastPing() > cutoff) continue;
                for (String sender : progress.pending()) {
                    Player player = game.getPlayerFromColorOrFaction(sender);
                    if (player == null || player.isAFK()) continue;
                    MessageHelper.sendMessageToChannel(
                            player.getCardsInfoThread(),
                            Msg.of(
                                            hero == NAALU
                                                    ? "common.heroCards.naaluReminder"
                                                    : "common.heroCards.yssarilReminder")
                                    .with("player", player.getRepresentationUnfogged())
                                    .build(player));
                }
                game.setStoredValue(
                        key, new Progress(progress.messageId(), now, progress.pending(), progress.sent()).encode());
                changed = true;
            }
        }
        return changed;
    }

    record Progress(String messageId, long lastPing, List<String> pending, List<String> sent) {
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
            return messageId + "|" + lastPing + "|" + String.join(",", pending) + "|" + String.join(",", sent);
        }

        static Progress parse(String value) {
            String[] parts = value.split("\\|", -1);
            return new Progress(parts[0], Long.parseLong(parts[1]), factions(parts[2]), factions(parts[3]));
        }

        private static List<String> factions(String list) {
            return list.isEmpty() ? List.of() : List.of(list.split(","));
        }
    }
}
