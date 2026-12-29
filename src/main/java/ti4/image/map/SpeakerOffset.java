package ti4.image.map;

import java.awt.image.BufferedImage;
import javax.annotation.Nullable;
import ti4.game.Player;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.MegagameGroupTokens;
import ti4.service.megagame.MegagameGroupService;

final class SpeakerOffset {

    private SpeakerOffset() {}

    static int of(Player player) {
        return player.isSpeaker() || isGroupSpeaker(player) ? 30 : 0;
    }

    private static boolean isGroupSpeaker(Player player) {
        return !player.isSpeaker()
                && MegagameGroupService.isActive(player.getGame())
                && MegagameGroupService.isGroupSpeaker(player.getGame(), player);
    }

    @Nullable
    static BufferedImage groupSpeakerToken(Player player, SupportedLanguage language) {
        if (!isGroupSpeaker(player)) {
            return null;
        }
        return MegagameGroupTokens.speakerToken(MegagameGroupService.groupOf(player.getGame(), player), language);
    }
}
