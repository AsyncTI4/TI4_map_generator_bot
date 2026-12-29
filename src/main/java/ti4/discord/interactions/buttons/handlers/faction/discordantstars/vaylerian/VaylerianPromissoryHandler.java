package ti4.discord.interactions.buttons.handlers.faction.discordantstars.vaylerian;

import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.FoWHelper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
public class VaylerianPromissoryHandler {
    private static final String NOTE = "dspnvayl";
    private static final String THREAD = "vaylerianPnThread_";
    public static final String RETREAT_MARKER = "_vaylerianPn";

    public static void sendCombatReminder(Game game, Player player, Tile tile) {
        if (!player.hasPlayablePromissoryInHand(NOTE)
                || player.getPromissoryNotesInPlayArea().contains(NOTE)) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("homebrew.clansFavor.mayPlay")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "vaylerianPnStart_" + tile.getPosition(),
                                Msg.of("homebrew.clansFavor.use.button"),
                                Lang.of(player)),
                        Buttons.declineDeleteButtons(Lang.of(player))));
    }

    public static void registerCombatThread(
            Game game, Player player1, Player player2, Tile tile, ThreadChannel thread) {
        if (player1.hasPlayablePromissoryInHand(NOTE)) {
            game.setStoredValue(threadKey(player1, tile.getPosition()), thread.getId());
        }
        if (!game.isFowMode() && player2.hasPlayablePromissoryInHand(NOTE)) {
            game.setStoredValue(threadKey(player2, tile.getPosition()), thread.getId());
        }
    }

    private static String threadKey(Player player, String position) {
        return THREAD + player.getColor() + "_" + position;
    }

    @ButtonHandler("vaylerianPnStart_")
    public static void start(Game game, Player holder, ButtonInteractionEvent event, String buttonID) {
        String position = buttonID.substring("vaylerianPnStart_".length());
        Player owner = game.getPNOwner(NOTE);
        if (!holder.hasPlayablePromissoryInHand(NOTE) || owner == null || owner == holder) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("homebrew.clansFavor.unavailable").build(game));
            return;
        }
        List<Button> discardButtons = ActionCardHelper.getDiscardActionCardButtons(owner, false);
        String discardMessage = Msg.of("homebrew.clansFavor.discard")
                .withPlayer(owner, PlayerForm.UNFOGGED)
                .with("hasCards", Arg.yesNo(!discardButtons.isEmpty()))
                .build(owner);
        if (discardButtons.isEmpty()) {
            MessageHelper.sendMessageToChannel(owner.getCardsInfoThread(), discardMessage);
        } else {
            MessageHelper.sendMessageToChannelWithButtons(owner.getCardsInfoThread(), discardMessage, discardButtons);
        }
        PromissoryNoteHelper.resolvePNPlay(NOTE, holder, game, event);
        String key = threadKey(holder, position);
        String threadId = game.getStoredValue(key);
        ThreadChannel thread = threadId.isEmpty() ? null : event.getJDA().getThreadChannelById(threadId);
        MessageChannel channel = thread == null ? holder.getCorrectChannel() : thread;
        Set<String> adjacent = Adjacency.of(game, holder).forMovement().from(position);
        List<Button> buttons =
                ButtonHelperModifyUnits.getRetreatSystemButtons(holder, game, position, true, false).stream()
                        .filter(button -> {
                            String id = button.getCustomId();
                            if (id == null || !id.contains("retreatUnitsFrom_")) return false;
                            String[] values = id.substring(
                                            id.indexOf("retreatUnitsFrom_") + "retreatUnitsFrom_".length())
                                    .split("_");
                            Tile destination = values.length > 1 ? game.getTileByPosition(values[1]) : null;
                            return destination != null
                                    && adjacent.contains(destination.getPosition())
                                    && game.getPlayers().values().stream()
                                            .filter(other -> other != holder
                                                    && other.getColor() != null
                                                    && !"null".equals(other.getColor()))
                                            .noneMatch(other ->
                                                    FoWHelper.playerHasActualShipsInSystem(other, destination));
                        })
                        .map(button ->
                                button.withCustomId(button.getCustomId().replace("_skilled", "") + RETREAT_MARKER))
                        .toList();
        MessageHelper.sendMessageToChannelWithButtons(
                channel,
                Msg.of("homebrew.clansFavor.played")
                        .withPlayer(holder, PlayerForm.REPRESENTATION_NO_PING)
                        .build(game),
                buttons);
        game.removeStoredValue(key);
        ButtonHelper.deleteMessage(event);
    }

    public static void clear(Game game) {
        game.getStoredValueMap().keySet().stream()
                .filter(key -> key.startsWith(THREAD))
                .toList()
                .forEach(game::removeStoredValue);
    }
}
