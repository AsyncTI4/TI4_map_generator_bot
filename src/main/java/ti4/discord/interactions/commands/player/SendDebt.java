package ti4.discord.interactions.commands.player;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.transaction.SendDebtService;

class SendDebt extends GameStateSubcommand {

    public SendDebt() {
        super(Constants.SEND_DEBT, "Send a debt token (control token) to player/faction", true, true);
        addOptions(new OptionData(OptionType.INTEGER, Constants.DEBT_COUNT, "Number of tokens to send")
                .setRequiredRange(1, 999)
                .setRequired(true));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.TARGET_FACTION_OR_COLOR,
                        "Faction or Color receiving the debt token")
                .setAutoComplete(true)
                .setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color sending the debt token")
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.DEBT_POOL, "Which debt pool to send to")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        int debtCountToSend = event.getOption(Constants.DEBT_COUNT).getAsInt();
        if (debtCountToSend <= 0) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("command.clearDebt.debtCountMustBePositive").build(getGame()));
            return;
        }

        Game game = getGame();
        Player sendingPlayer = getPlayer();
        Player receivingPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (receivingPlayer == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.unableDetermineWhoTargetPlayer").build(getGame()));
            return;
        }
        String pool = event.getOption(Constants.DEBT_POOL, Constants.DEBT_DEFAULT_POOL, OptionMapping::getAsString);
        SendDebtService.sendDebt(sendingPlayer, receivingPlayer, debtCountToSend, pool);
        CommanderUnlockCheckService.checkPlayer(receivingPlayer, "vaden");
        String debtMsg = SendDebtService.withPool(
                        Msg.of("command.sendDebt.sent")
                                .withPlayer(sendingPlayer)
                                .with("count", debtCountToSend)
                                .with("recipient", Arg.player(receivingPlayer, PlayerForm.REPRESENTATION)),
                        pool)
                .build(game);
        MessageHelper.sendMessageToChannel(sendingPlayer.getCorrectChannel(), debtMsg);
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(receivingPlayer.getPrivateChannel(), debtMsg);
        }
    }
}
