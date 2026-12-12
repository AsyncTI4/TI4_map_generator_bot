package ti4.discord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.localization.LocalizationFunction;
import net.dv8tion.jda.api.requests.restaction.CommandListUpdateAction;
import net.dv8tion.jda.api.utils.data.DataArray;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.invocation.Invocation;
import ti4.discord.GuildCommandRegistration.AlertSink;
import ti4.discord.GuildCommandRegistration.CommandSource;
import ti4.discord.interactions.commands.CommandTreeFixture;
import ti4.discord.interactions.commands.ParentCommand;
import ti4.discord.interactions.commands.SlashCommandManager;
import ti4.discord.interactions.context.ContextCommand;
import ti4.discord.interactions.context.ContextCommandManager;
import ti4.i18n.LanguageAllowlist;
import ti4.logging.BotLogger;

class GuildCommandRegistrationTest {

    private static final String PLACEHOLDER = "RU PLACEHOLDER description";

    @BeforeAll
    static void buildCommandsWithoutSpring() {
        CommandTreeFixture.slashCommands();
    }

    @Test
    void productionPayloadIsByteIdenticalToTheMasterRegistrationPath() {
        RecordingAlerts alerts = new RecordingAlerts();
        List<CommandData> built =
                GuildCommandRegistration.build(GuildCommandRegistration.productionSources(), null, alerts);

        assertThat(alerts.messages).isEmpty();
        assertArrayEquals(json(masterPathThroughRegister()), json(built));
        assertArrayEquals(json(legacyInlineChain()), json(built));
    }

    @Test
    void productionGuildPayloadIncludesExistingRussianDescriptionsWhenEnabledEverywhere() {
        LanguageAllowlist allowlist = LanguageAllowlist.capture();
        try {
            allowlist.set("*");
            Guild guild = mock(Guild.class);
            CommandListUpdateAction action = mock(CommandListUpdateAction.class);
            when(guild.getId()).thenReturn("333333333333333333");
            when(guild.updateCommands()).thenReturn(action);

            GuildCommandRegistration.register(guild);

            List<CommandData> commands = addedCommands(action);
            assertThat(commands)
                    .extracting(CommandData::getName)
                    .containsExactlyElementsOf(masterPathThroughRegister().stream()
                            .map(CommandData::getName)
                            .toList());
            assertThat(commands)
                    .filteredOn(command -> "ac".equals(command.getName()))
                    .singleElement()
                    .satisfies(
                            command -> assertThat(russianDescription(command)).isEqualTo("Карты действий"));
            verify(guild, times(1)).updateCommands();
        } finally {
            allowlist.restore();
        }
    }

    @Test
    void aSourceThatThrowsIsSkippedAndAlertedOnce() {
        RecordingAlerts alerts = new RecordingAlerts();
        List<CommandSource> sources = List.of(
                plainSource("skipfirst"),
                new CommandSource("/skipbroken", () -> {
                    throw new IllegalArgumentException("Cannot have more than 25 subcommands for a command!");
                }),
                plainSource("skipthird"));

        List<CommandData> built = GuildCommandRegistration.build(sources, null, alerts);

        assertThat(built).extracting(CommandData::getName).containsExactly("skipfirst", "skipthird");
        assertThat(alerts.messages).containsExactly("/skipbroken: skipped, failed to build");

        // A second guild hitting the same broken command does not alert again.
        GuildCommandRegistration.build(sources, null, alerts);
        assertThat(alerts.messages).hasSize(1);
    }

    @Test
    void aLocalizationThatThrowsFallsBackToEnglishForThatCommandOnly() {
        RecordingAlerts alerts = new RecordingAlerts();
        List<CommandSource> sources =
                List.of(plainSource("locfirst"), plainSource("locbroken"), plainSource("locthird"));
        LocalizationFunction localization = key -> {
            if (key.startsWith("locbroken.")) throw new IllegalStateException("broken bundle");
            return key.endsWith(".description") ? Map.of(DiscordLocale.RUSSIAN, PLACEHOLDER) : Map.of();
        };

        List<CommandData> built = GuildCommandRegistration.build(sources, localization, alerts);

        assertThat(built).extracting(CommandData::getName).containsExactly("locfirst", "locbroken", "locthird");
        assertThat(russianDescription(built.get(0))).isEqualTo(PLACEHOLDER);
        assertThat(russianDescription(built.get(2))).isEqualTo(PLACEHOLDER);
        assertArrayEquals(
                plainSource("locbroken").builder().get().toData().toJson(),
                built.get(1).toData().toJson());
        assertThat(alerts.messages).containsExactly("/locbroken: localized build failed, registered in English");
    }

    @Test
    void aRejectedLocalizedUpdateIsRetriedOnceInEnglish() {
        RecordingAlerts alerts = new RecordingAlerts();
        List<CommandSource> sources = List.of(plainSource("rejfirst"), plainSource("rejsecond"));
        LocalizationFunction localization =
                key -> key.endsWith(".description") ? Map.of(DiscordLocale.RUSSIAN, PLACEHOLDER) : Map.of();
        Guild guild = mock(Guild.class);
        CommandListUpdateAction first = mock(CommandListUpdateAction.class);
        CommandListUpdateAction retry = mock(CommandListUpdateAction.class);
        when(guild.updateCommands()).thenReturn(first, retry);

        GuildCommandRegistration.register(guild, sources, localization, alerts);
        failureCallbackOf(first).accept(new RuntimeException("400 Bad Request"));

        assertThat(alerts.messages).hasSize(1);
        assertThat(alerts.messages.getFirst()).contains("rejected").contains("localized attempt");
        verify(guild, times(2)).updateCommands();
        assertArrayEquals(json(GuildCommandRegistration.build(sources, null, alerts)), json(addedCommands(retry)));

        failureCallbackOf(retry).accept(new RuntimeException("400 Bad Request"));

        assertThat(alerts.messages).hasSize(2);
        verify(guild, times(2)).updateCommands();
    }

