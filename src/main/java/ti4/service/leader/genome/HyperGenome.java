package ti4.service.leader.genome;

import java.util.Optional;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentTargets;
import ti4.service.leader.agent.AgentUse;

public final class HyperGenome extends Genome<Player> {

    static final String ID = "hyperagent";

    public HyperGenome() {
        super(ID, "Hyper Genome");
    }

    @Override
    public Optional<Player> decode(Game game, Player user, String payload) {
        return AgentTargets.player(game, payload);
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        Player user = use.user();
        Player target = use.payload();
        boolean fog = use.game().isFowMode();
        boolean takesTradeGood = target.getTg() > 0;

        Msg userMessage = Msg.of("tf.hyperGenome.userDrew")
                .with("scheming", Arg.yesNo(user.hasAbility("scheming")))
                .with("tookTg", Arg.yesNo(takesTradeGood))
                .with("target", Arg.player(target, PlayerForm.FACTION_EMOJI_OR_COLOR));
        Msg targetMessage = Msg.of("tf.hyperGenome.targetDrew")
                .with("scheming", Arg.yesNo(target.hasAbility("scheming")))
                .with("fog", Arg.yesNo(fog))
                .with("gaveTg", Arg.yesNo(takesTradeGood))
                .with("user", fog ? Msg.EMPTY : Arg.player(user, PlayerForm.FACTION_EMOJI_OR_COLOR));
        if (takesTradeGood) {
            target.setTg(target.getTg() - 1);
            user.gainTG(1, true);
        }

        ActionCardHelper.drawActionCardsSilent(user, 1);
        ActionCardHelper.drawActionCardsSilent(target, 1);
        return AgentOutcome.of(Message.addressedTo(user, userMessage), Message.addressedTo(target, targetMessage));
    }
}
