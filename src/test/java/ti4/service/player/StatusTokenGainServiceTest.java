package ti4.service.player;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.buttons.handlers.commandcounter.CommandCounterButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.player.StatusTokenGainService.AllowedGain;
import ti4.service.player.StatusTokenGainService.State;
import ti4.testUtils.BaseTi4Test;

class StatusTokenGainServiceTest extends BaseTi4Test {

    private Game game;
    private Player player;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("statustokens");
        player = seat("p1", "hacan", "yellow");
        game.setPhaseOfGame("statusHomework");
        StatusTokenGainService.startStatusHomework(game);
    }

    @Test
    void standardGainIsExactlyTwo() {
        open();
        assertRange(2, 2);
    }

    @Test
    void versatileAndHyperMetabolismEachAddOne() {
        player.getAbilities().add("versatile");
        player.addTech("hm");
        open();

        assertRange(4, 4);
        assertThat(allowed().reasons()).contains("Versatile", "Hyper Metabolism");
    }

    @Test
    void heldCyberneticEnhancementsIsOptional() {
        player.setPromissoryNote("ce");
        open();
        assertRange(2, 3);
    }

    @Test
    void cyberneticEnhancementsPlayedByHandStillCountsAfterItLeavesTheHand() {
        player.setPromissoryNote("ce");
        open();
        player.removePromissoryNote("ce");
        StatusTokenGainService.recordPromissoryNotePlayed(game, player, "ce");
        assertRange(3, 3);
    }

    @Test
    void malevolencyCostsOne() {
        player.setPromissoryNote("malevolency");
        open();
        assertRange(1, 1);
    }

    @Test
    void reinforcementsCapTheGain() {
        setTokens(5, 5, 5);
        open();
        assertRange(1, 1);

        // Tokens already taken this step came out of the same reinforcements, so the cap must not shrink.
        player.setTacticalCC(6);
        assertRange(1, 1);
    }

    @Test
    void reinforcementsDoNotCapWhenTheLimitIsOff() {
        game.setCcNPlasticLimit(false);
        setTokens(6, 6, 6);
        open();
        assertRange(2, 2);
    }

    @Test
    void doneIsRefusedUntilTheTotalIsRight() {
        open();
        ButtonInteractionEvent event = redistributionEvent();

        assertThat(StatusTokenGainService.refusesToFinish(event, game, player)).isTrue();
        player.setTacticalCC(4);
        assertThat(StatusTokenGainService.refusesToFinish(event, game, player)).isTrue();
        player.setStrategicCC(3);
        assertThat(StatusTokenGainService.refusesToFinish(event, game, player)).isFalse();
    }

    @Test
    void tokensCanBeGainedPastTheLimitBeforeMovingOthersOut() {
        open();
        ButtonInteractionEvent event = redistributionEvent();
        CommandCounterButtonHandler.increaseTacticCC(event, player, game);
        CommandCounterButtonHandler.increaseTacticCC(event, player, game);
        CommandCounterButtonHandler.increaseStrategyCC(event, player, game);

        assertThat(player.getTacticalCC()).isEqualTo(5);
        assertThat(player.getStrategicCC()).isEqualTo(3);
        verify(event.getHook(), never()).setEphemeral(true);
        // Three gained and none moved out yet, so only the done button objects.
        assertThat(StatusTokenGainService.refusesToFinish(event, game, player)).isTrue();

        CommandCounterButtonHandler.decreaseFleetCC(event, player, game);
        assertThat(StatusTokenGainService.refusesToFinish(event, game, player)).isFalse();
    }

    @Test
    void reopeningDoesNotGrantAnotherGain() {
        open();
        player.setTacticalCC(5);
        open();
        ButtonInteractionEvent event = redistributionEvent();
        assertThat(StatusTokenGainService.refusesToFinish(event, game, player)).isFalse();

        StatusTokenGainService.finish(event, game, player);
        open();
        assertRange(0, 0);
        assertThat(StatusTokenGainService.refusesToFinish(event, game, player)).isFalse();
        player.setTacticalCC(6);
        assertThat(StatusTokenGainService.refusesToFinish(event, game, player)).isTrue();
    }

    @Test
    void readyIsRefusedUntilTheGainIsFinished() {
        ButtonInteractionEvent event = redistributionEvent();
        assertThat(StatusTokenGainService.refusesReadyForNextPhase(event, game, player))
                .isTrue();
        verify(event.getHook().setEphemeral(true)).sendMessage(anyString());

        open();
        player.setTacticalCC(5);
        StatusTokenGainService.finish(event, game, player);
        assertThat(StatusTokenGainService.refusesReadyForNextPhase(event, game, player))
                .isFalse();
    }

    @Test
    void settingTokensByCommandLiftsTheLimits() {
        open();
        StatusTokenGainService.recordTokensSetByCommand(game, player);
        ButtonInteractionEvent event = redistributionEvent();

        assertThat(StatusTokenGainService.refusesToFinish(event, game, player)).isFalse();
        assertThat(StatusTokenGainService.refusesReadyForNextPhase(event, game, player))
                .isFalse();
        verify(event.getHook(), never()).setEphemeral(true);
    }

    @Test
    void redistributingInTheActionPhaseIsNotLimited() {
        game.setPhaseOfGame("action");
        open();
        assertThat(StatusTokenGainService.storedState(game, player)).isEqualTo(State.NONE);
        player.setTacticalCC(9);
        assertThat(StatusTokenGainService.refusesToFinish(redistributionEvent(), game, player))
                .isFalse();
    }

    private void open() {
        StatusTokenGainService.openRedistribution(game, player);
    }

    private AllowedGain allowed() {
        return StatusTokenGainService.allowedGain(game, player);
    }

    private void assertRange(int min, int max) {
        assertThat(allowed().min()).isEqualTo(min);
        assertThat(allowed().max()).isEqualTo(max);
    }

    private void setTokens(int tactic, int fleet, int strategy) {
        player.setTacticalCC(tactic);
        player.setFleetCC(fleet);
        player.setStrategicCC(strategy);
    }

    private Player seat(String id, String faction, String color) {
        Player seat = game.addPlayer(id, id);
        seat.setFaction(faction);
        seat.setColor(color);
        seat.setTacticalCC(3);
        seat.setFleetCC(3);
        seat.setStrategicCC(2);
        return seat;
    }

    private static ButtonInteractionEvent redistributionEvent() {
        return mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
    }
}
