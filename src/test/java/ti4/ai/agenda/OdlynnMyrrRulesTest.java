package ti4.ai.agenda;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.testUtils.BaseTi4Test;

// Odlynn Myrr pays a trade good and a token for every player who votes against the prediction, so the AI predicts the
// outcome the fewest players will vote for.
class OdlynnMyrrRulesTest extends BaseTi4Test {

    private AiTestGame test;
    private Player keleres;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        keleres = test.addSeat("7100000555555555", "keleresx", "red");
        keleres.addLeader("keleresheroodlynn");
        keleres.getLeader("keleresheroodlynn").orElseThrow().setLocked(false);
        Player hacan = test.addSeat("200000000000000003", "hacan", "yellow");
        votes(test.sol, "01", "304", "jord");
        votes(hacan, "35", "319", "bereg", "lirtaiv");
        test.game.setPhaseOfGame("agendawaiting");
        test.game.setCurrentAgendaInfo("Law_Elect Player_7_shard_of_the_throne");
        test.game.setStoredValue("agendaStartVoteCounts", "{\"blue\":9,\"yellow\":4,\"red\":0,\"black\":0}");
    }

    private void votes(Player player, String tileId, String position, String... planets) {
        Tile tile = test.place(tileId, position);
        assertThat(tile.getPlanetUnitHolders()).isNotEmpty();
        for (String planet : planets) player.addPlanet(planet);
    }

    private String press(AiPrompt... prompts) {
        return OdlynnMyrrRules.next(test.contextFor(keleres, Set.of(), NOW, prompts))
                .map(AiTestGame::pressedId)
                .orElse("");
    }

    @Test
    void queuesTheHeroAsAnAfterAndKeepsItQueued() {
        AiPrompt window = prompt("window", PromptSource.AI_THREAD, NOW, "queueAnAfter", "declineToQueueAnAfter");
        assertThat(press(window)).isEqualTo("queueAnAfter");
        AiPrompt options = prompt(
                "options",
                PromptSource.AI_THREAD,
                NOW,
                "queueAfter_leader_Keleres Xxcha Hero",
                "declineToQueueAnAfter");
        assertThat(press(options)).isEqualTo("queueAfter_leader_Keleres Xxcha Hero");

        keleres.getLeader("keleresheroodlynn").orElseThrow().setLocked(true);
        assertThat(press(window)).isEmpty();
    }

    @Test
    void predictsTheOutcomeTheFewestPlayersVoteFor() {
        AgendaForecast forecast = AgendaForecast.of(test.game, keleres);
        String sol = "FFCC_" + keleres.getFaction() + "_rider_player;sol_Keleres Xxcha Hero";
        String nekro = "FFCC_" + keleres.getFaction() + "_rider_player;nekro_Keleres Xxcha Hero";
        AiPrompt riders = prompt("riders", PromptSource.PUBLIC, NOW, sol, nekro);
        Map<String, Double> chances = new HashMap<>();
        chances.put(sol, forecast.votedChance("sol"));
        chances.put(nekro, forecast.votedChance("nekro"));
        assertThat(chances.get(sol)).isNotEqualTo(chances.get(nekro));

        assertThat(press(riders)).isEqualTo(chances.get(sol) < chances.get(nekro) ? sol : nekro);
    }
}
