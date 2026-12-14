package ti4.settings.users;

import java.util.Arrays;

public enum PlayerAreaStyle {
    ORIGINAL("Original"),
    DRAWN("Drawn panels"),
    EMOJI("Emoji"),
    EMOJI_LABELLED("Emoji, labelled"),
    GLANCE("Glance row");

    private final String label;

    PlayerAreaStyle(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static PlayerAreaStyle parse(String value) {
        return Arrays.stream(values())
                .filter(style -> style.name().equalsIgnoreCase(value))
                .findFirst()
                .orElse(ORIGINAL);
    }
}
