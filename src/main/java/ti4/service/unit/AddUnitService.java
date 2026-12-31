package ti4.service.unit;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.KeeperCarapaceHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.myrr.MyrrLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorUnitHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.WftvMonumentsHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.ColorEmojis;
import ti4.service.game.MonumentsService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.planet.AddPlanetToPlayAreaService;
import ti4.service.planet.FlipTileService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
public class AddUnitService {

    public static void addUnits(GenericInteractionCreateEvent event, Game game, List<RemovedUnit> removedUnits) {
        for (RemovedUnit unit : removedUnits) {
            unit.uh().addUnitsWithStates(unit.unitKey(), unit.states());

            Tile tile = unit.tile();
            tile = FlipTileService.flipTileIfNeeded(tile, game);
            AddPlanetToPlayAreaService.addPlanetToPlayArea(
                    event, tile, unit.uh().getName(), game);
            Player player = game.getPlayerFromColorOrFaction(unit.unitKey().colorID());
            handlePostAddUnitPlayerEffects(
                    event, game, tile, unit.unitKey(), unit.uh().getName(), player, unit.getTotalRemoved());

            String color = unit.unitKey().colorID();
            handleFogOfWar(tile, color, game, unit.unitKey() + " " + unit.getTotalRemoved());
            checkFleetCapacity(tile, color, game);
        }
    }

    public static void addUnits(
            GenericInteractionCreateEvent event, Tile tile, Game game, String color, List<RemovedUnit> removedUnits) {
        for (RemovedUnit unit : removedUnits) {
            unit.uh().addUnitsWithStates(unit.unitKey(), unit.states());

            tile = FlipTileService.flipTileIfNeeded(tile, game);
            AddPlanetToPlayAreaService.addPlanetToPlayArea(
                    event, tile, unit.uh().getName(), game);
            Player player = game.getPlayerFromColorOrFaction(unit.unitKey().colorID());
            handlePostAddUnitPlayerEffects(
                    event, game, tile, unit.unitKey(), unit.uh().getName(), player, unit.getTotalRemoved());
        }
        String unitList = String.join(
                ", ",
                removedUnits.stream()
                        .map(unit -> unit.unitKey() + " " + unit.getTotalRemoved())
                        .toList());
        handleFogOfWar(tile, color, game, unitList);
        checkFleetCapacity(tile, color, game);
    }

