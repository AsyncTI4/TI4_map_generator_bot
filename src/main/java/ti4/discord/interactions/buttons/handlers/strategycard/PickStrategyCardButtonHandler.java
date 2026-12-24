package ti4.discord.interactions.buttons.handlers.strategycard;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ActionCardTargets;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.emoji.ColorEmojis;
import ti4.service.game.StartPhaseService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.player.PlayerStatsService;
import ti4.service.strategycard.PickStrategyCardService;

@UtilityClass
public class PickStrategyCardButtonHandler {

    @ButtonHandler("queueScPick_")
    public static void queueScPick(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        if (game.getActivePlayer() == player) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), Msg.of("scs.queue.turn").build(game));
        }
        String num = buttonID.split("_")[1];
        game.setStoredValue(
                player.getFaction() + "scpickqueue",
                game.getStoredValue(player.getFaction() + "scpickqueue") + num + "_");
        String alreadyQueued = game.getStoredValue(player.getFaction() + "scpickqueue");
        int number = PickStrategyCardService.getSCPickOrderNumber(game, player);
        if (game.isFowMode()) {
            number = 8;
        }
        int numQueued = alreadyQueued.split("_").length;
        if (alreadyQueued.isEmpty()) {
            numQueued = 0;
        }
        List<Button> buttons = StartPhaseService.getQueueSCPickButtons(game, player);
        String msg = StartPhaseService.getQueueSCMessage(game, player);
        if (number <= numQueued) {
            msg += "\n" + Msg.of("scs.queue.restart").build(game);
            buttons = new ArrayList<>();
            buttons.add(Buttons.gray("restartSCQueue", Msg.of("common.restartQueue.button"), Lang.of(game)));
        } else {
            msg += "\n" + Msg.of("common.twilightsFall.queue.another").build(game);
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("restartSCQueue")
    public static void restartSCQueue(ButtonInteractionEvent event, Game game, Player player) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        game.setStoredValue(player.getFaction() + "scpickqueue", "");
        List<Button> buttons = StartPhaseService.getQueueSCPickButtons(game, player);
        String msg = StartPhaseService.getQueueSCMessage(game, player);
        msg += "\n" + Msg.of("scs.queue.choose").build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("scPick_")
    public static boolean scPick(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String num = buttonID.replace("scPick_", "");
        int scpick = Integer.parseInt(num);

        String pdValue = game.getStoredValue("Public Disgrace");
        String pdOnly = game.getStoredValue("Public Disgrace Only");

        if (pdValue != null && pdValue.contains("_" + scpick)) {
            // If the player who picked is the one who set the preset, remove the preset and skip triggering
            if (pdValue.contains(player.getFaction())) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        Msg.of("scs.pick.disgrace.presetRemoved")
                                .withPlayer(player, PlayerForm.UNFOGGED)
                                .with("card", scpick)
                                .build(player));
                game.setStoredValue("Public Disgrace", "");
            } else if (pdOnly.isEmpty()
                    || (pdOnly.contains("_" + player.getFaction()) || pdOnly.contains("_" + player.getColor()))) {
                for (Player p2 : game.getRealPlayers()) {
                    if (p2 == player) continue;
                    Optional<String> disgrace = p2.findPlayableActionCard("disgrace");
                    if (pdValue.contains(p2.getFaction()) && disgrace.isPresent()) {
                        ActionCardHelper.playAC(event, game, p2, disgrace.get(), game.getMainGameChannel());
                        ActionCardTargets.record(game, "Public Disgrace", p2, player);
                        game.setStoredValue("Public Disgrace", "");
                        String msg = Msg.of("scs.pick.chosen")
                                .withPlayer(player, PlayerForm.UNFOGGED)
                                .with("card", game.getSCEmojiWordRepresentation(scpick))
                                .build(game);
                        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);

                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                Msg.of("scs.pick.disgrace.hit")
                                        .withPlayer(player, PlayerForm.REPRESENTATION)
                                        .with("card", game.getSCEmojiWordRepresentation(scpick))
                                        .build(game));
                        return false;
                    }
                }
            }
        }
        if (!applyDeflectionCostIfNeeded(game, player, scpick, event)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("scs.pick.deflection.blocked")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .build(game));
            return false;
        }

        if (game.getLaws().containsKey("checks") || game.getLaws().containsKey("absol_checks")) {
            secondHalfOfSCPickWhenChecksNBalances(event, player, game, scpick);
            return true;
        } else {
            boolean pickSuccessful = PlayerStatsService.secondHalfOfPickSC(event, game, player, scpick);
            if (pickSuccessful) {
                PickStrategyCardService.secondHalfOfSCPick(event, player, game, scpick);
                ButtonHelper.deleteMessage(event);
                return true;
            }
        }
        return false;
    }

    static boolean isDeflectedStrategyCard(Game game, int scpick) {
        return game.getStoredValue("deflectedSC").equalsIgnoreCase(String.valueOf(scpick));
    }

    static boolean applyDeflectionCostIfNeeded(Game game, Player player, int scpick, ButtonInteractionEvent event) {
        if (game.isTwilightsFallMode() || !isDeflectedStrategyCard(game, scpick)) {
            return true;
        }
        if (player.hasRelicReady("emelpar")) {
            player.addExhaustedRelic("emelpar");
            return true;
        }
        if (player.hasRelicReady("absol_emelpar")) {
            player.addExhaustedRelic("absol_emelpar");
            return true;
        }
        if (player.getStrategicCC() < 1) return false;

        player.setStrategicCC(player.getStrategicCC() - 1);
        ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "picked a _Deflection_'d strategy card");
        return true;
    }

    // @ButtonHandler("checksNBalancesPt2_")
    // public static void resolvePt2ChecksNBalances(
    //         ButtonInteractionEvent event, Player player, Game game, String buttonID) {
    //     String scPicked = buttonID.split("_")[1];
    //     int scpick = Integer.parseInt(scPicked);
    //     String factionPicked = buttonID.split("_")[2];
    //     Player p2 = game.getPlayerFromColorOrFaction(factionPicked);

    //     PlayerStatsService.secondHalfOfPickSC(event, game, p2, scpick);

    //     String recipientMessage = p2.getRepresentationUnfogged() + " was given " + Helper.getSCName(scpick, game)
    //             + (!game.isFowMode() ? " by " + player.getFactionEmoji() : "");
    //     MessageHelper.sendMessageToChannel(p2.getCorrectChannel(), recipientMessage);

    //     if (game.isFowMode()) {
    //         MessageHelper.sendMessageToChannel(
    //                 player.getCorrectChannel(), p2.getColor() + " was given " + Helper.getSCName(scpick, game));
    //     }
    //     event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    //     List<Button> buttons = getPlayerOptionsForChecksNBalances(player, game, scpick);
    //     if (buttons.isEmpty()) {
    //         StartPhaseService.startActionPhase(event, game);
    //         game.setStoredValue("willRevolution", "");
    //     } else {
    //         boolean foundPlayer = false;
    //         Player privatePlayer = null;
    //         List<Player> players = game.getRealPlayers();
    //         if (game.isReverseSpeakerOrder()
    //                 || !game.getStoredValue("willRevolution").isEmpty()) {
    //             Collections.reverse(players);
    //         }
    //         for (Player p3 : players) {
    //             if (p3.getFaction().equalsIgnoreCase(game.getStoredValue("politicalStabilityFaction"))) {
    //                 continue;
    //             }
    //             if (foundPlayer) {
    //                 privatePlayer = p3;
    //                 foundPlayer = false;
    //             }
    //             if (p3 == player) {
    //                 foundPlayer = true;
    //             }
    //         }
    //         if (privatePlayer == null) {
    //             privatePlayer = game.getRealPlayers().getFirst();
    //         }
    //         game.setPhaseOfGame("strategy");
    //         game.updateActivePlayer(privatePlayer);
    //         MessageHelper.sendMessageToChannelWithButtons(
    //                 privatePlayer.getCorrectChannel(),
    //                 privatePlayer.getRepresentationUnfogged()
    //                         + ", please use buttons to pick which strategy card you wish to give someone else.",
    //                 Helper.getRemainingSCButtons(game, privatePlayer));
    //     }
    // }

    public static List<Button> getPlayerOptionsForChecksNBalances(Player player, Game game, int scPicked) {
        List<Button> buttons = new ArrayList<>();
        List<Player> activePlayers = game.getRealPlayers();

        int maxSCsPerPlayer = game.getStrategyCardsPerPlayer();
        if (maxSCsPerPlayer < 1) {
            maxSCsPerPlayer = 1;
        }
        int minNumOfSCs = 10;
        for (Player p2 : activePlayers) {
            if (p2.getSCs().size() < minNumOfSCs) {
                minNumOfSCs = p2.getSCs().size();
            }
        }
        if (minNumOfSCs == maxSCsPerPlayer) {
            return buttons;
        }
        boolean scGroups = MegagameGroupService.isActive(game);
        for (Player p2 : activePlayers) {
            if (p2 == player || (scGroups && !MegagameGroupService.sameGroup(game, p2, scPicked))) {
                continue;
            }
            if (p2.getSCs().size() < maxSCsPerPlayer) {
                if (game.isFowMode()) {
                    buttons.add(Buttons.gray("checksNBalancesPt2_" + scPicked + "_" + p2.getFaction(), p2.getColor()));
                } else {
                    buttons.add(Buttons.gray(
                                    "checksNBalancesPt2_" + scPicked + "_" + p2.getFaction(),
                                    p2.getFactionModel().getShortName())
                            .withEmoji(Emoji.fromFormatted(p2.getFactionEmoji())));
                }
            }
        }
        if (buttons.isEmpty()) {
            buttons.add(Buttons.gray(
                            "checksNBalancesPt2_" + scPicked + "_" + player.getFaction(),
                            player.getFactionModel().getShortName())
                    .withEmoji(Emoji.fromFormatted(player.getFactionEmoji())));
        }

        return buttons;
    }

    private static void secondHalfOfSCPickWhenChecksNBalances(
            ButtonInteractionEvent event, Player player, Game game, int scPicked) {
        List<Button> buttons = getPlayerOptionsForChecksNBalances(player, game, scPicked);
        Map<Integer, Integer> strategyCardToTradeGoodCount = game.getScTradeGoods();

        for (Player playerStats : game.getRealPlayers()) {
            if (playerStats.getSCs().contains(scPicked)) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("scs.pick.busy")
                                .with("card", Helper.getSCName(scPicked, game))
                                .build(game));
                return;
            }
        }
        Integer tgCount = strategyCardToTradeGoodCount.get(scPicked);
        if (tgCount != null && tgCount != 0) {
            int tg = player.getTg();
            if (player.hasTech("tf-futurepath")) {
                ButtonHelperAgents.resolveArtunoCheck(player, tgCount * 2);
                tgCount *= 3;
            }
            tg += tgCount;
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("scs.pick.gain")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .with("count", tgCount)
                            .with("card", Helper.getSCName(scPicked, game))
                            .build(game));
            if (game.isFowMode()) {
                String messageToSend = Msg.of("scs.pick.gain")
                        .with("player", ColorEmojis.getColorEmojiWithName(player.getColor()))
                        .with("count", tgCount)
                        .with("card", Helper.getSCName(scPicked, game))
                        .build(game);
                FoWHelper.pingAllPlayersWithFullStats(game, event, player, messageToSend);
            }
            player.setTg(tg);
            CommanderUnlockCheckService.checkPlayer(player, "hacan");
            ButtonHelperAbilities.pillageCheck(player, game);
            game.setScTradeGood(scPicked, 0);
            if (scPicked == 2 && game.isRedTapeMode()) {
                for (int x = 0; x < tgCount; x++) {
                    ButtonHelper.offerRedTapeButtons(game, player);
                }
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("scs.pick.checks.chooseRecipient")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
