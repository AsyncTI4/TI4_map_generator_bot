package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.strategycard.PlayStrategyCardService;

public class CrisisAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "crisis";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        if (game.isHomebrewSCMode()) return;
        List<Button> scButtons = new ArrayList<>();
        switch (winner) {
            case "1" -> scButtons.add(Buttons.spendAndGainCommandTokens(Lang.of(game)));
            case "2" -> scButtons.add(Buttons.diploReadyTwoPlanets(Lang.of(game)));
            case "3" -> scButtons.add(Buttons.scDrawTwoActionCards(Lang.of(game)));
            case "4" -> {
                scButtons.add(Buttons.CONSTRUCTION_PLACE_1_SPACE_DOCK);
                scButtons.add(Buttons.CONSTRUCTION_PLACE_1_PDS);
            }
            case "5" -> scButtons.add(Buttons.replenishCommodities(Lang.of(game)));
            case "6" -> scButtons.add(Buttons.warfareBuildAtHome(Lang.of(game)));
            case "7" -> {
                scButtons.add(Buttons.getATech(Lang.of(game)));
                if (!game.isFowMode() && Helper.getPlayerFromAbility(game, "propagation") != null) {
                    scButtons.add(Buttons.green(
                            "leadershipGenerateCCButtons",
                            Msg.of("agenda.resolve.crisis.nekroLeadership.button"),
                            Lang.of(game)));
                }
            }
            case "8" -> {
                PlayStrategyCardService.handleSOQueueing(game, false);
                scButtons.add(Buttons.scDrawSecretObjective(Lang.of(game)));
            }
        }
        scButtons.add(Buttons.blue("sc_no_follow_" + winner, Msg.of("scs.follow.notFollowing.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                game.getMainGameChannel(),
                AgendaTexts.withRaw(
                        Msg.of("agenda.resolve.crisis.secondary"),
                        "card",
                        Helper.getSCName(Integer.parseInt(winner), game)),
                Lang.of(game),
                game,
                scButtons);
    }
}