    public static void addUnits(
            GenericInteractionCreateEvent event,
            Tile tile,
            Game game,
            String color,
            String unitList,
            List<RemovedUnit> removed) {
        if (TwilightsFallMonumentsButtonHandler.blocksCoexistence(game, tile, unitList)) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("common.unitsCannotPlacedIntoCoexistence").build(game));
            return;
        }
        List<ParsedUnit> parsedUnits = ParseUnitService.getParsedUnits(event, color, tile, unitList);
        for (ParsedUnit parsedUnit : parsedUnits) {
            List<Integer> states = pickStatesForAddedUnit(parsedUnit, removed);
            tile.getUnitHolders().get(parsedUnit.location()).addUnitsWithStates(parsedUnit.unitKey(), states);
            tile = FlipTileService.flipTileIfNeeded(tile, game);
            Player player =
                    game.getPlayerFromColorOrFaction(parsedUnit.unitKey().colorID());
            if (player == null
                    || parsedUnit.unitKey().unitType() != UnitType.Pds
                    || !KeeperCarapaceHandler.isCoexistencePlacement(game, player, parsedUnit.location())) {
                AddPlanetToPlayAreaService.addPlanetToPlayArea(event, tile, parsedUnit.location(), game);
            }
            handlePostAddUnitPlayerEffects(
                    event, game, tile, parsedUnit.unitKey(), parsedUnit.location(), player, parsedUnit.count());
        }

        handleFogOfWar(tile, color, game, unitList);
        checkFleetCapacity(tile, color, game);
    }

    public static void addUnits(
            GenericInteractionCreateEvent event, Tile tile, Game game, String color, String unitList) {
        if (TwilightsFallMonumentsButtonHandler.blocksCoexistence(game, tile, unitList)) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("common.unitsCannotPlacedIntoCoexistence").build(game));
            return;
        }
        List<ParsedUnit> parsedUnits = ParseUnitService.getParsedUnits(event, color, tile, unitList);
        for (ParsedUnit parsedUnit : parsedUnits) {
            tile.addUnit(parsedUnit.location(), parsedUnit.unitKey(), parsedUnit.count());
            tile = FlipTileService.flipTileIfNeeded(tile, game);
            Player player =
                    game.getPlayerFromColorOrFaction(parsedUnit.unitKey().colorID());
            if (player == null
                    || parsedUnit.unitKey().unitType() != UnitType.Pds
                    || !KeeperCarapaceHandler.isCoexistencePlacement(game, player, parsedUnit.location())) {
                AddPlanetToPlayAreaService.addPlanetToPlayArea(event, tile, parsedUnit.location(), game);
            }
            handlePostAddUnitPlayerEffects(
                    event, game, tile, parsedUnit.unitKey(), parsedUnit.location(), player, parsedUnit.count());
            MyrrLeadersHandler.resolveMyrrCommander(
                    event, game, player, tile, parsedUnit.unitKey(), parsedUnit.location(), parsedUnit.count());
            if (game.isMonumentsMode()
                    && player != null
                    && MonumentsService.isMonumentOnBoard(game, player, "norr_monument")
                    && parsedUnit.unitKey().unitType() == UnitType.Monument) {
                MonumentsButtonHandler.sendFireflyProduction(game, player, 3, 0);
            }
        }

        handleFogOfWar(tile, color, game, unitList);
        checkFleetCapacity(tile, color, game);
    }

    /**
     * Ignore any locations in the provided unit list, and place them all in "default" locations.
     * This is useful when the unitList is for a different tile than what you're placing.
     * Ex. You draft a starting fleet, and place it on a different home system.
     */
    public static void addUnitsToDefaultLocations(
            GenericInteractionCreateEvent event, Tile tile, Game game, String color, String unitList) {
        Player player = game.getPlayerFromColorOrFaction(color);
        if (player == null) {
            throw new IllegalArgumentException("No player found for color/faction: " + color);
        }
        // Combine units of the same type, ignoring location
        Map<UnitType, Integer> unitCounts = Helper.getUnitList(unitList);
        // Get the planet names, ordered by resources descending
        List<String> planetNames = tile.getPlanetUnitHolders().stream()
                .sorted((ph1, ph2) -> Integer.compare(
                        ph2.getPlanetModel().getResources(),
                        ph1.getPlanetModel().getResources()))
                .map(UnitHolder::getName)
                .toList();

        // Distribute non-space units amongst planets evenly, and dump ships into space
        List<ParsedUnit> assignedUnits = new ArrayList<>();
        for (Entry<UnitType, Integer> entry : unitCounts.entrySet()) {
            UnitType unitType = entry.getKey();
            Integer totalAmt = entry.getValue();
            String asyncId = unitType.getValue().toLowerCase();
            if (player.getUnitsByAsyncID(asyncId).isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        game.getActionsChannel(),
                        "Player " + player.getFactionEmojiOrColor() + " does not have any units of type "
                                + unitType.humanReadableName() + ". Skipping.");
                continue;
            }
            UnitModel mod = player.getUnitsByAsyncID(asyncId).getFirst();
            // Ships go to space
            if (mod.getIsShip()
                    || (unitType == UnitType.Spacedock
                            && (player.hasUnit("saar_spacedock") || player.hasUnit("tf-floatingfactory")))) {
                assignedUnits.add(new ParsedUnit(Units.getUnitKey(unitType, color), totalAmt, Constants.SPACE));
                continue;
            }

            // Non-ships get distributed to planets, prioritizing high-resource planets
            if (planetNames.isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        game.getActionsChannel(),
                        Msg.of("common.addUnit.couldNotFindAnyPlanets")
                                .with("unitList", String.valueOf(unitList))
                                .build(game));
                continue;
            }
            int minUnitsPerPlanet = totalAmt / planetNames.size();
            int remainder = totalAmt % planetNames.size();
            for (int i = 0; i < planetNames.size(); i++) {
                int amtForThisPlanet = minUnitsPerPlanet + (i < remainder ? 1 : 0);
                if (amtForThisPlanet > 0) {
                    assignedUnits.add(
                            new ParsedUnit(Units.getUnitKey(unitType, color), amtForThisPlanet, planetNames.get(i)));
                }
            }
        }

        // Now actually add the units
        StringBuilder unitListBuilder = new StringBuilder();
        boolean first = true;
        for (ParsedUnit parsedUnit : assignedUnits) {
            tile.addUnit(parsedUnit.location(), parsedUnit.unitKey(), parsedUnit.count());
            tile = FlipTileService.flipTileIfNeeded(tile, game);
            AddPlanetToPlayAreaService.addPlanetToPlayArea(event, tile, parsedUnit.location(), game);
            if (parsedUnit.unitKey() == null) {
                continue;
            }
            handlePostAddUnitPlayerEffects(
                    event, game, tile, parsedUnit.unitKey(), parsedUnit.location(), player, parsedUnit.count());
            if (!first) {
                unitListBuilder.append(", ");
            }
            unitListBuilder
                    .append(parsedUnit.count())
                    .append(' ')
                    .append(parsedUnit.unitKey().asyncID())
                    .append(' ')
                    .append(parsedUnit.location());
            first = false;
        }

        handleFogOfWar(tile, color, game, unitListBuilder.toString());
        checkFleetCapacity(tile, color, game);
    }

    private static void handleFogOfWar(Tile tile, String color, Game game, String unitList) {
        if (!game.isFowMode()) return;

        if (isTileAlreadyPinged(game, tile)) return;

        FoWHelper.pingSystem(
                game,
                tile.getPosition(),
                Msg.of("fow.system.unitsModified")
                        .with("color", ColorEmojis.getColorEmojiWithName(color, Lang.of(game)))
                        .with("units", unitList)
                        .build(game));

        markTileAsPinged(game, tile);
    }

    private static boolean isTileAlreadyPinged(Game game, Tile tile) {
        return game.getListOfTilesPinged().contains(tile.getPosition());
    }

    private static void markTileAsPinged(Game game, Tile tile) {
        game.setTileAsPinged(tile.getPosition());
    }

    private static void handlePostAddUnitPlayerEffects(
            GenericInteractionCreateEvent event,
            Game game,
            Tile tile,
            Units.UnitKey unitKey,
            String location,
            Player player,
            int amount) {
        if (player == null) {
            return;
        }

        if (player.hasUnit("ta_flagship") && unitKey.unitType() == UnitType.Flagship) {
            TaUnitHandler.offerWorldshaperOnFlagshipPlacement(event, game, unitKey, location, tile);
        }
        if (unitKey.unitType() == UnitType.Aurelion) {
            ThronesUnitHandler.syncAurelionStation(game, player);
        }
        if (player.hasUnit("stoneborn_flagship") && unitKey.unitType() == UnitType.Flagship) {
            StonebornUnitHandler.syncMobileMountain(game, player);
        }
        if (player.ownsUnit("veylor_mech")) {
            VeylorUnitHandler.checkVeylorMech(game);
        }
        if (unitKey.unitType() == UnitType.Mech && player.hasAbility("harvest")) {
            MigoUnitHandler.syncNevermen(game);
            CommanderUnlockCheckService.checkPlayer(player, "migo");
            MigoLeadersHandler.syncMigoCommanderBonus(game);
            MigoAbilityHandler.reconcileHarvestCards(game, player);
            MigoAbilityHandler.offerMechHarvestChoices(game, player);
        }
        if (unitKey.unitType() == UnitType.Monument) {
            MonumentsService.syncKyroReliquaryAttachment(game, player);
            MonumentsService.syncZelianAsteroidFieldToken(game);
        }
        if (WftvMonumentsHandler.isStructure(player, unitKey)) {
            WftvMonumentsHandler.syncVaxelDeepworks(game);
        }

        if (!(event instanceof ButtonInteractionEvent buttonEvent)
                || !buttonEvent.getComponentId().contains("place_")) {
            MonumentsButtonHandler.offerCenotaph(game, player, tile, unitKey, location, amount);
        }
        CommanderUnlockCheckService.checkPlayer(
                player,
                "dream",
                "ghemina",
                "myrr",
                "oblivion",
                "revenantxytheris",
                "thrones",
                "crystellum",
                "scrapyard",
                "thurviali",
                "sarcosa",
                "xin",
                "valhavn",
                "deep",
                "jotunn");
    }

    private static void checkFleetCapacity(Tile tile, String color, Game game) {
        Player player = game.getPlayerFromColorOrFaction(color);
        if (player != null) {
            ButtonHelper.checkFleetAndCapacity(player, game, tile);
        }
    }

    private static List<Integer> pickStatesForAddedUnit(ParsedUnit unit, List<RemovedUnit> removed) {
        int amtRemaining = unit.count();
        List<Integer> states = UnitState.emptyList();
        for (UnitState state : UnitState.defaultAddStatusOrder()) {
            for (RemovedUnit rm : removed) {
                if (!rm.unitKey().equals(unit.unitKey())) continue;
                if (rm.getTotalRemoved() == 0) continue; // depleted

                int amtRemoved = UnitHolder.getUnitStateCount(rm.states(), state);
                if (amtRemoved > 0 && amtRemaining > 0) {
                    int take = Math.min(amtRemaining, amtRemoved);
                    rm.states().set(state.ordinal(), amtRemoved - take);
                    states.set(state.ordinal(), states.get(state.ordinal()) + take);
                    amtRemaining -= take;
                }
            }
        }
        if (amtRemaining > 0) {
            states.set(0, states.getFirst() + amtRemaining);
        }
        return states;
    }
}
