package ti4.service.strategycard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.model.Mapper;
import ti4.model.StrategyCardModel;
import ti4.model.StrategyCardSetModel;
import ti4.testUtils.BaseTi4Test;

class StrategyCardThreadsTest extends BaseTi4Test {

    // English lookup keys the follow code passes for initiatives 1-8 (ButtonHelper.getStratName).
    private static final String[] BASE_KEYS = {
        "leadership", "diplomacy", "politics", "construction", "trade", "warfare", "technology", "imperial"
    };
    private static final String[] TWILIGHTS_FALL_KEYS = {
        "lux", "noctis", "tyrannus", "civitas", "amicus", "calamitas", "magus", "aeterna"
    };

    @Test
    void threadNameKeepsTheExistingFormat() {
        assertThat(StrategyCardThreads.threadName("pbd123", 4, "politics")).isEqualTo("pbd123-round-4-politics");
        assertThat(StrategyCardThreads.roundPrefix("pbd123", 4)).isEqualTo("pbd123-round-4-");
        assertThat(StrategyCardThreads.roundMarker(4)).isEqualTo("-round-4");
    }

    @Test
    void createdNameUsesTheEnglishModelName() {
        StrategyCardModel model = new StrategyCardModel();
        model.setName("Leadership");
        assertThat(StrategyCardThreads.threadName("pbd123", 2, model)).isEqualTo("pbd123-round-2-Leadership");
    }

    @Test
    void lookupKeysFindTheThreadsCreatedFromModelNames() {
        // The creating side uses the model name and the finding side an English key; they must agree.
        assertKeysMatch("pok", BASE_KEYS);
        assertKeysMatch("te", BASE_KEYS);
        assertKeysMatch("twilights_fall_sc", TWILIGHTS_FALL_KEYS);
    }

    private static void assertKeysMatch(String setAlias, String[] keys) {
        StrategyCardSetModel set = Mapper.getStrategyCardSets().get(setAlias);
        assertThat(set).as(setAlias).isNotNull();
        for (int initiative = 1; initiative <= 8; initiative++) {
            StrategyCardModel model =
                    set.getStrategyCardModelByInitiative(initiative).orElseThrow();
            assertThat(StrategyCardThreads.threadName("g", 1, model))
                    .as(setAlias + " " + initiative)
                    .isEqualToIgnoringCase(StrategyCardThreads.threadName("g", 1, keys[initiative - 1]));
        }
    }
}
