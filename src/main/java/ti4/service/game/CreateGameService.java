package ti4.service.game;

import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.ISnowflake;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.managers.channel.concrete.TextChannelManager;
import net.dv8tion.jda.api.managers.channel.concrete.ThreadChannelManager;
import net.dv8tion.jda.api.requests.restaction.ChannelAction;
import net.dv8tion.jda.api.utils.FileUpload;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.help.HelpFiles;
import ti4.discord.utility.DiscordRoleUtility;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.helpers.TIGLHelper;
import ti4.helpers.ThreadArchiveHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.image.io.ImageUploads;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.service.async.ReserveGameNumberService;
import ti4.service.tigl.TiglSetupService;
import ti4.settings.GlobalSettings;
import ti4.settings.users.UserSettingsManager;

@UtilityClass
public class CreateGameService {

    private static final int MAX_ROLE_COUNT = 250;
    private static final int MAX_CHANNEL_COUNT = 500;

    public static Game createNewGame(String gameName, Member gameOwner) {
        return createNewGame(gameName, gameOwner, SupportedLanguage.EN);
    }

    static Game createNewGame(String gameName, Member gameOwner, SupportedLanguage language) {
        Game newGame = new Game();
        newGame.newGameSetup();
        newGame.setLanguage(language.tag());
        String ownerID = gameOwner.getId();
        newGame.setOwnerID(ownerID);
        newGame.setOwnerName(gameOwner.getEffectiveName());
        newGame.setName(gameName);
        newGame.setAutoPing(true);
        newGame.setAutoPingSpacer(12);
        newGame.addPlayer(gameOwner.getId(), gameOwner.getEffectiveName());
        GameManager.save(newGame, "Game created");
        return newGame;
    }

    private static void reportNewGameCreated(Game game) {
        if (game == null) return;
        if (DiscordLanguageConstants.RUSSIAN.supports(game)) {
            DiscordLanguageConstants.RUSSIAN.reportGame(
                    Msg.of("common.support.started").with("game", game.getName()));
            return;
        }

        TextChannel bothelperLoungeChannel =
                JdaService.guildPrimary.getTextChannelsByName("staff-lounge", true).stream()
                        .findFirst()
                        .orElse(null);
        if (bothelperLoungeChannel == null) return;
        List<ThreadChannel> threadChannels = bothelperLoungeChannel.getThreadChannels();
        if (threadChannels.isEmpty()) return;
        String threadName = "game-starts-and-ends";
        // SEARCH FOR EXISTING OPEN THREAD
        for (ThreadChannel threadChannel_ : threadChannels) {
            if (threadName.equals(threadChannel_.getName())) {
                String guildName = game.getGuild() == null
                        ? "Server Unknown"
                        : game.getGuild().getName();
                MessageHelper.sendMessageToChannel(
                        threadChannel_,
                        "Game: **" + game.getName() + "** on server **" + guildName + "** has been created.");
                break;
            }
        }
    }

    public static Game createGameChannels(
            List<Member> members,
            GenericInteractionCreateEvent event,
            String gameFunName,
            String gameName,
            Member gameOwner,
            Category categoryChannel) {
        return createGameChannels(
                members, event, gameFunName, gameName, gameOwner, categoryChannel, SupportedLanguage.EN);
    }

    public static Game createGameChannels(
            List<Member> members,
            GenericInteractionCreateEvent event,
            String gameFunName,
            String gameName,
            Member gameOwner,
            Category categoryChannel,
            SupportedLanguage language) {
        return createGameChannels(
                members, event.getMessageChannel(), gameFunName, gameName, gameOwner, categoryChannel, true, language);
    }

    public static Game createGameChannels(
            List<Member> members,
            MessageChannel reportChannel,
            String gameFunName,
            String gameName,
            Member gameOwner,
            Category categoryChannel,
            boolean offerSetupChoices) {
        return createGameChannels(
                members,
                reportChannel,
                gameFunName,
                gameName,
                gameOwner,
                categoryChannel,
                offerSetupChoices,
                SupportedLanguage.EN);
    }

    public static Game createGameChannels(
            List<Member> members,
            MessageChannel reportChannel,
            String gameFunName,
            String gameName,
            Member gameOwner,
            Category categoryChannel,
            boolean offerSetupChoices,
            SupportedLanguage language) {
        // TODO: a Discord timeout here (e.g. thread rate limit) leaves a half-made game behind. Consider the
        //  tournament path's rollback, tolerated #cards-info failures, or lazy #cards-info threads for all games.
        return buildGameChannels(
                members,
                reportChannel,
                gameFunName,
                gameName,
                gameOwner,
                categoryChannel,
                offerSetupChoices,
                language,
                new PartialGameRollback(),
                false);
    }

    public static Game createTournamentGameChannels(
            List<Member> members,
            MessageChannel reportChannel,
            String gameFunName,
            String gameName,
            Member gameOwner,
            Category categoryChannel,
            boolean offerSetupChoices) {
        PartialGameRollback rollback = new PartialGameRollback();
        try {
            return buildGameChannels(
                    members,
                    reportChannel,
                    gameFunName,
                    gameName,
                    gameOwner,
                    categoryChannel,
                    offerSetupChoices,
                    SupportedLanguage.EN,
                    rollback,
                    true);
        } catch (RuntimeException e) {
            rollback.undoUnlessKept();
            throw e;
        }
    }

