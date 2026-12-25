package ti4.discord.interactions.buttons.handlers.faction.discordantstars.celdauri;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiTechHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class CeldauriUnitHandler {
    private static final String CHOOSE_PAYMENT = "celdauriMinutemanPayment_";
    private static final String CHOOSE_PLANET = "celdauriMinutemanPlanet_";

    public static boolean canUseFlagshipProduction(Game game, Player player, Tile tile) {
        return tile != null
                && game.getActivePlayer() == player
                && player.ownsUnit("celdauri_flagship")
                && ButtonHelper.doesPlayerHaveFSHere("celdauri_flagship", player, tile)
                && game.getRealPlayersExcludingThis(player).stream()
                        .anyMatch(other -> tile.getUnitHolders().values().stream()
                                .anyMatch(holder -> holder.getUnitCount(UnitType.Spacedock, other) > 0));
    }

    public static int getFlagshipProductionBonus(Game game, Player player, Tile tile) {
        if (!canUseFlagshipProduction(game, player, tile)) {
            return 0;
        }
        int total = 0;
        for (UnitHolder holder : tile.getUnitHolders().values()) {
            for (var unit : holder.getUnits().entrySet()) {
                if (unit.getKey().unitType() != UnitType.Spacedock
                        || player.unitBelongsToPlayer(unit.getKey())
                        || ThurvialiTechHandler.canUseStructureOnPlanetContainingUnits(
                                game, player, holder, unit.getKey())) {
                    continue;
                }
                Player owner = game.getPlayerByColorID(unit.getKey().colorID()).orElse(null);
                if (owner == null || owner.isNeutral()) {
                    continue;
                }
                UnitModel dock = owner.getUnitFromUnitKey(unit.getKey());
                if (dock == null) {
                    continue;
                }
                int value = dock.getProductionValue();
                if ("res".equals(dock.getBasicProduction()) || value == 2 || value == 4) {
                    if (holder instanceof Planet planet) {
                        value += owner.hasUnit("celdauri_spacedock") || owner.hasUnit("celdauri_spacedock2")
                                ? Math.max(planet.getResources(), planet.getInfluence())
                                : planet.getResources();
                    } else {
                        value = 0;
                    }
                }
                if (value > 0 && player.hasRelic("boon_of_the_cerulean_god")) {
                    value++;
                }
                if (value > 0 && player.hasAbility("synthesis")) {
                    value++;
                }
                if (value > 0 && player.hasTech("pm_br")) {
                    value += 2;
                }
                if (value > 0
                        && holder instanceof Planet planet
                        && planet.getTokenList().contains("attachment_beansworkforce.png")) {
                    value += Math.max(1, planet.getInfluence());
                }
                total += value * unit.getValue();
            }
        }
        return total;
    }

    public static void offerMinutemanDeploy(Tile tile, Player player, Game game) {
        if (tile == null
                || !player.hasUnit("celdauri_mech")
                || ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech") >= player.getUnitCap("mf")
                || eligiblePlanets(tile, player).isEmpty()) return;
        List<Button> buttons = new ArrayList<>();
        if (player.getTg() > 0) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + CHOOSE_PAYMENT + tile.getPosition() + "|tg",
                    "Spend 1 Trade Good",
                    FactionEmojis.celdauri));
        }
        if (player.getCommodities() > 0) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + CHOOSE_PAYMENT + tile.getPosition() + "|commodity",
                    "Spend 1 Commodity",
                    FactionEmojis.celdauri));
        }
        if (buttons.isEmpty()) return;
        buttons.add(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Decline"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", you may spend 1 trade good or 1 commodity to deploy a "
                        + "_Minuteman_ in " + tile.getRepresentationForButtons(game, player) + ".",
                buttons);
    }

    @ButtonHandler(CHOOSE_PAYMENT)
    private static void choosePlanet(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(CHOOSE_PAYMENT.length()).split("\\|", 2);
        Tile tile = parts.length == 2 ? game.getTileByPosition(parts[0]) : null;
        if (tile == null || !player.hasUnit("celdauri_mech")) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That deployment or payment is no longer available.");
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Planet planet : eligiblePlanets(tile, player)) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + CHOOSE_PLANET + tile.getPosition() + "|" + parts[1] + "|"
                            + planet.getName(),
                    "Deploy on " + Helper.getPlanetRepresentation(planet.getName(), game),
                    FactionEmojis.celdauri));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "You have no space docks on planets in that system.");
            return;
        }
        buttons.add(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Decline"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", choose a planet for _Minuteman_.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(CHOOSE_PLANET)
    private static void deployMinuteman(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(CHOOSE_PLANET.length()).split("\\|", 3);
        Tile tile = parts.length == 3 ? game.getTileByPosition(parts[0]) : null;
        int previousMechs = tile.getUnitHolders().get(parts[2]).getUnitCount(UnitType.Mech, player);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 mf " + parts[2]);
        Tile updatedTile = game.getTileByPosition(tile.getPosition());
        UnitHolder planet =
                updatedTile == null ? null : updatedTile.getUnitHolders().get(parts[2]);
        if (planet == null || planet.getUnitCount(UnitType.Mech, player) <= previousMechs) return;
        String payment;
        if ("tg".equals(parts[1])) {
            payment = "1 trade good " + player.gainTG(-1);
        } else {
            int before = player.getCommodities();
            player.setCommodities(before - 1);
            payment = "1 commodity (" + before + " -> " + player.getCommodities() + ")";
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " spent " + payment + " to deploy 1 _Minuteman_ on "
                        + Helper.getPlanetRepresentation(parts[2], game) + ".");
        ButtonHelper.deleteMessage(event);
    }

    private static List<Planet> eligiblePlanets(Tile tile, Player player) {
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> planet.getUnitCount(UnitType.Spacedock, player) > 0)
                .toList();
    }
}
