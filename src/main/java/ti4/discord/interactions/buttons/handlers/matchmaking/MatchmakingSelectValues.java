package ti4.discord.interactions.buttons.handlers.matchmaking;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;

@UtilityClass
class MatchmakingSelectValues {

    private static final Map<String, String> KEY_BY_OPTION = Map.ofEntries(
            Map.entry(MatchmakingOptions.BASE_ONLY_EXPANSION_OPTION, "x_base"),
            Map.entry(MatchmakingOptions.POK_ONLY_EXPANSION_OPTION, "x_pok"),
            Map.entry(MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION, "x_pokte"),
            Map.entry(MatchmakingOptions.TWILIGHTS_FALL_EXPANSION_OPTION, "x_tf"),
            Map.entry(MatchmakingOptions.SIMILAR_ACTIVE_HOURS_OPTION, "r_hours"),
            Map.entry(MatchmakingOptions.SLOWER_PACE_OPTION, "p_slower"),
            Map.entry(MatchmakingOptions.FAST_PACE_OPTION, "p_30"),
            Map.entry(MatchmakingOptions.FASTER_PACE_OPTION, "p_15"),
            Map.entry(MatchmakingOptions.FASTEST_PACE_OPTION, "p_7"),
            Map.entry(MatchmakingOptions.UNRANKED_OPTION, "t_unranked"),
            Map.entry("Minister", "t_minister"),
            Map.entry("Agent", "t_agent"),
            Map.entry("Commander", "t_commander"),
            Map.entry("Hero", "t_hero"),
            Map.entry("4 hours", "q_4h"),
            Map.entry("8 hours", "q_8h"),
            Map.entry("1 day", "q_1d"),
            Map.entry("2 days", "q_2d"),
            Map.entry("1 week", "q_1w"));

    private static final Map<String, String> OPTION_BY_KEY = invert(KEY_BY_OPTION);

    static String keyFor(String option) {
        return KEY_BY_OPTION.getOrDefault(option, option);
    }

    static List<String> keysFor(Collection<String> options) {
        return options.stream().map(MatchmakingSelectValues::keyFor).toList();
    }

    static String optionFor(String submittedValue) {
        String option = OPTION_BY_KEY.get(submittedValue);
        return option != null ? option : legacyOptionFromEnglishValue(submittedValue);
    }

    static List<String> optionsFor(Collection<String> submittedValues) {
        return submittedValues.stream().map(MatchmakingSelectValues::optionFor).toList();
    }

    private static String legacyOptionFromEnglishValue(String submittedValue) {
        return submittedValue;
    }

    private static Map<String, String> invert(Map<String, String> map) {
        Map<String, String> inverted = new HashMap<>();
        map.forEach((option, key) -> inverted.put(key, option));
        return Map.copyOf(inverted);
    }
}
