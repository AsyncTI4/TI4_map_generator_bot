package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;
import ti4.testUtils.BaseTi4Test;

class LiberationAcd2ButtonHandlerTest extends BaseTi4Test {
    private static final String PLANET = "wellon";

    private Game game;
    private Player player;
    private ButtonInteractionEvent event;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("acd2-liberation");
        game.addPlayer("actor", "Actor");
        player = game.getPlayer("actor");
        player.setFaction("sol");
        player.setColor("blue");
        game.setTile(new Tile("19", "101"));
        player.addPlanet(PLANET);
        player.exhaustPlanet(PLANET);
        event = mock(ButtonInteractionEvent.class);
    }

    @Test
    void placesInfantryAndOffersReadyOrExploreWithoutReadyingYet() {
        List<Button> offered = resolveStep2(List.of(Buttons.gray("explore", "Explore")));

        assertThat(offered).hasSize(2);
        assertThat(offered.getFirst().getCustomId()).endsWith("liberationReady_" + PLANET);
        assertThat(offered.getLast().getCustomId()).isEqualTo("explore");
        assertThat(player.getExhaustedPlanets()).contains(PLANET);
    }

    @Test
    void readiesThePlanetWhenItCannotBeExplored() {
        List<Button> offered = resolveStep2(List.of());

        assertThat(offered).isEmpty();
        assertThat(player.getExhaustedPlanets()).doesNotContain(PLANET);
    }

    @Test
    void readyButtonReadiesThePlanet() {
        try (var messages = mockStatic(MessageHelper.class);
                var buttonHelper = mockStatic(ButtonHelper.class)) {
            LiberationAcd2ButtonHandler.resolveLiberationReady(player, game, event, "liberationReady_" + PLANET);
            buttonHelper.verify(() -> ButtonHelper.deleteMessage(event));
        }
        assertThat(player.getExhaustedPlanets()).doesNotContain(PLANET);
    }

    @SuppressWarnings("unchecked")
    private List<Button> resolveStep2(List<Button> exploreButtons) {
        try (var messages = mockStatic(MessageHelper.class);
                var buttonHelper = mockStatic(ButtonHelper.class);
                var addUnits = mockStatic(AddUnitService.class)) {
            buttonHelper
                    .when(() -> ButtonHelper.getPlanetExplorationButtons(eq(game), any(), eq(player)))
                    .thenReturn(exploreButtons);
            LiberationAcd2ButtonHandler.resolveLiberationStep2(player, game, event, "resolveLiberationStep2_" + PLANET);
            addUnits.verify(() ->
                    AddUnitService.addUnits(eq(event), any(Tile.class), eq(game), eq("blue"), eq("2 inf " + PLANET)));

            if (exploreButtons.isEmpty()) {
                messages.verify(
                        () -> MessageHelper.sendMessageToCorrectChannelWithButtons(
                                eq(player), any(Msg.class), any(List.class)),
                        never());
                return List.of();
            }
            ArgumentCaptor<List<Button>> captor = ArgumentCaptor.forClass(List.class);
            messages.verify(() ->
                    MessageHelper.sendMessageToCorrectChannelWithButtons(eq(player), any(Msg.class), captor.capture()));
            return captor.getValue();
        }
    }
}
