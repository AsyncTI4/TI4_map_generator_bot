package ti4.service.leader.agent.modules;

import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentUse;
import ti4.service.leader.agent.TargetedAgent;

public abstract class NextRollAgent extends TargetedAgent {

    NextRollAgent(String agentId, String displayName) {
        super(agentId, displayName);
    }

    public static AgentOutcome promiseOnNextRoll(AgentUse<Player> use, String storedKey) {
        Player target = use.payload();
        use.game().setCurrentReacts(storedKey, target.getFaction());
        return AgentOutcome.of(Message.plain(
                use.user(),
                Msg.of("leader.receiveNextRoll")
                        .with("target", Arg.player(target, PlayerForm.FACTION_EMOJI_OR_COLOR))
                        .with("agent", use.agentName())
                        .build(use.user())));
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        return promiseOnNextRoll(use, agentId());
    }
}
