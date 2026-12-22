package ti4.helpers.thundersedge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperTacticalAction;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;
import ti4.spring.service.gameevent.GameEventDraft;

@UtilityClass
public class TeHelperCommanders {

    @ButtonHandler("useDwsDiscount_")
    public static void useDwsTechDiscount(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String commanderFaction = buttonID.replace("useDwsDiscount_", "");
        Player dws = game.getPlayerFromColorOrFaction(commanderFaction);
        if (dws == null) return;

        // Add the discount to spent things for the player using the discount
        player.addSpentThing("dwsDiscount_" + commanderFaction);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event, false);
        String editedMsg = Helper.buildSpentThingsMessage(player, game, "res");
        event.getMessage().editMessage(editedMsg).queue(Consumers.nop(), BotLogger::catchRestError);

        // Notify the DWS commander holder that their discount was used
        String message = Msg.of("leader.teCommanders.aello.used")
                        .with("owner", Arg.player(dws, PlayerForm.UNFOGGED))
                        .with(
                                "player",
                                FoWHelper.identityOrColorIfCanSeeStats(
                                        game, player, dws, player.getRepresentation(true, false)))
                        .build(dws)
                + "\n" + commoditiesNote(dws);
        List<Button> buttons = ButtonHelperFactionSpecific.gainOrConvertCommButtons(dws, true);
        MessageHelper.sendMessageToChannelWithButtons(dws.getCorrectChannel(), message, buttons);
    }

    public static void offerCrimsonCommanderButtons(Player player, Game game, GenericInteractionCreateEvent event) {
        if (game.playerHasLeaderUnlockedOrAlliance(player, "crimsoncommander")) {
            String message = Msg.of("leader.teCommanders.ahkSiever.resolve")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game)
                    + "\n" + commoditiesNote(player);
            List<Button> buttons = ButtonHelperFactionSpecific.gainOrConvertCommButtons(player, true);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
        }
    }

    public static List<Button> getButtonsForRalNelRetreat(Game game, Player player) {
        String pos = game.getActiveSystem();
        Tile tile = game.getTileByPosition(pos);

        return ButtonHelperTacticalAction.getButtonsForAllUnitsInSystem(player, game, tile, "Remove");
    }

    @ButtonHandler("moveOjzRetreatS1_")
    @ButtonHandler("undoOjzRetreatS1_")
    private static void ojzRetreatStep1(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        HashMap<String, List<String>> ojzMap = TeHelperAbilities.readMoveMap(game.getStoredValue("OjzRetreatMap"));
        String regex = "(undo|move)OjzRetreatS1_" + RegexHelper.posRegex(game, "source") + "_"
                + RegexHelper.unitTypeRegex() + "_" + RegexHelper.unitHolderRegex(game, "planet");
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            String pos = matcher.group("source");
            Tile source = game.getTileByPosition(pos);
            String unitStr = matcher.group("unittype") + " " + matcher.group("planet");

            if (buttonID.startsWith("move")) {
                ojzMap.computeIfAbsent(pos, key -> new ArrayList<>()).add(unitStr);
            } else {
                if (ojzMap.containsKey(pos)) ojzMap.get(pos).remove(unitStr);
                if (ojzMap.containsKey(pos) && ojzMap.get(pos).isEmpty()) ojzMap.remove(pos);
            }
            game.setStoredValue("OjzRetreatMap", TeHelperAbilities.storeMovementMap(ojzMap));

            List<Button> buttons = getWatchfulOjzUnitButtons(game, player, source, ojzMap.get(pos));
            String message = Msg.of("leader.teCommanders.ojz.chooseShips")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .build(game);
            message += TeHelperAbilities.unitSummary(game, player, ojzMap);
            MessageHelper.editMessageWithButtons(event, message, buttons);
        } else {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "Error " + Constants.jazzPing());
        }
    }

    public static List<Tile> ojzDestinations(Game game, Player player, String source) {
        Set<String> adj = FoWHelper.getAdjacentTilesAndNotThisTile(game, source, player, false);
        List<Tile> valid = new ArrayList<>();
        for (String pos : adj) {
            Tile tile = game.getTileByPosition(pos);
            if (tile == null) continue;
            if (!FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) valid.add(tile);
        }
        return valid;
    }

    @ButtonHandler("ojzRetreatS2_")
    private static void ojzRetreatStep2(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        HashMap<String, List<String>> ojzMap = TeHelperAbilities.readMoveMap(game.getStoredValue("OjzRetreatMap"));
        String regex = "ojzRetreatS2_" + RegexHelper.posRegex(game, "source");
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            String pos = matcher.group("source");

            List<Button> buttons = new ArrayList<>();
            List<Tile> tiles = ojzDestinations(game, player, pos);
            for (Tile t : tiles) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "ojzRetreatS3_" + t.getPosition(),
                        Msg.of("leader.teCommanders.ojz.retreatTo.button")
                                .with("tile", t.getRepresentationForButtons(game, player)),
                        Lang.of(game)));
            }

            String message = Msg.of("leader.teCommanders.ojz.chooseDestination")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .build(game);
            message += TeHelperAbilities.unitSummary(game, player, ojzMap);
            MessageHelper.editMessageWithButtons(event, message, buttons);
        } else {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "Error " + Constants.jazzPing());
        }
    }

    @ButtonHandler("ojzRetreatS3_")
    private static void ojzRetreatStep3(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "ojzRetreatS3_" + RegexHelper.posRegex();
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            boolean movedFlagship = false;
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            HashMap<String, List<String>> ojzMap = TeHelperAbilities.readMoveMap(game.getStoredValue("OjzRetreatMap"));
            for (Map.Entry<String, List<String>> entry : ojzMap.entrySet()) {
                Tile sourceTile = game.getTileByPosition(entry.getKey());
                UnitHolder sourceSpace = sourceTile.getSpaceUnitHolder();
                Map<UnitKey, List<Integer>> beforeRetreat = GameEventDraft.snapshotRetreatUnits(player, sourceSpace);
                if (entry.getValue().contains("fs space")) movedFlagship = true;
                List<String> units =
                        entry.getValue().stream().collect(Collectors.groupingBy(s -> s)).entrySet().stream()
                                .map(e -> e.getValue().size() + " " + e.getKey())
                                .toList();
                List<String> unitsTo = entry.getValue().stream()
                        .map(unit -> unit.substring(0, unit.indexOf(' ')))
                        .collect(Collectors.groupingBy(s -> s))
                        .entrySet()
                        .stream()
                        .map(e -> e.getValue().size() + " " + e.getKey())
                        .toList();
                String unitStrFrom = String.join(", ", units);
                String unitStrTo = String.join(", ", unitsTo);
                RemoveUnitService.removeUnits(event, sourceTile, game, player.getColor(), unitStrFrom);
                AddUnitService.addUnits(event, tile, game, player.getColor(), unitStrTo);
                GameEventDraft.stageRetreat(
                        game,
                        player,
                        entry.getKey(),
                        Constants.SPACE,
                        tile.getPosition(),
                        Constants.SPACE,
                        beforeRetreat,
                        sourceSpace);
            }
            if (!player.hasUnit("ralnel_flagship")) movedFlagship = false;
            game.removeStoredValue("OjzRetreatMap");

            String msg = Msg.of("leader.teCommanders.ojz.retreated")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .with("tile", tile.getRepresentationForButtons(game, player))
                    .build(game);
            msg += TeHelperAbilities.unitSummary(game, player, ojzMap);

            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            ButtonHelper.deleteMessage(event);
            if (movedFlagship) {
                TeHelperUnits.serveLastDispatchButtons(game, player, matcher.group("pos"));
            }
        } else {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "Error " + Constants.jazzPing());
        }
    }

    public static List<Button> getWatchfulOjzUnitButtons(
            Game game, Player player, Tile source, List<String> movedUnits) {
        // Get buttons to move units from this system
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder uh : source.getUnitHolders().values()) {
            Msg uhName = TeHelperAbilities.place(game, uh.getName());
            for (UnitKey uk : uh.getUnitsByState().keySet()) {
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
                String id = player.factionButtonChecker() + "moveOjzRetreatS1_" + source.getPosition() + "_"
                        + uk.asyncID() + "_" + uh.getName();
                Msg label = Msg.of("leader.teCommanders.ojz.move.button")
                        .with("unit", TeHelperAbilities.unitName(uk.unitType()))
                        .with("place", uhName);
                buttons.add(Buttons.green(id, label, Lang.of(game), uk.unitEmoji()));
            }
        }

        // Get buttons to UNDO moving units from this system
        if (movedUnits != null) {
            Set<String> uniqueUnits = new HashSet<>(movedUnits);
            for (String unit : uniqueUnits) {
                String[] data = unit.split(" ");
                UnitType type = Units.findUnitType(data[0]);
                Msg uhName = TeHelperAbilities.place(game, data[1]);
                if (type != null) {
                    String id = player.factionButtonChecker() + "undoOjzRetreatS1_" + source.getPosition() + "_" + type
                            + "_" + data[1];
                    Msg label = Msg.of("common.teAbilities.survival.return.button")
                            .with("unit", TeHelperAbilities.unitName(type))
                            .with("place", uhName);
                    buttons.add(Buttons.red(id, label, Lang.of(game), type.getUnitTypeEmoji()));
                }
            }
        }

        // Choose another system button
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "ojzRetreatS2_" + source.getPosition(),
                Msg.of("leader.teCommanders.ojz.pickDestination.button"),
                Lang.of(game)));
        return buttons;
    }

    private static String commoditiesNote(Player player) {
        return Msg.of("leader.teCommanders.commoditiesNote")
                .with("commodities", player.getCommoditiesRepresentation())
                .build(player);
    }
}
