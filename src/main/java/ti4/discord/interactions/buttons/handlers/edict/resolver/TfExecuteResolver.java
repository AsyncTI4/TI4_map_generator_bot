package ti4.discord.interactions.buttons.handlers.edict.resolver;

import java.util.List;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

public class TfExecuteResolver implements EdictResolver {

    @Getter
    public String edict = "tf-execute";

    private static List<Button> buttons(Player player) {
        String id = player.factionButtonChecker() + "resolvePlagueStep";
        return List.of(
                Buttons.green(id + "11", Msg.of("agenda.edict.execute.button"), Lang.of(player.getGame())),
                Buttons.green(id + "12", Msg.of("agenda.edict.execute.button"), Lang.of(player.getGame())),
                Buttons.green(id + "13", Msg.of("agenda.edict.execute.button"), Lang.of(player.getGame())));
    }

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), playerPing(player), buttons(player));
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(), Texts.getBean().render(Msg.of("agenda.edict.unique"), Lang.of(game), game));
    }
}
