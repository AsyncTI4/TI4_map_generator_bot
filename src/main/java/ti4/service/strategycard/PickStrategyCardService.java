package ti4.service.strategycard;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.List;
import java.util.Queue;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.strategycard.PickStrategyCardButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.helpers.omega_phase.PriorityTrackHelper;
import ti4.helpers.omega_phase.PriorityTrackHelper.PriorityTrackMode;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.game.StartPhaseService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.megagame.MegagameStrategyPhaseService;
import ti4.service.player.PlayerStatsService;

@UtilityClass
public class PickStrategyCardService {

    public static void secondHalfOfSCPick(GenericInteractionCreateEvent event, Player player, Game game, int scPicked) {
        boolean isFowPrivateGame = game.isFowMode();

        String msgExtra = "";
        boolean allPicked = true;
        Player privatePlayer = null;
        List<Player> activePlayers = getSCPickOrder(game);
        int maxSCsPerPlayer = game.getStrategyCardsPerPlayer();
        if (maxSCsPerPlayer < 1) {
            maxSCsPerPlayer = 1;
        }
        if (!game.getStoredValue("exhaustedSC" + scPicked).isEmpty()) {
            game.setSCPlayed(scPicked, Boolean.TRUE);
        }
        if (MegagameGroupService.isActive(game)) {
            MegagameStrategyPhaseService.afterPick(event, game, player);
            return;
        }

        boolean nextCorrectPing = false;
        Queue<Player> players = new ArrayDeque<>(activePlayers);
        while (players.iterator().hasNext()) {
            Player currentPlayer = players.poll();
            if (currentPlayer == null || !currentPlayer.isRealPlayer()) {
                continue;
            }
            int playerScCount = currentPlayer.getSCs().size();
            if (nextCorrectPing && playerScCount < maxSCsPerPlayer && currentPlayer.getFaction() != null) {
                msgExtra += Texts.getBean()
                        .render(
                                Msg.of("status.transition.firstPick")
                                        .with("player", currentPlayer.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
                game.setPhaseOfGame("strategy");
                privatePlayer = currentPlayer;
                allPicked = false;
                break;
            }
            if (currentPlayer == player) {
                nextCorrectPing = true;
            }
            if (playerScCount < maxSCsPerPlayer && currentPlayer.getFaction() != null) {
                players.add(currentPlayer);
            }
        }

        // SEND EXTRA MESSAGE
        if (isFowPrivateGame) {
            if (privatePlayer != null) {
                MessageHelper.sendMessageToChannel(privatePlayer.getPrivateChannel(), msgExtra);
                game.updateActivePlayer(privatePlayer);
                game.setPhaseOfGame("strategy");
                game.updateActivePlayer(privatePlayer);
                boolean queuedPick = false;
                if (event instanceof ButtonInteractionEvent bevent) {
                    queuedPick = checkForQueuedSCPick(bevent, privatePlayer, game, msgExtra);
                }
                if (!queuedPick) {
                    checkForForcePickLastStratCard(event, privatePlayer, game, msgExtra);
                } else {
                    return;
                }
            }
        } else {
            if (!allPicked) {
                game.updateActivePlayer(privatePlayer);
                game.setPhaseOfGame("strategy");
                boolean queuedPick;
                if (event instanceof ButtonInteractionEvent bevent) {
                    queuedPick = checkForQueuedSCPick(bevent, privatePlayer, game, msgExtra);
                } else {
                    queuedPick = checkForQueuedSCPick(null, privatePlayer, game, msgExtra);
                }
                if (!queuedPick) {
                    checkForForcePickLastStratCard(event, privatePlayer, game, msgExtra);
                } else {
                    return;
                }
            } else {
                MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msgExtra);
            }
        }
        if (allPicked) {
            StartPhaseService.startActionPhase(event, game);
        }
    }

    public static void checkForForcePickLastStratCard(
            GenericInteractionCreateEvent event, Player privatePlayer, Game game, String msgExtra) {
        List<Button> scButtons = Helper.getRemainingSCButtons(game, privatePlayer);
        if (scButtons.size()
                == 1) { // if there is only one strategy card left to pick (4p/8p games), force pick last strategy card
            MessageHelper.sendMessageToChannel(
                    privatePlayer.getCorrectChannel(),
                    Msg.of("scs.pick.last").with("player", privatePlayer.getRepresentation()),
                    game);
            int unpickedStrategyCard = 0;
            for (Integer sc : game.getSCList()) {
                if (sc <= 0) continue; // some older games have a 0 in the list of SCs
                boolean held = false;
                for (Player p : game.getPlayers().values()) {
                    if (p == null || p.getFaction() == null) {
                        continue;
                    }
                    if (p.getSCs() != null && p.getSCs().contains(sc)) {
                        held = true;
                        break;
                    }
                }
                if (held) continue;
                if (game.isTwilightsFallMode()
                        && game.getStoredValue("deflectedSC").equalsIgnoreCase(sc + "")
                        && Helper.getRemainingSCButtons(game, privatePlayer, false)
                                        .size()
                                > 1) {
                    continue;
                }
                unpickedStrategyCard = sc;
                break;
            }
            PlayerStatsService.secondHalfOfPickSC(event, game, privatePlayer, unpickedStrategyCard);
            secondHalfOfSCPick(event, privatePlayer, game, unpickedStrategyCard);
        } else {
            MessageHelper.sendMessageToChannelWithButtons(privatePlayer.getCorrectChannel(), msgExtra, scButtons);
        }
    }

    public static boolean checkForQueuedSCPick(
            ButtonInteractionEvent event, Player privatePlayer, Game game, String msgExtra) {
        Player player = privatePlayer;
        String alreadyQueued = game.getStoredValue(player.getFaction() + "scpickqueue");

        if (player.isNpc()) {
            alreadyQueued = "1_2_3_4_5_6_7_8";
            if (game.isTwilightsFallMode()) {
                alreadyQueued = "1_3_4_5_8_2_6_7";
            }
        }

        if (!alreadyQueued.isEmpty()) {
            int unpickedStrategyCard = 0;
            for (String scNum : alreadyQueued.split("_")) {
                if (!player.isNpc()) {
                    game.setStoredValue(
                            player.getFaction() + "scpickqueue",
                            game.getStoredValue(player.getFaction() + "scpickqueue")
                                    .replace(scNum + "_", ""));
                }
                int sc = Integer.parseInt(scNum);
                boolean held = false;
                for (Player p : game.getRealPlayers()) {
                    if (p.getSCs() != null && p.getSCs().contains(sc)) {
                        held = true;
                        break;
                    }
                }
                if (held) continue;
                unpickedStrategyCard = sc;
                break;
            }
            if (unpickedStrategyCard == 0) {
                MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), Msg.of("scs.pick.taken"), game);
                return false;
            } else {
                MessageHelper.sendMessageToChannel(
                        privatePlayer.getCorrectChannel(),
                        Msg.of("scs.pick.queued").with("player", privatePlayer.getRepresentation(false, false)),
                        game);
                return PickStrategyCardButtonHandler.scPick(event, game, player, "scPick_" + unpickedStrategyCard);
            }
        }
        return false;
    }

    public static List<Player> getSCPickOrder(Game game) {
        if (game.hasAnyPriorityTrackMode()) {
            List<Player> pickOrder = PriorityTrackHelper.getPriorityTrack(game);
            if (game.getPriorityTrackMode() == PriorityTrackMode.AFTER_SPEAKER) {
                Player speaker = game.getSpeaker();
                if (speaker != null) {
                    pickOrder.remove(speaker);
                    pickOrder.addFirst(speaker);
                }
            }
            return pickOrder;
        }

        List<Player> activePlayers = Helper.getSpeakerOrFullPriorityOrder(game);
        if (game.isReverseSpeakerOrder()
                || !game.getStoredValue("willRevolution").isEmpty()) {
            Collections.reverse(activePlayers);
        }
        return activePlayers;
    }

    public static int getSCPickOrderNumber(Game game, Player player) {
        List<Player> activePlayers = getSCPickOrder(game);
        int scPickOrder = 1;
        for (Player p : activePlayers) {
            if (p == null || p.getFaction() == null) {
                continue;
            }
            if (p.getFaction().equals(player.getFaction())) {
                break;
            }
            scPickOrder++;
        }
        return scPickOrder;
    }
}
