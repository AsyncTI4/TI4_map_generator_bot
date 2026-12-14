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
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

public class TfCensureResolver implements EdictResolver {

    @Getter
    public String edict = "tf-censure";

    private static List<Button> buttons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        String id = player.factionButtonChecker() + "electCensure_";
        for (Player p2 : game.getRealPlayers()) {
            buttons.add(Buttons.green(id + p2.getFaction(), p2.getFogSafeDisplayName(), p2.fogSafeEmoji()));
        }
        return buttons;
    }

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), playerPing(player), buttons(game, player));
    }

    @ButtonHandler("electCensure")
    public static void electCensure(ButtonInteractionEvent event, Game game, String buttonID, Player player) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        game.discardSpecificAgenda("tf-censure");
        game.addLaw("tf-censure", p2.getFaction());
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.edict.censure").with("player", p2.getRepresentation()),
                                Lang.of(game),
                                game));

        ButtonHelper.deleteMessage(event);
    }
}