    private static Game buildGameChannels(
            List<Member> members,
            MessageChannel reportChannel,
            String gameFunName,
            String gameName,
            Member gameOwner,
            Category categoryChannel,
            boolean offerSetupChoices,
            SupportedLanguage language,
            PartialGameRollback rollback,
            boolean toleratesMissingCardsInfoThreads) {
        // SET GUILD BASED ON CATEGORY SELECTED
        Guild guild = categoryChannel.getGuild();

        // MAKE ROOM FOR MORE THREADS
        ThreadArchiveHelper.checkThreadLimitAndArchive(guild);

        // CHECK IF SERVER CAN SUPPORT A NEW GAME
        if (!serverCanHostNewGame(guild)) {
            MessageHelper.sendMessageToChannel(
                    reportChannel,
                    "Server **" + guild.getName() + "** cannot host a new game - please contact @Admin to resolve.");
            return null;
        }

        // CHECK IF CATEGORY HAS ROOM
        if (categoryChannel.getChannels().size() > 48) {
            MessageHelper.sendMessageToChannel(
                    reportChannel,
                    "Category: **" + categoryChannel.getName() + "** is full on server **" + guild.getName()
                            + "**. Create a new category then try again.");
            return null;
        }

        // CHECK IF GUILD HAS ALL PLAYERS LISTED
        List<Member> missingMembers = inviteUsersToServer(guild, members, reportChannel, gameName, language);

        // CREATE ROLE
        Role role = rollback.role(
                guild.createRole().setName(gameName).setMentionable(true).complete());

        // ADD PLAYERS TO ROLE
        Map<Member, CompletableFuture<Void>> roleAssignments =
                assignRoleToMembers(guild, role, members, missingMembers);

        // CREATE GAME
        Game newGame = rollback.game(createNewGame(gameName, gameOwner, language));
        boolean isTiglGame = language == SupportedLanguage.EN && TiglSetupService.looksLikeTiglGame(gameFunName);
        if (language == SupportedLanguage.EN && reportChannel instanceof ThreadChannel thread) {
            isTiglGame = isTiglGame
                    || TiglSetupService.looksLikeTiglGame(thread.getName())
                    || CreateGameLaunchPostService.MAKING_TIGL_GAMES_CHANNEL.equals(
                            thread.getParentChannel().getName());
        }
        if (isTiglGame && !StringUtils.startsWithIgnoreCase(gameFunName, "tigl")) {
            gameFunName = "TIGL " + gameFunName;
        }

        // ADD PLAYERS
        for (Member member : members) {
            newGame.addPlayer(member.getId(), member.getEffectiveName());
        }
        newGame.setPlayerCountForMap(members.size());
        newGame.setStrategyCardsPerPlayer(newGame.getSCList().size() / members.size());

        // CREATE CHANNELS
        newGame.setCustomName(gameFunName);
        gameFunName = gameFunName.replace(" ", "-");
        gameFunName = gameFunName.replace(".", "");
        gameFunName = gameFunName.replace(":", "");
        String newChatChannelName = gameName + "-" + gameFunName;
        String newActionsChannelName = ActionsChannelNames.forGame(gameName, language);
        String newBotThreadName = GameThreadNames.botMap(gameName, language);
        long gameRoleID = role.getIdLong();
        long permission = Permission.PIN_MESSAGES.getRawValue() | Permission.VIEW_CHANNEL.getRawValue();

        // CREATE TABLETALK CHANNEL
        TextChannel chatChannel = rollback.channel(guild.createTextChannel(newChatChannelName, categoryChannel)
                .syncPermissionOverrides()
                .addRolePermissionOverride(gameRoleID, permission, 0)
                .complete());
        newGame.setTableTalkChannelID(chatChannel.getId());

        // CREATE ACTIONS CHANNEL
        TextChannel actionsChannel = rollback.channel(guild.createTextChannel(newActionsChannelName, categoryChannel)
                .syncPermissionOverrides()
                .addRolePermissionOverride(gameRoleID, permission, 0)
                .complete());
        newGame.setMainChannelID(actionsChannel.getId());
        newGame.setGuildID(guild.getId());
        List<Member> nonGameBothelpers = new ArrayList<>();
        Role bothelperRole = DiscordRoleUtility.getRole(
                DiscordLanguageConstants.ENGLISH.names().helper(), guild);
        Role languageHelper = LanguageHelperAccessService.helperNeedingAccess(guild, language);
        for (Role helper : Stream.of(bothelperRole, languageHelper)
                .filter(Objects::nonNull)
                .distinct()
                .toList()) {
            for (Member botHelper : guild.getMembersWithRoles(helper)) {
                boolean inGame =
                        members.stream().anyMatch(member -> member.getId().equals(botHelper.getId()));
                if (!inGame && !nonGameBothelpers.contains(botHelper)) {
                    nonGameBothelpers.add(botHelper);
                }
            }
        }
        Role adminRole = DiscordRoleUtility.getRole("Admin", guild);
        if (adminRole != null) {
            for (Member botHelper : guild.getMembersWithRoles(adminRole)) {
                boolean inGame =
                        members.stream().anyMatch(member -> member.getId().equals(botHelper.getId()));
                if (!inGame && !nonGameBothelpers.contains(botHelper)) {
                    nonGameBothelpers.add(botHelper);
                }
            }
        }
        long threadPermission = Permission.MANAGE_THREADS.getRawValue();
        TextChannelManager chatChannelManager = chatChannel.getManager();
        TextChannelManager actionsChannelManager = actionsChannel.getManager();
        if (languageHelper != null) {
            long view = Permission.VIEW_CHANNEL.getRawValue();
            chatChannelManager.putRolePermissionOverride(languageHelper.getIdLong(), view, 0);
            actionsChannelManager.putRolePermissionOverride(languageHelper.getIdLong(), view, 0);
        }
        for (Member botHelper : nonGameBothelpers) {
            chatChannelManager =
                    chatChannelManager.putMemberPermissionOverride(botHelper.getIdLong(), threadPermission, 0);
            actionsChannelManager =
                    actionsChannelManager.putMemberPermissionOverride(botHelper.getIdLong(), threadPermission, 0);
        }
        chatChannelManager.queue(Consumers.nop(), BotLogger::catchRestError);
        actionsChannelManager.queue(Consumers.nop(), BotLogger::catchRestError);

        // CREATE BOT/MAP THREAD
        ThreadChannel botThread = actionsChannel
                .createThreadChannel(newBotThreadName)
                .setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_1_WEEK)
                .complete();
        newGame.setBotMapUpdatesThreadID(botThread.getId());

