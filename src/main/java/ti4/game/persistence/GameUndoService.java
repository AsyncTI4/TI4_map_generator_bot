package ti4.game.persistence;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Storage;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.GameMessageManager;
import ti4.message.MessageHelper;
import ti4.service.draft.DraftManager;
import ti4.service.game.GameUndoNameService;
import ti4.service.info.CardsInfoService;
import ti4.spring.websocket.GameWebStatePipeline;

@UtilityClass
class GameUndoService {

    static int createUndoCopy(String gameName) {
        return GameFileLockManager.wrapWithReadLock(gameName, () -> {
            int latestIndex = cleanUpExcessUndoFilesAndReturnLatestIndex(gameName);
            if (latestIndex < 0) return -1;
            File gameFile = Storage.getGameFile(gameName + Constants.TXT);
            if (!gameFile.exists()) return -1;
            try {
                int createdUndoIndex = latestIndex + 1;
                Path mapUndoStorage = Storage.getGameUndo(gameName, getUndoFileName(gameName, createdUndoIndex));
                Files.copy(gameFile.toPath(), mapUndoStorage, StandardCopyOption.REPLACE_EXISTING);
                return createdUndoIndex;
            } catch (Exception e) {
                BotLogger.error("Error copying undo file for " + gameName, e);
                return -1;
            }
        });
    }

    private static int cleanUpExcessUndoFilesAndReturnLatestIndex(String gameName) {
        try {
            List<Integer> undoNumbers = GameUndoNameService.getSortedUndoNumbers(gameName);
            if (undoNumbers.isEmpty()) return 0;

            int maxUndoNumber = undoNumbers.getLast();
            ManagedGame managedGame = GameManager.getManagedGame(gameName);
            int maxUndoFilesPerGame = managedGame != null && managedGame.isHasEnded() ? 10 : 100;
            int oldestUndoNumberThatShouldExist = maxUndoNumber - maxUndoFilesPerGame;

            undoNumbers.stream()
                    .filter(undoIndex -> undoIndex < oldestUndoNumberThatShouldExist)
                    .map(undoIndex -> getUndoFileName(gameName, undoIndex))
                    .forEach(fileName -> deleteFile(Storage.getGameUndo(gameName, fileName)));

            return maxUndoNumber;
        } catch (Exception e) {
            BotLogger.error("Error trying clean up excess undo files for: " + gameName, e);
        }
        return -1;
    }

    @Nullable
    static Game undo(Game game) {
        int latestUndoIndex = cleanUpExcessUndoFilesAndReturnLatestIndex(game.getName());
        return lockAndUndo(game, latestUndoIndex - 1, latestUndoIndex);
    }

    @Nullable
    static Game undo(Game game, int undoIndex) {
        if (undoIndex <= 0) return null;
        int latestUndoIndex = cleanUpExcessUndoFilesAndReturnLatestIndex(game.getName());
        return lockAndUndo(game, undoIndex, latestUndoIndex);
    }

    static boolean undoWouldChangeCards(Game game) {
        int latestUndoIndex = GameUndoNameService.getLatestUndoNumber(game.getName());
        return undoWouldChangeCards(game, latestUndoIndex - 1, latestUndoIndex);
    }

    static boolean undoWouldChangeCards(Game game, int undoIndex) {
        int latestUndoIndex = GameUndoNameService.getLatestUndoNumber(game.getName());
        return undoWouldChangeCards(game, undoIndex, latestUndoIndex);
    }

    private static boolean undoWouldChangeCards(Game game, int undoIndex, int latestUndoIndex) {
        if (latestUndoIndex <= 1) return false;
        if (!undoFilesExist(game.getName(), undoIndex, latestUndoIndex)) return false;
        Game earlier = readUndoState(game.getName(), undoIndex);
        return earlier != null && cardsDiffer(game, earlier);
    }

