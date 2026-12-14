package ti4.discord.interactions.buttons.handlers.edict.resolver;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ObjectiveHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.emoji.CardEmojis;

public class TfForetellResolver implements EdictResolver {
    @Getter
    public String edict = "tf-foretell";

    private static List<Button> buttons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (int loc = 1; loc <= game.getPublicObjectives1Peekable().size(); loc++) {
            String id = player.factionButtonChecker() + "foretellPeak_1_" + loc;
            String label =
                    Texts.getBean().render(Msg.of("agenda.edict.stage1").with("position", loc), Lang.of(game), game);
            buttons.add(Buttons.green(id, label, CardEmojis.Public1alt));
        }
        for (int loc = 1; loc <= game.getPublicObjectives2Peekable().size(); loc++) {
            String id = player.factionButtonChecker() + "foretellPeak_2_" + loc;
            String label =
                    Texts.getBean().render(Msg.of("agenda.edict.stage2").with("position", loc), Lang.of(game), game);
            buttons.add(Buttons.blue(id, label, CardEmojis.Public2alt));
        }
        buttons.add(Buttons.DONE_DELETE_BUTTONS.withLabel(
                Texts.getBean().render(Msg.of("agenda.edict.finish"), Lang.of(game), game)));
        return buttons;
    }

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), playerPing(player), buttons(game, player));
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(), Texts.getBean().render(Msg.of("agenda.edict.rule"), Lang.of(game), game));
    }

    @ButtonHandler("foretellPeak_")
    private static void foretellPeak(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String stage = buttonID.split("_")[1];
        int location = Integer.parseInt(buttonID.split("_")[2]);
        if ("1".equalsIgnoreCase(stage)) {
            ObjectiveHelper.secondHalfOfPeakStage1(game, player, location);
        } else {
            ObjectiveHelper.secondHalfOfPeakStage2(game, player, location);
        }

        String peaks = game.getStoredValue("foretellPeaks") + "x";
        if (buttonID.contains("oracular")) {
            peaks = "xxx";
        }
        game.setStoredValue("foretellPeaks", peaks);
        if (peaks.length() >= 3) {
            game.removeStoredValue("foretellPeaks");
            ButtonHelper.deleteMessage(event);
        } else {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
    }
}
