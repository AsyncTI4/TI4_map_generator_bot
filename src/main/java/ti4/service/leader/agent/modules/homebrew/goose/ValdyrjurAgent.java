package ti4.service.leader.agent.modules.homebrew.goose;

import java.util.Optional;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentUse;
import ti4.service.leader.agent.TargetedAgent;
import ti4.service.unit.HallowedService;

public final class ValdyrjurAgent extends TargetedAgent {

    private static final String ID = "valdyrjuragent";

    public ValdyrjurAgent() {
        super(ID, "Sigrun, the Weaver");
    }

    @Override
    public Optional<String> unusableReason(Game game, Player user, Player target) {
        if (activeSystem(game).isEmpty()) {
            return Optional.of("There is no active system");
        }
        return Optional.empty();
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        Player target = use.payload();
        return AgentOutcome.offer(
                Message.addressedTo(
                        target,
                        ", please choose the ship that should be Hallowed.",
                        HallowedService.getHallowShipButtons(
                                target, use.game(), activeSystem(use.game()).orElseThrow())),
                use.noteToUser(target, " has no ships that can be Hallowed in the active system."));
    }
}
