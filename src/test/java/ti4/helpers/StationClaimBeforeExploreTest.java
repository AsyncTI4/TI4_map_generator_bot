package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.unit.AddUnitService;
import ti4.spring.service.gameevent.GameEventService;
import ti4.testUtils.BaseTi4Test;

/**
 * The Watchtower system has a space station but no planets, so the landing step (which claims stations) is skipped and
 * the station has to be claimed when the tactical action is concluded, before the frontier token is explored.
 */
class StationClaimBeforeExploreTest extends BaseTi4Test {

    private static final String POSITION = "306";
    private static final String STATION = "thewatchtower";

    private Game game;
    private Player hacan;
    private Player sol;
    private Tile watchtower;
    private ButtonInteractionEvent event;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("station-claim");
        hacan = addPlayer("hacan", "red");
        sol = addPlayer("sol", "blue");
        watchtower = new Tile("117", POSITION);
        game.setTile(watchtower);
        watchtower.addToken(Mapper.getTokenID(Constants.FRONTIER), Constants.SPACE);
        game.setActivePlayerID(hacan.getUserID());
        game.setActiveSystem(POSITION);
        game.setExploreDeck(new ArrayList<>(List.of("ms1")));
        hacan.addTech("det");
        event = mock(ButtonInteractionEvent.class);
        when(event.getComponentId()).thenReturn("doneWithTacticalAction");
    }

    private Player addPlayer(String faction, String color) {
        Player player = game.addPlayer(faction, faction);
        player.setFaction(game, faction);
        player.setColor(color);
        player.setUnitsOwned(new HashSet<>(Mapper.getFaction(faction).getUnits()));
        return player;
    }

    @Test
    void merchantStationReplenishesUpToTheValueRaisedByTheNewStation() {
        concludeTacticalAction();

        assertThat(hacan.getPlanets()).contains(STATION);
        assertThat(hacan.getCommoditiesTotal()).isEqualTo(7);
        assertThat(hacan.getCommodities()).isEqualTo(7);
    }

    @Test
    void merchantStationCountsAStationTakenFromAnotherPlayer() {
        sol.addPlanet(STATION);

        concludeTacticalAction();

        assertThat(sol.getPlanets()).doesNotContain(STATION);
        assertThat(hacan.getCommodities()).isEqualTo(7);
    }

    private void concludeTacticalAction() {
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<GameEventService> gameEvents = mockStatic(GameEventService.class)) {
            AddUnitService.addUnits(event, watchtower, game, hacan.getColor(), "cruiser");
            hacan.setCommodities(0);
            ButtonHelperTacticalAction.endOfTacticalActionThings(hacan, game, event);
        }
    }
}
