package ti4.ai.nomad;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.CombatLosses;
import ti4.ai.component.Common;
import ti4.ai.component.HitCost;
import ti4.ai.eval.BoardView;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.ai.tactical.CombatRules;
import ti4.ai.tactical.VoidedRound;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;

@UtilityClass
class TheThundarian {

    static final double MIN_SWING = 1.5;
    private static final String AGENT = "nomadagentthundarian";
    private static final String FLEET_KEY = "thundarianFleet|";

    static ButtonChoice choice() {
        return ButtonChoice.of("void the round with The Thundarian", "exhaustAgent_nomadagentthundarian")
                .when(Common.leader(AGENT))
                .scoredBy((context, argument) -> worthVoiding(context) ? 1 : 0)
                .then((context, argument) -> CombatLosses.activeSystem(context)
                        .ifPresent(tile -> VoidedRound.declare(context.game(), tile.getPosition(), context.now())));
    }

    private static boolean worthVoiding(AiTurnContext context) {
        Optional<Tile> active = CombatLosses.activeSystem(context);
        Optional<Player> opponent = active.flatMap(tile -> onlyOpponent(context, tile));
        if (opponent.isEmpty()) return false;
        Tile tile = active.get();
        int ownRound = round(context.game(), context.seat(), tile);
        int theirRound = round(context.game(), opponent.get(), tile);
        String fleet = fleet(opponent.get(), tile);
        String key = FLEET_KEY + context.turnKey() + "|" + tile.getPosition() + "|";
        if (!context.memory().has(key + Math.min(ownRound, theirRound))) {
            context.memory().put(key + Math.min(ownRound, theirRound), fleet);
        }
        boolean untouched =
                context.memory().get(key + (ownRound - 1)).filter(fleet::equals).isPresent();
        return ownRound > 0 && ownRound == theirRound && untouched && swing(context, tile, opponent.get()) >= MIN_SWING;
    }

    private static double swing(AiTurnContext context, Tile tile, Player opponent) {
        int taken = pendingHits(context, tile, context.seat());
        if (taken == 0) return 0;
        return HitCost.ofAll(context.seat(), BoardView.space(tile), taken)
                - HitCost.ofAll(opponent, BoardView.space(tile), pendingHits(context, tile, opponent));
    }

    private static int pendingHits(AiTurnContext context, Tile tile, Player victim) {
        String hits = VoidedRound.HITS_PREFIX + tile.getPosition() + "_";
        for (AiPrompt prompt : Prompts.thisTurn(context)) {
            Optional<PromptButton> assign = prompt.firstEnabled(button ->
                    button.isOwnedBy(victim.getFaction()) && button.handlerId().startsWith(hits));
            String count = assign.map(button -> StringUtils.removeStart(button.handlerId(), hits))
                    .orElse("");
            if (StringUtils.isNumeric(count)) return Integer.parseInt(count);
        }
        return 0;
    }

    private static Optional<Player> onlyOpponent(AiTurnContext context, Tile tile) {
        if (!BoardView.hasOwnShips(context.seat(), tile)) return Optional.empty();
        List<Player> opponents = context.game().getRealPlayers().stream()
                .filter(other -> other != context.seat() && BoardView.hasOwnShips(other, tile))
                .toList();
        return opponents.size() == 1 ? Optional.of(opponents.getFirst()) : Optional.empty();
    }

    private static int round(Game game, Player player, Tile tile) {
        return CombatRules.tracker(game, player.getFaction(), tile.getPosition(), BoardView.SPACE);
    }

    private static String fleet(Player owner, Tile tile) {
        Map<String, String> ships = new TreeMap<>();
        BoardView.ships(BoardView.space(tile), owner)
                .forEach((type, count) -> ships.put(
                        type.name(),
                        count + "/" + BoardView.space(tile).getDamagedUnitCount(type, owner.getColorID())));
        return ships.toString();
    }
}
