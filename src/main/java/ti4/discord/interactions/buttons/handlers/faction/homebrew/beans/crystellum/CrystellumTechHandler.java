package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.ParsedUnit;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class CrystellumTechHandler {
    private static final String RESONANCE_DRIVE = "becrystrd";
    private static final String USE_RESONANCE = "useCrystellumResonanceDrive";
    private static final String DESTROY_RESONANCE = "destroyCrystellumResonanceDrive_";
    private static final String RESONANCE_STATE = "crystellumResonanceDrive_";

    public static void addResonanceDriveButton(List<Button> buttons, Player player) {
        if (player.hasTechReady(RESONANCE_DRIVE)) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + USE_RESONANCE, "Use Resonance Drive", FactionEmojis.crystellum));
        }
    }

    public static void offerResonanceDrive(Player player) {
        List<Button> buttons = new ArrayList<>();
        addResonanceDriveButton(buttons, player);
        if (!buttons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + ", you may exhaust _Resonance Drive_.",
                    buttons);
        }
    }

    @ButtonHandler(USE_RESONANCE)
    public static void useResonanceDrive(ButtonInteractionEvent event, Game game, Player player) {
        sendShipButtons(
                event,
                game,
                player,
                RESONANCE_DRIVE,
                DESTROY_RESONANCE,
                "destroy for _Resonance Drive_",
                Integer.MAX_VALUE);
    }

    @ButtonHandler(DESTROY_RESONANCE)
    public static void destroyForResonanceDrive(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] data = buttonID.substring(DESTROY_RESONANCE.length()).split("\\|", 3);
        if (!destroySelectedShip(event, game, player, data, RESONANCE_DRIVE, Integer.MAX_VALUE)) return;
        UnitModel unit = player.getUnitFromAsyncID(data[2]);
        int ships = unit == null ? 0 : (int) Math.ceil(unit.getCost());
        game.setStoredValue(RESONANCE_STATE + player.getFaction(), Integer.toString(ships));
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + " exhausted _Resonance Drive_.\n-# You may apply +1 MOVE to " + ships
                        + " ship" + (ships == 1 ? "" : "s") + " this tactical action.");
        ButtonHelper.deleteMessage(event);
    }

    public static void offerAssimilation(Game game, Player player) {
        if (!player.hasTechReady("becrystg")
                || assimilationButtons(game, player, 2, null).isEmpty()) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", you may exhaust _Assimilation_ to capture up to 2 of the fighters you produced.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "exhaustTech_becrystg",
                                "Use Assimilation",
                                FactionEmojis.crystellum),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    public static void resolveAssimilation(ButtonInteractionEvent event, Game game, Player player) {
        ButtonHelper.deleteMessage(event);
        sendAssimilationButtons(game, player, 2, null);
    }

    @ButtonHandler("crystellumAssimilation_")
    public static void captureProducedFighter(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("crystellumAssimilation_".length()).split("\\|", 3);
        if (parts.length != 3 || !player.hasTech("becrystg")) return;
        int remaining = Integer.parseInt(parts[0]);
        Tile tile = game.getTileByPosition(parts[1]);
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(parts[2]);
        if (holder == null || holder.getUnitCount(UnitType.Fighter, player) < 1) return;
        UnitKey fighter = Units.getUnitKey(UnitType.Fighter, player.getColorID());
        int removed = RemoveUnitService.removeUnit(event, tile, game, new ParsedUnit(fighter, 1, parts[2])).stream()
                .mapToInt(RemoveUnitService.RemovedUnit::getTotalRemoved)
                .sum();
        if (removed < 1) return;
        AddUnitService.addUnits(event, player.getNomboxTile(), game, player.getColor(), "1 fighter");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " captured 1 produced fighter using _Assimilation_.");
        ButtonHelper.deleteMessage(event);
        if (remaining > 1) sendAssimilationButtons(game, player, remaining - 1, parts[1] + "_" + parts[2]);
    }

    private static void sendAssimilationButtons(Game game, Player player, int remaining, String previouslyCaptured) {
        List<Button> buttons = assimilationButtons(game, player, remaining, previouslyCaptured);
        if (buttons.isEmpty()) return;
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", choose a produced fighter to capture with _Assimilation_.",
                buttons);
    }

    private static List<Button> assimilationButtons(
            Game game, Player player, int remaining, String previouslyCaptured) {
        List<Button> buttons = new ArrayList<>();
        for (var entry : player.getCurrentProducedUnits().entrySet()) {
            String[] parts = entry.getKey().split("_", 3);
            if (parts.length != 3 || Units.findUnitType(parts[0]) != UnitType.Fighter) continue;
            String location = parts[1] + "_" + parts[2];
            int available = entry.getValue() - (location.equals(previouslyCaptured) ? 1 : 0);
            Tile tile = game.getTileByPosition(parts[1]);
            UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(parts[2]);
            if (available < 1 || holder == null || holder.getUnitCount(UnitType.Fighter, player) < 1) continue;
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "crystellumAssimilation_" + remaining + "|" + parts[1] + "|"
                            + parts[2],
                    "Capture Fighter in " + tile.getRepresentationForButtons(game, player),
                    FactionEmojis.crystellum));
        }
        return buttons;
    }

    private static void sendShipButtons(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            String tech,
            String prefix,
            String action,
            int maxCost) {
        if (!player.hasTechReady(tech)) return;
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values())
            for (UnitHolder holder : tile.getUnitHolders().values())
                for (UnitKey key : holder.getUnitKeysForPlayer(player)) {
                    UnitModel unit = player.getPriorityUnitByAsyncID(key.asyncID(), holder);
                    if (unit == null
                            || !unit.getIsShip()
                            || key.unitType() == ti4.helpers.Units.UnitType.Fighter
                            || unit.getCost() > maxCost) continue;
                    buttons.add(Buttons.red(
                            player.factionButtonChecker() + prefix + tile.getPosition() + "|" + holder.getName() + "|"
                                    + key.asyncID(),
                            Msg.of("homebrew.destroyIn.button")
                                    .with("unit", unit.localizedName(Lang.of(game)))
                                    .with("system", tile.getRepresentationForButtons(game, player))
                                    .build(game),
                            key.unitEmoji()));
                }
        if (!buttons.isEmpty())
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing() + ", please choose a non-fighter ship to " + action + ".",
                    buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    private static boolean destroySelectedShip(
            ButtonInteractionEvent event, Game game, Player player, String[] data, String tech, int maxCost) {
        Tile tile = data.length == 3 ? game.getTileByPosition(data[0]) : null;
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(data[1]);
        UnitKey key = holder == null
                ? null
                : holder.getUnitKeysForPlayer(player).stream()
                        .filter(k -> k.asyncID().equals(data[2]))
                        .findFirst()
                        .orElse(null);
        UnitModel unit = key == null ? null : player.getPriorityUnitByAsyncID(key.asyncID(), holder);
        if (!player.hasTechReady(tech)
                || unit == null
                || !unit.getIsShip()
                || key.unitType() == ti4.helpers.Units.UnitType.Fighter
                || unit.getCost() > maxCost) return false;
        player.exhaustTech(tech);
        DestroyUnitService.destroyUnit(event, tile, game, new ParsedUnit(key, 1, holder.getName()), false);
        return true;
    }

    public static String getResonanceDriveMoveNote(Game game, Player player) {
        String value = game.getStoredValue(RESONANCE_STATE + player.getFaction());
        return value.isBlank()
                ? ""
                : "-# _Resonance Drive_: You may apply +1 MOVE to " + value + " ship" + ("1".equals(value) ? "" : "s")
                        + " this tactical action.";
    }

    public static void clearResonanceDrive(Game game) {
        for (Player player : game.getRealPlayers()) game.removeStoredValue(RESONANCE_STATE + player.getFaction());
    }
}
