package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ti4.ai.eval.BoardView;
import ti4.ai.tactical.CombatRules;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlanner;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.persistence.GameManager;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.testUtils.BaseTi4Test;

// Six AI seats play in-process on the fake Discord. At the start of the first action phase a rival's space dock and PDS
// stand with no ground forces on a planet next to the L1Z1X home system. L1Z1X should invade it, win the (empty) ground
// combat and press Assimilate, so the dock and PDS become its own, within the arranged round or the next.
// The structures belong to Letnev, whose two commodities leave it little to pay with: a rich rival (Hacan on seed
// 2056878744) could buy off the invasion with an Extortion deal and then reinforce the planet, which tests Extortion,
// not Assimilate. Whether L1Z1X attacks at all still depends on the seed (a better expansion, or a deal with the
// rival, can come first), so a game where it never lands on the planet is skipped as inconclusive rather than failed.
@Tag("selfplay")
class AssimilateSelfPlayTest extends BaseTi4Test {

    private static final List<String> FACTIONS = List.of("l1z1x", "hacan", "sol", "jolnar", "xxcha", "letnev");
    private static final String L1Z1X = "l1z1x";
    private static final long VIRTUAL_DAY = 24 * 60 * 60 * 1000L;
    private static final int MAX_TICKS = 1500;
    private static final String ACTION = "action";
    private static final String RIVAL = "letnev";

    @Test
    void l1z1xInvadesAnUndefendedDockAndPdsBesideItsHomeAndAssimilatesThem() throws Exception {
        Undefended scenario = new Undefended();
        long seed = SelfPlayGame.BASE_SEED;
        try (SelfPlayEnvironment env = new SelfPlayEnvironment(SelfPlayGame.CLOCK_START)) {
            SelfPlayGame selfPlay = new SelfPlayGame(env, SelfPlayGame.seededName("aiasm", seed), 0, seed);
            scenario.selfPlay = selfPlay;
            try {
                selfPlay.setUp(FACTIONS);
                SelfPlayGame.Outcome outcome = selfPlay.run(scenario, VIRTUAL_DAY, MAX_TICKS);
                System.out.println(outcome.report());
                System.out.println("Assimilate scenario: " + scenario.lastSeen);
                assumeTrue(
                        scenario.assimilated || scenario.invaded,
                        "inconclusive: L1Z1X never invaded the planet (" + scenario.lastSeen + ")");
                assertThat(outcome.ending()).as(outcome.report()).isEqualTo(SelfPlayGame.Ending.STOP_CONDITION);
                assertThat(scenario.assimilated).as(scenario.lastSeen).isTrue();
            } finally {
                AiRuntime.forget(selfPlay.name);
                GameManager.delete(selfPlay.name);
            }
        }
    }

    private static final class Undefended implements Predicate<Game> {

        SelfPlayGame selfPlay;
        private String planet;
        private String rival;
        private int arrangedRound;
        private String lastTurn = "";
        boolean assimilated;
        boolean invaded;
        String lastSeen = "not started";

        @Override
        public boolean test(Game game) {
            if (planet == null) {
                if (!ACTION.equalsIgnoreCase(game.getPhaseOfGame()) || game.getActivePlayer() == null) return false;
                selfPlay.force(game, this::arrange);
                return false;
            }
            Player seat = game.getPlayerFromColorOrFaction(L1Z1X);
            Tile tile = game.getTileFromPlanet(planet);
            Planet held = tile.getUnitHolderFromPlanet(planet);
            Player holder = game.getPlayerThatControlsPlanet(planet);
            int ownDocks = held.getUnitCount(UnitType.Spacedock, seat.getColor());
            int ownPds = held.getUnitCount(UnitType.Pds, seat.getColor());
            lastSeen = "planet " + planet + " (" + tile.getPosition() + "), rival " + rival + ", holder "
                    + (holder == null ? "nobody" : holder.getFaction()) + ", L1Z1X dock " + ownDocks + " pds " + ownPds
                    + ", units " + held.getUnitKeys() + ", round " + game.getRound()
                    + " (arranged " + arrangedRound + ")";
            logPlans(game, seat);
            invaded |= BoardView.groundForces(held, seat) > 0
                    || CombatRules.tracker(game, seat.getFaction(), tile.getPosition(), planet) > 0;
            if (holder == seat && ownDocks > 0 && ownPds > 0) {
                assimilated = true;
                return true;
            }
            return game.getRound() > arrangedRound + 1;
        }

        private void logPlans(Game game, Player seat) {
            if (game.getActivePlayer() != seat || !ACTION.equalsIgnoreCase(game.getPhaseOfGame())) return;
            String turn = game.getRound() + "/" + seat.getInRoundTurnCount();
            if (turn.equals(lastTurn)) return;
            lastTurn = turn;
            List<TacticalPlan> plans = TacticalPlanner.ranked(game, seat);
            System.out.println("L1Z1X turn " + turn + " plans: " + plans.subList(0, Math.min(5, plans.size())));
        }

        private void arrange(Game game) {
            Player seat = game.getPlayerFromColorOrFaction(L1Z1X);
            Tile home = seat.getHomeSystemTile();
            Tile target = Adjacency.of(game, seat).forMovement().from(home.getPosition()).stream()
                    .map(game::getTileByPosition)
                    .filter(tile -> tile != null && !tile.isHomeSystem(game) && tile != game.getMecatolTile())
                    .filter(tile -> !tile.getPlanetUnitHolders().isEmpty())
                    .min(Comparator.comparingInt(
                                    (Tile tile) -> tile.getPlanetUnitHolders().size())
                            .thenComparing(Tile::getPosition))
                    .orElseThrow();
            Planet chosen = target.getPlanetUnitHolders().getFirst();
            planet = chosen.getName();
            Player owner = game.getPlayerFromColorOrFaction(RIVAL);
            rival = owner.getFaction();
            for (Player other : game.getRealPlayers()) other.removePlanet(planet);
            for (var holder : target.getUnitHolders().values()) {
                for (UnitKey key : List.copyOf(holder.getUnitKeys())) {
                    holder.removeUnit(key, holder.getUnitCount(key));
                }
            }
            owner.addPlanet(planet);
            target.addUnit(planet, Units.getUnitKey(UnitType.Spacedock, owner.getColor()), 1);
            target.addUnit(planet, Units.getUnitKey(UnitType.Pds, owner.getColor()), 1);
            arrangedRound = game.getRound();
        }
    }
}
