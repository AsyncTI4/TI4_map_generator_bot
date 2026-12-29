package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.combat.CancelGroundHitsButtonId;
import ti4.discord.interactions.buttons.handlers.combat.CombatButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class SomnusCoreHandler {
    public static void offerDeploy(Game game, Player player, Tile tile) {
        if (!player.ownsUnit("titans_warsun") || tile.getSpaceUnitHolder().getUnitCount(UnitType.Flagship, player) < 1)
            return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", you may replace your flagship with _Somnus Core_.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "somnusDeploy_" + tile.getPosition(),
                                "Deploy Somnus Core"),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    @ButtonHandler("somnusDeploy_")
    public static void deploy(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring("somnusDeploy_".length()));
        if (tile == null
                || !player.ownsUnit("titans_warsun")
                || tile.getSpaceUnitHolder().getUnitCount(UnitType.Flagship, player) < 1) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "1 fs");
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 ws");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " replaced their flagship with _Somnus Core_ in "
                        + tile.getRepresentationForButtons(game, player) + ".");
        ButtonHelper.deleteMessage(event);
    }

    public static void addCancelButtons(
            List<Button> buttons, Game game, Player player, Tile tile, String planet, int hits) {
        if (!player.ownsUnit("titans_warsun2") || tile.getSpaceUnitHolder().getUnitCount(UnitType.Warsun, player) < 1)
            return;
        Set<String> systems =
                new HashSet<>(Adjacency.of(game, player).forEffects().from(tile.getPosition()));
        systems.add(tile.getPosition());
        for (String position : systems) {
            Tile sleeperTile = game.getTileByPosition(position);
            if (sleeperTile == null || (game.isFowMode() && sleeperTile.hasFog(player))) continue;
            for (Planet sleeperPlanet : sleeperTile.getPlanetUnitHolders()) {
                if (!sleeperPlanet.getTokenList().contains(Constants.TOKEN_SLEEPER_PNG)) continue;
                buttons.add(Buttons.gray(
                        player.factionButtonChecker() + "somnusCancel_" + tile.getPosition() + "|" + hits + "|"
                                + (planet == null ? "space" : planet) + "|" + sleeperPlanet.getName(),
                        "Remove sleeper on " + sleeperPlanet.getName() + " to cancel 1 hit (once per round)"));
            }
        }
    }

    @ButtonHandler("somnusCancel_")
    public static void cancel(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("somnusCancel_".length()).split("\\|", 4);
        if (parts.length != 4) return;
        Tile tile = game.getTileByPosition(parts[0]);
        Tile sleeperTile = game.getTileFromPlanet(parts[3]);
        if (tile == null
                || sleeperTile == null
                || !player.ownsUnit("titans_warsun2")
                || tile.getSpaceUnitHolder().getUnitCount(UnitType.Warsun, player) < 1
                || (!sleeperTile.getPosition().equals(tile.getPosition())
                        && !Adjacency.of(game, player)
                                .forEffects()
                                .from(tile.getPosition())
                                .contains(sleeperTile.getPosition()))
                || !sleeperTile.getUnitHolders().get(parts[3]).getTokenList().contains(Constants.TOKEN_SLEEPER_PNG))
            return;
        sleeperTile.removeToken(Constants.TOKEN_SLEEPER_PNG, parts[3]);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + " removed a sleeper token from " + parts[3]
                        + " using _Somnus Core II_.");
        if ("space".equals(parts[2])) {
            CombatButtonHandler.cancelSpaceHits(event, player, "cancelSpaceHits_" + parts[0] + "_" + parts[1], game);
        } else {
            CombatButtonHandler.cancelGroundHits(
                    event, player, CancelGroundHitsButtonId.of(parts[0], Integer.parseInt(parts[1]), parts[2]), game);
        }
    }
}
