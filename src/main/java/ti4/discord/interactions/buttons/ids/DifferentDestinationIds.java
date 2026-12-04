package ti4.discord.interactions.buttons.ids;

import java.util.Optional;

public final class DifferentDestinationIds {

    public static final String PREFIX = "ChooseDifferentDestination";
    public static final String FROM_RING_PICKER = PREFIX + "_ring";
    public static final String FROM_ACTIVATED_SYSTEM = PREFIX + "_system";

    private DifferentDestinationIds() {}

    public static boolean pressedBeforeActivation(String buttonID, String label) {
        return beforeActivationFromId(buttonID).orElseGet(() -> legacyRingPickerFromLabel(label));
    }

    static Optional<Boolean> beforeActivationFromId(String buttonID) {
        if (buttonID.endsWith(FROM_RING_PICKER)) return Optional.of(true);
        if (buttonID.endsWith(FROM_ACTIVATED_SYSTEM)) return Optional.of(false);
        return Optional.empty();
    }

    private static boolean legacyRingPickerFromLabel(String label) {
        return label != null && label.toLowerCase().contains("ring");
    }
}
