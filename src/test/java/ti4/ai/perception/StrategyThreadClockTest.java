package ti4.ai.perception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiSettings;
import ti4.ai.AiTestGame;
import ti4.discord.JdaService;
import ti4.helpers.GameClock;
import ti4.message.GameMessage;
import ti4.message.GameMessageType;
import ti4.service.strategycard.StrategyCardMessageService;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.discord.FakeDiscord;

// The AI reads a strategy card's thread only while its latest message is under 15 minutes old. Self-play runs on a
// virtual clock that is months behind or hours ahead of the wall clock, so that age must be measured on the game clock:
// on the wall clock the threads read depended on how long the batch had been running, and a fixed clock start in the
// past hid every strategy thread from the AI.
class StrategyThreadClockTest extends BaseTi4Test {

    private static final long FIFTEEN_MINUTES = 15 * 60_000L;
    private final AtomicLong clock = new AtomicLong(1_790_000_000_000L);
    private AiTestGame test;
    private TextChannel actions;
    private JDA savedJda;
    private Guild savedGuild;

    @BeforeEach
    void setUp() {
        savedJda = JdaService.jda;
        savedGuild = JdaService.guildPrimary;
        GameClock.useForThisThread(clock::get);
        FakeDiscord discord = new FakeDiscord(clock::get);
        JdaService.jda = discord.jda();
        JdaService.guildPrimary = discord.guild();
        actions = discord.createTextChannel("ai-test-game-actions");
        test = new AiTestGame();
        test.game.setMainChannelID(actions.getId());
        test.game.setSCPlayed(1, true);
    }

    @AfterEach
    void restore() {
        GameClock.useWallClockForThisThread();
        JdaService.jda = savedJda;
        JdaService.guildPrimary = savedGuild;
    }

    private ThreadChannel leadershipThread() {
        String name = test.game.getName() + "-round-" + test.game.getRound() + "-leadership";
        ThreadChannel thread = actions.createThreadChannel(
                        name,
                        actions.sendMessage("Leadership played").complete().getIdLong())
                .complete();
        thread.sendMessage("Follow Leadership?").complete();
        return thread;
    }

    @Test
    void aThreadActiveMinutesAgoOnTheGameClockIsRead() {
        ThreadChannel thread = leadershipThread();
        clock.addAndGet(5 * 60_000L);

        assertThat(AiPerception.recentStrategyThreads(test.game)).containsExactly(thread);
    }

    @Test
    void aThreadQuietForFifteenMinutesOnTheGameClockIsNot() {
        leadershipThread();
        clock.addAndGet(FIFTEEN_MINUTES + 60_000L);

        assertThat(AiPerception.recentStrategyThreads(test.game)).isEmpty();
    }

    @Test
    void findsTheSavedSecondaryAfterTheActionsHistoryAndThreadWindowHavePassed() {
        ThreadChannel thread = leadershipThread();
        Message message = actions.sendMessage("Leadership secondary")
                .setComponents(ActionRow.of(
                        Button.primary("sc_follow_1", "Follow"), Button.secondary("sc_no_follow_1", "Not Following")))
                .complete();
        Set<String> windows = Set.of("sc_follow_", "sc_no_follow_");

        try (var messages = mockStatic(StrategyCardMessageService.class)) {
            messages.when(() -> StrategyCardMessageService.getStrategyCardMessage(
                            test.game.getName(), test.game.getRound(), 1))
                    .thenReturn(
                            Optional.of(new GameMessage(message.getId(), GameMessageType.STRATEGY_CARD, clock.get())));
            assertThat(AiPerception.collect(test.game, test.nekro, windows))
                    .extracting(AiPrompt::messageId)
                    .containsExactly(message.getId());

            clock.addAndGet(FIFTEEN_MINUTES + 60_000L);
            for (int i = 0; i < AiSettings.HISTORY_SIZE; i++) {
                actions.sendMessage("Newer actions message " + i).complete();
            }

            assertThat(AiPerception.recentStrategyThreads(test.game)).doesNotContain(thread);
            assertThat(AiPerception.collect(test.game, test.nekro, windows))
                    .singleElement()
                    .satisfies(prompt -> {
                        assertThat(prompt.messageId()).isEqualTo(message.getId());
                        assertThat(prompt.enabledButtons())
                                .extracting(PromptButton::handlerId)
                                .containsExactly("sc_follow_1", "sc_no_follow_1");
                    });

            test.nekro.addFollowedSC(1);
            assertThat(AiPerception.collect(test.game, test.nekro, windows)).isEmpty();
        }
    }
}
