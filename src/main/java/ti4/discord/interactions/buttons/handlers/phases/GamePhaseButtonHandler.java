package ti4.discord.interactions.buttons.handlers.phases;

import java.util.List;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumBreakthroughHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperTwilightsFall;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.Helper;
import ti4.helpers.PlayerPreferenceHelper;
import ti4.helpers.omega_phase.PriorityTrackHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.StatusCleanupService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.button.ReactionService;
import ti4.service.game.StartPhaseService;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.objectives.RevealPublicObjectiveService;
import ti4.service.objectives.SecretsOnlyService;
import ti4.service.turn.PassService;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;

@UtilityClass
class GamePhaseButtonHandler {

    @ButtonHandler("componentAction")
    public static void componentAction(ButtonInteractionEvent event, Player player, Game game) {
        String message = Texts.getBean().render(Msg.of("status.phaseControl.action"), Lang.of(game), game);
        if (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            message += Texts.getBean().render(Msg.of("status.phaseControl.censure"), Lang.of(game), game);
        }
        List<Button> systemButtons = ComponentActionHelper.getAllPossibleCompButtons(game, player, event);
        MessageHelper.sendMessageToEventChannelWithEphemeralButtons(event, message, systemButtons);
    }

    @ButtonHandler("finishComponentAction_")
    public static void finishComponentAction(ButtonInteractionEvent event, Player player, Game game) {
        List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(
                player, game, true, event, TurnMessages.promptLanguage(event.getMessageChannel(), player));
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(), event.getMessage().getContentRaw());
        TurnMessages.sendEndTurnPrompt(
                event.getMessageChannel(), player, TurnMessages.endTurnPromptAnotherAction(), systemButtons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("passForRound")
    public static void passForRound(ButtonInteractionEvent event, Player player, Game game) {
        PassService.passPlayerForRound(event, game, player, false);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("endOfTurnAbilities")
    public static void endOfTurnAbilities(ButtonInteractionEvent event, Player player, Game game) {
        List<Button> buttons = ButtonHelper.getEndOfTurnAbilities(player, game);
        ButtonHelper.deleteMessage(event);
        if (!buttons.isEmpty()) {
            SupportedLanguage lang = Lang.forCorrectChannel(player);
            buttons.addFirst(
                    Buttons.red(player.factionButtonChecker() + "turnEnd", TurnMessages.endTurnButton(0), lang));
            MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                    event.getMessageChannel(), TurnMessages.endOfTurnAbilitiesPrompt(), lang, game, buttons);
        } else {
            TurnEndButtonHandler.turnEnd(event, game, player);
        }
    }

    @ButtonHandler("passingAbilities")
    private static void passingAbilities(ButtonInteractionEvent event, Player player, Game game) {
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        List<Button> buttons = ButtonHelper.getPassingAbilities(player, game);
        buttons.addFirst(Buttons.red(player.factionButtonChecker() + "passForRound", TurnMessages.passButton(0), lang));
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                event.getMessageChannel(), TurnMessages.passingAbilitiesPrompt(), lang, game, buttons);
    }

    @ButtonHandler("run_status_cleanup")
    public static void runStatusCleanup(ButtonInteractionEvent event, Game game, Player player) {
        StatusCleanupService.runStatusCleanup(game);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        ReactionService.addReaction(
                event,
                game,
                player,
                false,
                true,
                Texts.getBean().render(Msg.of("status.phaseControl.cleanup"), Lang.of(game), game) + " ",
                Texts.getBean().render(Msg.of("status.phaseControl.cleaned"), Lang.of(game), game));
    }

