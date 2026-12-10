package ti4.service.actioncard;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;

@UtilityClass
public class ForceGiveActionCardService {

    public static void sendGiveACButtons(Player receiver, Player giver, Game game, String prompt) {
        if (XinTechHandler.hasAstromanticCloakSteel(giver)) {
            MessageHelper.sendMessageToChannel(
                    receiver.getCorrectChannel(),
                    receiver.getRepresentation()
                            + ", you cannot forcibly take " + giver.getRepresentationNoPing() + "'s"
                            + (game.isFowMode()
                                    ? " Action Cards."
                                    : " Action Cards because they have _Astromantic Cloak (Steel)!"));
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (var entry : giver.getActionCards().entrySet()) {
            String acName = Mapper.getActionCard(entry.getKey()).getName();
            buttons.add(Buttons.green(
                    "FFCC_" + giver.getFaction() + "_forceGiveAC_" + entry.getValue() + "_"
                            + FoWHelper.factionOrColorForButtonId(receiver),
                    acName,
                    CardEmojis.getACEmoji(giver)));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    game.isFowMode() ? receiver.getCorrectChannel() : game.getMainGameChannel(),
                    Msg.of("ac.give.noCardsToGive")
                            .with("player", Arg.player(giver, PlayerForm.REPRESENTATION_NO_PING)),
                    game);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(giver.getCardsInfoThread(), prompt, buttons);
    }
}
