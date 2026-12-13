package ti4.i18n;

import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.settings.GlobalSettings.ImplementedSettings;

public final class LanguageChangePolicy {

    private LanguageChangePolicy() {}

    public static boolean pseudoAllowed() {
        return ImplementedSettings.DEBUG.getAsBoolean(false);
    }

    // TODO: relax to any time once 0A-9 makes text-as-logic language independent
    public static boolean canChange(@Nullable Game game) {
        if (game == null || game.getRound() != 1) {
            return false;
        }
        return game.getPlayers().values().stream()
                .allMatch(player -> player.getSCs().isEmpty());
    }
}
