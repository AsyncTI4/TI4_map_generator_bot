package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;
import ti4.testUtils.BaseTi4Test;

class IxthianGiftAcd2ButtonHandlerTest extends BaseTi4Test {

    private static final String PLANET = "quann";

    private Game game;
    private Player actor;
    private Player owner;
    private Tile tile;
    private Planet planet;
    private ButtonInteractionEvent event;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("ixthian-gift");
        actor = addPlayer("actor", "sol", "blue");
        owner = addPlayer("owner", "hacan", "red");
        tile = new Tile("25", "101");
        game.setTile(tile);
        game.setActivePlayerID("actor");
        planet = game.getUnitHolderFromPlanet(PLANET);
        event = mock(ButtonInteractionEvent.class);
        when(event.getComponentId()).thenReturn("ixthianGiftPlanet_hacan_" + PLANET);
    }

    private Player addPlayer(String id, String faction, String color) {
        game.addPlayer(id, id);
        Player player = game.getPlayer(id);
        player.setFaction(faction);
        player.setColor(color);
        player.getUnitsOwned().addAll(List.of("infantry", "mech", "pds", "spacedock"));
        return player;
    }

    @Test
    void offersTheOwnerStructureRemovalWhenThePlanetHasOnlyAPds() {
        assertThat(giftButtonIds("1 pds " + PLANET)).contains(removalButtonId());
    }

    @Test
    void doesNotOfferStructureRemovalWhileGroundForcesDefendThePlanet() {
        assertThat(giftButtonIds("1 pds " + PLANET + ", 1 infantry " + PLANET)).doesNotContain(removalButtonId());
    }

    @Test
    void doesNotOfferStructureRemovalOnAnEmptyPlanet() {
        assertThat(giftButtonIds("")).doesNotContain(removalButtonId());
        assertThat(actor.getPlanets()).contains(PLANET);
    }

    private String removalButtonId() {
        return owner.factionButtonChecker() + "removeAllStructures_" + PLANET;
    }

    private List<String> giftButtonIds(String defendingUnits) {
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<ButtonHelper> buttons = mockStatic(ButtonHelper.class, invocation -> {
                    if ("deleteMessage".equals(invocation.getMethod().getName())) return null;
                    return invocation.callRealMethod();
                })) {
            owner.addPlanet(PLANET);
            if (!defendingUnits.isEmpty()) {
                AddUnitService.addUnits(event, tile, game, owner.getColor(), defendingUnits);
            }

            IxthianGiftAcd2ButtonHandler.resolveIxthianGiftPlanet(
                    actor, game, event, "ixthianGiftPlanet_hacan_" + PLANET);

            assertThat(planet.getUnitCount(UnitType.Infantry, actor.getColor())).isOne();
            ArgumentCaptor<List<Button>> offered = ArgumentCaptor.captor();
            messages.verify(
                    () -> MessageHelper.sendMessageToChannelWithButtons(any(), anyString(), offered.capture()),
                    atLeast(0));
            return offered.getAllValues().stream()
                    .flatMap(List::stream)
                    .map(Button::getCustomId)
                    .toList();
        }
    }
}
