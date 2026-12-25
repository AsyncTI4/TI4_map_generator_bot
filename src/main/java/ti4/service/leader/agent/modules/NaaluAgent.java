package ti4.service.leader.agent.modules;

import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentUse;
import ti4.service.leader.agent.TargetedAgent;

public final class NaaluAgent extends TargetedAgent {

    static final String ID = "naaluagent";

    public NaaluAgent() {
        super(ID, "Z'eu, the Naalu");
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        Game game = use.game();
        Player actor = use.payload();
        game.setNaaluAgent(true);
        return AgentOutcome.of(Message.addressedTo(
                actor,
                Msg.of("leader.naalu.tactical")
                        .with("agent", use.agentNameFor(actor))
                        .with("fog", Arg.yesNo(game.isFowMode())),
                ButtonHelper.getPossibleRings(actor, game)));
    }
}
