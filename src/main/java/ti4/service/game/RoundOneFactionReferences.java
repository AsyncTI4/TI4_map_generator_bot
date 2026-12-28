package ti4.service.game;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.utils.FileUpload;
import ti4.ResourceHelper;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageUploads;
import ti4.message.MessageHelper;

final class RoundOneFactionReferences {
    private static final int MAX_ATTACHMENTS = 10;
    private static final String REFERENCE_PATH = "quick_reference/";
    private static final String MESSAGES = "setup.factionReferences.";

    private RoundOneFactionReferences() {}

    static void send(Game game) {
        SupportedLanguage gameLanguage = Lang.of(game);
        List<Player> players = game.getRealPlayers();
        boolean useRussianBoards =
                gameLanguage == SupportedLanguage.RU && !game.isThundersEdge() && !game.isTwilightsFallMode();
        if (!game.isFowMode()) {
            sendShared(game, players, gameLanguage, useRussianBoards);
        } else if (useRussianBoards) {
            players.forEach(RoundOneFactionReferences::sendPrivate);
        }
    }

    private static void sendShared(
            Game game, List<Player> players, SupportedLanguage language, boolean useRussianBoards) {
        var channel = game.getActionsChannel();
        if (channel == null) return;

        boolean russian = language == SupportedLanguage.RU;
        String directory = REFERENCE_PATH + (russian ? "ru/" : game.isThundersEdge() ? "TE/" : "PoK/");
        String extension = russian ? ".webp" : ".png";
        StringBuilder message = new StringBuilder(Msg.of(MESSAGES + "shared").build(language));
        List<FileUpload> files = new ArrayList<>();
        boolean hasBoards = false;
        boolean hasCards = false;
        for (Player player : players) {
            String faction = player.getFaction();
            List<File> boards = useRussianBoards ? russianBoards(faction) : List.of();
            if (!boards.isEmpty()) {
                hasBoards = true;
                boards.stream().map(FileUpload::fromData).forEach(files::add);
                continue;
            }
            String path = ResourceHelper.getResourceFromFolder(directory, faction.toLowerCase(Locale.ROOT) + extension);
            if (path == null) {
                var missing = Msg.of(MESSAGES + "missing").with("faction", faction);
                message.append("\n- ").append(missing.build(language));
                continue;
            }
            hasCards = true;
            files.add(
                    russian
                            ? FileUpload.fromData(new File(path))
                            : ImageUploads.createFileUpload(ImageHelper.read(path), faction + "_ref"));
        }

        if (files.isEmpty() && russian && !players.isEmpty() && !game.isTwilightsFallMode()) {
            MessageHelper.sendMessageToChannel(channel, message.toString());
            return;
        }
        if (hasBoards)
            message.append("\n-# ").append(Msg.of(MESSAGES + "boardNote").build(language));
        if (hasCards)
            message.append("\n-# ")
                    .append(Msg.of(MESSAGES + "quickReferenceNote").build(language));
        for (int start = 0; start < files.size(); start += MAX_ATTACHMENTS) {
            List<FileUpload> batch = files.subList(start, Math.min(start + MAX_ATTACHMENTS, files.size()));
            MessageHelper.sendMessageWithFiles(channel, batch, message.toString(), true, false);
        }
    }

    private static void sendPrivate(Player player) {
        List<File> boards = russianBoards(player.getFaction());
        if (boards.isEmpty()) return;

        ThreadChannel thread = player.getCardsInfoThread();
        if (thread == null) return;

        var language = SupportedLanguage.RU;
        String message = Msg.of(MESSAGES + "personal").build(language) + "\n-# "
                + Msg.of(MESSAGES + "boardNote").build(language);
        List<FileUpload> files = boards.stream().map(FileUpload::fromData).toList();
        MessageHelper.sendMessageWithFiles(thread, files, message, false, false);
    }

    private static List<File> russianBoards(String faction) {
        String alias = faction.toLowerCase(Locale.ROOT);
        String board = switch (alias) {
            case "keleresa", "keleresm", "keleresx" -> "keleres";
            default -> alias;
        };
        String directory = REFERENCE_PATH + "PoK/ru/";
        String front = ResourceHelper.getResourceFromFolder(directory, board + "-front.webp");
        String back = ResourceHelper.getResourceFromFolder(directory, board + "-back.webp");
        if (front == null || back == null) return List.of();

        return List.of(new File(front), new File(back));
    }
}
