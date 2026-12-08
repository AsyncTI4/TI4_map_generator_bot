package ti4.service.objectives;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CustomObjectiveTest {

    @Test
    void idsAreUniqueAndLowercase() {
        Set<String> ids =
                Arrays.stream(CustomObjective.values()).map(CustomObjective::id).collect(Collectors.toSet());
        assertThat(ids).hasSize(CustomObjective.values().length);
        assertThat(ids).allMatch(id -> id.matches("[a-z_]+"));
    }

    @Test
    void legacyNamesAreUnique() {
        Set<String> names = Arrays.stream(CustomObjective.values())
                .map(CustomObjective::legacyName)
                .collect(Collectors.toSet());
        assertThat(names).hasSize(CustomObjective.values().length);
    }

    @Test
    void storageKeyIsTheId() {
        for (CustomObjective objective : CustomObjective.values()) {
            assertThat(objective.storageKey()).isEqualTo(objective.id());
        }
        assertThat(CustomObjective.CUSTODIANS.storageKey()).isEqualTo("custodians");
    }

    @Test
    void fromKeyMatchesIdAndLegacyName() {
        for (CustomObjective objective : CustomObjective.values()) {
            assertThat(CustomObjective.fromKey(objective.id())).contains(objective);
            assertThat(CustomObjective.fromKey(objective.legacyName())).contains(objective);
        }
        assertThat(CustomObjective.fromKey("Monument on Mecatol Rex")).isEmpty();
        assertThat(CustomObjective.fromKey(null)).isEmpty();
    }

    @Test
    void englishNameMapsRegistryKeysAndKeepsOthers() {
        assertThat(CustomObjective.englishName("political_censure")).isEqualTo("Political Censure");
        assertThat(CustomObjective.englishName("Political Censure")).isEqualTo("Political Censure");
        assertThat(CustomObjective.englishName("Total War VPs 2")).isEqualTo("Total War VPs 2");
    }

    @Test
    void numberedShardRoundTrips() {
        String key = CustomObjective.SHARD_OF_THE_THRONE.numberedStorageKey(2);
        assertThat(key).isEqualTo("shard_of_the_throne (2)");
        assertThat(CustomObjective.englishName(key)).isEqualTo("Shard of the Throne (2)");
        assertThat(CustomObjective.numberOf(CustomObjective.SHARD_OF_THE_THRONE.numberedLegacyName(2)))
                .contains(2);
        assertThat(CustomObjective.SHARD_OF_THE_THRONE.matches(key)).isTrue();
        assertThat(CustomObjective.fromKeyOrNumbered(key)).contains(CustomObjective.SHARD_OF_THE_THRONE);
        assertThat(CustomObjective.numberOf(key)).contains(2);
        assertThat(CustomObjective.englishName("shard_of_the_throne (3)")).isEqualTo("Shard of the Throne (3)");
        assertThat(CustomObjective.SHARD_OF_THE_THRONE.matches("Shard of the Throne"))
                .isTrue();
        assertThat(CustomObjective.SHARD_OF_THE_THRONE.matches("Seed of an Empire"))
                .isFalse();
    }

    @Test
    void onlyCustodiansImperialRiderAndSovereignCrownScoreRepeatedly() {
        assertThat(CustomObjective.scoresRepeatedly("Custodian/Imperial")).isTrue();
        assertThat(CustomObjective.scoresRepeatedly("imperial_rider")).isTrue();
        assertThat(CustomObjective.scoresRepeatedly("Sovereign Crown")).isTrue();
        assertThat(CustomObjective.scoresRepeatedly("Political Censure")).isFalse();
        assertThat(CustomObjective.scoresRepeatedly("anything else")).isFalse();
    }
}
