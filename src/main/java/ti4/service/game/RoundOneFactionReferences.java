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
import ti4.i18n.Texts;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageUploads;
import ti4.message.MessageHelper;

final class RoundOneFactionReferences {
    private static final int MAX_ATTACHMENTS = 10;
    private static final String REFERENCE_PATH = "quick_reference/";
    private static final String MESSAGES = "setup.factionReferences.";

    private RoundOneFactionReferences() {}

    static void send(Game game) {
        boolean shared = !game.isFowMode();
        boolean hasRussianEdition = !game.isThundersEdge() && !game.isTwilightsFallMode();
        SupportedLanguage gameLanguage = Lang.of(game);
        List<Player> players = game.getRealPlayers();
        boolean sharedRussian = shared && hasRussianEdition && gameLanguage == SupportedLanguage.RU;
        if (shared) {
            sendShared(game, players, gameLanguage, sharedRussian);
        }
        if (hasRussianEdition && !sharedRussian) {
            players.stream()
                    .filter(player -> Lang.of(player) == SupportedLanguage.RU)
                    .forEach(player -> sendPrivate(game, player));
        }
    }

    private static void sendShared(Game game, List<Player> players, SupportedLanguage language, boolean russian) {
        var channel = game.getActionsChannel();
        if (channel == null) return;

        String directory = REFERENCE_PATH + (game.isThundersEdge() ? "TE/" : "PoK/");
        StringBuilder message = new StringBuilder(text(game, language, "shared"));
        List<FileUpload> files = new ArrayList<>();
        for (Player player : players) {
            String faction = player.getFaction();
            List<File> boards = russian ? russianBoards(faction) : List.of();
            if (!boards.isEmpty()) {
                boards.stream().map(FileUpload::fromData).forEach(files::add);
                continue;
            }
            String path = ResourceHelper.getResourceFromFolder(directory, faction.toLowerCase(Locale.ROOT) + ".png");
            if (path == null) {
                var missing = Msg.of(MESSAGES + "missing").with("faction", faction);
                message.append("\n- ").append(Texts.getBean().render(missing, language, game));
            } else {
                files.add(ImageUploads.createFileUpload(ImageHelper.read(path), faction + "_ref"));
            }
        }

        message.append("\n-# ").append(text(game, language, russian ? "boardNote" : "quickReferenceNote"));
        for (int start = 0; start < files.size(); start += MAX_ATTACHMENTS) {
            List<FileUpload> batch = files.subList(start, Math.min(start + MAX_ATTACHMENTS, files.size()));
            MessageHelper.sendMessageWithFiles(channel, batch, message.toString(), true, false);
        }
    }

    private static void sendPrivate(Game game, Player player) {
        List<File> boards = russianBoards(player.getFaction());
        if (boards.isEmpty()) return;

        ThreadChannel thread = player.getCardsInfoThread();
        if (thread == null) return;

        var language = SupportedLanguage.RU;
        String message = text(game, language, "personal") + "\n-# " + text(game, language, "boardNote");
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

    private static String text(Game game, SupportedLanguage language, String key) {
        return Texts.getBean().render(Msg.of(MESSAGES + key), language, game);
    }
}
