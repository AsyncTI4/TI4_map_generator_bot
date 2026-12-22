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
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.TransactionHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.actioncard.LieInWaitService;

class SendCommodities extends GameStateSubcommand {

    SendCommodities() {
        super(Constants.SEND_COMMODITIES, "Send commodities to player/faction", true, true);
        addOptions(new OptionData(OptionType.INTEGER, Constants.COMMODITIES, "Commodities count").setRequired(true));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.TARGET_FACTION_OR_COLOR,
                        "Faction or Color to which you send Commodities")
                .setAutoComplete(true)
                .setRequired(true));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.CLEAR_DEBT,
                "True to automatically clear any debt with receiving player"));
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color (defaults to you)")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();
        if (player.hasAbility("military_industrial_complex")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("command.sendCommodities.prevented")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }

        int sendCommodities = event.getOption(Constants.COMMODITIES, 0, OptionMapping::getAsInt);
        int commodities = player.getCommodities();
        sendCommodities = Math.min(sendCommodities, commodities);
        commodities -= sendCommodities;
        player.setCommodities(commodities);

        Player targetPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (targetPlayer == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.unableDetermineWhoTargetPlayer").build(getGame()));
            return;
        }
        if (!player.isPlayerMemberOfAlliance(targetPlayer)) {
            int targetTG = targetPlayer.getTg();
            targetTG += sendCommodities;
            targetPlayer.setTg(targetTG);
        } else {
            int targetTG = targetPlayer.getCommodities();
            targetTG += sendCommodities;
            targetPlayer.setCommodities(targetTG);
        }

        String p1 = player.getRepresentation();
        String p2 = targetPlayer.getRepresentation();
        String commString =
                Msg.of("command.commodity").with("count", sendCommodities).build(game);
        String message = Msg.of("command.sendCommodities.sent")
                .with("p1", p1)
                .with("commString", commString)
                .with("p2", p2)
                .build(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        ButtonHelperFactionSpecific.resolveDarkPactCheck(game, player, targetPlayer, sendCommodities);
        ButtonHelperAbilities.pillageCheck(targetPlayer, game);
        ButtonHelperAbilities.pillageCheck(player, game);

        if (event.getOption(Constants.CLEAR_DEBT, Boolean.FALSE, OptionMapping::getAsBoolean)) {
            targetPlayer.clearDebt(player, sendCommodities);
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("command.sendCommodities.paid")
                            .withPlayer(targetPlayer, PlayerForm.REPRESENTATION)
                            .with("count", sendCommodities)
                            .with("recipient", Arg.player(player, PlayerForm.REPRESENTATION))
                            .build(game));
        }

        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(targetPlayer.getPrivateChannel(), message);

            // Add extra message for transaction visibility
            FoWHelper.pingPlayersTransaction(game, event, player, targetPlayer, commString, null);
        }
        TransactionHelper.checkTransactionLegality(game, player, targetPlayer);
        LieInWaitService.check(player, targetPlayer, game);
    }
}
