package ti4.discord.interactions.commands.player;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.message.MessageHelper;
import ti4.service.turn.PassService;
import ti4.service.turn.TurnMessages;

class Pass extends GameStateSubcommand {

    Pass() {
        super(Constants.PASS, "Pass", true, true);
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();

        if (!game.getPlayedSCs().containsAll(player.getSCs())) {
            MessageHelper.sendMessageToEventChannel(event, TurnMessages.strategyCardsNotPlayed(), game);
            return;
        }

        PassService.passPlayerForRound(event, game, player, false);
    }
}
