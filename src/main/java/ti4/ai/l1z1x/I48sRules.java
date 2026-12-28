package ti4.ai.l1z1x;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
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
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalRules;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units.UnitType;
import ti4.model.UnitModel;

@UtilityClass
public class I48sRules {

    public static final String AGENT = "l1z1xagent";
    public static final String USE_PREFIX = "exhaustAgent_" + AGENT + "_";
    private static final int DEFAULT_MECH_CAP = 4;

    record Offer(Match match, Tile tile, Planet planet, int spareInfantry) {}

    public static Optional<AiDecision> next(AiTurnContext context) {
        Player seat = context.seat();
        Game game = context.game();
        if (!seat.hasUnexhaustedLeader(AGENT)
                || !AiExperiments.auditFixes(seat)
                || !context.isActivePlayer()
                || !"action".equalsIgnoreCase(game.getPhaseOfGame())
                || mechRoom(game, seat) <= 0) {
            return Optional.empty();
        }
        Optional<TacticalPlan> plan = TacticalRules.rememberedPlan(context);
        return offers(context).stream()
                .map(offer -> withSpareInfantry(offer, plan))
                .filter(offer -> offer.spareInfantry() > 0)
                .max(Comparator.comparingDouble((Offer offer) -> BoardView.planetValue(offer.planet()))
                        .thenComparingInt(Offer::spareInfantry)
                        .thenComparing(offer -> offer.planet().getName(), Comparator.reverseOrder()))
                .map(offer -> offer.match()
                        .press("use I48S to turn an infantry on "
                                + offer.planet().getName() + " into an Annihilator"));
    }

    static int mechRoom(Game game, Player seat) {
        String asyncId =
                BoardView.model(seat, UnitType.Mech).map(UnitModel::getAsyncId).orElse(null);
        if (asyncId == null) return 0;
        int cap = seat.getUnitCap(asyncId);
        if (cap <= 0) cap = DEFAULT_MECH_CAP;
        return Math.max(0, cap - ButtonHelper.getNumberOfUnitsOnTheBoard(game, seat, asyncId));
    }

    private static List<Offer> offers(AiTurnContext context) {
        Game game = context.game();
        Player seat = context.seat();
        String active = game.getActiveSystem();
        return Prompts.thisTurn(context).stream()
                .flatMap(prompt -> prompt.enabledButtons().stream()
                        .filter(button -> button.isOwnedBy(seat.getFaction())
                                && button.handlerId().startsWith(USE_PREFIX))
                        .filter(button -> !context.alreadyPressed(prompt, button))
                        .map(button -> offer(game, seat, prompt, button)))
                .flatMap(Optional::stream)
                .filter(offer -> offer.tile().getPosition().equals(active))
                .toList();
    }

    private static Optional<Offer> offer(Game game, Player seat, AiPrompt prompt, PromptButton button) {
        String target = StringUtils.removeStart(button.handlerId(), USE_PREFIX);
        String position = StringUtils.substringBefore(target, "_");
        String planetName = StringUtils.substringAfter(target, "_");
        Tile tile = game.getTileByPosition(position);
        if (tile == null || planetName.isEmpty() || !seat.getPlanets().contains(planetName)) return Optional.empty();
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> planet.getName().equals(planetName))
                .findFirst()
                .map(planet -> new Offer(
                        new Match(prompt, button), tile, planet, BoardView.count(planet, seat, UnitType.Infantry)));
    }

    private static Offer withSpareInfantry(Offer offer, Optional<TacticalPlan> plan) {
        int leaving = plan.map(found -> found.moves().stream()
                        .filter(move -> move.origin().equals(offer.tile().getPosition()))
                        .filter(move -> move.holder().equals(offer.planet().getName()))
                        .filter(move -> move.type() == UnitType.Infantry)
                        .mapToInt(TacticalPlan.UnitMove::count)
                        .sum())
                .orElse(0);
        return new Offer(offer.match(), offer.tile(), offer.planet(), offer.spareInfantry() - leaving);
    }
}
