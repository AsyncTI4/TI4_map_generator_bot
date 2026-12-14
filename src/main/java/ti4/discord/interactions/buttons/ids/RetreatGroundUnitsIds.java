package ti4.discord.interactions.buttons.ids;

import java.util.Optional;

public final class RetreatGroundUnitsIds {

    public static final String PREFIX = "retreatGroundUnits_";
    private static final String DAMAGED = "d";
    private static final String UNDAMAGED = "u";
    private static final int DAMAGE_FLAG_INDEX = 6;

    private RetreatGroundUnitsIds() {}

    public static String format(String from, String to, int amount, String unitType, String planet, boolean damaged) {
        return PREFIX + from + "_" + to + "_" + amount + "_" + unitType + "_" + planet + "_"
                + (damaged ? DAMAGED : UNDAMAGED);
    }

    public static boolean retreatsDamagedUnits(String buttonID, String label) {
        return damagedFromId(buttonID).orElseGet(() -> legacyDamagedFromLabel(label));
    }

    static Optional<Boolean> damagedFromId(String buttonID) {
        String[] parts = buttonID.split("_");
        if (parts.length != DAMAGE_FLAG_INDEX + 1) return Optional.empty();
        return switch (parts[DAMAGE_FLAG_INDEX]) {
            case DAMAGED -> Optional.of(true);
            case UNDAMAGED -> Optional.of(false);
            default -> Optional.empty();
        };
    }

    private static boolean legacyDamagedFromLabel(String label) {
        return label != null && label.toLowerCase().contains("damaged");
    }
}
