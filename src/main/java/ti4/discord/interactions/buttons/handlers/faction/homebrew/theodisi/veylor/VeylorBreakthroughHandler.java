package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.helpers.Helper;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class VeylorBreakthroughHandler {
    private static final String FILIBUSTER = "veylorbt";
    private static final String USE_FILIBUSTER = "useFilibusteredLegislation";
    private static final String DECLINE_FILIBUSTER = "declineFilibusteredLegislation_";

    public static Button offerFilibusterButton(Player player, Game game) {
        return Buttons.blue(
                player.factionButtonChecker() + USE_FILIBUSTER,
                game.isFowMode() ? "Use Ability" : "Exhaust Filibustered Legislation",
                game.isFowMode() ? null : FactionEmojis.veylor);
    }

    public static Button offerDeclineFilibusterButton(Player player, String winner, boolean includeVeiledNetworking) {
        return Buttons.red(
                player.factionButtonChecker() + DECLINE_FILIBUSTER + winner + "|" + includeVeiledNetworking,
                "Resolve Agenda Normally");
    }

    @ButtonHandler(USE_FILIBUSTER)
    public static void resolveFilibusteredLegislation(ButtonInteractionEvent event, Game game, Player player) {
        if (player == null
                || !VeylorLeadersHandler.isVeylorAgendaPhase(game)
                || !player.hasReadyBreakthrough(FILIBUSTER)) {
            return;
        }

        BreakthroughCommandHelper.exhaustBreakthrough(player, FILIBUSTER);
        game.setStoredValue("veylorBtExtraAgenda", "yes");

        AgendaHelper.resolveWithNoEffect(event, game);

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.veylorBreakthrough.allPlayersMayReady1"), Lang.of(game), game));

        for (Player p : game.getRealPlayers()) {
            List<Button> buttons = Helper.getPlanetRefreshButtons(p, game);
            buttons.add(
                    Buttons.red("deleteButtons_spitItOut", Msg.of("common.game.planetsDone.button"), Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    p.getCorrectChannel(), p.getRepresentation() + ", please choose a planet to ready.", buttons);
        }
    }

    @ButtonHandler(DECLINE_FILIBUSTER)
    public static void declineFilibusteredLegislation(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (player == null
                || !VeylorLeadersHandler.isVeylorAgendaPhase(game)
                || !player.hasReadyBreakthrough(FILIBUSTER)) {
            return;
        }

        String[] parts = buttonID.substring(DECLINE_FILIBUSTER.length()).split("\\|", 2);
        String winner = parts[0];
        if (winner.isBlank()) {
            return;
        }

        boolean includeVeiledNetworking = parts.length == 2 && Boolean.parseBoolean(parts[1]);
        List<Button> resolutions =
                AgendaHelper.getAgendaResolutionButtons(game, winner, false, includeVeiledNetworking);
        MessageHelper.editMessageWithButtons(
                event,
                event.getMessage().getContentRaw()
                        + "\n"
                        + (game.isFowMode()
                                ? "A player declined to use an ability."
                                : player.getRepresentationNoPing() + " declined to use _Filibustered Legislation_."),
                resolutions);
    }
}
