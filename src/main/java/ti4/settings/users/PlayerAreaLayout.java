package ti4.settings.users;

import java.util.Arrays;

public enum PlayerAreaLayout {
    AUTO("Auto: side by side in fog, full width otherwise"),
    FULL_WIDTH("Full width, one per row"),
    SIDE_BY_SIDE("Side by side, as many as fit");

    private final String label;

    PlayerAreaLayout(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean sideBySide(boolean fogPrivate) {
        return this == SIDE_BY_SIDE || (this == AUTO && fogPrivate);
    }

    public static PlayerAreaLayout parse(String value) {
        return Arrays.stream(values())
                .filter(layout -> layout.name().equalsIgnoreCase(value))
                .findFirst()
                .orElse(AUTO);
    }
}
