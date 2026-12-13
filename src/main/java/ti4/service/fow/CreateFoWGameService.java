package ti4.service.fow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.managers.channel.concrete.ThreadChannelManager;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.help.HelpFiles;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.service.async.ReserveGameNumberService;
import ti4.service.fow.setup.FowSetupWizardService;
import ti4.service.game.CreateGameService;

@UtilityClass
public class CreateFoWGameService {

    private static final int MAX_CHANNELS_MINUS_5 = 495;
    private static final int MAX_ROLE_COUNT = 250;
    private static final Pattern FOW_GAME_NAME = Pattern.compile("fow[0-9]+");

    private static final long PERMISSIONS =
            Permission.PIN_MESSAGES.getRawValue() | Permission.VIEW_CHANNEL.getRawValue();

    @ButtonHandler("createFoWGameChannels")
    public static synchronized void createFoWGameChannels(ButtonInteractionEvent event) {
        MessageHelper.sendMessageToEventChannel(
                event, event.getUser().getEffectiveName() + " pressed the [Create FoW Game] button.");

        if (!CreateGameService.isGameCreationAllowed()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    "Admins have temporarily turned off game creation, "
                            + "most likely to contain a bug. Please be patient and they'll get back to you on when it's fixed.");
            return;
        }

        if (CreateGameService.isLockedFromCreatingGames(event)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    "You created a game within the last 10 minutes and thus are being stopped from creating more until some time "
                            + "has passed. You can have someone else in the game press the button instead.");
            return;
        }

        String buttonMsg = event.getMessage().getContentRaw();
        String gameSillyName = StringUtils.substringBetween(buttonMsg, "Game Fun Name: ", "\n");
        String gameName = getNextFOWGameName();
        String lastGame = getLastFOWGameName();
        Game game;
        if (!"fow1".equalsIgnoreCase(lastGame)) {
            if (!GameManager.isValid(lastGame)) {
                BotLogger.error(
                        new LogOrigin(event),
                        "**Unable to create new games because the last game cannot be found. Was it deleted but the roles still exist?**");
                return;
            }
            game = GameManager.getManagedGame(lastGame).getGame();
            if (game != null && game.getCustomName().equalsIgnoreCase(gameSillyName)) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        "The custom name of the last game is the same as the one for this game, so the bot suspects a double press "
                                + "occurred and is cancelling the creation of another game.");
                return;
            }
        }

        // Get GM
        String gmLine = StringUtils.substringBetween(buttonMsg, "GM: ", "\n");
        String gmId = StringUtils.substringBefore(gmLine, ".");
        Member gm = event.getGuild().getMemberById(gmId);

        // Get Members
        List<Member> members = new ArrayList<>();
        String[] lines = buttonMsg.split("\n");
        boolean inPlayerSection = false;
        for (String line : lines) {
            line = line.trim();

            if (line.startsWith("Players:")) {
                inPlayerSection = true;
                continue;
            }

            if (inPlayerSection) {
                if (line.isEmpty()) { // Reached the end of the player list
                    break;
                }

                // Example line: 1:[userid].([username]])
                String userId = StringUtils.substringBetween(line, ":", ".");
                if (userId != null) {
                    Member member = event.getGuild().getMemberById(userId);
                    if (member != null) {
                        members.add(member);
                    }
                }
            }
        }

        Guild guild = findFoWGuildWithSpace(event.getGuild(), members.size() + 1);
        if (guild == null) {
            MessageHelper.sendMessageToEventChannel(
                    event, "All FoW Servers are full. Cannot host a new game - please contact @Bothelper.");
            return;
        }

        ButtonHelper.deleteMessage(event);
        executeCreateFoWGame(guild, gameName, gameSillyName, gm, members, event.getChannel());
        CreateGameService.lockFromCreatingGames(event);
    }

    public static void executeCreateFoWGame(
            Guild guild,
            String gameName,
            String gameFunName,
            Member gameOwner,
            List<Member> members,
            MessageChannel eventChannel) {
        // CREATE ROLES
        Role role = guild.createRole()
                .setName(gameName)
                .setMentionable(true)
                .complete(); // Must `complete` if we're using this channel as part of an interaction that saves the
        // game

        Role roleGM = guild.createRole()
                .setName(gameName + " GM")
                .setMentionable(true)
                .complete(); // Must `complete` if we're using this channel as part of an interaction that saves the
        // game

        guild.addRoleToMember(gameOwner, roleGM).queue(Consumers.nop(), BotLogger::catchRestError);
        // ADD PLAYERS TO ROLE
        for (Member member : members) {
            guild.addRoleToMember(member, role).queue(Consumers.nop(), BotLogger::catchRestError);
        }

        // CREATE GAME
        Game newGame = CreateGameService.createNewGame(gameName, gameOwner);
        newGame.setCustomName(gameFunName);
        newGame.setFowMode(true);

        // ADD PLAYERS
        newGame.addPlayer(gameOwner.getId(), gameOwner.getEffectiveName());
        for (Member member : members) {
            newGame.addPlayer(member.getId(), member.getEffectiveName());
        }

        // CREATE CATEGORY
        Role everyone = guild.getRolesByName("@everyone", true).getFirst();
        long permission2 = Permission.MESSAGE_MANAGE.getRawValue()
                | Permission.PIN_MESSAGES.getRawValue()
                | Permission.VIEW_CHANNEL.getRawValue()
                | Permission.MANAGE_PERMISSIONS.getRawValue()
                | Permission.MANAGE_THREADS.getRawValue();
        Category category = guild.createCategory(gameName)
                .addRolePermissionOverride(everyone.getIdLong(), 0, permission2)
                .addRolePermissionOverride(roleGM.getIdLong(), permission2, 0)
                .complete(); // Must `complete` if we're using this channel as part of an interaction that saves the
        // game

        // CREATE CHANNELS
        String newGMChannelName = gameName + "-gm-room";
        String newActionsChannelName = gameName + "-anonymous-announcements-private";
        long gameRoleID = role.getIdLong();
        long gameRoleGMID = roleGM.getIdLong();

        // CREATE GM CHANNEL
        TextChannel gmChannel = guild.createTextChannel(newGMChannelName, category)
                .syncPermissionOverrides()
                .addRolePermissionOverride(gameRoleGMID, PERMISSIONS, 0)
                .complete(); // Must `complete` if we're using this channel as part of an interaction that saves the
        // game

        // CREATE Anon Announcements CHANNEL
        TextChannel actionsChannel = guild.createTextChannel(newActionsChannelName, category)
                .syncPermissionOverrides()
                .addRolePermissionOverride(gameRoleID, PERMISSIONS, 0)
                .complete(); // Must `complete` if we're using this channel as part of an interaction that saves the
        // game
        StringBuilder sb = new StringBuilder(Texts.getBean()
                .render(
                        Msg.of("fow.wizard.announcements").with("role", role.getAsMention()),
                        Lang.of(newGame),
                        newGame));
        SupportedLanguage language = Lang.of(newGame);
        sb.append(getInfoTextFromFile("FoWMainChannelIntro.txt", language));
        MessageHelper.sendMessageToChannel(actionsChannel, sb.toString());
        newGame.setMainChannelID(actionsChannel.getId());

        sb = new StringBuilder(Texts.getBean()
                .render(Msg.of("fow.wizard.room").with("role", roleGM.getAsMention()), Lang.of(newGame), newGame));
        sb.append(getInfoTextFromFile("FoWGMIntro.txt", language));
        MessageHelper.sendMessageToChannel(gmChannel, sb.toString());
        MessageHelper.sendMessageToChannelWithButton(
                gmChannel,
                Texts.getBean()
                        .render(
                                Msg.of("fow.wizard.welcome").with("steps", FowSetupWizardService.stepOverview(newGame)),
                                Lang.of(newGame),
                                newGame),
                Buttons.blue("fowSetupOpenWizard", Msg.of("fow.wizard.open.button"), language));
        // The standalone homebrew prompt is redundant now: the wizard's Game Options step covers 11 of the
        // 14 homebrew options as categorised toggles, and its Game Type step still exposes the full flat
        // list (including Red Tape / Ignis Aurora / Omega Phase) via the "Supported Homebrew" button.
        // HomebrewService.offerGameHomebrewButtons(gmChannel);
        GMService.logActivity(
                newGame,
                "This thread will log player slash commands and other activities.\n"
                        + " If you don't care to follow this, just remove yourself from the thread.",
                true);

        // Individual player channels
        for (Member member : members) {
            createPrivateChannelForPlayer(member, newGame);
        }

        String message = "Channels have been set up:\n" + "> "
                + gameName + " " + gameFunName + "\n" + "> "
                + gmChannel.getAsMention() + "\n" + "> "
                + actionsChannel.getAsMention() + "\n";
        MessageHelper.sendMessageToChannel(eventChannel, message);

        FogStandardService.apply(newGame);
        FogStandardService.announce(newGame, gmChannel, actionsChannel);

        GameManager.save(newGame, "Create FOW Game Channels");

        if (eventChannel instanceof ThreadChannel thread
                && "making-fow-games".equals(thread.getParentChannel().getName())) {
            newGame.setLaunchPostThreadID(thread.getId());
            ThreadChannelManager manager = thread.getManager()
                    .setName(StringUtils.left(newGame.getName().toUpperCase() + "-LAUNCHED - " + thread.getName(), 100))
                    .setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_24_HOURS);
            manager.queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static void createPrivateChannelForPlayer(Member member, Game game) {
        String name = member.getNickname();
        if (name == null) {
            name = member.getEffectiveName();
        }
        TextChannel memberChannel = game.getGuild()
                .createTextChannel(
                        game.getName() + "-" + name + "-private",
                        game.getMainGameChannel().getParentCategory())
                .syncPermissionOverrides()
                .addMemberPermissionOverride(member.getIdLong(), PERMISSIONS, 0)
                .complete();
        Player player_ = game.getPlayer(member.getId());
        player_.setPrivateChannelID(memberChannel.getId());
        MessageHelper.sendMessageToChannel(
                memberChannel,
                member.getAsMention() + " - private channel\n"
                        + getInfoTextFromFile("FoWPrivateChannelIntro.txt", Lang.of(player_)));
    }

    private static String getInfoTextFromFile(String file, SupportedLanguage language) {
        String message = HelpFiles.read(file, language);
        return message == null ? file + " IS BLANK" : message;
    }

    private static String getLastFOWGameName() {
        return "fow" + getLastFOWGameNumber();
    }

    public static boolean isFowGameName(String gameName) {
        return FOW_GAME_NAME.matcher(gameName).matches();
    }

    public static String getNextFOWGameName() {
        return "fow" + ReserveGameNumberService.firstUnreservedNumber("fow", getLastFOWGameNumber() + 1);
    }

    private static int getLastFOWGameNumber() {
        List<Integer> existingNums = getAllExistingFOWNumbers();
        if (existingNums.isEmpty()) {
            return 1;
        }
        return Collections.max(getAllExistingFOWNumbers());
    }

    private static List<Integer> getAllExistingFOWNumbers() {
        List<Guild> guilds = JdaService.jda.getGuilds();
        List<Integer> fowNumbers = new ArrayList<>();

        // GET ALL FOW ROLES FROM ALL GUILDS
        for (Guild guild : guilds) {
            List<Role> fowRoles = guild.getRoles().stream()
                    .filter(r -> r.getName().startsWith("fow"))
                    .toList();

            // EXISTING ROLE NAMES
            for (Role role : fowRoles) {
                String fowNum = role.getName().replace("fow", "");
                if (Helper.isInteger(fowNum)) {
                    fowNumbers.add(Integer.parseInt(fowNum));
                }
            }
        }

        // GET ALL EXISTING FOW MAP NAMES
        List<String> gameNames = GameManager.getGameNames().stream()
                .filter(gameName -> gameName.startsWith("fow"))
                .toList();
        for (String gameName : gameNames) {
            String fowNum = gameName.replace("fow", "");
            if (Helper.isInteger(fowNum)) {
                fowNumbers.add(Integer.parseInt(fowNum));
            }
        }
        return fowNumbers;
    }

    public static Member getGM(SlashCommandInteractionEvent event) {
        if (Objects.nonNull(event.getOption(Constants.FOWGM))) {
            return event.getOption(Constants.FOWGM).getAsMember();
        }
        return event.getMember();
    }

    public static List<Member> getPlayers(SlashCommandInteractionEvent event) {
        List<Member> members = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            if (Objects.nonNull(event.getOption("player" + i))) {
                Member member = event.getOption("player" + i).getAsMember();
                if (member != null) members.add(member);
            } else {
                break;
            }
        }
        return members;
    }

    public static boolean serverCanHostNewGame(Guild guild, int playerCount) {
        return guild != null && serverHasRoomForNewRole(guild) && serverHasRoomForNewChannels(guild, playerCount);
    }

    private static boolean serverHasRoomForNewRole(Guild guild) {
        int roleCount = guild.getRoles().size();
        if (roleCount >= MAX_ROLE_COUNT) {
            BotLogger.warning("`CreateFoWGameService.serverHasRoomForNewRole` Cannot create a new role. Server **"
                    + guild.getName() + "** currently has **" + roleCount + "** roles.");
            return false;
        }
        return true;
    }

    private static boolean serverHasRoomForNewChannels(Guild guild, int playerCount) {
        int channelCount = guild.getChannels().size();
        int channelsCountRequiredForNewGame = playerCount + 2;
        if (channelCount > (MAX_CHANNELS_MINUS_5 - channelsCountRequiredForNewGame)) {
            BotLogger.warning("`CreateFoWGameService.serverHasRoomForNewChannels` Cannot create new channels. Server **"
                    + guild.getName() + "** currently has " + channelCount + " channels.");
            return false;
        }
        return true;
    }

    public static Guild findFoWGuildWithSpace(Guild eventGuild, int playerCount) {
        if (serverCanHostNewGame(eventGuild, playerCount)) {
            return eventGuild;
        }

        for (Guild fowGuild : JdaService.fowServers) {
            if (fowGuild != eventGuild && serverCanHostNewGame(fowGuild, playerCount)) {
                return fowGuild;
            }
        }
        return null;
    }
}
