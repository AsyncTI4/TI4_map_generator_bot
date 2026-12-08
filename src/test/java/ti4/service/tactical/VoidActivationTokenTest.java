package ti4.service.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.fow.FOWPlusService;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.testUtils.BaseTi4Test;

class VoidActivationTokenTest extends BaseTi4Test {

    @Test
    void activatingTheVoidSpendsATacticTokenWithoutPlacingIt() {
        // Blind activation of a position with no tile used to pass a null tile into addCC and crash.
        Game game = new Game();
        game.setName("voidtest");
        game.setFowOption(FOWOption.BLIND_ACTIVATION, true);
        Player player = game.addPlayer("u1", "u1");
        player.setFaction("arborec");
        player.setTacticalCC(3);

        boolean spent =
                TacticalActionService.spendAndPlaceTokenIfNecessary(null, game, player, FOWPlusService.voidTile("999"));

        assertThat(spent).isTrue();
        assertThat(player.getTacticalCC()).isEqualTo(2);
        assertThat(game.getTileByPosition("999")).isNull();
    }
}
