package ti4.discord.interactions.commands.game;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class Leave extends GameStateSubcommand {

    Leave() {
        super(Constants.LEAVE, "Leave map as player", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.GAME_NAME, "Game name").setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        var player = getPlayer();
        if (player.isRealPlayer()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean().render(Msg.of("setup.leave.realPlayerAndThusShould"), Lang.of(game), game));
            return;
        }

        game.removePlayer(player.getUserID());

        MessageHelper.replyToMessage(event, "Left map: " + game.getName() + " successful");
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return !getPlayer().isSpectator();
    }
}
