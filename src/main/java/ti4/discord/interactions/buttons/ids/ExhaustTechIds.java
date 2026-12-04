package ti4.discord.interactions.buttons.ids;

import org.apache.commons.lang3.StringUtils;

public final class ExhaustTechIds {

    public static final String PREFIX = "exhaustTech_";

    private ExhaustTechIds() {}

    public enum SpendMode {
        COUNTS_RESOURCES("~r"),
        PLAIN("~x"),
        UNMARKED("");

        private final String marker;

        SpendMode(String marker) {
            this.marker = marker;
        }
    }

    public static String countingResources(String tech) {
        return PREFIX + tech + SpendMode.COUNTS_RESOURCES.marker;
    }

    public static String plain(String tech) {
        return PREFIX + tech + SpendMode.PLAIN.marker;
    }

    public static Parsed parse(String techWithMarker) {
        for (SpendMode mode : SpendMode.values()) {
            if (mode != SpendMode.UNMARKED && techWithMarker.endsWith(mode.marker)) {
                return new Parsed(StringUtils.removeEnd(techWithMarker, mode.marker), mode);
            }
        }
        return new Parsed(techWithMarker, SpendMode.UNMARKED);
    }

    public record Parsed(String tech, SpendMode mode) {

        public boolean countsResources(String label) {
            return switch (mode) {
                case COUNTS_RESOURCES -> true;
                case PLAIN -> false;
                case UNMARKED -> legacyCountsResourcesFromLabel(label);
            };
        }

        private static boolean legacyCountsResourcesFromLabel(String label) {
            return label != null && label.contains("(");
        }
    }
}
