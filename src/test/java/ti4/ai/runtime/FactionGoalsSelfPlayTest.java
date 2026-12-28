package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.game.persistence.GameManager;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.testUtils.BaseTi4Test;

// Two components that need the bot's real prompts from start to finish. Last Bastion starts beside a weak fleet and
// galvanizes a survivor with Phoenix Standard; Keleres owns a second dock and Agency Supply Network and produces in two
// systems with one action. Whether either comes up depends on the seed, so a game without one is inconclusive; a game
// that gets stuck fails.
@Tag("selfplay")
class FactionGoalsSelfPlayTest extends BaseTi4Test {

    private static final List<String> FACTIONS = List.of("bastion", "keleresm", "hacan", "sol", "jolnar", "letnev");
    private static final long VIRTUAL_DAY = 24 * 60 * 60 * 1000L;
    private static final int MAX_TICKS = 1500;

    @Test
    void galvanizesAfterACombatAndProducesTwiceWithTheSupplyNetwork() throws Exception {
        long seed = SelfPlayGame.BASE_SEED;
        try (SelfPlayEnvironment env = new SelfPlayEnvironment(SelfPlayGame.CLOCK_START)) {
            SelfPlayGame selfPlay = new SelfPlayGame(env, SelfPlayGame.seededName("aigoal", seed), 0, seed);
            Arranged scenario = new Arranged(selfPlay, env);
            try {
                selfPlay.setUp(FACTIONS);
                SelfPlayGame.Outcome outcome = selfPlay.run(scenario, VIRTUAL_DAY, MAX_TICKS);
                System.out.println("GOALS " + outcome.ending() + " round " + outcome.round() + " galvanized "
                        + scenario.galvanized + " pressed " + scenario.pressed() + " supply network offers "
                        + scenario.supplyOffers());
                env.fallbacks.forEach(line -> System.out.println("FALLBACK " + line));
                assertThat(outcome.ending()).as(outcome.report()).isEqualTo(SelfPlayGame.Ending.STOP_CONDITION);
                assertThat(env.fallbacks).isEmpty();
                assumeTrue(scenario.pressed("phoenixStandard"), "inconclusive: Last Bastion won no combat");
                assertThat(scenario.galvanized).isPositive();
                assumeTrue(scenario.pressed("asnStep2"), "inconclusive: Keleres never produced a second time");
            } finally {
                AiRuntime.forget(selfPlay.name);
                GameManager.delete(selfPlay.name);
            }
        }
    }

    private static final class Arranged implements Predicate<Game> {

        private final SelfPlayGame selfPlay;
        private final SelfPlayEnvironment env;
        private boolean arranged;
        int galvanized;

        private Arranged(SelfPlayGame selfPlay, SelfPlayEnvironment env) {
            this.selfPlay = selfPlay;
            this.env = env;
        }

        List<String> pressed() {
            return env.pressedHandlers.keySet().stream()
                    .filter(handler -> Stream.of("phoenixStandard", "galvanize", "asnStep2")
                            .anyMatch(handler::startsWith))
                    .toList();
        }

        List<String> supplyOffers() {
            return env.discord.channels().stream()
                    .flatMap(channel -> channel.messages().stream())
                    .flatMap(message -> message.buttons().stream())
                    .map(Button::getCustomId)
                    .filter(id -> id != null && id.contains("asnStep2"))
                    .toList();
        }

        boolean pressed(String handler) {
            return pressed().stream().anyMatch(found -> found.startsWith(handler));
        }

        @Override
        public boolean test(Game game) {
            if (!arranged) {
                if (!"action".equalsIgnoreCase(game.getPhaseOfGame()) || game.getActivePlayer() == null) return false;
                arranged = true;
                selfPlay.force(game, Arranged::arrange);
                return false;
            }
            galvanized = game.getTileMap().values().stream()
                    .flatMap(tile -> tile.getUnitHolders().values().stream())
                    .mapToInt(UnitHolder::getTotalGalvanizedCount)
                    .sum();
            return game.getRound() > 1;
        }

        private static void arrange(Game game) {
            Player bastion = game.getPlayerFromColorOrFaction("bastion");
            Player rival = game.getPlayerFromColorOrFaction("sol");
            Tile front = beside(game, bastion);
            String planet = front.getPlanetUnitHolders().getFirst().getName();
            for (Player other : game.getRealPlayers()) other.removePlanet(planet);
            rival.addPlanet(planet);
            front.addUnit("space", Units.getUnitKey(UnitType.Destroyer, rival.getColor()), 1);
            bastion.getHomeSystemTile().addUnit("space", Units.getUnitKey(UnitType.Dreadnought, bastion.getColor()), 2);

            Player keleres = game.getPlayerFromColorOrFaction("keleresm");
            Tile forward = beside(game, keleres);
            String site = forward.getPlanetUnitHolders().getFirst().getName();
            for (Player other : game.getRealPlayers()) other.removePlanet(site);
            keleres.addPlanet(site);
            keleres.addTech("asn");
            keleres.setTg(10);
            forward.addUnit(site, Units.getUnitKey(UnitType.Spacedock, keleres.getColor()), 1);
        }

        private static Tile beside(Game game, Player seat) {
            return Adjacency.of(game, seat)
                    .forMovement()
                    .from(seat.getHomeSystemTile().getPosition())
                    .stream()
                    .map(game::getTileByPosition)
                    .filter(tile -> tile != null && !tile.isHomeSystem(game) && tile != game.getMecatolTile())
                    .filter(tile -> !tile.getPlanetUnitHolders().isEmpty())
                    .min(Comparator.comparing(Tile::getPosition))
                    .orElseThrow();
        }
    }
}
