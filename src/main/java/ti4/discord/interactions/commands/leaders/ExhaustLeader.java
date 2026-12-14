package ti4.discord.interactions.commands.leaders;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.leader.ExhaustLeaderService;
import ti4.service.leader.agent.AgentLifecycle;

class ExhaustLeader extends GameStateSubcommand {

    public ExhaustLeader() {
        super(Constants.EXHAUST_LEADER, "Exhaust leader", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.LEADER, "Leader for which to do action")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
        addOptions(new OptionData(OptionType.INTEGER, Constants.TG, "Trade good count to add to leader")
                .setRequiredRange(0, 999));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();
        String leaderID = event.getOption(Constants.LEADER, null, OptionMapping::getAsString);

        Leader playerLeader = player.unsafeGetLeader(leaderID);
        if (playerLeader == null) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.exhaustLeader.leaderNotFound")
                                            .with("leaderID", String.valueOf(leaderID)),
                                    Lang.of(game),
                                    game));
            return;
        }

        if (playerLeader.isLocked()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.exhaustLeader.leaderLocked")
                                            .with("playerLeader", String.valueOf(playerLeader.getId())),
                                    Lang.of(game),
                                    game));
            return;
        }

        if (playerLeader.isExhausted()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.exhaustLeader.leaderExhaustedAlready")
                                            .with("playerLeader", String.valueOf(playerLeader.getId())),
                                    Lang.of(game),
                                    game));
            return;
        }

        Integer tgCount = event.getOption(Constants.TG, null, OptionMapping::getAsInt);
        if ("hyperagent".equalsIgnoreCase(leaderID)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("common.exhaustLeader.hyperAgentCannotBeExhausted"), Lang.of(game), game));
            return;
        }
        if (leaderID.contains("researchagent")) {
            AgentLifecycle.press(leaderID, event, game, player);
        } else {
            ExhaustLeaderService.exhaustLeader(game, player, playerLeader, tgCount);
            if (Constants.AGENT.equals(playerLeader.getType())) {
                TheodisiMonumentsHandler.offerHallOfReverence(game);
            }
        }
    }
}
