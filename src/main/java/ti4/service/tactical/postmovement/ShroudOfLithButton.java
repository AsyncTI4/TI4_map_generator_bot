package ti4.service.tactical.postmovement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tactical.PostMovementAbilityButton;
import ti4.service.tactical.PostMovementButtonContext;

public final class ShroudOfLithButton implements PostMovementAbilityButton {
    public boolean enabled(PostMovementButtonContext ctx) {
        return ctx.player().hasAbility("shroud_of_lith")
                && ButtonHelperFactionSpecific.getKolleccReleaseButtons(ctx.player(), ctx.game())
                                .size()
                        > 1;
    }

    public List<Button> build(PostMovementButtonContext ctx) {
        return List.of(
                Buttons.blue(
                        "shroudOfLithStart",
                        Msg.of("tactical.shroudOfLithButton.useShroudLith.button"),
                        Lang.of(ctx.game()),
                        FactionEmojis.kollecc),
                Buttons.gray(
                        "refreshLandingButtons",
                        Msg.of("tactical.shroudOfLithButton.refreshLandingButtons.button"),
                        Lang.of(ctx.game()),
                        FactionEmojis.kollecc));
    }
}
