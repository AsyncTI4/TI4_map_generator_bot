package ti4.ai.tactical;

import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.component.KitLeaders;
import ti4.ai.eval.MoveEnablers;
import ti4.ai.eval.MoveEnablers.Enabler;
import ti4.ai.eval.MovementCard;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.leader.agent.modules.GhostAgent;

@UtilityClass
public class MovementAgentRules {

    private static final String EXHAUST = "exhaustAgent_";

    public static Optional<AiDecision> next(AiTurnContext context) {
        Game game = context.game();
        if (!context.isActivePlayer()
                || !KitLeaders.on(context.seat())
                || !"action".equalsIgnoreCase(game.getPhaseOfGame())
                || game.getActiveSystem().isBlank()
                || !TacticalRules.activatedThisTurn(context)
                || TacticalRules.movementConcluded(context)) {
            return Optional.empty();
        }
        Optional<TacticalPlan> plan = TacticalRules.rememberedPlan(context)
                .filter(remembered -> remembered.target().equals(game.getActiveSystem()));
        if (plan.isEmpty()) return Optional.empty();
        return extendMovement(context, plan.get()).or(() -> silenceCannons(context, plan.get()));
    }

    private static Optional<AiDecision> extendMovement(AiTurnContext context, TacticalPlan plan) {
        Game game = context.game();
        Player seat = context.seat();
        Optional<MovementCard> needed = TacticalPlanner.nextMovementCard(game, seat, plan)
                .filter(card -> card.agent().isPresent());
        if (needed.isEmpty()) return Optional.empty();
        Optional<Match> exhaust = exhaustButton(context, needed.get().agent().orElseThrow());
        exhaust.ifPresent(ignored -> markExtended(game, seat, needed.get()));
        return exhaust.map(match -> match.press("exhaust its agent so the planned ships reach the system"));
    }

    private static void markExtended(Game game, Player seat, MovementCard agent) {
        if (agent == MovementCard.TAIVRA) {
            MoveEnablers.markAgent(game, seat, Enabler.TAIVRA);
            game.setStoredValue(GhostAgent.ACTIVE_KEY, game.getActiveSystem());
        } else {
            MoveEnablers.markAgent(game, seat, Enabler.MENDOSA);
        }
    }

    private static Optional<AiDecision> silenceCannons(AiTurnContext context, TacticalPlan plan) {
        if (!MyruVos.isWanted(context, plan)) return Optional.empty();
        Optional<Match> exhaust = exhaustButton(context, MyruVos.AGENT);
        exhaust.ifPresent(ignored -> MyruVos.protect(context.game(), context.seat()));
        return exhaust.map(match -> match.press("exhaust Myru Vos so space cannons cannot fire at its ships"));
    }

    private static Optional<Match> exhaustButton(AiTurnContext context, String agent) {
        return Prompts.owned(Prompts.thisTurn(context), context.faction(), id -> id.startsWith(EXHAUST + agent))
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
    }
}
