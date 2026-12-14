package ti4.image.map;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import ti4.executors.CircuitBreaker;
import ti4.executors.ExecutionHistoryManager;
import ti4.executors.ExecutorUtility;
import ti4.executors.ShutdownResult;
import ti4.game.Game;
import ti4.game.persistence.GameSnapshots;
import ti4.helpers.DisplayType;
import ti4.helpers.TimedRunnable;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;

@UtilityClass
public class MapRenderPipeline {

    private static final int SHUTDOWN_TIMEOUT_SECONDS = 20;
    private static final int EXECUTION_TIME_SECONDS_WARNING_THRESHOLD = 10;
    private static final ExecutorService EXECUTOR_SERVICE = Executors.newFixedThreadPool(
            2, Thread.ofPlatform().name("ti4-map-renderer-", 0).factory());

    private static void render(RenderEvent renderEvent) {
        if (CircuitBreaker.isOpen()) {
            return;
        }

        Game liveGame = renderEvent.game;
        Game snapshot = snapshotOf(liveGame);
        liveGame.incrementMapImageGenerationCount();
        liveGame.setTileDistances(new HashMap<>());
        var timedRunnable = new TimedRunnable(
                "Render event task for " + liveGame.getName(), EXECUTION_TIME_SECONDS_WARNING_THRESHOLD, () -> {
                    RenderTimings timings = RenderTimings.start();
                    try {
                        MapRenderResult result = MapRenderer.render(
                                new MapRenderRequest(
                                        snapshot,
                                        renderEvent.displayType,
                                        renderEvent.event,
                                        renderEvent.segment,
                                        renderEvent.focus,
                                        renderEvent.areaOverride),
                                timings);
                        uploadToDiscord(snapshot, result, timings, renderEvent.callback());
                        if (renderEvent.uploadToWebsite) {
                            MapUploads.toWebsite(snapshot, result, timings);
                        }
                    } catch (Exception e) {
                        BotLogger.error(new LogOrigin(snapshot), "Failed to render event.", e);
                    } finally {
                        timings.log(snapshot, renderEvent.event);
                    }
                });

        ExecutionHistoryManager.runWithExecutionHistory(EXECUTOR_SERVICE, timedRunnable);
    }

    public static void queueImage(
            Game game, String label, Function<Game, FileUpload> image, Consumer<FileUpload> callback) {
        if (CircuitBreaker.isOpen()) {
            return;
        }
        Game snapshot = snapshotOf(game);
        var timedRunnable =
                new TimedRunnable(label + " for " + game.getName(), EXECUTION_TIME_SECONDS_WARNING_THRESHOLD, () -> {
                    try (FileUpload fileUpload = image.apply(snapshot)) {
                        callback.accept(fileUpload);
                    } catch (Exception e) {
                        BotLogger.error(new LogOrigin(game), "Failed to render " + label + ".", e);
                    }
                });
        ExecutionHistoryManager.runWithExecutionHistory(EXECUTOR_SERVICE, timedRunnable);
    }

    public static void queueImages(
            Game game, String label, Function<Game, List<FileUpload>> images, Consumer<List<FileUpload>> callback) {
        if (CircuitBreaker.isOpen()) {
            return;
        }
        Game snapshot = snapshotOf(game);
        var timedRunnable =
                new TimedRunnable(label + " for " + game.getName(), EXECUTION_TIME_SECONDS_WARNING_THRESHOLD, () -> {
                    List<FileUpload> fileUploads = List.of();
                    try {
                        fileUploads = images.apply(snapshot);
                        callback.accept(fileUploads);
                    } catch (Exception e) {
                        BotLogger.error(new LogOrigin(game), "Failed to render " + label + ".", e);
                    } finally {
                        fileUploads.forEach(MapRenderPipeline::closeQuietly);
                    }
                });
        ExecutionHistoryManager.runWithExecutionHistory(EXECUTOR_SERVICE, timedRunnable);
    }

    public static FileUpload renderOnThisThread(Game snapshot, DisplayType displayType, MapFocus focus) {
        RenderTimings timings = RenderTimings.disabled();
        MapRenderResult result =
                MapRenderer.render(new MapRenderRequest(snapshot, displayType, null, null, focus), timings);
        return MapUploads.toDiscord(snapshot, result, timings);
    }

