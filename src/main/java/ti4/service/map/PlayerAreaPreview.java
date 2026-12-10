package ti4.service.map;

import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.image.map.PlayerAreaOverride;
import ti4.settings.users.FogViewSettings;
import ti4.settings.users.PlayerAreaStyle;

@UtilityClass
public class PlayerAreaPreview {

    public static final String BUTTON_PREFIX = "showGamePreview";
    private static final Set<String> TESTER_IDS = Set.of("153955721774497792");

    public static boolean isOffered(Game game, String userId) {
        return !game.isFowMode() && TESTER_IDS.contains(userId);
    }

    public static PlayerAreaOverride overrideFor(String userId) {
        FogViewSettings.Prefs prefs = FogViewSettings.of(userId);
        PlayerAreaStyle style =
                prefs.areaStyle() == PlayerAreaStyle.ORIGINAL ? PlayerAreaStyle.EMOJI : prefs.areaStyle();
        return new PlayerAreaOverride(style, prefs.areaLayout());
    }
}
