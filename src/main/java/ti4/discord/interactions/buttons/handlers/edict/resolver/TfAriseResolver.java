package ti4.discord.interactions.buttons.handlers.edict.resolver;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.emoji.UnitEmojis;

public class TfAriseResolver implements EdictResolver {

    @Getter
    String edict = "tf-arise";

    private static List<Button> buttons(Player player) {
        String id = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                id + "riseOfAMessiah",
                Msg.of("agenda.edict.infantry.button"),
                Lang.of(player.getGame()),
                UnitEmojis.infantry));
        buttons.add(Buttons.green(
                id + "fighterConscription",
                Msg.of("agenda.edict.fighter.button"),
                Lang.of(player.getGame()),
                UnitEmojis.fighter));
        return buttons;
    }

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), playerPing(player), buttons(player));
    }
}