        // Create Cards Info Threads
        Map<Player, ThreadChannel> cardsInfoThreads = createCardsInfoThreads(newGame, toleratesMissingCardsInfoThreads);
        rollback.keep();

        List<Member> membersWithoutRole = awaitRoleAssignments(roleAssignments, newGame);
        introductionToBotMapUpdatesThread(newGame);
        introductionForNewPlayers(newGame);
        cardsInfoThreads.forEach(Player::sendCardsInfoThreadGreeting);

        // Report Channel Creation back to Launch channel
        MessageHelper.sendMessageToChannel(
                reportChannel,
                Msg.of("setup.create.created")
                        .with("role", role.getName())
                        .with("chat", chatChannel.getAsMention())
                        .with("actions", actionsChannel.getAsMention()),
                newGame);
        reportMembersWithoutRole(reportChannel, membersWithoutRole, newGame);

        reportNewGameCreated(newGame);

        presentSetupToPlayers(newGame, offerSetupChoices);

        if (isTiglGame) {
            TIGLHelper.markAsTIGLGame(newGame, false);
            TiglSetupService.postLadderPrompt(newGame, newGame.getTableTalkOrActionsChannel());
        }

        // AUTOCLOSE LAUNCH THREAD AFTER RUNNING COMMAND
        if (reportChannel instanceof ThreadChannel thread
                && (DiscordLanguageConstants.RUSSIAN.isSignupForum(thread)
                        || "making-new-games".equals(thread.getParentChannel().getName())
                        || "making-private-games"
                                .equals(thread.getParentChannel().getName())
                        || "making-tigl-games".equals(thread.getParentChannel().getName())
                        || "making-superfast-games"
                                .equals(thread.getParentChannel().getName()))) {
            newGame.setLaunchPostThreadID(thread.getId());
            ThreadChannelManager manager = thread.getManager()
                    .setName(StringUtils.left(newGame.getName() + "-launched [FULL] - " + thread.getName(), 100))
                    .setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_24_HOURS);
            if (missingMembers.isEmpty()) {
                manager = manager.setArchived(true);
            }
            manager.queue(Consumers.nop(), BotLogger::catchRestError);
        }

        return newGame;
    }

    private static Map<Member, CompletableFuture<Void>> assignRoleToMembers(
            Guild guild, Role role, List<Member> members, List<Member> missingMembers) {
        Map<Member, CompletableFuture<Void>> assignments = new LinkedHashMap<>();
        for (Member member : members) {
            if (missingMembers.contains(member)) continue;
            assignments.put(member, guild.addRoleToMember(member, role).submit());
        }
        return assignments;
    }

    static List<Member> awaitRoleAssignments(Map<Member, CompletableFuture<Void>> assignments, Game game) {
        List<Member> membersWithoutRole = new ArrayList<>();
        assignments.forEach((member, assignment) -> {
            Throwable failure = assignment.handle((ignored, error) -> error).join();
            if (failure == null) return;
            membersWithoutRole.add(member);
            BotLogger.error(
                    new LogOrigin(game),
                    "Could not give " + member.getEffectiveName() + " the " + game.getName() + " role.",
                    failure);
        });
        return membersWithoutRole;
    }

    private static void reportMembersWithoutRole(
            MessageChannel reportChannel, List<Member> membersWithoutRole, Game game) {
        if (membersWithoutRole.isEmpty()) return;
        String mentions = membersWithoutRole.stream().map(Member::getAsMention).collect(Collectors.joining(", "));
        Msg message = Msg.of("setup.invite.role").with("mentions", mentions).with("role", game.getName());
        Button locateGame =
                Buttons.green("pingGame_" + game.getName(), Msg.of("setup.invite.locate.button"), Lang.of(game));
        MessageHelper.sendMessageToChannelWithButtons(reportChannel, message, game, List.of(locateGame));
    }

    private static Map<Player, ThreadChannel> createCardsInfoThreads(Game game, boolean toleratesFailure) {
        Map<Player, ThreadChannel> threads = new LinkedHashMap<>();
        for (Player player : game.getPlayers().values()) {
            try {
                ThreadChannel thread = player.createCardsInfoThread();
                if (thread != null) threads.put(player, thread);
            } catch (RuntimeException e) {
                if (!toleratesFailure) throw e;
                BotLogger.warning(
                        new LogOrigin(game),
                        "Discord refused or delayed the #cards-info threads of " + game.getName()
                                + "; the missing ones are made when first needed.",
                        e);
                break;
            }
        }
        return threads;
    }

    public static void presentSetupToPlayers(Game game) {
        presentSetupToPlayers(game, true);
    }

    public static void presentSetupToPlayers(Game game, boolean offerSetupChoices) {
        introductionToTableTalkChannel(game);
        introductionToActionsChannel(game);
        // sendMessageAboutAggressionMetas(game);

        MessageChannel actionsChannel = game.getActionsChannel();
        if (offerSetupChoices) {
            offerMapSetupChoices(game);
        }
        ButtonHelper.offerPlayerSetupButtons(actionsChannel, game);
        MessageHelper.sendMessageToChannel(actionsChannel, Msg.of("setup.create.conduct"), game);
        if (offerSetupChoices) {
            offerGameModeAndExpansionChoices(game);
        }
    }

    public static void offerMapSetupChoices(Game game) {
        MessageChannel actionsChannel = game.getActionsChannel();
        SupportedLanguage lang = Lang.of(game);
        Button miltyButton = Buttons.green("miltySetup", Msg.of("setup.create.milty.button"), lang);
        Button nucleusButton =
                Buttons.green("startDraftSystem_nucleusPreset", Msg.of("setup.create.nucleus.button"), lang);
        Button addMapString = Buttons.green("addMapString~MDL", Msg.of("setup.create.map.button"), lang);
        MessageHelper.sendMessageToChannelWithButtons(
                actionsChannel, Msg.of("setup.create.map"), game, List.of(miltyButton, nucleusButton, addMapString));
    }

    private static void offerGameModeAndExpansionChoices(Game game) {
        MessageChannel actionsChannel = game.getActionsChannel();
        SupportedLanguage lang = Lang.of(game);
        List<Button> setupButtons = new ArrayList<>();
        setupButtons.add(Buttons.green("offerGameOptionButtons", Msg.of("setup.create.options.button"), lang));
        setupButtons.add(Buttons.green("getHomebrewButtons", Msg.of("setup.create.homebrew.button"), lang));
        // MessageHelper.sendMessageToChannelWithButton(
        //         actionsChannel, "Want to change Game options?\n-# `/game options`", offerOptions);

        // HomebrewService.offerGameHomebrewButtons(actionsChannel);

        setupButtons.add(Buttons.green("offerTEOptionButtons", Msg.of("setup.create.events.button"), lang));
        // MessageHelper.sendMessageToChannelWithButton(actionsChannel, "Enable Galactic Events", teOptions);

        setupButtons.add(Buttons.green("startTFGame", Msg.of("setup.create.twilightFall.button"), lang));
        // MessageHelper.sendMessageToChannelWithButton(
        //         actionsChannel,
        //         "If you want to start a Twilight's Fall Game (alternate game mode included in Thunder's Edge) use
        // this button",
        //         tfOptions);

        setupButtons.add(Buttons.green("frankenSetup", Msg.of("setup.create.franken.button"), lang));
        MessageHelper.sendMessageToChannelWithButtons(actionsChannel, Msg.of("setup.create.modes"), game, setupButtons);

        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red("setupBaseGameMode", Msg.of("setup.create.base.button"), lang));
        buttons.add(Buttons.green("chooseExp_newPoK", Msg.of("setup.create.newPok.button"), lang));
        buttons.add(Buttons.gray("chooseExp_oldPoK", Msg.of("setup.create.oldPok.button"), lang));
        buttons.add(Buttons.blue("chooseExp_te", Msg.of("setup.create.thunder.button"), lang));
        Msg expMsg = Msg.of("setup.create.expansions");
        MessageHelper.sendMessageToChannelWithButtons(actionsChannel, expMsg, game, buttons);
    }

    static void introductionToBotMapUpdatesThread(Game game) {
        ThreadChannel botThread = game.getBotMapUpdatesThread();
        if (botThread == null) {
            return;
        }
        String botGetStartedMessage =
                Msg.of("setup.create.bot").with("ping", game.getPing()).build(game);
        MessageHelper.sendMessageToChannelAndPin(botThread, botGetStartedMessage);
        MessageHelper.sendMessageToChannelAndPin(
                botThread,
                Msg.of("setup.create.liveMap")
                        .with("url", "https://www.AsyncTI4.com/game/" + game.getName())
                        .build(game));
    }

    private static void sendMessageAboutAggressionMetas(Game game) {
        String aggressionMsg = """
            Strangers playing with each other for the first time can have different aggression metas, and be unpleasantly surprised when they find themselves playing with others who don't share that meta.\
             Therefore, you can use the buttons below to anonymously share your aggression meta, and if a conflict seems apparent, you can have a conversation about it, or leave the game if the difference is too much and the conversation went badly. These have no binding effect on the game, they just are for setting expectations and starting necessary conversations at the start, rather than in a tense moment 3 weeks down the line\
            .\s
            The conflict metas are loosely classified as the following:\s
            - Friendly -- No early home system takes, only as destructive as the objectives require them to be, expects a person's four "slice" tiles to be respected, generally open to and looking for a diplomatic solution rather than a forceful one.\

            - No Strong Preference -- Can handle a friendly or aggressive environment, is ready for any trouble that comes their way, even if that trouble is someone activating their home system round 2.\

            - Aggressive -- Likes to exploit military weakness to extort and/or claim land, even early in the game, and even if the objectives don't necessarily relate. Their slice is where their plastic is, and that plastic may be in your home system.\s""";
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green("anonDeclare_Friendly", "Friendly"));
        buttons.add(Buttons.blue(
                "anonDeclare_No Strong Preference",
                Msg.of("setup.createGame.noStrongPreference.button"),
                Lang.of(game)));
        buttons.add(Buttons.red("anonDeclare_Aggressive", "Aggressive"));
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(game.getActionsChannel(), aggressionMsg, buttons);
    }

    private static void introductionToActionsChannel(Game game) {
        String actionsGetStartedMessage =
                Msg.of("setup.create.actions").with("ping", game.getPing()).build(game);
        MessageHelper.sendMessageToChannelAndPin(game.getActionsChannel(), actionsGetStartedMessage);
    }

    private static void introductionToTableTalkChannel(Game game) {
        TextChannel chatChannel = game.getTableTalkChannel();
        String tabletalkGetStartedMessage =
                Msg.of("setup.create.tableTalk").with("ping", game.getPing()).build(game);
        // +
        // game.getPing()
        // + " if you are playing with strangers, you should take a few moments at the start here to discuss how you're
        // going handle disputes and take-backs. Async is an odd format, it can get messy "
        // +
        // "and takebacks are often not only advisable but necessary. A common standard is no new relevant information,
        // but if you wish to get more specific or do something else (like you can only takeback if the whole table says
        // so) then state that here. \n"
        // +
        // "Regarding disputes, playing a diplomatic game with strangers online, with no tone to go off of or human face
        // to empathize with, can often lead to harsh words and hurt feelings. No matter what happens mechanically in
        // the game, you should always "
        // +
        // "strive to treat the other people with respect, patience, and hopefully kindness. If you cannot, you should
        // step away, and if you ever feel the need to leave a game permanently, we do have a replacement system that
        // gets a fair amount of use (ping a bothelper for specifics)";
        MessageHelper.sendMessageToChannelAndPin(chatChannel, tabletalkGetStartedMessage);
        StartPhaseService.postSurveyResults(game);
    }

    private static void introductionForNewPlayers(Game game) {
        List<Player> newPlayers = new ArrayList<>();
        TextChannel chatChannel = game.getTableTalkChannel();
        ThreadChannel botThread = game.getBotMapUpdatesThread();

        // Find new players
        for (Player player : game.getPlayers().values()) {
            if (ButtonHelper.isPlayerNew(player.getUserID())) {
                newPlayers.add(player);
            }
        }
        if (newPlayers.isEmpty()) {
            return;
        }

        chatChannel
                .createThreadChannel(GameThreadNames.in(Lang.of(game)).newPlayers())
                .setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_1_WEEK)
                .queue(
                        introThread -> {
                            try {
                                StringBuilder msg = new StringBuilder();
                                for (Player p : newPlayers) {
                                    msg.append(p.getRepresentation());
                                }
                                msg.append(getNewPlayerInfoText(Lang.of(game)));
                                String message = msg.toString();
                                if (botThread != null) {
                                    message = message.replace("the bot-map-updates thread", botThread.getJumpUrl())
                                            .replace(
                                                    GameThreadNames.botMapMention(Lang.of(game)),
                                                    botThread.getJumpUrl());
                                }
                                MessageHelper.sendMessageToChannel(introThread, message);
                                BufferedImage colorsImage = ImageHelper.readScaled(
                                        ImageResources.extra("Compiled_Async_colors.png"), 731, 593);
                                FileUpload fileUpload = ImageUploads.createFileUpload(colorsImage, "colors");
                                MessageHelper.sendFileUploadToChannel(introThread, fileUpload);
                            } catch (Exception e) {
                                BotLogger.error(new LogOrigin(game), "newPlayerIntro", e);
                            }
                        },
                        null);
    }

    /**
     * @param guild   guild to invite users to
     * @param members list of users
     * @param channel channel to post message to
     * @return the list of missing members
     */
    public static List<Member> inviteUsersToServer(Guild guild, List<Member> members, MessageChannel channel) {
        return inviteUsersToServer(guild, members, channel, null, SupportedLanguage.EN);
    }

    private static List<Member> inviteUsersToServer(
            Guild guild, List<Member> members, MessageChannel channel, String gameName, SupportedLanguage language) {
        List<String> guildMemberIDs =
                guild.getMembers().stream().map(ISnowflake::getId).toList();
        List<Member> missingMembers = new ArrayList<>();
        for (Member member : members) {
            if (!guildMemberIDs.contains(member.getId())) {
                missingMembers.add(member);
            }
        }
        if (!missingMembers.isEmpty()) {
            String mentions = missingMembers.stream().map(Member::getAsMention).collect(Collectors.joining("\n> "));
            Msg invite = Msg.of("setup.invite.join")
                    .with("server", guild.getName())
                    .with("url", Helper.getGuildInviteURL(guild, missingMembers.size() + 15))
                    .with("players", mentions);
            MessageHelper.sendMessageToChannel(channel, invite, language);
            Msg msg2 = Msg.of("setup.invite.help");
            String findGameButtonId = gameName == null ? "pingGame" : "pingGame_" + gameName;
            Button findGameButton = Buttons.green(findGameButtonId, Msg.of("setup.invite.locate.button"), language);
            Button resendInvite =
                    Buttons.blue("resendInvite_" + guild.getId(), Msg.of("setup.invite.resend.button"), language);
            MessageHelper.sendMessageToChannelWithButtons(
                    channel, msg2, language, List.of(findGameButton, resendInvite));
        }
        return missingMembers;
    }

    public static String getNextPbdGameName() {
        String nextGameName;
        do {
            nextGameName = "pbd" + GameManager.getAndIncrementLatestPbdNumber();
        } while (ReserveGameNumberService.isGameNumReserved(nextGameName));
        return nextGameName;
    }

    @Nullable
    public static String getLastPbdGameName() {
        int latestPbdNumber = GameManager.getLatestPbdNumber();
        if (latestPbdNumber == 0) {
            return null;
        }
        return "pbd" + latestPbdNumber;
    }

    public static boolean gameOrRoleAlreadyExists(String name) {
        List<Guild> guilds = JdaService.jda.getGuilds();
        List<String> gameAndRoleNames = new ArrayList<>();

        // GET ALL PBD ROLES FROM ALL GUILDS
        for (Guild guild : guilds) {
            // EXISTING ROLE NAMES
            for (Role role : guild.getRoles()) {
                gameAndRoleNames.add(role.getName());
            }
        }

        // GET ALL EXISTING PBD MAP NAMES
        gameAndRoleNames.addAll(GameManager.getGameNames());

        // CHECK
        return gameAndRoleNames.contains(name);
    }

    @Nullable
    private static Guild getServerWithMostCapacity() {
        List<Guild> guilds = JdaService.serversToCreateNewGamesOn.stream()
                .filter(CreateGameService::serverHasRoomForNewFullCategory)
                .sorted(Comparator.comparing(CreateGameService::getServerCapacityForNewGames))
                .toList();

        if (guilds.isEmpty() && serverHasRoomForNewFullCategory(JdaService.guildPrimary)) {
            return JdaService.guildPrimary;
        }

        if (guilds.isEmpty()) {
            BotLogger.warning(
                    "`CreateGameService.getServerWithMostCapacity` No available servers to create a new game category");
            return null;
        }

        String debugText = guilds.stream()
                .map(g -> g.getName() + ": " + getServerCapacityForNewGames(g))
                .collect(Collectors.joining("\n"));
        BotLogger.info("Server Game Capacity Check:\n" + debugText);
        return guilds.getLast();
    }

    public static boolean serverCanHostNewGame(Guild guild) {
        return guild != null && serverHasRoomForNewRole(guild) && serverHasRoomForNewChannels(guild);
    }

    private static boolean serverHasRoomForNewRole(Guild guild) {
        int roleCount = guild.getRoles().size();
        if (roleCount >= MAX_ROLE_COUNT) {
            BotLogger.warning("`CreateGameService.serverHasRoomForNewRole` Cannot create a new role. Server **"
                    + guild.getName() + "** currently has **" + roleCount + "** / 250 roles.");
            return false;
        }
        return true;
    }

    public static int getServerCapacityForNewGames(Guild guild) {
        int roleCount = guild.getRoles().size();
        int gameCountByRole = MAX_ROLE_COUNT - roleCount;

        int channelCount = guild.getChannels().size();
        int gameCountByChannel = (MAX_CHANNEL_COUNT - channelCount) / 2;

        return Math.min(gameCountByRole, gameCountByChannel);
    }

    private static boolean serverHasRoomForNewFullCategory(Guild guild) {
        if (guild == null) return false;

        int maxGamesPerCategory = getMaxGamesPerCategory();

        // SPACE FOR ROLES
        int roleCount = guild.getRoles().size();
        if (roleCount > (MAX_ROLE_COUNT - maxGamesPerCategory)) {
            BotLogger.warning(
                    "`CreateGameService.serverHasRoomForNewFullCategory` Cannot create a new category. Server **"
                            + guild.getName() + "** currently has **" + roleCount
                            + "** roles and a new category requires space for " + maxGamesPerCategory + " roles.");
            return false;
        }

        // SPACE FOR CHANNELS
        int channelCount = guild.getChannels().size();
        int channelCountRequiredForNewCategory = getChannelCountForNewCategory();
        if (channelCount > (MAX_CHANNEL_COUNT - channelCountRequiredForNewCategory)) {
            BotLogger.warning(
                    "`CreateGameService.serverHasRoomForNewFullCategory` Cannot create a new category. Server **"
                            + guild.getName() + "** currently has " + channelCount
                            + " / 500 channels and a new category requires space for "
                            + channelCountRequiredForNewCategory
                            + " new channels (including 1 for the category itself)");
            return false;
        }

        return true;
    }

    private static int getMaxGamesPerCategory() {
        int maxGamesPerCategory = GlobalSettings.ImplementedSettings.MAX_GAMES_PER_CATEGORY.getAsInt(10);
        return Math.clamp(maxGamesPerCategory, 1, 25);
    }

    private static int getChannelCountForNewCategory() {
        return 1 + 2 * getMaxGamesPerCategory();
    }

    public static float getChannelCountRequiredForEachGame() {
        return (1.0f * getChannelCountForNewCategory()) / (1.0f * getMaxGamesPerCategory());
    }

    public static boolean hasRoomForGameAndCategory(Guild guild) {
        return guild.getChannels().size() <= MAX_CHANNEL_COUNT - 3;
    }

    private static boolean serverHasRoomForNewChannels(Guild guild) {
        int channelCount = guild.getChannels().size();
        int channelsCountRequiredForNewGame = 2;
        if (channelCount > (MAX_CHANNEL_COUNT - channelsCountRequiredForNewGame)) {
            BotLogger.warning("`CreateGameService.serverHasRoomForNewChannels` Cannot create new channels. Server **"
                    + guild.getName() + "** currently has " + channelCount + " channels.");
            return false;
        }
        return true;
    }

    public static String getCategoryNameForGame(String gameName) {
        if (!gameName.startsWith("pbd")) {
            return null;
        }
        String gameNumberStr = StringUtils.substringAfter(gameName, "pbd");
        if (!Helper.isInteger(gameNumberStr)) {
            return null;
        }

        // Find existing category name
        int gameNumber = Integer.parseInt(gameNumberStr);
        for (Category category : getAllAvailablePBDCategories()) {
            try {
                int lowerBound = Integer.parseInt(StringUtils.substringBetween(category.getName(), "PBD #", "-"));
                int upperBound = Integer.parseInt(
                        StringUtils.substringBefore(StringUtils.substringAfter(category.getName(), "-"), " "));
                if (lowerBound <= gameNumber && gameNumber <= upperBound) {
                    return category.getName();
                }
            } catch (Exception e) {
                // BotLogger.warning("Could not parse integers within category name: " +
                // category.getName(), e);
            }
        }

        // Derive a category name logically
        int maxGamesPerCategory = getMaxGamesPerCategory();
        if (maxGamesPerCategory == 1) {
            return "PBD #" + gameNumber;
        }

        int gameNumberMod = gameNumber % maxGamesPerCategory;
        int lowerBound = gameNumber - gameNumberMod;
        int upperBound = lowerBound + maxGamesPerCategory - 1;
        return "PBD #" + lowerBound + "-" + upperBound;
    }

    public static List<Category> getAllAvailablePBDCategories() {
        return JdaService.getAvailablePBDCategories();
    }

    public static Category createNewGameCategory(String categoryName) {
        Guild guild = getServerWithMostCapacity();
        if (guild == null) {
            BotLogger.warning(
                    "`CreateGameService.createNewGameCategory` No available servers to create a new game category");
            return null;
        }

        List<Category> categories = JdaService.jda.getCategoriesByName(categoryName, false);
        if (!categories.isEmpty()) {
            String message = categories.stream().map(Channel::getAsMention).collect(Collectors.joining("\n"));
            BotLogger.info("Game Channel Creation - Category Already Exists:\n" + message);
            return categories.getFirst();
        }

        return hasRoomForGameAndCategory(guild) ? createGameCategory(guild, categoryName) : null;
    }

    public static Category createGameCategory(Guild guild, String categoryName) {
        EnumSet<Permission> allow = EnumSet.of(Permission.VIEW_CHANNEL);
        EnumSet<Permission> deny = EnumSet.of(Permission.VIEW_CHANNEL);
        Role bothelperRole = DiscordRoleUtility.getRole(
                DiscordLanguageConstants.ENGLISH.names().helper(), guild);
        Role spectatorRole = DiscordRoleUtility.getRole("Spectator", guild);
        Role everyoneRole = DiscordRoleUtility.getRole("@everyone", guild);
        ChannelAction<Category> createCategoryAction = guild.createCategory(categoryName);
        if (bothelperRole != null)
            createCategoryAction =
                    createCategoryAction.addRolePermissionOverride(bothelperRole.getIdLong(), allow, null);
        if (spectatorRole != null)
            createCategoryAction =
                    createCategoryAction.addRolePermissionOverride(spectatorRole.getIdLong(), allow, null);
        if (everyoneRole != null)
            createCategoryAction = createCategoryAction.addRolePermissionOverride(everyoneRole.getIdLong(), null, deny);
        return createCategoryAction.complete();
    }

    public static String getNewPlayerInfoText() {
        return getNewPlayerInfoText(SupportedLanguage.EN);
    }

    public static String getNewPlayerInfoText(SupportedLanguage language) {
        String text = HelpFiles.read("NewPlayerIntro.txt", language);
        return text == null ? "NewPlayerIntro HELP FILE IS BLANK" : text;
    }

    public static boolean isLockedFromCreatingGames(GenericInteractionCreateEvent event) {
        if (isExemptFromCreationLock(event)) {
            return false;
        }

        return UserSettingsManager.get(event.getUser().getId()).isLockedFromCreatingGames();
    }

    public static void lockFromCreatingGames(GenericInteractionCreateEvent event) {
        if (isExemptFromCreationLock(event)) {
            return;
        }
        var userSettings = UserSettingsManager.get(event.getUser().getId());
        userSettings.setLockedFromCreatingGamesUntil(LocalDateTime.now().plusMinutes(10));
        UserSettingsManager.save(userSettings);
    }

    private static boolean isExemptFromCreationLock(GenericInteractionCreateEvent event) {
        return CommandHelper.hasRole(event, JdaService.bothelperRoles)
                || DiscordLanguageConstants.RUSSIAN.canLaunch(event.getMember(), event.getChannel());
    }

    public static boolean isGameCreationAllowed() {
        return GlobalSettings.getSetting(
                GlobalSettings.ImplementedSettings.ALLOW_GAME_CREATION.toString(), Boolean.class, Boolean.TRUE);
    }

    public String autoGenerateGameName() {
        // spotless:off
        // if these words are changed, please replace them in place, to avoid disrupting the generation algorithm
        // i.e. avoid deleting a word and putting a new word at the end, instead put the new word where the old word was
        List<String> words = new ArrayList<>(Arrays.asList(
            "Relativity", "Photon", "Crystalline", "Exoplanet", "Lunar", "Ecosystem", "Metastable", "Halogen",
            "Fluorescence", "Helium", "Tachyon", "Jetpack", "Pluto", "Interstellar", "Cryptography", "Blueprint",
            "Fission", "Disruptor", "Monolith", "Domino", "Doppelganger", "Freefall", "Zeta", "Hypocube",
            "Levitation", "Chemical", "Biohazard", "Frequency", "Equinox", "Extrapolate", "Nanocarbon", "Cygnus",
            "Labyrinth", "Zenith", "Acidic", "Oxygen", "Primordial", "Havoc", "Neutrino", "Vorpal",
            "Solstice", "Qubit", "Cephalopod", "Vertebrate", "Magnetron", "Obelisk", "Yggdrasil", "Jargon",
            "Compass", "Machination", "Incorporeal", "Electron", "Maglev", "Radiant", "Cosmology", "Tensor",
            "Cryosleep", "Incandescent", "Eigenvector", "Atomizer", "Retina", "Dragonfly", "Nanotube",  "Mnemonic",
            "Muon", "Convex", "Nulldrive", "Failsafe", "Equilibrium", "Abyss", "Hydra", "Friction",
            "Equatorial", "Incursion", "Solenoid", "Illusion", "Inhibitor", "Sundial", "Microchip", "Krypton",
            "Gravitational", "Entropy", "Taurus", "Hyperion", "Deuterium", "Voltage", "Viscosity", "Logarithm",
            "Centrifuge", "Mercury", "Ioniser", "Parabola", "Starlight", "Hydrocarbon", "Precursor", "Scorpius",
            "Covalent", "Paradox", "Chromosome", "Incognita", "Polarity", "Wintermute", "Imprint", "Overclock",
            "Thermodynamics", "Zephyr", "Quadrant", "Cortex", "Luminance", "Irradiated", "Polymer", "Fluctuation",
            "Cryogenics", "Pegasus", "Ferrocore", "Quaternary", "Ultrasonic", "Quasar", "Kinetic", "Chimera",
            "Turbine", "Transduction", "Isotope", "Quicksilver", "Jovian", "Lateral", "Lithium", "Neurotoxin",
            "Osmosis", "Thunderchild", "Piezoelectric", "Ablation", "Gigawatt", "Leviathan", "Moonstone", "Emerald",
            "Toxicology", "Immaterial", "Disintegration", "Harmonics", "Android", "Constellation", "Parallax", "Cyborg",
            "Tesseract", "Jupiter", "Volatile", "Moebius", "Uranium", "Phoenix", "Hardwired", "Uninhabitable",
            "Phosphorus", "Horizon", "Oscillation", "Waveform", "Banshee", "Dissonance", "Omicron", "Xenobiology",
            "Continuum", "Spacetime", "Eclipse", "Ultimatum", "Junkyard", "Inertia", "Hovercraft", "Symbiotic",
            "Cellular", "Celestial", "Instability", "Decontamination", "Valence", "Diffusion", "Fractal", "Radioactive",
            "Caduceus", "Quotient", "Atmosphere", "Apparatus", "Infosphere", "Juggernaut", "Pendulum", "Spectral",
            "Harbinger", "Venus", "Lambda", "Alkaline", "Voyage", "Ozone", "Iota", "Synapse",
            "Datastream", "Redshift", "Cerebral", "Fungi", "Wetware", "Dendrite", "Ziggurat", "Vermilion",
            "Neptune", "Pathology", "Orthogonal", "Yesteryear", "Dinosaur", "Andromeda", "Catalyst", "Fabricator",
            "Portal", "Molecular", "Encryption", "Hydrogen", "Theta", "Angstrom", "Epoch", "Digital",
            "Sentinel", "Synchronisation", "Coriolis", "Comet", "Resonance", "Topography", "Gargoyle", "Forcefield",
            "Citadel", "Hologram", "Circuitry", "Gemini", "Cyberspace", "Graphite", "Synthetic", "Trajectory",
            "Nitrogen", "Odyssey", "Bioluminescence", "Lagrange", "Lightspeed", "Helix", "Photosynthesis", "Interface",
            "Nanite", "Glacier", "Astrolabe", "Ultraviolet", "Enthalpy", "Observatory", "Solar", "Vacuum",
            "Infrared", "Kaleidoscope", "Magnetosphere", "Gyroscope", "Diamond", "Optic", "Enzyme", "Causality"));
        // extra words: "Waypoint", "Faraday", "Perihelion", "Penumbra", "Barycentric", "Helical", "Stoichiometry", "Mechatronic", "Cognitive", "Newtonian"
        // avoid words that are similar to names of TI4 components (or parts thereof) e.g. "Quantum"
        // also avoid words that are similar to existing words or the list e.g. "Cyberspace" -> Nullspace", "Subspace", "Hyperspace"
        // spotless:on

        return RandomHelper.current()
                .ints(0, words.size())
                .distinct()
                .limit(3)
                .mapToObj(words::get)
                .collect(Collectors.joining("-"));
    }
}
