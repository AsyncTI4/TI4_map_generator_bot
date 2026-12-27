package ti4.helpers;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.emoji.ApplicationEmojiCacheService.CachedEmoji;
import ti4.service.emoji.ApplicationEmojiService;
import ti4.service.game.ManagedGameService;
import ti4.spring.service.persistence.EarnedTitle;
import ti4.spring.service.persistence.StandaloneTitleEntity;
import ti4.spring.service.title.PlayerTitleService;

@UtilityClass
public class TitlesHelper {

    public Optional<String> getPlayerTitles(
            String userId, String userName, boolean gamesIncluded, SupportedLanguage language) {
        HashMap<String, String> gameHistory = new HashMap<>();
        Map<String, Integer> titles = new HashMap<>();

        PlayerTitleService playerTitleService = PlayerTitleService.getBean();
        playerTitleService.getEndedGameTitles(userId).stream()
                .filter(earned -> !earned.title().isBlank() && !"**".equals(earned.title()))
                .sorted(Comparator.comparing(earned -> ManagedGameService.getGameNameForSorting(earned.source())))
                .forEach(earned -> addTitle(titles, gameHistory, earned.title(), earned.source()));
        playerTitleService
                .getStandaloneTitles(userId)
                .forEach(earned -> addTitle(titles, gameHistory, withEmoji(earned), earned.source()));

        if (titles.isEmpty()) return Optional.empty();

        int index = 1;
        StringBuilder sb = new StringBuilder(Msg.of("common.playerTitle.heading")
                        .with("player", userName)
                        .build(language))
                .append('\n');

        Map<String, Integer> titles2 = titles.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (e1, e2) -> e1, LinkedHashMap::new));
        for (String title : titles2.keySet()) {
            String label = PlayerTitleHelper.titleLabel(language, title);
            sb.append('`').append(Helper.leftpad("" + index, 2)).append(".`");
            if (gamesIncluded) {
                sb.append("**")
                        .append(label)
                        .append("** x")
                        .append(titles.get(title))
                        .append(" (")
                        .append(gameHistory.get(title))
                        .append(")");
            } else {
                sb.append("**").append(label).append("** x").append(titles.get(title));
            }
            sb.append('\n');
            index++;
        }
        return Optional.of(sb.toString());
    }

    private static String withEmoji(EarnedTitle earned) {
        String emojiName = StringUtils.defaultIfBlank(earned.emoji(), StandaloneTitleEntity.DEFAULT_EMOJI);
        CachedEmoji emoji = ApplicationEmojiService.getApplicationEmoji(emojiName);
        if (emoji == null) return earned.title();
        return emoji.getFormatted() + " " + earned.title() + " " + emoji.getFormatted();
    }

    private static void addTitle(
            Map<String, Integer> titles, HashMap<String, String> gameHistory, String title, String source) {
        titles.merge(title, 1, Integer::sum);
        gameHistory.merge(title, source, (existing, newName) -> existing + ", " + newName);
    }

    @ButtonHandler("offerToGiveTitles")
    public static void offerToGiveTitles(ButtonInteractionEvent event, Game game) {
        PlayerTitleHelper.offerEveryoneTitlePossibilities(game);
        ButtonHelper.deleteMessage(event);
    }
}
