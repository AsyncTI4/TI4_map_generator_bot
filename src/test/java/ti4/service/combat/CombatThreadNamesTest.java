package ti4.service.combat;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ti4.i18n.SupportedLanguage;

class CombatThreadNamesTest {

    @Test
    void openGameUsesFactionIds() {
        assertThat(CombatThreadNames.of("pbd9", 3, "202", 2, false, "sol", "letnev", null, SupportedLanguage.EN))
                .isEqualTo("pbd9-round-3-system-202-turn-2-sol-vs-letnev");
    }

    @Test
    void fogGameUsesColorsAndEndsPrivate() {
        assertThat(CombatThreadNames.of("fow9", 1, "305", 1, true, "red", "blue", null, SupportedLanguage.EN))
                .isEqualTo("fow9-round-1-system-305-turn-1-red-vs-blue-private");
    }

    @Test
    void specialSuffixSitsBeforeThePrivateMarker() {
        assertThat(CombatThreadNames.of(
                        "pbd9", 5, "101", 1, false, "mahact", "xxcha", "-benediction", SupportedLanguage.EN))
                .isEqualTo("pbd9-round-5-system-101-turn-1-mahact-vs-xxcha-benediction");
        assertThat(CombatThreadNames.of("fow9", 5, "101", 1, true, "red", null, "-war-games", SupportedLanguage.EN))
                .isEqualTo("fow9-round-5-system-101-turn-1-red-war-games-private");
    }

    @Test
    void namesCombatsInRussian() {
        String name = CombatThreadNames.of(
                "pbd9", 3, "202", 2, false, "Федерация Сол", "Жол-Нар", null, SupportedLanguage.RU);
        assertThat(name).isEqualTo("pbd9-раунд-3-система-202-ход-2-Федерация Сол-против-Жол-Нар");
        assertThat(CombatThreadNames.isCombatThread(name)).isTrue();
        assertThat(CombatThreadNames.isFogCombatThread(name)).isFalse();
        assertThat(CombatThreadNames.systemPosition(name)).isEqualTo("202");
        assertThat(CombatThreadNames.isBenediction(CombatThreadNames.of(
                        "pbd9", 5, "101", 1, false, "mahact", "xxcha", "-benediction", SupportedLanguage.RU)))
                .isTrue();
    }

    // Fog combat threads mirror messages to the opponents, who are read back from the thread's own name.
    @ParameterizedTest
    @EnumSource(
            value = SupportedLanguage.class,
            names = {"EN", "RU"})
    void readsFogOpponentsBackFromTheName(SupportedLanguage language) {
        String name = CombatThreadNames.of("fow9", 1, "305", 1, true, "red", "blue", null, language);
        assertThat(CombatThreadNames.isFogCombatThread(name)).isTrue();
        assertThat(CombatThreadNames.systemPosition(name)).isEqualTo("305");
        assertThat(CombatThreadNames.opponents(name)).isEqualTo(new CombatThreadNames.Opponents("red", "blue"));
    }
}
