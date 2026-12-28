package ti4.discord.interactions.buttons.handlers.matchmaking;

import static ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions.MAX_QUEUE_TIME_OPTIONS_TO_HOURS;
import static ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions.PACE_RESTRICTION_OPTIONS;
import static ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions.PLAYER_COUNT_OPTIONS;
import static ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions.RESTRICTION_OPTIONS;
import static ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions.SLOWER_PACE_OPTION;
import static ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions.VICTORY_POINT_OPTIONS;
import static ti4.helpers.StringHelper.pluralize;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.checkboxgroup.CheckboxGroup;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.label.LabelChildComponent;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.modals.ModalInteraction;
import net.dv8tion.jda.api.interactions.modals.ModalMapping;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.game.CreateGameButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedPlayer;
import ti4.helpers.TIGLHelper;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.message.componentsV2.PanelPickers;
import ti4.service.game.CreateGameLaunchPostService;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.statistics.UserGameInfoService;
import ti4.spring.service.statistics.matchmaking.queue.MatchmakerService;
import ti4.spring.service.statistics.matchmaking.queue.MatchmakingPool;
import ti4.spring.service.statistics.matchmaking.queue.MatchmakingQueueSearchService;
import ti4.spring.service.statistics.matchmaking.queue.PartyValidator;
import ti4.spring.service.statistics.matchmaking.queue.PlayerSearchCriteria;
import ti4.spring.service.statistics.matchmaking.queue.ViewMatchmakingQueueService;

@UtilityClass
public class MatchmakingButtonHandler {

    private static final String QUEUE_FOR_GAME_BUTTON_ID = "queueForGame~MDL";
    private static final String QUEUE_FOR_TIGL_BUTTON_ID = "queueForTigl~MDL";
    private static final String SEARCH_FOR_PLAYERS_BUTTON_ID = "searchForPlayers~MDL";
    private static final String FORM_GROUP_BUTTON_ID = "formGroup~MDL";
    private static final String LEAVE_QUEUE_BUTTON_ID = "leaveQueueForGame";
    private static final String VIEW_QUEUE_BUTTON_ID = "viewMatchmakingQueue";
    private static final String ADDITIONAL_SETTINGS_BUTTON_ID = "queueForGameAdditionalSettings~MDL";
    private static final String LEAVE_MATCHMAKING_BUTTON_ID = "leaveMatchmaking";
    private static final String CANCEL_SEARCH_CONFIRM_BUTTON_ID = "cancelMatchmakingSearchConfirm";
    private static final String CANCEL_SEARCH_DECLINE_BUTTON_ID = "cancelMatchmakingSearchDecline";
    private static final String QUEUE_FOR_GAME_MODAL_ID = "queueForGameModal";
    private static final String QUEUE_FOR_TIGL_MODAL_ID = "queueForTiglModal";
    private static final String SEARCH_FOR_PLAYERS_MODAL_ID = "searchForPlayersModal";
    private static final String SEARCH_FOR_PLAYERS_TIGL_MODAL_ID = "searchForPlayersTiglModal";
    private static final String FORM_GROUP_MODAL_ID = "formGroupModal";
    private static final String ADDITIONAL_SETTINGS_MODAL_ID = "queueForGameAdditionalSettingsModal";

    private static final String EXPANSIONS_ID = "queue_expansions";
    private static final String PLAYER_COUNTS_ID = "queue_player_counts";
    private static final String VICTORY_POINTS_ID = "queue_victory_points";
    private static final String PACE_RESTRICTIONS_ID = "queue_pace_restrictions";
    private static final String RESTRICTIONS_ID = "queue_restrictions";
    private static final String MAX_QUEUE_TIME_ID = "queue_max_time";
    private static final String LANGUAGES_ID = "queue_languages";
    private static final String AVOID_PLAYERS_ID = "queue_avoid_players";
    private static final String GROUP_MEMBERS_ID = "queue_group_members";
    private static final String TIGL_RANKS_ID = "queue_tigl_ranks";

    private static final String DEFAULT_MAX_QUEUE_TIME = MatchmakingOptions.DEFAULT_MAX_QUEUE_TIME_OPTION;
    private static final List<String> DEFAULT_EXPANSION_OPTIONS =
            List.of(MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION);
    private static final List<String> DEFAULT_PLAYER_COUNT_OPTIONS = List.of("6");
    private static final List<String> DEFAULT_VICTORY_POINT_OPTIONS = List.of("10");
    private static final List<String> DEFAULT_PACE_OPTIONS = List.of(SLOWER_PACE_OPTION);
    private static final List<String> DEFAULT_RESTRICTION_OPTIONS =
            List.of(MatchmakingOptions.SIMILAR_ACTIVE_HOURS_OPTION);
    private static final List<String> DEFAULT_TIGL_RANK_OPTIONS = List.of(MatchmakingOptions.UNRANKED_OPTION);

    private static final int MAX_GROUP_MEMBERS = 7;
    private static final int TIGL_PLAYER_COUNT = 6;
    private static final int MAX_AVOID_PLAYERS = 25;

