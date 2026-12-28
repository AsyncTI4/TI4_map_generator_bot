package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
public class AeternaAbilityHandler {
    private static final String CYCLE_ACTION_CAPTURE = "cycleOfReclamationActionCapture_";
    private static final String FULL_MOON = "full_moonphase";
    private static final String WAXING_MOON = "waxing_moonphase";
    private static final String WANING_MOON = "waning_moonphase";
    private static final String NEW_MOON = "new_moonphase";
    private static final String HALF_MOON = "half_moonphase";
    private static final String MOON_RETURN_COST = "moonReturnCost_";
    private static final String HALF_MOON_PLACEMENT = "halfMoonPlacement_";
    private static final String HALF_MOON_SYSTEM = "halfMoonSystem_";
    private static final String HALF_MOON_UNIT = "halfMoonUnit_";
    private static final String HALF_MOON_DONE = "halfMoonDone";
    private static final String HALF_MOON_CANCEL = "halfMoonCancel";

    public static Button getWaxingMoonButton(Player player) {
        return Buttons.green(player.factionButtonChecker() + "startMoonReturn_" + WAXING_MOON, "Use Waxing Moon");
    }

    public static Button getFullMoonButton(Player player) {
        return Buttons.green(player.factionButtonChecker() + "startMoonReturn_" + FULL_MOON, "Use Full Moon");
    }

    public static Button getWaningMoonButton(Player player) {
        return Buttons.green(player.factionButtonChecker() + "startMoonReturn_" + WANING_MOON, "Use Waning Moon");
    }

    public static Button getHalfMoonButton(Player player) {
        return Buttons.green(
                player.factionButtonChecker() + "newMoonChoose",
                Msg.of("common.actionMenu.use.button").with("name", "Half Moon"),
                player);
    }

    public static Button getNewMoonButton(Player player) {
        return Buttons.green(
                player.factionButtonChecker() + "newMoonCapture",
                Msg.of("common.actionMenu.use.button").with("name", "New Moon"),
                player);
    }

    public static boolean canReturnCapturedNeutralUnits(Game game, Player player, int minimumCost) {
        return getCapturedNeutralUnits(game, player).stream()
                        .mapToInt(unitKey -> getUnitCost(game, unitKey)
                                * player.getNomboxTile().getSpaceUnitHolder().getUnitCount(unitKey))
                        .sum()
                >= minimumCost * 2;
    }

    @ButtonHandler("startMoonReturn_")
    public static void startMoonReturn(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String relic = buttonID.substring("startMoonReturn_".length());
        int minimumCost = getMoonReturnMinimumCost(relic);
        if (minimumCost == 0
                || !player.hasRelicReady(relic)
                || !canReturnCapturedNeutralUnits(game, player, minimumCost)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "This moon phase relic cannot be used right now.");
            return;
        }

        player.addExhaustedRelic(relic);
        game.setStoredValue(getMoonReturnCostKey(player, relic), "0");
        sendMoonReturnButtons(event, game, player, relic);
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("returnMoonNeutral_")
    public static void returnMoonNeutral(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("returnMoonNeutral_".length()).split("\\|", 2);
        if (parts.length != 2) return;

        String relic = parts[0];
        String storedCost = game.getStoredValue(getMoonReturnCostKey(player, relic));
        if (storedCost.isEmpty() || !player.getExhaustedRelics().contains(relic)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That Moon Phase effect is no longer pending.");
            return;
        }

        UnitKey unitKey = getCapturedNeutralUnits(game, player).stream()
                .filter(unit -> unit.asyncID().equals(parts[1]))
                .findFirst()
                .orElse(null);
        if (unitKey == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That captured neutral unit is no longer available.");
            return;
        }

        player.getNomboxTile().getSpaceUnitHolder().removeUnit(unitKey, 1);
        int totalCost = Integer.parseInt(storedCost) + getUnitCost(game, unitKey);
        int minimumCost = getMoonReturnMinimumCost(relic);
        if (totalCost < minimumCost * 2) {
            game.setStoredValue(getMoonReturnCostKey(player, relic), Integer.toString(totalCost));
            sendMoonReturnButtons(event, game, player, relic);
            ButtonHelper.deleteMessage(event);
            return;
        }

        game.removeStoredValue(getMoonReturnCostKey(player, relic));
        ButtonHelper.deleteMessage(event);
        resolveMoonReturnEffect(event, game, player, relic);
    }