    @Nullable
    private static Game readUndoState(String gameName, int undoIndex) {
        Path undoPath = Storage.getGameUndo(gameName, getUndoFileName(gameName, undoIndex));
        if (!Files.exists(undoPath)) return null;
        try {
            return GameLoadService.readGame(Files.readAllLines(undoPath, Charset.defaultCharset()));
        } catch (Exception e) {
            BotLogger.error("Could not read undo save for " + gameName, e);
            return null;
        }
    }

    private static boolean cardsDiffer(Game game, Game earlier) {
        for (Player earlierPlayer : earlier.getRealPlayers()) {
            Player player = game.getPlayerFromColorOrFaction(earlierPlayer.getFaction());
            if (player != null
                    && (earlierPlayer.getAcCount() != player.getAcCount() || earlierPlayer.getSo() != player.getSo())) {
                return true;
            }
        }
        return false;
    }

    private static Game lockAndUndo(Game gameToUndo, int undoIndex, int latestUndoIndex) {
        return GameFileLockManager.wrapWithWriteLock(
                gameToUndo.getName(), () -> undo(gameToUndo, undoIndex, latestUndoIndex));
    }

    private static Game undo(Game gameToUndo, int undoIndex, int latestUndoIndex) {
        if (latestUndoIndex <= 1) return null;
        String gameName = gameToUndo.getName();
        try {
            File currentGameFile = Storage.getGameFile(gameName + Constants.TXT);
            if (!currentGameFile.exists()) {
                BotLogger.error(new LogOrigin(gameToUndo), "Game file for " + gameName + " doesn't exist!");
                return null;
            }
            if (!undoFilesExist(gameName, undoIndex, latestUndoIndex)) {
                BotLogger.warning(
                        new LogOrigin(gameToUndo),
                        "Cannot undo " + gameName + " to save " + undoIndex + ", latest save is " + latestUndoIndex
                                + ": a required undo file is missing.");
                return null;
            }
            Game savedButtonsGame = null;
            if (undoIndex != latestUndoIndex - 1) {
                replaceGameFileWithUndo(gameName, undoIndex + 1, currentGameFile.toPath());
                savedButtonsGame = GameLoadService.load(gameName);
            }

            replaceGameFileWithUndo(gameName, undoIndex, currentGameFile.toPath());
            Game loadedGame = GameLoadService.load(gameName);
            if (loadedGame == null) { // rollback if we failed to load the undo
                replaceGameFileWithUndo(gameName, latestUndoIndex, currentGameFile.toPath());
                return null;
            }
            GameWebStatePipeline.queue(loadedGame);

            generateSavedButtons(Objects.requireNonNullElse(savedButtonsGame, gameToUndo));
            sendAnyChangedCardsInfo(gameToUndo, loadedGame);
            if (DraftManager.hasDraftManager(loadedGame)) {
                loadedGame.getDraftManager().onUndo();
            }
            GameMessageManager.removeAfter(gameName, loadedGame.getLastModifiedDate());

            List<String> undoCommands = removeUndoneSaves(gameToUndo, undoIndex, latestUndoIndex);
            if (!gameToUndo.isFowMode()) {
                sendUndoConfirmationMessage(gameToUndo, undoIndex, latestUndoIndex, undoCommands);
            }
            return loadedGame;
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(gameToUndo), "Error trying to undo: " + gameName, e);
            return null;
        }
    }

    private static boolean undoFilesExist(String gameName, int undoIndex, int latestUndoIndex) {
        if (!undoFileExists(gameName, undoIndex)) return false;
        return undoIndex == latestUndoIndex - 1 || undoFileExists(gameName, undoIndex + 1);
    }

    private static boolean undoFileExists(String gameName, int undoIndex) {
        return Files.exists(Storage.getGameUndo(gameName, getUndoFileName(gameName, undoIndex)));
    }

    private static void sendAnyChangedCardsInfo(Game game, Game loadedGame) {
        for (Player p1 : loadedGame.getRealPlayers()) {
            Player p2 = game.getPlayerFromColorOrFaction(p1.getFaction());
            if (p2 != null && (p1.getAcCount() != p2.getAcCount() || p1.getSo() != p2.getSo())) {
                CardsInfoService.sendCardsInfo(loadedGame, p1);
            }
        }
        if (loadedGame.getRealPlayers().size() < 1) {
            for (Player player : loadedGame.getPlayers().values()) {
                if (loadedGame
                        .getStoredValue(player.getUserID() + "queuedMiltyPick")
                        .isEmpty()) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.gray(
                            "restartAllMiltyQueue", Msg.of("common.game.queuesClear.button"), Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            loadedGame.getMainGameChannel(),
                            Msg.of("common.gameUndo.ifQueueCausingIssuesUse").build(game),
                            buttons);
                    break;
                }
            }
        }
    }

    private static void replaceGameFileWithUndo(String gameName, int undoIndex, Path gameFilePath) throws IOException {
        Path undoFilePath = Storage.getGameUndo(gameName, getUndoFileName(gameName, undoIndex));
        Files.copy(undoFilePath, gameFilePath, StandardCopyOption.REPLACE_EXISTING);
    }

    private static String getUndoFileName(String gameName, int undoIndex) {
        return gameName + "_" + undoIndex + Constants.TXT;
    }

    private static List<String> removeUndoneSaves(Game gameToUndo, int undoIndex, int latestUndoIndex) {
        Map<String, String> undoNamesToCommandText =
                GameUndoNameService.getUndoNamesToCommandText(gameToUndo, latestUndoIndex - undoIndex);
        List<String> undoCommands = new ArrayList<>();
        for (int i = latestUndoIndex; i > undoIndex; i--) {
            String fileName = getUndoFileName(gameToUndo.getName(), i);
            undoCommands.add(undoNamesToCommandText.get(fileName));
            Path currentUndo = Storage.getGameUndo(gameToUndo.getName(), fileName);
            if (!currentUndo.toFile().delete()) {
                BotLogger.error(new LogOrigin(gameToUndo), "Failed to delete undo file: " + currentUndo);
            }
        }
        return undoCommands;
    }

    private static void sendUndoConfirmationMessage(
            Game game, int undoIndex, int latestUndoIndex, List<String> undoCommands) {
        StringBuilder sb = new StringBuilder("Rolled back to save `")
                .append(undoIndex)
                .append("` from `")
                .append(latestUndoIndex)
                .append("`:\n");

        String gameName = game.getName();
        for (int i = 0; i < undoCommands.size(); i++) {
            sb.append("> `")
                    .append(latestUndoIndex - i)
                    .append("` ")
                    .append(undoCommands.get(i))
                    .append('\n');
        }
        ButtonHelper.findOrCreateThreadWithMessage(game, gameName + "-undo-log", sb.toString());
    }

    private static void generateSavedButtons(Game game) {
        try {
            if (!game.getSavedButtons().isEmpty()
                    && game.getSavedChannel() != null
                    && !game.getPhaseOfGame().contains("status")) {
                MessageHelper.sendMessageToChannelWithButtons(
                        game.getSavedChannel(), game.getSavedMessage(), ButtonHelper.getSavedButtons(game));
            }
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(game), "Error trying to generated saved buttons for " + game.getName(), e);
        }
    }

    private static void deleteFile(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (Exception e) {
            BotLogger.error("Error trying to delete file: " + path, e);
        }
    }

    static Game loadUndoForMissingGame(String gameName) {
        List<Integer> sortedUndoNumbers = GameUndoNameService.getSortedUndoNumbers(gameName);
        if (sortedUndoNumbers.isEmpty()) {
            BotLogger.warning("Attempted to load undo for missing game, but one did not exist: " + gameName);
            return null;
        }
        int latestUndoIndex = sortedUndoNumbers.getLast();
        File currentGameFile = Storage.getGameFile(gameName + Constants.TXT);
        try {
            replaceGameFileWithUndo(gameName, latestUndoIndex, currentGameFile.toPath());
            Game loadedGame = GameLoadService.load(gameName);
            if (loadedGame != null) {
                GameWebStatePipeline.queue(loadedGame);
            }
            return loadedGame;
        } catch (IOException e) {
            BotLogger.error("Error trying to undo for missing game: " + gameName, e);
        }
        return null;
    }
}
