package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiUnitHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.thundersedge.TeHelperUnits;
import ti4.model.UnitModel;

public final class PdsCoverageHelper {

    private static boolean isTakenOverFromNeutral(
            Game game, Player player, UnitHolder unitHolder, Units.UnitKey unitKey) {
        Player active = game.getActivePlayer();
        return player.isNeutral()
                && active != null
                && active != player
                && SarcosaBreakthroughHandler.canControlNeutralStructure(game, active, unitHolder, unitKey);
    }

    /**
     * Calculate PDS coverage for a specific tile, returning comprehensive coverage data per faction.
     * This method contains all the logic from the tile renderer's SpaceCannon step.
     *
     * @param game The game instance
     * @param tile The tile to calculate coverage for
     * @return Map of faction -> comprehensive PDS coverage data, null if no coverage
     */
    public static Map<String, PdsCoverage> calculatePdsCoverage(Game game, Tile tile) {
        if (game.isFowMode() || tile.getTileModel().isHyperlane() || tile.isScar()) {
            return null;
        }

        String tilePos = tile.getPosition();
        Map<String, List<Integer>> pdsDiceByPlayer = new HashMap<>();

        for (Player player : game.getRealPlayersNNeutral()) {
            List<Integer> diceCount = new ArrayList<>();
            List<Integer> diceCountMirveda = new ArrayList<>();
            int mod = (game.playerHasLeaderUnlockedOrAlliance(player, "kolumecommander") ? 1 : 0);

            // Starfall Gunnery ability - ships without space cannon can shoot
            if (player.hasAbility("starfall_gunnery")) {
                for (int i = checkNumberNonFighterShipsWithoutSpaceCannon(player, tile); i > 0; i--) {
                    diceCount.add(8 - mod);
                }
            }
            if (player.hasTech("tf-kinematicstarfall")) {
                for (int i = checkNumberNonFighterShipsWithoutSpaceCannon(player, tile); i > 0; i--) {
                    diceCount.add(9 - mod);
                }
            }

            // Check adjacent tiles for PDS coverage
            for (String adjTilePos : Adjacency.of(game, player).withSelf().into(tilePos)) {
                Tile adjTile = game.getTileByPosition(adjTilePos);
                if (adjTile == null) {
                    continue;
                }
                if (adjTile.isScar() && !player.hasTech("dsxinystar")) {
                    continue;
                }
                if (TeHelperUnits.affectedByQuietus(game, player, adjTile)) {
                    continue;
                }
                boolean sameTile = tilePos.equalsIgnoreCase(adjTilePos);

                for (UnitHolder unitHolder : adjTile.getUnitHolders().values()) {
                    // Check for Imperial II HQ on Mecatol Rex
                    if (sameTile && game.mecatols().contains(unitHolder.getName())) {
                        if (player.controlsMecatol(false) && player.getPlanets().contains("custodiavigilia")) {
                            diceCount.add(5 - mod);
                        }
                    }

                    // Check units for PDS
                    for (Map.Entry<Units.UnitKey, Integer> unitEntry :
                            unitHolder.getUnits().entrySet()) {
                        if (unitEntry.getValue() == 0) {
                            continue;
                        }

                        Units.UnitKey unitKey = unitEntry.getKey();
                        Player unitOwner =
                                game.getPlayerByColorID(unitKey.colorID()).orElse(null);
                        boolean graveholdControlled = SarcosaBreakthroughHandler.canControlNeutralStructure(
                                game, player, unitHolder, unitKey);
                        boolean borrowed = ThurvialiTechHandler.canUseStructureOnPlanetContainingUnits(
                                        game, player, unitHolder, unitKey)
                                || graveholdControlled;
                        if ((unitOwner != player && !borrowed)
                                || isTakenOverFromNeutral(game, player, unitHolder, unitKey)) {
                            continue;
                        }

                        Player effectiveOwner = graveholdControlled ? player : unitOwner;
                        UnitModel model = graveholdControlled
                                ? SarcosaBreakthroughHandler.getControlledNeutralStructureModel(
                                        game, player, unitHolder, unitKey)
                                : unitOwner == null ? null : unitOwner.getUnitFromUnitKey(unitKey);
                        if (model == null
                                || ("xxcha_mech".equalsIgnoreCase(model.getId())
                                        && ButtonHelper.isLawInPlay(game, "articles_war"))) {
                            continue;
                        }
                        if (("ralnel_destroyer2".equalsIgnoreCase(model.getId())
                                && unitHolder.getUnitCount(UnitType.Pds, player) < 1)) {
                            continue;
                        }
                        if ((model.getUnitType() == UnitType.Pds
                                        && unitOwner.hasAbility("miniaturization")
                                        && "space".equalsIgnoreCase(unitHolder.getName()))
                                || (!borrowed
                                        && ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(
                                                player, unitHolder, model))) {
                            continue;
                        }

                        int tempMod = 0;
                        if ("bentor_flagship".equalsIgnoreCase(model.getId())) {
                            tempMod += player.getNumberOfBluePrints();
                        }

                        // Check if PDS can shoot (deep space cannon or same tile)
                        if (model.getDeepSpaceCannon(effectiveOwner) || sameTile) {
                            for (int i = model.getSpaceCannonDieCount(effectiveOwner) * unitEntry.getValue();
                                    i > 0;
                                    i--) {
                                diceCount.add(model.getSpaceCannonHitsOn(effectiveOwner) - mod - tempMod);
                            }
                        } else if (game.playerHasLeaderUnlockedOrAlliance(player, "mirvedacommander")) {
                            diceCountMirveda.add(model.getSpaceCannonHitsOn(effectiveOwner) - mod - tempMod);
                        }
                    }

                    // Check planets for space cannon abilities
                    if (sameTile && player.getPlanets().contains(unitHolder.getName())) {
                        Planet planet = game.getPlanetsInfo().get(unitHolder.getName());
                        for (int i = planet.getSpaceCannonDieCount(); i > 0; i--) {
                            diceCount.add(planet.getSpaceCannonHitsOn() - mod);
                        }
                    }
                }
            }

            // Apply Mirveda Commander ability (can use one non-deep space cannon PDS)
            if (!diceCountMirveda.isEmpty()) {
                Collections.sort(diceCountMirveda);
                diceCount.add(diceCountMirveda.getFirst());
            }

            if (!diceCount.isEmpty()) {
                Collections.sort(diceCount);

                // Apply Plasma Scoring tech (duplicate best die)
                if (player.hasTech("ps")) {
                    diceCount.addFirst(diceCount.getFirst());
                }

                // Apply Argent Commander (duplicate best die)
                if (game.playerHasLeaderUnlockedOrAlliance(player, "argentcommander") || player.hasTech("tf-zealous")) {
                    diceCount.addFirst(diceCount.getFirst());
                }

                // Apply Starfall Array (duplicate best die)
                if (player.hasRelic("starfall_array")) {
                    diceCount.addFirst(diceCount.getFirst());
                }

                pdsDiceByPlayer.put(player.getUserID(), diceCount);
            }
        }

        if (pdsDiceByPlayer.isEmpty()) {
            return null;
        }

        // Calculate coverage data for each player
        Map<String, PdsCoverage> pdsCoverage = new HashMap<>();

        for (Map.Entry<String, List<Integer>> entry : pdsDiceByPlayer.entrySet()) {
            Player player = game.getPlayer(entry.getKey());
            List<Integer> diceList = entry.getValue();
            int numberOfDice = diceList.size();
            boolean rerolls = game.playerHasLeaderUnlockedOrAlliance(player, "jolnarcommander")
                    || player.hasTech("tf-tacticalbrilliance");

            float expectedHits;
            if (rerolls) {
                // With rerolls: probability of success = 1 - ((X-1)/10)²
                expectedHits = (100.0f * numberOfDice
                                - diceList.stream()
                                        .mapToInt(value -> (value - 1) * (value - 1))
                                        .sum())
                        / 100;
            } else {
                // Without rerolls: probability of success = (11-X)/10
                expectedHits = (11.0f * numberOfDice
                                - diceList.stream().mapToInt(Integer::intValue).sum())
                        / 10;
            }

            pdsCoverage.put(player.getFaction(), new PdsCoverage(numberOfDice, expectedHits, diceList, rerolls));
        }

        return pdsCoverage;
    }

    private static int checkNumberNonFighterShipsWithoutSpaceCannon(Player player, Tile tile) {
        int count = 0;
        UnitHolder space = tile.getUnitHolders().get("space");
        for (Units.UnitKey unit : space.getUnitKeys()) {
            if (!player.unitBelongsToPlayer(unit)) continue;

            List<UnitModel> ownedModels = player.getUnitsByAsyncID(unit.asyncID());
            if (ownedModels.isEmpty()) continue;

            UnitModel removedUnit = ownedModels.getFirst();
            if (removedUnit.getIsShip()
                    && !removedUnit.getAsyncId().contains("ff")
                    && removedUnit.getSpaceCannonDieCount() == 0) {
                count += space.getUnitCount(unit);
            }
        }
        return count;
    }
}
