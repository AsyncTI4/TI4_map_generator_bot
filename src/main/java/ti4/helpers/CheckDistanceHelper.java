package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.nivyn.NivynPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamFactionTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPrimordialTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.planet.TheodisiLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.service.leader.agent.modules.homebrew.beans.DreamAgent;
import ti4.service.planet.AsgardLegendaryService;
import ti4.service.tactical.movement.BelkoseaAgentService;
import ti4.service.tactical.movement.RealityFieldImpactorService;

@UtilityClass
public class CheckDistanceHelper {

    public static int getDistanceBetweenTwoTiles(
            Game game, Player player, String tilePosition1, String tilePosition2, boolean countsRiftsAsNormal) {
        return distanceBetweenTwoTiles(game, player, tilePosition1, tilePosition2, countsRiftsAsNormal, false);
    }

    public static int getDistanceIgnoringOtherShips(
            Game game, Player player, String tilePosition1, String tilePosition2, boolean countsRiftsAsNormal) {
        return distanceBetweenTwoTiles(game, player, tilePosition1, tilePosition2, countsRiftsAsNormal, true);
    }

    private static int distanceBetweenTwoTiles(
            Game game,
            Player player,
            String tilePosition1,
            String tilePosition2,
            boolean countsRiftsAsNormal,
            boolean ignoreOtherShips) {
        Map<String, Integer> distances =
                tileDistances(game, player, tilePosition1, 8, countsRiftsAsNormal, ignoreOtherShips);
        if (distances.get(tilePosition2) != null) {
            return distances.get(tilePosition2);
        }
        Tile origin = game.getTileByPosition(tilePosition1);
        return countsRiftsAsNormal
                        || NivynPromissoryHandler.ignoresAnomalies(player)
                        || origin == null
                        || RealityFieldImpactorService.nullifies(game, origin)
                        || !origin.isGravityRift(game, player)
                ? 100
                : 99;
    }

    private static boolean tileUnlockedForMoving(Game game, Player player, Tile tile) {
        if (ButtonHelper.canMoveOutOfLockedSystems(player, game, tile)
                || (game.isMonumentsMode() && MonumentsDSButtonHandler.canMoveOutOfFreeholdSystem(game, player, tile)))
            return true;
        return !CommandCounterHelper.hasCC(player, tile) || tile.getPosition().equalsIgnoreCase(game.getActiveSystem());
    }

