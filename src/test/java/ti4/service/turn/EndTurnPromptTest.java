package ti4.service.turn;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.GameMessage;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.discord.FakeDiscord;
import ti4.testUtils.discord.FakeMessage;

/**
 * The end-turn prompts used to be English literals that MessageHelper also recognised by text to tag the message as
 * the turn message. They now render from turn.end.prompt.* and are tagged TURN explicitly by
 * {@link TurnMessages#sendEndTurnPrompt}. These tests pin the English text byte for byte and show that the explicit tag
 * replaces the previous turn message exactly as the text check did.
 */
class EndTurnPromptTest extends BaseTi4Test {

    private static final String GAME_NAME = "promptgame";

    private final AtomicLong clock = new AtomicLong(1_800_000_000_000L);
    private FakeDiscord discord;
    private TextChannel channel;
    private Game game;
    private Player player;
    private ManagedGame managedGame;
    private MockedStatic<GameManager> gameManager;
    private MockedStatic<GameMessageManager> gameMessages;

    @BeforeEach
    void setUp() {
        discord = new FakeDiscord(clock::get);
        JdaService.jda = discord.jda();
        JdaService.guildPrimary = discord.guild();
        channel = discord.createTextChannel(GAME_NAME + "-actions");

        game = new Game();
        game.setName(GAME_NAME);
        player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");

        managedGame = mock(ManagedGame.class);
        when(managedGame.getName()).thenReturn(GAME_NAME);
        when(managedGame.getLastModifiedDate()).thenReturn(42L);
        gameManager = mockStatic(GameManager.class, CALLS_REAL_METHODS);
        gameManager.when(() -> GameManager.isValid(GAME_NAME)).thenReturn(true);
        gameManager.when(() -> GameManager.getManagedGame(GAME_NAME)).thenReturn(managedGame);
        gameMessages = mockStatic(GameMessageManager.class);
    }

    @AfterEach
    void tearDown() {
        gameMessages.close();
        gameManager.close();
    }

