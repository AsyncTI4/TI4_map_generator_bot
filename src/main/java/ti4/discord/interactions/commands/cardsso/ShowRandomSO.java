package ti4.discord.interactions.commands.cardsso;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.SecretObjectiveHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.game.SeatNoticeService;
import ti4.service.game.SeatNoticeService.HandCards;

class ShowRandomSO extends GameStateSubcommand {

    ShowRandomSO() {
        super("show_random", "Show a random one of your Secret Objectives to a player", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.TARGET_FACTION_OR_COLOR, "Faction or Color")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Source faction or color (default is you)")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();

        List<String> secrets = new ArrayList<>(player.getSecrets().keySet());
        if (secrets.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("command.noSecretObjectivesReveal").build(game));
            return;
        }

        Player otherPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (otherPlayer == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.unableDetermineWhoTargetPlayer").build(getGame()));
            return;
        }

        SecretObjectiveHelper.resolveShowRandomSecretObjective(game, player, otherPlayer, event);
        SeatNoticeService.notifyCardShownByOther(event, player, otherPlayer, HandCards.SECRET_OBJECTIVES, null);
    }
}