    public static Map<String, Integer> getTileDistancesRelativeToAllYourUnlockedTiles(Game game, Player player) {
        Map<String, Integer> distances = new HashMap<>();
        List<Tile> originTiles = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tileUnlockedForMoving(game, player, tile) && FoWHelper.playerHasUnitsInSystem(player, tile)) {
                distances.put(tile.getPosition(), 0);
                originTiles.add(tile);
            }
        }
        for (Tile tile : originTiles) {
            Map<String, Integer> someDistances = getTileDistances(game, player, tile.getPosition(), 15, true);
            for (Map.Entry<String, Integer> entry : someDistances.entrySet()) {
                String tilePos = entry.getKey();
                if (!ButtonHelper.canActivateTile(game, player, game.getTileByPosition(tilePos))) {
                    continue;
                }
                if (distances.get(tilePos) == null && entry.getValue() != null) {
                    distances.put(tilePos, entry.getValue());
                } else {
                    if (distances.get(tilePos) != null
                            && entry.getValue() != null
                            && distances.get(tilePos) > entry.getValue()) {
                        distances.put(tilePos, entry.getValue());
                    } else if (entry.getValue() == null && distances.get(tilePos) == null) {
                        distances.put(tilePos, 100);
                    }
                }
            }
        }
        return distances;
    }

    public static List<String> getAllTilesACertainDistanceAway(
            Game game, Player player, Map<String, Integer> distances, int target) {
        List<String> tiles = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : distances.entrySet()) {
            if (entry.getValue() != null && entry.getValue() == target) {
                tiles.add(entry.getKey());
            }
        }
        Collections.sort(tiles);
        return tiles;
    }

    public static Map<String, Integer> getTileDistances(
            Game game, Player player, String tilePosition, int maxDistance, boolean forMap) {
        return tileDistances(game, player, tilePosition, maxDistance, forMap, false);
    }

    private static Map<String, Integer> tileDistances(
            Game game, Player player, String tilePosition, int maxDistance, boolean forMap, boolean ignoreOtherShips) {
        Map<String, Integer> distances = new HashMap<>();
        distances.put(tilePosition, 0);
        Tile tile2 = game.getTileByPosition(tilePosition);
        for (int i = 1; i <= maxDistance; i++) {
            Map<String, Integer> distancesCopy = new HashMap<>(distances);
            for (String existingPosition : distancesCopy.keySet()) {
                Tile tile = game.getTileByPosition(existingPosition);
                if (MonumentsDSButtonHandler.blocksNivynMonumentMovement(game, player, tile)) {
                    continue;
                }
                int num = 0;
                int distance = i;
                if (!existingPosition.equalsIgnoreCase(tilePosition)) {
                    if (tile == null
                            || (tile.isNebula(game)
                                    && !RealityFieldImpactorService.nullifies(game, tile)
                                    && player != null
                                    && !DreamAbilitiesHandler.ignoresNebula(player, game, tile)
                                    && !DreamFactionTechHandler.treatsNebulasAsAdjacent(game, player, tile)
                                    && !DreamAgent.playerIgnoresAnomaly(game, player, tile)
                                    && !NatauAbilityHandler.commanderIgnoresAnomaly(game, player, tile, "nebula")
                                    && !NatauPromissoryHandler.ignoresAnomalies(player)
                                    && !NivynPromissoryHandler.ignoresAnomalies(player)
                                    && !BeansMonumentHandler.playerIgnoresNatauMonumentAnomaly(game, player, tile)
                                    && !TheodisiMonumentsHandler.ignoresThroneAnomalies(game, player, tile)
                                    && !player.getRelics().contains("circletofthevoid")
                                    && !ThronesLeadersHandler.veythrosIgnoresAnomalies(game, player)
                                    && !ArcanumPrimordialTechHandler.planeShiftIgnoresAnomalies(game, player)
                                    && !player.hasAbility("voidborn")
                                    && !ButtonHelper.doesPlayerHaveFSHere("purpletf_flagship", player, tile2)
                                    && !ButtonHelper.isLawInPlay(game, "shared_research")
                                    && !TheodisiLegendaryButtonHandler.ignoresAvarinAnomaly(game, player, tile)
                                    && !IxthLegendaryButtonHandler.ignoresHoraceAnomaly(game, player, tile))
                            || (tile.isSupernova(game, player)
                                    && !RealityFieldImpactorService.nullifies(game, tile)
                                    && player != null
                                    && !DreamAgent.playerIgnoresAnomaly(game, player, tile)
                                    && !NatauAbilityHandler.commanderIgnoresAnomaly(game, player, tile, "supernova")
                                    && !NatauPromissoryHandler.ignoresAnomalies(player)
                                    && !NivynPromissoryHandler.ignoresAnomalies(player)
                                    && !BeansMonumentHandler.playerIgnoresNatauMonumentAnomaly(game, player, tile)
                                    && !TheodisiMonumentsHandler.ignoresThroneAnomalies(game, player, tile)
                                    && !player.getRelics().contains("circletofthevoid")
                                    && !ThronesLeadersHandler.veythrosIgnoresAnomalies(game, player)
                                    && !ArcanumPrimordialTechHandler.planeShiftIgnoresAnomalies(game, player)
                                    && !ButtonHelper.doesPlayerHaveFSHere("purpletf_flagship", player, tile2)
                                    && !player.hasAbility("gashlai_physiology")
                                    && !player.hasTech("tf-mr")
                                    && !TheodisiLegendaryButtonHandler.ignoresAvarinAnomaly(game, player, tile)
                                    && !IxthLegendaryButtonHandler.ignoresHoraceAnomaly(game, player, tile))
                            || (player != null
                                    && !ignoreOtherShips
                                    && FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)
                                    && !BelkoseaAgentService.ignoresOtherShips(game, player, tile)
                                    && !player.hasTech("lwd")
                                    && !player.hasTech("absol_lwd")
                                    && !OnyxxaBreakthroughHandler.canMoveThroughIngressSystem(player, tile)
                                    && tile2 != null
                                    && (!game.isErwansGambitMode()
                                            || !"saar".equalsIgnoreCase(player.getFaction())
                                            || !FoWHelper.playerHasShipsInSystem(
                                                    game.getPlayerFromColorOrFaction("mentak"), tile2))
                                    && !ButtonHelper.doesPlayerHaveFSHere("yssaril_flagship", player, tile2)
                                    && (!player.hasUnit("mentak_cruiser3")
                                            || tile2.getSpaceUnitHolder().getUnitCount(UnitType.Cruiser, player) < 1))
                            || (player != null
                                    && FoWHelper.otherPlayersHaveMovementBlockersInSystem(player, tile, game))
                            || (tile.isAsteroidField()
                                    && !tile.isZelianAsteroidField()
                                    && !RealityFieldImpactorService.nullifies(game, tile)
                                    && player != null
                                    && !DreamAgent.playerIgnoresAnomaly(game, player, tile)
                                    && !NatauAbilityHandler.commanderIgnoresAnomaly(game, player, tile, "asteroid")
                                    && !NatauPromissoryHandler.ignoresAnomalies(player)
                                    && !NivynPromissoryHandler.ignoresAnomalies(player)
                                    && !BeansMonumentHandler.playerIgnoresNatauMonumentAnomaly(game, player, tile)
                                    && !TheodisiMonumentsHandler.ignoresThroneAnomalies(game, player, tile)
                                    && !player.hasTech("amd")
                                    && !player.hasTech("wavelength")
                                    && !player.getRelics().contains("circletofthevoid")
                                    && !ThronesLeadersHandler.veythrosIgnoresAnomalies(game, player)
                                    && !ArcanumPrimordialTechHandler.planeShiftIgnoresAnomalies(game, player)
                                    && !player.hasTech("absol_amd")
                                    && !ButtonHelper.doesPlayerHaveFSHere("purpletf_flagship", player, tile2)
                                    && !TheodisiLegendaryButtonHandler.ignoresAvarinAnomaly(game, player, tile)
                                    && !IxthLegendaryButtonHandler.ignoresHoraceAnomaly(game, player, tile))) {
                        continue;
                    }
                }
                if (!forMap) {
                    if (tile != null
                            && tile.isGravityRift(game, player)
                            && !RealityFieldImpactorService.nullifies(game, tile)
                            && !DreamAgent.playerIgnoresAnomaly(game, player, tile)
                            && !NatauAbilityHandler.commanderIgnoresAnomaly(game, player, tile, "rift")
                            && !NatauPromissoryHandler.ignoresAnomalies(player)
                            && !NivynPromissoryHandler.ignoresAnomalies(player)
                            && !BeansMonumentHandler.playerIgnoresNatauMonumentAnomaly(game, player, tile)
                            && !TheodisiMonumentsHandler.ignoresThroneAnomalies(game, player, tile)
                            && !ArcanumPrimordialTechHandler.planeShiftIgnoresAnomalies(game, player)
                            && !AsgardLegendaryService.isBifrostBridgeActive(game, player)
                            && !TheodisiLegendaryButtonHandler.ignoresAvarinAnomaly(game, player, tile)
                            && !IxthLegendaryButtonHandler.ignoresHoraceAnomaly(game, player, tile)) {
                        num = -1;
                        if (game.isCosmicPhenomenaeMode()) {
                            num = -2;
                        }
                    }
                }
                if (distances.get(existingPosition) != null) {
                    distance = distances.get(existingPosition) + 1;
                }

                addAdjacentPositionsIfNotThereYet(game, existingPosition, distances, player, distance + num);
            }
        }

        for (String otherTilePosition : game.getTileMap().keySet()) {
            distances.putIfAbsent(otherTilePosition, null);
        }

        return distances;
    }

    public static Map<String, Integer> getBoardDistances(Game game, String tilePosition, int maxDistance) {
        Adjacency adjacency = Adjacency.of(game).forEffects();
        Map<String, Integer> distances = new HashMap<>();
        distances.put(tilePosition, 0);
        List<String> frontier = List.of(tilePosition);
        for (int distance = 1; distance <= maxDistance && !frontier.isEmpty(); distance++) {
            List<String> nextFrontier = new ArrayList<>();
            for (String position : frontier) {
                for (String adjacent : adjacency.from(position)) {
                    if (distances.putIfAbsent(adjacent, distance) == null && game.getTileByPosition(adjacent) != null) {
                        nextFrontier.add(adjacent);
                    }
                }
            }
            frontier = nextFrontier;
        }
        return distances;
    }

    private static void addAdjacentPositionsIfNotThereYet(
            Game game, String position, Map<String, Integer> distances, Player player, int distance) {
        for (String tilePosition : adjacentPositions(game, position, player)) {
            if (distances.get(tilePosition) != null && distances.get(tilePosition) > distance) {
                distances.remove(tilePosition);
            }
            distances.putIfAbsent(tilePosition, distance);
        }
    }

    private static Set<String> adjacentPositions(Game game, String position, Player player) {
        return FoWHelper.getAdjacentTiles(game, position, player, false, false, true);
    }
}
