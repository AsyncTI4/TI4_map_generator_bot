package ti4.helpers.async;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.modals.ModalMapping;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.RegexHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MentionGuard;
import ti4.message.MessageHelper;
import ti4.service.emoji.TI4Emoji;

@UtilityClass
public class RoundSummaryHelper {

    private static final Pattern OPTIONAL_TRAILING_PERIOD_AND_SPACE = Pattern.compile("\\.? ?$");
    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");

    @ButtonHandler("editEndOfRoundSummaries")
    public static void serveEditSummaryButtons(Game game, Player player, MessageChannel eventChannel) {
        List<Button> buttons = new ArrayList<>();
        for (int x = 1; x <= game.getRound(); x++) buttons.add(editSummaryButton(game, player, x));
        MessageChannel playerChannel = player.isRealPlayer() ? player.getCardsInfoThread() : eventChannel;
        MessageHelper.sendMessageToChannelWithButtons(
                playerChannel,
                Msg.of("common.roundSummary.chooseRoundSummaryViewEdit").build(game),
                buttons);
    }

    public static Button editSummaryButton(Game game, Player player, int round) {
        String roundSummary = game.getStoredValue(resolveRoundSummaryKey(player, String.valueOf(round)));
        String buttonID = "editRoundSummary_" + round + "~MDL";
        if (roundSummary.isEmpty()) {
            return Buttons.green(
                    buttonID, Msg.of("common.roundSummary.create.button").with("round", round), Lang.of(game));
        } else {
            return Buttons.blue(
                    buttonID, Msg.of("common.roundSummary.edit.button").with("round", round), Lang.of(game));
        }
    }

    @ButtonHandler("editRoundSummary_")
    public static void handleEditRoundSummary(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String roundNum = buttonID.replace("editRoundSummary_", "").replace("~MDL", "");

        String modalId = "finishEditRoundSummary_" + roundNum;
        String currentSummary = game.getStoredValue(resolveRoundSummaryKey(player, roundNum));
        if (currentSummary.isBlank()) currentSummary = null;

        String fieldID = "summary";
        TextInput summary = TextInput.create(fieldID, TextInputStyle.PARAGRAPH)
                .setPlaceholder(Msg.of("common.roundSummary.modal.placeholder").build(game))
                .setValue(currentSummary)
                .build();
        Modal modal = Modal.create(
                        modalId,
                        Msg.of("common.roundSummary.modal.title")
                                .with("round", roundNum)
                                .build(game))
                .addComponents(
                        Label.of(Msg.of("common.roundSummary.modal.label").build(game), summary))
                .build();
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
        // ButtonHelper.deleteMessage(event); Breaks submiting the summary for some reason
    }

    @ModalHandler("finishEditRoundSummary_")
    public static void finishEditRoundSummary(ModalInteractionEvent event, Game game, Player player, String modalID) {
        String regex = "finishEditRoundSummary_" + RegexHelper.intRegex("round");
        Matcher matcher = Pattern.compile(regex).matcher(modalID);
        if (matcher.matches()) {
            ModalMapping mapping = event.getValue("summary");
            String thoughts = mapping.getAsString();
            storeEndOfRoundSummary(game, player, matcher.group("round"), thoughts, false, event.getChannel());
        }
    }

    public static void storeEndOfRoundSummary(
            Game game, Player player, String roundNum, String thoughts, boolean append, MessageChannel eventChannel) {
        roundNum = NON_DIGIT.matcher(roundNum).replaceAll(""); // I only want the digits
        thoughts = MentionGuard.withoutRoleOrMassMentions(thoughts);
        String roundKey = resolveRoundSummaryKey(player, roundNum);
        String previousThoughts = "";
        if (append && !game.getStoredValue(roundKey).isEmpty()) {
            previousThoughts = game.getStoredValue(roundKey);
            previousThoughts =
                    OPTIONAL_TRAILING_PERIOD_AND_SPACE.matcher(previousThoughts).replaceFirst("") + "\n";
        }
        game.setStoredValue(roundKey, previousThoughts + thoughts);

        MessageChannel playerChannel = player.isRealPlayer() ? player.getCardsInfoThread() : eventChannel;
        MessageHelper.sendMessageToChannelWithButton(
                playerChannel,
                Msg.of("common.roundSummary.stored")
                        .with("player", resolvePlayerEmoji(player))
                        .build(game),
                Buttons.editSummaries(Lang.of(game)));
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                Msg.of("common.roundSummary.storedNotice")
                        .with("gm", game.getPlayersWithGMRole().contains(player) ? "yes" : "no")
                        .build(game));
    }

    public static String resolveRoundSummaryKey(Player player, String roundNum) {
        String keySuffix = player.isRealPlayer() || player.isEliminated() ? player.getFaction() : player.getUserName();
        return "endofround" + roundNum + keySuffix;
    }

    public static String resolvePlayerEmoji(Player player) {
        return player.isRealPlayer() || player.isEliminated()
                ? player.getFactionEmoji()
                : TI4Emoji.getRandomGoodDog(player.getUserID()).toString();
    }
}
