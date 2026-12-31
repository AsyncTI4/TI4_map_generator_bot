package ti4.discord.interactions.buttons.handlers.faction.discordantstars.kjalengard;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitKey;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class KjalengardUnitHandler {
    public static void addFlagshipButton(List<Button> buttons, Player player, Tile tile) {
        if (!ButtonHelper.doesPlayerHaveFSHere("kjalengard_flagship", player, tile)) return;
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "kjalengardFlagship_" + tile.getPosition(),
                "Place Captured Units (Round End)",
                FactionEmojis.kjalengard));
    }

    @ButtonHandler("kjalengardFlagship_")
    public static void chooseLocation(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring("kjalengardFlagship_".length()));
        if (tile == null || !ButtonHelper.doesPlayerHaveFSHere("kjalengard_flagship", player, tile)) return;
        List<Button> buttons = new ArrayList<>();
        String prefix = player.factionButtonChecker() + "kjalengardFlagshipLocation_" + tile.getPosition() + "|";
        buttons.add(Buttons.green(prefix + "space", "Space"));
        for (Planet planet : tile.getPlanetUnitHolders()) {
            buttons.add(
                    Buttons.green(prefix + planet.getName(), Helper.getPlanetRepresentation(planet.getName(), game)));
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation()
                        + ", after the first round of combat, you may place up to 2 of your captured units in this system. Choose where to place a unit:",
                buttons);
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("kjalengardFlagshipLocation_")
    public static void chooseUnit(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts =
                buttonID.substring("kjalengardFlagshipLocation_".length()).split("\\|", 2);
        Tile tile = parts.length == 2 ? game.getTileByPosition(parts[0]) : null;
        if (tile == null || !tile.getUnitHolders().containsKey(parts[1])) return;
        List<Button> buttons = new ArrayList<>();
        player.getNomboxTile().getUnitHolders().values().stream()
                .flatMap(holder -> holder.getUnitKeysForPlayer(player).stream())
                .distinct()
                .forEach(key -> {
                    UnitModel unit = player.getUnitFromUnitKey(key);
                    if (unit != null) {
                        buttons.add(Buttons.gray(
                                player.factionButtonChecker() + "kjalengardFlagshipPlace_" + parts[0] + "|" + parts[1]
                                        + "|" + key.asyncID(),
                                "Place 1 " + unit.getName(),
                                unit.getUnitEmoji()));
                    }
                });
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", choose your captured units to place, you may place up to 2:",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("kjalengardFlagshipPlace_")
    public static void placeUnit(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("kjalengardFlagshipPlace_".length()).split("\\|", 3);
        Tile tile = parts.length == 3 ? game.getTileByPosition(parts[0]) : null;
        if (tile == null || !tile.getUnitHolders().containsKey(parts[1])) return;
        UnitKey key = player.getNomboxTile().getUnitHolders().values().stream()
                .flatMap(holder -> holder.getUnitKeysForPlayer(player).stream())
                .filter(unit -> unit.asyncID().equals(parts[2]))
                .findFirst()
                .orElse(null);
        UnitModel unit = key == null ? null : player.getUnitFromUnitKey(key);
        if (unit == null) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        String unitList = "1 " + parts[2] + " " + parts[1];
        if (TwilightsFallMonumentsButtonHandler.blocksCoexistence(game, tile, unitList)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "Units cannot be placed into coexistence in this system.");
            return;
        }
        List<RemoveUnitService.RemovedUnit> removed =
                RemoveUnitService.removeUnits(event, player.getNomboxTile(), game, player.getColor(), "1 " + parts[2]);
        if (removed.isEmpty()) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        AddUnitService.addUnits(event, tile, game, player.getColor(), unitList, removed);
        String location = "space".equals(parts[1])
                ? tile.getRepresentationForButtons(game, player)
                : Helper.getPlanetRepresentation(parts[1], game);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation() + " placed 1 captured " + unit.getName() + " in " + location + ".");
        if (player.getNomboxTile().getUnitHolders().values().stream()
                .flatMap(holder -> holder.getUnitKeysForPlayer(player).stream())
                .noneMatch(captured -> captured.asyncID().equals(parts[2]))) {
            ButtonHelper.deleteTheOneButton(event);
        }
    }
}
