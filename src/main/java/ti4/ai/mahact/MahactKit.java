package ti4.ai.mahact;

import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.FactionKit;
import ti4.ai.component.KitLeaders;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.RelicValue;
import ti4.ai.strategy.ResearchPolicy;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;

public final class MahactKit implements FactionKit {

    private static final double NO_TECHNOLOGY = 99;

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                KitLeaders.whenOn(JaeMirKan.removeToken()),
                ButtonChoice.of("take the loser's command token with Edict", "mahactStealCC_")
                        .when(Common.ability("edict")),
                ButtonChoice.of("end the attack with the mech", "mahactMechHit_")
                        .when(context -> context.seat().hasUnit("mahact_mech")),
                ButtonChoice.of("move the fleet that will clash hardest", "benedictionStep1_")
                        .scoredBy((context, position) -> Worth.tile(context.game(), position)
                                .map(tile -> bestClash(context, tile))
                                .orElse(0.0)),
                ButtonChoice.of("send it into another rival", "mahactBenedictionFrom_")
                        .scoredBy((context, argument) -> {
                            Tile from = context.game()
                                    .getTileByPosition(Worth.tokens(argument).getFirst());
                            Tile into = context.game()
                                    .getTileByPosition(Worth.tokens(argument).getLast());
                            return from == null || into == null ? 0 : clash(context, from, into);
                        }),
                ButtonChoice.of("purge the least useful technology for a relic", "purgeTechVaults_")
                        .when(Common.breakthrough("mahactbt"))
                        .scoredBy((context, alias) -> 100 - ResearchPolicy.heldValue(alias)));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                ComponentAbility.hero(
                        "Benediction",
                        "mahacthero",
                        context -> Common.tiles(context.game())
                                .mapToDouble(tile -> bestClash(context, tile))
                                .max()
                                .orElse(0)),
                ComponentAbility.breakthrough(
                        "Vaults of the Heir",
                        "mahactbt",
                        context -> new Net(
                                RelicValue.draw(context.game(), context.seat()),
                                context.seat().getTechs().stream()
                                        .mapToDouble(ResearchPolicy::heldValue)
                                        .min()
                                        .orElse(NO_TECHNOLOGY))));
    }

    private static double bestClash(AiTurnContext context, Tile from) {
        return Common.neighbours(context.game(), from)
                .mapToDouble(into -> clash(context, from, into))
                .max()
                .orElse(0);
    }

    static double clash(AiTurnContext context, Tile from, Tile into) {
        Game game = context.game();
        Player seat = context.seat();
        if (BoardView.hasOwnShips(seat, from) || BoardView.hasOwnShips(seat, into)) return 0;
        double best = 0;
        for (Player mover : game.getRealPlayers()) {
            for (Player defender : game.getRealPlayers()) {
                if (mover == defender) continue;
                double exchanged = Math.min(Worth.fleet(mover, from), Worth.fleet(defender, into));
                best = Math.max(best, exchanged * (Worth.rival(game, seat, mover) + Worth.rival(game, seat, defender)));
            }
        }
        return best;
    }
}
