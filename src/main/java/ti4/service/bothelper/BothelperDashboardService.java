package ti4.service.bothelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.interactions.Interaction;
import net.dv8tion.jda.api.interactions.InteractionHook;
import org.apache.commons.lang3.function.Consumers;
import ti4.cron.CronManager;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.SelectionHandler;
import ti4.discord.utility.DiscordRoleUtility;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

@UtilityClass
public class BothelperDashboardService {

    private static final String DASHBOARD_CHANNEL_NAME = "bothelper-dashboard";
    private static final String BUTTON_ID = "bothelperDashboard_manageRoles";
    private static final String SELECTION_ID = "bothelperManageRoles";
    private static final String RUSSIAN_SELECTION_ID = "russianHelperManageRoles";
    private static final int MAX_SELECT_OPTIONS = 25;

    private enum HelperRole {
        BOTHELPER(DiscordLanguageConstants.ENGLISH.names().helper(), SELECTION_ID),
        RUSSIAN(DiscordLanguageConstants.RUSSIAN.names().helper(), RUSSIAN_SELECTION_ID);

        private final String roleName;
        private final String selectionId;

        HelperRole(String roleName, String selectionId) {
            this.roleName = roleName;
            this.selectionId = selectionId;
        }

        @Nullable
        private Role on(Guild guild) {
            return this == RUSSIAN
                    ? DiscordLanguageConstants.RUSSIAN.helper(guild)
                    : DiscordRoleUtility.getRole(roleName, guild);
        }

        private boolean mayBeManagedBy(Interaction event) {
            return this == RUSSIAN
                    ? DiscordLanguageConstants.RUSSIAN.isPrimaryHelper(event.getUser())
                    : CommandHelper.hasRole(event, JdaService.bothelperRoles);
        }

        private static List<HelperRole> manageableBy(Interaction event) {
            return Arrays.stream(values())
                    .filter(role -> role.mayBeManagedBy(event))
                    .toList();
        }
    }

    // ---------------------------------------------------------------------------
    // Dashboard content builder
    // ---------------------------------------------------------------------------

    static String buildDashboardContent() {
        String content = "# __Bothelper Dashboard__\n" + describeMembers(HelperRole.BOTHELPER, "Total Bothelpers");
        boolean russianRoleExists =
                JdaService.serversToCreateNewGamesOn.stream().anyMatch(guild -> HelperRole.RUSSIAN.on(guild) != null);
        return russianRoleExists
                ? content + describeMembers(HelperRole.RUSSIAN, "Total " + HelperRole.RUSSIAN.roleName)
                : content;
    }

    private static String describeMembers(HelperRole helperRole, String heading) {
        Set<String> uniqueUserIds = new HashSet<>();
        StringBuilder serverBlocks = new StringBuilder();
        for (Guild guild : JdaService.serversToCreateNewGamesOn) {
            Role role = helperRole.on(guild);
            if (role == null) continue;
            List<Member> members = guild.getMembersWithRoles(role);
            serverBlocks
                    .append("- ")
                    .append(guild.getName())
                    .append(" (")
                    .append(members.size())
                    .append(")\n");
            for (Member member : members) {
                uniqueUserIds.add(member.getId());
            }
        }
        return heading + ": " + uniqueUserIds.size() + "\n" + serverBlocks;
    }

    // ---------------------------------------------------------------------------
    // Dashboard message refresh
    // ---------------------------------------------------------------------------

    public static void refreshDashboardMessage() {
        Guild hub = JdaService.guildPrimary;
        List<TextChannel> channels = hub.getTextChannelsByName(DASHBOARD_CHANNEL_NAME, true);
        if (channels.isEmpty()) {
            BotLogger.warning(
                    "BothelperDashboardService: #" + DASHBOARD_CHANNEL_NAME + " channel not found on the Hub server.");
            return;
        }
        TextChannel channel = channels.getFirst();
        String content = buildDashboardContent();
        var manageRolesButton = Buttons.blue(BUTTON_ID, "Manage My Bothelper Role");

        // Delete all existing messages then send a fresh one
        channel.getHistory()
                .retrievePast(100)
                .queue(
                        messages -> {
                            if (!messages.isEmpty()) {
                                List<CompletableFuture<Void>> futures = channel.purgeMessages(messages);
                                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                                        .thenRun(() -> MessageHelper.sendMessageToChannelWithButton(
                                                channel, content, manageRolesButton));
                            } else {
                                MessageHelper.sendMessageToChannelWithButton(channel, content, manageRolesButton);
                            }
                        },
                        BotLogger::catchRestError);
    }

    // ---------------------------------------------------------------------------
    // Button handler: "Manage Roles" button on the dashboard
    // ---------------------------------------------------------------------------

