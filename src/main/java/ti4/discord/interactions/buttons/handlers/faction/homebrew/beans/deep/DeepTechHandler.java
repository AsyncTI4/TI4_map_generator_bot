package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

@UtilityClass
public class DeepTechHandler {
    private static final String IT_LOOKS_BACK = "bedeepg";

    public static void startAbyssalGenesis(GenericInteractionCreateEvent event, Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (!FoWHelper.playerHasShipsInSystem(player, tile)
                    || !tile.getPlanetUnitHolders().isEmpty()) {
                continue;
            }

            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "produceAbyssalGenesis_" + tile.getPosition(),
                    Msg.of("homebrew.deepTech.produceIn.button")
                            .with("system", tile.getRepresentationForButtons(game, player))
                            .build(game)));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", there are no eligible systems for _Abyssal Genesis_.");
            ButtonHelper.deleteMessage(event);
            return;
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", please select the system in which you wish to produce using _Abyssal Genesis_",
                buttons);
    }

    @ButtonHandler("produceAbyssalGenesis_")
    public static void resolveAbyssalGenesis(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String tilePos = buttonID.replace("produceAbyssalGenesis_", "");
        Tile tile = game.getTileByPosition(tilePos);
        if (tile == null
                || !FoWHelper.playerHasShipsInSystem(player, tile)
                || !tile.getPlanetUnitHolders().isEmpty()) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", you may produce up to 2 units using _Abyssal Genesis_.",
                Helper.getPlaceUnitButtons(event, player, game, tile, "deepTech", "place"));

        ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
        ButtonHelper.deleteMessage(event);
    }

    public static Button getItLooksBackButton(Player player) {
        return Buttons.green(player.factionButtonChecker() + "exhaustTech_" + IT_LOOKS_BACK, "Use It Looks Back");
    }

    public static void resolveItLooksBack(GenericInteractionCreateEvent event, Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (!hasShips(player, tile)) {
                continue;
            }
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "itLooksBackSystem_" + tile.getPosition(),
                    Msg.of("homebrew.deepTech.produceIn.button")
                            .with("system", tile.getRepresentationForButtons(game, player))
                            .build(game)));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + ", you have no systems containing your ships.");
            ButtonHelper.deleteMessage(event);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " exhausted _It Looks Back_. Select the system in which to produce 1 unit.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("itLooksBackSystem_")
    public static void selectItLooksBackSystem(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.replace("itLooksBackSystem_", ""));
        if (tile == null || !hasShips(player, tile)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<Button> buttons = getItLooksBackProductionButtons(event, game, player, tile);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + ", you cannot currently produce a unit in that system.");
            ButtonHelper.deleteMessage(event);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", produce 1 unit using _It Looks Back_. You must pay its cost.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    private static boolean hasShips(Player player, Tile tile) {
        return FoWHelper.playerHasShipsInSystem(player, tile);
    }

    private static List<Button> getItLooksBackProductionButtons(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile) {
        Set<UnitType> adjacentUnitTypes = getAdjacentOtherPlayerUnitTypes(game, player, tile);
        String placementPrefix = player.factionButtonChecker() + "placeOneNDone_dontskip_";
        return Helper.getPlaceUnitButtons(event, player, game, tile, "itLooksBack", "placeOneNDone_dontskip").stream()
                .filter(button ->
                        button.getCustomId() != null && button.getCustomId().startsWith(placementPrefix))
                .filter(button -> getProducedUnitAmount(button, placementPrefix) == 1)
                .filter(button -> getProducedUnitType(button, player, placementPrefix)
                        .map(adjacentUnitTypes::contains)
                        .orElse(false))
                .toList();
    }

    private static Set<UnitType> getAdjacentOtherPlayerUnitTypes(Game game, Player player, Tile tile) {
        Set<UnitType> unitTypes = new HashSet<>();
        for (String position : Adjacency.of(game, player).forEffects().either(tile.getPosition())) {
            Tile adjacentTile = game.getTileByPosition(position);
            if (adjacentTile == null) {
                continue;
            }
            adjacentTile
                    .getUnitHolders()
                    .values()
                    .forEach(holder -> holder.getUnits().entrySet().stream()
                            .filter(entry -> game.getRealPlayers().stream()
                                    .anyMatch(other -> !other.getColorID().equals(player.getColorID())
                                            && other.getColorID()
                                                    .equals(entry.getKey().colorID())))
                            .filter(entry -> holder.getUnitCount(entry.getKey()) > 0)
                            .map(Map.Entry::getKey)
                            .map(UnitKey::unitType)
                            .forEach(unitTypes::add));
        }
        return unitTypes;
    }

    private static Optional<UnitType> getProducedUnitType(Button button, Player player, String placementPrefix) {
        String customId = button.getCustomId();
        String remainder = customId.substring(placementPrefix.length());
        int separator = remainder.indexOf('_');
        if (separator < 0) {
            return Optional.empty();
        }
        String unitAlias = remainder.substring(0, separator).replaceFirst("^\\d+", "");
        String unitId = AliasHandler.resolveUnit(unitAlias);
        if (unitId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(Mapper.getUnitKey(unitId, player.getColorID()))
                .map(UnitKey::unitType);
    }

    private static int getProducedUnitAmount(Button button, String placementPrefix) {
        String unitAlias = button.getCustomId().substring(placementPrefix.length());
        return Character.isDigit(unitAlias.charAt(0)) ? Character.digit(unitAlias.charAt(0), 10) : 1;
    }
}
