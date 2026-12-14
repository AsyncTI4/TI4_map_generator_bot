package ti4.service.tactical.postmovement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.i18n.Msg;
import ti4.service.emoji.MiscEmojis;
import ti4.service.planet.AsgardLegendaryService;
import ti4.service.tactical.PostMovementAbilityButton;
import ti4.service.tactical.PostMovementButtonContext;
import ti4.service.tactical.TacticalMessages;

public final class RiftUsedButton implements PostMovementAbilityButton {
    public boolean enabled(PostMovementButtonContext ctx) {
        return !ctx.game().getStoredValue("possiblyUsedRift").isEmpty()
                && !AsgardLegendaryService.isBifrostBridgeActive(ctx.game(), ctx.player());
    }

    public List<Button> build(PostMovementButtonContext ctx) {
        return List.of(Buttons.green(
                ctx.player().factionButtonChecker() + "getRiftButtons_"
                        + ctx.tile().getPosition(),
                Msg.of("tactical.move.gravityRift.button"),
                TacticalMessages.lang(ctx.player()),
                MiscEmojis.GravityRift));
    }
}
