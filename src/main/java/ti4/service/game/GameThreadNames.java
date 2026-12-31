package ti4.service.game;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.DiscordLanguageConstants.ThreadNames;
import ti4.discord.utility.DiscordThreadUtility;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;

@UtilityClass
public class GameThreadNames {

    public static ThreadNames in(SupportedLanguage language) {
        return DiscordLanguageConstants.orEnglish(language).threadNames();
    }

    public static Stream<String> inAnyLanguage(Function<ThreadNames, String> name) {
        return Arrays.stream(DiscordLanguageConstants.values())
                .map(DiscordLanguageConstants::threadNames)
                .map(name);
    }

    public static String botMap(String gameName, SupportedLanguage language) {
        return gameName + in(language).botMapSuffix();
    }

    public static String botMapMention(SupportedLanguage language) {
        return "`#" + StringUtils.removeStart(in(language).botMapSuffix(), "-") + "`";
    }

    public static boolean isBotMap(String threadName) {
        return inAnyLanguage(ThreadNames::botMapSuffix).anyMatch(threadName::endsWith);
    }

    public static boolean isBotMapOf(String gameName, String threadName) {
        return inAnyLanguage(ThreadNames::botMapSuffix)
                .anyMatch(suffix -> threadName.equalsIgnoreCase(gameName + suffix));
    }

    public static String cardsInfo(Game game, String userName) {
        String prefix = in(Lang.of(game)).cardsInfoPrefix();
        return playerThread(game, prefix, userName);
    }

    public static boolean isCardsInfo(String threadName) {
        return inAnyLanguage(ThreadNames::cardsInfoPrefix).anyMatch(prefix -> Strings.CI.contains(threadName, prefix));
    }

    public static boolean isCardsInfoOf(String gameName, String threadName) {
        return inAnyLanguage(ThreadNames::cardsInfoPrefix).anyMatch(prefix -> threadName.contains(prefix + gameName));
    }

    public static boolean isFogCardsInfo(String threadName) {
        return inAnyLanguage(ThreadNames::cardsInfoPrefix)
                .map(GameThreadNames::fogInfix)
                .anyMatch(threadName::contains);
    }

    public static String draftBag(Game game, String userName) {
        ThreadNames names = in(Lang.of(game));
        return game.isFowMode()
                ? fogPlayerThread(game, names.fogDraftBagInfix(), userName)
                : names.draftBagPrefix() + game.getName() + "-" + userName;
    }

    public static boolean isDraftBag(String threadName) {
        return inAnyLanguage(ThreadNames::draftBagPrefix).anyMatch(threadName::contains);
    }

    public static String undoLog(Game game) {
        return game.getName() + in(Lang.of(game)).undoLogSuffix();
    }

    public static boolean isUndoLog(String threadName) {
        return inAnyLanguage(ThreadNames::undoLogSuffix).anyMatch(threadName::endsWith);
    }

    public static boolean isNewPlayers(String threadName) {
        return inAnyLanguage(ThreadNames::newPlayers).anyMatch(threadName::equalsIgnoreCase);
    }

    public static String withoutPrefix(String channelName) {
        return Stream.concat(inAnyLanguage(ThreadNames::cardsInfoPrefix), inAnyLanguage(ThreadNames::draftBagPrefix))
                .reduce(channelName, (name, prefix) -> name.replace(prefix, ""));
    }

    private static String playerThread(Game game, String prefix, String userName) {
        return DiscordThreadUtility.fitThreadName(
                game.isFowMode()
                        ? fogPlayerThread(game, fogInfix(prefix), userName)
                        : prefix + game.getName() + "-" + userName);
    }

    private static String fogPlayerThread(Game game, String infix, String userName) {
        return game.getName() + infix + userName + Constants.PRIVATE_CHANNEL;
    }

    private static String fogInfix(String prefix) {
        return "-" + prefix.toLowerCase(Locale.ROOT).replace(' ', '-');
    }
}