    private String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, game);
    }

    @Test
    void eachPromptRendersTheOldLiteral() {
        // Oracles: the literals each call site passed before the migration, punctuation included.
        assertThat(en(TurnMessages.endTurnPromptAnotherAction()))
                .isEqualTo("Use buttons to end turn or do another action.");
        assertThat(en(TurnMessages.endTurnPromptAnotherActionNoPeriod()))
                .isEqualTo("Use buttons to end turn or do another action");
        assertThat(en(TurnMessages.endTurnPromptAnAction())).isEqualTo("Use buttons to end turn or do an action");
        assertThat(en(TurnMessages.endTurnPromptEndTurn())).isEqualTo("Use the buttons to end turn.");
    }

    @Test
    void helperTagsTurnAndReplacesThePreviousTurnMessage() {
        gameMessages
                .when(() -> GameMessageManager.replace(eq(GAME_NAME), any(GameMessage.class)))
                .thenReturn(null);
        FakeMessage previous = sendOldStyle("Use buttons to end turn or do another action.");
        gameMessages
                .when(() -> GameMessageManager.replace(eq(GAME_NAME), any(GameMessage.class)))
                .thenReturn(String.valueOf(previous.id()));

        TurnMessages.sendEndTurnPrompt(channel, player, TurnMessages.endTurnPromptAnotherAction(), buttons());

        FakeMessage sent = lastLive();
        assertThat(sent.content()).isEqualTo(previous.content());
        assertThat(previous.isDeleted()).isTrue();
        GameMessage stored = lastReplaced();
        assertThat(stored.messageId()).isEqualTo(String.valueOf(sent.id()));
        assertThat(stored.type()).isEqualTo(GameMessageType.TURN);
        assertThat(stored.key()).isNull();
    }

    @Test
    void helperReplacesThePreviousTurnMessageInFogWithQol() {
        when(managedGame.isFowMode()).thenReturn(true);
        when(managedGame.isFogQol01()).thenReturn(true);
        gameMessages
                .when(() -> GameMessageManager.replace(eq(GAME_NAME), any(GameMessage.class)))
                .thenReturn(null);
        FakeMessage previous = sendOldStyle("Use buttons to end turn or do another action");
        gameMessages
                .when(() -> GameMessageManager.replace(eq(GAME_NAME), any(GameMessage.class)))
                .thenReturn(String.valueOf(previous.id()));

        TurnMessages.sendEndTurnPrompt(channel, player, TurnMessages.endTurnPromptAnotherActionNoPeriod(), buttons());

        FakeMessage sent = lastLive();
        assertThat(sent.content()).isEqualTo(previous.content());
        assertThat(previous.isDeleted()).isTrue();
        GameMessage stored = lastReplaced();
        assertThat(stored.messageId()).isEqualTo(String.valueOf(sent.id()));
        assertThat(stored.type()).isEqualTo(GameMessageType.TURN);
        // In fog the turn message is kept per channel, as replaceFogTurnMessage did for the text-matched prompt.
        assertThat(stored.key()).isEqualTo(channel.getId());
    }

    @Test
    void fogWithoutQolKeepsThePreviousMessageAsBefore() {
        when(managedGame.isFowMode()).thenReturn(true);
        when(managedGame.isFogQol01()).thenReturn(false);
        FakeMessage previous = sendOldStyle("Use the buttons to end turn.");

        TurnMessages.sendEndTurnPrompt(channel, player, TurnMessages.endTurnPromptEndTurn(), buttons());

        assertThat(lastLive().content()).isEqualTo(previous.content());
        assertThat(previous.isDeleted()).isFalse();
        gameMessages.verify(() -> GameMessageManager.replace(anyString(), any(GameMessage.class)), never());
    }

    @Test
    void cardsInfoThreadUsesThePlayerLanguageAndOtherChannelsTheCorrectChannelLanguage() {
        ThreadChannel thread =
                channel.createThreadChannel("Cards Info-promptgame-sol", true).complete();
        try (MockedStatic<Lang> lang = mockStatic(Lang.class, CALLS_REAL_METHODS)) {
            lang.when(() -> Lang.of(player)).thenReturn(SupportedLanguage.PSEUDO);
            lang.when(() -> Lang.forCorrectChannel(player)).thenReturn(SupportedLanguage.EN);

            assertThat(TurnMessages.promptLanguage(thread, player)).isEqualTo(SupportedLanguage.PSEUDO);
            assertThat(TurnMessages.promptLanguage(channel, player)).isEqualTo(SupportedLanguage.EN);
        }
    }

    @Test
    void nullChannelIsASilentNoOpLikeTheOldStringSend() {
        // player.getCorrectChannel() / getPrivateChannel() / getMainGameChannel() can be null; the old String path
        // returned early in MessageHelper, so the migrated helper must not throw either.
        int before = discord.allMessages().size();
        MessageHelper.sendTurnButtonsToChannel(null, "Use the buttons to end turn.", buttons());

        TurnMessages.sendEndTurnPrompt(null, player, TurnMessages.endTurnPromptEndTurn(), buttons());

        assertThat(discord.allMessages()).hasSize(before);
        assertThat(TurnMessages.promptLanguage(null, player)).isEqualTo(Lang.forCorrectChannel(player));
    }

    /** The String send the call sites used before the migration, as the reference for content and tagging. */
    private FakeMessage sendOldStyle(String literal) {
        MessageHelper.sendTurnButtonsToChannel(channel, literal, buttons());
        return lastLive();
    }

    private static List<Button> buttons() {
        return new ArrayList<>(List.of(Buttons.red("turnEnd", "End Turn")));
    }

    private FakeMessage lastLive() {
        return discord.channel(channel.getIdLong()).liveMessages().getLast();
    }

    private GameMessage lastReplaced() {
        ArgumentCaptor<GameMessage> captor = ArgumentCaptor.forClass(GameMessage.class);
        gameMessages.verify(() -> GameMessageManager.replace(eq(GAME_NAME), captor.capture()), atLeastOnce());
        return captor.getAllValues().getLast();
    }
}
