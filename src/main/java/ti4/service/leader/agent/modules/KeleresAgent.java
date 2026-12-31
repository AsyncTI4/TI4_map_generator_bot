package ti4.service.leader.agent.modules;

import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentUse;
import ti4.service.leader.agent.SelfOrTargetedAgent;

public final class KeleresAgent extends SelfOrTargetedAgent {

    static final String ID = "keleresagent";
    static final String TARGET_KEY = "keleresAgentTarget";

    public KeleresAgent() {
        super(ID, "Xander Alexin Victori III, the Keleres");
    }

    @Override
    public Msg exhaustAnnouncement(AgentUse<Player> use) {
        boolean self = use.payload() == use.user();
        return Msg.of("leader.keleres.exhausted")
                .with("agent", use.agentName())
                .with("self", Arg.yesNo(self))
                .with("target", self ? "" : use.payload().getRepresentationNoPing());
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        Player target = use.payload();
        if (target != use.user()) {
            use.game().setStoredValue(TARGET_KEY, target.getFaction());
        }
        return AgentOutcome.none();
    }
}
