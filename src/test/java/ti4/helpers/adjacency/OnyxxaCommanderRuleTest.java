package ti4.helpers.adjacency;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.persistence.TestGameHarness;
import ti4.helpers.Constants;
import ti4.testUtils.BaseTi4Test;

// Strategist Kreel (Onyxxa commander): "During movement, you treat systems that are adjacent to ingress tokens as
// adjacent to egress systems." Treated adjacency works both ways, matching ingress/egress themselves (fracture.md V).
class OnyxxaCommanderRuleTest extends BaseTi4Test {

    private static final String KREEL = "onyxxacommander";

    private TestGameHarness harness;
    private Game game;
    private Player onyxxa;
    private Player other;
    private Tile ingress;
    private Tile nearIngress;
    private Tile egress;

    @BeforeEach
    void load() {
        harness = TestGameHarness.fromSourceGame("game-with-border-anomalies");
        game = harness.load();
        game.setFowMode(false);
        game.setOneWayAdjacency(true);
        onyxxa = game.getRealPlayers().getFirst();
        other = game.getRealPlayers().getLast();
        // The source game already has The Fracture in play; clear its ingress tokens so only the test's one counts.
        game.getTileMap().values().stream()
                .flatMap(tile -> tile.getUnitHolders().values().stream())
                .forEach(unitHolder -> unitHolder.removeToken(Constants.TOKEN_INGRESS));
        pickTiles();
        ingress.getSpaceUnitHolder().addToken(Constants.TOKEN_INGRESS);
        egress.getSpaceUnitHolder().addToken(Constants.TOKEN_EGRESS);
    }

    @AfterEach
    void close() {
        harness.close();
    }

    @Test
    void unlockedCommanderLinksSystemsNextToAnIngressWithEgressSystemsBothWays() {
        giveKreel(onyxxa, false);

        Adjacency movement = Adjacency.of(game, onyxxa).forMovement();
        assertThat(movement.from(nearIngress.getPosition())).contains(egress.getPosition());
        assertThat(movement.from(egress.getPosition())).contains(nearIngress.getPosition());
    }

    @Test
    void lockedCommanderAddsNoLinks() {
        giveKreel(onyxxa, true);

        Adjacency movement = Adjacency.of(game, onyxxa).forMovement();
        assertThat(movement.from(nearIngress.getPosition())).doesNotContain(egress.getPosition());
    }

    @Test
    void otherPlayersDoNotGetTheLinks() {
        giveKreel(onyxxa, false);

        Adjacency movement = Adjacency.of(game, other).forMovement();
        assertThat(movement.from(nearIngress.getPosition())).doesNotContain(egress.getPosition());
        assertThat(movement.from(egress.getPosition())).doesNotContain(nearIngress.getPosition());
    }

    // "During movement" only: abilities that ask about adjacency for effects or vision see the normal map.
    @Test
    void linksApplyOnlyDuringMovement() {
        giveKreel(onyxxa, false);

        assertThat(Adjacency.of(game, onyxxa).forEffects().from(nearIngress.getPosition()))
                .doesNotContain(egress.getPosition());
        assertThat(Adjacency.of(game, onyxxa).forVision().from(nearIngress.getPosition()))
                .doesNotContain(egress.getPosition());
    }

    @Test
    void noIngressTokenMeansNoLinks() {
        giveKreel(onyxxa, false);
        ingress.getSpaceUnitHolder().removeToken(Constants.TOKEN_INGRESS);

        Adjacency movement = Adjacency.of(game, onyxxa).forMovement();
        assertThat(movement.from(nearIngress.getPosition())).doesNotContain(egress.getPosition());
    }

    private void giveKreel(Player player, boolean locked) {
        player.addLeader(new Leader(KREEL, "commander", 0, false, locked, false));
    }

    // The ingress and egress systems are far apart, and nearIngress touches the ingress system but not the egress
    // system, so only the commander can link nearIngress and egress.
    private void pickTiles() {
        List<Tile> candidates = game.getTileMap().values().stream()
                .filter(tile -> !tile.getPlanetUnitHolders().isEmpty())
                .filter(tile -> tile.getWormholes(game).isEmpty())
                .filter(tile -> tile.getUnitHolders().keySet().stream().noneMatch(name -> name.startsWith("mr")))
                .sorted(Comparator.comparing(Tile::getPosition))
                .toList();
        Adjacency map = Adjacency.of(game).forMovement();
        for (Tile candidateIngress : candidates) {
            for (Tile candidateNear : candidates) {
                if (!map.from(candidateIngress.getPosition()).contains(candidateNear.getPosition())) continue;
                for (Tile candidateEgress : candidates) {
                    if (candidateEgress == candidateIngress || candidateEgress == candidateNear) continue;
                    if (isApart(candidateEgress, candidateIngress) && isApart(candidateEgress, candidateNear)) {
                        ingress = candidateIngress;
                        nearIngress = candidateNear;
                        egress = candidateEgress;
                        return;
                    }
                }
            }
        }
        throw new AssertionError("Test map has no ingress, neighbour and distant egress systems");
    }

    private boolean isApart(Tile tile, Tile otherTile) {
        return !Adjacency.of(game).either(otherTile.getPosition()).contains(tile.getPosition());
    }
}
