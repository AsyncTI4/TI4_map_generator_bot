package ti4.discord.interactions.buttons.handlers.faction.discordantstars.lizho;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class LizhoUnitHandler {
    private record Trap(Player owner, String id) {}

    public static Button startTurnButton(Player player) {
        return Buttons.gray(player.factionButtonChecker() + "lizhoMechStart", "Move or Swap Trap", FactionEmojis.lizho);
    }

    @ButtonHandler("lizhoMechStart")
    public static void chooseMechPlanet(Game game, Player player, ButtonInteractionEvent event) {
        if (!player.hasUnit("lizho_mech")) return;
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            for (Planet planet : tile.getPlanetUnitHolders()) {
                if (planet.getUnitCount(UnitType.Mech, player) < 1) continue;
                String label = Helper.getPlanetRepresentation(planet.getName(), game)
                        + (hasTrapToken(planet) ? " (Trap)" : "");
                buttons.add(
                        Buttons.green(player.factionButtonChecker() + "lizhoMechPlanet_" + planet.getName(), label));
            }
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation()
                        + ", choose a planet containing your Oro-Zhin Elite (Li-Zho mech). Check your `#cards-info` thread for trap information.",
                buttons);
    }

    @ButtonHandler("lizhoMechPlanet_")
    public static void chooseTrapPlanet(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String destination = buttonID.substring("lizhoMechPlanet_".length());
        Planet planet = game.getPlanetsInfo().get(destination);
        if (!player.hasUnit("lizho_mech") || planet == null || planet.getUnitCount(UnitType.Mech, player) < 1) return;
        List<Button> buttons = new ArrayList<>();
        Set<String> visible = game.isFowMode() ? FoWHelper.getTilePositionsToShow(game, player) : null;
        for (Tile tile : game.getTileMap().values()) {
            if (visible != null && !visible.contains(tile.getPosition())) continue;
            for (Planet source : tile.getPlanetUnitHolders()) {
                if (source.getName().equals(destination)
                        || !hasTrapToken(source)
                        || trapsOn(game, source.getName()).isEmpty()) continue;
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "lizhoMechSource_" + destination + "|" + source.getName(),
                        Helper.getPlanetRepresentation(source.getName(), game)));
            }
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationNoPing()
                        + ", choose a planet with a trap to move or swap. Check your `#cards-info` thread for trap information.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("lizhoMechSource_")
    public static void chooseSourceTrap(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("lizhoMechSource_".length()).split("\\|", 2);
        if (parts.length != 2 || !validPlanets(game, player, parts[0], parts[1])) return;
        List<Trap> traps = trapsOn(game, parts[1]);
        if (traps.size() == 1) {
            chooseDestinationTrap(game, player, event, parts[0], parts[1], 0);
            return;
        }
        List<Button> buttons = trapButtons(player, traps, "lizhoMechSourceTrap_" + parts[0] + "|" + parts[1] + "|");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                "Choose a trap on the selected planet. Check your `#cards-info` thread for trap information.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("lizhoMechSourceTrap_")
    public static void selectSourceTrap(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("lizhoMechSourceTrap_".length()).split("\\|", 3);
        if (parts.length != 3 || !validPlanets(game, player, parts[0], parts[1])) return;
        chooseDestinationTrap(game, player, event, parts[0], parts[1], Integer.parseInt(parts[2]));
    }

    private static void chooseDestinationTrap(
            Game game,
            Player player,
            ButtonInteractionEvent event,
            String destination,
            String source,
            int sourceIndex) {
        List<Trap> sourceTraps = trapsOn(game, source);
        if (sourceIndex < 0 || sourceIndex >= sourceTraps.size()) return;
        List<Trap> destinationTraps = trapsOn(game, destination);
        Planet planet = game.getPlanetsInfo().get(destination);
        if (planet == null || hasTrapToken(planet) != !destinationTraps.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "The trap on the mech's planet does not match its recorded card information.");
            return;
        }
        if (destinationTraps.size() <= 1) {
            moveOrSwap(game, player, event, destination, source, sourceIndex, destinationTraps.isEmpty() ? -1 : 0);
            return;
        }
        List<Button> buttons = trapButtons(
                player,
                destinationTraps,
                "lizhoMechDestinationTrap_" + destination + "|" + source + "|" + sourceIndex + "|");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                "Choose a trap on the mech's planet to swap. Check your `#cards-info` thread for trap information.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("lizhoMechDestinationTrap_")
    public static void selectDestinationTrap(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts =
                buttonID.substring("lizhoMechDestinationTrap_".length()).split("\\|", 4);
        if (parts.length != 4 || !validPlanets(game, player, parts[0], parts[1])) return;
        moveOrSwap(game, player, event, parts[0], parts[1], Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
    }

    private static void moveOrSwap(
            Game game,
            Player player,
            ButtonInteractionEvent event,
            String destination,
            String source,
            int sourceIndex,
            int destinationIndex) {
        if (!validPlanets(game, player, destination, source)) return;
        List<Trap> sourceTraps = trapsOn(game, source);
        List<Trap> destinationTraps = trapsOn(game, destination);
        if (sourceIndex < 0
                || sourceIndex >= sourceTraps.size()
                || (destinationIndex < 0 && !destinationTraps.isEmpty())
                || destinationIndex >= destinationTraps.size()) return;
        Trap sourceTrap = sourceTraps.get(sourceIndex);
        sourceTrap.owner().setTrapCardPlanet(sourceTrap.id(), destination);
        Trap destinationTrap = destinationIndex < 0 ? null : destinationTraps.get(destinationIndex);
        if (destinationTrap == null) {
            ButtonHelperAbilities.removeATrapToken(game, source);
            ButtonHelperAbilities.addATrapToken(game, destination);
        } else {
            destinationTrap.owner().setTrapCardPlanet(destinationTrap.id(), source);
        }
        ActionCardHelper.sendActionCardInfo(game, sourceTrap.owner());
        if (destinationTrap != null && destinationTrap.owner() != sourceTrap.owner()) {
            ActionCardHelper.sendActionCardInfo(game, destinationTrap.owner());
        }
        String action = destinationTrap == null ? " moved a trap from " : " swapped traps between ";
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + action
                        + Helper.getPlanetRepresentation(source, game) + (destinationTrap == null ? " to " : " and ")
                        + Helper.getPlanetRepresentation(destination, game) + ".");
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> trapButtons(Player player, List<Trap> traps, String prefix) {
        List<Button> buttons = new ArrayList<>();
        for (int i = 0; i < traps.size(); i++) {
            Trap trap = traps.get(i);
            Integer number = trap.owner() == player ? player.getTrapCards().get(trap.id()) : null;
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + prefix + i,
                    number == null ? "Trap " + (i + 1) : "Trap (" + number + ")"));
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        return buttons;
    }

    private static List<Trap> trapsOn(Game game, String planet) {
        List<Trap> traps = new ArrayList<>();
        for (Player owner : game.getRealPlayers()) {
            for (Map.Entry<String, String> entry : owner.getTrapCardsPlanets().entrySet()) {
                if (planet.equals(entry.getValue())) traps.add(new Trap(owner, entry.getKey()));
            }
        }
        return traps;
    }

    private static boolean hasTrapToken(Planet planet) {
        return planet.getTokenList().stream().anyMatch(token -> token.matches("attachment_lizhotrap[1-6]?\\.png"));
    }

    private static boolean validPlanets(Game game, Player player, String destination, String source) {
        Planet mechPlanet = game.getPlanetsInfo().get(destination);
        Planet trapPlanet = game.getPlanetsInfo().get(source);
        return player.hasUnit("lizho_mech")
                && mechPlanet != null
                && trapPlanet != null
                && mechPlanet.getUnitCount(UnitType.Mech, player) > 0
                && !destination.equals(source)
                && hasTrapToken(trapPlanet);
    }
}
