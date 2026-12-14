package ti4.service.fow;

import java.util.OptionalInt;

public final class FogMemoryLabel {

    private static final String ROUND_SEEN_PREFIX = "~r";
    private static final String ROUND_SEEN_DISPLAY_PREFIX = "Rnd ";
    private static final String LEGACY_ROUND_PREFIX = "Rnd";

    private FogMemoryLabel() {}

    public static String roundSeen(int round) {
        return ROUND_SEEN_PREFIX + round;
    }

    public static OptionalInt roundSeenIn(String label) {
        if (label == null || !label.startsWith(ROUND_SEEN_PREFIX)) {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(Integer.parseInt(label.substring(ROUND_SEEN_PREFIX.length())));
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    public static boolean marksRoundSeen(String label) {
        return roundSeenIn(label).isPresent() || isLegacyRoundLabel(label);
    }

    public static String displayText(String label) {
        OptionalInt round = roundSeenIn(label);
        return round.isPresent() ? roundSeenDisplay(round.getAsInt()) : label;
    }

    private static String roundSeenDisplay(int round) {
        return ROUND_SEEN_DISPLAY_PREFIX + round;
    }

    private static boolean isLegacyRoundLabel(String label) {
        return label != null && label.startsWith(LEGACY_ROUND_PREFIX);
    }
}
