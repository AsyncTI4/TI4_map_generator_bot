package ti4.discord;

import jakarta.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.localization.LocalizationFunction;
import net.dv8tion.jda.api.requests.restaction.CommandListUpdateAction;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.commands.ParentCommand;
import ti4.discord.interactions.commands.SlashCommandManager;
import ti4.discord.interactions.context.ContextCommand;
import ti4.discord.interactions.context.ContextCommandManager;
import ti4.i18n.CommandLocalization;
import ti4.logging.BotLogger;

@UtilityClass
public class GuildCommandRegistration {

    private static final Set<String> alertedBuildFailures = ConcurrentHashMap.newKeySet();

    public record CommandSource(String label, Supplier<CommandData> builder) {}

    @FunctionalInterface
    public interface AlertSink {
        void alert(String message, @Nullable Throwable error);
    }

    public static List<CommandSource> productionSources() {
        List<CommandSource> sources = new ArrayList<>();
        for (ParentCommand command : SlashCommandManager.getCommands()) {
            sources.add(new CommandSource("/" + command.getName(), command::buildCommandData));
        }
        for (ContextCommand command : ContextCommandManager.getCommands()) {
            sources.add(new CommandSource("context:" + command.getName(), command::buildCommandData));
        }
        return sources;
    }

    public static void register(Guild guild) {
        try {
            register(guild, productionSources(), CommandLocalization.forGuild(guild.getId()), BotLogger::critical);
        } catch (Throwable t) {
            BotLogger.critical("Command registration failed for " + describe(guild), t);
        }
    }

    public static void register(
            Guild guild, List<CommandSource> sources, @Nullable LocalizationFunction localization, AlertSink alerts) {
        boolean localized = localization != null;
        Consumer<Throwable> onFailure = failure -> onRejected(guild, sources, localized, failure, alerts);
        send(guild, build(sources, localization, alerts), onFailure, alerts);
    }

    public static List<CommandData> build(
            List<CommandSource> sources, @Nullable LocalizationFunction localization, AlertSink alerts) {
        List<CommandData> built = new ArrayList<>();
        for (CommandSource source : sources) {
            CommandData data = buildOne(source, localization, alerts);
            if (data != null) {
                built.add(data);
            }
        }
        return built;
    }

    @Nullable
    private static CommandData buildOne(
            CommandSource source, @Nullable LocalizationFunction localization, AlertSink alerts) {
        try {
            return buildAndProbe(source, localization);
        } catch (Exception localizedFailure) {
            if (localization == null) {
                alertBuildFailureOnce(alerts, source.label() + ": skipped, failed to build", localizedFailure);
                return null;
            }
            return buildInEnglish(source, localizedFailure, alerts);
        }
    }

    @Nullable
    private static CommandData buildInEnglish(CommandSource source, Exception localizedFailure, AlertSink alerts) {
        try {
            CommandData data = buildAndProbe(source, null);
            alertBuildFailureOnce(
                    alerts, source.label() + ": localized build failed, registered in English", localizedFailure);
            return data;
        } catch (Exception failure) {
            alertBuildFailureOnce(alerts, source.label() + ": skipped, failed to build", failure);
            return null;
        }
    }

    private static CommandData buildAndProbe(CommandSource source, @Nullable LocalizationFunction localization) {
        CommandData data = source.builder().get();
        if (localization != null) {
            data.setLocalizationFunction(localization);
        }
        data.toData();
        return data;
    }

    private static void send(Guild guild, List<CommandData> commands, Consumer<Throwable> onFailure, AlertSink alerts) {
        CommandListUpdateAction action = guild.updateCommands();
        for (CommandData data : commands) {
            try {
                action.addCommands(data);
            } catch (Exception e) {
                alerts.alert(data.getName() + ": skipped for " + describe(guild) + ", Discord would not accept it", e);
            }
        }
        action.queue(Consumers.nop(), onFailure);
    }

    private static void onRejected(
            Guild guild, List<CommandSource> sources, boolean localized, Throwable failure, AlertSink alerts) {
        String attempt = localized ? "localized" : "unlocalized";
        alerts.alert(
                "Discord rejected the command update for " + describe(guild) + " (" + attempt + " attempt)", failure);
        if (!localized) {
            return;
        }
        Consumer<Throwable> retryFailure = retryError -> alerts.alert(
                "Discord rejected the English retry of the command update for " + describe(guild), retryError);
        try {
            send(guild, build(sources, null, alerts), retryFailure, alerts);
        } catch (Throwable t) {
            alerts.alert("English retry of the command update failed for " + describe(guild), t);
        }
    }

    private static void alertBuildFailureOnce(AlertSink alerts, String message, Throwable error) {
        String reason = error.getClass().getName() + ": " + error.getMessage();
        if (alertedBuildFailures.add(message + " | " + reason)) {
            alerts.alert(message, error);
        }
    }

    private static String describe(Guild guild) {
        return guild.getName() + " (" + guild.getId() + ")";
    }
}
