package ti4.service.transaction;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

/**
 * Routes are found over an explicit "can transact" graph, so each test draws the table it needs: who
 * neighbors whom, without building a map.
 */
class BrokerRoutesTest extends BaseTi4Test {

    private Game game;
    private Player sol;
    private Player jolnar;
    private Player hacan;
    private Player xxcha;
    private Player letnev;
    private Player arborec;
    private final Set<String> links = new HashSet<>();

    @BeforeEach
    void setUp() {
        game = new Game();
        sol = addPlayer("1", "sol", "blue");
        jolnar = addPlayer("2", "jolnar", "purple");
        hacan = addPlayer("3", "hacan", "yellow");
        xxcha = addPlayer("4", "xxcha", "green");
        letnev = addPlayer("5", "letnev", "red");
        arborec = addPlayer("6", "arborec", "orange");
    }

    private Player addPlayer(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction + "-user");
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }

    private void link(Player... chain) {
        for (int i = 0; i + 1 < chain.length; i++) {
            links.add(chain[i].getFaction() + "|" + chain[i + 1].getFaction());
            links.add(chain[i + 1].getFaction() + "|" + chain[i].getFaction());
        }
    }

    private BiPredicate<Player, Player> linked() {
        return (first, second) -> links.contains(first.getFaction() + "|" + second.getFaction());
    }

    private List<List<String>> routes() {
        return factions(BrokerRoutes.find(game.getRealPlayers(), sol, jolnar, linked()));
    }

    private static List<List<String>> factions(List<List<Player>> routes) {
        return routes.stream()
                .map(route -> route.stream().map(Player::getFaction).toList())
                .toList();
    }

    @Test
    void oneBrokerWhoCanTransactWithBothSidesIsARoute() {
        link(sol, hacan, jolnar);

        assertThat(routes()).containsExactly(List.of("hacan"));
    }

    @Test
    void aChainOfThreeBrokersIsFoundWhenNothingShorterExists() {
        // Sol and Jol-Nar sit at opposite ends of the table, so the X-1 payment crosses three players.
        link(sol, hacan, xxcha, letnev, jolnar);

        assertThat(routes()).containsExactly(List.of("hacan", "xxcha", "letnev"));
    }

    @Test
    void routesOneBrokerLongerThanTheShortestAreOfferedAfterIt() {
        // If Hacan is away, Sol can still go through Xxcha and Letnev.
        link(sol, hacan, jolnar);
        link(sol, xxcha, letnev, jolnar);

        assertThat(routes()).containsExactly(List.of("hacan"), List.of("xxcha", "letnev"));
    }

    @Test
    void routesTwoBrokersLongerThanTheShortestAreLeftOut() {
        link(sol, hacan, jolnar);
        link(sol, xxcha, letnev, arborec, jolnar);

        assertThat(routes()).containsExactly(List.of("hacan"));
    }

    @Test
    void routesNeverTakeADetourPastABrokerWhoCouldFinishTheChain() {
        // Hacan can transact with Jol-Nar, so sending the offer on to Xxcha first adds nothing.
        link(sol, hacan, jolnar);
        link(hacan, xxcha, jolnar);

        assertThat(routes()).containsExactly(List.of("hacan"));
    }

    @Test
    void routesNeverLoopBackToAPlayerTheSenderCouldReachDirectly() {
        link(sol, hacan, xxcha, letnev, jolnar);
        link(sol, xxcha);

        assertThat(routes()).containsExactly(List.of("xxcha", "letnev"));
    }

    @Test
    void theSenderAndReceiverAreNeverBrokers() {
        link(sol, hacan, jolnar);
        link(sol, letnev);
        link(jolnar, letnev);

        assertThat(routes()).allSatisfy(route -> assertThat(route).doesNotContain("sol", "jolnar"));
    }

    @Test
    void noRouteExistsWhenNoChainConnectsTheTwoSides() {
        link(sol, hacan, xxcha);
        link(letnev, jolnar);

        assertThat(routes()).isEmpty();
    }

    @Test
    void routesAreCappedSoTheChoiceFitsInOneMessage() {
        List<Player> everyone = new ArrayList<>(List.of(sol, jolnar));
        for (int i = 0; i < BrokerRoutes.MAX_ROUTES + 5; i++) {
            Player broker = addPlayer("b" + i, "broker" + i, "blue");
            link(sol, broker, jolnar);
            everyone.add(broker);
        }

        assertThat(BrokerRoutes.find(everyone, sol, jolnar, linked())).hasSize(BrokerRoutes.MAX_ROUTES);
    }
}