    @Test
    void aRejectedEnglishUpdateAlertsWithoutRetrying() {
        RecordingAlerts alerts = new RecordingAlerts();
        Guild guild = mock(Guild.class);
        CommandListUpdateAction action = mock(CommandListUpdateAction.class);
        when(guild.updateCommands()).thenReturn(action);

        GuildCommandRegistration.register(guild, List.of(plainSource("engonly")), null, alerts);
        failureCallbackOf(action).accept(new RuntimeException("400 Bad Request"));

        assertThat(alerts.messages).hasSize(1);
        assertThat(alerts.messages.getFirst()).contains("unlocalized attempt");
        verify(guild, times(1)).updateCommands();
    }

    @Test
    void aCommandTheActionRejectsClientSideIsSkippedAndTheRestAreQueued() {
        RecordingAlerts alerts = new RecordingAlerts();
        Guild guild = mock(Guild.class);
        CommandListUpdateAction action = mock(CommandListUpdateAction.class);
        when(guild.updateCommands()).thenReturn(action);
        when(action.addCommands(any(CommandData[].class))).thenAnswer(invocation -> {
            CommandData data = invocation.getArgument(0);
            if ("addbroken".equals(data.getName())) throw new IllegalArgumentException("duplicate name");
            return action;
        });

        GuildCommandRegistration.register(
                guild,
                List.of(plainSource("addfirst"), plainSource("addbroken"), plainSource("addthird")),
                null,
                alerts);

        assertThat(alerts.messages).hasSize(1);
        assertThat(alerts.messages.getFirst()).startsWith("addbroken: skipped");
        verify(action).queue(any(), any());
    }

    /**
     * The 2026-09-20 failure mode: a client-side throw during registration used to drop the guild from the whitelist.
     * Now the guild is always whitelisted.
     */
    @Test
    void startBotWhitelistsTheGuildEvenWhenRegistrationThrows() {
        String previousPrimary = JdaService.guildPrimaryID;
        Guild guild = mock(Guild.class);
        when(guild.getId()).thenReturn("111111111111111111");
        when(guild.getName()).thenReturn("Throwing guild");
        when(guild.updateCommands()).thenThrow(new IllegalArgumentException("client-side failure"));
        try (MockedStatic<BotLogger> ignored = mockStatic(BotLogger.class)) {
            JdaService.guildPrimaryID = "222222222222222222";

            assertThat(JdaService.startBot(guild)).isTrue();
            assertThat(JdaService.guilds).contains(guild);
        } finally {
            JdaService.guilds.remove(guild);
            JdaService.guildPrimaryID = previousPrimary;
        }
    }

    private static List<CommandData> masterPathThroughRegister() {
        CommandListUpdateAction action = mock(CommandListUpdateAction.class);
        SlashCommandManager.getCommands().forEach(command -> command.register(action));
        ContextCommandManager.getCommands().forEach(command -> command.register(action));
        return addedCommands(action);
    }

    /** A verbatim copy of the chains ParentCommand.register and ContextCommand.register built before buildCommandData. */
    private static List<CommandData> legacyInlineChain() {
        List<CommandData> commands = new ArrayList<>();
        for (ParentCommand command : SlashCommandManager.getCommands()) {
            commands.add(Commands.slash(command.getName(), command.getDescription())
                    .addSubcommands(command.getSubcommands().values())
                    .addSubcommandGroups(command.getSubcommandGroups().values())
                    .addOptions(command.getOptions()));
        }
        for (ContextCommand command : ContextCommandManager.getCommands()) {
            commands.add(Commands.context(command.getType(), command.getName())
                    .setDefaultPermissions(DefaultMemberPermissions.enabledFor(command.getPermissions())));
        }
        return commands;
    }

    private static List<CommandData> addedCommands(CommandListUpdateAction action) {
        List<CommandData> added = new ArrayList<>();
        for (Invocation invocation : mockingDetails(action).getInvocations()) {
            if (!"addCommands".equals(invocation.getMethod().getName())) continue;
            for (Object argument : invocation.getArguments()) {
                if (argument instanceof CommandData[] array) added.addAll(Arrays.asList(array));
                else if (argument instanceof CommandData data) added.add(data);
            }
        }
        return added;
    }

    @SuppressWarnings("unchecked")
    private static Consumer<Throwable> failureCallbackOf(CommandListUpdateAction action) {
        ArgumentCaptor<Consumer<Throwable>> failure = ArgumentCaptor.forClass(Consumer.class);
        verify(action).queue(any(), failure.capture());
        return failure.getValue();
    }

    private static CommandSource plainSource(String name) {
        return new CommandSource(
                "/" + name,
                () -> Commands.slash(name, "Description of " + name)
                        .addOption(OptionType.STRING, "target", "Who to target"));
    }

    private static String russianDescription(CommandData data) {
        DataObject json = data.toData();
        return json.getObject("description_localizations").getString("ru");
    }

    private static byte[] json(List<CommandData> commands) {
        return DataArray.empty().addAll(commands).toJson();
    }

    private static final class RecordingAlerts implements AlertSink {
        private final List<String> messages = new ArrayList<>();

        @Override
        public void alert(String message, Throwable error) {
            messages.add(message);
        }
    }
}
