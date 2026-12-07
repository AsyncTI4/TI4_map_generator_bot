package ti4.discord.interactions.commands.explore;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class ExploreShuffle extends GameStateSubcommand {

    ExploreShuffle() {
        super(Constants.SHUFFLE_EXPLORES, "Shuffle all explores and relics", true, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        game.shuffleExplores();
        game.shuffleRelics();
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("explore.command.shuffled"), game);
    }
}
