package ti4.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.discord.JdaService;
import ti4.testUtils.BaseTi4Test;

class GameTableTalkChannelTest extends BaseTi4Test {

    private JDA previousJda;
    private final JDA jda = mock(JDA.class);

    @BeforeEach
    void installJda() {
        previousJda = JdaService.jda;
        JdaService.jda = jda;
        // JDA rejects a missing channel id, which is what sends the game to the lookup by name.
        when(jda.getTextChannelById((String) null)).thenThrow(new IllegalArgumentException());
        when(jda.getTextChannelById("")).thenThrow(new IllegalArgumentException());
    }

    @AfterEach
    void restoreJda() {
        JdaService.jda = previousJda;
    }

    @Test
    void ignoresAnotherGameWhoseNameStartsTheSame() {
        TextChannel otherGame = channel("pbd123-silly-name");
        when(jda.getTextChannels()).thenReturn(List.of(otherGame));

        assertThat(game().getTableTalkChannel()).isNull();
    }

    @Test
    void findsItsOwnTableTalkBesideOtherGames() {
        TextChannel own = channel("pbd12-погоня-за-троном");
        TextChannel actions = channel("pbd12-действия");
        TextChannel otherGame = channel("pbd123-silly-name");
        when(jda.getTextChannels()).thenReturn(List.of(otherGame, actions, own));

        assertThat(game().getTableTalkChannel()).isSameAs(own);
    }

    private static Game game() {
        Game game = new Game();
        game.setName("pbd12");
        return game;
    }

    private static TextChannel channel(String name) {
        TextChannel channel = mock(TextChannel.class);
        when(channel.getName()).thenReturn(name);
        when(channel.getId()).thenReturn(name);
        return channel;
    }
}
