package ti4.settings.users;

import java.util.Arrays;

public enum OverviewPlayerArea {
    NONE("Nothing"),
    GLANCE("Glance row"),
    GLANCE_AND_AREA("Glance row + player areas");

    private final String label;

    OverviewPlayerArea(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean showsGlance() {
        return this != NONE;
    }

    public boolean showsAreas() {
        return this == GLANCE_AND_AREA;
    }

    public static OverviewPlayerArea parse(String value) {
        return Arrays.stream(values())
                .filter(choice -> choice.name().equalsIgnoreCase(value))
                .findFirst()
                .orElse(NONE);
    }
}
