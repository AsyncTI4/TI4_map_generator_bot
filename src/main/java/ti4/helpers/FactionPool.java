package ti4.helpers;

import java.util.List;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.FactionModel;
import ti4.model.Source.ComponentSource;

@UtilityClass
public class FactionPool {

    public static boolean isInPool(Game game, ComponentSource source) {
        if (source == ComponentSource.twilights_fall) return false;
        if (source.isOfficial()) return true;
        if (source == ComponentSource.ds && game.isDiscordantStarsMode()) return true;
        if (source == ComponentSource.blue_reverie && game.isBlueReverieMode()) return true;
        if (draftSources(game).contains(source)) return true;
        return game.getRealPlayers().stream()
                .map(Player::getFactionModel)
                .filter(Objects::nonNull)
                .map(FactionModel::getSource)
                .anyMatch(source::equals);
    }

    private static List<ComponentSource> draftSources(Game game) {
        if (game.getDraftSystemSettingsUnsafe() != null || game.getDraftSystemSettingsJson() != null) {
            return game.initializeDraftSystemSettings().getSourceSettings().getFactionSources();
        }
        if (game.getMiltySettingsUnsafe() != null || game.getMiltyJson() != null) {
            return game.initializeMiltySettings().getSourceSettings().getFactionSources();
        }
        return List.of();
    }
}
