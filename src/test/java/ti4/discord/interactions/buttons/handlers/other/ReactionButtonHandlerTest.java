package ti4.discord.interactions.buttons.handlers.other;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.service.game.StartPhaseService;
import ti4.testUtils.BaseTi4Test;

class ReactionButtonHandlerTest extends BaseTi4Test {

    @Test
    void readyForStrategyPhaseBeforeCustodians() {
        Game game = game();

        // Before this change the handler built " is " + button label in lower case + ".".
        assertThat(ReactionButtonHandler.readyForNextPhaseText(game, game.getPlayer("u1")))
                .isEqualTo("is ready for strategy phase.");
        assertThat(buttonLabel(game)).isEqualTo("Ready For Strategy Phase");
    }

    @Test
    void readyForAgendaPhaseOnceAgendaPhaseIsNext() {
        Game game = game();
        game.setOmegaPhaseMode(true);

        assertThat(ReactionButtonHandler.readyForNextPhaseText(game, game.getPlayer("u1")))
                .isEqualTo("is ready for agenda phase.");
        assertThat(buttonLabel(game)).isEqualTo("Ready For Agenda Phase");
    }

    @Test
    void readyForBenedictionPhaseInTwilightsFall() {
        Game game = game();
        game.setOmegaPhaseMode(true);
        game.setTwilightsFallMode(true);

        assertThat(ReactionButtonHandler.readyForNextPhaseText(game, game.getPlayer("u1")))
                .isEqualTo("is ready for benediction phase.");
        assertThat(buttonLabel(game)).isEqualTo("Ready For Benediction Phase");
    }

    private static String buttonLabel(Game game) {
        return Texts.getBean()
                .render(
                        Msg.of("status.end.readyFor.button").with("phase", StartPhaseService.statusEndNextPhase(game)),
                        SupportedLanguage.EN,
                        game);
    }

    private static Game game() {
        Game game = new Game();
        game.setName("pbd1");
        Player player = game.addPlayer("u1", "one");
        player.setFaction(game, "sol");
        return game;
    }
}
