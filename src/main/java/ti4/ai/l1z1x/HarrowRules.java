package ti4.ai.l1z1x;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.AiExperiments;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.eval.BoardView;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.ai.secrets.ActionSecretRules;
import ti4.ai.tactical.BombardmentRules;
import ti4.ai.tactical.CombatRules;
import ti4.ai.tactical.TacticalRules;
import ti4.discord.interactions.buttons.ids.AutoAssignGroundHitsButtonIds;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.service.combat.BombardmentService;

@UtilityClass
public class HarrowRules {

    public static final String ABILITY = "harrow";
    private static final String ROLL = "combatRoll_%s_space_bombardment";
    private static final String CONFIRM = "bombardConfirm_" + ROLL;
    private static final String DONE_ASSIGNING = ROLL + "_deleteTheseButtons";
    private static final String ROUND_ROLL = "combatRoll_%s_%s";
    private static final String KEY = "harrow|";
    private static final String FIGHT_KEY = "harrowFight|";
    private static final String ROLLED = "rolled";
    private static final String CONFIRMING = "confirming|";
    private static final long CONFIRM_WAIT_MILLIS = 30_000L;

    public static Optional<AiDecision> next(AiTurnContext context) {
        Optional<Tile> tile = activeSystem(context);
        if (tile.isEmpty()) return Optional.empty();
        for (Planet planet : tile.get().getPlanetUnitHolders()) {
            Optional<AiDecision> decision = harrow(context, tile.get(), planet);
            if (decision.isPresent()) return decision;
        }
        return Optional.empty();
    }

    public static boolean keepsGroundCombatManual(AiTurnContext context, String planetName) {
        Optional<Tile> tile = activeSystem(context);
        if (tile.isEmpty() || !(tile.get().getUnitHolders().get(planetName) instanceof Planet planet)) return false;
        return defender(context.game(), context.seat(), planet).isPresent()
                && canHarrow(context.game(), context.seat(), tile.get(), planet);
    }

    private static Optional<Tile> activeSystem(AiTurnContext context) {
        Player seat = context.seat();
        Game game = context.game();
        if (!seat.hasAbility(ABILITY) || !AiExperiments.auditFixes(seat) || game.getActivePlayer() != seat) {
            return Optional.empty();
        }
        if (StringUtils.isBlank(game.getActiveSystem())) return Optional.empty();
        return Optional.ofNullable(game.getTileByPosition(game.getActiveSystem()));
    }

    private static Optional<AiDecision> harrow(AiTurnContext context, Tile tile, Planet planet) {
        Game game = context.game();
        Player seat = context.seat();
        Optional<Player> defender = defender(game, seat, planet);
        if (defender.isEmpty()) return Optional.empty();
        String position = tile.getPosition();
        int round = CombatRules.tracker(game, seat.getFaction(), position, planet.getName());
        if (round < 1) return Optional.empty();
        String combat = TacticalRules.actionKey(context) + "|" + position + "|" + planet.getName();
        if (BoardView.groundForces(planet, seat) > 0) {
            context.memory().put(FIGHT_KEY + combat, String.valueOf(round));
        } else if (!context.memory().has(FIGHT_KEY + combat)) {
            return Optional.empty();
        }
        String key = KEY + combat + "|" + round;
        Optional<String> state = context.memory().get(key);
        if (state.isPresent()) return followUp(context, position, key, state.get());
        if (CombatRules.tracker(game, defender.get().getFaction(), position, planet.getName()) != round) {
            return Optional.empty();
        }
        List<AiPrompt> turn = thisTurn(context);
        if (hitsPending(turn, planet.getName()) || !canHarrow(game, seat, tile, planet)) return Optional.empty();
        Optional<Match> roll = rollButton(turn, position, planet.getName());
        if (roll.isEmpty()) return Optional.empty();
        boolean confirming = roll.get().button().handlerId().startsWith("bombardConfirm_");
        context.memory().put(key, confirming ? CONFIRMING + context.now() : ROLLED);
        ActionSecretRules.watchHarrow(context, position, planet.getName(), defender.get());
        return Optional.of(
                roll.get().press("use Harrow on " + planet.getName() + " after ground combat round " + round));
    }

