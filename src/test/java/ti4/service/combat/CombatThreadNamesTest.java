package ti4.service.combat;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CombatThreadNamesTest {

    @Test
    void openGameUsesFactionIds() {
        assertThat(CombatThreadNames.of("pbd9", 3, "202", 2, false, "sol", "letnev", null))
                .isEqualTo("pbd9-round-3-system-202-turn-2-sol-vs-letnev");
    }

    @Test
    void fogGameUsesColorsAndEndsPrivate() {
        assertThat(CombatThreadNames.of("fow9", 1, "305", 1, true, "red", "blue", null))
                .isEqualTo("fow9-round-1-system-305-turn-1-red-vs-blue-private");
    }

    @Test
    void specialSuffixSitsBeforeThePrivateMarker() {
        assertThat(CombatThreadNames.of("pbd9", 5, "101", 1, false, "mahact", "xxcha", "-benediction"))
                .isEqualTo("pbd9-round-5-system-101-turn-1-mahact-vs-xxcha-benediction");
        assertThat(CombatThreadNames.of("fow9", 5, "101", 1, true, "red", null, "-war-games"))
                .isEqualTo("fow9-round-5-system-101-turn-1-red-war-games-private");
    }
}
