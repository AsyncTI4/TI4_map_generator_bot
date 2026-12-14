package ti4.service.fow;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import software.amazon.awssdk.utils.StringUtils;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MentionGuard;
import ti4.message.MessageHelper;
import ti4.service.emoji.ColorEmojis;

@UtilityClass
public class WhisperService {

    public static void sendWhisper(
            Game game,
            Player player,
            Player player_,
            String msg,
            String anonY,
            MessageChannel feedbackChannel,
            Guild guild) {
        if (game.isWhispersDisabled()) {
            MessageHelper.sendMessageToChannel(feedbackChannel, Msg.of("fow.whisper.disabled"), game);
            return;
        }

        String realIdentity = player_.getRepresentationUnfogged();
        String player1 = ColorEmojis.getColorEmojiWithName(player.getColor());
        if (!game.isFowMode() && !(feedbackChannel instanceof ThreadChannel)) {
            feedbackChannel = player.getCardsInfoThread();
            MessageHelper.sendMessageToChannel(
                    feedbackChannel,
                    Texts.getBean()
                            .render(
                                    Msg.of("fow.whisper.hint").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game));
        }
        if (!game.isFowMode()) {
            player1 = player.getFactionEmoji() + "(" + StringUtils.capitalize(player.getFaction()) + ") " + player1;
        }
        for (Player player2 : game.getRealPlayers()) {
            if ("".equalsIgnoreCase(player2.getPing())) {
                continue;
            }
            msg = msg.replace(player2.getPing(), player2.getUserName());
        }
        msg = MentionGuard.withoutAnyMentions(msg);

        boolean anonymous = "y".equalsIgnoreCase(anonY);
        String message = received(game, realIdentity, player1, anonymous, msg);
        String fail = Texts.getBean().render(Msg.of("fow.whisper.failed"), Lang.of(game), game);
        String player2 = ColorEmojis.getColorEmojiWithName(player_.getColor());
        if (!game.isFowMode()) {
            player2 = player_.getFactionEmoji() + "(" + StringUtils.capitalize(player_.getFaction()) + ") " + player2;
            String key = player.getFaction() + "whisperHistoryTo" + player_.getFaction();
            String whisperHistory = game.getStoredValue(key);
            if (!"pbd1000".equalsIgnoreCase(game.getName())) {
                if (whisperHistory.isEmpty()) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("fow.whisper.first")
                                                    .with("sender", player.getFactionEmoji())
                                                    .with("target", player_.getFactionEmoji()),
                                            Lang.of(game),
                                            game));
                    game.setStoredValue(key, "1");
                } else {
                    int num = Integer.parseInt(whisperHistory);
                    num += 1;
                    game.setStoredValue(key, "" + num);
                    if ((num == 5 || num == 10)) {
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                Texts.getBean()
                                        .render(
                                                Msg.of("fow.whisper.count")
                                                        .with("sender", player.getFactionEmoji())
                                                        .with("target", player_.getFactionEmoji())
                                                        .with("count", num),
                                                Lang.of(game),
                                                game));
                    }
                }
            }
        }
        String success = confirmation(game, player1, player2, anonymous, msg);
        MessageHelper.sendPrivateMessageToPlayer(player_, game, feedbackChannel, message, fail, success);
    }

    static String received(Game game, String target, String sender, boolean anonymous, String body) {
        if (anonymous)
            return Texts.getBean()
                    .render(
                            Msg.of("fow.whisper.anonymous")
                                    .with("target", target)
                                    .with("body", body),
                            Lang.of(game),
                            game);
        return Texts.getBean()
                .render(
                        Msg.of("fow.whisper.received")
                                .with("target", target)
                                .with("sender", sender)
                                .with("body", body),
                        Lang.of(game),
                        game);
    }

    static String confirmation(Game game, String sender, String target, boolean anonymous, String body) {
        String success = Texts.getBean()
                .render(
                        Msg.of("fow.whisper.sent")
                                .with("sender", sender)
                                .with("anonymous", anonymous ? "yes" : "no")
                                .with("target", target)
                                .with("body", body),
                        Lang.of(game),
                        game);
        if (game.isFowMode()) success += Texts.getBean().render(Msg.of("fow.whisper.neighbors"), Lang.of(game), game);
        return success;
    }
}
