package ti4.discord.interactions.context;

import java.util.List;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.events.interaction.command.GenericContextInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.Command.Type;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.requests.restaction.CommandListUpdateAction;
import ti4.discord.interactions.commands.Command;

public interface ContextCommand extends Command<GenericContextInteractionEvent<?>> {

    String getName();

    Type getType();

    List<Permission> getPermissions();

    @Override
    default boolean accept(GenericContextInteractionEvent<?> event) {
        return Command.super.accept(event);
    }

    default void register(CommandListUpdateAction commands) {
        commands.addCommands(buildCommandData());
    }

    default CommandData buildCommandData() {
        return Commands.context(getType(), getName())
                .setDefaultPermissions(DefaultMemberPermissions.enabledFor(getPermissions()));
    }
}