    @ButtonHandler(value = BUTTON_ID, save = false)
    public static void handleManageRolesButton(ButtonInteractionEvent event) {
        if (HelperRole.manageableBy(event).isEmpty()) {
            event.getHook()
                    .editOriginal("You must have the Bothelper role to use this.")
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        sendManageRolesMenu(event.getUser(), event.getHook(), HelperRole.manageableBy(event));
    }

    // ---------------------------------------------------------------------------
    // Slash-command entry point (reused by /bothelper manage_roles)
    // ---------------------------------------------------------------------------

    public static void handleManageRolesSlashCommand(SlashCommandInteractionEvent event) {
        sendManageRolesMenu(event.getUser(), event.getHook(), HelperRole.manageableBy(event));
    }

    // ---------------------------------------------------------------------------
    // Shared helper: build and send the ephemeral select menu
    // ---------------------------------------------------------------------------

    private static void sendManageRolesMenu(User user, InteractionHook hook, List<HelperRole> helperRoles) {
        Set<Guild> servers = JdaService.serversToCreateNewGamesOn;
        if (servers.isEmpty()) {
            hook.editOriginal("No overflow servers are currently configured.")
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        if (servers.size() > MAX_SELECT_OPTIONS) {
            BotLogger.warning("BothelperDashboardService: "
                    + servers.size()
                    + " overflow servers configured but StringSelectMenu supports at most "
                    + MAX_SELECT_OPTIONS
                    + ". Only the first "
                    + MAX_SELECT_OPTIONS
                    + " will be shown.");
        }

        String roleNames = helperRoles.stream().map(role -> role.roleName).collect(Collectors.joining(" or "));
        List<ActionRow> menus = helperRoles.stream()
                .map(helperRole -> ActionRow.of(serverMenu(helperRole, user, servers)))
                .toList();
        hook.editOriginal("Select which servers you want the " + roleNames + " role on:")
                .setComponents(menus)
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static StringSelectMenu serverMenu(HelperRole helperRole, User user, Set<Guild> servers) {
        StringSelectMenu.Builder menuBuilder = StringSelectMenu.create(helperRole.selectionId);
        menuBuilder.setMinValues(0);
        menuBuilder.setMaxValues(Math.min(servers.size(), MAX_SELECT_OPTIONS));
        menuBuilder.setPlaceholder("Select servers to have the " + helperRole.roleName + " role on");

        List<String> preselected = new ArrayList<>();
        for (Guild guild : servers.stream().limit(MAX_SELECT_OPTIONS).toList()) {
            Role role = helperRole.on(guild);
            Member member = guild.getMember(user);
            if (role != null && member != null && member.getRoles().contains(role)) {
                preselected.add(guild.getId());
            }
            menuBuilder.addOptions(SelectOption.of(guild.getName(), guild.getId()));
        }
        menuBuilder.setDefaultValues(preselected);
        return menuBuilder.build();
    }

    // ---------------------------------------------------------------------------
    // Selection handler: process the user's server choices
    // ---------------------------------------------------------------------------

    @SelectionHandler(SELECTION_ID)
    public static void handleManageRolesSelection(StringSelectInteractionEvent event) {
        updateRoles(event, HelperRole.BOTHELPER);
    }

    @SelectionHandler(RUSSIAN_SELECTION_ID)
    public static void handleManageRussianRolesSelection(StringSelectInteractionEvent event) {
        updateRoles(event, HelperRole.RUSSIAN);
    }

    private static void updateRoles(StringSelectInteractionEvent event, HelperRole helperRole) {
        if (!helperRole.mayBeManagedBy(event)) {
            event.getHook()
                    .editOriginal("You must have the " + helperRole.roleName + " role to use this.")
                    .setComponents()
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        List<String> selectedGuildIds = event.getValues();

        List<String> added = new ArrayList<>();
        List<String> removed = new ArrayList<>();
        List<String> skipped = new ArrayList<>();

        for (Guild guild : JdaService.serversToCreateNewGamesOn) {
            Role role = helperRole.on(guild);
            if (role == null) {
                skipped.add(guild.getName() + " (no " + helperRole.roleName + " role found)");
                continue;
            }
            Member member = guild.getMember(event.getUser());
            if (member == null) {
                skipped.add(guild.getName() + " (you are not in this server)");
                // TODO: add a server invite link
                continue;
            }
            boolean userWantsRole = selectedGuildIds.contains(guild.getId());
            boolean userHasRole = member.getRoles().contains(role);
            if (userWantsRole && !userHasRole) {
                guild.addRoleToMember(member, role).queue(Consumers.nop(), BotLogger::catchRestError);
                added.add(guild.getName());
            } else if (!userWantsRole && userHasRole) {
                guild.removeRoleFromMember(member, role).queue(Consumers.nop(), BotLogger::catchRestError);
                removed.add(guild.getName());
            }
        }

        StringBuilder summary = new StringBuilder("**" + helperRole.roleName + " role update complete.**\n");
        if (!added.isEmpty()) {
            summary.append("✅ Added on: ").append(String.join(", ", added)).append("\n");
        }
        if (!removed.isEmpty()) {
            summary.append("❌ Removed from: ")
                    .append(String.join(", ", removed))
                    .append("\n");
        }
        if (added.isEmpty() && removed.isEmpty()) {
            summary.append("No changes were made.");
        }
        if (!skipped.isEmpty()) {
            summary.append("⚠️ Skipped: ").append(String.join(", ", skipped)).append("\n");
        }

        // Replace the select menu with the summary in place (works for both ephemeral and non-ephemeral)
        event.getHook()
                .editOriginal(summary.toString())
                .setComponents()
                .queue(Consumers.nop(), BotLogger::catchRestError);

        // Refresh the dashboard after a short delay to allow role changes to propagate
        CronManager.scheduleOnce(
                BothelperDashboardService.class,
                BothelperDashboardService::refreshDashboardMessage,
                5,
                TimeUnit.SECONDS);
    }
}
