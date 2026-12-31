package ti4.i18n.leak;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.cron.EnglishLeakReportCron;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.logging.BotLogger;
import ti4.message.EmbedMessages;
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
        games.when(GameManager::isGameListLoaded).thenReturn(true);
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

    @Test
    void onlyPeriodsWithEnglishLeaksAreLogged() {
        try (MockedStatic<BotLogger> logger = mockStatic(BotLogger.class)) {
            EnglishLeakCounter.check(channel, RUSSIAN, null);
            EnglishLeakCounter.check(channel, RUSSIAN, null);
            EnglishLeakReportCron.reportEnglishLeaks();
            logger.verifyNoInteractions();

            sendEnglish();
            EnglishLeakReportCron.reportEnglishLeaks();
            EnglishLeakReportCron.reportEnglishLeaks();

            logger.verify(() -> BotLogger.error(contains("1 of 1 messages")));
            logger.verifyNoMoreInteractions();
        }
    }

    // A standby bot has no game list yet, and looking a game up would block until it takes over.
    @Test
    void nothingIsLookedUpBeforeTheGameListIsLoaded() {
        games.when(GameManager::isGameListLoaded).thenReturn(false);
        sendEnglish();

        names.verifyNoInteractions();
        games.verify(() -> GameManager.getManagedGame(anyString()), never());
        assertThat(EnglishLeakCounter.drainReport()).isEmpty();
    }

    // Logging a stack trace posts through MessageHelper, which would run the failing check again.
    @Test
    void aFailedLookupIsLoggedWithoutAStackTrace() {
        names.when(() -> GameNameService.getGameNameFromChannel(any(Channel.class)))
                .thenThrow(new IllegalStateException("broken"));
        try (MockedStatic<BotLogger> logger = mockStatic(BotLogger.class)) {
            sendEnglish();

            logger.verify(() -> BotLogger.error(contains("broken")));
            logger.verifyNoMoreInteractions();
        }
    }

    @Test
    void englishAnywhereInAnEmbedIsCounted() {
        for (MessageEmbed embed : List.of(
                russianEmbed().setTitle(ENGLISH).build(),
                russianEmbed().setDescription(ENGLISH).build(),
                russianEmbed().addField("", ENGLISH, false).build(),
                russianEmbed().addField(ENGLISH, RUSSIAN, false).build(),
                russianEmbed().setAuthor(ENGLISH).build(),
                russianEmbed().setFooter("NOTE: NOT ACTUALLY A RELIC").build())) {
            EnglishLeakCounter.checkEmbeds(channel, List.of(russianEmbed().build(), embed));
        }
        EnglishLeakCounter.checkEmbeds(channel, List.of(russianEmbed().build()));

        assertThat(EnglishLeakCounter.drainReport())
                .hasValueSatisfying(report -> assertThat(report).contains("6 of 7 messages"));
    }

    @Test
    void embedsSentDirectlyOrThroughMessageHelperAreCreditedToTheCaller() {
        MessageEmbed embed = russianEmbed().setDescription(ENGLISH).build();
        EmbedMessages.create(channel, embed);
        MessageHelper.sendMessageToChannelWithEmbed(channel, RUSSIAN, embed);

        verify(channel).sendMessageEmbeds(List.of(embed));
        assertThat(EnglishLeakCounter.drainReport())
                .hasValueSatisfying(report -> assertThat(report)
                        .contains("2 of 2 messages", "sent it: 2.")
                        .doesNotContain("EmbedMessages", "MessageHelper."));
    }

    private static EmbedBuilder russianEmbed() {
        return new EmbedBuilder().setTitle(RUSSIAN).setDescription(RUSSIAN);
    }

    private void sendEnglish() {
        EnglishLeakCounter.check(channel, ENGLISH, null);
    }
}
