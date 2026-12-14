package ti4.service.tactical.postmovement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tactical.PostMovementAbilityButton;
import ti4.service.tactical.PostMovementButtonContext;
import ti4.service.tactical.TacticalMessages;
import ti4.service.unit.CheckUnitContainmentService;

public final class MoveAvernusButton implements PostMovementAbilityButton {
    public boolean enabled(PostMovementButtonContext ctx) {
        return ctx.player().hasUnlockedBreakthrough("muaatbt")
                && CheckUnitContainmentService.getTilesContainingPlayersUnits(ctx.game(), ctx.player(), UnitType.Warsun)
                        .contains(ctx.tile());
    }

    public List<Button> build(PostMovementButtonContext ctx) {
        return List.of(Buttons.blue(
                ctx.player().factionButtonChecker() + "moveAvernus_"
                        + ctx.game().getActiveSystem(),
                Msg.of("tactical.ability.moveAvernus.button"),
                TacticalMessages.lang(ctx.player()),
                FactionEmojis.Muaat));
    }
}
