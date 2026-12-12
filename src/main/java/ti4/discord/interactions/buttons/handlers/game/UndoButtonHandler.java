package ti4.discord.interactions.buttons.handlers.game;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Storage;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.service.game.GameUndoNameService;
import ti4.service.game.MegagameUndoService;
import ti4.service.game.UndoCardsWarningService;

@UtilityClass
class UndoButtonHandler {

    @ButtonHandler(value = "ultimateUndo_", save = false)
    public static void ultimateUndo_(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!MegagameUndoService.mayUndoLatestStep(game, player, event.getMember())) {
            MegagameUndoService.pingGmsForUndo(event, game);
            return;
        }
        if (!game.getSavedButtons().isEmpty()) {
            String buttonString = game.getSavedButtons().getFirst();
            String colorOrFaction = buttonString.split(";")[0];
            Player p = game.getPlayerFromColorOrFaction(colorOrFaction);
            if (p != null && player != p && !"null".equals(colorOrFaction)) {
                // if the last button was pressed by a non-faction player, allow anyone to undo
                // it
                String msg =
                        "You were not the player who pressed the latest button. Use `/game undo` if you truly wish to undo "
                                + game.getLatestCommand() + ".";
                MessageHelper.sendMessageToChannel(event.getChannel(), msg);
                return;
            }
        }

        String highestNumBefore = buttonID.split("_")[1];
        Path gameUndoDirectory = Storage.getGameUndoDirectory(game.getName());
        String gameName = game.getName();
        String gameNameForUndoStart = gameName + "_";

        List<Integer> numbers = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(gameUndoDirectory, gameNameForUndoStart + "*")) {
            for (Path filePath : stream) {
                String fileName = filePath.getFileName()
                        .toString()
                        .replace(gameNameForUndoStart, "")
                        .replace(Constants.TXT, "");
                numbers.add(Integer.parseInt(fileName));
            }
        } catch (IOException e) {
            BotLogger.error(new LogOrigin(event), "Error while reading game undo directory: " + gameUndoDirectory, e);
        }

        int maxNumber = numbers.isEmpty()
                ? 0
                : numbers.stream().mapToInt(value -> value).max().orElseThrow(NoSuchElementException::new);

        if (highestNumBefore.equalsIgnoreCase(String.valueOf(maxNumber - 1))
                || highestNumBefore.equalsIgnoreCase(String.valueOf(maxNumber + 1))) {
            ButtonHelper.deleteMessage(event);
        }

        if (maxNumber > 1 && GameManager.undoWouldChangeCards(game)) {
            String requester = player == null ? "someone" : FoWHelper.actorOrAnon(game, player, "someone");
            String token =
                    UndoCardsWarningService.registerRequester(event.getUser().getId());
            MessageChannel channel = game.getMainGameChannel() == null ? event.getChannel() : game.getMainGameChannel();
            MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                    channel,
                    UndoCardsWarningService.warning(requester),
                    List.of(UndoCardsWarningService.confirmLatest(maxNumber - 1, token)));
            return;
        }

        if (GameManager.undo(game) == null) {
            sendUndoFailed(event);
            return;
        }
        sendUndoDetails(event, game);
    }

    @ButtonHandler(value = "undoCardsConfirmLatest_", save = false)
    public static void undoCardsConfirmLatest_(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!isRequester(buttonID, "undoCardsConfirmLatest_", event)) return;
        if (!MegagameUndoService.mayUndoLatestStep(game, player, event.getMember())) {
            MegagameUndoService.pingGmsForUndo(event, game);
            return;
        }
        int targetUndoIndex = parseUndoIndex(buttonID, "undoCardsConfirmLatest_");
        if (targetUndoIndex < 1 || GameUndoNameService.getLatestUndoNumber(game.getName()) - 1 != targetUndoIndex) {
            event.getHook()
                    .sendMessage(
                            "The game changed after the warning, so the undo was not performed. Press UNDO again if you still want to undo.")
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        if (GameManager.undo(game, targetUndoIndex) == null) {
            sendUndoFailed(event);
            return;
        }
        sendUndoDetails(event, game);
    }

    @ButtonHandler(value = "undoCardsConfirmSave_", save = false)
    public static void undoCardsConfirmSave_(ButtonInteractionEvent event, Game game, String buttonID) {
        if (!isRequester(buttonID, "undoCardsConfirmSave_", event)) return;
        if (!MegagameUndoService.mayUndo(game, event.getMember())) {
            MegagameUndoService.pingGmsForUndo(event, game);
            return;
        }
        if (GameManager.undo(game, parseUndoIndex(buttonID, "undoCardsConfirmSave_")) == null) {
            sendUndoFailed(event);
            return;
        }
        sendUndoDetails(event, game);
    }

    private static boolean isRequester(String buttonID, String prefix, ButtonInteractionEvent event) {
        if (UndoCardsWarningService.isRequester(
                parseToken(buttonID, prefix), event.getUser().getId())) return true;
        event.getHook()
                .sendMessage(
                        "Only the player who asked for this undo can confirm it. If that was you, press UNDO again.")
                .setEphemeral(true)
                .queue(Consumers.nop(), BotLogger::catchRestError);
        return false;
    }

    private static int parseUndoIndex(String buttonID, String prefix) {
        String[] args = parseArgs(buttonID, prefix);
        try {
            return Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String parseToken(String buttonID, String prefix) {
        String[] args = parseArgs(buttonID, prefix);
        return args.length > 1 ? args[1] : "";
    }

    private static String[] parseArgs(String buttonID, String prefix) {
        return buttonID.substring(prefix.length()).split("_");
    }

    private static void sendUndoFailed(ButtonInteractionEvent event) {
        event.getHook()
                .sendMessage("Failed to undo.")
                .setEphemeral(true)
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void sendUndoDetails(ButtonInteractionEvent event, Game game) {
        StringBuilder msg =
                new StringBuilder("You undid something, the details of which can be found in the `#undo-log` thread");
        List<ThreadChannel> threadChannels = game.getMainGameChannel().getThreadChannels();
        for (ThreadChannel threadChannel : threadChannels) {
            if (threadChannel.getName().equals(game.getName() + "-undo-log")) {
                msg.append(": ").append(threadChannel.getJumpUrl());
                break;
            }
        }
        event.getHook().sendMessage(msg + ".").setEphemeral(true).queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
