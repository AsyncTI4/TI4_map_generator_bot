package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.DiceHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
class FracturedRealityAcd2ButtonHandler {

    @ButtonHandler("resolveFracturedReality")
    public static void resolveFracturedReality(Player player, Game game, ButtonInteractionEvent event) {
        game.removeStoredValue(pendingReplacementKey(player));
        game.removeStoredValue(resolvedKey(player));
        List<Button> buttons = new ArrayList<>();
        // Usually the active system, but the ship may have retreated or been moved by an ability.
        List<Tile> tiles = game.getTileMap().values().stream()
                .sorted(Comparator.comparing(tile -> !tile.getPosition().equals(game.getActiveSystem())))
                .toList();
        for (Tile tile : tiles) {
            for (var key :
                    tile.getSpaceUnitHolder().getUnitsByStateForPlayer(player).keySet()) {
                UnitModel unit = player.getPriorityUnitByAsyncID(key.asyncID(), tile.getSpaceUnitHolder());
                if (unit != null && unit.getIsShip()) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "fracturedRealityShip_" + tile.getPosition() + "_"
                                    + key.unitType().name(),
                            Msg.of("common.unitInSystem.button")
                                    .with("unit", unit.localizedName(Lang.of(game)))
                                    .with("system", tile.getRepresentationForButtons(game, player))
                                    .build(game)));
                }
            }
        }
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.fracturedRealityAcd2.noShips")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.fracturedRealityAcd2.chooseShip")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("fracturedRealityShip_")
    public static void resolveFracturedRealityShip(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("fracturedRealityShip_".length()).split("_", 2);
        if (parts.length != 2) return;
        Tile tile = game.getTileByPosition(parts[0]);
        UnitType type;
        try {
            type = UnitType.valueOf(parts[1]);
        } catch (IllegalArgumentException e) {
            return;
        }
        if (tile == null || tile.getSpaceUnitHolder().getUnitCount(type, player) < 1) return;
        UnitModel unit = player.getPriorityUnitByAsyncID(type.getValue(), tile.getSpaceUnitHolder());
        if (unit == null || !unit.getIsShip()) return;
        // More than 25 ship buttons are split over several messages, so others may outlive the first choice.
        if (!game.getStoredValue(pendingReplacementKey(player)).isEmpty()
                || !game.getStoredValue(resolvedKey(player)).isEmpty()) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<DiceHelper.Die> dice = DiceHelper.rollDice(10, 1);
        int result = dice.getFirst().getResult();
        RemoveUnitService.removeUnit(event, tile, game, player, tile.getSpaceUnitHolder(), type, 1);
        game.setStoredValue(pendingReplacementKey(player), tile.getPosition() + "_" + result);
        ButtonHelper.deleteMessage(event);
        List<Button> buttons = getReplacementShips(player, tile, result).stream()
                .map(replacement -> Buttons.green(
                        player.factionButtonChecker() + "fracturedRealityPlace_" + replacement.getAsyncId(),
                        replacement.localizedName(Lang.of(game))))
                .toList();
        StringBuilder message = new StringBuilder(Msg.of("ac.fracturedReality.replacement")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("dice", DiceHelper.formatDiceOutput(dice))
                .with("unit", unit.localizedName(Lang.of(game)))
                .with("system", tile.getRepresentationForButtons(game, player))
                .with("cost", result)
                .build(game));
        Msg loreQuip = getFracturedRealityLoreQuip(result);
        if (loreQuip != null) {
            message.append("\n").append(loreQuip.build(game));
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message.toString(), buttons);
    }

    @ButtonHandler("fracturedRealityPlace_")
    public static void resolveFracturedRealityPlace(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String pending = game.getStoredValue(pendingReplacementKey(player));
        if (pending.isEmpty()) return;
        String[] parts = pending.split("_", 2);
        Tile tile = game.getTileByPosition(parts[0]);
        if (tile == null) return;
        int result = Integer.parseInt(parts[1]);
        String asyncId = buttonID.substring("fracturedRealityPlace_".length());
        UnitModel unit = getReplacementShips(player, tile, result).stream()
                .filter(model -> model.getAsyncId().equals(asyncId))
                .findFirst()
                .orElse(null);
        if (unit == null) return;
        game.removeStoredValue(pendingReplacementKey(player));
        game.setStoredValue(resolvedKey(player), "y");
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 " + asyncId);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.fracturedRealityAcd2.placed")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("unit", Arg.model(ModelType.UNIT, unit.getId()))
                        .build(game));
    }

    static List<UnitModel> getReplacementShips(Player player, Tile tile, int result) {
        return Acd2UnitHelper.getUnitsWithCostAtMost(player, tile, result).stream()
                .filter(UnitModel::getIsShip)
                .filter(unit -> isInReinforcements(player, unit.getUnitType()))
                .toList();
    }

    private static boolean isInReinforcements(Player player, UnitType type) {
        // Fighters can always be placed as tokens.
        return type == UnitType.Fighter
                || ButtonHelperFactionSpecific.remainingUnitsOfType(
                                player.getGame(), Units.getUnitKey(type, player.getColorID()))
                        > 0;
    }

    private static Msg getFracturedRealityLoreQuip(int result) {
        return switch (result) {
            case 1 -> Msg.of("ac.fracturedRealityAcd2.quip.melting");
            case 2, 3 -> Msg.of("ac.fracturedRealityAcd2.quip.alive");
            case 4, 5, 6, 7 -> Msg.of("ac.fracturedRealityAcd2.quip.afraid");
            case 8, 9, 10 -> Msg.of("ac.fracturedRealityAcd2.quip.noMoon");
            default -> null;
        };
    }

    private static String pendingReplacementKey(Player player) {
        return "fracturedRealityPending_" + player.getUserID();
    }

    private static String resolvedKey(Player player) {
        return "fracturedRealityResolved_" + player.getUserID();
    }
}
