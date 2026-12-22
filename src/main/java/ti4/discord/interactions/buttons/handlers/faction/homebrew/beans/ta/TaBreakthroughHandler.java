package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.Helper;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class TaBreakthroughHandler {

    private static final String SAFE_HAVENS = "tabt";
    private static final String SAFE_HAVENS_PLACE = "taSafeHavensPlace_";
    private static final String SAFE_HAVENS_USED = "taSafeHavensUsed_";

    public static void offerSafeHavensInfantry(Game game, Player player, String planetName) {
        if (game == null
                || player == null
                || planetName == null
                || !player.hasUnlockedBreakthrough(SAFE_HAVENS)
                || !game.getStoredValue(SAFE_HAVENS_USED + player.getFaction()).isEmpty()) {
            return;
        }
        Tile tile = game.getTileFromPlanet(planetName);
        Planet planet = tile == null ? null : tile.getUnitHolderFromPlanet(planetName);
        if (planet == null || !TaAbilityHandler.planetHasAnyAttachment(tile, planetName)) {
            return;
        }
        List<Button> buttons = List.of(
                Buttons.green(
                        player.factionButtonChecker() + SAFE_HAVENS_PLACE + tile.getPosition() + "|" + planetName,
                        "Place 1 Infantry",
                        player.getFactionEmoji()),
                Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("homebrew.taBreakthrough.youMayPlace1InfantryOn")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game),
                buttons);
    }

    @ButtonHandler(SAFE_HAVENS_PLACE)
    public static void placeSafeHavensInfantry(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(SAFE_HAVENS_PLACE.length()).split("\\|", 2);
        Tile tile = game == null || parts.length != 2 ? null : game.getTileByPosition(parts[0]);
        Planet planet = tile == null || parts.length != 2 ? null : tile.getUnitHolderFromPlanet(parts[1]);
        if (game == null
                || player == null
                || parts.length != 2
                || planet == null
                || !player.hasUnlockedBreakthrough(SAFE_HAVENS)
                || !game.getStoredValue(SAFE_HAVENS_USED + player.getFaction()).isEmpty()
                || !TaAbilityHandler.planetHasAnyAttachment(tile, parts[1])) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 infantry " + parts[1]);
        game.setStoredValue(SAFE_HAVENS_USED + player.getFaction(), "used");
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.taBreakthrough.placed1InfantryOnWithSafe")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", Helper.getPlanetRepresentation(parts[1], game))
                        .build(game));
    }

    public static boolean canUseSafeHavensCoexistence(Game game, Player player, String planetName) {
        if (game == null || player == null || !player.hasReadyBreakthrough(SAFE_HAVENS)) {
            return false;
        }
        Tile tile = game.getTileFromPlanet(planetName);
        Planet planet = tile == null ? null : tile.getUnitHolderFromPlanet(planetName);
        return planet != null
                && player.getPlanets().contains(planetName)
                && TaAbilityHandler.planetHasAnyAttachment(tile, planetName);
    }

    public static Button getSafeHavensCoexistenceButton(Player player, String planetName) {
        return Buttons.green(
                player.factionButtonChecker() + "taSafeHavensCoexistence_" + planetName,
                "Use Safe Havens",
                player.getFactionEmoji());
    }

    @ButtonHandler("taSafeHavensCoexistence_")
    public static void useSafeHavensCoexistence(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planetName = buttonID.replace("taSafeHavensCoexistence_", "");
        List<Player> othersOnPlanet = othersWithUnitsOnPlanet(game, player, planetName);
        if (!canUseSafeHavensCoexistence(game, player, planetName)
                || !ButtonHelperAbilities.resolveCoexistence(event, game, player, planetName)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        BreakthroughCommandHelper.exhaustBreakthrough(player, SAFE_HAVENS);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.taBreakthrough.forcedTheirGroundForcesIntoCoexistence")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game));
        if (game.isFowMode()) {
            for (Player other : othersOnPlanet) {
                MessageHelper.sendMessageToChannel(
                        other.getCorrectChannel(),
                        Msg.of("homebrew.taBreakthrough.forcedTheirGroundForcesIntoCoexistence2")
                                .withPlayer(other, PlayerForm.REPRESENTATION)
                                .with("player2", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                                .with("planet", Helper.getPlanetRepresentation(planetName, game))
                                .build(game));
            }
        }
        ButtonHelper.deleteMessage(event);
    }

    private static List<Player> othersWithUnitsOnPlanet(Game game, Player player, String planetName) {
        UnitHolder planet = game.getUnitHolderFromPlanet(planetName);
        if (!game.isFowMode() || planet == null) return List.of();
        return ButtonHelper.getPlayersWithUnitsOnAPlanet(game, planet).stream()
                .filter(other -> other != player)
                .toList();
    }

    public static void clearSafeHavens(Game game) {
        if (game == null) {
            return;
        }
        for (Player player : game.getRealPlayers()) {
            game.removeStoredValue(SAFE_HAVENS_USED + player.getFaction());
        }
    }
}
