package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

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
class PrivateersAcd2ButtonHandler {

    private static final UnitType[] SHIP_UNITS = {
        UnitType.Fighter,
        UnitType.Destroyer,
        UnitType.Cruiser,
        UnitType.Carrier,
        UnitType.Dreadnought,
        UnitType.Flagship,
        UnitType.Warsun
    };
    private static final UnitType[] NON_FIGHTER_SHIPS = {
        UnitType.Destroyer, UnitType.Cruiser, UnitType.Carrier, UnitType.Dreadnought, UnitType.Flagship, UnitType.Warsun
    };

    @ButtonHandler("resolvePrivateers")
    public static void resolvePrivateers(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : ButtonHelper.getTilesWithShipsInTheSystem(player, game)) {
            if (!tile.isHomeSystem(game) && countNonFighterShips(tile, player) > 0) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "privateersChoose_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.privateersAcd2.noSystems")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.privateersAcd2.chooseSystem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("privateersChoose_")
    public static void resolvePrivateersChoose(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.replace("privateersChoose_", "");
        Tile tile = game.getTileByPosition(pos);
        ButtonHelper.deleteMessage(event);
        if (tile == null || tile.isHomeSystem(game)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "privateers")),
                    game);
            return;
        }
        UnitHolder space = tile.getSpaceUnitHolder();
        List<Button> buttons = new ArrayList<>();
        for (UnitType type : NON_FIGHTER_SHIPS) {
            if (space.getUnitCount(type, player) > 0) {
                int cost = shipCost(player, type);
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "privateersResolve_" + pos + "_" + type.name(),
                        Msg.of("ac.privateersAcd2.gain.button")
                                .with("cost", cost)
                                .with(
                                        "unit",
                                        Msg.of("common.unitType.name")
                                                .with("unit", type.plainName())
                                                .with("name", type.humanReadableName())),
                        game));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.nonFighter").with("card", Arg.model(ModelType.ACTION_CARD, "privateers")),
                    game);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.privateersAcd2.chooseShip")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("privateersResolve_")
    public static void resolvePrivateersResolve(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("privateersResolve_", "").split("_", 2);
        if (parts.length < 2) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String pos = parts[0];
        UnitType chosen = UnitType.valueOf(parts[1]);
        Tile tile = game.getTileByPosition(pos);
        ButtonHelper.deleteMessage(event);
        if (tile == null || tile.isHomeSystem(game)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "privateers")),
                    game);
            return;
        }
        UnitHolder space = tile.getSpaceUnitHolder();

        StringBuilder neutralUnits = new StringBuilder();
        for (UnitType type : SHIP_UNITS) {
            int count = space.getUnitCount(type, player);
            if (count > 0) {
                RemoveUnitService.removeUnit(event, tile, game, player, space, type, count);
                if (!neutralUnits.isEmpty()) neutralUnits.append(", ");
                neutralUnits.append(count).append(" ").append(type.value);
            }
        }
        if (!neutralUnits.isEmpty()) {
            AddUnitService.addUnits(event, tile, game, game.getNeutralColor(), neutralUnits.toString());
        }

        int cost = shipCost(player, chosen);
        player.setTg(player.getTg() + cost);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.privateersAcd2.replaced")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("system", tile.getRepresentation(Lang.of(game)))
                        .with("cost", cost)
                        .with(
                                "unit",
                                Msg.of("common.unitType.name")
                                        .with("unit", chosen.plainName())
                                        .with("name", chosen.humanReadableName()))
                        .build(game));
    }

    private static int countNonFighterShips(Tile tile, Player player) {
        UnitHolder space = tile.getSpaceUnitHolder();
        int total = 0;
        for (UnitType type : NON_FIGHTER_SHIPS) {
            total += space.getUnitCount(type, player);
        }
        return total;
    }

    private static int shipCost(Player player, UnitType type) {
        UnitModel model = player.getUnitByType(type);
        return model == null ? 0 : (int) model.getCost();
    }
}
