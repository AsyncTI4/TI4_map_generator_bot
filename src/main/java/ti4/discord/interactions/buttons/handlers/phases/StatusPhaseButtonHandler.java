package ti4.discord.interactions.buttons.handlers.phases;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.helpers.ObjectiveHelper;
import ti4.helpers.SecretObjectiveHelper;
import ti4.helpers.StatusHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.StatusCleanupService;
import ti4.service.button.ReactionService;
import ti4.service.emoji.MiscEmojis;
import ti4.service.fow.FowScoringStatusService;
import ti4.service.game.EndGameService;
import ti4.service.game.StartPhaseService;
import ti4.service.info.ListPlayerInfoService;
import ti4.service.objectives.RevealPublicObjectiveService;
import ti4.service.objectives.SecretsOnlyService;

@UtilityClass
class StatusPhaseButtonHandler {

    @ButtonHandler("reveal_stage_")
    public static void revealPOStage(ButtonInteractionEvent event, String buttonID, Game game) {
        String stage = buttonID.replace("reveal_stage_", "");
        if ("true".equalsIgnoreCase(game.getStoredValue("forcedScoringOrder"))) {
            if (StatusHelper.isStatusScoring(game)) {
                StringBuilder missingPeople = new StringBuilder();
                for (Player player : game.getRealPlayers()) {
                    String so = game.getStoredValue(player.getFaction() + "round" + game.getRound() + "SO");
                    if (so.isEmpty()) {
                        if (!missingPeople.isEmpty()) {
                            missingPeople.append(", ");
                        }
                        missingPeople.append(player.getRepresentation(false, true));
                    }
                }
                if (!missingPeople.isEmpty()) {
                    MessageHelper.sendMessageToChannel(
                            game.getActionsChannel(),
                            Msg.of("status.reveal.secretsMissing").with("players", Arg.raw(missingPeople.toString())),
                            game);
                    return;
                }
            }
        }
        if (!game.getStoredValue("revealedPOInRound" + game.getRound()).isEmpty()) {
            MessageHelper.sendMessageToChannel(game.getActionsChannel(), Msg.of("status.reveal.alreadyRevealed"), game);
            return;
        } else {
            game.setStoredValue("revealedPOInRound" + game.getRound(), "Yes");
        }
        String revealedObjective = null;
        if (!game.isRedTapeMode() && !game.isCivilizedSocietyMode() && !game.isSecretsOnlyMode()) {
            if ("2".equalsIgnoreCase(stage)) {
                RevealPublicObjectiveService.revealS2(game, event);
            } else if (stage.contains("2position_")) {
                int location = Integer.parseInt(stage.replace("2position_", ""));
                game.swapStage2(1, location);
                RevealPublicObjectiveService.revealS2(game, event);
            } else if (stage.contains("1position_")) {
                int location = Integer.parseInt(stage.replace("1position_", ""));
                game.swapStage1(1, location);
                RevealPublicObjectiveService.revealS1(game, event);
            } else if ("2x2".equalsIgnoreCase(stage)) {
                RevealPublicObjectiveService.revealTwoStage2(game, event.getChannel());
            } else if ("none".equalsIgnoreCase(stage)) {
                // continue without revealing anything
            } else {
                revealedObjective = RevealPublicObjectiveService.revealS1(game, event);
            }
        } else {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), Msg.of("status.reveal.noneInMode"), game);
            int playersWithSCs = 0;
            for (Player player2 : game.getRealPlayers()) {
                if (player2.getSCs() != null
                        && !player2.getSCs().isEmpty()
                        && !player2.getSCs().contains(0)) {
                    playersWithSCs++;
                }
            }
            if (playersWithSCs > 0) {
                StatusCleanupService.runStatusCleanup(game);
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        Msg.of("status.reveal.cleanupRun").with("ping", Arg.raw(game.getPing())),
                        game);
            }
            if (game.isSecretsOnlyMode()) {
                SecretsOnlyService.offerStatusPhaseSecretObjectives(game);
            }
        }

        if (!game.isOmegaPhaseMode()) {
            StartPhaseService.startStatusHomework(event, game);
        } else {
            StatusHelper.commitStatusScoringEvent(game);
            if (Constants.IMPERIUM_REX_ID.equalsIgnoreCase(revealedObjective)) {
                EndGameService.secondHalfOfGameEnd(event, game, true, true, false);
            } else {
                var speakerPlayer = game.getSpeaker();
                ObjectiveHelper.secondHalfOfPeakStage1(game, speakerPlayer, 1);
                TextChannel tableTalkChannel = game.getTableTalkChannel();
                if (!game.isFowMode() && tableTalkChannel != null) {
                    MessageHelper.sendMessageToChannel(
                            tableTalkChannel,
                            Msg.of("status.reveal.endOfRoundScoringInfo").with("round", Arg.count(game.getRound())),
                            game);
                    ListPlayerInfoService.displayerScoringProgression(game, true, tableTalkChannel, "both");
                }
                SupportedLanguage lang = Lang.of(game);
                Button proceedToStrategyPhase =
                        Buttons.green("proceed_to_strategy", Msg.of("status.reveal.proceedToStrategy.button"), lang);
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Msg.of("status.reveal.revealedToSpeaker")
                                .with("speakerToken", Arg.emoji(MiscEmojis.SpeakerToken))
                                .with("speaker", Arg.player(speakerPlayer, PlayerForm.REPRESENTATION_NO_PING)),
                        lang,
                        game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getChannel(),
                        Msg.of("status.reveal.proceedToStrategy"),
                        lang,
                        game,
                        List.of(proceedToStrategyPhase));
            }
        }

        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("scoreAnObjective")
    public static void scoreAnObjective(ButtonInteractionEvent event, Player player, Game game) {
        SupportedLanguage lang = game.isFowMode() ? Lang.of(player) : Lang.of(event, game);
        List<Button> poButtons = StatusHelper.getScoreObjectiveButtons(game, player.factionButtonChecker());
        poButtons.add(Buttons.deleteButtons(lang));
        MessageChannel channel = event.getMessageChannel();
        if (game.isFowMode()) {
            channel = player.getPrivateChannel();
        }
        MessageHelper.sendMessageToChannelWithButtons(
                channel, Msg.of("status.scoring.useButtons"), lang, game, poButtons);
    }

    @ButtonHandler(Constants.SO_NO_SCORING)
    public static void soNoScoring(ButtonInteractionEvent event, Player player, Game game) {
        game.setStoredValue(player.getFaction() + "round" + game.getRound() + "SO", "None");
        FowScoringStatusService.refresh(game, player);
        MessageHelper.sendMessageToCorrectChannel(
                player,
                Msg.of("status.scoring.notScoringSecret")
                        .with("player", Arg.player(player, PlayerForm.REPRESENTATION)));
        String key2 = "queueToScoreSOs";
        String key3 = "potentialScoreSOBlockers";
        if (game.getStoredValue(key2).contains(player.getFaction() + "*")) {
            game.setStoredValue(key2, game.getStoredValue(key2).replace(player.getFaction() + "*", ""));
        }
        if (game.getStoredValue(key3).contains(player.getFaction() + "*")) {
            game.setStoredValue(key3, game.getStoredValue(key3).replace(player.getFaction() + "*", ""));
            String key3b = "potentialScorePOBlockers";
            if (!game.getStoredValue(key3b).contains(player.getFaction() + "*")) {
                Helper.resolvePOScoringQueue(game, event);
            }
        }
        if (!game.getStoredValue("newStatusScoringMode").isEmpty()) {
            editScoringPrompt(event, game);
        }
        ReactionService.addReaction(event, game, player);
    }

    @ButtonHandler(Constants.PO_NO_SCORING)
    public static void poNoScoring(ButtonInteractionEvent event, Player player, Game game) {
        // AFTER THE LAST PLAYER PASS COMMAND, FOR SCORING
        if (!game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("status.scoring.optedOutPublic")
                            .with("player", Arg.player(player, PlayerForm.REPRESENTATION)),
                    game);
        }
        game.setStoredValue(player.getFaction() + "round" + game.getRound() + "PO", "None");
        FowScoringStatusService.refresh(game, player);
        String reply = game.isFowMode()
                ? Texts.getBean().render(Msg.of("status.scoring.noPublicScored"), Lang.of(player), game)
                : null;
        ReactionService.addReaction(event, game, player, reply);
        String key2 = "queueToScorePOs";
        String key3 = "potentialScorePOBlockers";
        if (game.getStoredValue(key2).contains(player.getFaction() + "*")) {
            game.setStoredValue(key2, game.getStoredValue(key2).replace(player.getFaction() + "*", ""));
        }
        if (game.getStoredValue(key3).contains(player.getFaction() + "*")) {
            game.setStoredValue(key3, game.getStoredValue(key3).replace(player.getFaction() + "*", ""));
            String key3b = "potentialScoreSOBlockers";
            if (!game.getStoredValue(key3b).contains(player.getFaction() + "*")) {
                Helper.resolvePOScoringQueue(game, event);
            }
        }
        if (!game.getStoredValue("newStatusScoringMode").isEmpty()) {
            editScoringPrompt(event, game);
        }
    }

    private static void editScoringPrompt(ButtonInteractionEvent event, Game game) {
        event.getMessage()
                .editMessage(StatusHelper.scoringPromptWithSummary(game))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler(value = "get_so_score_buttons", save = false)
    public static void getSoScoreButtons(ButtonInteractionEvent event, Player player, Game game) {
        List<Button> soButtons = SecretObjectiveHelper.getUnscoredSecretObjectiveButtons(player);
        if (!soButtons.isEmpty()) {
            MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                    event,
                    Texts.getBean().render(Msg.of("status.scoring.chooseSecret"), Lang.of(event, game), game),
                    soButtons);
        } else {
            MessageHelper.sendEphemeralMessageToEventChannel(event, Msg.of("status.scoring.noSecretsToScore"), game);
        }
    }

    @ButtonHandler("preScoreObbie_")
    public static void preScoreObbie(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        ButtonHelper.deleteMessage(event);
        if (game.getPhaseOfGame().contains("action")) {
            String poOrSO = buttonID.split("_")[1];
            String num = buttonID.split("_")[2];
            game.setStoredValue(player.getFaction() + "Round" + game.getRound() + "PreScored" + poOrSO, num);
            SupportedLanguage lang = Lang.of(player);
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("status.preScore.queued"), lang, game);
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.gray("reverse" + buttonID, Msg.of("status.preScore.unqueue.button"), lang));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(), Msg.of("status.preScore.unqueue.prompt"), lang, game, buttons);
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("status.preScore.notActionPhase"), Lang.of(player), game);
        }
    }

    @ButtonHandler("reversepreScoreObbie_")
    public static void reversepreScoreObbie(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        ButtonHelper.deleteMessage(event);
        if (game.getPhaseOfGame().contains("action")) {
            String poOrSO = buttonID.split("_")[1];
            game.setStoredValue(player.getFaction() + "Round" + game.getRound() + "PreScored" + poOrSO, "");
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("status.preScore.unqueued"), Lang.of(player), game);
            StatusHelper.offerPreScoringButtons(game, player);
        }
    }

    @ButtonHandler(value = "refreshStatusSummary", save = false)
    public static void refreshStatusSummary(ButtonInteractionEvent event, Game game) {
        editScoringPrompt(event, game);
    }

    @ButtonHandler("turnOffForcedScoring")
    public static void turnOffForcedScoring(ButtonInteractionEvent event, Game game) {
        Optional<Player> queuedWinner = Helper.firstQueuedPlayerWhoWouldWin(game);
        if (queuedWinner.isEmpty()) {
            turnOffForcedScoringAndResolveQueue(event, game);
            return;
        }
        SupportedLanguage lang = Lang.of(event, game);
        Arg.Value winner = game.isFowMode()
                ? Arg.raw(Texts.getBean().render(Msg.of(Arg.FOG_SOMEONE), lang, game))
                : Arg.player(queuedWinner.get(), PlayerForm.REPRESENTATION_NO_PING);
        List<Button> buttons = List.of(
                Buttons.red("confirmTurnOffForcedScoring", Msg.of("status.forcedOrder.confirm.button"), lang),
                Buttons.cancel(lang));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("status.forcedOrder.confirm").with("winner", winner),
                lang,
                game,
                buttons);
    }

    @ButtonHandler("confirmTurnOffForcedScoring")
    public static void turnOffForcedScoringConfirmed(ButtonInteractionEvent event, Game game) {
        turnOffForcedScoringAndResolveQueue(event, game);
    }

    private static void turnOffForcedScoringAndResolveQueue(ButtonInteractionEvent event, Game game) {
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("status.forcedOrder.turnedOff").with("ping", Arg.raw(game.getPing())),
                Lang.of(event, game),
                game);
        game.setStoredValue("forcedScoringOrder", "");
        game.setStoredValue("potentialScorePOBlockers", "");
        game.setStoredValue("potentialScoreSOBlockers", "");
        Helper.resolvePOScoringQueue(game, event);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("forceACertainScoringOrder")
    public static void forceACertainScoringOrder(ButtonInteractionEvent event, Game game) {
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("status.forcedOrder.turnedOn").with("ping", Arg.raw(game.getPing())),
                Lang.of(event, game),
                game);
        game.setStoredValue("forcedScoringOrder", "true");
        ButtonHelper.deleteMessage(event);
    }
}
