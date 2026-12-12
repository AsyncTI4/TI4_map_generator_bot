package ti4.service.tournament;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.commons.lang3.StringUtils;
import ti4.executors.ExecutionLockManager;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.spring.service.tournament.Tournament;

public record TournamentExistingGame(String name, boolean fog, List<String> playerIds, String gameMasterId) {

    public static TournamentExistingGame find(String typedName) {
        String name = resolveName(typedName);
        if (name == null) return null;
        AtomicReference<TournamentExistingGame> found = new AtomicReference<>();
        ExecutionLockManager.wrapWithLockAndRelease(name, ExecutionLockType.READ, () -> {
                    Game game = GameManager.getManagedGame(name).getGame();
                    if (game != null) found.set(of(game));
                })
                .run();
        return found.get();
    }

    private static String resolveName(String typedName) {
        String trimmed = StringUtils.trimToEmpty(typedName);
        if (trimmed.isEmpty()) return null;
        if (GameManager.isValid(trimmed)) return trimmed;
        String lower = trimmed.toLowerCase(Locale.ROOT);
        return GameManager.isValid(lower) ? lower : null;
    }

    static TournamentExistingGame of(Game game) {
        List<Player> gameMasters = game.isFowMode() ? game.getPlayersWithGMRole() : List.of();
        List<String> players = game.getPlayers().values().stream()
                .filter(player -> !player.isDummy() && !player.isNpc())
                .filter(player -> !gameMasters.contains(player))
                .map(Player::getUserID)
                .toList();
        String gameMaster =
                gameMasters.isEmpty() ? null : gameMasters.getFirst().getUserID();
        return new TournamentExistingGame(game.getName(), game.isFowMode(), players, gameMaster);
    }

    public static Integer groupFromName(Tournament tournament, String gameName) {
        if (!TournamentGameNames.usesCustomNames(tournament)) return null;
        String prefix = tournament.getGameNamePrefix();
        if (!gameName.startsWith(prefix)) return null;
        String number = gameName.substring(prefix.length());
        if (number.isEmpty() || number.length() > 4 || !StringUtils.isNumeric(number)) return null;
        int group = Integer.parseInt(number);
        return group > 0 ? group : null;
    }
}
