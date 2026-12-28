package ti4.discord.interactions.buttons.handlers.faction.base.arborec;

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
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.TileHelper;
import ti4.service.emoji.UnitEmojis;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;

@UtilityClass
public class ArborecButtonHandlers {

    @ButtonHandler("arboAgentOn_")
    public static void arboAgentOn(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String pos = buttonID.split("_")[1];
        String unit = buttonID.split("_")[2];
        List<Button> buttons = ButtonHelperAgents.getArboAgentReplacementOptions(
                player, game, event, game.getTileByPosition(pos), unit);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("faction.arborec.agent.choosePlace")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("arboAgentIn_")
    public static void arboAgentIn(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String pos = buttonID.substring(buttonID.indexOf('_') + 1);
        List<Button> buttons = ButtonHelperAgents.getUnitsToArboAgent(player, game.getTileByPosition(pos));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("faction.arborec.agent.chooseReplace")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("arboAgentPutShip_")
    public static void arboAgentPutShip(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String unitNPlace = buttonID.replace("arboAgentPutShip_", "");
        String unit = unitNPlace.split("_")[0];
        String pos = unitNPlace.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        String unitEmoji = "";
        switch (unit) {
            case "destroyer" -> {
                AddUnitService.addUnits(event, tile, game, player.getColor(), "destroyer");
                unitEmoji += UnitEmojis.destroyer;
            }
            case "cruiser" -> {
                AddUnitService.addUnits(event, tile, game, player.getColor(), "cruiser");
                unitEmoji += UnitEmojis.cruiser;
            }
            case "carrier" -> {
                AddUnitService.addUnits(event, tile, game, player.getColor(), "carrier");
                unitEmoji += UnitEmojis.carrier;
            }
            case "dreadnought" -> {
                AddUnitService.addUnits(event, tile, game, player.getColor(), "dreadnought");
                unitEmoji += UnitEmojis.dreadnought;
            }
            case "fighter" -> {
                AddUnitService.addUnits(event, tile, game, player.getColor(), "fighter");
                unitEmoji += UnitEmojis.fighter;
            }
            case "warsun" -> {
                AddUnitService.addUnits(event, tile, game, player.getColor(), "warsun");
                unitEmoji += UnitEmojis.warsun;
            }
        }
        String successMessage = Msg.of("faction.replacedShip")
                .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                .with("unit", unitEmoji)
                .with("system", tile.getRepresentationForButtons(game, player))
                .build(game);

        MessageHelper.sendMessageToChannel(event.getChannel(), successMessage);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("arboCommanderBuild_")
    public static void arboCommanderBuild(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.replace("arboCommanderBuild_", "");
        List<Button> buttons;
        Tile tile = TileHelper.getTile(event, planet, game);
        buttons = Helper.getPlaceUnitButtons(
                event, player, game, tile, "arboCommander", "placeOneNDone_dontskiparboCommander");
        String message =
                Msg.of("common.explore.freelancers.produce").withPlayer(player).build(game)
                        + ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile);
        MessageHelper.sendSpendSummaryToChannelWithButtons(event.getChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getArboHeroButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        List<Tile> tiles = new ArrayList<>();
        tiles.addAll(CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Infantry));
        tiles.addAll(CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Mech));
        List<String> poses = new ArrayList<>();
        for (Tile tile : tiles) {
            if (!poses.contains(tile.getPosition())) {
                buttons.add(Buttons.green(
                        "arboHeroBuild_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
                poses.add(tile.getPosition());
            }
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("arboHeroBuild_")
    public static void resolveArboHeroBuild(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        List<Button> buttons =
                Helper.getPlaceUnitButtons(event, player, game, game.getTileByPosition(pos), "arboHeroBuild", "place");
        String message = Msg.of("common.units.produce").withPlayer(player).build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }
}
