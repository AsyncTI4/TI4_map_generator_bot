package ti4.ai.component;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToIntBiFunction;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiTurnContext;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class CombatLosses {

    private static final String KEY = "combatLosses|";
    private static final String ITEM = ";";
    private static final String EQUALS = "=";
    private static final String GALVANIZED = "*";
    private static final String BOARD = "@";

    public static Optional<Tile> activeSystem(AiTurnContext context) {
        return Optional.ofNullable(
                context.game().getTileByPosition(context.game().getActiveSystem()));
    }

    public static Map<UnitType, Integer> units(AiTurnContext context) {
        return lost(context, "");
    }

    public static Map<UnitType, Integer> galvanizedUnits(AiTurnContext context) {
        return lost(context, GALVANIZED);
    }

    private static Map<UnitType, Integer> lost(AiTurnContext context, String kind) {
        Map<UnitType, Integer> lost = new EnumMap<>(UnitType.class);
        Optional<Tile> tile = activeSystem(context);
        if (tile.isEmpty()) return lost;
        Map<String, Integer> now = census(context, tile.get());
        Map<String, Integer> most = remembered(context, tile.get(), now);
        for (UnitType type : UnitType.values()) {
            String inTile = kind + type.name();
            String onBoard = BOARD + inTile;
            int missing = Math.min(
                    most.getOrDefault(inTile, 0) - now.getOrDefault(inTile, 0),
                    most.getOrDefault(onBoard, 0) - now.getOrDefault(onBoard, 0));
            if (missing > 0) lost.put(type, missing);
        }
        return lost;
    }

    private static Map<String, Integer> remembered(AiTurnContext context, Tile tile, Map<String, Integer> now) {
        String key = KEY + context.turnKey() + "|" + tile.getPosition();
        Map<String, Integer> most = new HashMap<>(now);
        context.memory()
                .get(key)
                .map(CombatLosses::decode)
                .ifPresent(before -> before.forEach((unit, count) -> most.merge(unit, count, Math::max)));
        context.memory().put(key, encode(most));
        return most;
    }

    private static Map<String, Integer> census(AiTurnContext context, Tile active) {
        Player seat = context.seat();
        Map<String, Integer> census = new HashMap<>();
        for (Tile tile : context.game().getTileMap().values()) {
            for (UnitHolder holder : tile.getUnitHolders().values()) {
                count(census, tile == active, "", seat, (type, color) -> holder.getUnitCount(type, color));
                count(census, tile == active, GALVANIZED, seat, holder::getGalvanizedUnitCount);
            }
        }
        return census;
    }

    private static void count(
            Map<String, Integer> census,
            boolean inActiveSystem,
            String kind,
            Player seat,
            ToIntBiFunction<UnitType, String> counter) {
        for (UnitType type : UnitType.values()) {
            int count = counter.applyAsInt(type, seat.getColorID());
            if (count <= 0) continue;
            census.merge(BOARD + kind + type.name(), count, Integer::sum);
            if (inActiveSystem) census.merge(kind + type.name(), count, Integer::sum);
        }
    }

    private static String encode(Map<String, Integer> census) {
        StringBuilder encoded = new StringBuilder();
        census.forEach((unit, count) ->
                encoded.append(unit).append(EQUALS).append(count).append(ITEM));
        return encoded.toString();
    }

    private static Map<String, Integer> decode(String encoded) {
        Map<String, Integer> census = new HashMap<>();
        for (String item : StringUtils.split(encoded, ITEM)) {
            census.put(
                    StringUtils.substringBefore(item, EQUALS),
                    Integer.parseInt(StringUtils.substringAfter(item, EQUALS)));
        }
        return census;
    }
}
