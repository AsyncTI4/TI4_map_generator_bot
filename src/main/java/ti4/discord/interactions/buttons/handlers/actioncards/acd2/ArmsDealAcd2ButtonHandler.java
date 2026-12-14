package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

@UtilityClass
class ArmsDealAcd2ButtonHandler {

    @ButtonHandler("resolveArmsDeal")
    public static void resolveArmsDeal(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        Set<Player> neighbours = player.getAbilityNeighbours();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player || !neighbours.contains(p2)) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("armsDealStep2_" + p2.getFaction(), "gray", p2));
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.neighbor").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("armsDealStep2_")
    public static void resolveArmsDealStep2(Game game, ButtonInteractionEvent event, String buttonID) {
        String faction = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        if (p2 == null) return;
        List<Button> buttons = new ArrayList<>(
                Helper.getTileWithShipsPlaceUnitButtons(p2, game, "cruiser", "placeOneNDone_skipbuild"));
        buttons.add(Buttons.red("deleteButtons", Msg.of("ac.effect.place.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                p2.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.cruiser").with("player", p2.getRepresentation()),
                                Lang.of(game),
                                game),
                buttons);
        buttons = new ArrayList<>(
                Helper.getTileWithShipsPlaceUnitButtons(p2, game, "destroyer", "placeOneNDone_skipbuild"));
        buttons.add(Buttons.red("deleteButtons", Msg.of("ac.effect.place.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                p2.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.destroyer").with("player", p2.getRepresentation()),
                                Lang.of(game),
                                game),
                buttons);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
