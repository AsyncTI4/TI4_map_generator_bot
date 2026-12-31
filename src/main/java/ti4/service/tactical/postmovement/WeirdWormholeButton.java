package ti4.service.tactical.postmovement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.i18n.Msg;
import ti4.service.emoji.MiscEmojis;
import ti4.service.tactical.PostMovementAbilityButton;
import ti4.service.tactical.PostMovementButtonContext;

public final class WeirdWormholeButton implements PostMovementAbilityButton {
    public boolean enabled(PostMovementButtonContext ctx) {
        return ctx.game().isWeirdWormholesMode();
    }

    public List<Button> build(PostMovementButtonContext ctx) {
        return List.of(Buttons.green(
                ctx.player().factionButtonChecker() + "getWeirdWormholeButtons_"
                        + ctx.tile().getPosition(),
                Msg.of("common.wormhole.moved.button").build(ctx.game()),
                MiscEmojis.WHalpha));
    }
}
