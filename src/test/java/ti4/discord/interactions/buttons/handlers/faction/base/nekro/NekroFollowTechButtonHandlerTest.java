package ti4.discord.interactions.buttons.handlers.faction.base.nekro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static ti4.testUtils.SentMessages.everythingOn;

import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.SentMessages;

class NekroFollowTechButtonHandlerTest extends BaseTi4Test {

    private final ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);

    private Button aelloDiscountButton(boolean fog) {
        when(event.getComponentId()).thenReturn("test");
        Game game = new Game();
        game.newGameSetup();
        game.setName("nekro-follow-tech-test");
        game.setFowMode(fog);
        Player nekro = addPlayer(game, "nekro", "red");
        Player deepwrought = addPlayer(game, "deepwrought", "blue");
        deepwrought.addLeader("deepwroughtcommander");
        deepwrought.unsafeGetLeader("deepwroughtcommander").setLocked(false);
        try (SentMessages sent = new SentMessages()) {
            NekroFollowTechButtonHandler.nekroTechExhaust(event, nekro, game);
            return sent.buttonWithIdContaining("useDwsDiscount_");
        }
    }

    private static Player addPlayer(Game game, String faction, String color) {
        Player player = game.addPlayer(faction + "Id", faction + "User");
        player.setFaction(game, faction);
        player.setColor(color);
        return player;
    }

    @Test
    void anUnseenDiscountOwnerStaysAnonymousInFog() {
        Button button = aelloDiscountButton(true);

        assertThat(button.getLabel()).isEqualTo("Use Somebody's Aello Discount");
        assertThat(button.getEmoji()).isNull();
        assertThat(everythingOn(button)).doesNotContainIgnoringCase("deepwrought");
    }

    @Test
    void theDiscountOwnerIsNamedOutsideFog() {
        Button button = aelloDiscountButton(false);

        assertThat(button.getCustomId()).isEqualTo("useDwsDiscount_deepwrought");
        assertThat(button.getEmoji()).isNotNull();
    }
}
