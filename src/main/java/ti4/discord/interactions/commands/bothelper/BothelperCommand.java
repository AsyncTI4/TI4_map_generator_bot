package ti4.discord.interactions.commands.bothelper;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.JdaService;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.ParentCommand;
import ti4.discord.interactions.commands.Subcommand;
import ti4.game.persistence.GameManager;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.service.game.GameNameService;

public class BothelperCommand implements ParentCommand {

    private final Map<String, Subcommand> subcommands = Stream.of(
                    new CreateGameChannels(),
                    new ServerLimitStats(),
                    new ArchiveOldThreads(),
                    new FixGameChannelPermissions(),
                    new ListCategoryChannelCounts(),
                    new BeginVideoGeneration(),
                    new JazzCommand(),
                    new ListButtons(),
                    new ImpersonateBot(),
                    new ReloadGame(),
                    new ServerGameStats(),
                    // new CorrectFaction(),
                    new ListDeadGames(),
                    new RemoveTitle(),
                    new EditTrackRecord(),
                    new PlayerGames(),
                    new SetGameLimit(),
                    new SetStatsTrackedUser(),
                    new ListStoredValues(),
                    new EditStoredValue(),
                    new ListSlashCommandsUsed(),
                    new ReserveGame(),
                    new KeepThreadAlive(),
                    new ManageRoles(),
                    new CloneGame())
            .collect(Collectors.toMap(Subcommand::getName, subcommand -> subcommand));

    @Override
    public boolean accept(SlashCommandInteractionEvent event) {
        if (!ParentCommand.super.accept(event)) return false;
        if (Constants.FIX_CHANNEL_PERMISSIONS.equals(event.getSubcommandName())) {
            var game = GameManager.getManagedGame(GameNameService.getGameName(event));
            if (game != null
                    && DiscordLanguageConstants.RUSSIAN.canRepair(event.getMember(), game.getGuild(), Lang.of(game)))
                return true;
        }
        if (ManageRoles.NAME.equals(event.getSubcommandName())
                && DiscordLanguageConstants.RUSSIAN.isPrimaryHelper(event.getUser())) return true;
        return CommandHelper.acceptIfHasRoles(event, JdaService.bothelperRoles);
    }

    @Override
    public String getName() {
        return Constants.BOTHELPER;
    }

    @Override
    public String getDescription() {
        return "Bothelper tools: create game channels, manage stats, titles, roles and server limits";
    }

    @Override
    public Map<String, Subcommand> getSubcommands() {
        return subcommands;
    }
}
