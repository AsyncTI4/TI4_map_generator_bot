package ti4.service.megagame;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MegagameFactionRolesTest {

    @Test
    void matchesThirtyKRolesToFactionsByNameVariants() {
        // Role names as they appear on the 30K megagame server
        Map<String, String> roles = new LinkedHashMap<>();
        roles.put("r1", "30K Arborec");
        roles.put("r2", "30K Barony");
        roles.put("r3", "30K Ghosts");
        roles.put("r4", "30K JolNar");
        roles.put("r5", "30K Naaz Rokha");
        roles.put("r6", "30K Firmament (Definitely not a Cult)");
        roles.put("r7", "30K Sol");
        roles.put("r8", "30K Vuil'Raith Cabal");
        roles.put("r9", "Moderator");

        Map<String, List<String>> factions = new LinkedHashMap<>();
        factions.put("arborec", List.of("arborec", "Arborec", "The Arborec"));
        factions.put("letnev", List.of("letnev", "Letnev", "The Barony of Letnev"));
        factions.put("creuss", List.of("creuss", "Creuss", "The Ghosts of Creuss"));
        factions.put("jolnar", List.of("jolnar", "Jol-Nar", "The Universities of Jol-Nar"));
        factions.put("naazrokha", List.of("naazrokha", "Naaz-Rokha", "The Naaz-Rokha Alliance"));
        factions.put("firmament", List.of("firmament", "Firmament", "The Firmament"));
        factions.put("sol", List.of("sol", "Sol", "The Federation of Sol"));
        factions.put("cabal", List.of("cabal", "Cabal", "The Vuil'raith Cabal"));
        factions.put("winnu", List.of("winnu", "Winnu", "The Winnu"));

        Map<String, String> matches = MegagameFactionRoles.match(factions, roles, "30K");

        assertEquals("r1", matches.get("arborec"));
        assertEquals("r2", matches.get("letnev"));
        assertEquals("r3", matches.get("creuss"));
        assertEquals("r4", matches.get("jolnar"));
        assertEquals("r5", matches.get("naazrokha"));
        assertEquals("r6", matches.get("firmament"));
        assertEquals("r7", matches.get("sol"));
        assertEquals("r8", matches.get("cabal"));
        // No 30K Winnu role in this list, so Winnu stays unbound and falls back to the old ping
        assertEquals(8, matches.size());
    }

    @Test
    void aRoleTwoFactionsLooselyClaimGoesToNeither() {
        Map<String, String> roles = Map.of("r1", "30K Keleres");
        Map<String, List<String>> factions = new LinkedHashMap<>();
        factions.put("keleresm", List.of("keleresm", "The Council Keleres (Mentak)"));
        factions.put("keleresx", List.of("keleresx", "The Council Keleres (Xxcha)"));

        assertEquals(Map.of(), MegagameFactionRoles.match(factions, roles, "30K"));
    }
}