    @ButtonHandler("cancelMoonReturn_")
    public static void cancelMoonReturn(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String relic = buttonID.substring("cancelMoonReturn_".length());
        String paid = game.getStoredValue(getMoonReturnCostKey(player, relic));
        if (paid.isEmpty()) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (Integer.parseInt(paid) > 0) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "You have already returned a unit; finish returning the required combined cost.");
            return;
        }
        game.removeStoredValue(getMoonReturnCostKey(player, relic));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("fullMoonStructure_")
    public static void chooseFullMoonStructurePlanet(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String structure = buttonID.substring("fullMoonStructure_".length());
        if (!List.of("sd", "pds", "monument").contains(structure)) return;

        if ("monument".equals(structure)) {
            if (!game.isMonumentsMode() || player.getUnitByBaseType("monument") == null) {
                return;
            }
            List<Button> buttons =
                    Helper.getPlanetPlaceUnitButtons(player, game, "monument", "placeOneNDone_skipbuild");
            if (buttons.isEmpty() && player.hasUnit("empyrean_monument")) {
                buttons = MonumentsPoKButtonHandler.getPanopticonPlacementButtons(game, player);
            }
            if (buttons.isEmpty()) {
                return;
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    player.hasUnit("empyrean_monument")
                            ? "Please choose the empty system in which to place _The Panopticon_ in space."
                            : "Please choose a planet on which to place the structure.",
                    buttons);
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> buttons = player.getPlanets().stream()
                .filter(planet -> game.getUnitHolderFromPlanet(planet) != null)
                .filter(planet -> !game.getUnitHolderFromPlanet(planet).isSpaceStation(game))
                .filter(planet -> game.getUnitHolderFromPlanet(planet).getTokenList().stream()
                        .noneMatch(token -> token.contains("dmz")))
                .filter(planet -> "pds".equals(structure)
                        || game.getUnitHolderFromPlanet(planet).getUnitCount(UnitType.Spacedock, player) == 0)
                .sorted()
                .map(planet -> Buttons.green(
                        player.factionButtonChecker() + "placeOneNDone_skipbuild_" + structure + "_" + planet,
                        Helper.getPlanetRepresentation(planet, game)))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "There are no eligible planets for that structure.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("homebrew.aeternaAbility.choosePlanetWhichPlaceStructure")
                        .build(game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("newMoonChoose")
    public static void chooseNewMoon(ButtonInteractionEvent event, Game game, Player player) {
        if (!player.isActivePlayer() || !player.hasRelicReady(HALF_MOON)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "_Half Moon_ may only be used during your action.");
            return;
        }
        if (getCapturedNeutralUnits(game, player).isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "You have no captured neutral units to place.");
            return;
        }
        sendHalfMoonSystemButtons(event, game, player, 0);
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("newMoonCapture")
    public static void captureNeutralCruiser(ButtonInteractionEvent event, Game game, Player player) {
        if (!player.hasRelicReady(NEW_MOON)) return;
        player.addExhaustedRelic(NEW_MOON);
        AddUnitService.addUnits(
                event, player.getNomboxTile(), game, game.getNeutral().getColor(), "1 cruiser");
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation() + " exhausted _New Moon_ and captured 1 neutral cruiser.");
        ButtonHelper.deleteMessage(event);
        ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
    }

    @ButtonHandler(HALF_MOON_SYSTEM)
    public static void chooseHalfMoonSystem(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!player.isActivePlayer() || !player.hasRelicReady(HALF_MOON)) return;
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event,
                event.getMessageChannel(),
                getHalfMoonSystemButtons(game, player),
                "Please choose the system in which to place captured neutral units with _Half Moon_.",
                player.factionButtonChecker() + HALF_MOON_SYSTEM,
                buttonID)) {
            return;
        }
        String position = buttonID.substring(HALF_MOON_SYSTEM.length());
        Tile tile = game.getTileByPosition(position);
        if (tile == null || tile.isHomeSystem(game) || hasPlayersShips(tile, game)) return;

        game.setStoredValue(getHalfMoonPlacementKey(player), position + "|0");
        sendHalfMoonUnitButtons(event, game, player, tile, 0);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(HALF_MOON_UNIT)
    public static void placeHalfMoonUnit(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        HalfMoonPlacement placement = getHalfMoonPlacement(game, player);
        if (!player.isActivePlayer() || !player.hasRelicReady(HALF_MOON) || placement == null) return;

        UnitKey unitKey = getCapturedNeutralUnits(game, player).stream()
                .filter(unit -> unit.asyncID().equals(buttonID.substring(HALF_MOON_UNIT.length())))
                .findFirst()
                .orElse(null);
        Tile tile = game.getTileByPosition(placement.position());
        if (unitKey == null || tile == null || tile.isHomeSystem(game) || hasPlayersShips(tile, game)) return;

        player.getNomboxTile().getSpaceUnitHolder().removeUnit(unitKey, 1);
        AddUnitService.addUnits(event, tile, game, game.getNeutral().getColor(), "1 " + unitKey.unitName());
        int placedUnits = placement.placedUnits() + 1;
        game.setStoredValue(getHalfMoonPlacementKey(player), placement.position() + "|" + placedUnits);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.aeternaAbility.placed1NeutralInWithHalf")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with(
                                "unit",
                                Msg.of("common.unitType.name")
                                        .with("unit", unitKey.unitType().plainName())
                                        .with("name", unitKey.humanReadableName()))
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game));
        sendHalfMoonUnitButtons(event, game, player, tile, placedUnits);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(HALF_MOON_DONE)
    public static void finishHalfMoon(ButtonInteractionEvent event, Game game, Player player) {
        HalfMoonPlacement placement = getHalfMoonPlacement(game, player);
        if (placement == null || placement.placedUnits() < 1 || !player.hasRelicReady(HALF_MOON)) return;

        player.addExhaustedRelic(HALF_MOON);
        game.removeStoredValue(getHalfMoonPlacementKey(player));
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation() + " exhausted _Half Moon_ after placing "
                        + placement.placedUnits() + " captured neutral "
                        + (placement.placedUnits() == 1 ? "unit." : "units."));
        ButtonHelper.deleteMessage(event);
        ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
    }

    @ButtonHandler(HALF_MOON_CANCEL)
    public static void cancelHalfMoon(ButtonInteractionEvent event, Game game, Player player) {
        HalfMoonPlacement placement = getHalfMoonPlacement(game, player);
        if (placement != null && placement.placedUnits() > 0) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "You have already placed a unit; finish resolving _Half Moon_.");
            return;
        }
        game.removeStoredValue(getHalfMoonPlacementKey(player));
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getHalfMoonSystemButtons(Game game, Player player) {
        Set<String> visible = game.isFowMode() ? FoWHelper.getTilePositionsToShow(game, player) : null;
        return game.getTileMap().values().stream()
                .filter(tile -> visible == null || visible.contains(tile.getPosition()))
                .filter(tile -> !tile.getTileModel().isHyperlane())
                .filter(tile -> !tile.isHomeSystem(game))
                .filter(tile -> !hasPlayersShips(tile, game))
                .sorted(Comparator.comparing(Tile::getPosition))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + HALF_MOON_SYSTEM + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    private static void sendHalfMoonSystemButtons(
            GenericInteractionCreateEvent event, Game game, Player player, int page) {
        List<Button> buttons = getHalfMoonSystemButtons(game, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "There are no eligible systems.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("homebrew.aeternaAbility.chooseSystemWhichPlaceCaptured").build(game),
                NewStuffHelper.buttonPagination(buttons, player.factionButtonChecker() + HALF_MOON_SYSTEM, page));
    }

    private static void sendHalfMoonUnitButtons(
            ButtonInteractionEvent event, Game game, Player player, Tile tile, int placedUnits) {
        List<Button> buttons = getCapturedNeutralUnits(game, player).stream()
                .map(unitKey -> Buttons.green(
                        player.factionButtonChecker() + HALF_MOON_UNIT + unitKey.asyncID(),
                        "Place " + unitKey.humanReadableName()))
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        if (placedUnits > 0) {
            buttons.add(Buttons.green(player.factionButtonChecker() + HALF_MOON_DONE, "Done Placing Units"));
        } else {
            buttons.add(Buttons.red(player.factionButtonChecker() + HALF_MOON_CANCEL, "Cancel"));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("homebrew.aeternaAbility.chooseCapturedNeutralUnitsPlace")
                        .with("tile", String.valueOf(tile.getRepresentationForButtons(game, player)))
                        .build(game),
                buttons);
    }

    private static HalfMoonPlacement getHalfMoonPlacement(Game game, Player player) {
        String[] values = game.getStoredValue(getHalfMoonPlacementKey(player)).split("\\|", 2);
        if (values.length != 2) return null;
        try {
            return new HalfMoonPlacement(values[0], Integer.parseInt(values[1]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String getHalfMoonPlacementKey(Player player) {
        return HALF_MOON_PLACEMENT + player.getFaction();
    }

    private record HalfMoonPlacement(String position, int placedUnits) {}

    public static void offerCycleOfReclamationCapture(
            GenericInteractionCreateEvent event, Game game, List<RemovedUnit> destroyedUnits, boolean combat) {
        if (destroyedUnits.isEmpty()) return;
        for (Player aeterna : game.getRealPlayers()) {
            if (!aeterna.hasAbility("cycle_of_reclamation")) continue;
            String actionCaptureKey = CYCLE_ACTION_CAPTURE + aeterna.getFaction();
            if (!game.getPhaseOfGame().startsWith("agenda")
                    && !game.getStoredValue(actionCaptureKey).isEmpty()) {
                continue;
            }
            boolean nearby =
                    destroyedUnits.stream().anyMatch(unit -> isInOrAdjacentToAeternaUnits(game, aeterna, unit));
            if (!nearby) continue;

            if (!game.getPhaseOfGame().startsWith("agenda")) {
                game.setStoredValue(actionCaptureKey, "used");
            }
            AddUnitService.addUnits(
                    event, aeterna.getNomboxTile(), game, game.getNeutral().getColor(), "1 destroyer");
            MessageHelper.sendMessageToChannel(
                    aeterna.getCorrectChannel(),
                    aeterna.getRepresentation() + " captured 1 neutral destroyer with **Cycle of Reclamation**.");
        }
    }

    public static void clearCycleOfReclamationActionCaptures(Game game) {
        for (Player player : game.getRealPlayers()) {
            game.removeStoredValue(CYCLE_ACTION_CAPTURE + player.getFaction());
        }
    }

    private static void sendMoonReturnButtons(ButtonInteractionEvent event, Game game, Player player, String relic) {
        List<Button> buttons = getCapturedNeutralUnits(game, player).stream()
                .map(unitKey -> Buttons.green(
                        player.factionButtonChecker() + "returnMoonNeutral_" + relic + "|" + unitKey.asyncID(),
                        "Return " + unitKey.humanReadableName() + " (" + formatCost(getUnitCost(game, unitKey)) + ")"))
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        int paid = Integer.parseInt(game.getStoredValue(getMoonReturnCostKey(player, relic)));
        if (paid == 0) {
            buttons.add(Buttons.red(player.factionButtonChecker() + "cancelMoonReturn_" + relic, "Cancel"));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", please choose captured neutral units to return with a combined cost of "
                        + getMoonReturnMinimumCost(relic) + " or more (currently " + formatCost(paid) + ").",
                buttons);
    }

    private static void resolveMoonReturnEffect(ButtonInteractionEvent event, Game game, Player player, String relic) {
        switch (relic) {
            case FULL_MOON -> {
                List<Button> buttons = new ArrayList<>(List.of(
                        Buttons.green(player.factionButtonChecker() + "fullMoonStructure_sd", "Place 1 Space Dock"),
                        Buttons.green(player.factionButtonChecker() + "fullMoonStructure_pds", "Place 1 PDS")));
                if (game.isMonumentsMode()
                        && player.getUnitByBaseType("monument") != null
                        && (!Helper.getPlanetPlaceUnitButtons(player, game, "monument", "placeOneNDone_skipbuild")
                                        .isEmpty()
                                || !MonumentsPoKButtonHandler.getPanopticonPlacementButtons(game, player)
                                        .isEmpty())) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "fullMoonStructure_monument", "Place 1 Monument"));
                }
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentation() + ", please choose the structure to place due to _Full Moon_.",
                        buttons);
            }
            case WAXING_MOON -> {
                ActionCardHelper.drawActionCards(player, 2);
                ActionCardHelper.sendACDiscardButtons(player);
            }
            case WANING_MOON ->
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCardsInfoThread(),
                        player.getRepresentation() + ", please choose a technology to research due to _Waning Moon_.",
                        Buttons.green(
                                player.factionButtonChecker() + "getAllTechOfType_allTechResearchable_noPay",
                                "Research a Technology"));
            default -> {}
        }
    }

    private static List<UnitKey> getCapturedNeutralUnits(Game game, Player player) {
        return player.getNomboxTile().getSpaceUnitHolder().getUnitKeys().stream()
                .filter(unitKey -> game.getPlayerFromColorOrFaction(unitKey.colorID()) == game.getNeutral())
                .filter(unitKey -> player.getNomboxTile().getSpaceUnitHolder().getUnitCount(unitKey) > 0)
                .sorted(Comparator.comparing(UnitKey::asyncID))
                .toList();
    }

    public static void clearMoonReturnStoredValues(Game game) {
        for (Player player : game.getRealPlayers()) {
            for (String relic : List.of(FULL_MOON, WAXING_MOON, WANING_MOON)) {
                game.removeStoredValue(getMoonReturnCostKey(player, relic));
            }
        }
    }

    private static int getUnitCost(Game game, UnitKey unitKey) {
        UnitModel unitModel = game.getNeutral().getUnitFromUnitKey(unitKey);
        if (unitModel != null) return Math.round(unitModel.getCost() * 2);
        return switch (unitKey.unitType()) {
            case Fighter, Infantry -> 1;
            case Destroyer -> 2;
            case Cruiser, Mech -> 4;
            case Carrier -> 6;
            case Dreadnought, Spacedock -> 8;
            case Pds -> 10;
            case Flagship -> 16;
            case Warsun -> 24;
            default -> 0;
        };
    }

    private static String formatCost(int halfCost) {
        return halfCost % 2 == 0 ? Integer.toString(halfCost / 2) : halfCost / 2 + ".5";
    }

    private static int getMoonReturnMinimumCost(String relic) {
        return switch (relic) {
            case FULL_MOON -> 4;
            case WAXING_MOON -> 2;
            case WANING_MOON -> 5;
            default -> 0;
        };
    }

    private static String getMoonReturnCostKey(Player player, String relic) {
        return MOON_RETURN_COST + player.getFaction() + "_" + relic;
    }

    private static boolean hasPlayersShips(Tile tile, Game game) {
        return tile.getSpaceUnitHolder().getUnitKeys().stream().anyMatch(unitKey -> {
            Player owner = game.getPlayerFromColorOrFaction(unitKey.colorID());
            UnitModel model = owner == null ? null : owner.getUnitFromUnitKey(unitKey);
            return owner != null && owner.isRealPlayer() && model != null && model.getIsShip();
        });
    }

    private static boolean isInOrAdjacentToAeternaUnits(Game game, Player player, RemovedUnit destroyedUnit) {
        Tile tile = destroyedUnit.tile();
        UnitModel destroyedUnitModel = player.getUnitFromUnitKey(destroyedUnit.unitKey());
        if (tile.containsPlayersUnitsWithModelCondition(player, UnitModel::getIsShip)
                || (player.unitBelongsToPlayer(destroyedUnit.unitKey())
                        && destroyedUnitModel != null
                        && destroyedUnitModel.getIsShip())) {
            return true;
        }
        return Adjacency.of(game, player).forEffects().withSelf().into(tile.getPosition()).stream()
                .map(game::getTileByPosition)
                .anyMatch(adjacent -> adjacent != null
                        && adjacent.containsPlayersUnitsWithModelCondition(player, UnitModel::getIsShip));
    }
}
