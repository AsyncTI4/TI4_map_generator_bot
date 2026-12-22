package ti4.discord.interactions.commands.cardsac;

import java.util.Map;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.emoji.CardEmojis;

class SendAC extends GameStateSubcommand {

    public SendAC() {
        super(Constants.SEND_AC, "Send an action card to a player", true, true);
        addOptions(new OptionData(OptionType.INTEGER, Constants.ACTION_CARD_ID, "Action card ID to send")
                .setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TARGET_FACTION_OR_COLOR, "Faction or Color to send to")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color").setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        int acIndex = event.getOption(Constants.ACTION_CARD_ID).getAsInt();

        String acID = null;
        for (Map.Entry<String, Integer> ac : player.getActionCards().entrySet()) {
            if (ac.getValue().equals(acIndex)) {
                acID = ac.getKey();
            }
        }

        if (acID == null) {
            MessageHelper.sendMessageToChannel(event.getChannel(), Msg.of("ac.errors.noSuchIdRetry"), getGame());
            return;
        }

        Game game = getGame();
        Player playerToSendTo = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (playerToSendTo == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.unableDetermineWhoTargetPlayer").build(getGame()));
            return;
        }

        // FoW specific pinging
        if (game.isFowMode()) {
            FoWHelper.pingPlayersTransaction(
                    game,
                    player,
                    playerToSendTo,
                    Msg.of("transaction.fow.object.actionCardWithEmoji")
                            .with("emoji", Arg.raw(String.valueOf(CardEmojis.getACEmoji(game)))));
        }

        ActionCardHelper.sendActionCard(event, game, player, playerToSendTo, acID);
    }
}
