package ti4.discord.interactions.buttons.handlers.matchmaking;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.spring.service.statistics.matchmaking.queue.MatchmakingPool;
import ti4.spring.service.statistics.matchmaking.queue.PlayerSearchCriteria;

@UtilityClass
public class MatchmakingSelectValues {
    public static String label(String option, MatchmakingPool pool) {
        if (pool == MatchmakingPool.EN) return option;
        return switch (keyFor(option)) {
            case "x_base" -> Msg.of("setup.queue.x_base").build(pool.language());
            case "x_pok" -> Msg.of("setup.queue.x_pok").build(pool.language());
            case "x_pokte" -> Msg.of("setup.queue.x_pokte").build(pool.language());
            case "x_tf" -> Msg.of("setup.queue.x_tf").build(pool.language());
            case "r_hours" -> Msg.of("setup.queue.r_hours").build(pool.language());
            case "p_slower" -> Msg.of("setup.queue.p_slower").build(pool.language());
            case "p_30" -> Msg.of("setup.queue.p_30").build(pool.language());
            case "p_15" -> Msg.of("setup.queue.p_15").build(pool.language());
            case "p_7" -> Msg.of("setup.queue.p_7").build(pool.language());
            case "q_4h" -> Msg.of("setup.queue.q_4h").build(pool.language());
            case "q_8h" -> Msg.of("setup.queue.q_8h").build(pool.language());
            case "q_1d" -> Msg.of("setup.queue.q_1d").build(pool.language());
            case "q_2d" -> Msg.of("setup.queue.q_2d").build(pool.language());
            case "q_1w" -> Msg.of("setup.queue.q_1w").build(pool.language());
            default -> option;
        };
    }

    private static String labels(List<String> options) {
        return options.stream().map(option -> label(option, MatchmakingPool.RU)).collect(Collectors.joining(", "));
    }

    public static String describe(PlayerSearchCriteria criteria) {
        return Msg.of("setup.queue.details")
                .with("players", labels(criteria.playerCounts()))
                .with("points", labels(criteria.victoryPointGoals()))
                .with("expansion", labels(criteria.expansions()))
                .with("pace", labels(criteria.paces()))
                .with(
                        "restrictions",
                        criteria.restrictions().isEmpty()
                                ? Msg.of("common.playerStats.none").build(SupportedLanguage.RU)
                                : labels(criteria.restrictions()))
                .build(SupportedLanguage.RU);
    }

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
