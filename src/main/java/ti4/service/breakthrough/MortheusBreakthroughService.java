package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;

public final class MortheusBreakthroughService {
    private MortheusBreakthroughService() {}

    public static void addCombatButton(List<Button> buttons, Player player, Tile combatTile) {
        if (player.hasUnlockedBreakthrough("mortheusbt")) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "mortheusBtSystems_" + combatTile.getPosition(),
                    "Use Mirage Craft (If Defending)",
                    FactionEmojis.mortheus));
        }
    }

    @ButtonHandler("mortheusBtSystems_")
    public static void selectSystem(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String combatPosition = buttonID.substring("mortheusBtSystems_".length());
        List<Button> buttons = game.getTileMap().values().stream()
                .filter(tile -> !tile.getPosition().equals(combatPosition))
                .filter(tile -> CommandCounterHelper.hasCC(player, tile))
                .sorted(Comparator.comparing(Tile::getPosition))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + "mortheusBtSource_" + combatPosition + "|" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), "No other systems contain your command tokens.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation()
                        + ", choose a system containing your command token. The swapped ships cannot transport units.",
                buttons);
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("mortheusBtSource_")
    public static void selectSourceShip(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("mortheusBtSource_".length()).split("\\|", 2);
        Tile source = game.getTileByPosition(parts[1]);
        if (source == null) return;
        List<Button> buttons = shipButtons(player, source, "mortheusBtCombat_" + parts[0] + "|" + parts[1] + "|");
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), "You have no ships in that system. Choose another system.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), "Choose your ship in that system:", buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("mortheusBtCombat_")
    public static void selectCombatShip(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String payload = buttonID.substring("mortheusBtCombat_".length());
        String[] parts = payload.split("\\|", 4);
        Tile combat = game.getTileByPosition(parts[0]);
        if (combat == null) return;
        List<Button> buttons = shipButtons(player, combat, "mortheusBtSwap_" + payload + "|");
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "You have no ships in the combat system.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), "Choose your ship in the combat system:", buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("mortheusBtSwap_")
    public static void swap(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("mortheusBtSwap_".length()).split("\\|", 6);
        Tile combat = game.getTileByPosition(parts[0]);
        Tile source = game.getTileByPosition(parts[1]);
        if (combat == null || source == null) return;
        UnitHolder sourceSpace = source.getSpaceUnitHolder();
        UnitHolder combatSpace = combat.getSpaceUnitHolder();
        UnitKey sourceKey = findShip(player, sourceSpace, parts[2]);
        UnitKey combatKey = findShip(player, combatSpace, parts[4]);
        UnitState sourceState = UnitState.valueOf(parts[3]);
        UnitState combatState = UnitState.valueOf(parts[5]);
        if (sourceKey == null
                || combatKey == null
                || sourceSpace.getUnitCountForState(sourceKey, sourceState) < 1
                || combatSpace.getUnitCountForState(combatKey, combatState) < 1) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "One of those ships is no longer available.");
            return;
        }
        List<Integer> sourceShip = sourceSpace.removeUnit(sourceKey, 1, sourceState);
        List<Integer> combatShip = combatSpace.removeUnit(combatKey, 1, combatState);
        combatSpace.addUnitsWithStates(sourceKey, sourceShip);
        sourceSpace.addUnitsWithStates(combatKey, combatShip);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing()
                        + " swapped a " + shipName(player, sourceSpace, sourceKey) + " in "
                        + source.getRepresentationForButtons(game, player) + " with a "
                        + shipName(player, combatSpace, combatKey)
                        + " in " + combat.getRepresentationForButtons(game, player) + " using _Mirage Craft_.");
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> shipButtons(Player player, Tile tile, String prefix) {
        UnitHolder space = tile.getSpaceUnitHolder();
        List<Button> buttons = new ArrayList<>();
        for (UnitKey key : space.getUnitsByStateForPlayer(player).keySet()) {
            if (findShip(player, space, key.asyncID()) == null) continue;
            for (UnitState state : space.getNonZeroUnitStates(key)) {
                String label = shipName(player, space, key);
                if (state != UnitState.none) label += " (" + state.humanDescr() + ")";
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + prefix + key.asyncID() + "|" + state.name(),
                        label,
                        key.unitEmoji()));
            }
        }
        return buttons;
    }

    private static UnitKey findShip(Player player, UnitHolder space, String asyncId) {
        return space.getUnitsByStateForPlayer(player).keySet().stream()
                .filter(key -> key.asyncID().equals(asyncId))
                .filter(key -> {
                    UnitModel model = player.getPriorityUnitByAsyncID(key.asyncID(), space);
                    return model != null && model.getIsShip();
                })
                .findFirst()
                .orElse(null);
    }

    private static String shipName(Player player, UnitHolder space, UnitKey key) {
        UnitModel model = player.getPriorityUnitByAsyncID(key.asyncID(), space);
        return model == null ? key.humanReadableName() : model.getName();
    }
}