    private static void closeQuietly(FileUpload fileUpload) {
        try {
            fileUpload.close();
        } catch (IOException e) {
            BotLogger.error("Could not close a rendered image upload.", e);
        }
    }

    public static void queueDetachedImage(String label, Supplier<FileUpload> image, Consumer<FileUpload> callback) {
        if (CircuitBreaker.isOpen()) {
            return;
        }
        var timedRunnable = new TimedRunnable(label, EXECUTION_TIME_SECONDS_WARNING_THRESHOLD, () -> {
            try (FileUpload fileUpload = image.get()) {
                if (fileUpload != null) {
                    callback.accept(fileUpload);
                }
            } catch (Exception e) {
                BotLogger.error("Failed to render " + label + ".", e);
            }
        });
        ExecutionHistoryManager.runWithExecutionHistory(EXECUTOR_SERVICE, timedRunnable);
    }

    private static Game snapshotOf(Game game) {
        try {
            return GameSnapshots.copy(game);
        } catch (Exception e) {
            BotLogger.error(
                    new LogOrigin(game), "Could not snapshot the game for rendering, rendering the live game.", e);
            return game;
        }
    }

    private static void uploadToDiscord(
            Game game, MapRenderResult result, RenderTimings timings, Consumer<FileUpload> callback) {
        try (var fileUpload = MapUploads.toDiscord(game, result, timings)) {
            if (fileUpload != null && callback != null) {
                callback.accept(fileUpload);
            }
        } catch (IOException e) {
            BotLogger.error("Could not render images for " + game.getName(), e);
        }
    }

    public static void queue(
            Game game, @Nullable SlashCommandInteractionEvent event, @Nullable Consumer<FileUpload> callback) {
        queue(game, event, null, null, callback, true);
    }

    public static void queue(
            Game game,
            @Nullable GenericInteractionCreateEvent event,
            @Nullable DisplayType displayType,
            @Nullable Consumer<FileUpload> callback) {
        queue(game, event, displayType, null, callback, true);
    }

    public static void queue(
            Game game,
            @Nullable GenericInteractionCreateEvent event,
            @Nullable DisplayType displayType,
            @Nullable String segment,
            @Nullable Consumer<FileUpload> callback) {
        queue(game, event, displayType, segment, callback, true);
    }

    public static void queueUnfoggedWithoutWebsiteUpload(
            Game game, @Nullable DisplayType displayType, Consumer<FileUpload> callback) {
        queue(game, null, displayType, null, callback, false);
    }

    public static void queueFocused(Game game, DisplayType displayType, MapFocus focus, Consumer<FileUpload> callback) {
        if (game == null) {
            throw new IllegalArgumentException("game cannot be null in render pipeline");
        }
        render(new RenderEvent(game, null, displayType, null, callback, false, focus, null));
    }

    public static void queueWithPlayerAreaOverride(
            Game game,
            @Nullable GenericInteractionCreateEvent event,
            @Nullable String segment,
            PlayerAreaOverride areaOverride,
            Consumer<FileUpload> callback) {
        if (game == null) {
            throw new IllegalArgumentException("game cannot be null in render pipeline");
        }
        render(new RenderEvent(game, event, DisplayType.all, segment, callback, false, null, areaOverride));
    }

    private static void queue(
            Game game,
            @Nullable GenericInteractionCreateEvent event,
            @Nullable DisplayType displayType,
            @Nullable String segment,
            @Nullable Consumer<FileUpload> callback,
            boolean uploadToWebsite) {
        if (game == null) {
            throw new IllegalArgumentException("game cannot be null in render pipeline");
        }
        render(new RenderEvent(game, event, displayType, segment, callback, uploadToWebsite, null, null));
    }

    public static ShutdownResult shutdown() {
        return ExecutorUtility.shutdownAndAwaitTermination(
                EXECUTOR_SERVICE, SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private record RenderEvent(
            Game game,
            GenericInteractionCreateEvent event,
            DisplayType displayType,
            String segment,
            Consumer<FileUpload> callback,
            boolean uploadToWebsite,
            MapFocus focus,
            PlayerAreaOverride areaOverride) {}
}
