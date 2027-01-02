package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.leader.ExhaustLeaderService;
import ti4.service.leader.RefreshLeaderService;

@UtilityClass
class SimulacrumAcd2ButtonHandler {

    @ButtonHandler("resolveSimulacrum")
    public static void resolveSimulacrum(Player player, Game game, ButtonInteractionEvent event) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            for (String leaderID : p2.getLeaderIDs()) {
                var leaderModel = Mapper.getLeader(leaderID);
                if (leaderModel == null || !"agent".equals(leaderModel.getType())) {
                    continue;
                }

                Leader agent = p2.getLeader(leaderID).orElse(null);
                if (agent == null) {
                    continue;
                }

                buttons.add(Buttons.gray(
                        "simulacrumToggleAgent_" + p2.getFaction() + "_" + leaderID,
                        Msg.of("faction.thundersParadox.agent.button")
                                .with("action", agent.isExhausted() ? "ready" : "exhaust")
                                .with("name", Arg.model(ModelType.LEADER, leaderID)),
                        game));
            }
        }
        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.simulacrumAcd2.chooseAgent")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("simulacrumToggleAgent_")
    public static void resolveSimulacrumToggleAgent(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] buttonParts = buttonID.split("_", 3);
        if (buttonParts.length < 3) {
            return;
        }
        String faction = buttonParts[1];
        String agentID = buttonParts[2];
        Player agentOwner = game.getPlayerFromColorOrFaction(faction);
        if (agentOwner == null) {
            return;
        }

        Leader agent = agentOwner.getLeader(agentID).orElse(null);
        if (agent == null) {
            return;
        }

        if (agent.isExhausted()) {
            RefreshLeaderService.refreshLeader(agentOwner, agent, game);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.simulacrumAcd2.readied")
                            .withPlayer(player)
                            .with("agent", Arg.model(ModelType.LEADER, agentID))
                            .with("owner", Arg.player(agentOwner, PlayerForm.REPRESENTATION_NO_PING))
                            .build(game));
        } else {
            ExhaustLeaderService.exhaustLeader(game, agentOwner, agent);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.simulacrumAcd2.exhausted")
                            .withPlayer(player)
                            .with("agent", Arg.model(ModelType.LEADER, agentID))
                            .with("owner", Arg.player(agentOwner, PlayerForm.REPRESENTATION_NO_PING))
                            .build(game));
        }

        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
