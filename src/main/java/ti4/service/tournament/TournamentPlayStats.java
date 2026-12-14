package ti4.service.tournament;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import ti4.json.JsonMapperManager;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.GameStatEvent;
import tools.jackson.databind.JsonNode;

public record TournamentPlayStats(Map<String, Tally> byFaction, Map<Integer, Long> roundStarts) {

    public static final List<String> ARCHETYPES = List.of(
            GameEventType.GAME_STARTED,
            GameEventType.TACTICAL_ACTION,
            GameEventType.CONTROL_ESTABLISHED,
            GameEventType.TECH_RESEARCHED,
            GameEventType.TRANSACTION,
            GameEventType.ROUND_STARTED);

    public static final TournamentPlayStats NONE = new TournamentPlayStats(Map.of(), Map.of());

    public static final class Tally {
        int combatsStarted;
        int combatsDefended;
        int spaceCombats;
        int groundCombats;
        int planetsTaken;
        int techs;
        int trades;

        public int combats() {
            return combatsStarted + combatsDefended;
        }

        public int combatsStarted() {
            return combatsStarted;
        }

        public int combatsDefended() {
            return combatsDefended;
        }

        public int spaceCombats() {
            return spaceCombats;
        }

        public int groundCombats() {
            return groundCombats;
        }

        public int planetsTaken() {
            return planetsTaken;
        }

        public int techs() {
            return techs;
        }

        public int trades() {
            return trades;
        }
    }

    private record Fight(boolean ground, String defender) {}

    public boolean hasEvents() {
        return !byFaction.isEmpty() || !roundStarts.isEmpty();
    }

    public Tally of(String faction) {
        return faction == null ? new Tally() : byFaction.getOrDefault(faction, new Tally());
    }

    public int combats() {
        return byFaction.values().stream().mapToInt(Tally::combatsStarted).sum();
    }

    public static TournamentPlayStats of(List<GameStatEvent> events) {
        Map<String, Tally> byFaction = new HashMap<>();
        Map<Integer, Long> roundStarts = new TreeMap<>();
        for (GameStatEvent event : events) {
            JsonNode payload = parse(event.payload());
            switch (event.archetype()) {
                case GameEventType.TACTICAL_ACTION -> countTacticalAction(byFaction, event.faction(), payload);
                case GameEventType.CONTROL_ESTABLISHED ->
                    countControl(byFaction, event.faction(), text(payload, "previousOwner"));
                case GameEventType.TECH_RESEARCHED -> tally(byFaction, event.faction()).techs++;
                case GameEventType.TRANSACTION -> countTrade(byFaction, payload);
                case GameEventType.GAME_STARTED -> roundStarts.merge(1, event.timestampEpochMillis(), Math::min);
                case GameEventType.ROUND_STARTED -> {
                    int round = payload.path("round").asInt(event.round());
                    roundStarts.merge(round, event.timestampEpochMillis(), Math::min);
                }
                default -> {}
            }
        }
        byFaction.remove(null);
        return new TournamentPlayStats(byFaction, roundStarts);
    }

    private static void countTacticalAction(Map<String, Tally> byFaction, String actor, JsonNode payload) {
        Map<String, Fight> fights = new LinkedHashMap<>();
        for (JsonNode subEvent : payload.path("subEvents").values()) {
            switch (text(subEvent, "type")) {
                case "COMBAT" -> {
                    String planet = text(subEvent, "planet");
                    boolean ground = "ground".equals(text(subEvent, "kind"));
                    fights.put(
                            fightKey(subEvent, ground ? planet : null), new Fight(ground, text(subEvent, "vsFaction")));
                }
                case "COMBAT_ROLL" -> {
                    if (!"combatround".equals(text(subEvent, "kind"))) continue;
                    String planet = text(subEvent, "planet");
                    String roller = text(subEvent, "faction");
                    String defender = Objects.equals(roller, actor) ? text(subEvent, "vsFaction") : roller;
                    fights.putIfAbsent(fightKey(subEvent, planet), new Fight(planet != null, defender));
                }
                case "CONTROL_ESTABLISHED" -> {
                    String owner = text(subEvent, "faction");
                    countControl(byFaction, owner == null ? actor : owner, text(subEvent, "previousOwner"));
                }
                case null, default -> {}
            }
        }
        for (Fight fight : fights.values()) {
            Tally attacker = tally(byFaction, actor);
            attacker.combatsStarted++;
            countKind(attacker, fight.ground());
            if (fight.defender() != null && !fight.defender().equals(actor)) {
                Tally defender = tally(byFaction, fight.defender());
                defender.combatsDefended++;
                countKind(defender, fight.ground());
            }
        }
    }

    private static String fightKey(JsonNode subEvent, String planet) {
        return text(subEvent, "tile") + "|" + (planet == null ? "space" : planet);
    }

    private static void countKind(Tally tally, boolean ground) {
        if (ground) tally.groundCombats++;
        else tally.spaceCombats++;
    }

    private static void countControl(Map<String, Tally> byFaction, String owner, String previousOwner) {
        if (owner == null || previousOwner == null || previousOwner.equals(owner)) return;
        tally(byFaction, owner).planetsTaken++;
    }

    private static void countTrade(Map<String, Tally> byFaction, JsonNode payload) {
        String from = text(payload, "from");
        String to = text(payload, "to");
        if (from == null || to == null) return;
        tally(byFaction, from).trades++;
        tally(byFaction, to).trades++;
    }

    private static Tally tally(Map<String, Tally> byFaction, String faction) {
        return byFaction.computeIfAbsent(faction, key -> new Tally());
    }

    private static JsonNode parse(String payload) {
        try {
            return JsonMapperManager.basic().readTree(payload == null ? "{}" : payload);
        } catch (RuntimeException e) {
            return JsonMapperManager.basic().createObjectNode();
        }
    }

    private static String text(JsonNode node, String key) {
        JsonNode value = node.path(key);
        return value.isString() ? value.stringValue() : null;
    }
}
