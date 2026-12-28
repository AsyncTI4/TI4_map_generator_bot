package ti4.service.franken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.handlers.draft.AuctionFrankenDraftHandler;
import ti4.discord.utility.DiscordChannelUtility;
import ti4.draft.AuctionFrankenDraft;
import ti4.draft.DraftBag;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.QueuedGameUpdates;
import ti4.helpers.Constants;
import ti4.message.MessageHelper;
import ti4.spring.service.gameevent.GameEventService;
import ti4.testUtils.BaseTi4Test;

class AuctionFrankenDraftCallbackTest extends BaseTi4Test {

    private static final String PREFIX = "auctionDraft.";

    private final List<MockedStatic<?>> statics = new ArrayList<>();
    private final List<Consumer<Message>> sentStatusMessages = new ArrayList<>();
    private QueuedGameUpdates updates;
    private Game game;
    private Player sol;

    @BeforeEach
    void setUp() {
        statics.add(mockStatic(MessageHelper.class));
        statics.add(mockStatic(GameEventService.class));
        statics.add(mockStatic(GameManager.class));
        ThreadChannel cardsInfo = threadWithoutOldMessages();
        MockedStatic<DiscordChannelUtility> channels = mockStatic(DiscordChannelUtility.class, RETURNS_DEEP_STUBS);
        channels.when(() -> DiscordChannelUtility.retrieveThreadChannelById(any(), anyLong())
                        .complete())
                .thenReturn(cardsInfo);
        channels.when(() -> DiscordChannelUtility.retrieveFirstThreadChannelByNameIgnoringCase(any(), any())
                        .complete())
                .thenReturn(cardsInfo);
        statics.add(channels);
        updates = new QueuedGameUpdates();

        TextChannel mainChannel = mock(TextChannel.class);
        MessageCreateAction send = mock(MessageCreateAction.class);
        when(mainChannel.sendMessage(anyString())).thenReturn(send);
        doAnswer(invocation -> sentStatusMessages.add(invocation.getArgument(0)))
                .when(send)
                .queue(any(), any());
        JDA jda = mock(JDA.class);
        when(jda.getTextChannelById("100")).thenReturn(mainChannel);
        JdaService.jda = jda;

        game = new Game();
        game.newGameSetup();
        game.setName("auction-callback-test");
        game.setMainChannelID("100");
        sol = seat("1", "alice", "sol", "blue");
        seat("2", "bob", "hacan", "red");
        game.setBagDraft(new AuctionFrankenDraft(game));
        store("players", join("sol", "hacan"));
        store("phase", "pick");
        store("nomination", "1");
        store("nominator", "sol");
        store("category", "TECH");
        store("order", join("sol", "hacan"));
        store("picker", "sol");
        store("pool", join("TECH:lw2", "TECH:ah"));
        store("limit.TECH", "2");
        for (String faction : List.of("sol", "hacan")) {
            store("votes." + faction, "30");
            // Not the first phase, so the old cards-info messages are cleared through Discord callbacks.
            store("cardsInfoPhaseStart." + faction, "1");
        }
        store("auto.hacan", "true");
    }

    @AfterEach
    void tearDown() {
        updates.close();
        statics.forEach(MockedStatic::close);
    }

    // The advance after an automatic last pick used to run on the handler's old copy after it was saved, so the
    // auction stayed in the pick phase although the next nominator had already been asked.
    @Test
    void anAutomaticLastPickAdvancesTheReloadedGameToTheNextNomination() {
        pickAsSol();
        Game afterPick = updates.runNextOnReloadOf(game);

        assertThat(value(afterPick, "phase")).isEqualTo("pick");
        assertThat(value(afterPick, "picked")).contains("sol", "hacan");
        assertThat(afterPick.getPlayerFromColorOrFaction("hacan").getDraftHand().Contents)
                .hasSize(1);
        assertThat(value(game, "picked")).isEqualTo("sol");

        Game afterAdvance = updates.runNextOnReloadOf(afterPick);

        assertThat(value(afterAdvance, "phase")).isEqualTo("nominate");
        assertThat(value(afterAdvance, "nomination")).isEqualTo("2");
        assertThat(value(afterAdvance, "nominator")).isEqualTo("hacan");
        assertThat(value(afterAdvance, "pool")).isEmpty();
    }

    @Test
    void aPromptForANominationThatIsOverDoesNothing() {
        pickAsSol();
        store("nomination", "2");
        store("phase", "nominate");

        Game current = updates.runNextOnReloadOf(game);

        assertThat(value(current, "phase")).isEqualTo("nominate");
        assertThat(value(current, "picked")).isEqualTo("sol");
        assertThat(updates.size()).isZero();
    }

    @Test
    void theStatusMessageIdIsStoredOnTheReloadedGame() {
        pickAsSol();
        int promptUpdates = updates.size();
        Message message = mock(Message.class, RETURNS_DEEP_STUBS);
        when(message.getId()).thenReturn("555");

        sentStatusMessages.getFirst().accept(message);

        assertThat(updates.size()).isEqualTo(promptUpdates + 1);
        assertThat(value(game, "draftStatusMessage")).isEqualTo("pending:1");
        Game current = game;
        while (updates.size() > 0 && !"555".equals(value(current, "draftStatusMessage"))) {
            current = updates.runNextOnReloadOf(current);
        }
        assertThat(value(current, "draftStatusMessage")).isEqualTo("555");
    }

    private void pickAsSol() {
        AuctionFrankenDraftHandler.resolve(
                game, sol, mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS), "auctionDraft;pick;1;TECH:lw2");
    }

    @SuppressWarnings("unchecked")
    private static ThreadChannel threadWithoutOldMessages() {
        RestAction<List<Message>> noMessages = mock(RestAction.class);
        doAnswer(invocation -> {
                    invocation.<Consumer<List<Message>>>getArgument(0).accept(List.of());
                    return null;
                })
                .when(noMessages)
                .queue(any(), any());
        ThreadChannel thread = mock(ThreadChannel.class, RETURNS_DEEP_STUBS);
        when(thread.getHistory().retrievePast(anyInt())).thenReturn(noMessages);
        return thread;
    }

    private Player seat(String id, String name, String faction, String color) {
        Player player = game.addPlayer(id, name);
        player.setFaction(game, faction);
        player.setColor(color);
        player.setDraftHand(new DraftBag());
        player.setCardsInfoThreadID("20" + id);
        return player;
    }

    private static String join(String... values) {
        return String.join(Constants.FIN_SEPARATOR, values);
    }

    private void store(String key, String value) {
        game.setStoredValue(PREFIX + key, value);
    }

    private static String value(Game game, String key) {
        return game.getStoredValue(PREFIX + key);
    }
}
