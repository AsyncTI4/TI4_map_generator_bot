package ti4.discord.interactions.commands.player;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.TransactionHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.actioncard.LieInWaitService;
import ti4.service.emoji.MiscEmojis;
import ti4.service.leader.CommanderUnlockCheckService;

class SendTG extends GameStateSubcommand {

    public SendTG() {
        super(Constants.SEND_TG, "Send trade goods to player/faction", true, true);
        addOptions(new OptionData(OptionType.INTEGER, Constants.TG, "Trade goods count").setRequired(true));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.TARGET_FACTION_OR_COLOR,
                        "Faction or Color receiving the trade goods")
                .setAutoComplete(true)
                .setRequired(true));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.CLEAR_DEBT,
                "True to automatically clear any debt with receiving player"));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.FACTION_COLOR,
                        "Faction or Color sending the trade goods (defaults to you)")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();
        int sendTG = event.getOption(Constants.TG, 0, OptionMapping::getAsInt);
        int tg = player.getTg();
        sendTG = Math.min(sendTG, tg);
        tg -= sendTG;
        player.setTg(tg);
        ButtonHelperAbilities.pillageCheck(player, game);

        Player targetPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (targetPlayer == null) {
            MessageHelper.replyToMessage(event, "Unable to determine who the target player is.");
            return;
        }
        int targetTG = targetPlayer.getTg();
        targetTG += sendTG;
        targetPlayer.setTg(targetTG);
        ButtonHelperAbilities.pillageCheck(targetPlayer, game);

        String p1 = player.getRepresentation();
        String p2 = targetPlayer.getRepresentation();
        CommanderUnlockCheckService.checkPlayer(player, "hacan");
        String tgString = Texts.getBean()
                .render(
                        Msg.of("common.action.tradeGoods")
                                .with("count", sendTG)
                                .with("emoji", MiscEmojis.getTGorNomadCoinEmoji(game)),
                        Lang.of(game),
                        game);
        String message = Texts.getBean()
                .render(
                        Msg.of("common.action.sendTG.sentGoods")
                                .with("p1", p1)
                                .with("tgString", tgString)
                                .with("p2", p2),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToEventChannel(event, message);

        if (event.getOption(Constants.CLEAR_DEBT, Boolean.FALSE, OptionMapping::getAsBoolean)) {
            targetPlayer.clearDebt(player, sendTG);
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.sendCommodities.paid")
                                            .with("player", targetPlayer.getRepresentation())
                                            .with("count", sendTG)
                                            .with("recipient", player.getRepresentation()),
                                    Lang.of(game),
                                    game));
        }

        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(targetPlayer.getPrivateChannel(), message);

            // Add extra message for transaction visibility
            FoWHelper.pingPlayersTransaction(game, event, player, targetPlayer, tgString, null);
        }
        TransactionHelper.checkTransactionLegality(game, player, targetPlayer);
        LieInWaitService.check(player, targetPlayer, game);
    }
}
