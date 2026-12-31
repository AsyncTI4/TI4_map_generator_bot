package ti4.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ti4.game.persistence.ManagedGame;
import ti4.game.persistence.ManagedPlayer;

class SusSlashCommandSinglePlayerTest {

    // During a draft nobody has a faction yet, so nobody counts as a real player, but the table must still be told.
    @ParameterizedTest
    @CsvSource({"0, 6, false", "0, 1, true", "1, 1, true", "1, 6, true", "2, 6, false", "6, 6, false"})
    void countsEveryoneOnlyUntilSomeoneIsSetUp(int realPlayers, int players, boolean singlePlayer) {
        Set<ManagedPlayer> everyone = IntStream.range(0, players)
                .mapToObj(i -> mock(ManagedPlayer.class))
                .collect(Collectors.toSet());
        List<ManagedPlayer> real = everyone.stream().limit(realPlayers).toList();
        ManagedGame game = mock(ManagedGame.class);
        when(game.getPlayers()).thenReturn(everyone);
        when(game.getRealPlayers()).thenReturn(real);

        assertThat(SusSlashCommandService.isSinglePlayerGame(game)).isEqualTo(singlePlayer);
    }
}
