package ti4.ai.agenda;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.actioncards.AgendaCardRules;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.component.FreeTokens;
import ti4.ai.component.KitLeaders;
import ti4.ai.component.Worth;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.ai.turn.ComponentChoice;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;

@UtilityClass
public class OdlynnMyrrRules {

    static final String HERO = "keleresheroodlynn";
    static final String RIDER = "Keleres Xxcha Hero";
    private static final String QUEUE = "queueAfter_leader_" + RIDER;
    private static final String OPEN_AFTERS = "queueAnAfter";
    private static final String LOCK = "lockAftersIn";
    private static final String OUTCOME = "rider_";
    private static final String PLANET_OWNER = "planetRider_";
    private static final String WAITING_PHASE = "agendawaiting";
    private static final String GAIN = "increase_";
    private static final String PAID_KEY = "odlynnMyrrPaid";
    private static final double PER_PLAYER = 1 + Worth.TOKEN;

    public static Optional<AiDecision> next(AiTurnContext context) {
        Game game = context.game();
        Player seat = context.seat();
        if (!game.getPhaseOfGame().toLowerCase().startsWith("agenda")) return Optional.empty();
        AgendaClock.seenAt(context);
        Optional<String> predicted = prediction(game, seat);
        if (predicted.isPresent()) {
            expectTokens(context, predicted.get());
            return Optional.empty();
        }
        return predict(context).or(() -> queue(context));
    }

    private static Optional<AiDecision> queue(AiTurnContext context) {
        Game game = context.game();
        Player seat = context.seat();
        if (!seat.hasLeaderUnlocked(HERO)
                || !KitLeaders.on(seat)
                || !WAITING_PHASE.equalsIgnoreCase(game.getPhaseOfGame())) {
            return Optional.empty();
        }
        if (AgendaQueue.queuedAfter(game, seat)
                .filter(queued -> queued.endsWith(RIDER))
                .isPresent()) {
            return pressHidden(context, LOCK, "keep Odlynn Myrr queued");
        }
        if (AgendaQueue.holdsQueuedAfter(game, seat) || AgendaQueue.passedOnAfters(game, seat)) {
            return Optional.empty();
        }
        return pressHidden(context, QUEUE, "play Odlynn Myrr on this agenda")
                .or(() -> pressHidden(context, OPEN_AFTERS, "look at its after options to play Odlynn Myrr"))
                .filter(ignored -> expectedGain(game, seat) >= ComponentChoice.HERO_KEEP);
    }

    static double expectedGain(Game game, Player seat) {
        long others = game.getRealPlayers().stream()
                .filter(other -> other != seat && AgendaHelper.getVoteTotal(other, game)[0] > 0)
                .count();
        return others * PER_PLAYER * (1 - leastLikelyVote(AgendaForecast.of(game, seat)));
    }

    private static double leastLikelyVote(AgendaForecast forecast) {
        return forecast.outcomes().stream()
                .mapToDouble(forecast::votedChance)
                .min()
                .orElse(0);
    }

    private static Optional<AiDecision> predict(AiTurnContext context) {
        Game game = context.game();
        for (AiPrompt prompt : Prompts.newestFirst(context.prompts())) {
            if (!AgendaClock.isInThisAgenda(context, prompt)) continue;
            List<PromptButton> options = prompt.enabledButtons().stream()
                    .filter(button -> button.isOwnedBy(context.faction())
                            && button.handlerId().endsWith("_" + RIDER))
                    .filter(button -> button.handlerId().startsWith(OUTCOME)
                            || button.handlerId().startsWith(PLANET_OWNER))
                    .filter(button -> !context.alreadyPressed(prompt, button))
                    .toList();
            if (options.isEmpty()) continue;
            AgendaForecast forecast = AgendaForecast.of(game, context.seat());
            Optional<PromptButton> choice =
                    options.stream().min(Comparator.comparingDouble(button -> votedChance(game, forecast, button)));
            if (choice.isPresent()) {
                return Optional.of(
                        AiDecision.press(prompt, choice.get(), "predict the outcome the fewest players will vote for"));
            }
        }
        return Optional.empty();
    }

    static double votedChance(Game game, AgendaForecast forecast, PromptButton button) {
        String id = StringUtils.removeEnd(button.handlerId(), "_" + RIDER);
        if (id.startsWith(PLANET_OWNER)) {
            Player owner = game.getPlayerFromColorOrFaction(StringUtils.removeStart(id, PLANET_OWNER));
            return owner == null
                    ? 1
                    : owner.getPlanets().stream()
                            .mapToDouble(forecast::votedChance)
                            .min()
                            .orElse(1);
        }
        return forecast.votedChance(StringUtils.substringAfter(id, ";"));
    }

    private static Optional<String> prediction(Game game, Player seat) {
        if (!AgendaCardRules.hasPlacedRider(game, seat, RIDER)) return Optional.empty();
        String vote = seat.getFaction() + "_" + RIDER;
        return game.getCurrentAgendaVotes().entrySet().stream()
                .filter(votes -> List.of(votes.getValue().split(";")).contains(vote))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    private static void expectTokens(AiTurnContext context, String predicted) {
        if (context.memory().has(PAID_KEY)) return;
        Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> !prompt.isHidden() && prompt.hasHandlerPrefix(GAIN))
                .filter(prompt -> AgendaClock.isInThisAgenda(context, prompt))
                .findFirst()
                .ifPresent(prompt -> {
                    context.memory().put(PAID_KEY, predicted);
                    FreeTokens.expectSince(context, prompt.createdAtMillis(), payout(context.game(), predicted));
                });
    }

    static int payout(Game game, String predicted) {
        Set<Player> paying = new HashSet<>(AgendaHelper.getLosingVoters(predicted, game));
        List<Player> agreeing = AgendaHelper.getWinningVoters(predicted, game);
        game.getRealPlayers().stream()
                .filter(player -> !agreeing.contains(player) && AgendaHelper.getVoteTotal(player, game)[0] > 0)
                .forEach(paying::add);
        return paying.size();
    }

    private static Optional<AiDecision> pressHidden(AiTurnContext context, String handler, String reason) {
        for (AiPrompt prompt : Prompts.newestFirst(context.prompts())) {
            if (!prompt.isHidden()) continue;
            Optional<PromptButton> button = prompt.enabledHandler(handler);
            if (button.isPresent() && !context.alreadyPressed(prompt, button.get())) {
                return Optional.of(AiDecision.press(prompt, button.get(), reason));
            }
        }
        return Optional.empty();
    }
}
