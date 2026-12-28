package ti4.service.game;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.helpers.DateTimeHelper;
import ti4.helpers.Storage;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;

@UtilityClass
public class GameUndoNameService {

    private static final Pattern lastestCommandPattern = Pattern.compile("^(?>latest_command ).*$");
    private static final Pattern lastModifiedPattern = Pattern.compile("^(?>last_modified_date ).*$");
    private static final Pattern undoFileNamePattern = Pattern.compile("([A-Za-z0-9_-]+_\\d+\\.txt)");
    private static final Comparator<File> fileComparator =
            Comparator.comparingInt(file -> getUndoNumberFromFileName(file.getName()));

    public static Map<String, String> getUndoNamesToCommandText(Game game, int limit) {
        SupportedLanguage language = Lang.of(game);
        Path undoPath = Storage.getGameUndoDirectory(game.getName());
        try (DirectoryStream<Path> directoryStream = Files.newDirectoryStream(undoPath, game.getName() + "_*")) {
            return StreamSupport.stream(directoryStream.spliterator(), false)
                    .map(Path::toFile)
                    .sorted(fileComparator.reversed())
                    .limit(limit)
                    .collect(Collectors.toMap(
                            File::getName, file -> getLastModifiedDateAndLastCommandTextFromFile(file, language)));
        } catch (IOException e) {
            BotLogger.error(new LogOrigin(game), "Error listing files in directory: " + undoPath, e);
            return Collections.emptyMap();
        }
    }

    private static String getLastModifiedDateAndLastCommandTextFromFile(File file, SupportedLanguage language) {
        long dateTime = System.currentTimeMillis();
        long fileLastModifiedDate = file.lastModified();

        String latestCommand = "";
        String lastModifiedDateString = "";
        try {
            List<String> fileLines = Files.readAllLines(file.toPath());
            latestCommand = fileLines.stream()
                    .filter(line -> lastestCommandPattern.matcher(line).matches())
                    .findFirst()
                    .map(s -> SavedCommandText.display(StringUtils.substringAfter(s, " "), language))
                    .orElseGet(() -> Msg.of("game.undo.entry.noCommand").build(language));

            lastModifiedDateString = fileLines.stream()
                    .filter(line -> lastModifiedPattern.matcher(line).matches())
                    .findFirst()
                    .map(s -> StringUtils.substringAfter(s, " "))
                    .map(Long::parseLong)
                    .map(lastModifiedDate -> DateTimeHelper.getTimeRepresentationToSeconds(dateTime - lastModifiedDate))
                    .orElse(DateTimeHelper.getTimestampFromMillisecondsEpoch(fileLastModifiedDate));
        } catch (Exception e) {
            BotLogger.error("Could not get AutoComplete data from undo file: " + file.getName(), e);
        }

        return Msg.of("game.undo.entry")
                .with("file", Arg.raw(file.getName()))
                .with("time", Arg.raw(lastModifiedDateString))
                .with("command", Arg.raw(latestCommand))
                .build(language);
    }

    public static int getUndoNumberFromFileName(String name) {
        String number = StringUtils.substringAfterLast(name, "_");
        number = StringUtils.substringBefore(number, ".txt");
        return StringUtils.isEmpty(number) ? 0 : Integer.parseInt(number);
    }

    public static Integer getUndoNumberFromSelection(String gameName, String selection) {
        if (StringUtils.isBlank(selection)) {
            return null;
        }

        // Accept either the raw filename or the human-readable autocomplete label.
        var matcher = undoFileNamePattern.matcher(selection);
        while (matcher.find()) {
            String fileName = matcher.group(1);
            if (StringUtils.startsWith(fileName, gameName + "_")) {
                return getUndoNumberFromFileName(fileName);
            }
        }

        return null;
    }

    public static List<Integer> getSortedUndoNumbers(String gameName) {
        String gameNameFileNamePrefix = gameName + "_";
        var gameUndoPath = Storage.getGameUndoDirectory(gameName);
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(gameUndoPath, gameNameFileNamePrefix + "*")) {
            List<Integer> undoNumbers = new ArrayList<>();
            for (Path path : stream) {
                String fileName = path.getFileName().toString();
                String undoNumberStr = StringUtils.substringBetween(fileName, gameNameFileNamePrefix, Constants.TXT);
                if (undoNumberStr != null) {
                    try {
                        undoNumbers.add(Integer.parseInt(undoNumberStr));
                    } catch (NumberFormatException e) {
                        BotLogger.error("Could not parse undo number '" + undoNumberStr + "' for game " + gameName, e);
                    }
                }
            }
            undoNumbers.sort(Integer::compareTo);
            return undoNumbers;
        } catch (Exception e) {
            BotLogger.error("Failed to get undo numbers for game " + gameName, e);
            return Collections.emptyList();
        }
    }

    public static int getLatestUndoNumber(String gameName) {
        var sortedUndoNumbers = getSortedUndoNumbers(gameName);
        if (sortedUndoNumbers.isEmpty()) {
            return -1;
        }
        return sortedUndoNumbers.getLast();
    }
}