    @ButtonHandler(value = QUEUE_FOR_GAME_BUTTON_ID, save = false)
    public static void offerQueueForGameModal(ButtonInteractionEvent event) {
        if (cannotQueue(event)) return;
        event.replyModal(buildQueueModal(event, QUEUE_FOR_GAME_MODAL_ID, queueText(event, "setup.queue.find")))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler(value = QUEUE_FOR_TIGL_BUTTON_ID, save = false)
    public static void offerQueueForTiglModal(ButtonInteractionEvent event) {
        if (DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())) {
            event.reply(queueText(event, "setup.queue.noTigl"))
                    .setEphemeral(true)
                    .queue();
            return;
        }
        if (cannotQueue(event)) return;
        int groupSize =
                MatchmakerService.get().partyMemberIds(event.getUser().getId()).size();
        if (groupSize > TIGL_PLAYER_COUNT) {
            event.reply("Your group has " + groupSize + " players, but TIGL games are for " + TIGL_PLAYER_COUNT
                            + ". Use the Leave Queue button to leave your group first.")
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        event.replyModal(buildTiglQueueModal(event, QUEUE_FOR_TIGL_MODAL_ID, "Queue for TIGL"))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler(value = SEARCH_FOR_PLAYERS_BUTTON_ID, save = false)
    public static void offerSearchForPlayersModal(ButtonInteractionEvent event) {
        if (MatchmakerService.isQueueingDisabled()) {
            event.reply(queueText(event, "setup.queue.disabled"))
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        if (MatchmakingQueueSearchService.get().isRegistered(event.getChannelId())) {
            offerCancelSearchPrompt(event);
            return;
        }
        Modal modal = isTiglThread(event) ? buildTiglSearchModal(event) : buildSearchModal(event);
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void offerCancelSearchPrompt(ButtonInteractionEvent event) {
        Button yes = Buttons.red(CANCEL_SEARCH_CONFIRM_BUTTON_ID, queueText(event, "game.summary.yes"));
        Button no = Buttons.gray(CANCEL_SEARCH_DECLINE_BUTTON_ID, queueText(event, "game.summary.no"));
        event.reply(queueText(event, "setup.queue.cancel"))
                .setEphemeral(true)
                .addComponents(ActionRow.of(yes, no))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler(value = CANCEL_SEARCH_CONFIRM_BUTTON_ID, save = false)
    public static void cancelMatchmakingSearch(ButtonInteractionEvent event) {
        if (!MatchmakingQueueSearchService.get().remove(event.getChannelId())) {
            editPrompt(event, queueText(event, "setup.queue.wasAbsent"));
            return;
        }
        announceLeftMatchmaking(event);
        editPrompt(event, queueText(event, "setup.queue.removed"));
    }

    @ButtonHandler(value = LEAVE_MATCHMAKING_BUTTON_ID, save = false)
    public static void leaveMatchmaking(ButtonInteractionEvent event) {
        if (!MatchmakingQueueSearchService.get().remove(event.getChannelId())) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, queueText(event, "setup.queue.absent"));
            return;
        }
        announceLeftMatchmaking(event);
    }

    private static void announceLeftMatchmaking(ButtonInteractionEvent event) {
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("setup.queue.stop")
                        .with("player", event.getUser().getEffectiveName())
                        .build(MatchmakingPool.of(event.getChannel()).language()));
    }

    @ButtonHandler(value = CANCEL_SEARCH_DECLINE_BUTTON_ID, save = false)
    public static void keepMatchmakingSearch(ButtonInteractionEvent event) {
        editPrompt(event, queueText(event, "setup.queue.kept"));
    }

    private static void editPrompt(ButtonInteractionEvent event, String message) {
        event.getHook().editOriginal(message).setComponents().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static boolean isTiglThread(ButtonInteractionEvent event) {
        return !DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())
                && CreateGameLaunchPostService.MAKING_TIGL_GAMES_CHANNEL.equalsIgnoreCase(getParentForumName(event));
    }

    private static String getParentForumName(ButtonInteractionEvent event) {
        if (!(event.getChannel() instanceof ThreadChannel thread)) {
            return null;
        }
        return thread.getParentChannel().getName();
    }

    @ButtonHandler(value = FORM_GROUP_BUTTON_ID, save = false)
    public static void offerFormGroupModal(ButtonInteractionEvent event) {
        if (cannotForm(event)) return;

        EntitySelectMenu memberSelect = PanelPickers.users(GROUP_MEMBERS_ID, null, List.of(), 1, MAX_GROUP_MEMBERS);
        Modal modal = Modal.create(FORM_GROUP_MODAL_ID, queueText(event, "setup.queue.form"))
                .addComponents(PanelPickers.inForm(queueText(event, "setup.queue.members"), memberSelect))
                .build();
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static boolean missingRussianResources(GenericInteractionCreateEvent event) {
        return DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())
                && !DiscordLanguageConstants.RUSSIAN.ready(event.getGuild());
    }

    private static String queueText(
            net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent event, String key) {
        return Msg.of(key).build(MatchmakingPool.of(event.getChannel()).language());
    }

    public static List<Button> russianPanel() {
        var language = DiscordLanguageConstants.RUSSIAN.language();
        return List.of(
                Buttons.green(QUEUE_FOR_GAME_BUTTON_ID, Msg.of("setup.queue.play"), language),
                Buttons.red(LEAVE_QUEUE_BUTTON_ID, Msg.of("setup.queue.leave"), language),
                Buttons.blue(VIEW_QUEUE_BUTTON_ID, Msg.of("setup.queue.view"), language),
                Buttons.green(FORM_GROUP_BUTTON_ID, Msg.of("setup.queue.group"), language),
                Buttons.gray(ADDITIONAL_SETTINGS_BUTTON_ID, Msg.of("setup.queue.settings"), language));
    }

    private static boolean cannotQueue(ButtonInteractionEvent event) {
        MatchmakerService matchmakerService = MatchmakerService.get();
        if (MatchmakerService.isQueueingDisabled()) {
            event.reply(queueText(event, "setup.queue.disabled"))
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return true;
        }
        if (matchmakerService.inOtherPool(event.getUser().getId(), MatchmakingPool.of(event.getChannel()))) {
            event.reply(queueText(event, "setup.queue.other"))
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return true;
        }
        if (matchmakerService.isUserQueued(event.getUser().getId())) {
            event.reply(queueText(event, "setup.queue.queued"))
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return true;
        }
        return false;
    }

    private static boolean cannotForm(ButtonInteractionEvent event) {
        MatchmakerService matchmakerService = MatchmakerService.get();
        if (MatchmakerService.isQueueingDisabled()) {
            event.reply(queueText(event, "setup.queue.disabled"))
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return true;
        }
        if (matchmakerService.isUserInParty(event.getUser().getId())) {
            event.reply(queueText(event, "setup.queue.grouped"))
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return true;
        }
        return false;
    }

    private static Modal buildQueueModal(ButtonInteractionEvent event, String modalId, String title) {
        String userId = event.getUser().getId();
        UserSettings userSettings = UserSettingsManager.get(userId);
        List<String> groupMemberIds = MatchmakerService.get().partyMemberIds(userId);

        final boolean REQUIRE_SELECTION = true;
        LabelChildComponent expansions = buildMultiSelect(
                event,
                EXPANSIONS_ID,
                MatchmakingOptions.EXPANSION_OPTIONS,
                userSettings.getMatchmakingExpansions(),
                DEFAULT_EXPANSION_OPTIONS,
                REQUIRE_SELECTION);
        LabelChildComponent playerCounts = buildMultiSelect(
                event,
                PLAYER_COUNTS_ID,
                groupPlayerCountOptions(groupMemberIds.size()),
                userSettings.getMatchmakingPlayerCounts(),
                DEFAULT_PLAYER_COUNT_OPTIONS,
                REQUIRE_SELECTION);
        LabelChildComponent victoryPoints = buildMultiSelect(
                event,
                VICTORY_POINTS_ID,
                VICTORY_POINT_OPTIONS,
                userSettings.getMatchmakingVictoryPointGoals(),
                DEFAULT_VICTORY_POINT_OPTIONS,
                REQUIRE_SELECTION);
        LabelChildComponent paces = buildMultiSelect(
                event,
                PACE_RESTRICTIONS_ID,
                groupPaceOptions(groupMemberIds),
                userSettings.getMatchmakingPaces(),
                DEFAULT_PACE_OPTIONS,
                REQUIRE_SELECTION);
        Modal.Builder modal = Modal.create(modalId, title)
                .addComponents(Label.of(queueText(event, "game.summary.expansions"), expansions))
                .addComponents(Label.of(queueText(event, "setup.queue.count"), playerCounts))
                .addComponents(Label.of(queueText(event, "setup.queue.goal"), victoryPoints))
                .addComponents(Label.of(queueText(event, "setup.queue.pace"), paces));

        List<String> restrictionOptions = groupRestrictionOptions(groupMemberIds);
        if (!restrictionOptions.isEmpty()) {
            CheckboxGroup restrictions = buildCheckboxGroup(
                    event,
                    RESTRICTIONS_ID,
                    restrictionOptions,
                    userSettings.getMatchmakingRestrictions(),
                    userSettings.hasConfiguredMatchmakingRestrictions() ? List.of() : DEFAULT_RESTRICTION_OPTIONS,
                    !REQUIRE_SELECTION);
            modal.addComponents(Label.of(queueText(event, "setup.queue.filters"), restrictions));
        }
        return modal.build();
    }

    private static Modal buildTiglQueueModal(ButtonInteractionEvent event, String modalId, String title) {
        String userId = event.getUser().getId();
        UserSettings userSettings = UserSettingsManager.get(userId);
        List<String> groupMemberIds = MatchmakerService.get().partyMemberIds(userId);

        final boolean REQUIRE_SELECTION = true;
        LabelChildComponent victoryPoints = buildMultiSelect(
                event,
                VICTORY_POINTS_ID,
                VICTORY_POINT_OPTIONS,
                userSettings.getMatchmakingVictoryPointGoals(),
                DEFAULT_VICTORY_POINT_OPTIONS,
                REQUIRE_SELECTION);
        LabelChildComponent paces = buildMultiSelect(
                event,
                PACE_RESTRICTIONS_ID,
                groupPaceOptions(groupMemberIds),
                userSettings.getMatchmakingPaces(),
                DEFAULT_PACE_OPTIONS,
                REQUIRE_SELECTION);
        List<String> rankOptions =
                allowedTiglRanks(groupUsers(event.getUser(), groupMemberIds), MatchmakingOptions.TIGL_RANK_OPTIONS);
        LabelChildComponent ranks = buildMultiSelect(
                event, TIGL_RANKS_ID, rankOptions, List.of(), highestRankOnly(rankOptions), REQUIRE_SELECTION);
        Modal.Builder modal = Modal.create(modalId, title)
                .addComponents(Label.of(queueText(event, "setup.queue.goal"), victoryPoints))
                .addComponents(Label.of(queueText(event, "setup.queue.pace"), paces))
                .addComponents(Label.of("Rank", ranks));

        List<String> restrictionOptions = groupRestrictionOptions(groupMemberIds);
        if (!restrictionOptions.isEmpty()) {
            CheckboxGroup restrictions = buildCheckboxGroup(
                    event,
                    RESTRICTIONS_ID,
                    restrictionOptions,
                    userSettings.getMatchmakingRestrictions(),
                    userSettings.hasConfiguredMatchmakingRestrictions() ? List.of() : DEFAULT_RESTRICTION_OPTIONS,
                    !REQUIRE_SELECTION);
            modal.addComponents(Label.of(queueText(event, "setup.queue.filters"), restrictions));
        }
        return modal.build();
    }

    // A game will have exactly one expansion, player count, victory point goal, and pace, so the
    // search modal only allows a single selection for each - unlike the queue modal, where multiple
    // selections mean "any of these is fine".
    private static Modal buildSearchModal(ButtonInteractionEvent event) {
        String userId = event.getUser().getId();
        UserSettings userSettings = UserSettingsManager.get(userId);
        List<String> gameMemberIds =
                memberIds(signedUpMembersOrPresser(event.getMessage(), event.getGuild(), event.getMember()));

        StringSelectMenu expansions = buildSingleSelect(
                event,
                EXPANSIONS_ID,
                MatchmakingOptions.EXPANSION_OPTIONS,
                userSettings.getMatchmakingExpansions(),
                DEFAULT_EXPANSION_OPTIONS);
        StringSelectMenu playerCounts = buildSingleSelect(
                event,
                PLAYER_COUNTS_ID,
                groupPlayerCountOptions(gameMemberIds.size()),
                userSettings.getMatchmakingPlayerCounts(),
                DEFAULT_PLAYER_COUNT_OPTIONS);
        StringSelectMenu victoryPoints = buildSingleSelect(
                event,
                VICTORY_POINTS_ID,
                VICTORY_POINT_OPTIONS,
                userSettings.getMatchmakingVictoryPointGoals(),
                DEFAULT_VICTORY_POINT_OPTIONS);
        StringSelectMenu paces = buildSingleSelect(
                event,
                PACE_RESTRICTIONS_ID,
                groupPaceOptions(gameMemberIds),
                userSettings.getMatchmakingPaces(),
                DEFAULT_PACE_OPTIONS);
        Modal.Builder modal = Modal.create(SEARCH_FOR_PLAYERS_MODAL_ID, queueText(event, "setup.queue.search"))
                .addComponents(Label.of(queueText(event, "setup.queue.expansion"), expansions))
                .addComponents(Label.of(queueText(event, "setup.queue.count"), playerCounts))
                .addComponents(Label.of(queueText(event, "setup.queue.goal"), victoryPoints))
                .addComponents(Label.of(queueText(event, "setup.queue.pace"), paces));

        List<String> restrictionOptions = groupRestrictionOptions(gameMemberIds);
        if (!restrictionOptions.isEmpty()) {
            CheckboxGroup restrictions = buildCheckboxGroup(
                    event,
                    RESTRICTIONS_ID,
                    restrictionOptions,
                    userSettings.getMatchmakingRestrictions(),
                    userSettings.hasConfiguredMatchmakingRestrictions() ? List.of() : DEFAULT_RESTRICTION_OPTIONS,
                    false);
            modal.addComponents(Label.of(queueText(event, "setup.queue.filters"), restrictions));
        }
        return modal.build();
    }

    private static Modal buildTiglSearchModal(ButtonInteractionEvent event) {
        String userId = event.getUser().getId();
        UserSettings userSettings = UserSettingsManager.get(userId);
        List<Member> gameMembers = signedUpMembersOrPresser(event.getMessage(), event.getGuild(), event.getMember());
        List<String> gameMemberIds = memberIds(gameMembers);

        StringSelectMenu victoryPoints = buildSingleSelect(
                event,
                VICTORY_POINTS_ID,
                VICTORY_POINT_OPTIONS,
                userSettings.getMatchmakingVictoryPointGoals(),
                DEFAULT_VICTORY_POINT_OPTIONS);
        StringSelectMenu paces = buildSingleSelect(
                event,
                PACE_RESTRICTIONS_ID,
                groupPaceOptions(gameMemberIds),
                userSettings.getMatchmakingPaces(),
                DEFAULT_PACE_OPTIONS);
        List<String> rankOptions = allowedTiglRanks(memberUsers(gameMembers), MatchmakingOptions.TIGL_RANK_OPTIONS);
        LabelChildComponent ranks = buildMultiSelect(
                event,
                TIGL_RANKS_ID,
                rankOptions,
                userSettings.getMatchmakingTiglRanks(),
                DEFAULT_TIGL_RANK_OPTIONS,
                true);
        Modal.Builder modal = Modal.create(SEARCH_FOR_PLAYERS_TIGL_MODAL_ID, queueText(event, "setup.queue.search"))
                .addComponents(Label.of(queueText(event, "setup.queue.goal"), victoryPoints))
                .addComponents(Label.of(queueText(event, "setup.queue.pace"), paces))
                .addComponents(Label.of("Rank", ranks));

        List<String> restrictionOptions = groupRestrictionOptions(gameMemberIds);
        if (!restrictionOptions.isEmpty()) {
            CheckboxGroup restrictions = buildCheckboxGroup(
                    event,
                    RESTRICTIONS_ID,
                    restrictionOptions,
                    userSettings.getMatchmakingRestrictions(),
                    userSettings.hasConfiguredMatchmakingRestrictions() ? List.of() : DEFAULT_RESTRICTION_OPTIONS,
                    false);
            modal.addComponents(Label.of(queueText(event, "setup.queue.filters"), restrictions));
        }
        return modal.build();
    }

    @ButtonHandler(value = ADDITIONAL_SETTINGS_BUTTON_ID, save = false)
    public static void offerQueueAdditionalSettingsModal(ButtonInteractionEvent event) {
        UserSettings userSettings = UserSettingsManager.get(event.getUser().getId());
        List<String> selectedMaxQueueTime = userSettings.getMatchmakingMaxQueueTime() == null
                ? List.of()
                : List.of(userSettings.getMatchmakingMaxQueueTime());
        StringSelectMenu maxQueueTime = buildSingleSelect(
                event,
                MAX_QUEUE_TIME_ID,
                MAX_QUEUE_TIME_OPTIONS_TO_HOURS.keySet(),
                selectedMaxQueueTime,
                List.of(DEFAULT_MAX_QUEUE_TIME));
        EntitySelectMenu avoidPlayers = PanelPickers.users(
                AVOID_PLAYERS_ID, null, userSettings.getMatchmakingAvoidList(), 0, MAX_AVOID_PLAYERS);
        Modal.Builder modal = Modal.create(ADDITIONAL_SETTINGS_MODAL_ID, queueText(event, "setup.queue.additional"))
                .addComponents(Label.of(queueText(event, "setup.queue.max"), maxQueueTime));
        if (offersLanguageChoice()) {
            modal.addComponents(Label.of(
                    queueText(event, "setup.queue.languages"),
                    queueText(event, "setup.queue.languageHint"),
                    languagePicker(userSettings, MatchmakingPool.of(event.getChannel()))));
        }
        modal.addComponents(PanelPickers.inForm(queueText(event, "setup.queue.avoid"), avoidPlayers));
        event.replyModal(modal.build()).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    static boolean offersLanguageChoice() {
        return MatchmakingPool.available().size() > 1;
    }

    private static String languageName(MatchmakingPool pool, MatchmakingPool section) {
        return switch (pool) {
            case EN -> Msg.of("setup.queue.english").build(section.language());
            case RU -> Msg.of("setup.queue.russian").build(section.language());
        };
    }

    static CheckboxGroup languagePicker(UserSettings settings, MatchmakingPool section) {
        var options = new ArrayList<String>();
        var picker = CheckboxGroup.create(LANGUAGES_ID);
        for (MatchmakingPool pool : MatchmakingPool.values()) {
            String tag = pool.language().tag();
            options.add(tag);
            picker.addOption(languageName(pool, section), tag);
        }
        return picker.setRequired(false)
                .setRequiredRange(0, options.size())
                .setSelectedValues(normalizeSelectedValues(settings.getMatchmakingLanguages(), options, List.of()))
                .build();
    }

    @ButtonHandler(value = LEAVE_QUEUE_BUTTON_ID, save = false)
    public static void leaveQueue(ButtonInteractionEvent event) {
        MatchmakerService matchmakerService = MatchmakerService.get();
        if (MatchmakerService.isQueueingDisabled()) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, queueText(event, "setup.queue.disabled"));
            return;
        }
        if (matchmakerService.inOtherPool(event.getUser().getId(), MatchmakingPool.of(event.getChannel()))) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, queueText(event, "setup.queue.other"));
            return;
        }
        matchmakerService.leaveQueue(event.getUser().getId(), MatchmakingPool.of(event.getChannel()));
        MessageHelper.sendEphemeralMessageToEventChannel(event, queueText(event, "setup.queue.left"));
    }

    @ButtonHandler(value = VIEW_QUEUE_BUTTON_ID, save = false)
    public static void viewQueue(ButtonInteractionEvent event) {
        Boolean tiglFilter = null;
        String parentName = getParentForumName(event);
        if (DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())) tiglFilter = false;
        else if (CreateGameLaunchPostService.MAKING_TIGL_GAMES_CHANNEL.equalsIgnoreCase(parentName)) {
            tiglFilter = true;
        } else if (CreateGameLaunchPostService.MAKING_NEW_GAMES_CHANNEL.equalsIgnoreCase(parentName)) {
            tiglFilter = false;
        }
        List<MessageEmbed> embeds =
                ViewMatchmakingQueueService.get().getMessageEmbeds(tiglFilter, MatchmakingPool.of(event.getChannel()));
        for (MessageEmbed embed : embeds) {
            event.getHook()
                    .setEphemeral(true)
                    .sendMessageEmbeds(embed)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    @ModalHandler(QUEUE_FOR_GAME_MODAL_ID)
    public static void submitQueueForGameModal(ModalInteractionEvent event) {
        if (missingRussianResources(event)) {
            replyEphemeral(event, queueText(event, "setup.launch.unavailable"));
            return;
        }
        String userId = event.getUser().getId();
        UserSettings userSettings = UserSettingsManager.get(userId);

        if (isPlayerAtGameLimit(event, userId, userSettings)) return;

        if (MatchmakerService.get().inOtherPool(userId, MatchmakingPool.of(event.getChannel()))) {
            replyEphemeral(event, queueText(event, "setup.queue.other"));
            return;
        }
        saveMatchmakingPreferences(event, userSettings);

        Optional<String> error = MatchmakerService.get().queue(userId, false, MatchmakingPool.of(event.getChannel()));
        if (error.isPresent()) {
            replyEphemeral(event, error.get());
            return;
        }

        MatchmakingPool section = MatchmakingPool.of(event.getChannel());
        String selectedLanguages = MatchmakerService.get().queuedLanguages(userId).stream()
                .map(pool -> languageName(pool, section))
                .collect(Collectors.joining(", "));
        String summary = Msg.of("setup.queue.languageSummary")
                .with("languages", selectedLanguages)
                .build(section.language());
        if (section == MatchmakingPool.RU) {
            replyEphemeral(
                    event,
                    queueText(event, "setup.queue.entered") + "\n" + summary + "\n"
                            + MatchmakingSelectValues.describe(new PlayerSearchCriteria(
                                    userSettings.getMatchmakingPlayerCounts(),
                                    userSettings.getMatchmakingVictoryPointGoals(),
                                    userSettings.getMatchmakingExpansions(),
                                    userSettings.getMatchmakingPaces(),
                                    userSettings.getMatchmakingRestrictions(),
                                    false,
                                    List.of())));
            return;
        }
        replyEphemeral(
                event,
                "You have been added to the matchmaking queue with the following preferences:\n"
                        + summary + "\n" + describeQueuePreferences(userSettings)
                        + "\nIf these are not what you intended, use the Leave Queue button and queue again.");
    }

    private static String describeQueuePreferences(UserSettings settings) {
        String restrictionsText = settings.getMatchmakingRestrictions().isEmpty()
                ? "None"
                : String.join(", ", settings.getMatchmakingRestrictions());
        return "- **Expansions:** " + String.join(", ", settings.getMatchmakingExpansions()) + "\n"
                + "- **Player counts:** " + String.join(", ", settings.getMatchmakingPlayerCounts()) + "\n"
                + "- **Victory point goals:** " + String.join(", ", settings.getMatchmakingVictoryPointGoals()) + "\n"
                + "- **Paces:** " + String.join(", ", settings.getMatchmakingPaces()) + "\n"
                + "- **Restrictions:** " + restrictionsText + "\n";
    }

    @ModalHandler(QUEUE_FOR_TIGL_MODAL_ID)
    public static void submitQueueForTiglModal(ModalInteractionEvent event) {
        if (DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())) {
            event.reply(queueText(event, "setup.queue.noTigl"))
                    .setEphemeral(true)
                    .queue();
            return;
        }
        String userId = event.getUser().getId();
        UserSettings userSettings = UserSettingsManager.get(userId);

        if (isPlayerAtGameLimit(event, userId, userSettings)) return;

        if (MatchmakerService.get().inOtherPool(userId, MatchmakingPool.EN)) {
            replyEphemeral(event, queueText(event, "setup.queue.other"));
            return;
        }
        saveTiglMatchmakingPreferences(event, userSettings);

        Optional<String> error = MatchmakerService.get().queue(userId, true, MatchmakingPool.of(event.getChannel()));
        logTiglQueueSubmission(event, userSettings, error);
        if (error.isPresent()) {
            replyEphemeral(event, error.get());
            return;
        }

        replyEphemeral(
                event,
                "You have been added to the TIGL matchmaking queue"
                        + (MatchmakerService.get().partyMemberIds(userId).size() > 1 ? " with your group." : "."));
    }

    @ModalHandler(SEARCH_FOR_PLAYERS_MODAL_ID)
    public static void submitSearchForPlayersModal(ModalInteractionEvent event) {
        handleSearchSubmit(event, buildSearchCriteria(event));
    }

    @ModalHandler(SEARCH_FOR_PLAYERS_TIGL_MODAL_ID)
    public static void submitSearchForPlayersTiglModal(ModalInteractionEvent event) {
        handleSearchSubmit(event, buildTiglSearchCriteria(event));
    }

    private static void handleSearchSubmit(ModalInteractionEvent event, PlayerSearchCriteria criteria) {
        if (missingRussianResources(event)) {
            replyEphemeral(event, queueText(event, "setup.launch.unavailable"));
            return;
        }
        if (MatchmakerService.isQueueingDisabled()) {
            replyEphemeral(event, queueText(event, "setup.queue.disabled"));
            return;
        }
        if (criteria.tigl() && DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())) {
            replyEphemeral(event, queueText(event, "setup.queue.noTigl"));
            return;
        }
        boolean isMakingNewGamesOrTiglGamesThread = isMakingNewGamesOrTiglGamesThread(event);
        if (isMakingNewGamesOrTiglGamesThread) {
            MatchmakingQueueSearchService.get()
                    .register(
                            event.getChannelId(),
                            event.getMessage().getId(),
                            criteria,
                            MatchmakingPool.of(event.getChannel()));
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())
                            ? queueText(event, "setup.queue.looking") + "\n"
                                    + MatchmakingSelectValues.describe(criteria)
                            : describeQueuedGame(event.getUser().getEffectiveName(), criteria));
        }
        int added = CreateGameButtonHandler.addPlayersFromQueueSearch(event, criteria);
        if (DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())) {
            replyEphemeral(
                    event,
                    Msg.of("setup.queue.found")
                            .with("count", added)
                            .build(DiscordLanguageConstants.RUSSIAN.language()));
            return;
        }
        String continuation = isMakingNewGamesOrTiglGamesThread
                ? " I'll keep searching each time the matchmaker runs until the game is launched."
                : "";
        if (added == 0) {
            replyEphemeral(event, "No matching players were found in the queue right now." + continuation);
            return;
        }
        replyEphemeral(
                event,
                "Added " + added + " matching " + pluralize(added, "player") + " from the queue to this game."
                        + continuation);
    }

    private static String describeQueuedGame(String presserName, PlayerSearchCriteria criteria) {
        StringBuilder message = new StringBuilder(presserName)
                .append(" added this game to the ")
                .append(criteria.tigl() ? "TIGL " : "")
                .append("matchmaking queue, looking for:\n")
                .append("- **Player count:** ")
                .append(describeOptions(criteria.playerCounts()))
                .append("\n- **Victory point goal:** ")
                .append(describeOptions(criteria.victoryPointGoals()))
                .append("\n- **Expansion:** ")
                .append(describeOptions(criteria.expansions()))
                .append("\n- **Pace:** ")
                .append(describeOptions(criteria.paces()));
        if (criteria.tigl()) {
            message.append("\n- **Rank:** ").append(describeOptions(criteria.tiglRanks()));
        }
        message.append("\n- **Restrictions:** ").append(describeOptions(criteria.restrictions()));
        return message.append("\nThe matchmaker will keep adding matching players until the game is launched.")
                .toString();
    }

    private static String describeOptions(List<String> options) {
        return options == null || options.isEmpty() ? "None" : String.join(", ", options);
    }

    private static boolean isMakingNewGamesOrTiglGamesThread(ModalInteractionEvent event) {
        if (!(event.getChannel() instanceof ThreadChannel thread)) {
            return false;
        }
        if (DiscordLanguageConstants.RUSSIAN.contains(event.getChannel()))
            return DiscordLanguageConstants.RUSSIAN.isForum(thread);
        String parentName = thread.getParentChannel().getName();
        return CreateGameLaunchPostService.MAKING_NEW_GAMES_CHANNEL.equalsIgnoreCase(parentName)
                || CreateGameLaunchPostService.MAKING_TIGL_GAMES_CHANNEL.equalsIgnoreCase(parentName);
    }

    private static PlayerSearchCriteria buildSearchCriteria(ModalInteractionEvent event) {
        return new PlayerSearchCriteria(
                getSelectedValues(event, PLAYER_COUNTS_ID),
                getSelectedValues(event, VICTORY_POINTS_ID),
                getSelectedValues(event, EXPANSIONS_ID),
                getSelectedValues(event, PACE_RESTRICTIONS_ID),
                searchRestrictions(event),
                false,
                List.of());
    }

    private static PlayerSearchCriteria buildTiglSearchCriteria(ModalInteractionEvent event) {
        List<String> requestedRanks = getSelectedValues(event, TIGL_RANKS_ID);
        List<Member> gameMembers = signedUpMembersOrPresser(event.getMessage(), event.getGuild(), event.getMember());
        List<String> allowedRanks =
                TIGLHelper.filterStandardTiglRankOptionsAtOrBelow(memberUsers(gameMembers), requestedRanks);
        return new PlayerSearchCriteria(
                List.of("6"),
                getSelectedValues(event, VICTORY_POINTS_ID),
                List.of(MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION),
                getSelectedValues(event, PACE_RESTRICTIONS_ID),
                searchRestrictions(event),
                true,
                allowedRanks);
    }

    private static List<String> searchRestrictions(ModalInteractionEvent event) {
        return getSelectedValues(event, RESTRICTIONS_ID).stream()
                .filter(restriction -> !PACE_RESTRICTION_OPTIONS.contains(restriction))
                .toList();
    }

    @ModalHandler(FORM_GROUP_MODAL_ID)
    public static void submitFormGroupModal(ModalInteractionEvent event) {
        if (missingRussianResources(event)) {
            replyEphemeral(event, queueText(event, "setup.launch.unavailable"));
            return;
        }
        String creatorId = event.getUser().getId();
        List<String> memberIds = getSelectedUserIds(event, GROUP_MEMBERS_ID).stream()
                .filter(id -> !id.equals(creatorId))
                .distinct()
                .toList();
        if (memberIds.isEmpty()) {
            replyEphemeral(event, queueText(event, "setup.queue.select"));
            return;
        }

        Optional<String> error =
                MatchmakerService.get().formGroup(creatorId, memberIds, MatchmakingPool.of(event.getChannel()));
        if (error.isPresent()) {
            replyEphemeral(
                    event,
                    DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())
                            ? error.get()
                            : "Couldn't form the group: " + error.get());
            return;
        }

        if (DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())) {
            replyEphemeral(event, queueText(event, "setup.queue.formed"));
            return;
        }
        replyEphemeral(
                event,
                "Group formed with " + (memberIds.size() + 1)
                        + " players. Click **Queue for Game** or **Queue for TIGL** to enter the queue together.");
    }

    @ModalHandler(ADDITIONAL_SETTINGS_MODAL_ID)
    public static void submitQueueForGameAdditionalSettingsModal(ModalInteractionEvent event) {
        List<String> selectedMaxQueueTime = getSelectedValues(event, MAX_QUEUE_TIME_ID);
        List<String> avoidedUserIds = getSelectedUserIds(event, AVOID_PLAYERS_ID);

        UserSettings userSettings = UserSettingsManager.get(event.getUser().getId());
        userSettings.setMatchmakingMaxQueueTime(
                selectedMaxQueueTime.isEmpty() ? DEFAULT_MAX_QUEUE_TIME : selectedMaxQueueTime.getFirst());
        userSettings.setMatchmakingAvoidList(avoidedUserIds);
        boolean languagesOffered = event.getValue(LANGUAGES_ID) != null;
        if (languagesOffered) userSettings.setMatchmakingLanguages(getSelectedValues(event, LANGUAGES_ID));
        UserSettingsManager.save(userSettings);

        replyEphemeral(event, queueText(event, languagesOffered ? "setup.queue.saved" : "setup.queue.savedAdditional"));
    }

    private static void replyEphemeral(ModalInteractionEvent event, String message) {
        event.getHook().setEphemeral(true).sendMessage(message).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void saveMatchmakingPreferences(ModalInteractionEvent event, UserSettings userSettings) {
        userSettings.setMatchmakingExpansions(getSelectedValues(event, EXPANSIONS_ID));
        userSettings.setMatchmakingPlayerCounts(getSelectedValues(event, PLAYER_COUNTS_ID));
        userSettings.setMatchmakingVictoryPointGoals(getSelectedValues(event, VICTORY_POINTS_ID));
        userSettings.setMatchmakingPaces(getSelectedValues(event, PACE_RESTRICTIONS_ID));
        userSettings.setMatchmakingRestrictions(getSelectedValues(event, RESTRICTIONS_ID).stream()
                .filter(restriction -> !PACE_RESTRICTION_OPTIONS.contains(restriction))
                .toList());
        UserSettingsManager.save(userSettings);
    }

    private static void saveTiglMatchmakingPreferences(ModalInteractionEvent event, UserSettings userSettings) {
        userSettings.setMatchmakingExpansions(List.of(MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION));
        userSettings.setMatchmakingPlayerCounts(List.of("6"));
        userSettings.setMatchmakingVictoryPointGoals(getSelectedValues(event, VICTORY_POINTS_ID));
        userSettings.setMatchmakingPaces(getSelectedValues(event, PACE_RESTRICTIONS_ID));
        userSettings.setMatchmakingRestrictions(getSelectedValues(event, RESTRICTIONS_ID).stream()
                .filter(restriction -> !PACE_RESTRICTION_OPTIONS.contains(restriction))
                .toList());
        List<String> groupMemberIds =
                MatchmakerService.get().partyMemberIds(event.getUser().getId());
        userSettings.setMatchmakingTiglRanks(
                allowedTiglRanks(groupUsers(event.getUser(), groupMemberIds), getSelectedValues(event, TIGL_RANKS_ID)));
        UserSettingsManager.save(userSettings);
    }

    private static void logTiglQueueSubmission(
            ModalInteractionEvent event, UserSettings userSettings, Optional<String> queueError) {
        List<String> groupMemberIds =
                MatchmakerService.get().partyMemberIds(event.getUser().getId());
        List<String> ranksOpenToGroup =
                allowedTiglRanks(groupUsers(event.getUser(), groupMemberIds), MatchmakingOptions.TIGL_RANK_OPTIONS);
        TiglQueueSubmissionLog.post(new TiglQueueSubmissionLog.Submission(
                event.getUser().getEffectiveName(),
                event.getUser().getId(),
                getSelectedValues(event, TIGL_RANKS_ID),
                userSettings.getMatchmakingTiglRanks(),
                ranksOpenToGroup,
                groupMemberIds,
                queueError));
    }

    static List<String> highestRankOnly(List<String> allowedRanks) {
        if (allowedRanks.isEmpty()) return DEFAULT_TIGL_RANK_OPTIONS;
        return List.of(allowedRanks.getLast());
    }

    static List<String> allowedTiglRanks(List<User> users, List<String> requestedRanks) {
        return unrankedIfEmpty(TIGLHelper.filterStandardTiglRankOptionsAtOrBelow(users, requestedRanks));
    }

    private static List<String> unrankedIfEmpty(List<String> ranks) {
        return ranks.isEmpty() ? List.of(MatchmakingOptions.UNRANKED_OPTION) : ranks;
    }

    private static List<User> groupUsers(User presser, List<String> groupMemberIds) {
        List<User> users = new ArrayList<>(List.of(presser));
        groupMemberIds.stream()
                .filter(id -> !id.equals(presser.getId()))
                .map(JdaService.jda::getUserById)
                .filter(Objects::nonNull)
                .forEach(users::add);
        return users;
    }

    private static boolean isPlayerAtGameLimit(ModalInteractionEvent event, String userId, UserSettings userSettings) {
        ManagedPlayer managedPlayer = GameManager.getManagedPlayer(userId);
        if (managedPlayer == null) return false;

        int ongoingAmount = UserGameInfoService.countOngoingGamesThatAffectJoinLimit(managedPlayer);
        int completedGames = UserGameInfoService.countCompletedGamesThatAffectJoinLimit(managedPlayer);
        if (UserGameInfoService.isOverStandardGameLimit(managedPlayer)) {
            event.getHook()
                    .setEphemeral(true)
                    .sendMessage(
                            DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())
                                    ? queueText(event, "setup.queue.limit")
                                    : "You are at your game limit (# of ongoing games must be equal or less than # of completed games + 3) and so cannot queue for more games at the moment."
                                            + " Your number of ongoing games is " + ongoingAmount
                                            + " and your number of completed games is " + completedGames + ".")
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return true;
        }
        if (userSettings.getGameLimit() > 0 && ongoingAmount >= userSettings.getGameLimit()) {
            event.getHook()
                    .setEphemeral(true)
                    .sendMessage(
                            DiscordLanguageConstants.RUSSIAN.contains(event.getChannel())
                                    ? queueText(event, "setup.queue.limit")
                                    : "You are currently under a " + userSettings.getGameLimit()
                                            + "-game limit and cannot join more games at this time.")
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return true;
        }
        return false;
    }

    private static List<Member> signedUpMembersOrPresser(Message message, Guild guild, Member presser) {
        List<Member> signedUp = CreateGameButtonHandler.fetchMembersFromMessage(message, guild).stream()
                .distinct()
                .toList();
        if (!signedUp.isEmpty()) {
            return signedUp;
        }
        return presser == null ? List.of() : List.of(presser);
    }

    private static List<String> memberIds(List<Member> members) {
        return members.stream().map(Member::getId).toList();
    }

    private static List<User> memberUsers(List<Member> members) {
        return members.stream().map(Member::getUser).toList();
    }

    private static List<String> groupPlayerCountOptions(int groupSize) {
        List<String> options = PLAYER_COUNT_OPTIONS.stream()
                .filter(option -> Integer.parseInt(option) >= groupSize)
                .toList();
        return options.isEmpty() ? PLAYER_COUNT_OPTIONS : options;
    }

    private static List<String> groupPaceOptions(List<String> groupMemberIds) {
        List<String> shared = PartyValidator.getValidPaces(groupMemberIds);
        return shared.isEmpty() ? List.of(SLOWER_PACE_OPTION) : shared;
    }

    private static List<String> groupRestrictionOptions(List<String> groupMemberIds) {
        return new ArrayList<>(PartyValidator.getValidRestrictions(groupMemberIds, RESTRICTION_OPTIONS));
    }

    private static LabelChildComponent buildMultiSelect(
            ButtonInteractionEvent event,
            String id,
            List<String> options,
            List<String> selectedValues,
            List<String> defaultValues,
            boolean requireSelection) {
        boolean rendersAsLockedCheckboxGroup = requireSelection && options.size() == 1;
        if (rendersAsLockedCheckboxGroup) {
            return buildSingleSelect(event, id, options, selectedValues, defaultValues);
        }
        return buildCheckboxGroup(event, id, options, selectedValues, defaultValues, requireSelection);
    }

    private static CheckboxGroup buildCheckboxGroup(
            ButtonInteractionEvent event,
            String id,
            List<String> options,
            List<String> selectedValues,
            List<String> defaultValues,
            boolean requireSelection) {
        CheckboxGroup.Builder builder = CheckboxGroup.create(id);
        for (String option : options) {
            builder.addOption(
                    MatchmakingSelectValues.label(option, MatchmakingPool.of(event.getChannel())),
                    MatchmakingSelectValues.keyFor(option));
        }
        return builder.setRequired(requireSelection)
                .setRequiredRange(requireSelection ? 1 : 0, options.size())
                .setSelectedValues(MatchmakingSelectValues.keysFor(
                        normalizeSelectedValues(selectedValues, options, defaultValues)))
                .build();
    }

    private static StringSelectMenu buildSingleSelect(
            ButtonInteractionEvent event,
            String id,
            Collection<String> options,
            List<String> selectedValues,
            List<String> defaultValues) {
        StringSelectMenu.Builder builder = StringSelectMenu.create(id);
        for (String option : options) {
            builder.addOptions(SelectOption.of(
                    MatchmakingSelectValues.label(option, MatchmakingPool.of(event.getChannel())),
                    MatchmakingSelectValues.keyFor(option)));
        }
        List<String> normalized =
                MatchmakingSelectValues.keysFor(normalizeSelectedValues(selectedValues, options, defaultValues));
        return builder.setDefaultValues(normalized.isEmpty() ? normalized : List.of(normalized.getFirst()))
                .setRequiredRange(1, 1)
                .build();
    }

    private static List<String> getSelectedValues(ModalInteraction event, String modalValueId) {
        ModalMapping modalMapping = event.getValue(modalValueId);
        return modalMapping == null ? List.of() : MatchmakingSelectValues.optionsFor(modalMapping.getAsStringList());
    }

    private static List<String> getSelectedUserIds(ModalInteraction event, String modalValueId) {
        ModalMapping modalMapping = event.getValue(modalValueId);
        if (modalMapping == null) return List.of();
        return modalMapping.getAsMentions().getUsers().stream().map(User::getId).toList();
    }

    private static List<String> normalizeSelectedValues(
            List<String> selectedValues, Collection<String> options, List<String> defaultValues) {
        List<String> selectedOrDefault =
                selectedValues == null || selectedValues.isEmpty() ? defaultValues : selectedValues;
        List<String> normalized =
                options.stream().filter(selectedOrDefault::contains).toList();
        if (!normalized.isEmpty()) {
            return normalized;
        }
        return options.stream().filter(defaultValues::contains).toList();
    }
}
