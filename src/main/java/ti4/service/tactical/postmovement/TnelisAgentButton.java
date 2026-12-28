package ti4.service.tactical.postmovement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.service.combat.BombardmentService;
import ti4.service.leader.agent.modules.homebrew.TnelisAgent;
import ti4.service.tactical.PostMovementAbilityButton;
import ti4.service.tactical.PostMovementButtonContext;

public final class TnelisAgentButton implements PostMovementAbilityButton {
    public boolean enabled(PostMovementButtonContext ctx) {
        return ctx.player().hasUnexhaustedLeader("tnelisagent")
                && !TnelisAgent.shipsWithAntiFighterBarrage(ctx.player(), ctx.tile())
                        .isEmpty()
                && !BombardmentService.getBombardablePlanets(ctx.player(), ctx.game(), ctx.tile())
                        .isEmpty();
    }

    public List<Button> build(PostMovementButtonContext ctx) {
        return List.of(TnelisAgent.button(ctx.player()));
    }
}
