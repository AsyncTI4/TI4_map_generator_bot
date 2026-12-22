package ti4.service.tech;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.leader.agent.AgentLifecycle;

@UtilityClass
public class TemporalCommandSuiteService {

    private static final int MAX_LABEL_LENGTH = 80;

    public static String label(Game game, String agentName) {
        String label = readyLabel(game, agentName, game.isTwilightsFallMode());
        if (label.length() <= MAX_LABEL_LENGTH) return label;
        return StringUtils.abbreviate(
                readyLabel(game, StringUtils.removeEnd(agentName, "/Yssaril agent"), false), MAX_LABEL_LENGTH);
    }

    private static String readyLabel(Game game, String agent, boolean token) {
        return Msg.of("tech.tcs.ready.button")
                .with("agent", agent)
                .with("token", token ? "yes" : "no")
                .build(game);
    }

    public static void offer(Game game, Player agentHolder, String agentId, boolean viaYssaril) {
        for (Player p2 : game.getRealPlayers()) {
            if (!p2.hasTech("tcs") || p2.getExhaustedTechs().contains("tcs")) {
                continue;
            }
            List<Button> buttons = new ArrayList<>();
            String agentName = AgentLifecycle.agentNameShownTo(game, p2, agentHolder, agentId, viaYssaril);
            boolean token = game.isTwilightsFallMode();
            String prefix = token ? "useTCS_" : "exhaustTCS_";
            buttons.add(Buttons.green(
                    p2.factionButtonChecker() + prefix + agentId + "_" + agentHolder.getFaction(),
                    label(game, agentName)));
            String msg = Msg.of("tech.tcs.offer")
                    .withPlayer(p2, PlayerForm.REPRESENTATION_NO_PING)
                    .with("agent", agentName)
                    .with("tech", Arg.model(ModelType.TECHNOLOGY, "tcs"))
                    .with("token", token ? "yes" : "no")
                    .build(p2);
            buttons.add(Buttons.red(
                    p2.factionButtonChecker() + "deleteButtons", Msg.of("common.decline.button"), Lang.of(p2)));
            MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg, buttons);
        }
    }
}
