package ti4.discord.interactions.commands.developer;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.persistence.ManagedGame;
import ti4.model.BreakthroughModel;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;

final class LegacyComponentSwapper {

    private static final List<String> LEGACY_SUFFIXES = List.of("_legacy", "legacy");

    private LegacyComponentSwapper() {}

    static List<String> runningGamesCreatedBefore(LocalDate date, List<ManagedGame> managedGames) {
        return managedGames.stream()
                .filter(managedGame -> !managedGame.isHasEnded())
                .filter(managedGame -> Instant.ofEpochMilli(managedGame.getCreationDateTime())
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                        .isBefore(date))
                .map(ManagedGame::getName)
                .toList();
    }

    static boolean hasReworkedComponents(Game game, String faction) {
        return game.getPlayers().values().stream().anyMatch(player -> swap(player, faction, false));
    }

    static boolean switchToLegacy(Game game, String faction) {
        boolean changed = false;
        for (Player player : game.getPlayers().values()) {
            changed |= swap(player, faction, true);
        }
        return changed;
    }

    private static boolean swap(Player player, String faction, boolean apply) {
        boolean found = false;
        for (String id : new ArrayList<>(player.getBreakthroughIDs())) {
            Optional<String> legacy = legacyId(
                    id, Mapper::getBreakthrough, BreakthroughModel::getFaction, Mapper::isValidBreakthrough, faction);
            if (legacy.isEmpty()) continue;
            found = true;
            if (apply) player.changeBreakthrough(id, legacy.get());
        }
        List<Leader> leaders = player.getLeaders();
        for (int i = 0; i < leaders.size(); i++) {
            Leader old = leaders.get(i);
            Optional<String> legacy = legacyId(
                    old.getId(),
                    Mapper::getLeader,
                    leader -> Optional.ofNullable(leader.getFaction()),
                    id -> Mapper.getLeader(id) != null,
                    faction);
            if (legacy.isEmpty()) continue;
            found = true;
            if (apply) {
                leaders.set(
                        i,
                        new Leader(
                                legacy.get(),
                                old.getType(),
                                old.getTgCount(),
                                old.isExhausted(),
                                old.isLocked(),
                                old.isActive()));
            }
        }
        for (List<String> techs : techLists(player)) {
            for (int i = 0; i < techs.size(); i++) {
                Optional<String> legacy = legacyId(
                        techs.get(i), Mapper::getTech, TechnologyModel::getFaction, Mapper::isValidTech, faction);
                if (legacy.isEmpty()) continue;
                found = true;
                if (apply) techs.set(i, legacy.get());
            }
        }
        for (String id : new ArrayList<>(player.getUnitsOwned())) {
            Optional<String> legacy =
                    legacyId(id, Mapper::getUnit, UnitModel::getFaction, Mapper::isValidUnit, faction);
            if (legacy.isEmpty()) continue;
            found = true;
            if (apply) {
                player.removeOwnedUnitByID(id);
                player.addOwnedUnitByID(legacy.get());
            }
        }
        return found;
    }

    private static <M> Optional<String> legacyId(
            String id,
            Function<String, M> lookup,
            Function<M, Optional<String>> factionOf,
            Predicate<String> exists,
            String faction) {
        if (id == null || LEGACY_SUFFIXES.stream().anyMatch(id::endsWith)) return Optional.empty();
        M model = lookup.apply(id);
        if (model == null || !factionOf.apply(model).orElse("").equalsIgnoreCase(faction)) {
            return Optional.empty();
        }
        return LEGACY_SUFFIXES.stream()
                .map(suffix -> id + suffix)
                .filter(exists)
                .findFirst();
    }

    private static List<List<String>> techLists(Player player) {
        return List.of(
                player.getTechs(), player.getExhaustedTechs(), player.getFactionTechs(), player.getPurgedTechs());
    }
}
