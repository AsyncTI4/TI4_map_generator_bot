package ti4.helpers.thundersedge;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.UnitModel;
import ti4.service.emoji.UnitEmojis;
import ti4.service.regex.RegexService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.ParsedUnit;
import ti4.service.unit.RemoveUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

public final class TeHelperAbilities {

    /* ---------------------------------------------------------------------------|--------------------------------------------------------------------------- */
    /* - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -- Last Bastion - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - */
    /* ---------------------------------------------------------------------------|--------------------------------------------------------------------------- */
    @ButtonHandler("liberate_")
    private static void liberatePlanet(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "liberate_" + RegexHelper.unitHolderRegex(game, "planet");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String planet = matcher.group("planet");
            String msg = player.getRepresentation() + " used **Liberate** to ";

            Tile tile = game.getTileFromPlanet(planet);
            Planet p = tile != null ? tile.getUnitHolderFromPlanet(planet) : null;
            PlanetModel model = Mapper.getPlanet(planet);
            String planetName = model != null ? model.getName() : planet;

            if (p != null) {
                if (p.getUnitCount(UnitType.Infantry, player.getColor()) >= p.getResources()) {
                    player.refreshPlanet(planet);
                    msg += "ready " + planetName + ".";
                } else {
                    p.addUnit(Mapper.getUnitKey("gf", player.getColor()), 1);
                    msg += "add 1 infantry to " + planetName + ".";
                }
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                ButtonHelper.deleteMessage(event);
            } else {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.teHelperAbilities.couldNotFindPlanetYell"),
                                        Lang.of(game),
                                        game));
            }
        });
    }

    /* ---------------------------------------------------------------------------|--------------------------------------------------------------------------- */
    /* - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -- Crimson Rebellion -- - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - */
    /* ---------------------------------------------------------------------------|--------------------------------------------------------------------------- */
    @ButtonHandler("statusRemoveBreach_")
    private static void removeBreach(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "statusRemoveBreach_" + RegexHelper.posRegex(game);
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            tile.getSpaceUnitHolder().removeToken(Constants.TOKEN_BREACH_ACTIVE);
            String msg = Texts.getBean()
                    .render(
                            Msg.of("common.action.teHelperAbilities.active")
                                    .with("player", player.getRepresentation(false, false))
                                    .with("target", tile.getRepresentationForButtons(game, player)),
                            Lang.of(game),
                            game);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        });
    }

    @ButtonHandler("removeBreach_")
    private static void removeBreachInactive(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "removeBreach_" + RegexHelper.posRegex(game);
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            tile.getSpaceUnitHolder().removeToken(Constants.TOKEN_BREACH_INACTIVE);
            String msg = Texts.getBean()
                    .render(
                            Msg.of("common.action.teHelperAbilities.inactive")
                                    .with("player", player.getRepresentation(false, false))
                                    .with("target", tile.getRepresentationForButtons(game, player)),
                            Lang.of(game),
                            game);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            ButtonHelper.deleteMessage(event);
        });
    }

    /* ---------------------------------------------------------------------------|--------------------------------------------------------------------------- */
    /* - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -- RalNel Consortium -- - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - */
    /* ---------------------------------------------------------------------------|--------------------------------------------------------------------------- */
    // Helpers for all of RalNel's broken movement abilities
    public static String unitSummary(Game game, Player player, Map<String, List<String>> moveMap) {
        if (moveMap.isEmpty()) return "\n> No units are being moved yet.";
        StringBuilder sb = new StringBuilder();
        for (Entry<String, List<String>> system : moveMap.entrySet()) {
            Tile systemFrom = game.getTileByPosition(system.getKey());
            sb.append("\n> Moving units from ")
                    .append(systemFrom.getRepresentationForButtons())
                    .append(":");
            for (String unit : system.getValue()) {
                String[] data = unit.split(" ");
                UnitType type = Units.findUnitType(data[0]);
                String uhName = "space".equals(data[1]) ? "" : " from " + Helper.getPlanetRepresentation(data[1], game);
                sb.append("\n> - ").append(type.humanReadableName()).append(uhName);
            }
        }
        return sb.toString();
    }

    public static void removeUnits(Game game, Player player, Map<String, List<String>> moveMap) {
        for (Entry<String, List<String>> system : moveMap.entrySet()) {
            Tile systemFrom = game.getTileByPosition(system.getKey());

            for (String unit : system.getValue()) {
                String[] data = unit.split(" ");
                systemFrom
                        .getUnitHolders()
                        .get(data[1])
                        .removeUnit(Mapper.getUnitKey(AliasHandler.resolveUnit(data[0]), player.getColorID()), 1);
            }
        }
    }

    public static HashMap<String, List<String>> readMoveMap(String val) {
        HashMap<String, List<String>> moveMap = new HashMap<>();
        if (val == null || val.isBlank()) return moveMap;
        String[] systemInfos = val.split("\\|");
        for (String system : systemInfos) {
            String[] data = system.split(";");
            String pos = data[0];
            List<String> units = new ArrayList<>(Arrays.asList(data[1].split(",")));
            moveMap.put(pos, units);
        }
        return moveMap;
    }

    public static String storeMovementMap(Map<String, List<String>> moveMap) {
        StringBuilder sb = new StringBuilder();
        for (Entry<String, List<String>> system : moveMap.entrySet()) {
            if (!sb.isEmpty()) sb.append("|");
            sb.append(system.getKey()).append(";");
            sb.append(String.join(",", system.getValue()));
        }
        return sb.toString();
    }

    @ButtonHandler("miniLanding_")
    private static void handleMiniLanding(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "miniLanding_" + RegexHelper.posRegex() + "_" + RegexHelper.intRegex("count")
                + RegexHelper.unitTypeRegex() + "_" + RegexHelper.unitHolderRegex(game, "planet");
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            UnitKey uk = Units.getUnitKey(matcher.group("unittype"), player.getColorID());
            String planet = matcher.group("planet");
            int count = Integer.parseInt(matcher.group("count"));

            String unitName = uk.unitType().humanReadableName();
            String planetName = Helper.getPlanetRepresentation(planet, game);
            String message = Texts.getBean()
                    .render(
                            Msg.of("common.action.teHelperAbilities.landed")
                                    .with("player", player.getRepresentation(false, false))
                                    .with("count", count)
                                    .with("unitName", unitName)
                                    .with("planetName", planetName),
                            Lang.of(game),
                            game);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);

            UnitHolder space = tile.getSpaceUnitHolder();
            Planet p = tile.getUnitHolderFromPlanet(planet);
            if (p != null) {
                List<Integer> states = space.removeUnit(uk, count);
                p.addUnitsWithStates(uk, states);
            }
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.teHelperAbilities.errorParsingButtonid")
                                            .with("buttonID", String.valueOf(buttonID)),
                                    Lang.of(game),
                                    game));
        }

        // Update Buttons
        if (miniLandingButtons(game, player).isEmpty()) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        MessageHelper.editMessageButtons(event, miniLandingButtons(game, player));
    }

    public static List<Button> miniLandingButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        // Tile activeSystem = game.getTileByPosition(game.getActiveSystem());
        for (Tile activeSystem : game.getTileMap().values()) {
            if (activeSystem != null) {
                // TODO: galvanize
                int dmgDocks =
                        activeSystem.getSpaceUnitHolder().getDamagedUnitCount(UnitType.Spacedock, player.getColorID());
                int docks = activeSystem.getSpaceUnitHolder().getUnitCount(UnitType.Spacedock, player) - dmgDocks;
                int dmgPds = activeSystem.getSpaceUnitHolder().getDamagedUnitCount(UnitType.Pds, player.getColorID());
                int pds = activeSystem.getSpaceUnitHolder().getUnitCount(UnitType.Pds, player) - dmgPds;

                for (Planet planet : activeSystem.getPlanetUnitHolders()) {
                    if (!player.getPlanetsAllianceMode().contains(planet.getName())) {
                        continue;
                    }
                    for (int x = 1; x <= Math.min(2, pds); x++) {
                        String id = player.factionButtonChecker() + "miniLanding_" + activeSystem.getPosition() + "_"
                                + x + "pd_" + planet.getName();
                        String label =
                                "Land " + x + " PDS On " + Helper.getPlanetRepresentation(planet.getName(), game);
                        buttons.add(Buttons.red(id, label, UnitEmojis.pds));
                    }
                    for (int x = 1; x <= Math.min(2, dmgPds); x++) {
                        String id = player.factionButtonChecker() + "miniLanding_" + activeSystem.getPosition() + "_"
                                + x + "pd_" + planet.getName();
                        String label = "Land " + x + " Damaged PDS On "
                                + Helper.getPlanetRepresentation(planet.getName(), game);
                        buttons.add(Buttons.red(id, label, UnitEmojis.pds));
                    }
                    if (player.hasUnit("tk-keshnu")
                            && !player.hasAbility("miniaturization")
                            && !player.hasAbility("radiant_grafting_flight")) continue;
                    for (int x = 1; x <= Math.min(1, docks); x++) {
                        String id = player.factionButtonChecker() + "miniLanding_" + activeSystem.getPosition() + "_"
                                + x + "sd_" + planet.getName();
                        String label = "Land " + x + " Space Dock On "
                                + Helper.getPlanetRepresentation(planet.getName(), game);
                        buttons.add(Buttons.red(id, label, UnitEmojis.spacedock));
                    }
                    for (int x = 1; x <= Math.min(1, dmgDocks); x++) {
                        String id = player.factionButtonChecker() + "miniLanding_" + activeSystem.getPosition() + "_"
                                + x + "sd_" + planet.getName();
                        String label = "Land " + x + " Damaged Space Dock On "
                                + Helper.getPlanetRepresentation(planet.getName(), game);
                        buttons.add(Buttons.red(id, label, UnitEmojis.spacedock));
                    }
                    if (!player.hasAbility("radiant_grafting_flight")) {
                        continue;
                    }
                    for (UnitKey unitKey : activeSystem.getSpaceUnitHolder().getUnitKeysForPlayer(player)) {
                        if (unitKey.unitType() == UnitType.Pds || unitKey.unitType() == UnitType.Spacedock) {
                            continue;
                        }
                        UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                        if (unitModel == null || !unitModel.getIsStructure()) {
                            continue;
                        }
                        int count = activeSystem.getSpaceUnitHolder().getUnitCount(unitKey);
                        for (int x = 1; x <= Math.min(2, count); x++) {
                            String id = player.factionButtonChecker() + "miniLanding_" + activeSystem.getPosition()
                                    + "_" + x + unitKey.unitType().getValue() + "_" + planet.getName();
                            String label = "Land " + x + " " + unitModel.getName() + " On "
                                    + Helper.getPlanetRepresentation(planet.getName(), game);
                            buttons.add(Buttons.red(id, label, unitModel.getUnitEmoji()));
                        }
                    }
                }
            }
        }
        if (!buttons.isEmpty()) buttons.add(Buttons.DONE_DELETE_BUTTONS);
        return buttons;
    }

    @ButtonHandler("startSurvival_")
    private static void chooseSystemForSurvival(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        HashMap<String, List<String>> survivalMap = readMoveMap(game.getStoredValue("survivalInstinctMap"));
        Matcher matcher;
        String regex1 = "startSurvival_" + RegexHelper.posRegex(); // start_activeSystem
        String regex2 = regex1 + "_" + RegexHelper.posRegex("source"); // start_activeSystem_sourceSystem

        if ((matcher = Pattern.compile(regex1).matcher(buttonID)).matches()) {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            List<Button> buttons = getSurvivalInstinctSystemButtons(game, player, tile, survivalMap);
            String message = Texts.getBean()
                    .render(
                            Msg.of("common.action.teHelperAbilities.source").with("player", player.getRepresentation()),
                            Lang.of(game),
                            game);
            message += unitSummary(game, player, survivalMap);
            MessageHelper.editMessageWithButtons(event, message, buttons);

        } else if ((matcher = Pattern.compile(regex2).matcher(buttonID)).matches()) {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            Tile source = game.getTileByPosition(matcher.group("source"));
            List<Button> buttons = getSurvivalInstinctUnitButtonsForSystem(
                    game, player, tile, source, survivalMap.get(matcher.group("source")));
            String message = Texts.getBean()
                    .render(
                            Msg.of("common.action.teHelperAbilities.units").with("player", player.getRepresentation()),
                            Lang.of(game),
                            game);
            message += unitSummary(game, player, survivalMap);
            MessageHelper.editMessageWithButtons(event, message, buttons);

        } else {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "Error " + Constants.jazzPing());
        }
    }

    @ButtonHandler("moveSurvival_")
    @ButtonHandler("undoSurvival_")
    private static void moveUnitWithSurvival(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        HashMap<String, List<String>> survivalMap = readMoveMap(game.getStoredValue("survivalInstinctMap"));
        String regex = "(undo|move)Survival_" + RegexHelper.posRegex(game, "destination") + "_"
                + RegexHelper.posRegex(game, "source") + "_" + RegexHelper.unitTypeRegex() + "_"
                + RegexHelper.unitHolderRegex(game, "planet");
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            Tile destination = game.getTileByPosition(matcher.group("destination"));
            String pos = matcher.group("source");
            Tile source = game.getTileByPosition(pos);
            String unitStr = matcher.group("unittype") + " " + matcher.group("planet");

            if (buttonID.startsWith("move")) {
                if (!survivalMap.containsKey(pos)) survivalMap.put(pos, new ArrayList<>());
                survivalMap.get(pos).add(unitStr);
            } else {
                if (survivalMap.containsKey(pos)) survivalMap.get(pos).remove(unitStr);
                if (survivalMap.containsKey(pos) && survivalMap.get(pos).isEmpty()) survivalMap.remove(pos);
            }
            game.setStoredValue("survivalInstinctMap", storeMovementMap(survivalMap));

            List<Button> buttons =
                    getSurvivalInstinctUnitButtonsForSystem(game, player, destination, source, survivalMap.get(pos));
            String message = Texts.getBean()
                    .render(
                            Msg.of("common.action.teHelperAbilities.units").with("player", player.getRepresentation()),
                            Lang.of(game),
                            game);
            message += unitSummary(game, player, survivalMap);
            MessageHelper.editMessageWithButtons(event, message, buttons);
        } else {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "Error " + Constants.jazzPing());
        }
    }

    @ButtonHandler("finishSurvival_")
    private static void finishedWithSurvival(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "finishSurvival_" + RegexHelper.posRegex();
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            HashMap<String, List<String>> survivalMap = readMoveMap(game.getStoredValue("survivalInstinctMap"));
            removeUnits(game, player, survivalMap);
            for (List<String> strings : survivalMap.values()) {
                List<String> units = strings.stream().collect(Collectors.groupingBy(s -> s)).entrySet().stream()
                        .map(e -> e.getValue().size() + " " + e.getKey())
                        .toList();
                List<String> unitsTo = strings.stream()
                        .map(unit -> unit.substring(0, unit.indexOf(' ')))
                        .collect(Collectors.groupingBy(s -> s))
                        .entrySet()
                        .stream()
                        .map(e -> e.getValue().size() + " " + e.getKey())
                        .toList();
                String unitStrFrom = String.join(", ", units);
                String unitStrTo = String.join(", ", unitsTo);
                AddUnitService.addUnits(event, tile, game, player.getColor(), unitStrTo);
            }
            game.removeStoredValue("survivalInstinctMap");
            String msg = Texts.getBean()
                    .render(
                            Msg.of("common.action.teHelperAbilities.moved")
                                    .with("player", player.getRepresentation())
                                    .with("value", unitSummary(game, player, survivalMap)),
                            Lang.of(game),
                            game);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            ButtonHelper.deleteMessage(event);
        } else {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "Error " + Constants.jazzPing());
        }
    }

    public static List<Button> getSurvivalInstinctSystemButtons(
            Game game, Player player, Tile tile, Map<String, List<String>> survivalMap) {
        // Get the tiles that are valid sources for Survival Instinct
        if (survivalMap == null) survivalMap = new HashMap<>();
        List<Button> buttons = new ArrayList<>();
        for (String adj : Adjacency.of(game, player).forMovement().into(tile.getPosition())) {
            Tile t = game.getTileByPosition(adj);
            if (t != null && !t.hasPlayerCC(player)) {
                if (FoWHelper.playerHasShipsInSystem(player, t) || survivalMap.containsKey(adj)) {
                    String id = player.factionButtonChecker() + "startSurvival_" + tile.getPosition() + "_"
                            + t.getPosition();
                    String label = t.getRepresentationForButtons(game, player);
                    buttons.add(Buttons.green(id, label));
                }
            }
        }
        buttons.add(Buttons.red(player.factionButtonChecker() + "finishSurvival_" + tile.getPosition(), "Done Moving"));
        return buttons;
    }

    private static List<Button> getSurvivalInstinctUnitButtonsForSystem(
            Game game, Player player, Tile destination, Tile source, List<String> movedUnits) {
        // Get buttons to move units from this system
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder uh : source.getUnitHolders().values()) {
            String uhName = "space".equals(uh.getName()) ? "Space" : Helper.getPlanetRepresentation(uh.getName(), game);
            for (UnitKey uk : uh.getUnits().keySet()) {
                if (!player.unitBelongsToPlayer(uk)) continue;

                // franken compat
                if (List.of(UnitType.Pds, UnitType.Spacedock, UnitType.Monument).contains(uk.unitType())
                        && !player.hasAbility("miniaturization")) continue;
                if (uk.unitType() == UnitType.PlenaryOrbital) continue;

                // moved all of this unit already from this unit holder
                String unitStr = uk.asyncID() + " " + uh.getName();
                if (movedUnits != null
                        && movedUnits.stream().filter(s -> s.equals(unitStr)).count()
                                >= uh.getUnits().get(uk)) continue;

                // otherwise, add the button
                String id = player.factionButtonChecker() + "moveSurvival_" + destination.getPosition() + "_"
                        + source.getPosition() + "_" + uk.asyncID() + "_" + uh.getName();
                String label = uk.unitType().humanReadableName() + " from " + uhName;
                buttons.add(Buttons.green(id, label, uk.unitEmoji()));
            }
        }
        // Get buttons to UNDO moving units from this system
        if (movedUnits != null) {
            Set<String> uniqueUnits = new HashSet<>(movedUnits);
            for (String unit : uniqueUnits) {
                String[] data = unit.split(" ");
                UnitType type = Units.findUnitType(data[0]);
                String uhName = "space".equals(data[1]) ? "Space" : Helper.getPlanetRepresentation(data[1], game);
                if (type != null) {
                    String id = player.factionButtonChecker() + "undoSurvival_" + destination.getPosition() + "_"
                            + source.getPosition() + "_" + type + "_" + data[1];
                    String label = "Return " + type.humanReadableName() + " to " + uhName;
                    buttons.add(Buttons.red(id, label, type.getUnitTypeEmoji()));
                }
            }
        }
        // Choose another system button
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "startSurvival_" + destination.getPosition(), "Done With This System"));
        return buttons;
    }

    private static final List<UnitType> MINIATURIZED_STRUCTURE_TYPES = List.of(UnitType.Pds, UnitType.Spacedock);

    public static void offerStrandedStructureRemoval(
            GenericInteractionCreateEvent event, Game game, List<RemovedUnit> destroyedUnits) {
        Set<String> offered = new HashSet<>();
        for (RemovedUnit destroyed : destroyedUnits) {
            Tile tile = destroyed.tile();
            if (tile == null
                    || destroyed.uh() == null
                    || !Constants.SPACE.equals(destroyed.uh().getName())) continue;
            Player player = game.getPlayerFromColorOrFaction(destroyed.unitKey().colorID());
            if (player == null || !player.hasAbility("miniaturization")) continue;
            if (!offered.add(player.getFaction() + tile.getPosition())) continue;
            if (FoWHelper.playerHasActualShipsInSystem(player, tile) || !hasStructuresInSpace(player, tile)) continue;

            List<Button> buttons = List.of(
                    Buttons.red(
                            player.factionButtonChecker() + "removeStrandedStructures_" + tile.getPosition(),
                            "Remove Structures in Space"),
                    Buttons.gray("deleteButtons", Msg.of("common.game.keep.button"), Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.teHelperAbilities.stranded")
                                            .with("player", player.getRepresentationUnfogged())
                                            .with("target", tile.getRepresentationForButtons(game, player)),
                                    Lang.of(game),
                                    game),
                    buttons);
        }
    }

    private static boolean hasStructuresInSpace(Player player, Tile tile) {
        UnitHolder space = tile.getSpaceUnitHolder();
        return space != null
                && MINIATURIZED_STRUCTURE_TYPES.stream()
                        .anyMatch(type -> space.getUnitCount(type, player.getColor()) > 0);
    }

    @ButtonHandler("removeStrandedStructures_")
    public static void removeStrandedStructures(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.replace("removeStrandedStructures_", ""));
        ButtonHelper.deleteMessage(event);
        if (tile == null) return;
        UnitHolder space = tile.getSpaceUnitHolder();
        if (space == null) return;
        for (UnitType type : MINIATURIZED_STRUCTURE_TYPES) {
            int count = space.getUnitCount(type, player.getColor());
            if (count < 1) continue;
            UnitKey unitKey = Units.getUnitKey(type, player.getColorID());
            RemoveUnitService.removeUnit(event, tile, game, new ParsedUnit(unitKey, count, Constants.SPACE));
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + " removed their structures from the space area of "
                        + tile.getRepresentationForButtons(game, player) + ".");
    }
}
