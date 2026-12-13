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
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Storage;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.service.game.MegagameUndoService;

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
                String msg = Texts.getBean()
                        .render(
                                Msg.of("common.undo.other").with("command", game.getLatestCommand()),
                                Lang.of(game),
                                game);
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

        Game undo = GameManager.undo(game);
        if (undo == null) {
            event.getHook()
                    .sendMessage(Texts.getBean().render(Msg.of("common.undo.failed"), Lang.of(game), game))
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        StringBuilder msg =
                new StringBuilder(Texts.getBean().render(Msg.of("common.undo.success"), Lang.of(game), game));
        List<ThreadChannel> threadChannels = game.getMainGameChannel().getThreadChannels();
        for (ThreadChannel threadChannel_ : threadChannels) {
            if (threadChannel_.getName().equals(game.getName() + "-undo-log")) {
                msg.append(": ").append(threadChannel_.getJumpUrl());
                break;
            }
        }
        event.getHook().sendMessage(msg + ".").setEphemeral(true).queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
