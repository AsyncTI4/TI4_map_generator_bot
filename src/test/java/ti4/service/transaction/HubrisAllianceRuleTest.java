package ti4.service.transaction;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

class HubrisAllianceRuleTest extends BaseTi4Test {

    private static Player mahactIn(Game game) {
        Player mahact = game.addPlayer("mahact-user", "mahact");
        mahact.setFaction("mahact");
        mahact.setColor("red");
        mahact.addAbility("hubris");
        return mahact;
    }

    @Test
    void fogRefusesOnlyAllianceNotes() {
        Game game = new Game();
        game.setFowMode(true);
        Player mahact = mahactIn(game);

        assertThat(HubrisAllianceRule.refuses(mahact, "blue_an")).isTrue();
        assertThat(HubrisAllianceRule.refuses(mahact, "blue_sftt")).isFalse();
    }

    // Normal games keep the old behaviour: the button is hidden, delivery is not checked (see the TODO).
    @Test
    void normalGamesDoNotRefuseOnDelivery() {
        Player mahact = mahactIn(new Game());

        assertThat(HubrisAllianceRule.refuses(mahact, "blue_an")).isFalse();
    }

    // Hiding the Alliance button tells the sender who has Hubris, so fog keeps the button and refuses on delivery.
    @Test
    void theAllianceButtonIsHiddenOnlyOutsideFog() {
        Game game = new Game();
        Player mahact = mahactIn(game);

        assertThat(HubrisAllianceRule.hidesFromSender(game, mahact, "blue_an")).isTrue();
        game.setFowMode(true);
        assertThat(HubrisAllianceRule.hidesFromSender(game, mahact, "blue_an")).isFalse();
    }

    @Test
    void theFogRefusalDoesNotNameTheFaction() {
        Game game = new Game();
        game.setFowMode(true);
        Player mahact = mahactIn(game);
        Player sender = game.addPlayer("sender-user", "hacan");
        sender.setFaction("hacan");
        sender.setColor("blue");

        String refusal = HubrisAllianceRule.refusal(sender, mahact);

        assertThat(refusal).doesNotContainIgnoringCase("mahact").doesNotContainIgnoringCase("hubris");
    }
}
