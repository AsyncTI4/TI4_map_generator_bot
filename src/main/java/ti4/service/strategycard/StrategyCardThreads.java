package ti4.service.strategycard;

import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.Strings;
import ti4.discord.DiscordLanguageConstants.ThreadNames;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.model.StrategyCardModel;
import ti4.model.StrategyCardSetModel;
import ti4.service.game.GameThreadNames;

@UtilityClass
public class StrategyCardThreads {

    public static String roundMarker(int round, SupportedLanguage language) {
        return GameThreadNames.in(language).round() + round;
    }

    public static boolean isRoundThread(String threadName) {
        return GameThreadNames.inAnyLanguage(ThreadNames::round).anyMatch(threadName::contains);
    }

    public static String roundPrefix(String gameName, int round, SupportedLanguage language) {
        return gameName + roundMarker(round, language) + "-";
    }

    public static String roundPrefix(Game game) {
        return roundPrefix(game.getName(), game.getRound(), Lang.of(game));
    }

    public static String threadName(Game game, StrategyCardModel scModel) {
        return threadName(game, game.getRound(), scModel);
    }

    public static String threadName(Game game, int round, StrategyCardModel scModel) {
        SupportedLanguage language = Lang.of(game);
        return roundPrefix(game.getName(), round, language) + scModel.localizedName(language);
    }

    public static String threadName(Game game, String englishScKey) {
        return findModel(game, englishScKey)
                .map(scModel -> threadName(game, scModel))
                .orElseGet(() -> roundPrefix(game) + englishScKey);
    }

    private static Optional<StrategyCardModel> findModel(Game game, String englishScKey) {
        return Optional.ofNullable(game.getStrategyCardSet()).flatMap(set -> findModel(set, englishScKey));
    }

    private static Optional<StrategyCardModel> findModel(StrategyCardSetModel set, String englishScKey) {
        return set.getStrategyCardModelByName(englishScKey)
                .or(() -> set.getStrategyCardModels().stream()
                        .filter(scModel -> Strings.CI.startsWith(englishThreadKey(scModel), englishScKey))
                        .findFirst());
    }

    public static String englishThreadKey(StrategyCardModel scModel) {
        return scModel.getName();
    }
}