    private static Optional<AiDecision> followUp(AiTurnContext context, String position, String key, String state) {
        if (!state.startsWith(CONFIRMING)) return Optional.empty();
        Optional<Match> done = Prompts.first(
                visible(context),
                button -> button.isUnowned() && button.handlerId().equals(DONE_ASSIGNING.formatted(position)));
        if (done.isPresent()) {
            context.memory().put(key, ROLLED);
            return Optional.of(done.get().press("roll the Harrow bombardment"));
        }
        long waitUntil = Long.parseLong(StringUtils.removeStart(state, CONFIRMING)) + CONFIRM_WAIT_MILLIS;
        if (context.now() < waitUntil) {
            return Optional.of(new AiDecision.Wait(waitUntil, "the Harrow bombardment assignment"));
        }
        context.memory().put(key, ROLLED);
        return Optional.empty();
    }

    private static boolean canHarrow(Game game, Player seat, Tile tile, Planet planet) {
        if (tile.isScar(game)) return false;
        Map<UnitType, Integer> units = bombardingUnits(tile, seat, planet);
        if (BombardmentRules.dice(seat, units) == 0) return false;
        if (!planet.getName().equals(engineTarget(game, seat, tile))) return false;
        return !BombardmentRules.shielded(game, seat, planet, units);
    }

    static Map<UnitType, Integer> bombardingUnits(Tile tile, Player seat, Planet fought) {
        Map<UnitType, Integer> units = new EnumMap<>(UnitType.class);
        units.putAll(BoardView.ships(BoardView.space(tile), seat));
        for (Planet other : tile.getPlanetUnitHolders()) {
            if (other == fought) continue;
            units.merge(UnitType.Mech, BoardView.count(other, seat, UnitType.Mech), Integer::sum);
        }
        return units;
    }

    private static String engineTarget(Game game, Player seat, Tile tile) {
        String target = "";
        for (String name : BombardmentService.getBombardablePlanets(seat, game, tile)) {
            target = name;
            if (!(tile.getUnitHolders().get(name) instanceof Planet planet)) continue;
            boolean defended = game.getRealPlayers().stream()
                    .anyMatch(other -> other != seat && BoardView.groundForces(planet, other) > 0);
            if (defended) return target;
        }
        return target;
    }

    private static Optional<Player> defender(Game game, Player seat, Planet planet) {
        return game.getRealPlayersNNeutral().stream()
                .filter(other -> other != seat && BoardView.groundForces(planet, other) > 0)
                .findFirst();
    }

    private static boolean hitsPending(List<AiPrompt> prompts, String planet) {
        String prefix = AutoAssignGroundHitsButtonIds.PREFIX + planet + "_";
        return prompts.stream()
                .flatMap(prompt -> prompt.enabledButtons().stream())
                .anyMatch(button -> button.handlerId().startsWith(prefix));
    }

    private static Optional<Match> rollButton(List<AiPrompt> turn, String position, String planet) {
        Predicate<PromptButton> bombard = button -> button.isUnowned()
                && (button.handlerId().equals(ROLL.formatted(position))
                        || button.handlerId().equals(CONFIRM.formatted(position)));
        String roundRoll = ROUND_ROLL.formatted(position, planet);
        List<AiPrompt> combatFirst = Stream.concat(
                        turn.stream()
                                .filter(prompt ->
                                        prompt.enabledHandler(roundRoll).isPresent()),
                        turn.stream())
                .distinct()
                .toList();
        return Prompts.first(combatFirst, bombard);
    }

    private static List<AiPrompt> thisTurn(AiTurnContext context) {
        return Prompts.thisTurn(context).stream()
                .filter(prompt -> !prompt.isHidden())
                .toList();
    }

    private static List<AiPrompt> visible(AiTurnContext context) {
        return Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> !prompt.isHidden())
                .toList();
    }
}
