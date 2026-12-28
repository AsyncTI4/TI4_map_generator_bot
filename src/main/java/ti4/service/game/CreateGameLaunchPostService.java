package ti4.service.game;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.game.CreateGameButtonHandler;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;

@UtilityClass
public class CreateGameLaunchPostService {

    public static final String MAKING_NEW_GAMES_CHANNEL =
            DiscordLanguageConstants.ENGLISH.names().forum();
    private static final String MAKING_PRIVATE_GAMES_CHANNEL =
            DiscordLanguageConstants.ENGLISH.names().privateForum();
    public static final String MAKING_TIGL_GAMES_CHANNEL = "making-tigl-games";
    private static final String MAKING_SUPERFAST_GAMES_CHANNEL = "making-superfast-games";

    public static boolean isCreateGameLaunchParentName(String parentName) {
        return MAKING_NEW_GAMES_CHANNEL.equalsIgnoreCase(parentName)
                || MAKING_PRIVATE_GAMES_CHANNEL.equalsIgnoreCase(parentName)
                || MAKING_TIGL_GAMES_CHANNEL.equalsIgnoreCase(parentName)
                || MAKING_SUPERFAST_GAMES_CHANNEL.equalsIgnoreCase(parentName);
    }

    public static void postLaunchButtons(ThreadChannel channel, List<Member> members, String gameFunName) {
        postLaunchButtons(channel, members, gameFunName, Consumers.nop());
    }

    public static void postLaunchButtons(
            ThreadChannel channel, List<Member> members, String gameFunName, Consumer<Message> onPosted) {
        signupPost(channel, channel.getGuild(), members, gameFunName)
                .queueAfter(
                        2,
                        TimeUnit.SECONDS,
                        posted -> {
                            CreateGameButtonHandler.rememberName(posted, gameFunName);
                            onPosted.accept(posted);
                        },
                        BotLogger::catchRestError);
    }

    public static void postLaunchButtonsNow(
            MessageChannel channel, Guild guild, List<Member> members, String gameFunName) {
        signupPost(channel, guild, members, gameFunName)
                .queue(posted -> CreateGameButtonHandler.rememberName(posted, gameFunName), BotLogger::catchRestError);
    }

    private static MessageCreateAction signupPost(
            MessageChannel channel, Guild guild, List<Member> members, String gameFunName) {
        String instructions = DiscordLanguageConstants.RUSSIAN.contains(channel)
                ? ""
                : Msg.of("setup.launch.instructions").build(Lang.forChannel(channel)) + "\n";
        return channel.sendMessage(instructions
                        + CreateGameButtonHandler.generateMemberListMessage(members, gameFunName, guild, channel))
                .addComponents(signupButtons(channel));
    }

    private static List<ActionRow> signupButtons(MessageChannel channel) {
        var language = Lang.forChannel(channel);
        List<ActionRow> rows = new ArrayList<>();
        rows.add(ActionRow.of(
                Buttons.green("joinGameList", Msg.of("setup.createGame.joinGame.button"), language),
                Buttons.red("leaveGameList", Msg.of("setup.createGame.leaveGame.button"), language),
                Buttons.gray("editPlayers~MDL", Msg.of("setup.createGame.addPlayers.button"), language),
                Buttons.gray("removePlayers~MDL", Msg.of("setup.createGame.removePlayers.button"), language),
                Buttons.gray("addSillyName~MDL", Msg.of("setup.createGame.setGameName.button"), language)));
        if (offersMatchmaking(channel)) {
            rows.add(ActionRow.of(
                    Buttons.green(
                            "searchForPlayers~MDL",
                            Msg.of("setup.createGameLaunchPost.joinMatchmaking.button"),
                            language),
                    Buttons.red(
                            "leaveMatchmaking",
                            Msg.of("setup.createGameLaunchPost.leaveMatchmaking.button"),
                            language)));
        }
        rows.add(ActionRow.of(Buttons.blue("launchGame", Msg.of("setup.createGame.launchGame.button"), language)));
        return rows;
    }

    private static boolean offersMatchmaking(MessageChannel channel) {
        if (!(channel instanceof ThreadChannel thread)) return false;
        if (DiscordLanguageConstants.RUSSIAN.contains(thread)) return DiscordLanguageConstants.RUSSIAN.isForum(thread);
        String parentName = thread.getParentChannel().getName();
        return MAKING_NEW_GAMES_CHANNEL.equalsIgnoreCase(parentName)
                || MAKING_TIGL_GAMES_CHANNEL.equalsIgnoreCase(parentName);
    }
}
