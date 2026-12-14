package ti4.discord.interactions.commands.game;

import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class Ping extends GameStateSubcommand {

    public Ping() {
        super(Constants.PING, "Ping all players in the game", false, false);
    }

    public void execute(SlashCommandInteractionEvent event) {
        var game = getGame();
        Helper.fixGameChannelPermissions(event.getGuild(), game);
        pingGame(event, game);
    }

    private static void pingGame(GenericInteractionCreateEvent event, Game game) {
        MessageChannel channel = event.getMessageChannel();
        if (channel instanceof ThreadChannel threadChannel) {
            if (threadChannel.getName().toLowerCase().contains("cards info")) {
                MessageHelper.sendMessageToChannel(
                        threadChannel, Texts.getBean().render(Msg.of("common.game.ping"), Lang.of(game), game));
                channel = game.getMainGameChannel();
            }
        }
        MessageHelper.sendMessageToChannel(
                channel,
                Texts.getBean()
                        .render(
                                Msg.of("setup.ping.pingGame").with("game", String.valueOf(game.getPing())),
                                Lang.of(game),
                                game));
    }
}
