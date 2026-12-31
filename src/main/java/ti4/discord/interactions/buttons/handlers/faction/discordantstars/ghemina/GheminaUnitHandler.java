package ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghemina;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Units.UnitType;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollType;
import ti4.service.franken.FrankenUnitService;

@UtilityClass
public class GheminaUnitHandler {
    public record RerollCandidate(UnitModel unit, int combatValue, int fundingThreshold, List<Die> misses) {
        public Die die() {
            return misses.getFirst();
        }
    }

    public static int combatTransportRerolls(
            Game game, Player player, Tile tile, UnitHolder holder, CombatRollType rollType) {
        if (rollType != CombatRollType.combatround
                || !(holder instanceof Planet planet)
                || planet.getUnitCount(UnitType.Infantry, player) > 2
                || !player.ownsUnit("ghemina_carrier2")) return 0;
        UnitHolder space = tile.getSpaceUnitHolder();
        UnitModel carrier = player.getPriorityUnitByAsyncID("cv", space);
        if (carrier == null
                || (!"ghemina_carrier2".equals(carrier.getId())
                        && !FrankenUnitService.isDuplicateUnitCombiningEnabled(player))) return 0;
        return space.getUnitCount(UnitType.Carrier, player);
    }

    public static void updateTrackedRolls(
            List<Die> tracked, List<Die> original, List<Die> replacements, Predicate<Die> rerolled) {
        int next = 0;
        for (Die die : original) {
            if (!rerolled.test(die)) continue;
            int index = tracked.indexOf(die);
            if (index >= 0 && next < replacements.size()) tracked.set(index, replacements.get(next));
            next++;
        }
    }

    public static void collectRerollCandidates(
            List<RerollCandidate> candidates,
            UnitModel unit,
            int combatValue,
            int fundingThreshold,
            int unitCount,
            int dicePerUnit,
            List<Die> dice) {
        if (unitCount < 1) return;
        int nativeDice = Math.min(dice.size(), unitCount * dicePerUnit);
        for (int unitIndex = 0; unitIndex < unitCount; unitIndex++) {
            List<Die> misses = new ArrayList<>();
            for (int index = unitIndex * dicePerUnit;
                    index < Math.min(nativeDice, (unitIndex + 1) * dicePerUnit);
                    index++) {
                if (!dice.get(index).isSuccess()) misses.add(dice.get(index));
            }
            for (int index = nativeDice + unitIndex; index < dice.size(); index += unitCount) {
                if (!dice.get(index).isSuccess()) misses.add(dice.get(index));
            }
            if (!misses.isEmpty()) candidates.add(new RerollCandidate(unit, combatValue, fundingThreshold, misses));
        }
    }

    public static List<RerollCandidate> bestRerolls(List<RerollCandidate> candidates, int limit) {
        return candidates.stream()
                .sorted(Comparator.comparingInt(RerollCandidate::combatValue))
                .limit(limit)
                .toList();
    }

    public static void updateToldarReroll(List<RerollCandidate> candidates, UnitModel unit, Die reroll) {
        for (int i = 0; i < candidates.size(); i++) {
            RerollCandidate candidate = candidates.get(i);
            if (!candidate.unit().getId().equals(unit.getId())) continue;
            if (reroll.isSuccess()) {
                candidate.misses().removeFirst();
                if (candidate.misses().isEmpty()) candidates.remove(i);
            } else {
                candidate.misses().set(0, reroll);
            }
            return;
        }
    }

    public static void removeWarFundingMiss(Game game, Player player, RerollCandidate candidate) {
        String key = "warFundingRolls" + player.getFaction();
        List<String> parts = new ArrayList<>(List.of(game.getStoredValue(key).split(";")));
        for (int i = 0; i < parts.size(); i++) {
            String[] fields = parts.get(i).split("_", 3);
            if (fields.length != 3
                    || !fields[1].equals(Integer.toString(candidate.fundingThreshold()))
                    || !fields[2].equals(candidate.unit().getBaseType())) continue;
            int count = Integer.parseInt(fields[0]);
            if (count <= 0) continue;
            parts.set(i, (count - 1) + "_" + fields[1] + "_" + fields[2]);
            break;
        }
        game.setStoredValue(key, String.join(";", parts));
    }
}
