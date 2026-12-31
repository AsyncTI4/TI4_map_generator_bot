package ti4.service.leader.agent.modules;

import net.dv8tion.jda.api.components.buttons.Button;
import ti4.game.Player;
import ti4.helpers.ButtonHelperStats;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentUse;
import ti4.service.leader.agent.PlayerPickerAgent;

public final class HacanAgent extends PlayerPickerAgent {

    static final String ID = "hacanagent";
    private static final int COMMODITIES_FOR_THE_HACAN = 2;

    public HacanAgent() {
        super(ID, "Carth of Golden Sands, the Hacan");
    }

    public static Button button(Player hacan) {
        return useButton(hacan, ID, "Hacan Agent", FactionEmojis.Hacan);
    }

    @Override
    protected AgentOutcome resolveFor(AgentUse<Player> use) {
        Player hacan = use.user();
        Player target = use.payload();
        if (target == hacan) {
            return gainCommodities(use, hacan);
        }
        ButtonHelperStats.replenishComms(use.event(), use.game(), target, true);
        return AgentOutcome.of(
                Message.addressedTo(target, Msg.of("leader.hacan.replenished").with("agent", use.agentNameFor(target))),
                Message.plain(
                        hacan,
                        Msg.of("leader.hacan.replenishedNote")
                                .withPlayer(hacan, PlayerForm.FACTION_EMOJI_OR_COLOR)
                                .with("target", Arg.player(target, PlayerForm.FACTION_EMOJI_OR_COLOR))
                                .build(hacan)));
    }

    private static AgentOutcome gainCommodities(AgentUse<Player> use, Player hacan) {
        int before = hacan.getCommodities();
        ButtonHelperStats.gainComms(use.event(), use.game(), hacan, COMMODITIES_FOR_THE_HACAN, false, true);
        int gained = hacan.getCommodities() - before;
        return AgentOutcome.of(Message.addressedTo(
                hacan,
                Msg.of("leader.hacan.gained")
                        .with("count", gained)
                        .with("before", before)
                        .with("after", hacan.getCommoditiesRepresentation())));
    }
}
