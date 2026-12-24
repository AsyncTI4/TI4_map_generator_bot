package ti4.discord.interactions.buttons.handlers.faction.discordantstars.axis;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.transaction.SendPromissoryService;

@UtilityClass
public class AxisPromissoryHandler {
    public static final String NOTE = "dspnaxis";
    public static final String PRODUCTION_MARKER = "axisIndustrySecrets";

    public static void offerDuringProduction(Player player) {
        if (!player.hasPlayablePromissoryInHand(NOTE)
                || player.getPromissoryNotesInPlayArea().contains(NOTE)) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged()
                        + ", you may play _Industry Secrets_ for +4 PRODUCTION and a 1-resource discount.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "resolvePNPlay_" + NOTE,
                                "Play Industry Secrets",
                                FactionEmojis.axis),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    public static void applyProduction(Player player) {
        if (!player.getSpentThingsThisWindow().contains(PRODUCTION_MARKER)) {
            player.addSpentThing(PRODUCTION_MARKER);
        }
    }

    public static void returnAtStatusStart(GenericInteractionCreateEvent event, Game game) {
        Player owner = game.getPNOwner(NOTE);
        if (owner == null) return;
        for (Player holder : game.getRealPlayers()) {
            if (holder != owner && holder.getPromissoryNotesInPlayArea().contains(NOTE)) {
                SendPromissoryService.returnPromissoryFromPlayAreaToOwner(event, game, holder, owner, NOTE);
            }
        }
    }
}
