package ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.RemoveCommandCounterService;

@UtilityClass
public class ValdyrjurBreakthroughHandler {

    private static final String ID = "valdyrjurbt";
    private static final String USE = "useSejdFateWeaving";

    public static void offerSejdFateWeaving(ButtonInteractionEvent event, Game game, Player player) {
        Tile activeSystem = game.getTileByPosition(game.getActiveSystem());
        if (!player.hasReadyBreakthrough(ID)
                || activeSystem == null
                || !CommandCounterHelper.hasCC(player, activeSystem)) {
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + ", you may exhaust _Sejd Fate Weaving_.",
                List.of(Buttons.green(player.factionButtonChecker() + USE, "Use Sejd Fate Weaving")));
    }

    @ButtonHandler(USE)
    public static void useSejdFateWeaving(ButtonInteractionEvent event, Game game, Player player) {
        Tile activeSystem = game.getTileByPosition(game.getActiveSystem());
        if (!player.hasReadyBreakthrough(ID)
                || activeSystem == null
                || !CommandCounterHelper.hasCC(player, activeSystem)) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        BreakthroughCommandHelper.exhaustBreakthrough(player, ID);
        RemoveCommandCounterService.fromTile(player.getColor(), activeSystem, game);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.valdyrjurBreakthrough.removedTheirCommandTokenFromWith")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("system", activeSystem.getRepresentationForButtons(game, player))
                        .build(game));
        ButtonHelper.deleteTheOneButton(event);
    }
}
