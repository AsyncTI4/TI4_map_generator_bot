package ti4.service.game;

import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.helpers.Constants;
import ti4.i18n.SupportedLanguage;

@UtilityClass
public class ActionsChannelNames {

    private static final String ENGLISH_SUFFIX = "-actions";
    private static final String RUSSIAN_SUFFIX = "-действия";
    private static final List<String> SUFFIXES = List.of(ENGLISH_SUFFIX, RUSSIAN_SUFFIX);

    public static String forGame(String gameName, SupportedLanguage language) {
        return gameName + (language == SupportedLanguage.RU ? RUSSIAN_SUFFIX : ENGLISH_SUFFIX);
    }

    public static List<String> inAnyLanguage(String gameName) {
        return SUFFIXES.stream().map(suffix -> gameName + suffix).toList();
    }

    public static boolean isActionsChannel(String channelName) {
        return SUFFIXES.stream().anyMatch(channelName::contains);
    }

    public static boolean isActionsChannelOf(String gameName, String channelName) {
        return inAnyLanguage(gameName).stream().anyMatch(channelName::equalsIgnoreCase);
    }

    public static String botMapThreadName(String actionsChannelName) {
        String gameName = actionsChannelName;
        for (String suffix : SUFFIXES) {
            gameName = gameName.replace(suffix, "");
        }
        return gameName + Constants.BOT_CHANNEL_SUFFIX;
    }
}
