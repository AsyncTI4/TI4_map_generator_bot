package ti4.service.tactical.movement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.helpers.FoWHelper;
import ti4.i18n.Msg;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tactical.MoveAbilityButton;
import ti4.service.tactical.MoveContext;
import ti4.service.tactical.TacticalMessages;

public final class AetherstreamButton implements MoveAbilityButton {
    public boolean enabled(MoveContext ctx) {
        return ctx.player.hasTech("as") && FoWHelper.isTileAdjacentToAnAnomaly(ctx.game, ctx.activeSystem, ctx.player);
    }

    public List<Button> build(MoveContext ctx) {
        return List.of(Buttons.gray(
                "declareUse_Aetherstream",
                Msg.of("tactical.ability.aetherstream.button"),
                TacticalMessages.lang(ctx.player),
                FactionEmojis.Empyrean));
    }
}