    @ButtonHandler("startOfGameObjReveal")
    public static void startOfGameObjReveal(ButtonInteractionEvent event, Game game) {
        if (game.isSecretsOnlyMode() && SecretsOnlyService.anyPlayerHasPendingOffer(game)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("status.phaseControl.starting"), Lang.of(game), game));
            return;
        }
        for (Player p : game.getRealPlayers()) {
            if (p.getSecrets().size() > 1
                    && !game.isExtraSecretMode()
                    && !game.isSecretsOnlyMode()
                    && (!game.isErwansGambitMode() || !"mentak".equalsIgnoreCase(p.getFaction()))) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean().render(Msg.of("status.phaseControl.discarded"), Lang.of(game), game) + " ");
                return;
            }
        }

        Player speaker = null;
        if (game.getPlayer(game.getSpeakerUserID()) != null) {
            speaker = game.getPlayers().get(game.getSpeakerUserID());
        }
        if (speaker == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("status.phaseControl.speaker"), Lang.of(game), game));
            ButtonHelper.offerSpeakerButtons(game);
            return;
        }
        if (game.hasAnyPriorityTrackMode()
                && PriorityTrackHelper.getPriorityTrack(game).stream().anyMatch(Objects::isNull)) {
            PriorityTrackHelper.CreateDefaultPriorityTrack(game);
            if (PriorityTrackHelper.getPriorityTrack(game).stream().anyMatch(Objects::isNull)) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean().render(Msg.of("status.phaseControl.failed"), Lang.of(game), game));
                PriorityTrackHelper.PrintPriorityTrack(game);
                return;
            }
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("status.phaseControl.filled"), Lang.of(game), game));
            PriorityTrackHelper.PrintPriorityTrack(game);
        }
        if (!game.getStoredValue("revealedFlop" + game.getRound()).isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(),
                    Texts.getBean().render(Msg.of("status.phaseControl.revealed"), Lang.of(game), game));
            return;
        } else {
            game.setStoredValue("revealedFlop" + game.getRound(), "Yes");
        }

        if (game.isSecretsOnlyMode()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean().render(Msg.of("status.phaseControl.secret"), Lang.of(game), game));
        } else if (game.isCivilizedSocietyMode()) {
            RevealPublicObjectiveService.revealAllObjectives(game);
        } else {
            RevealPublicObjectiveService.revealTwoStage1(game);
        }

        if (game.isTwilightsFallMode()
                && !game.getStoredValue("needsInauguralSplice").isEmpty()) {
            game.removeStoredValue("needsInauguralSplice");
            ButtonHelperTwilightsFall.startInauguralSplice(game);
        } else {
            startOfGameStrategyPhase(event, game);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("startOfGameStrategyPhase")
    public static void startOfGameStrategyPhase(ButtonInteractionEvent event, Game game) {
        StartPhaseService.startStrategyPhase(event, game);
        PlayerPreferenceHelper.offerSetAutoPassOnSaboButtons(game, null);
        ButtonHelper.deleteMessage(event);
        // Reduce file size by clearing draft info
        game.clearAllDraftInfo();
    }

    @ButtonHandler("setOrder")
    public static void setOrder(ButtonInteractionEvent event, Game game) {
        Helper.setOrder(game);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("temporaryPingDisable")
    public static void temporaryPingDisable(ButtonInteractionEvent event, Game game) {
        game.setTemporaryPingDisable(true);
        MessageHelper.sendMessageToChannel(
                event.getChannel(), Texts.getBean().render(Msg.of("status.phaseControl.pings"), Lang.of(game), game));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("non_sc_draw_so")
    public static void nonSCDrawSO(ButtonInteractionEvent event, Player player, Game game) {
        String message = Texts.getBean().render(Msg.of("status.phaseControl.draw"), Lang.of(game), game);
        game.drawSecretObjective(player.getUserID());
        if (player.hasAbility("plausible_deniability")) {
            game.drawSecretObjective(player.getUserID());
            message += " " + Texts.getBean().render(Msg.of("status.phaseControl.second"), Lang.of(game), game);
        }
        if (player.hasAbility("multitasking")) {
            LunariumAbilityHandler.offerFactionSheetCCButtons(game, player);
        }
        if (player.hasUnlockedBreakthrough("lunariumbt")) {
            LunariumBreakthroughHandler.offerDarkSideExploitationButtons(game, player);
        }
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player, event);
        ReactionService.addReaction(event, game, player, message);
    }

    @ButtonHandler("genericReact")
    public static void genericReact(ButtonInteractionEvent event, Game game, Player player) {
        String message = game.isFowMode()
                ? Texts.getBean().render(Msg.of("status.phaseControl.pass"), Lang.of(game), game)
                : null;
        ReactionService.addReaction(event, game, player, message);
    }
}
