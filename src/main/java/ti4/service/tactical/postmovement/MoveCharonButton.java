package ti4.service.tactical.postmovement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.i18n.Msg;
import ti4.model.UnitModel;
import ti4.service.emoji.MiscEmojis;
import ti4.service.tactical.PostMovementAbilityButton;
import ti4.service.tactical.PostMovementButtonContext;
import ti4.service.tactical.TacticalMessages;

public final class MoveCharonButton implements PostMovementAbilityButton {
    @Override
    public boolean enabled(PostMovementButtonContext ctx) {
        return ctx.player().getPlanets().contains("charontoken")
                && ctx.game().getTileFromPlanet("charontoken") != null
                && ctx.game().getTileFromPlanet("charontoken") != ctx.tile()
                && !ctx.tile().isHomeSystem(ctx.game())
                && ctx.tile().containsPlayersUnitsWithModelCondition(ctx.player(), UnitModel::getIsShip);
    }

    @Override
    public List<Button> build(PostMovementButtonContext ctx) {
        return List.of(Buttons.blue(
                ctx.player().factionButtonChecker() + "moveCharon_" + ctx.game().getActiveSystem(),
                Msg.of("tactical.ability.moveCharon.button"),
                TacticalMessages.lang(ctx.player()),
                MiscEmojis.LegendaryPlanet));
    }
}
