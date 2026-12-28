package ti4.discord.interactions.buttons.handlers.faction.discordantstars.zealots;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
public class RhodunPromissoryHandler {
    public static final String NOTE = "dspnrhod";

    public static boolean hasNote(Player player) {
        return player.hasPlayablePromissoryInHand(NOTE)
                && !player.getPromissoryNotesInPlayArea().contains(NOTE);
    }

    public static String reminder(Player player) {
        return Msg.of("tech.techChoice.favorOfRhodun").build(player);
    }

    @ButtonHandler("useFavorOfRhodun")
    public static void use(Game game, Player player, ButtonInteractionEvent event) {
        if (!hasNote(player)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "_Favor of Rhodun_ is no longer in your hand.");
            return;
        }
        PromissoryNoteHelper.resolvePNPlay(NOTE, player, game, event);
        ButtonHelper.deleteTheOneButton(event);
    }

    public static void announceUse(Player player) {
        MessageHelper.sendMessageToCorrectChannel(
                player, Msg.of("tech.favorOfRhodun.used").withPlayer(player, PlayerForm.REPRESENTATION_NO_PING));
    }
}
