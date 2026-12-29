package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.myrr;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
public class MyrrBreakthroughHandler {

    private static final String BT = "myrrbt";
    public static final String REMOTE_WORKFORCE_KEY = "myrrBtRemoteWorkforce";
    public static final String PRODUCTION_USED_KEY = "myrrBtProductionUsed";

    public static boolean usedUnitProduction(String productionContext) {
        return switch (productionContext) {
            case "tacticalAction",
                    "warfare",
                    "construction",
                    "ministerBuild",
                    "anarchy7Build",
                    "lumi7Build",
                    "obsessivedesigns",
                    "celdauriHero",
                    "mycoharmonies" -> true;
            default -> false;
        };
    }

    public static void offerRemoteWorkforce(
            ButtonInteractionEvent event, Game game, Player player, String sourcePosition) {
        if (!player.hasReadyBreakthrough(BT)) {
            return;
        }

        List<Button> buttons = new ArrayList<>();
        Set<Tile> tiles = ButtonHelper.getTilesOfUnitsWithProduction(player, game);
        for (Tile tile : tiles) {
            if (sourcePosition.equals(tile.getPosition())) {
                continue;
            }

            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "myrrBtProduce_" + sourcePosition + "_" + tile.getPosition(),
                    tile.getRepresentationForButtons(game, player)));
        }

        if (buttons.isEmpty()) {
            return;
        }

        buttons.add(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Decline"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation()
                        + ", you may exhaust _Remote Workforce_ to resolve PRODUCTION in another system.",
                buttons);
    }

    @ButtonHandler("myrrBtProduce_")
    public static void resolveRemoteWorkforce(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] positions = buttonID.replace("myrrBtProduce_", "").split("_", 2);
        String sourcePosition = positions[0];
        String position = positions.length > 1 ? positions[1] : "";
        Tile tile = game.getTileByPosition(position);

        if (!player.hasUnlockedBreakthrough(BT)
                || player.isBreakthroughExhausted(BT)
                || tile == null
                || sourcePosition.equals(position)
                || !ButtonHelper.getTilesOfUnitsWithProduction(player, game).contains(tile)) {
            ButtonHelper.deleteMessage(event);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", that system is no longer eligible for _Remote Workforce_.");
            return;
        }

        player.setBreakthroughExhausted(BT, true);
        game.setStoredValue(REMOTE_WORKFORCE_KEY + player.getFaction(), position);
        ButtonHelper.deleteMessage(event);

        List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "myrrBt", "place");
        int production = Helper.getProductionValue(player, game, tile, false);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("homebrew.myrrBreakthrough.isResolvingRemoteWorkforceInIts")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .with("production", production)
                        .build(game),
                buttons);
    }
}
