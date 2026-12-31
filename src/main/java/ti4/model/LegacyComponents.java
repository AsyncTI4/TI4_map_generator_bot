package ti4.model;

import java.util.Collection;
import java.util.List;

public final class LegacyComponents {

    private static final List<String> LEGACY_SUFFIXES = List.of("_legacy", "legacy");

    private LegacyComponents() {}

    public static boolean isLegacyId(String id) {
        return id != null && LEGACY_SUFFIXES.stream().anyMatch(id::endsWith);
    }

    public static List<String> legacyIds(String id) {
        return LEGACY_SUFFIXES.stream().map(suffix -> id + suffix).toList();
    }

    public static boolean isReworkedComponent(String id, Collection<String> heldIds) {
        return legacyIds(id).stream().anyMatch(heldIds::contains);
    }
}
