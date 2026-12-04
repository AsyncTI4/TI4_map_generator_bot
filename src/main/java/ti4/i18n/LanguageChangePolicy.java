package ti4.i18n;

import javax.annotation.Nullable;
import ti4.game.Game;

public final class LanguageChangePolicy {

    private LanguageChangePolicy() {}

    // TODO: relax to any time once 0A-9 makes text-as-logic language independent
    public static boolean canChange(@Nullable Game game) {
        if (game == null || game.getRound() != 1) {
            return false;
        }
        return game.getPlayers().values().stream()
                .allMatch(player -> player.getSCs().isEmpty());
    }
}
