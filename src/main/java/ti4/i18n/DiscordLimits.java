package ti4.i18n;

import java.util.Map;
import java.util.OptionalInt;
import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.logging.BotLogger;

public final class DiscordLimits {

    public static final int BUTTON_LABEL = 80;
    public static final int SELECT_OPTION = 100;
    public static final int PLACEHOLDER = 150;
    public static final int MODAL_TITLE = 45;
    public static final int MODAL_LABEL = 45;
    public static final int EMBED_FIELD = 1024;
    public static final int EMBED_TITLE = 256;
    public static final int MESSAGE = 2000;

    private static final String ELLIPSIS = "...";

    private static final Map<String, Integer> LIMIT_BY_SUFFIX = Map.of(
            ".button", BUTTON_LABEL,
            ".select", SELECT_OPTION,
            ".placeholder", PLACEHOLDER,
            ".modalTitle", MODAL_TITLE,
            ".modalLabel", MODAL_LABEL,
            ".embedField", EMBED_FIELD,
            ".embedTitle", EMBED_TITLE);

    private DiscordLimits() {}

    public static OptionalInt limitForKey(@Nullable String key) {
        if (key == null) {
            return OptionalInt.empty();
        }
        return LIMIT_BY_SUFFIX.entrySet().stream()
                .filter(entry -> key.endsWith(entry.getKey()))
                .mapToInt(Map.Entry::getValue)
                .findFirst();
    }

    public static String fit(@Nullable String text, int limit, String key, SupportedLanguage lang) {
        if (text == null || text.length() <= limit) {
            return text;
        }
        BotLogger.warning("Text for key [" + key + "] (" + lang.tag() + ") too long (" + text.length() + " > " + limit
                + "), truncating: " + text);
        return text.substring(0, Math.max(0, limit - ELLIPSIS.length())) + ELLIPSIS;
    }

    public static String modalTitle(Msg msg, SupportedLanguage lang, @Nullable Game game) {
        return fit(Texts.getBean().render(msg, lang, game), MODAL_TITLE, msg.key(), lang);
    }

    public static String modalLabel(Msg msg, SupportedLanguage lang, @Nullable Game game) {
        return fit(Texts.getBean().render(msg, lang, game), MODAL_LABEL, msg.key(), lang);
    }
}
