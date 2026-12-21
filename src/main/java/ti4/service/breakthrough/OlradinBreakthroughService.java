package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.thundersedge.DSHelperBreakthroughs;
import ti4.message.MessageHelper;
import ti4.service.combat.StartCombatService;

public final class OlradinBreakthroughService {
    private OlradinBreakthroughService() {}

    @ButtonHandler("olradinBtUse")
    public static void use(ButtonInteractionEvent event, Player player) {
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation()
                        + ", you can only resolve _Insurrectionist Networking_ if you resolved a policy ability during this turn.",
                List.of(
                        Buttons.green(player.factionButtonChecker() + "olradinBtContinue", "Continue"),
                        Buttons.red("deleteButtons", "Decline")));
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("olradinBtContinue")
    public static void beginMove(ButtonInteractionEvent event, Game game, Player player) {
        if (!player.hasUnlockedBreakthrough("olradinbt") || player.getTg() < 1) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    "You need _Insurrectionist Networking_ and 1 trade good to use this effect.");
            return;
        }
        List<Button> buttons = game.getTileMap().values().stream()
                .filter(tile -> tile.getPlanetUnitHolders().stream()
                        .anyMatch(planet -> planet.getUnitCount(UnitType.Infantry, player) > 0))
                .sorted(Comparator.comparing(Tile::getPosition))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + "olradinBtSystem_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
        String spent = player.gainTG(-1);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " spent 1 trade good " + spent
                        + " using _Insurrectionist Networking_.");
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "You have no infantry on planets.");
        } else {
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(), "Choose a system containing your infantry:", buttons);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("olradinBtSystem_")
    public static void selectSource(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring("olradinBtSystem_".length()));
        if (tile == null) return;
        List<Button> buttons = tile.getPlanetUnitHolders().stream()
                .filter(planet -> planet.getUnitCount(UnitType.Infantry, player) > 0)
                .map(planet -> Buttons.green(
                        player.factionButtonChecker() + "olradinBtPlanet_" + tile.getPosition() + "|"
                                + planet.getName(),
                        Helper.getPlanetRepresentation(planet.getName(), game)))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), "You no longer have infantry on planets in that system.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), "Choose a planet containing your infantry:", buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("olradinBtPlanet_")
    public static void selectDestination(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("olradinBtPlanet_".length()).split("\\|", 2);
        List<Button> buttons = new ArrayList<>();
        for (String position : Adjacency.of(game, player).forEffects().from(parts[0])) {
            Tile tile = game.getTileByPosition(position);
            if (tile == null) continue;
            for (Planet planet : tile.getPlanetUnitHolders()) {
                if (planet.getUnits().entrySet().stream()
                        .noneMatch(entry -> entry.getValue() > 0
                                && !entry.getKey().colorID().equals(player.getColorID()))) continue;
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "olradinBtMove_" + parts[1] + "|" + planet.getName(),
                        Helper.getPlanetRepresentation(planet.getName(), game)));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), "There are no adjacent planets containing another player's units.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), "Choose a planet in an adjacent system:", buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("olradinBtMove_")
    public static void move(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("olradinBtMove_".length()).split("\\|", 2);
        Planet source = game.getUnitHolderFromPlanet(parts[0]);
        Planet destination = game.getUnitHolderFromPlanet(parts[1]);
        UnitKey infantry = Units.getUnitKey(UnitType.Infantry, player.getColor());
        if (source == null || destination == null || infantry == null || source.getUnitCount(infantry) < 1) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "That infantry is no longer available.");
            return;
        }
        Tile destinationTile = game.getTileFromPlanet(destination.getName());
        if (destinationTile == null || TwilightsFallMonumentsButtonHandler.preventsCoexistence(game, destinationTile)) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "Units cannot coexist on that planet.");
            return;
        }
        destination.addUnitsWithStates(infantry, source.removeUnit(infantry, 1));
        ButtonHelperAbilities.resolveCoexistence(event, game, player, destination.getName());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " moved 1 infantry from " + Helper.getPlanetRepresentation(source.getName(), game)
                        + " into coexistence on " + Helper.getPlanetRepresentation(destination.getName(), game)
                        + " using _Insurrectionist Networking_.");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("olradinBtPurge")
    public static void purge(ButtonInteractionEvent event, Game game, Player player) {
        if (!player.hasUnlockedBreakthrough("olradinbt")) return;
        player.removeBreakthrough("olradinbt");
        DSHelperBreakthroughs.doLanefirBtCheck(game, player);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(), player.getRepresentationNoPing() + " purged _Insurrectionist Networking_.");
        ButtonHelper.deleteTheOneButton(event);
        for (Tile tile : game.getTileMap().values()) {
            for (Planet planet : tile.getPlanetUnitHolders()) {
                if (planet.getUnitCount(UnitType.Infantry, player) < 1) continue;
                Player defender = game.getRealPlayersNNeutral().stream()
                        .filter(other -> other != player && !player.isPlayerMemberOfAlliance(other))
                        .filter(other -> FoWHelper.playerHasUnitsOnPlanet(other, planet))
                        .findFirst()
                        .orElse(null);
                if (defender != null) StartCombatService.startGroundCombat(player, defender, game, event, planet, tile);
            }
        }
    }
}
