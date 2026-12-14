package ti4.discord.interactions.buttons.handlers.edict.resolver;

import java.util.List;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.commandcounter.CommandCounterButtonHandler;
import ti4.discord.interactions.buttons.handlers.edict.EdictResolveButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.emoji.CardEmojis;

public class TfBlessResolver implements EdictResolver {

    @Getter
    private final String edict = "tf-bless";

    private static List<Button> blessButtons(Game game) {
        return List.of(
                Buttons.green("blessBoonTg", Msg.of("agenda.edict.goods.button"), Lang.of(game)),
                Buttons.gray(
                        "blessBoonAC", Msg.of("agenda.edict.cards.button"), Lang.of(game), CardEmojis.TF_Action_Card),
                Buttons.blue("blessBoonCC", Msg.of("agenda.edict.token.button"), Lang.of(game)));
    }

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        clearResolved(game);

        if (game.isFowMode()) {
            String tyrantMsg = Texts.getBean().render(Msg.of("agenda.edict.all"), Lang.of(game), game);
            String otherMsg = Texts.getBean().render(Msg.of("agenda.edict.one"), Lang.of(game), game);
            for (Player p2 : game.getRealPlayers()) {
                String msg2 = playerPing(p2, p2.equals(player) ? tyrantMsg : otherMsg);
                MessageHelper.sendMessageToChannelWithButtons(p2.getCorrectChannel(), msg2, blessButtons(game));
            }
        } else {
            String addl = Texts.getBean()
                    .render(
                            Msg.of("agenda.edict.boons").with("player", player.getRepresentation()),
                            Lang.of(game),
                            game);
            MessageHelper.sendMessageToChannelWithButtons(
                    game.getMainGameChannel(), gamePing(game, addl), blessButtons(game));
        }
    }

    private static void clearResolved(Game game) {
        for (Player p2 : game.getRealPlayers()) {
            p2.removeStoredValue("blessBoonTg");
            p2.removeStoredValue("blessBoonAC");
            p2.removeStoredValue("blessBoonCC");
        }
    }

    // NOTE: alreadyResolved() only blocks a player once ALL their boons are used (3 for tyrant, 1 for others) —
    // the tyrant can currently reclick the same boon button instead of picking each of the 3 distinct boons.
    // Pre-existing in non-FoW mode; now also reachable in FoW mode since the tyrant's buttons stay alive across picks.
    private static boolean alreadyResolved(Player player) {
        boolean isTyrant = EdictResolveButtonHandler.isEdictResolver(player);
        boolean resolvedTG = player.hasStoredValue("blessBoonTg");
        boolean resolvedAC = player.hasStoredValue("blessBoonAC");
        boolean resolvedCC = player.hasStoredValue("blessBoonCC");
        if (!isTyrant && (resolvedAC || resolvedCC || resolvedTG)) {
            return true;
        } else return isTyrant && resolvedAC && resolvedCC && resolvedTG;
    }

    @ButtonHandler("blessBoonTg")
    private static void blessBoonTg(ButtonInteractionEvent event, Game game, String buttonID, Player player) {
        if (alreadyResolved(player)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("agenda.edict.resolved"), Lang.of(game), game));
            return;
        }
        player.setStoredValue(buttonID, "y");

        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.edict.gained").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game));
        player.setTg(player.getTg() + 3);
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 3);

        afterResolve(event, game, player);
    }

    @ButtonHandler("blessBoonAC")
    private static void blessBoonAC(ButtonInteractionEvent event, Game game, String buttonID, Player player) {
        if (alreadyResolved(player)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("agenda.edict.resolved"), Lang.of(game), game));
            return;
        }
        player.setStoredValue(buttonID, "y");
        ActionCardHelper.drawActionCards(player, 2);
        afterResolve(event, game, player);
    }

    @ButtonHandler("blessBoonCC")
    private static void blessBoonCC(ButtonInteractionEvent event, Game game, String buttonID, Player player) {
        if (alreadyResolved(player)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("agenda.edict.resolved"), Lang.of(game), game));
            return;
        }
        player.setStoredValue(buttonID, "y");
        CommandCounterButtonHandler.gainCCNoDelete(event, player, game);
        afterResolve(event, game, player);
    }

    private static void afterResolve(ButtonInteractionEvent event, Game game, Player player) {
        if (game.isFowMode()) {
            if (alreadyResolved(player)) {
                ButtonHelper.deleteMessage(event);
            }
            return;
        }
        if (game.getRealPlayers().stream().allMatch(TfBlessResolver::alreadyResolved)) {
            clearResolved(game);
            ButtonHelper.deleteMessage(event);
        }
    }
}
