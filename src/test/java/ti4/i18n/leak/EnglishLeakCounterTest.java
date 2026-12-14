package ti4.i18n.leak;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.message.MessageHelper;
import ti4.service.game.GameNameService;
import ti4.testUtils.BaseTi4Test;

class EnglishLeakCounterTest extends BaseTi4Test {

    private static final String ENGLISH = "Please choose which planet you wish to exhaust.";
    private static final String RUSSIAN = "Выберите планету.";

    private final TextChannel channel = mock(TextChannel.class);
    private final ManagedGame game = mock(ManagedGame.class);
    private MockedStatic<GameNameService> names;
    private MockedStatic<GameManager> games;

    @BeforeEach
    void setUp() {
        EnglishLeakCounter.drainReport();
        when(channel.getName()).thenReturn("pbd1-actions");
        when(game.getLanguageTag()).thenReturn("ru");
        when(game.getPlayerIds()).thenReturn(List.of("123456789012345678"));
        names = mockStatic(GameNameService.class);
        games = mockStatic(GameManager.class);
        names.when(() -> GameNameService.getGameNameFromChannel(any(Channel.class)))
                .thenReturn("pbd1");
        games.when(() -> GameManager.getManagedGame(anyString())).thenReturn(game);
    }

    @AfterEach
    void tearDown() {
        names.close();
        games.close();
        EnglishLeakCounter.drainReport();
    }

    @Test
    void reportsTheShareAndTheOriginButNeverTheText() {
        for (int i = 0; i < 2; i++) sendEnglish();
        EnglishLeakCounter.check(channel, RUSSIAN, null);
        EnglishLeakCounter.check(channel, RUSSIAN, List.of(Button.success("id", "Done Exhausting Planets")));

        assertThat(EnglishLeakCounter.drainReport())
                .hasValueSatisfying(report -> assertThat(report)
                        .contains("3 of 4 messages (75%)", "sent it: 2.")
                        .containsPattern("- 2× `EnglishLeakCounterTest\\.sendEnglish:\\d+`\n- 1×")
                        .doesNotContain("planet", "Exhausting"));
        assertThat(EnglishLeakCounter.drainReport()).isEmpty();
    }

    @Test
    void messagesSentThroughMessageHelperAreCreditedToTheCaller() {
        when(channel.canTalk()).thenReturn(false);
        when(channel.getAsMention()).thenReturn("#pbd1-actions");
        MessageHelper.sendMessageToChannel(channel, ENGLISH);

        assertThat(EnglishLeakCounter.drainReport())
                .hasValueSatisfying(report -> assertThat(report)
                        .contains("EnglishLeakCounterTest.messagesSentThroughMessageHelperAreCreditedToTheCaller:"));
    }

    @Test
    void englishGamesAreNotCounted() {
        when(game.getLanguageTag()).thenReturn("en");
        sendEnglish();
        assertThat(EnglishLeakCounter.drainReport()).isEmpty();
    }

    @Test
    void channelsOutsideGamesAreNotCounted() {
        names.when(() -> GameNameService.getGameNameFromChannel(any(Channel.class)))
                .thenReturn(null);
        sendEnglish();
        EnglishLeakCounter.check(null, ENGLISH, null);
        assertThat(EnglishLeakCounter.drainReport()).isEmpty();
    }

    private void sendEnglish() {
        EnglishLeakCounter.check(channel, ENGLISH, null);
    }
}
