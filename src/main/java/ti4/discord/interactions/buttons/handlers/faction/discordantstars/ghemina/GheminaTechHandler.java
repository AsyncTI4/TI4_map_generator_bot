package ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghemina;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;
import ti4.service.tech.PlayerTechService;

@UtilityClass
public class GheminaTechHandler {

    public static void offerWarSong(Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(player.factionButtonChecker() + "warsongRefresh", "Ready 1 Planet"));
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation()
                        + ", a reminder that you have _War Song Implants_, and as such, if you win this combat, you may ready 1 planet you control.",
                buttons);
    }

    @ButtonHandler("warsongRefresh")
    public static void warsongRefresh(ButtonInteractionEvent event, Player player, Game game) {
        if (!player.hasTechReady("dsghemg")) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "_War Song Implants_ is no longer ready.");
            return;
        }
        PlayerTechService.exhaustTechAndResolve(event, game, player, "dsghemg");
        ButtonHelper.deleteMessage(event);
    }

    public static void resolveWarSong(GenericInteractionCreateEvent event, Player player, Game game) {
        List<Button> buttons = Helper.getPlanetRefreshButtons(player, game);
        buttons.add(Buttons.red(player.factionButtonChecker() + "deleteButtons_spitItOut", "Done Readying Planets"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", please select which planet you would like to ready using _War Song Implants_.",
                buttons);
    }
}
