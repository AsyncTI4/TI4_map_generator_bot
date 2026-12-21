package ti4.service.game;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.RecruitmentHub;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.game.CreateGameButtonHandler;
import ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingButtonHandler;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;

@UtilityClass
public class CreateGameLaunchPostService {

    public static final String MAKING_NEW_GAMES_CHANNEL = "making-new-games";
    private static final String MAKING_PRIVATE_GAMES_CHANNEL = "making-private-games";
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
        var language = RecruitmentHub.RUSSIAN.owns(channel.getGuild())
                ? RecruitmentHub.RUSSIAN.language()
                : Lang.forChannel(channel);
        List<ActionRow> rows = new ArrayList<>();
        rows.add(ActionRow.of(
                Buttons.green("joinGameList", Msg.of("setup.createGameButton.joinGame.button"), language),
                Buttons.red("leaveGameList", Msg.of("setup.createGameButton.leaveGame.button"), language),
                Buttons.gray("editPlayers~MDL", Msg.of("setup.createGameButton.addPlayers.button"), language),
                Buttons.gray("removePlayers~MDL", Msg.of("setup.createGameButton.removePlayers.button"), language),
                Buttons.gray("addSillyName~MDL", Msg.of("setup.createGameButton.setGameName.button"), language)));
        String parentName = channel.getParentChannel().getName();
        if (RecruitmentHub.RUSSIAN.isForum(channel)
                || !RecruitmentHub.RUSSIAN.owns(channel.getGuild())
                        && (MAKING_NEW_GAMES_CHANNEL.equalsIgnoreCase(parentName)
                                || MAKING_TIGL_GAMES_CHANNEL.equalsIgnoreCase(parentName))) {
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
        rows.add(
                ActionRow.of(Buttons.blue("launchGame", Msg.of("setup.createGameButton.launchGame.button"), language)));

        if (RecruitmentHub.RUSSIAN.isForum(channel)) rows.add(ActionRow.of(MatchmakingButtonHandler.russianPanel()));
        String message = (RecruitmentHub.RUSSIAN.owns(channel.getGuild())
                        ? ""
                        : Msg.of("setup.launch.instructions").build(language) + "\n")
                + CreateGameButtonHandler.generateMemberListMessage(members, gameFunName, channel.getGuild(), channel);
        channel.sendMessage(message)
                .addComponents(rows)
                .queueAfter(
                        2,
                        TimeUnit.SECONDS,
                        messagePosted -> {
                            CreateGameButtonHandler.rememberName(messagePosted, gameFunName);
                            onPosted.accept(messagePosted);
                        },
                        BotLogger::catchRestError);
    }
}
