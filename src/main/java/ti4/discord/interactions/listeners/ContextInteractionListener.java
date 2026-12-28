package ti4.discord.interactions.listeners;

import net.dv8tion.jda.api.events.interaction.command.GenericCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.GenericContextInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.MessageContextInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.UserContextInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.apache.commons.lang3.function.Consumers;
import org.jspecify.annotations.NonNull;
import ti4.discord.interactions.InteractionContext;
import ti4.discord.interactions.context.ContextCommand;
import ti4.discord.interactions.context.ContextCommandManager;
import ti4.executors.ExecutorServiceManager;
import ti4.logging.BotLogger;
import ti4.service.game.GameNameService;

class ContextInteractionListener extends ListenerAdapter implements CommandListener {

    @Override
    public void onMessageContextInteraction(@NonNull MessageContextInteractionEvent event) {
        onContextInteraction(event);
    }

    @Override
    public void onUserContextInteraction(@NonNull UserContextInteractionEvent event) {
        onContextInteraction(event);
    }

    private void onContextInteraction(GenericContextInteractionEvent<?> event) {
        if (!canReceiveCommands(event)) return;
        event.getInteraction().deferReply(true).queue(Consumers.nop(), BotLogger::catchRestError);
        InteractionContext.run(
                event,
                GameNameService.getGameName(event),
                () -> ExecutorServiceManager.runAsync(eventToString(event), () -> process(event)));
    }

    public String eventToString(GenericCommandInteractionEvent event) {
        return "ContextInteractionListener task for `" + event.getUser().getEffectiveName() + "`"
                + ": `"
                + event.getCommandString() + "`";
    }

    private void process(GenericContextInteractionEvent<?> event) {
        long processStartTime = System.currentTimeMillis();

        ContextCommand command = ContextCommandManager.getCommand(event.getName());
        try {
            if (command.accept(event)) {
                command.preExecute(event);
                command.execute(event);
                command.postExecute(event);
            }
        } catch (Exception e) {
            command.onException(event, e);
        }

        warnForLongRunningCommands(event, processStartTime);
    }
}
