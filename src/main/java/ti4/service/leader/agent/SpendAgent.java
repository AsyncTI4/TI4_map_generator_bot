package ti4.service.leader.agent;

import ti4.game.Player;
import ti4.i18n.Msg;

public abstract class SpendAgent extends TargetedAgent {

    protected SpendAgent(String agentId, String displayName) {
        super(agentId, displayName);
    }

    @Override
    public Msg exhaustAnnouncement(AgentUse<Player> use) {
        return Msg.of("common.agent.exhaustedForUseOn")
                .with("agent", use.agentName())
                .with("target", use.payload().getRepresentationNoPing());
    }
}
