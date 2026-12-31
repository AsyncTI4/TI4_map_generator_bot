package ti4.service.tactical.movement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.tactical.MoveAbilityButton;
import ti4.service.tactical.MoveContext;

public final class DominusOrbButton implements MoveAbilityButton {
    public boolean enabled(MoveContext ctx) {
        return ctx.player.hasRelic("dominusorb");
    }

    public List<Button> build(MoveContext ctx) {
        return List.of(Buttons.gray(
                "dominusOrb", Msg.of("tactical.ability.dominusOrb.button"), Lang.of(ctx.player), ExploreEmojis.Relic));
    }
}
