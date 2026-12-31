package ti4.discord.interactions.commands.cardsso;

import java.util.Map;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.info.SecretObjectiveInfoService;

class DrawSpecificSO extends GameStateSubcommand {

    DrawSpecificSO() {
        super(Constants.DRAW_SPECIFIC_SO, "Draw specific secret objective", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.SO_ID, "Secret objective ID")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(
                OptionType.USER, Constants.PLAYER, "Player who draws the secret objective (default is you)"));
        addOptions(new OptionData(
                OptionType.STRING,
                Constants.PURGE_SO,
                "Enter YES to purge the secret objective instead of drawing it"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        String soId = event.getOption(Constants.SO_ID).getAsString();
        OptionMapping optionPurge = event.getOption(Constants.PURGE_SO);
        if (optionPurge != null && "YES".equals(optionPurge.getAsString())) {
            if (game.removeSOFromGame(soId)) {
                MessageHelper.sendMessageToEventChannel(
                        event, Msg.of("command.purgedSpecifiedSecretObjective").build(game));
            } else {
                MessageHelper.sendMessageToEventChannel(
                        event,
                        Msg.of("status.drawSpecificSO.failedPurgeSpecifiedSecretObjective")
                                .build(game));
            }
            return;
        }

        Player player = getPlayer();
        Map<String, Integer> secrets = game.drawSpecificSecretObjective(soId, player.getUserID());
        if (secrets == null) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("command.secretObjectiveNotRetrieved").build(game));
            return;
        }
        MessageHelper.sendMessageToEventChannel(
                event, Msg.of("command.secretObjectiveSentPlayersHand").build(game));
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
