package ti4.service.breakthrough;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;

public final class DihmohnBreakthroughService {
    private static final String FRONT = "dihmohnbt";
    private static final String BACK = "dihmohnbtback";

    private DihmohnBreakthroughService() {}

    public static boolean canProduceWithOtherShips(Player player, Tile tile) {
        return tile != null
                && (player.hasUnlockedBreakthrough(FRONT) || player.hasUnlockedBreakthrough(BACK))
                && FoWHelper.playerHasActualShipsInSystem(player, tile);
    }

    public static void addCombatButton(List<Button> buttons, Player player, String position) {
        if (player.hasUnlockedBreakthrough(FRONT)) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "dihmohnBtConfirm_" + position + "|front",
                    "Place Frontier Token (On Destroy)",
                    FactionEmojis.dihmohn));
        } else if (player.hasUnlockedBreakthrough(BACK)) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "dihmohnBtConfirm_" + position + "|back",
                    "Produce Ships (On Destroy)",
                    FactionEmojis.dihmohn));
        }
    }

    @ButtonHandler("dihmohnBtConfirm_")
    public static void confirm(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String payload = buttonID.substring("dihmohnBtConfirm_".length());
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation()
                        + ", continue only if you have not flipped _Exodus Engineering_ during this combat and an opponent's non-fighter ship was destroyed.",
                List.of(
                        Buttons.green(player.factionButtonChecker() + "dihmohnBtResolve_" + payload, "Continue"),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    @ButtonHandler("dihmohnBtResolve_")
    public static void resolve(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("dihmohnBtResolve_".length()).split("\\|", 2);
        Tile tile = game.getTileByPosition(parts[0]);
        if (tile == null || parts.length != 2) return;
        boolean front = "front".equals(parts[1]);
        String current = front ? FRONT : BACK;
        String next = front ? BACK : FRONT;
        if (!player.hasUnlockedBreakthrough(current) || !player.changeBreakthrough(current, next)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), "That side of _Exodus Engineering_ is no longer available.");
            return;
        }
        ButtonHelper.deleteMessage(event);
        if (front) {
            AddTokenCommand.addToken(event, tile, Constants.FRONTIER, game);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing()
                            + " flipped _Exodus Engineering_ and placed a frontier token in "
                            + tile.getRepresentationForButtons(game, player) + ".");
            return;
        }
        List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "sling", "place");
        buttons.removeIf(button -> button.getCustomId() != null
                && (button.getCustomId().contains("_place_fighter_")
                        || button.getCustomId().contains("_place_2ff_")));
        MessageHelper.sendSpendSummaryToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing()
                        + " flipped _Exodus Engineering_. Produce 1 or 2 non-fighter ships in "
                        + tile.getRepresentationForButtons(game, player) + ".\n"
                        + ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile));
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), "Choose ships to produce:", buttons);
    }
}
