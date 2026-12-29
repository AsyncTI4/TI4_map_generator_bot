package ti4.service.combat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.contest.replay.core.CombatContestSettings;
import ti4.contest.replay.service.CombatReplayService;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.spring.context.SpringContext;
import ti4.testUtils.BaseTi4Test;

// Saar's Floating Factory sits in the space area without being a ship. In a system it shares with a neutral destroyer,
// the attacker once got Saar as the opponent: Saar had nothing to lose, the destroyer never fought, and the turn hung.
class SpaceCombatOpponentTest extends BaseTi4Test {

    private Game game;
    private Tile tile;
    private Player attacker;
    private Player saar;
    private Player neutral;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("combat");
        attacker = seat("argent", "blue");
        saar = seat("saar", "yellow");
        neutral = game.setupNeutralPlayer("black");
        tile = new Tile("35", "101");
        game.setTile(tile);
        game.setActivePlayerID(attacker.getUserID());
        put(attacker, UnitType.Cruiser);
        put(saar, UnitType.Spacedock);
    }

    private Player seat(String faction, String color) {
        Player player = game.addPlayer(faction + "-user", faction + "-user");
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }

    private void put(Player player, UnitType type) {
        tile.getSpaceUnitHolder().addUnit(Units.getUnitKey(type, player.getColorID()), 1);
    }

    // The replay service is told who fights before the bot turns to Discord; stopping there keeps Discord out of it.
    private String opponent() {
        Player[] fighting = new Player[1];
        CombatReplayService replays = mock(CombatReplayService.class);
        doAnswer(call -> {
                    fighting[0] = call.getArgument(2);
                    throw new OpponentChosen();
                })
                .when(replays)
                .onSpaceCombatStarted(any(), any(), any(), any());
        try (MockedStatic<CombatContestSettings> settings = mockStatic(CombatContestSettings.class);
                MockedStatic<SpringContext> spring = mockStatic(SpringContext.class)) {
            settings.when(CombatContestSettings::isEnabledStatic).thenReturn(true);
            spring.when(() -> SpringContext.getBean(CombatReplayService.class)).thenReturn(replays);
            assertThatThrownBy(() -> StartCombatService.combatCheck(game, null, tile))
                    .isInstanceOf(OpponentChosen.class);
        }
        return fighting[0].getFaction();
    }

    private static final class OpponentChosen extends RuntimeException {}

    @Test
    void fightsTheShipsInsteadOfALoneFloatingFactory() {
        put(neutral, UnitType.Destroyer);

        assertThat(opponent()).isEqualTo(neutral.getFaction());
    }

    // The combat opened against the right player, but the dice looked for an opponent again and sent the hits to Saar.
    @Test
    void sendsHitsToTheShipsInsteadOfALoneFloatingFactory() {
        put(neutral, UnitType.Destroyer);

        assertThat(rolledAgainst()).isEqualTo(neutral);
    }

    @Test
    void sendsHitsToALoneFloatingFactoryWhenNothingElseIsThere() {
        assertThat(rolledAgainst()).isEqualTo(saar);
    }

    private Player rolledAgainst() {
        return CombatRollService.getOpponent(attacker, List.of(tile.getSpaceUnitHolder()), game);
    }

    @Test
    void stillOpensACombatAgainstALoneFloatingFactory() {
        assertThat(opponent()).isEqualTo("saar");
    }
}
