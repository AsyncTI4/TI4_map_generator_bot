package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;

@UtilityClass
public class StrategicAidAcd2ButtonHandler {

    private static final int MAX_NEIGHBORS = 2;

    @ButtonHandler("resolveStrategicAid")
    public static void resolveStrategicAid(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        List<Integer> candidates = player.getSCs().stream()
                .filter(sc -> game.getPlayedSCs().contains(sc))
                .sorted()
                .toList();
        if (candidates.size() == 1) {
            offerNeighbors(player, game, candidates.getFirst());
            return;
        }
        List<Integer> options = candidates.isEmpty()
                ? player.getSCs().stream().sorted().toList()
                : candidates;
        List<Button> buttons = new ArrayList<>();
        for (int sc : options) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "strategicAidCard_" + sc, Helper.getSCName(sc, game)));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + ", you have no strategy card for _Strategic Aid_.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", choose the strategy card whose strategic action you are"
                        + " resolving with _Strategic Aid_.",
                buttons);
    }

    @ButtonHandler("strategicAidCard_")
    public static void chooseStrategicAidCard(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String sc = buttonID.substring("strategicAidCard_".length());
        if (!Helper.isInteger(sc) || !player.getSCs().contains(Integer.parseInt(sc))) return;
        ButtonHelper.deleteMessage(event);
        offerNeighbors(player, game, Integer.parseInt(sc));
    }

    private static void offerNeighbors(Player player, Game game, int sc) {
        game.setStoredValue(storageKey(game, sc), "");
        List<Button> buttons = new ArrayList<>();
        for (Player target : game.getRealPlayers()) {
            if (target == player || !player.getAbilityNeighbours().contains(target)) continue;
            buttons.add(FoWHelper.fogSafeTargetButton(
                    player.factionButtonChecker() + "strategicAidNeighbor_" + sc + "_" + target.getFaction(),
                    "green",
                    target,
                    player));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + ", you have no neighbors to choose for _Strategic Aid_.");
            return;
        }
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", choose up to 2 of your neighbors. During this strategic"
                        + " action, they may spend command tokens from their reinforcements instead of their"
                        + " strategy pool.",
                buttons);
    }

    @ButtonHandler("strategicAidNeighbor_")
    public static void chooseStrategicAidNeighbor(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("strategicAidNeighbor_".length()).split("_", 2);
        if (parts.length != 2 || !Helper.isInteger(parts[0])) return;
        int sc = Integer.parseInt(parts[0]);
        Player target = game.getPlayerFromColorOrFaction(parts[1]);
        if (target == null || target == player || !player.getAbilityNeighbours().contains(target)) return;

        Set<String> chosen = chosenFactions(game, sc);
        if (chosen.size() >= MAX_NEIGHBORS || !chosen.add(target.getFaction())) return;
        game.setStoredValue(storageKey(game, sc), String.join(",", chosen));
        if (chosen.size() >= MAX_NEIGHBORS) {
            ButtonHelper.deleteMessage(event);
        } else {
            ButtonHelper.deleteTheOneButton(event);
        }
        MessageHelper.sendMessageToChannel(
                target.getCorrectChannel(),
                target.getRepresentationUnfogged() + ", " + player.getRepresentationNoPing()
                        + " chose you for _Strategic Aid_. When you follow **" + Helper.getSCName(sc, game)
                        + "** this round, you may spend a command token from your reinforcements instead of your"
                        + " strategy pool.");
    }

    /**
     * True when this player was chosen with Strategic Aid for this round's play of {@code scNum} and still has a
     * command token in reinforcements to spend.
     */
    public static boolean canFollowFromReinforcements(Game game, Player player, int scNum) {
        if (scNum < 0 || !chosenFactions(game, scNum).contains(player.getFaction())) return false;
        return player.getCommandTokenLimit() - Helper.getCCCount(game, player.getColor()) > 0;
    }

    private static Set<String> chosenFactions(Game game, int sc) {
        String stored = game.getStoredValue(storageKey(game, sc));
        if (stored == null || stored.isBlank()) return new LinkedHashSet<>();
        return new LinkedHashSet<>(Arrays.asList(stored.split(",")));
    }

    private static String storageKey(Game game, int sc) {
        return "strategicAid_r" + game.getRound() + "_sc" + sc;
    }
}
