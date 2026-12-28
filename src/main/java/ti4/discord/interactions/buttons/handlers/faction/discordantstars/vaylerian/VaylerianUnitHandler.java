package ti4.discord.interactions.buttons.handlers.faction.discordantstars.vaylerian;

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
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.FoWHelper;
import ti4.helpers.adjacency.Adjacency;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class VaylerianUnitHandler {
    private static final String RESTRICTION = "vaylerianLostCause_";

    public static void addFlagshipButton(List<Button> buttons, Player owner, Player opponent, Tile tile) {
        if (owner == null
                || opponent == null
                || owner == opponent
                || !ButtonHelper.doesPlayerHaveFSHere("vaylerian_flagship", owner, tile)) return;
        buttons.add(Buttons.gray(
                owner.factionButtonChecker() + "lostCauseStart_" + tile.getPosition() + "|" + opponent.getColor(),
                "Use Lost Cause",
                FactionEmojis.vaylerian));
    }

    @ButtonHandler("lostCauseStart_")
    public static void chooseSystem(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("lostCauseStart_".length()).split("\\|", 2);
        Tile tile = parts.length == 2 ? game.getTileByPosition(parts[0]) : null;
        Player opponent = parts.length == 2 ? game.getPlayerFromColorOrFaction(parts[1]) : null;
        if (tile == null
                || opponent == null
                || opponent == player
                || !ButtonHelper.doesPlayerHaveFSHere("vaylerian_flagship", player, tile)) return;
        List<Button> buttons = new ArrayList<>();
        for (String position : eligibleSystems(game, player, opponent, tile)) {
            Tile destination = game.getTileByPosition(position);
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "lostCauseChoose_" + tile.getPosition() + "|" + opponent.getColor()
                            + "|" + position,
                    destination.getRepresentationForButtons(game, player)));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "There are no eligible adjacent retreat systems.");
            return;
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation()
                        + ", choose an adjacent system your opponent cannot retreat to during this combat.",
                buttons);
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("lostCauseChoose_")
    public static void selectSystem(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("lostCauseChoose_".length()).split("\\|", 3);
        Tile tile = parts.length == 3 ? game.getTileByPosition(parts[0]) : null;
        Player opponent = parts.length == 3 ? game.getPlayerFromColorOrFaction(parts[1]) : null;
        if (tile == null
                || opponent == null
                || opponent == player
                || !ButtonHelper.doesPlayerHaveFSHere("vaylerian_flagship", player, tile)
                || !eligibleSystems(game, player, opponent, tile).contains(parts[2])) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That retreat system is no longer eligible.");
            return;
        }
        game.setStoredValue(key(tile.getPosition(), opponent), player.getColor() + "|" + parts[2]);
        Tile destination = game.getTileByPosition(parts[2]);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation()
                        + " used the Lost Cause (the Vaylerian flagship); their opponent cannot retreat to "
                        + destination.getRepresentationForButtons(game, player) + " during this combat.");
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    opponent.getCorrectChannel(),
                    opponent.getRepresentation()
                            + ", your opponent used the Lost Cause. You cannot retreat to "
                            + destination.getRepresentationForButtons(game, opponent) + " during this combat.");
        }
        ButtonHelper.deleteMessage(event);
    }

    private static List<String> eligibleSystems(Game game, Player owner, Player opponent, Tile tile) {
        Set<String> adjacent = Adjacency.of(game, owner).forEffects().from(tile.getPosition());
        Set<String> visible = game.isFowMode() ? FoWHelper.getTilePositionsToShow(game, owner) : null;
        return ButtonHelperModifyUnits.getRetreatSystemButtons(opponent, game, tile.getPosition(), false, false)
                .stream()
                .map(Button::getCustomId)
                .filter(id -> id != null && id.contains("retreatUnitsFrom_"))
                .map(id -> id.substring(id.indexOf("retreatUnitsFrom_") + "retreatUnitsFrom_".length())
                        .split("_"))
                .filter(parts -> parts.length >= 2)
                .map(parts -> parts[1])
                .filter(position -> adjacent.contains(position) && (visible == null || visible.contains(position)))
                .distinct()
                .toList();
    }

    private static String key(String position, Player opponent) {
        return RESTRICTION + position + "_" + opponent.getColor();
    }

    public static boolean isRetreatBlocked(Game game, Player player, String from, String to) {
        String[] values = game.getStoredValue(key(from, player)).split("\\|", 2);
        if (values.length != 2 || !to.equals(values[1])) return false;
        Player owner = game.getPlayerFromColorOrFaction(values[0]);
        Tile tile = game.getTileByPosition(from);
        return owner != null
                && tile != null
                && FoWHelper.playerHasActualShipsInSystem(owner, tile)
                && FoWHelper.playerHasActualShipsInSystem(player, tile);
    }

    public static void clearCombat(Game game, String position) {
        String prefix = RESTRICTION + position + "_";
        game.getStoredValueMap().keySet().stream()
                .filter(key -> key.startsWith(prefix))
                .toList()
                .forEach(game::removeStoredValue);
    }

    public static void clearAll(Game game) {
        game.getStoredValueMap().keySet().stream()
                .filter(key -> key.startsWith(RESTRICTION))
                .toList()
                .forEach(game::removeStoredValue);
    }
}
