package ti4.spring.api.webdata;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.persistence.TestGameHarness;
import ti4.testUtils.BaseTi4Test;

class GameWebDataServiceTest extends BaseTi4Test {

    @Test
    void includesEnabledGalacticEventAliasesFromGameFields() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            var game = harness.load();
            game.setAgeOfExplorationMode(true);
            game.setTotalWarMode(true);
            game.setPlayersChoiceMode(true);
            game.getEventsInEffect().put("baldrick_acceleration_5000", 42);

            var webData = GameWebDataService.buildWebData(game);

            assertThat(webData).doesNotContainKeys("eventsInPlay", "galacticEventsInPlay");
            assertThat(webData.get("galacticEvents")).isEqualTo(List.of("age_exploration", "total_war"));
        }
    }
}
