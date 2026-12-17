package ti4.discord.interactions.commands.developer;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

record LegacyRework(
        String id,
        String name,
        LocalDate reworkDate,
        Map<String, String> breakthroughs,
        Map<String, String> leaders,
        Map<String, String> techs,
        Map<String, String> units) {

    LegacyRework {
        breakthroughs = Map.copyOf(breakthroughs);
        leaders = Map.copyOf(leaders);
        techs = Map.copyOf(techs);
        units = Map.copyOf(units);
    }

    static LegacyRework of(String id, String name, LocalDate reworkDate) {
        return new LegacyRework(id, name, reworkDate, Map.of(), Map.of(), Map.of(), Map.of());
    }

    LegacyRework breakthrough(String reworkedId, String legacyId) {
        return new LegacyRework(id, name, reworkDate, with(breakthroughs, reworkedId, legacyId), leaders, techs, units);
    }

    LegacyRework leader(String reworkedId, String legacyId) {
        return new LegacyRework(id, name, reworkDate, breakthroughs, with(leaders, reworkedId, legacyId), techs, units);
    }

    LegacyRework tech(String reworkedId, String legacyId) {
        return new LegacyRework(id, name, reworkDate, breakthroughs, leaders, with(techs, reworkedId, legacyId), units);
    }

    LegacyRework unit(String reworkedId, String legacyId) {
        return new LegacyRework(id, name, reworkDate, breakthroughs, leaders, techs, with(units, reworkedId, legacyId));
    }

    private static Map<String, String> with(Map<String, String> swaps, String reworkedId, String legacyId) {
        Map<String, String> copy = new LinkedHashMap<>(swaps);
        copy.put(reworkedId, legacyId);
        return copy;
    }
}
