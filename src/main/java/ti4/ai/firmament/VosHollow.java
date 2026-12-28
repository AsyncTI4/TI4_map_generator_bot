package ti4.ai.firmament;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.CombatLosses;
import ti4.ai.component.Common;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class VosHollow {

    static final double MIN_DESTROYED = 1.5;
    private static final String AGENT = "obsidianagent";
    private static final String DEMAND_KEY = "vosHollowDemand";
    private static final String OPENED_KEY = "vosHollowOpened|";
    private static final String DESTROYED_KEY = "vosHollowDestroyed|";
    private static final String FIELD = ";";
    private static final String DONE = "deleteButtons";

    private record Demand(String opponent, String position, UnitType type, String turn) {

        static Optional<Demand> of(AiTurnContext context) {
            String[] parts = StringUtils.split(context.game().getStoredValue(DEMAND_KEY), FIELD);
            if (parts == null || parts.length != 4 || !parts[3].equals(currentTurn(context))) return Optional.empty();
            return Optional.of(new Demand(parts[0], parts[1], UnitType.valueOf(parts[2]), parts[3]));
        }

        String encode() {
            return String.join(FIELD, opponent, position, type.name(), turn);
        }
    }

    private record Victim(Player owner, UnitType type, double worth) {}

    static List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("answer a destroyed ship with Vos Hollow", "getAgentSelection_obsidianagent")
                        .when(Common.leader(AGENT))
                        .scoredBy((context, argument) -> bestVictim(context).isPresent() ? 1 : 0),
                ButtonChoice.of("have the opponent destroy the same ship", "exhaustAgent_obsidianagent")
                        .when(Common.leader(AGENT))
                        .scoredBy((context, argument) -> Common.onSelf(context, StringUtils.removeStart(argument, "_")))
                        .then((context, argument) -> demand(context)));
    }

    private static Optional<Victim> bestVictim(AiTurnContext context) {
        Optional<Tile> active = CombatLosses.activeSystem(context);
        if (active.isEmpty()) return Optional.empty();
        return CombatLosses.units(context).keySet().stream()
                .filter(BoardView.MOVING_SHIPS::contains)
                .flatMap(type -> context.game().getRealPlayers().stream()
                        .filter(other -> other != context.seat())
                        .filter(other -> BoardView.count(BoardView.space(active.get()), other, type) > 0)
                        .map(other -> new Victim(other, type, Worth.unit(other, type))))
                .filter(victim -> victim.worth() >= MIN_DESTROYED)
                .max(Comparator.comparingDouble(Victim::worth));
    }

    private static void demand(AiTurnContext context) {
        bestVictim(context)
                .ifPresent(victim -> context.game()
                        .setStoredValue(
                                DEMAND_KEY,
                                new Demand(
                                                victim.owner().getFaction(),
                                                context.game().getActiveSystem(),
                                                victim.type(),
                                                currentTurn(context))
                                        .encode()));
    }

    public static Optional<AiDecision> obey(AiTurnContext context) {
        Optional<Demand> demand =
                Demand.of(context).filter(due -> due.opponent().equals(context.faction()));
        if (demand.isEmpty()) return Optional.empty();
        Demand due = demand.get();
        String opened = OPENED_KEY + due.encode();
        String destroyed = DESTROYED_KEY + due.encode();
        if (!context.memory().has(opened)) return open(context, due, opened);
        long since = Long.parseLong(context.memory().get(opened).orElseThrow());
        for (AiPrompt prompt : Prompts.thisTurn(context)) {
            if (prompt.createdAtMillis() < since) continue;
            Optional<PromptButton> ship = prompt.firstEnabled(button -> destroysOne(context, due, button));
            if (ship.isEmpty() && !context.memory().has(destroyed)) continue;
            if (!context.memory().has(destroyed)) {
                context.memory().put(destroyed, prompt.messageId());
                return Optional.of(AiDecision.press(prompt, ship.get(), "destroy the ship Vos Hollow demands"));
            }
            if (!context.memory()
                    .get(destroyed)
                    .filter(prompt.messageId()::equals)
                    .isPresent()) continue;
            context.game().removeStoredValue(DEMAND_KEY);
            return prompt.firstEnabled(button -> button.isUnowned() && DONE.equals(button.handlerId()))
                    .map(done -> AiDecision.press(prompt, done, "finish destroying the demanded ship"));
        }
        return Optional.empty();
    }

    private static Optional<AiDecision> open(AiTurnContext context, Demand due, String opened) {
        String assign = "getDamageButtons_" + due.position() + "_spacecombat";
        Optional<Match> open = Prompts.unowned(Prompts.thisTurn(context), assign::equals);
        open.ifPresent(ignored -> context.memory().put(opened, String.valueOf(context.now())));
        return open.map(match -> match.press("destroy the ship Vos Hollow demands"));
    }

    private static boolean destroysOne(AiTurnContext context, Demand due, PromptButton button) {
        if (!button.isOwnedBy(context.faction())) return false;
        String[] parts = button.handlerId().split("_");
        return parts.length >= 4
                && "assignHits".equals(parts[0])
                && due.position().equals(parts[1])
                && "1".equals(parts[2])
                && Optional.ofNullable(context.seat().getUnitFromAsyncID(parts[3]))
                        .filter(unit -> unit.getUnitType() == due.type())
                        .isPresent();
    }

    private static String currentTurn(AiTurnContext context) {
        Player active = context.game().getActivePlayer();
        return context.game().getRound() + "-" + (active == null ? "" : active.getFaction()) + "-"
                + context.game().getActiveSystem();
    }
}
