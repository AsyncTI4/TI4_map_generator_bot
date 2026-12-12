package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.message.MessageHelper;
import ti4.service.leader.PlayHeroService;
import ti4.testUtils.BaseTi4Test;

class TyrisLeaderHandlerTest extends BaseTi4Test {
    private Game game;
    private Player player;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        player = game.addPlayer("tyrisUser", "Tyris Player");
        player.setFaction(game, "tyris");
        player.setColor("red");
        player.setInRoundTurnCount(1);
        game.setActivePlayerID(player.getUserID());
    }

    @Test
    void existingButtonPlaysUnlockedHeroAndDismissesPrompt() throws ReflectiveOperationException {
        var handler =
                TyrisLeaderHandler.class.getMethod("playHero", Game.class, Player.class, ButtonInteractionEvent.class);
        assertThat(handler.getAnnotation(ButtonHandler.class).value()).isEqualTo("leader_tyrishero");
        player.addLeader("tyrishero");
        var hero = player.unsafeGetLeader("tyrishero");
        hero.setLocked(false);
        var event = mock(ButtonInteractionEvent.class);
        try (var heroes = mockStatic(PlayHeroService.class);
                var buttons = mockStatic(ButtonHelper.class)) {
            TyrisLeaderHandler.playHero(game, player, event);
            heroes.verify(() -> PlayHeroService.playHero(event, game, player, hero));
            buttons.verify(() -> ButtonHelper.deleteMessage(event));
        }
    }

    @Test
    void stalePromptCannotPlayAPurgedHeroOrInterruptAnotherTurn() {
        var event = mock(ButtonInteractionEvent.class);
        try (var heroes = mockStatic(PlayHeroService.class);
                var messages = mockStatic(MessageHelper.class)) {
            player.removeLeader("tyrishero");
            TyrisLeaderHandler.playHero(game, player, event);
            player.addLeader("tyrishero");
            player.unsafeGetLeader("tyrishero").setLocked(false);
            game.setActivePlayerID("other");
            TyrisLeaderHandler.playHero(game, player, event);
            heroes.verifyNoInteractions();
        }
    }

    @Test
    void unlimitedActionsExpireOnTheNextTurnEvenInTheSameRound() {
        assertThat(TyrisLeaderHandler.isHeroActiveThisTurn(game, player)).isFalse();
        TyrisLeaderHandler.activateHero(game, player);
        assertThat(TyrisLeaderHandler.isHeroActiveThisTurn(game, player)).isTrue();
        player.setInRoundTurnCount(2);
        assertThat(TyrisLeaderHandler.isHeroActiveThisTurn(game, player)).isFalse();
        game.setRound(game.getRound() + 1);
        player.setInRoundTurnCount(1);
        assertThat(TyrisLeaderHandler.isHeroActiveThisTurn(game, player)).isFalse();
    }
}
