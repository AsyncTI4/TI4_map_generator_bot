package ti4.ai.tactical;

import java.util.List;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.game.Game;

@UtilityClass
public class VoidedRound {

    public static final String HITS_PREFIX = "autoAssignSpaceHits_";
    private static final String KEY = "voidedSpaceCombatRound";
    private static final String FIELD = "|";

    public static void declare(Game game, String position, long now) {
        game.setStoredValue(KEY, position + FIELD + now);
    }

    static List<AiPrompt> stillCounting(Game game, List<AiPrompt> prompts) {
        String voided = game.getStoredValue(KEY);
        String since = StringUtils.substringAfter(voided, FIELD);
        if (!StringUtils.isNumeric(since)) return prompts;
        long until = Long.parseLong(since);
        String hits = HITS_PREFIX + StringUtils.substringBefore(voided, FIELD) + "_";
        return prompts.stream()
                .filter(prompt -> prompt.createdAtMillis() > until || !assigns(prompt, hits))
                .toList();
    }

    private static boolean assigns(AiPrompt prompt, String hits) {
        return prompt.source() == PromptSource.COMBAT_THREAD
                && prompt.buttons().stream()
                        .anyMatch(button -> button.handlerId().startsWith(hits));
    }
}
