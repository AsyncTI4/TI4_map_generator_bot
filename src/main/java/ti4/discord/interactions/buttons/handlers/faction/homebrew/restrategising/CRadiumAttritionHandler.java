package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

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
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class CRadiumAttritionHandler {
    public static void offer(Game game, Player player, Player previousOwner, String planet) {
        if (!player.hasTech("resnaar")) return;
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.blue(
                player.factionButtonChecker() + "cRadiumBottomAgenda",
                "Put Top Agenda on Bottom",
                FactionEmojis.Naalu));
        if (player.hasTechReady("resnaar")) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "exhaustTech_resnaar_" + previousOwner.getColor(),
                    "Take a Promissory Note",
                    FactionEmojis.Naalu));
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", you gained control of " + Helper.getPlanetRepresentation(planet, game)
                        + ". You may use _C-Radium Attrition_ to place the top agenda on the bottom or exhaust it to force the previous controller to give you a promissory note.",
                buttons);
    }

    @ButtonHandler("cRadiumBottomAgenda")
    public static void bottomAgenda(ButtonInteractionEvent event, Game game, Player player) {
        if (!player.hasTech("resnaar")) return;
        String agenda = game.getAgendas().stream()
                .filter(id -> !game.getSentAgendas().containsKey(id))
                .findFirst()
                .orElse(null);
        if (agenda == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "There are no agendas in the deck to place on the bottom.");
            return;
        }
        game.putAgendaBottom(agenda);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " placed the top agenda on the bottom of the deck using _C-Radium Attrition_.");
        ButtonHelper.deleteMessage(event);
    }

    public static void resolveForcedNote(
            GenericInteractionCreateEvent event, Game game, Player player, String targetColor) {
        Player target = game.getPlayerFromColorOrFaction(targetColor);
        if (target == null || target == player) return;
        List<Button> buttons = ButtonHelper.getForcedPNSendButtons(game, player, target);
        if (!buttons.isEmpty() && !target.isNpc()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    target.getCardsInfoThread(),
                    target.getRepresentation()
                            + ", " + FoWHelper.actorOrAnon(game, player, "another player")
                            + " used _C-Radium Attrition_. Choose a promissory note from your hand to give them.",
                    buttons);
        } else if (buttons.isEmpty() && !target.isNpc()) {
            MessageHelper.sendMessageToChannel(
                    target.getCorrectChannel(),
                    target.getRepresentation()
                            + ", there are no eligible promissory notes to give for _C-Radium Attrition_.");
        }
        if (event instanceof ButtonInteractionEvent buttonEvent) ButtonHelper.deleteMessage(buttonEvent);
    }
}
