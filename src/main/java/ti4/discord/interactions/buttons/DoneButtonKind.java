package ti4.discord.interactions.buttons;

import java.util.Arrays;
import net.dv8tion.jda.api.components.buttons.Button;
import org.apache.commons.lang3.StringUtils;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;

public enum DoneButtonKind {
    PRODUCING("p", "Done Producing Units", "common.doneProducingUnits.button"),
    EXHAUSTING("e", "Done Exhausting Planets", "common.doneExhaustingPlanets.button"),
    GAINING_CC("g", "Done Gaining Command Tokens", "common.doneGainingCommandTokens.button"),
    REDISTRIBUTING_CC("r", "Done Redistributing Command Tokens", "common.doneRedistributingCommandTokens.button"),
    LOSING_CC("l", "Done Losing Command Tokens", "common.doneLosingCommandTokens.button"),
    LOSING_FLEET("f", "Done Losing Fleet Tokens", "common.doneLosingFleetTokens.button");

    public static final String HANDLER_PREFIX = "deleteButtons";
    private static final String KIND_MARKER = "~";
    private static final String CONTEXT_SEPARATOR = "_";

    private final String token;
    private final String label;
    private final String labelKey;

    DoneButtonKind(String token, String label, String labelKey) {
        this.token = token;
        this.label = label;
        this.labelKey = labelKey;
    }

    public String label() {
        return label;
    }

    public Msg labelMsg() {
        return Msg.of(labelKey);
    }

    public String customId() {
        return HANDLER_PREFIX + KIND_MARKER + token;
    }

    public String customId(String context) {
        if (context == null) return customId();
        return customId() + CONTEXT_SEPARATOR + context;
    }

    public Button red(String ownerPrefix, String context) {
        return Buttons.red(ownerPrefix + customId(context), label);
    }

    public Button red(String context) {
        return red("", context);
    }

    public Button bareRed(String ownerPrefix) {
        return Buttons.red(ownerPrefix + customId(), label);
    }

    public Button bareBlue(String ownerPrefix) {
        return Buttons.blue(ownerPrefix + customId(), label);
    }

    public Button red(String ownerPrefix, String context, SupportedLanguage lang) {
        return Buttons.red(ownerPrefix + customId(context), labelMsg(), lang);
    }

    public Button red(String context, SupportedLanguage lang) {
        return red("", context, lang);
    }

    public Button bareRed(String ownerPrefix, SupportedLanguage lang) {
        return Buttons.red(ownerPrefix + customId(), labelMsg(), lang);
    }

    public Button bareBlue(String ownerPrefix, SupportedLanguage lang) {
        return Buttons.blue(ownerPrefix + customId(), labelMsg(), lang);
    }

    public boolean isKindOf(String rawCustomId) {
        if (rawCustomId == null) return false;
        return rawCustomId.endsWith(customId()) || rawCustomId.contains(customId() + CONTEXT_SEPARATOR);
    }

    public static DoneButtonKind fromHandlerId(String handlerId) {
        String marked = HANDLER_PREFIX + KIND_MARKER;
        if (handlerId == null || !handlerId.startsWith(marked)) return null;
        String afterMarker = handlerId.substring(marked.length());
        String token = StringUtils.substringBefore(afterMarker, CONTEXT_SEPARATOR);
        return Arrays.stream(values())
                .filter(kind -> kind.token.equals(token))
                .findFirst()
                .orElse(null);
    }

    public static String toLegacyHandlerId(String handlerId) {
        DoneButtonKind kind = fromHandlerId(handlerId);
        if (kind == null) return handlerId;
        return HANDLER_PREFIX + handlerId.substring(kind.customId().length());
    }

    public static DoneButtonKind resolve(String handlerId, String label) {
        DoneButtonKind kind = fromHandlerId(handlerId);
        if (kind != null) return kind;
        return legacyKindFromLabel(label);
    }

    public static DoneButtonKind legacyKindFromLabel(String label) {
        return Arrays.stream(values())
                .filter(kind -> kind.label.equalsIgnoreCase(label))
                .findFirst()
                .orElse(null);
    }
}
