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
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperStats;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.MiscEmojis;

@UtilityClass
class StasisHaulAcd2ButtonHandler {

    private static final UnitType[] SHIP_UNITS = {
        UnitType.Carrier,
        UnitType.Dreadnought,
        UnitType.Cruiser,
        UnitType.Flagship,
        UnitType.Warsun,
        UnitType.Destroyer,
        UnitType.Fighter
    };

    @ButtonHandler("resolveStasisHaul")
    public static void resolveStasisHaul(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : ButtonHelper.getTilesWithShipsInTheSystem(player, game)) {
            for (UnitType type : SHIP_UNITS) {
                if (tile.getSpaceUnitHolder().getUnitCount(type, player) > 0 && capacity(player, type) > 0) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "stasisHaulShip_" + tile.getPosition() + "_" + type.name(),
                            Msg.of("ac.stasisHaulAcd2.capacityIn.button")
                                    .with(
                                            "unit",
                                            Msg.of("common.unitType.name")
                                                    .with("unit", type.plainName())
                                                    .with("name", type.humanReadableName()))
                                    .with("capacity", capacity(player, type))
                                    .with("system", tile.getRepresentationForButtons(game, player))
                                    .build(game)));
                }
            }
        }
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.stasisHaulAcd2.noShips")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }
        buttons.add(Buttons.cancelDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.stasisHaulAcd2.chooseShip")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("stasisHaulShip_")
    public static void resolveStasisHaulShip(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("stasisHaulShip_", "").split("_", 2);
        ButtonHelper.deleteMessage(event);
        if (parts.length < 2) {
            return;
        }
        Tile tile = game.getTileByPosition(parts[0]);
        UnitType type;
        try {
            type = UnitType.valueOf(parts[1]);
        } catch (IllegalArgumentException e) {
            return;
        }
        String where = tile == null
                ? Msg.of("homebrew.system.active").build(game)
                : tile.getRepresentationForButtons(game, player);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "stasisHaulComm",
                Msg.of("ac.stasisHaulAcd2.gainCommodity.button"),
                game,
                MiscEmojis.comm));
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.stasisHaulAcd2.sInHas2CapacityDuring")
                        .withPlayer(player)
                        .with(
                                "unit",
                                Msg.of("common.unitType.name")
                                        .with("unit", type.plainName())
                                        .with("name", type.humanReadableName()))
                        .with("where", where)
                        .build(game),
                buttons);
    }

    @ButtonHandler("stasisHaulComm")
    public static void resolveStasisHaulComm(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelperStats.gainComms(event, game, player, 1, false);
    }

    private static int capacity(Player player, UnitType type) {
        UnitModel model = player.getUnitByType(type);
        return model == null ? 0 : model.getCapacityValue();
    }
}
