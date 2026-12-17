package ti4.service.leader.agent.modules.homebrew;

import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionLeaderHandler;
import ti4.game.Player;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentUse;
import ti4.service.leader.agent.UntargetedAgent;

public final class ZephyrionAgent extends UntargetedAgent {

    static final String ID = "zephyrionagent";

    public ZephyrionAgent() {
        super(ID, "Rhino the Adventurer, the Zephyrion");
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        Player zephyrion = use.user();
        return AgentOutcome.offer(
                Message.addressedTo(
                        zephyrion,
                        ", choose the ship type whose owner may destroy 1 of those ships or take another bounty token.",
                        ZephyrionLeaderHandler.bountyOfferButtons(use.game(), zephyrion)),
                Message.addressedTo(zephyrion, " has no bountied ships to target."));
    }
}
