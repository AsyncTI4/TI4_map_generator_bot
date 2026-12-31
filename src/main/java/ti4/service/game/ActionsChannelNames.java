package ti4.service.game;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import ti4.discord.DiscordLanguageConstants;
import ti4.i18n.SupportedLanguage;

@UtilityClass
public class ActionsChannelNames {

    public static String forGame(String gameName, SupportedLanguage language) {
        return gameName + DiscordLanguageConstants.orEnglish(language).names().actionsChannelSuffix();
    }

    public static List<String> inAnyLanguage(String gameName) {
        return suffixes().map(suffix -> gameName + suffix).toList();
    }

    public static boolean isActionsChannel(String channelName) {
        return suffixes().anyMatch(channelName::contains);
    }

    public static boolean isActionsChannelOf(String gameName, String channelName) {
        return inAnyLanguage(gameName).stream().anyMatch(channelName::equalsIgnoreCase);
    }

    public static String gameNameOf(String actionsChannelName) {
        return suffixes().reduce(actionsChannelName, (name, suffix) -> name.replace(suffix, ""));
    }

    private static Stream<String> suffixes() {
        return Arrays.stream(DiscordLanguageConstants.values())
                .map(constants -> constants.names().actionsChannelSuffix());
    }
}
