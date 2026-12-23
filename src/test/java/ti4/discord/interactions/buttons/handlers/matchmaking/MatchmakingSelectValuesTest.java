package ti4.discord.interactions.buttons.handlers.matchmaking;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import ti4.json.JsonMapperManager;
import ti4.settings.users.UserSettings;
import ti4.spring.service.statistics.matchmaking.queue.MatchmakingPool;

class MatchmakingSelectValuesTest {

    private static List<String> allOptions() {
        List<String> options = new ArrayList<>();
        options.addAll(MatchmakingOptions.EXPANSION_OPTIONS);
        options.addAll(MatchmakingOptions.PLAYER_COUNT_OPTIONS);
        options.addAll(MatchmakingOptions.VICTORY_POINT_OPTIONS);
        options.addAll(MatchmakingOptions.PACE_RESTRICTION_OPTIONS);
        options.addAll(MatchmakingOptions.RESTRICTION_OPTIONS);
        options.addAll(MatchmakingOptions.TIGL_RANK_OPTIONS);
        options.addAll(MatchmakingOptions.MAX_QUEUE_TIME_OPTIONS_TO_HOURS.keySet());
        return options;
    }

    @Test
    void languageCheckboxesCanBeClearedAndUseStableValuesAcrossLocales() {
        UserSettings settings = new UserSettings();
        var blank = MatchmakingButtonHandler.languagePicker(settings, MatchmakingPool.EN);
        assertThat(blank.isRequired()).isFalse();
        assertThat(blank.getMinValues()).isZero();
        assertThat(blank.getMaxValues()).isEqualTo(2);
        assertThat(blank.getOptions()).noneMatch(option -> option.isDefault());

        settings.setMatchmakingLanguages(List.of("ru", "en"));
        var mapper = JsonMapperManager.basic();
        var saved = mapper.readValue(mapper.writeValueAsString(settings), UserSettings.class);
        var both = MatchmakingButtonHandler.languagePicker(saved, MatchmakingPool.RU);
        assertThat(both.getOptions()).extracting(option -> option.getValue()).containsExactly("en", "ru");
        assertThat(both.getOptions()).extracting(option -> option.getLabel()).containsExactly("Английский", "Русский");
        assertThat(both.getOptions()).allMatch(option -> option.isDefault());
        saved.setMatchmakingLanguages(List.of());
        assertThat(MatchmakingButtonHandler.languagePicker(saved, MatchmakingPool.RU)
                        .getOptions())
                .noneMatch(option -> option.isDefault());
    }

    @Test
    void languageChoiceIsOnlyOfferedWhenTheRussianSectionIsAvailable() {
        assertThat(MatchmakingButtonHandler.offersLanguageChoice()).isFalse();
        try (var pools = Mockito.mockStatic(MatchmakingPool.class, Mockito.CALLS_REAL_METHODS)) {
            pools.when(MatchmakingPool::available).thenReturn(List.of(MatchmakingPool.EN, MatchmakingPool.RU));
            assertThat(MatchmakingButtonHandler.offersLanguageChoice()).isTrue();
        }
    }

    @Test
    void everyOptionRoundTripsThroughItsKey() {
        for (String option : allOptions()) {
            assertThat(MatchmakingSelectValues.optionFor(MatchmakingSelectValues.keyFor(option)))
                    .as(option)
                    .isEqualTo(option);
        }
    }

    @Test
    void everyTextOptionGetsAShortKeyThatIsNotItsEnglishText() {
        for (String option : allOptions()) {
            String key = MatchmakingSelectValues.keyFor(option);
            assertThat(key.length()).isLessThanOrEqualTo(100);
            if (!option.chars().allMatch(Character::isDigit)) {
                // Labels are what a translation will change; the submitted value must not be the label.
                assertThat(key).as(option).isNotEqualTo(option);
            }
        }
    }

    @Test
    void keysAreUnique() {
        List<String> keys = MatchmakingSelectValues.keysFor(allOptions());
        assertThat(new HashSet<>(keys)).hasSameSizeAs(keys);
    }

    @Test
    void numericOptionsKeepTheirValue() {
        assertThat(MatchmakingSelectValues.keyFor("6")).isEqualTo("6");
        assertThat(MatchmakingSelectValues.optionFor("12")).isEqualTo("12");
    }

    @Test
    void legacyEnglishValuesFromModalsOpenedBeforeTheChangeStillResolve() {
        // A modal opened before deploy submits the English text as its value.
        assertThat(MatchmakingSelectValues.optionsFor(List.of(
                        MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION,
                        MatchmakingOptions.FASTEST_PACE_OPTION,
                        "2 days")))
                .containsExactly(
                        MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION,
                        MatchmakingOptions.FASTEST_PACE_OPTION,
                        "2 days");
    }

    @Test
    void submittedKeysResolveToTheStoredEnglishValues() {
        // Stored user settings keep the English option values, so existing saves need no migration.
        assertThat(MatchmakingSelectValues.optionsFor(List.of("x_pokte", "p_slower", "r_hours", "t_hero", "q_1w")))
                .containsExactly(
                        MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION,
                        MatchmakingOptions.SLOWER_PACE_OPTION,
                        MatchmakingOptions.SIMILAR_ACTIVE_HOURS_OPTION,
                        "Hero",
                        "1 week");
    }
}
