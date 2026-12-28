package ti4.discord.interactions.buttons.ids;

import org.apache.commons.lang3.StringUtils;
import ti4.i18n.SupportedLanguage;

public final class SabotageButtonIds {

    public static final String PREFIX = "sabotage_";
    private static final String SEPARATOR = "~";

    private SabotageButtonIds() {}

    public static String format(String method, String actionCardId, String targetFaction) {
        return PREFIX + method + SEPARATOR + actionCardId + SEPARATOR + targetFaction;
    }

    public static Parsed parse(String buttonID) {
        String rest = StringUtils.removeStart(buttonID, PREFIX);
        if (!rest.contains(SEPARATOR)) {
            return legacyFromTitle(rest);
        }
        String[] parts = rest.split(SEPARATOR, -1);
        String target = parts.length > 2 ? StringUtils.trimToNull(parts[2]) : null;
        return new Parsed(parts[0], parts[1], null, target);
    }

    private static Parsed legacyFromTitle(String rest) {
        String[] parts = rest.split("_");
        String title = parts.length > 1 ? parts[1] : "";
        String target = parts.length > 2 ? parts[2] : null;
        return new Parsed(parts[0], null, title, target);
    }

    public record Parsed(String method, String actionCardId, String legacyTitle, String targetFaction) {

        public String cardName() {
            return cardName(SupportedLanguage.EN);
        }

        public String cardName(SupportedLanguage language) {
            return actionCardId == null ? legacyTitle : ActionCardButtonRefs.cardName(actionCardId, language);
        }
    }
}
