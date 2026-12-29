package ti4.service;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.JdaService;
import ti4.discord.interactions.commands.ParentCommand;
import ti4.discord.interactions.commands.SlashCommandManager;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.service.fow.GMService;
import ti4.service.game.GameNameService;
import ti4.service.game.GameThreadNames;
import ti4.spring.service.messagecache.SavedBotMessagesService;

@UtilityClass
public class SusSlashCommandService {

    private static final List<String> EXCLUDED_GAMES = List.of("pbd1000", "pbd100two");

    public static void checkIfShouldReportSusSlashCommand(SlashCommandInteractionEvent event, String jumpUrl) {
        String gameName = GameNameService.getGameName(event);
        ManagedGame managedGame = GameManager.getManagedGame(gameName);
        if (managedGame == null) return;

        ParentCommand command =
                SlashCommandManager.getCommand(event.getInteraction().getName());
        if (command == null || !command.isSuspicious(event)) return;

        if (EXCLUDED_GAMES.contains(managedGame.getName())) return;

        boolean isPrivateThread = event.getMessageChannel() instanceof ThreadChannel thread && !thread.isPublic();
        boolean isPublicThread = event.getMessageChannel() instanceof ThreadChannel thread && thread.isPublic();
        boolean isNotGameChannel = event.getMessageChannel() != managedGame.getMainGameChannel()
                && event.getMessageChannel() != managedGame.getTableTalkChannel()
                && !GameThreadNames.isBotMap(event.getMessageChannel().getName());
        boolean isSinglePlayerGame = isSinglePlayerGame(managedGame);

        if (isReplaceOrLeaveCommand(event)) {
            reportToModerationLog(event, jumpUrl);
        } else if (!managedGame.isFowMode()
                && !isSinglePlayerGame
                && (isPrivateThread || isNotGameChannel)
                && !isPublicThread) {
            if (!"player cc".equalsIgnoreCase(event.getFullCommandName())) {
                reportToSusSlashCommandLog(event, jumpUrl, gameName);
            }
            MessageHelper.splitAndSentWithAction(
                    privateCommandNotice(
                            event.getUser().getEffectiveName(),
                            event.getFullCommandName(),
                            Lang.forChannel(managedGame.getMainGameChannel())),
                    managedGame.getMainGameChannel(),
                    message -> SavedBotMessagesService.getBean().cacheImportant(message));
            String sb2 = Msg.of("command.privateUse.reminder")
                    .with("user", event.getUser().getAsMention())
                    .build(Lang.forChannel(managedGame.getMainGameChannel()));
            MessageHelper.sendMessageToChannel(event.getChannel(), sb2);
        }

        if (managedGame.isFowMode()) {
            Game game = managedGame.getGame();
            Player player = game.getPlayer(event.getUser().getId());
            if (player != null && !game.getPlayersWithGMRole().contains(player)) {
                GMService.logPlayerActivity(
                        game,
                        player,
                        event.getUser().getEffectiveName() + " " + "`" + event.getCommandString() + "`",
                        jumpUrl,
                        false);
            }
        }
    }

    static boolean isSinglePlayerGame(ManagedGame managedGame) {
        int realPlayerCount = managedGame.getRealPlayers().size();
        boolean nobodyIsSetUpYet = realPlayerCount == 0;
        return (nobodyIsSetUpYet ? managedGame.getPlayers().size() : realPlayerCount) <= 1;
    }

    static String privateCommandNotice(String userName, String fullCommandName, SupportedLanguage lang) {
        return Msg.of("command.privateUse.notice")
                .with("user", userName)
                .with("command", fullCommandName)
                .build(lang);
    }

    private static boolean isReplaceOrLeaveCommand(SlashCommandInteractionEvent event) {
        return event.getInteraction().getSubcommandName() != null
                && ("replace".equalsIgnoreCase(event.getInteraction().getSubcommandName())
                        || "leave".equalsIgnoreCase(event.getInteraction().getSubcommandName()));
    }

    public static void reportToModerationLog(SlashCommandInteractionEvent event, String jumpUrl) {
        TextChannel moderationLogChannel =
                JdaService.guildPrimary.getTextChannelsByName("moderation-log", true).stream()
                        .findFirst()
                        .orElse(null);
        if (moderationLogChannel == null) return;
        StringBuilder message = new StringBuilder();
        message.append(event.getUser().getEffectiveName())
                .append(" `")
                .append(event.getCommandString())
                .append("` ")
                .append(jumpUrl);
        String gameName = GameNameService.getGameName(event);
        ManagedGame managedGame = GameManager.getManagedGame(gameName);
        if (managedGame != null) {
            TextChannel mainGameChannel = managedGame.getMainGameChannel();
            TextChannel tableTalkChannel = managedGame.getTableTalkChannel();
            if (mainGameChannel != null) {
                message.append(" ").append(String.format("[__[Actions](%s)__]", mainGameChannel.getJumpUrl()));
            }
            if (tableTalkChannel != null) {
                message.append(" ")
                        .append(String.format(
                                "[__[" + tableTalkChannel.getName() + "](%s)__]", tableTalkChannel.getJumpUrl()));
            }
        }
        MessageHelper.sendMessageToChannel(moderationLogChannel, message.toString());
    }

    private static void reportToSusSlashCommandLog(
            SlashCommandInteractionEvent event, String jumpUrl, String gameName) {
        TextChannel moderationLogChannel =
                JdaService.guildPrimary.getTextChannelsByName("sus-slash-commands-log", true).stream()
                        .findFirst()
                        .orElse(null);
        if (moderationLogChannel == null) return;
        String message = event.getUser().getEffectiveName() + " (" + gameName + ") `" + event.getCommandString() + "` "
                + jumpUrl;
        MessageHelper.sendMessageToChannel(moderationLogChannel, message);
    }
}
