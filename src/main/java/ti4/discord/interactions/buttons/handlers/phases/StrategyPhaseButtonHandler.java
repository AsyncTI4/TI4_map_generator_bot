package ti4.discord.interactions.buttons.handlers.phases;

import java.util.Map;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.RelitigateLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorAbilitiesHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.omega_phase.PriorityTrackHelper;
import ti4.helpers.thirtyk.ThirtyKSecretHooks;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.game.StartPhaseService;
import ti4.service.player.RefreshCardsService;

@UtilityClass
class StrategyPhaseButtonHandler {

    @ButtonHandler("startStrategyPhase")
    public static void startStrategyPhase(ButtonInteractionEvent event, Game game) {
        if (game.hasAnyPriorityTrackMode()
                && PriorityTrackHelper.getPriorityTrack(game).stream().anyMatch(Objects::isNull)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("status.phaseControl.priority"), Lang.of(game), game));
            PriorityTrackHelper.PrintPriorityTrack(game);
            return;
        }
        StartPhaseService.startPhase(event, game, "strategy");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("proceed_to_strategy")
    public static void proceedToStrategy(ButtonInteractionEvent event, Game game) {
        RelitigateLLButtonHandler.clearExtraAgenda(game);
        String readiedCardsString = Texts.getBean().render(Msg.of("status.phaseControl.planets"), Lang.of(game), game);
        if (game.isOmegaPhaseMode()) {
            readiedCardsString = Texts.getBean().render(Msg.of("status.phaseControl.cards"), Lang.of(game), game);
        }
        if (game.hasAnyPriorityTrackMode()) {
            if (PriorityTrackHelper.getPriorityTrack(game).stream().anyMatch(Objects::isNull)) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean().render(Msg.of("status.phaseControl.priority"), Lang.of(game), game));
                PriorityTrackHelper.PrintPriorityTrack(game);
                return;
            }
        }
        ThirtyKSecretHooks.onAgendaPhaseEnd(game);
        Map<String, Player> players = game.getPlayers();
        if (game.getStoredValue("agendaChecksNBalancesAgainst").isEmpty()) {
            if (!game.isTwilightsFallMode()) {
                for (Player player_ : players.values()) {
                    RefreshCardsService.refreshPlayerCards(game, player_, false);
                }
                MessageHelper.sendMessageToChannel(event.getChannel(), readiedCardsString);
            }
        } else {
            MessageHelper.sendMessageToChannel(event.getChannel(), Msg.of("status.phaseControl.against"), game);
        }
        VeylorAbilitiesHandler.offerTightSchedulingCleanup(game);
        StartPhaseService.startStrategyPhase(event, game);
        ButtonHelper.deleteMessage(event);
    }
}
