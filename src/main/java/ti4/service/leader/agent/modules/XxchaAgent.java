package ti4.service.leader.agent.modules;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.i18n.Msg;
import ti4.service.fow.BlindSelectionService;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentUse;
import ti4.service.leader.agent.TargetedAgent;

public final class XxchaAgent extends TargetedAgent {

    static final String ID = "xxchaagent";
    private static final String READY_STEP = "khraskHeroStep4Ready_";

    public XxchaAgent() {
        super(ID, "Ggrocuto Rinn, the Xxcha");
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        Player xxcha = use.user();
        if (use.game().isFowMode() && !use.viaYssaril()) {
            return AgentOutcome.of(Message.addressedTo(
                    xxcha, Msg.of("common.agent.xxcha.choose"), fogSafePlanetButtons(use.game(), xxcha)));
        }
        // TODO: fog leak - a Yssaril copy still lists the target's exhausted planets; Blind Target ids cannot carry the
        // ~cc copy flag.
        Player planetOwner = use.payload();
        List<Button> planets = planetOwner.getExhaustedPlanets().stream()
                .map(planet -> Buttons.gray(
                        ownedStepId(xxcha, READY_STEP + planetOwner.getFaction() + "_" + planet, use.viaYssaril()),
                        Helper.getPlanetRepresentation(planet, use.game())))
                .toList();
        return AgentOutcome.offer(
                Message.addressedTo(xxcha, Msg.of("common.agent.xxcha.choose"), planets),
                Message.addressedTo(xxcha, Msg.of("common.agent.xxcha.none")));
    }

    private static List<Button> fogSafePlanetButtons(Game game, Player xxcha) {
        PlanetTargetSpec spec = PlanetTargetSpec.of(READY_STEP + BlindSelectionService.TBD_FACTION);
        return PlanetTargetService.targetButtons(game, xxcha, spec, List.of());
    }
}
