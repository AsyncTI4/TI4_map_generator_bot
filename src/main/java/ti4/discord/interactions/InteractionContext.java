package ti4.discord.interactions;

import java.util.function.Consumer;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;

public record InteractionContext(
        @Nonnull GenericInteractionCreateEvent event,
        @Nullable String gameName) {

    private static final ScopedValue<InteractionContext> CURRENT = ScopedValue.newInstance();

    public static void run(GenericInteractionCreateEvent event, @Nullable String gameName, Runnable task) {
        new InteractionContext(event, gameName).run(task);
    }

    @Nullable
    public static InteractionContext current() {
        return CURRENT.isBound() ? CURRENT.get() : null;
    }

    public static Runnable carry(Runnable task) {
        InteractionContext context = current();
        if (context == null || task == null) return task;
        return () -> context.run(task);
    }

    public static <T> Consumer<T> carry(@Nullable Consumer<T> callback) {
        InteractionContext context = current();
        if (context == null || callback == null) return callback;
        return value -> context.run(() -> callback.accept(value));
    }

    private void run(Runnable task) {
        ScopedValue.where(CURRENT, this).run(task);
    }
}
