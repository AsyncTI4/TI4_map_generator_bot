package ti4.discord.interactions.commands.developer;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.persistence.ManagedGame;

final class LegacyComponentSwapper {

    private LegacyComponentSwapper() {}

    static List<String> runningGamesCreatedBy(LegacyRework rework, List<ManagedGame> managedGames) {
        return managedGames.stream()
                .filter(managedGame -> !managedGame.isHasEnded())
                .filter(managedGame -> !Instant.ofEpochMilli(managedGame.getCreationDateTime())
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                        .isAfter(rework.reworkDate()))
                .map(ManagedGame::getName)
                .toList();
    }

    static boolean hasReworkedComponents(Game game, LegacyRework rework) {
        return game.getPlayers().values().stream().anyMatch(player -> hasReworkedComponents(player, rework));
    }

    private static boolean hasReworkedComponents(Player player, LegacyRework rework) {
        return rework.breakthroughs().keySet().stream().anyMatch(player::hasBreakthrough)
                || rework.leaders().keySet().stream().anyMatch(player::hasLeader)
                || rework.units().keySet().stream().anyMatch(player.getUnitsOwned()::contains)
                || techLists(player).stream()
                        .anyMatch(techs -> rework.techs().keySet().stream().anyMatch(techs::contains));
    }

    static boolean switchToLegacy(Game game, LegacyRework rework) {
        boolean changed = false;
        for (Player player : game.getPlayers().values()) {
            changed |= switchToLegacy(player, rework);
        }
        return changed;
    }

    private static boolean switchToLegacy(Player player, LegacyRework rework) {
        boolean changed = false;
        for (Map.Entry<String, String> swap : rework.breakthroughs().entrySet()) {
            changed |= player.changeBreakthrough(swap.getKey(), swap.getValue());
        }
        for (Map.Entry<String, String> swap : rework.leaders().entrySet()) {
            changed |= replaceLeader(player, swap.getKey(), swap.getValue());
        }
        for (Map.Entry<String, String> swap : rework.techs().entrySet()) {
            for (List<String> techs : techLists(player)) {
                changed |= replaceInList(techs, swap.getKey(), swap.getValue());
            }
        }
        for (Map.Entry<String, String> swap : rework.units().entrySet()) {
            if (player.removeOwnedUnitByID(swap.getKey())) {
                player.addOwnedUnitByID(swap.getValue());
                changed = true;
            }
        }
        return changed;
    }

    private static List<List<String>> techLists(Player player) {
        return List.of(
                player.getTechs(), player.getExhaustedTechs(), player.getFactionTechs(), player.getPurgedTechs());
    }

    private static boolean replaceInList(List<String> list, String oldId, String newId) {
        int index = list.indexOf(oldId);
        if (index < 0) return false;
        list.set(index, newId);
        return true;
    }

    private static boolean replaceLeader(Player player, String oldId, String newId) {
        List<Leader> leaders = player.getLeaders();
        for (int i = 0; i < leaders.size(); i++) {
            Leader old = leaders.get(i);
            if (!oldId.equals(old.getId())) continue;
            leaders.set(
                    i,
                    new Leader(
                            newId, old.getType(), old.getTgCount(), old.isExhausted(), old.isLocked(), old.isActive()));
            return true;
        }
        return false;
    }
}
