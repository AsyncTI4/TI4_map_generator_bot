package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.List;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class SmugglerRoutesAcd2ButtonHandler {

    private static final String DESTINATION_STEP = "smugglerRoutesDestination_";
    private static final String MOVE_UNITS_STEP = "fogAllianceAgentStep3_";

    @ButtonHandler("resolveSmugglerRoutes")
    public static void chooseOrigin(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = game.getTileMap().values().stream()
                .filter(tile -> FoWHelper.playerHasShipsInSystem(player, tile))
                .map(tile -> systemButton(game, player, DESTINATION_STEP + tile.getPosition(), tile))
                .toList();
        send(game, player, Msg.of("ac.effect.smugglerRoutes.chooseOrigin"), buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(DESTINATION_STEP)
    public static void chooseDestination(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String origin = StringUtils.substringAfter(buttonID, DESTINATION_STEP);
        List<Button> buttons = destinations(game, player, origin).stream()
                .map(tile -> systemButton(game, player, MOVE_UNITS_STEP + tile.getPosition() + "_" + origin, tile))
                .toList();
        if (buttons.isEmpty()) {
            send(game, player, Msg.of("ac.effect.smugglerRoutes.noDestination"), buttons);
            return;
        }
        send(game, player, Msg.of("ac.effect.smugglerRoutes.chooseDestination"), buttons);
        ButtonHelper.deleteMessage(event);
    }

    static List<Tile> destinations(Game game, Player player, String origin) {
        return Adjacency.of(game, player).forMovement().from(origin).stream()
                .filter(position -> !position.equals(origin))
                .map(game::getTileByPosition)
                .filter(Objects::nonNull)
                .filter(tile ->
                        tile.getTileModel() == null || !tile.getTileModel().isHyperlane())
                .filter(tile -> !FoWHelper.otherPlayersHaveUnitsInSystem(player, tile, game))
                .toList();
    }

    private static Button systemButton(Game game, Player player, String id, Tile tile) {
        return Buttons.green(player.factionButtonChecker() + id, tile.getRepresentationForButtons(game, player));
    }

    private static void send(Game game, Player player, Msg message, List<Button> buttons) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                message.withPlayer(player, PlayerForm.UNFOGGED).build(game),
                buttons);
    }
}
