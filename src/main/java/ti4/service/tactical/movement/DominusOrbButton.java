package ti4.service.tactical.movement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.i18n.Msg;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.tactical.MoveAbilityButton;
import ti4.service.tactical.MoveContext;
import ti4.service.tactical.TacticalMessages;

public final class DominusOrbButton implements MoveAbilityButton {
    public boolean enabled(MoveContext ctx) {
        return ctx.player.hasRelic("dominusorb");
    }

    public List<Button> build(MoveContext ctx) {
        return List.of(Buttons.gray(
                "dominusOrb",
                Msg.of("tactical.ability.dominusOrb.button"),
                TacticalMessages.lang(ctx.player),
                ExploreEmojis.Relic));
    }
}
