package ti4.discord.interactions.buttons.handlers.commandcounter;

import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;

@UtilityClass
public class CommandTokenChangeMessage {

    private static final String KEY_PREFIX = "ccChangeMessageFor";
    private static final String SEPARATOR = "_";
    private static final String LEGACY_CHANGE_PHRASE = "command tokens have gone from ";
    private static final String LEGACY_NET_GAIN_PHRASE = "Net gain";

    public record Change(String originalCCs, boolean showsNetGain) {}

    static String render(Game game, Player player, String originalCCs, int netGain) {
        return Texts.getBean()
                .render(
                        Msg.of("common.tokens.change")
                                .with("player", player.getRepresentation())
                                .with("original", originalCCs)
                                .with("current", player.getCCRepresentation())
                                .with("gain", netGain),
                        Lang.of(game),
                        game);
    }

    static void remember(Game game, Player player, String messageId, String originalCCs) {
        game.setStoredValue(key(player), record(messageId, originalCCs));
    }

    public static Optional<Change> find(Game game, Player player, String messageId, String messageContent) {
        Optional<Change> recorded = fromRecord(game.getStoredValue(key(player)), messageId);
        if (recorded.isPresent()) {
            game.removeStoredValue(key(player));
            return recorded;
        }
        return legacyFromMessageText(messageContent);
    }

    static String record(String messageId, String originalCCs) {
        return messageId + SEPARATOR + originalCCs;
    }

    static Optional<Change> fromRecord(String record, String messageId) {
        String prefix = messageId + SEPARATOR;
        if (record == null || messageId == null || !record.startsWith(prefix)) {
            return Optional.empty();
        }
        return Optional.of(new Change(record.substring(prefix.length()), true));
    }

    static Optional<Change> legacyFromMessageText(String messageContent) {
        if (messageContent == null || !messageContent.contains(LEGACY_CHANGE_PHRASE.trim())) {
            return Optional.empty();
        }
        String shortCCs = messageContent.substring(messageContent.indexOf(LEGACY_CHANGE_PHRASE));
        shortCCs = shortCCs.replace(LEGACY_CHANGE_PHRASE, "");
        shortCCs = shortCCs.substring(0, shortCCs.indexOf(' '));
        return Optional.of(new Change(shortCCs, messageContent.contains(LEGACY_NET_GAIN_PHRASE)));
    }

    private static String key(Player player) {
        return KEY_PREFIX + player.getFaction();
    }
}
