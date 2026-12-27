package ti4.service.combat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.Strings;
import ti4.discord.DiscordLanguageConstants.ThreadNames;
import ti4.discord.utility.DiscordThreadUtility;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.service.game.GameThreadNames;
import ti4.service.strategycard.StrategyCardThreads;

@UtilityClass
public class CombatThreadNames {

    private static final String BENEDICTION = "-benediction";
    private static final String VERSUS = anyOf(GameThreadNames.inAnyLanguage(ThreadNames::versus));
    private static final Pattern SYSTEM_POSITION =
            Pattern.compile(anyOf(GameThreadNames.inAnyLanguage(ThreadNames::system))
                    + "([^-]+)"
                    + anyOf(GameThreadNames.inAnyLanguage(ThreadNames::turn)));
    private static final Pattern OPPONENTS = Pattern.compile("-([^-]+)" + VERSUS + "([^-]+)");

    public record Opponents(String first, String second) {}

    public static String of(
            Game game, Player player1, @Nullable Player player2, Tile tile, @Nullable String specialCombatSuffix) {
        boolean fog = game.isFowMode();
        return of(
                game.getName(),
                game.getRound(),
                tile.getPosition(),
                player1.getInRoundTurnCount(),
                fog,
                seatName(game, player1),
                player2 == null ? null : seatName(game, player2),
                specialCombatSuffix,
                Lang.of(game));
    }

    static String of(
            String gameName,
            int round,
            String position,
            int turnCount,
            boolean fog,
            String seat1Name,
            @Nullable String seat2Name,
            @Nullable String specialCombatSuffix,
            SupportedLanguage language) {
        ThreadNames names = GameThreadNames.in(language);
        StringBuilder sb = new StringBuilder();
        sb.append(gameName)
                .append(StrategyCardThreads.roundMarker(round, language))
                .append(names.system())
                .append(position)
                .append(names.turn())
                .append(turnCount)
                .append("-")
                .append(seat1Name);
        if (seat2Name != null) {
            sb.append(names.versus()).append(seat2Name);
        }
        if (specialCombatSuffix != null) {
            sb.append(BENEDICTION.equals(specialCombatSuffix) ? names.benediction() : specialCombatSuffix);
        }
        if (fog) {
            sb.append(Constants.PRIVATE_CHANNEL);
        }
        return DiscordThreadUtility.fitThreadName(sb.toString());
    }

    public static String seatName(Game game, Player player) {
        if (game.isFowMode()) return player.getColor();
        String faction = player.getFaction();
        return Mapper.getLocalizedText().shortName(ModelType.FACTION, faction, faction, Lang.of(game));
    }

    public static boolean isCombatThread(String threadName) {
        return GameThreadNames.inAnyLanguage(ThreadNames::versus)
                .anyMatch(versus -> Strings.CI.contains(threadName, versus));
    }

    public static boolean isFogCombatThread(String threadName) {
        return isCombatThread(threadName) && threadName.contains(Constants.PRIVATE_CHANNEL);
    }

    public static boolean isBenediction(String threadName) {
        return GameThreadNames.inAnyLanguage(ThreadNames::benediction)
                .anyMatch(benediction -> Strings.CI.contains(threadName, benediction));
    }

    @Nullable
    public static String systemPosition(String threadName) {
        Matcher matcher = SYSTEM_POSITION.matcher(threadName);
        return matcher.find() ? matcher.group(1) : null;
    }

    @Nullable
    public static Opponents opponents(String threadName) {
        Matcher matcher = OPPONENTS.matcher(threadName);
        return matcher.find() ? new Opponents(matcher.group(1), matcher.group(2)) : null;
    }

    private static String anyOf(Stream<String> words) {
        return words.map(Pattern::quote).collect(Collectors.joining("|", "(?:", ")"));
    }
}
