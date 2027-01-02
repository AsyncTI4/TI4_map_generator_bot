package ti4.service.leader;

import java.util.List;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.LostLegaciesCommanderUnlockHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.BlueReverieHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.model.Mapper;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.model.UnitModel;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.unit.CheckUnitContainmentService;

@UtilityClass
public class CommanderUnlockCheckService {

    public static void checkAllPlayersInGame(Game game, String factionToCheck) {
        for (Player player : game.getRealPlayers()) {
            checkPlayer(player, factionToCheck);
        }
    }

    public static void checkPlayer(Player player, String... factionsToCheck) {
        for (String factionToCheck : factionsToCheck) {
            if (player == null || !player.isRealPlayer()) {
                continue;
            }
            if (player.hasLeader(factionToCheck + "commander")
                    && !player.hasLeaderUnlocked(factionToCheck + "commander")) {
                checkConditionsAndUnlock(player, factionToCheck, factionToCheck + "commander");
            }
            if ("stoneborn".equals(factionToCheck)
                    && player.hasLeader("stoneborncommanderdormant")
                    && !player.hasLeaderUnlocked("stoneborncommanderdormant")) {
                checkConditionsAndUnlock(player, "stoneborn", "stoneborncommanderdormant");
            }
            if ("mahact".equals(factionToCheck)
                    && player.hasLeader("mahactcommander_y")
                    && !player.hasLeaderUnlocked("mahactcommander_y")) {
                checkConditionsAndUnlock(player, "mahact_y", "mahactcommander_y");
            }
        }
    }

