package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion;

import static org.apache.commons.lang3.StringUtils.capitalize;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.UnusedAgentHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.ExhaustLeaderService;

@UtilityClass
public class ZephyrionBreakthroughHandler {

    public static final String TAKEN_ALIVE = "zephyrionbt";
    public static final String SUBDUE_CHANCELLOR_LEGACY = "zephyrionbt_legacy";

    public static boolean hasUnlockedBreakthrough(Player player) {
        return player.hasUnlockedBreakthrough(TAKEN_ALIVE) || player.hasUnlockedBreakthrough(SUBDUE_CHANCELLOR_LEGACY);
    }

    public static void offerBtCombatButtons(Player player, Player otherPlayer, Game game, String msg) {
        if (player.hasUnlockedBreakthrough(SUBDUE_CHANCELLOR_LEGACY)) {
            offerLegacyBtCombatButtons(player, otherPlayer, msg);
            return;
        }
        List<Button> buttons = List.of(Buttons.gray(
                player.factionButtonChecker() + "zephyrionbtDraw_", "Resolve Taken Alive", FactionEmojis.zephyrion));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                msg
                        + ", a reminder that if the last of "
                        + otherPlayer.getRepresentationNoPing()
                        + "'s ships here are destroyed or removed during your tactical action, you may resolve"
                        + " _Taken Alive_ to draw 2 unused agents and attach 1 of them.",
                buttons);
    }

    @ButtonHandler("zephyrionbtDraw_")
    public static void drawTakenAliveAgents(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        ButtonHelper.deleteMessage(event);
        String first = UnusedAgentHelper.getUnusedAgent(game, Set.of(ComponentSource.wftv));
        String second = first == null
                ? null
                : UnusedAgentHelper.getUnusedAgent(game, Set.of(ComponentSource.wftv), Set.of(first));
        List<String> drawn = new ArrayList<>();
        if (first != null) drawn.add(first);
        if (second != null) drawn.add(second);
        if (drawn.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentation() + " has no unused agents available to draw via _Taken Alive_.");
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (String agentID : drawn) {
            LeaderModel agentModel = Mapper.getLeader(agentID);
            if (agentModel != null) {
                MessageHelper.sendMessageToChannelWithEmbed(
                        player.getCardsInfoThread(),
                        player.getRepresentation() + " drew this agent via _Taken Alive_:",
                        agentModel.getRepresentationEmbed());
            }
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "zephyrionbtKeep_" + agentID,
                    "Attach " + (agentModel != null ? agentModel.getName() : agentID)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation() + ", choose the agent to attach to _Taken Alive_; the other is returned.",
                buttons);
    }

    @ButtonHandler("zephyrionbtKeep_")
    static void keepTakenAliveAgent(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        attachAgent(event, game, player, buttonID.replace("zephyrionbtKeep_", ""), "Taken Alive");
    }

    private static void attachAgent(
            ButtonInteractionEvent event, Game game, Player player, String agentID, String cardName) {
        player.addLeader(agentID);
        game.addFakeAgent(agentID);

        LeaderModel attachedModel = Mapper.getLeader(agentID);
        String agentName = attachedModel != null ? attachedModel.getName() : agentID;
        String factionLabel =
                attachedModel != null ? ", the " + capitalize(attachedModel.getFaction()) + " agent," : "";
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " attached _" + agentName + "_" + factionLabel + " to _" + cardName
                        + "_ and may now treat it as their own agent.");
        ButtonHelper.deleteMessage(event);
    }

    private static void offerLegacyBtCombatButtons(Player player, Player otherPlayer, String msg) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "zephyrionbtRes_" + FoWHelper.factionOrColorForButtonId(otherPlayer),
                "Resolve Subdue Chancellor",
                FactionEmojis.zephyrion));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                msg
                        + ", a reminder that if the last of "
                        + otherPlayer.getRepresentationNoPing()
                        + "'s ships here are destroyed or removed during your tactical action, you may resolve"
                        + " _Subdue Chancellor_ to draw an unused agent.",
                buttons);
    }

    @ButtonHandler("zephyrionbtRes_")
    public static void zephyrionbtRes(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("zephyrionbtRes_", "");
        String opponentFaction = buttonID;
        String agentID = UnusedAgentHelper.getUnusedAgent(game, Set.of(ComponentSource.wftv));

        List<Button> buttons = new ArrayList<>();
        if (agentID != null) {
            LeaderModel agentModel = Mapper.getLeader(agentID);
            String agentName = agentModel != null ? agentModel.getName() : agentID;
            if (agentModel != null) {
                MessageHelper.sendMessageToChannelWithEmbed(
                        player.getCardsInfoThread(),
                        player.getRepresentation() + " drew this agent via _Subdue Chancellor_:",
                        agentModel.getRepresentationEmbed());
            }
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "zephyrionbtAttach_" + agentID + "_" + opponentFaction,
                    "Attach " + agentName));
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "zephyrionbtPurge_" + agentID + "_" + opponentFaction,
                    "Purge & Exhaust Opponent's Agent"));
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentation() + " has no unused agents available to draw via _Subdue Chancellor_.");
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "zephyrionbtExhaustOp_" + opponentFaction,
                    "Exhaust Opponent's Agent"));
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation() + ", please choose how to resolve _Subdue Chancellor_.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("zephyrionbtAttach_")
    static void zephyrionbtAttach(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("zephyrionbtAttach_", "");
        attachAgent(event, game, player, buttonID.split("_")[0], "Subdue Chancellor");
    }

    @ButtonHandler("zephyrionbtPurge_")
    static void zephyrionbtPurge(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("zephyrionbtPurge_", "");
        String agentID = buttonID.split("_")[0];
        String opponentFaction = buttonID.split("_")[1];

        game.addFakeAgent(agentID);
        LeaderModel purgedModel = Mapper.getLeader(agentID);
        String agentName = purgedModel != null ? purgedModel.getName() : agentID;
        String factionLabel = purgedModel != null ? ", the " + capitalize(purgedModel.getFaction()) + " agent," : "";
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " purged _" + agentName + "_" + factionLabel
                        + " while resolving _Subdue Chancellor_.");

        resolveExhaustOpponent(event, game, player, opponentFaction);
    }

    @ButtonHandler("zephyrionbtExhaustOp_")
    static void zephyrionbtExhaustOp(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("zephyrionbtExhaustOp_", "");
        resolveExhaustOpponent(event, game, player, buttonID);
    }

    private static void resolveExhaustOpponent(
            ButtonInteractionEvent event, Game game, Player player, String opponentFaction) {
        Player opponent = game.getPlayerFromColorOrFaction(opponentFaction);
        if (opponent == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("homebrew.couldNotFindOpponentResolve").build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Leader> unexhaustedAgents = unexhaustedAgents(opponent);

        if (unexhaustedAgents.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " all of " + opponent.getRepresentationNoPing()
                            + "'s agents are already exhausted. Please resolve manually if needed.");
            ButtonHelper.deleteMessage(event);
            return;
        }

        if (unexhaustedAgents.size() == 1) {
            ExhaustLeaderService.exhaustLeader(game, opponent, unexhaustedAgents.getFirst());
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " exhausted " + opponent.getRepresentationNoPing()
                            + "'s agent via _Subdue Chancellor_.");
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (Leader agent : unexhaustedAgents) {
            String agentName = game.isFowMode()
                    ? "agent " + (unexhaustedAgents.indexOf(agent) + 1)
                    : Mapper.getLeader(agent.getId()) != null
                            ? Mapper.getLeader(agent.getId()).getName()
                            : agent.getId();
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "zephyrionbtExhaustAgent_" + opponentFaction + "_"
                            + (game.isFowMode() ? String.valueOf(unexhaustedAgents.indexOf(agent)) : agent.getId()),
                    "Exhaust " + agentName));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", " + opponent.getRepresentationNoPing()
                        + " has multiple unexhausted agents. Choose which to exhaust.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    private static List<Leader> unexhaustedAgents(Player opponent) {
        return opponent.getLeaders().stream()
                .filter(l -> Constants.AGENT.equals(l.getType()) && !l.isExhausted())
                .toList();
    }

    private static Leader agentFromIdSegment(Player opponent, String segment) {
        if (!segment.isEmpty() && segment.chars().allMatch(Character::isDigit)) {
            List<Leader> agents = unexhaustedAgents(opponent);
            int index = Integer.parseInt(segment);
            return index < agents.size() ? agents.get(index) : null;
        }
        return opponent.getLeader(segment).orElse(null);
    }

    @ButtonHandler("zephyrionbtExhaustAgent_")
    static void zephyrionbtExhaustAgent(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        buttonID = buttonID.replace("zephyrionbtExhaustAgent_", "");
        String opponentFaction = buttonID.split("_")[0];
        String agentID = buttonID.split("_")[1];

        Player opponent = game.getPlayerFromColorOrFaction(opponentFaction);
        if (opponent == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("homebrew.couldNotFindOpponentResolve").build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        Leader agent = agentFromIdSegment(opponent, agentID);
        if (agent == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("homebrew.zephyrionBreakthrough.couldNotFindAgentResolve")
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        ExhaustLeaderService.exhaustLeader(game, opponent, agent);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " exhausted " + opponent.getRepresentationNoPing()
                        + "'s agent via _Subdue Chancellor_.");
        ButtonHelper.deleteMessage(event);
    }
}
