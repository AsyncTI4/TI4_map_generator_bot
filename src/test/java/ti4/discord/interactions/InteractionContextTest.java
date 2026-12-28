package ti4.discord.interactions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ti4.executors.ExecutorServiceManager;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class InteractionContextTest extends BaseTi4Test {

    // One reused thread, like JDA's callback pool, so a leaked context would show up in a later task.
    private final ExecutorService callbackThread = Executors.newSingleThreadExecutor();

    @AfterEach
    void stopCallbackThread() {
        callbackThread.shutdownNow();
    }

    @Test
    void isOnlySetWhileTheTaskRuns() {
        AtomicReference<InteractionContext> seen = new AtomicReference<>();

        InteractionContext.run(pressBy("Alice"), "pbd1", () -> seen.set(InteractionContext.current()));

        assertThat(seen.get().gameName()).isEqualTo("pbd1");
        assertThat(InteractionContext.current()).isNull();
    }

    @Test
    void carriedCallbackKeepsItsOwnContextAndLeavesNothingBehind() throws Exception {
        AtomicReference<String> first = new AtomicReference<>();
        AtomicReference<String> second = new AtomicReference<>();
        AtomicReference<Consumer<String>> firstCallback = new AtomicReference<>();
        AtomicReference<Consumer<String>> secondCallback = new AtomicReference<>();
        InteractionContext.run(
                pressBy("Alice"),
                "pbd1",
                () -> firstCallback.set(InteractionContext.carry(_ -> first.set(currentGameName()))));
        InteractionContext.run(
                pressBy("Bob"),
                "pbd2",
                () -> secondCallback.set(InteractionContext.carry(_ -> second.set(currentGameName()))));

        onCallbackThread(() -> firstCallback.get().accept(""));
        onCallbackThread(() -> secondCallback.get().accept(""));
        AtomicReference<String> after = new AtomicReference<>("unset");
        onCallbackThread(() -> after.set(currentGameName()));

        assertThat(first.get()).isEqualTo("pbd1");
        assertThat(second.get()).isEqualTo("pbd2");
        assertThat(after.get()).isNull();
    }

    @Test
    void carryKeepsAnAbsentCallbackAbsent() {
        InteractionContext.run(
                pressBy("Alice"),
                "pbd1",
                () -> assertThat(InteractionContext.carry((Consumer<String>) null))
                        .isNull());
    }

    @Test
    void asyncTasksInheritTheContext() throws Exception {
        CompletableFuture<String> seen = new CompletableFuture<>();

        InteractionContext.run(
                pressBy("Alice"),
                "pbd1",
                () -> ExecutorServiceManager.runAsync("test task", () -> seen.complete(currentGameName())));

        assertThat(seen.get(10, TimeUnit.SECONDS)).isEqualTo("pbd1");
    }

    @Test
    void failedSendNamesThePlayerAndGameThatCausedIt() {
        TextChannel channel = mock(TextChannel.class, RETURNS_DEEP_STUBS);
        when(channel.canTalk()).thenReturn(true);
        when(channel.getName()).thenReturn("somewhere");
        when(channel.getAsMention()).thenReturn("#somewhere");
        MessageCreateAction action = mock(MessageCreateAction.class);
        when(channel.sendMessage(any(MessageCreateData.class))).thenReturn(action);
        when(action.timeout(anyLong(), any())).thenReturn(action);

        InteractionContext.run(pressBy("Alice"), "pbd1", () -> MessageHelper.sendMessageToChannel(channel, "Hello"));
        ArgumentCaptor<Consumer<Throwable>> onFailure = ArgumentCaptor.captor();
        verify(action).queue(ArgumentCaptor.<Consumer<Message>>captor().capture(), onFailure.capture());
        String log = capturingErrors(
                () -> onCallbackThread(() -> onFailure.getValue().accept(new IllegalStateException("send failed"))));

        assertThat(log).contains("Alice used command `/test`", "Game info: pbd1", "send failed");
    }

    @Test
    void errorsOutsideAnInteractionAreUnchanged() {
        String log = capturingErrors(() -> BotLogger.error("plain failure"));

        assertThat(log).contains("plain failure").doesNotContain("Game info", "Message: ");
    }

    private static String currentGameName() {
        InteractionContext context = InteractionContext.current();
        return context == null ? null : context.gameName();
    }

    private static SlashCommandInteractionEvent pressBy(String userName) {
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class, RETURNS_DEEP_STUBS);
        when(event.getUser().getEffectiveName()).thenReturn(userName);
        when(event.getCommandString()).thenReturn("/test");
        return event;
    }

    private void onCallbackThread(Runnable task) {
        CompletableFuture.runAsync(task, callbackThread).join();
    }

    private static String capturingErrors(Runnable task) {
        PrintStream original = System.err;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setErr(new PrintStream(captured, true, StandardCharsets.UTF_8));
        try {
            task.run();
        } finally {
            System.setErr(original);
        }
        return captured.toString(StandardCharsets.UTF_8);
    }
}
