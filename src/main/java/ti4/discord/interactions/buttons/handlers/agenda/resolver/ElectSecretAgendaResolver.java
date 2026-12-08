package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumBreakthroughHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.service.info.SecretObjectiveInfoService;

public class ElectSecretAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "secret";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        Player player2 = game.getPlayerFromColorOrFaction(winner);
        if (player2 == null) return;
        game.drawSecretObjective(player2.getUserID());
        boolean second = player2.hasAbility("plausible_deniability");
        if (second) {
            game.drawSecretObjective(player2.getUserID());
        }
        Msg message = AgendaTexts.withPlayer(
                        Msg.of("agenda.resolve.electSecret.drew"), player2, PlayerForm.REPRESENTATION_NO_PING)
                .with("fow", game.isFowMode() ? "yes" : "no")
                .with("second", second ? "yes" : "no");
        if (player2.hasAbility("multitasking")) {
            LunariumAbilityHandler.offerFactionSheetCCButtons(game, player2);
        }
        if (player2.hasUnlockedBreakthrough("lunariumbt")) {
            LunariumBreakthroughHandler.offerDarkSideExploitationButtons(game, player2);
        }
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player2, event);
        AgendaTexts.toGame(game, message);
    }
}