    private static void checkConditionsAndUnlock(Player player, String faction, String leaderId) {
        Game game = player.getGame();
        boolean shouldBeUnlocked = false;
        switch (faction) {
            // base
            case "arborec" -> {
                int num = ButtonHelper.getAmountOfSpecificUnitsOnPlanets(player, game, "infantry");
                num += ButtonHelper.getAmountOfSpecificUnitsOnPlanets(player, game, "mech");
                shouldBeUnlocked = (num >= 12);
            }
            case "saar" -> shouldBeUnlocked = (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "spacedock") >= 3);
            case "hacan" -> shouldBeUnlocked = (player.getTg() >= 10);
            case "sol" -> {
                int resources = 0;
                for (String planet : player.getPlanets()) {
                    if ("triad".equalsIgnoreCase(planet)
                            || (game.getUnitHolderFromPlanet(planet) != null
                                    && (game.getUnitHolderFromPlanet(planet).isSpaceStation()
                                            || game.getUnitHolderFromPlanet(planet)
                                                    .isFake()))) {
                        continue;
                    }
                    resources += Helper.getPlanetResources(planet, game);
                }
                shouldBeUnlocked = (resources >= 12);
            }
            case "ghost" -> shouldBeUnlocked = (ButtonHelper.getAllTilesWithAlphaNBetaNUnits(player, game) >= 3);
            case "l1z1x" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "dreadnought", false) >= 4);
            case "mentak" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "cruiser", false) >= 4);
            case "naalu" -> {
                Tile rex = game.getMecatolTile();
                if (rex != null) {
                    for (String tilePos : Adjacency.of(game, player).withSelf().into(rex.getPosition())) {
                        Tile tile = game.getTileByPosition(tilePos);
                        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                            if (unitHolder.getUnitCount(UnitType.Mech, player.getColor()) > 0
                                    || unitHolder.getUnitCount(UnitType.Infantry, player.getColor()) > 0) {
                                shouldBeUnlocked = true;
                            }
                        }
                    }
                }
            }
            case "nekro" -> {
                int threshold = 3;
                if (player.hasTech("vax")) {
                    threshold++;
                }
                if (player.hasTech("vay")) {
                    threshold++;
                }
                if (player.hasTech("resnekro")) {
                    threshold++;
                }
                shouldBeUnlocked = (player.getTechs().size() >= threshold);
            }
            case "sardakk" -> {
                int count = 0;
                for (String p : player.getPlanets()) {
                    Tile tile = game.getTileFromPlanet(p);
                    if (tile != null
                            && !tile.isHomeSystem(game)
                            && game.getUnitHolderFromPlanet(p) != null
                            && !game.getUnitHolderFromPlanet(p).isSpaceStation()) {
                        count++;
                    }
                }
                shouldBeUnlocked = (count >= 5);
            }
            case "jolnar" -> shouldBeUnlocked = (player.getTechs().size() >= 8);
            case "xxcha" -> {
                int influence = 0;
                for (String planet : player.getPlanets()) {
                    if ("triad".equalsIgnoreCase(planet)
                            || (game.getUnitHolderFromPlanet(planet) != null
                                    && (game.getUnitHolderFromPlanet(planet).isSpaceStation()
                                            || game.getUnitHolderFromPlanet(planet)
                                                    .isFake()))) {
                        continue;
                    }
                    influence += Helper.getPlanetInfluence(planet, game);
                }
                shouldBeUnlocked = (influence >= 12);
            }
            case "yssaril" ->
                shouldBeUnlocked = (player.getActionCards().size() > 7
                        || (player.getExhaustedTechs().contains("mi")
                                && player.getActionCards().size() == 7));
            case "letnev", "muaat", "winnu", "yin" -> shouldBeUnlocked = true;

            // PoK
            case "argent" -> {
                int num = ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "pds", false)
                        + ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "dreadnought", false)
                        + ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "destroyer", false)
                        + ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "warsun", false);
                if (player.hasRelic("lightrailordnance")) {
                    num += ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "spacedock", false);
                }
                shouldBeUnlocked = (num >= 6);
            }
            case "empyrean" ->
                shouldBeUnlocked = (player.getAbilityNeighbours().size()
                        >= (MegagameGroupService.isActive(game)
                                ? Math.min(
                                        MegagameGroupService.EMPYREAN_COMMANDER_NEIGHBOURS,
                                        game.getRealPlayers().size() - 1)
                                : game.getRealPlayers().size() - 1));
            case "mahact" -> shouldBeUnlocked = (player.getMahactCC().size() >= 2);
            case "mahact_y" -> shouldBeUnlocked = (player.getMahactCC().size() >= 3);
            case "naaz" ->
                shouldBeUnlocked =
                        (CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Mech)
                                        .size()
                                >= 3);
            case "nomad" -> shouldBeUnlocked = (player.getSoScored() >= 1);
            case "titans" -> {
                int num = ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "pds")
                        + ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "spacedock");
                shouldBeUnlocked = (num >= 5);
            }
            case "cabal" -> {
                int num = ButtonHelper.getNumberOfGravRiftsPlayerIsIn(player, game);
                shouldBeUnlocked = (num >= 3);
            }

            // TE
            case "bastion" -> {
                int totGalvanized = game.getTileMap().values().stream()
                        .flatMap(t -> t.getUnitHolders().values().stream())
                        .mapToInt(UnitHolder::getTotalGalvanizedCount)
                        .sum();
                shouldBeUnlocked = (totGalvanized >= 3);
            }
            case "valdyrjur" -> {
                int totalHallowed = game.getTileMap().values().stream()
                        .flatMap(tile -> tile.getUnitHolders().values().stream())
                        .mapToInt(UnitHolder::getTotalHallowedCount)
                        .sum();
                shouldBeUnlocked = totalHallowed >= 4;
            }
            case "deepwrought" ->
                shouldBeUnlocked = player.getPlanets().stream().anyMatch(s -> s.startsWith("ocean"));
            case "crimson" -> // This commander unlock is checked in @ResonanceGeneratorService and
                // TODO: (TE) @{wherever crimson destroyers are handled}
                shouldBeUnlocked = true;
            case "firmament" -> {
                for (Entry<String, List<String>> entry :
                        player.getPlotCardsFactions().entrySet()) {
                    if (entry.getValue() != null && !entry.getValue().isEmpty()) {
                        shouldBeUnlocked = true;
                        break;
                    }
                }
            }
            case "obsidian" -> {
                for (Tile t : game.getTileMap().values()) {
                    if (t.isFracture() && t.containsPlayersUnits(player)) {
                        shouldBeUnlocked = true;
                        break;
                    }
                }
            }
            case "ralnel" -> shouldBeUnlocked = true;

            // codex
            case "keleres", "redcreuss" -> shouldBeUnlocked = true;

            // DS
            case "axis" ->
                shouldBeUnlocked = (ButtonHelperAbilities.getNumberOfDifferentAxisOrdersBought(player, game) >= 4);
            case "bentor" -> shouldBeUnlocked = (player.getNumberOfBluePrints() >= 3);
            case "celdauri" ->
                shouldBeUnlocked =
                        (ButtonHelper.getNumberOfUnitsNotInOrAdjacentToHS(player, game, UnitType.Spacedock) >= 1);
            case "cheiran" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfStructuresOnNonHomePlanets(player, game) >= 4);
            case "cymiae" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "infantry", false) >= 10);
            case "dihmohn" -> shouldBeUnlocked = (ButtonHelper.getNumberOfUnitUpgrades(player) > 0);
            case "edyn" -> shouldBeUnlocked = (!game.getLaws().isEmpty());
            case "freesystems" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfUncontrolledNonLegendaryPlanets(game) == 0);
            case "ghemina" ->
                shouldBeUnlocked = ((ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "flagship", false)
                                + ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "lady", false))
                        >= 2);
            case "ghoti" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfTilesPlayerIsInWithNoPlanets(game, player) >= 3);
            case "gledge" -> shouldBeUnlocked = (ButtonHelper.checkHighestCostSystem(player, game) >= 10);
            case "kjalengard" ->
                shouldBeUnlocked = (ButtonHelperAgents.getGloryTokenTiles(game).size() >= 2);
            case "kollecc" ->
                shouldBeUnlocked = (player.getCrf() + player.getHrf() + player.getIrf() + player.getUrf() >= 4);
            case "kyro" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "infantry", false) >= 6
                        && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "fighter", false) >= 6);
            case "lanefir" -> shouldBeUnlocked = (game.getNumberOfPurgedFragments() >= 7);
            case "lizho" -> shouldBeUnlocked = (player.getTrapCardsPlanets().size() > 3);
            case "mirveda" -> shouldBeUnlocked = (ButtonHelper.getNumberOfUnitUpgrades(player) >= 2);
            case "mortheus" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfSystemsWithShipsNotAdjacentToHS(player, game) >= 3);
            case "mykomentori" -> shouldBeUnlocked = (player.getCommodities() >= 4);
            case "nivyn" -> shouldBeUnlocked = (ButtonHelper.getNumberOfNonHomeAnomaliesPlayerIsIn(game, player) >= 2);
            case "olradin" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfXTypePlanets(player, game, "industrial", true) >= 1
                        && ButtonHelper.getNumberOfXTypePlanets(player, game, "cultural", true) >= 1
                        && ButtonHelper.getNumberOfXTypePlanets(player, game, "hazardous", true) >= 1);
            case "rohdhna" -> shouldBeUnlocked = (ButtonHelper.checkHighestProductionSystem(player, game) >= 7);
            case "tnelis" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "destroyer", false) >= 6);
            case "vaden" ->
                shouldBeUnlocked = (ButtonHelper.howManyDifferentDebtPlayerHas(player)
                        > (game.getRealPlayers().size() / 2) - 1);
            case "vaylerian" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfXTypePlanets(player, game, "industrial", true) >= 3
                        || ButtonHelper.getNumberOfXTypePlanets(player, game, "cultural", true) >= 3
                        || ButtonHelper.getNumberOfXTypePlanets(player, game, "hazardous", true) >= 3);
            case "veldyr" ->
                shouldBeUnlocked = (ButtonHelperFactionSpecific.getPlayersWithBranchOffices(game, player)
                                .size()
                        >= 2);
            case "zelian" -> shouldBeUnlocked = (ButtonHelper.getNumberOfAsteroidsPlayerIsIn(game, player) >= 2);
            case "florzen", "augers", "kolume", "kortali", "khrask", "nokar", "zealots" -> shouldBeUnlocked = true;

            // BR
            case "atokera", "belkosea", "pharadn", "qhet", "toldar", "uydai", "kaltrim" -> shouldBeUnlocked = true;
            case "sarcosa" ->
                shouldBeUnlocked = game.getPlanetsPlayerIsCoexistingOn(player).size() >= 2;
            case "xin" -> shouldBeUnlocked = BlueReverieHelper.hasXinCommanderUnlock(player, game);

            // Whispers from the Void
            case "arvaxi", "kalora" -> shouldBeUnlocked = true;
            case "lunarium" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "carrier", false) >= 4);
            case "tyris" ->
                shouldBeUnlocked =
                        (ButtonHelper.getNumberOfUnitsNotInOrAdjacentToHS(player, game, UnitType.Infantry) >= 5);
            case "vyserix" -> {
                int num = 0;
                for (String planetID : player.getPlanets()) {
                    Planet planet = ButtonHelper.getUnitHolderFromPlanetName(planetID, game);
                    if (planet != null && !planet.getTechSpecialities().isEmpty()) num++;
                }
                shouldBeUnlocked = (num >= 3);
            }
            case "zephyrion" -> {
                int num = ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "pds", false)
                        + ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "cruiser", false);
                shouldBeUnlocked = (num >= 7);
            }

            // BEANS
            case "ashen" -> shouldBeUnlocked = true;
            case "crystellum" ->
                shouldBeUnlocked = ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "fighter", false) >= 12;
            case "dream" -> {
                int eligibleSystems = 0;
                for (Tile tile : game.getTileMap().values()) {
                    if (!tile.isHomeSystem(game)
                            && tile.isAnomaly(game, player)
                            && FoWHelper.playerHasActualShipsInSystem(player, tile)) {
                        eligibleSystems++;
                    }
                }

                shouldBeUnlocked = eligibleSystems >= 2;
            }
            case "iron" ->
                shouldBeUnlocked = game.getTileMap().values().stream()
                        .anyMatch(tile -> Helper.getProductionValue(player, game, tile, false) >= 10);
            case "ta" -> {
                int eligiblePlanets = 0;
                for (String planetName : player.getPlanets()) {
                    Tile tile = game.getTileFromPlanet(planetName);
                    Planet planet = tile == null ? null : tile.getUnitHolderFromPlanet(planetName);

                    if (planet == null || !TaAbilityHandler.planetHasNonWorldshaperAttachment(tile, planetName)) {
                        continue;
                    }

                    eligiblePlanets++;
                }

                shouldBeUnlocked = eligiblePlanets >= 4;
            }
            case "netrunners" -> {
                int sharedTechColors = (int) TechnologyType.mainFour.stream()
                        .filter(color -> player.getTechs().stream()
                                .map(Mapper::getTech)
                                .filter(Objects::nonNull)
                                .filter(tech -> !tech.isUnitUpgrade())
                                .filter(tech -> tech.getTypes().contains(color))
                                .anyMatch(tech -> game.getRealPlayersExcludingThis(player).stream()
                                        .anyMatch(other -> other.hasTech(tech.getAlias()))))
                        .count();

                shouldBeUnlocked = sharedTechColors == TechnologyType.mainFour.size();
            }
            case "natau" ->
                shouldBeUnlocked = game.getTileMap().values().stream()
                                .filter(tile -> FoWHelper.playerHasActualShipsInSystem(player, tile))
                                .filter(tile -> tile.isAnomaly(game, player)
                                        || Adjacency.of(game, player).forEffects().from(tile.getPosition()).stream()
                                                .map(game::getTileByPosition)
                                                .anyMatch(adjacent ->
                                                        adjacent != null && adjacent.isAnomaly(game, player)))
                                .count()
                        >= 4;
            case "valhavn" ->
                shouldBeUnlocked = game.getTileMap().values().stream()
                                .filter(tile -> tile.getPlanetUnitHolders().stream()
                                        .anyMatch(planet -> planet.getUnitCount(UnitType.Pds, player) > 0
                                                && planet.getUnitCount(UnitType.Infantry, player) >= 3))
                                .count()
                        >= 2;
            case "migo" -> {
                int techSpecialtyPlanets = player.getPlanets().stream()
                        .map(game.getPlanetsInfo()::get)
                        .filter(Objects::nonNull)
                        .filter(planet -> !planet.getTechSpecialities().isEmpty())
                        .map(Planet::getName)
                        .collect(Collectors.toSet())
                        .size();

                shouldBeUnlocked = techSpecialtyPlanets >= 4;
            }
            case "deep" ->
                shouldBeUnlocked = game.getTileMap().values().stream()
                                .filter(tile -> tile.getPlanetUnitHolders().isEmpty())
                                .filter(tile -> ButtonHelper.checkNumberNonFighterShips(player, tile, false) > 0)
                                .count()
                        >= 3;
            case "bloom" -> {
                List<Planet> coexistingPlanets = game.getPlanetsPlayerIsCoexistingOn(player).stream()
                        .map(game::getUnitHolderFromPlanet)
                        .filter(Objects::nonNull)
                        .toList();
                shouldBeUnlocked = coexistingPlanets.stream()
                        .filter(planet -> planet.getPlanetTypes().contains("cultural"))
                        .anyMatch(cultural -> coexistingPlanets.stream()
                                .filter(planet -> !planet.getName().equals(cultural.getName()))
                                .filter(planet -> planet.getPlanetTypes().contains("industrial"))
                                .anyMatch(industrial -> coexistingPlanets.stream()
                                        .filter(planet -> !planet.getName().equals(cultural.getName()))
                                        .filter(planet -> !planet.getName().equals(industrial.getName()))
                                        .anyMatch(planet ->
                                                planet.getPlanetTypes().contains("hazardous"))));
            }
            case "choir" ->
                shouldBeUnlocked = game.getTileMap().values().stream()
                                .flatMap(tile -> tile.getUnitHolders().values().stream())
                                .flatMap(unitHolder -> unitHolder.getUnitKeys().stream()
                                        .filter(unitKey -> {
                                            UnitModel unitModel = game.getUnitFromUnitKey(unitKey);
                                            return unitModel != null && unitModel.getIsShip();
                                        })
                                        .mapToInt(unitHolder::getDamagedUnitCount)
                                        .boxed())
                                .mapToInt(Integer::intValue)
                                .sum()
                        >= 3;

            // theodisi
            case "ardentia",
                    "verydith",
                    "myrr",
                    "kairn",
                    "kryxos",
                    "arcanum",
                    "xytheris",
                    "oblivion",
                    "revenant",
                    "revenantponthous",
                    "revenantoblivion",
                    "revenantxytheris",
                    "revenantvanguard",
                    "revenantveylor",
                    "thrones",
                    "ponthous",
                    "scrapyard",
                    "stoneborn",
                    "morpha",
                    "thurviali" ->
                shouldBeUnlocked =
                        LostLegaciesCommanderUnlockHandler.meetsCommanderUnlockCondition(player, game, faction);

            case "xyrix" -> shouldBeUnlocked = true;
            case "jotunn" ->
                shouldBeUnlocked = game.getTileMap().values().stream()
                        .anyMatch(tile -> JotunnAbilityHandler.getJotunnStructureCount(player, tile) >= 3);
            case "brynfolk" -> {
                Planet blot = game.getUnitHolderFromPlanet("blot");
                shouldBeUnlocked = blot != null && blot.getResources() + blot.getInfluence() >= 3;
            }
            case "vaettir" ->
                shouldBeUnlocked = (ButtonHelper.getNumberOfXTypePlanets(player, game, "industrial", true) >= 1
                        && ButtonHelper.getNumberOfXTypePlanets(player, game, "cultural", true) >= 1
                        && ButtonHelper.getNumberOfXTypePlanets(player, game, "hazardous", true) >= 1);
        }
        if (shouldBeUnlocked) {
            UnlockLeaderService.unlockLeader(leaderId, game, player);
        }
    }
}
