package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionUnitHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.helpers.adjacency.Adjacency;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.RemoveCommandCounterService;

public class CymiaeBreakthroughService {
    public static void addCombatButton(List<Button> buttons, Player player, String position) {
        if (player.hasUnlockedBreakthrough("cymiaebt")) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "cymiaeBTChoice_" + position, "Synaptic Interference (On Win)"));
        }
    }

    public static void discardActionCards(Game game, Player player) {
        List<String> cards = new ArrayList<>();
        for (int i = 0;
                i < 3
                        && (!game.getActionCards().isEmpty()
                                || !game.getDiscardActionCards().isEmpty());
                i++) {
            String card = game.drawActionCardAndDiscard();
            if (card != null) cards.add(Mapper.getActionCard(card).getRepresentation(game));
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " discarded the top 3 action cards with _Synaptic Interference_:\n"
                        + (cards.isEmpty() ? "The action card deck is empty." : String.join("\n", cards)));
    }

    @ButtonHandler("cymiaeBTChoice_")
    public static void choose(ButtonInteractionEvent event, Player player, String buttonID) {
        String pos = buttonID.substring("cymiaeBTChoice_".length());
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", resolve _Synaptic Interference_:",
                List.of(
                        Buttons.green(player.factionButtonChecker() + "cymiaeBTPurge_" + pos, "Purge PN and Move CC"),
                        Buttons.green(player.factionButtonChecker() + "cymiaeBTGain", "Gain 2 Trade Goods")));
    }

    @ButtonHandler("cymiaeBTGain")
    public static void gain(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " gained 2 trade goods with _Synaptic Interference_ "
                        + player.gainTG(2, true) + ".");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("cymiaeBTPurge_")
    public static void offerPurge(ButtonInteractionEvent event, Player player, String buttonID) {
        String pos = buttonID.substring("cymiaeBTPurge_".length());
        List<Button> buttons = new ArrayList<>();
        for (String note : player.getPromissoryNotes().keySet()) {
            if (player.ownsPromissoryNote(note)
                    && !player.getPromissoryNotesInPlayArea().contains(note)) {
                buttons.add(Buttons.gray(
                        player.factionButtonChecker() + "cymiaeBTPN_" + pos + "_" + note,
                        Mapper.getPromissoryNote(note).getName()));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), "You have no owned promissory notes in hand to purge.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                "Choose one of your promissory notes to purge for _Synaptic Interference_:",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("cymiaeBTPN_")
    public static void purge(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("cymiaeBTPN_".length()).split("_", 2);
        String pos = parts[0];
        String note = parts[1];
        if (!player.ownsPromissoryNote(note)
                || !player.getPromissoryNotes().containsKey(note)
                || player.getPromissoryNotesInPlayArea().contains(note)) return;
        game.setPurgedPN(note);
        player.removePromissoryNote(note);
        OblivionUnitHandler.doOblivionMechCheck(game, player);
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, false);
        Tile source = game.getTileByPosition(pos);
        List<Button> buttons = new ArrayList<>();
        if (source != null)
            for (Player target : game.getRealPlayers()) {
                if (target != player && CommandCounterHelper.hasCC(target, source)) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "cymiaeBTTarget_" + pos + "_" + target.getColor(),
                            "Move " + target.getColor() + " command token"));
                }
            }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " purged a promissory note with _Synaptic Interference_.");
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "There are no other players' command tokens in the system.");
        } else {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(), "Choose a command token to move:", buttons);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("cymiaeBTTarget_")
    public static void target(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("cymiaeBTTarget_".length()).split("_", 2);
        List<Button> buttons = new ArrayList<>();
        Player target = game.getPlayerFromColorOrFaction(parts[1]);
        for (String pos : Adjacency.of(game, player).forEffects().from(parts[0])) {
            Tile tile = game.getTileByPosition(pos);
            if (tile != null && target != null && !CommandCounterHelper.hasCC(target, tile))
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "cymiaeBTMove_" + parts[0] + "_" + parts[1] + "_" + pos,
                        tile.getRepresentationForButtons(game, player)));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "There are no adjacent systems.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), "Choose an adjacent system:", buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("cymiaeBTMove_")
    public static void move(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("cymiaeBTMove_".length()).split("_", 3);
        Tile source = game.getTileByPosition(parts[0]);
        Tile destination = game.getTileByPosition(parts[2]);
        Player target = game.getPlayerFromColorOrFaction(parts[1]);
        if (source == null || destination == null || target == null || !CommandCounterHelper.hasCC(target, source))
            return;
        RemoveCommandCounterService.fromTile(target.getColor(), source, game, player);
        destination.addCC(Mapper.getCCID(target.getColor()));
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " moved a command token with _Synaptic Interference_ to "
                        + destination.getRepresentationForButtons(game, player) + ".");
        ButtonHelper.deleteMessage(event);
    }
}
