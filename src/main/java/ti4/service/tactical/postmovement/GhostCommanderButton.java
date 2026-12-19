package ti4.service.tactical.postmovement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.i18n.Msg;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tactical.PostMovementAbilityButton;
import ti4.service.tactical.PostMovementButtonContext;

public final class GhostCommanderButton implements PostMovementAbilityButton {
    public boolean enabled(PostMovementButtonContext ctx) {
        return ctx.game().playerHasLeaderUnlockedOrAlliance(ctx.player(), "ghostcommander")
                || ctx.player().hasUnit("tk-iffsupportwing");
    }

    public List<Button> build(PostMovementButtonContext ctx) {
        return List.of(Buttons.blue(
                ctx.player().factionButtonChecker() + "placeGhostCommanderFF_"
                        + ctx.tile().getPosition(),
                Msg.of("common.commanders.creuss.place.button").build(ctx.game()),
                FactionEmojis.Ghost));
    }
}
