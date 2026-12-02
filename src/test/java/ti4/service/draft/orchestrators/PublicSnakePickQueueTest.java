package ti4.service.draft.orchestrators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageHistory;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.requests.RestAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.draft.DraftButtonService;
import ti4.service.draft.DraftChoice;
import ti4.service.draft.DraftManager;
import ti4.service.draft.DraftManager.CommandSource;
import ti4.service.draft.Draftable;
import ti4.service.draft.PartialMapService;
import ti4.service.draft.PublicDraftInfoService;
import ti4.service.draft.TestData;
import ti4.service.draft.draftables.SeatDraftable;
import ti4.service.draft.draftables.SpeakerOrderDraftable;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.testUtils.BaseTi4Test;

class PublicSnakePickQueueTest extends BaseTi4Test {
    private static final List<String> DRAFT_ORDER = List.of("p1", "p2", "p3", "p4", "p5", "p6");

    private Game game;
    private DraftManager draftManager;
    private PublicSnakeDraftOrchestrator orchestrator;
    private SeatDraftable seats;
    private SpeakerOrderDraftable speakerOrder;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("queueTest");
        for (String userId : DRAFT_ORDER) {
            game.addPlayer(userId, userId);
        }
        game.setMapTemplateID(Mapper.getDefaultMapTemplateForPlayerCount(6).getID());

        draftManager = new DraftManager(game);
        draftManager.setPlayers(DRAFT_ORDER);
        seats = TestData.createSeatDraftable();
        speakerOrder = TestData.createSpeakerOrderDraftable();
        draftManager.addDraftable(seats);
        draftManager.addDraftable(speakerOrder);
        orchestrator = new PublicSnakeDraftOrchestrator();
        draftManager.setOrchestrator(orchestrator);
        orchestrator.initialize(draftManager, DRAFT_ORDER);
    }

    @Test
    void queuePick_onYourOwnTurn_isRejected() {
        String result = PublicSnakePickQueue.queuePick(draftManager, "p1", "p1", seat(0));

        assertTrue(result.startsWith(DraftButtonService.USER_MISTAKE_PREFIX));
        assertTrue(queueOf("p1").isEmpty());
    }

    @Test
    void queuePick_keepsPicksInTheOrderQueued() {
        assertNull(PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", speaker(1)));
        assertNull(PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(0)));

        assertEquals(List.of(speaker(1), seat(0)), queueOf("p2"));
    }

    @Test
    void queuePick_alreadyQueued_isRejected() {
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(0));

        String result = PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(0));

        assertTrue(result.startsWith(DraftButtonService.USER_MISTAKE_PREFIX));
        assertEquals(List.of(seat(0)), queueOf("p2"));
    }

    @Test
    void queuePick_choiceTakenBySomeoneElse_isRejected() {
        givePick("p1", seat(0));

        String result = PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(0));

        assertTrue(result.startsWith(DraftButtonService.USER_MISTAKE_PREFIX));
        assertTrue(queueOf("p2").isEmpty());
    }

    @Test
    void queuePick_draftableAlreadyFilled_isRejected() {
        givePick("p2", seat(0));

        String result = PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(1));

        assertTrue(result.startsWith(DraftButtonService.USER_MISTAKE_PREFIX));
        assertTrue(queueOf("p2").isEmpty());
    }

    @Test
    void clearQueue_emptiesTheQueue() {
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(0));

        assertNull(PublicSnakePickQueue.clearQueue(draftManager, "p2"));

        assertTrue(queueOf("p2").isEmpty());
    }

    @Test
    void takeNextPick_skipsEntriesThatAreNoLongerAvailable() {
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(0));
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(1));
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", speaker(0));
        givePick("p1", seat(0));

        assertEquals(seat(1), PublicSnakePickQueue.takeNextPick(draftManager, "p2"));
        assertEquals(List.of(speaker(0)), queueOf("p2"));
    }

    @Test
    void takeNextPick_nothingAvailable_emptiesTheQueue() {
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(0));
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(1));
        givePick("p1", seat(0));
        givePick("p3", seat(1));

        assertNull(PublicSnakePickQueue.takeNextPick(draftManager, "p2"));
        assertTrue(queueOf("p2").isEmpty());
        assertFalse(PublicSnakePickQueue.hasAvailablePick(draftManager, "p2"));
    }

    @Test
    void queueableChoices_leaveOutTakenQueuedAndFilledChoices() {
        givePick("p1", speaker(0));
        givePick("p2", seat(0));
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", speaker(1));

        List<String> queueable = PublicSnakePickQueue.getQueueableChoices(draftManager, "p2").stream()
                .map(choice -> draftManager.getDraftable(choice.type()).makeCommandKey(choice.choiceKey()))
                .toList();

        List<String> expected = new ArrayList<>();
        for (int i = 2; i < speakerOrder.getAllDraftChoices().size(); i++) {
            expected.add(speaker(i));
        }
        assertEquals(expected, queueable);
    }

    @Test
    void playerState_roundTripsTheQueue() {
        PublicSnakeDraftOrchestrator.State state = new PublicSnakeDraftOrchestrator.State();
        state.setOrderIndex(3);
        state.getQueuedPicks().addAll(List.of(seat(2), speaker(4)));

        PublicSnakeDraftOrchestrator.State loaded =
                (PublicSnakeDraftOrchestrator.State) orchestrator.loadPlayerState(orchestrator.savePlayerState(state));

        assertEquals(3, loaded.getOrderIndex());
        assertEquals(List.of(seat(2), speaker(4)), loaded.getQueuedPicks());
    }

    @Test
    void playerState_withoutQueue_keepsTheOrderIndexOnlyFormat() {
        PublicSnakeDraftOrchestrator.State state = new PublicSnakeDraftOrchestrator.State();
        state.setOrderIndex(5);

        assertEquals("5", orchestrator.savePlayerState(state));
        PublicSnakeDraftOrchestrator.State loaded =
                (PublicSnakeDraftOrchestrator.State) orchestrator.loadPlayerState("5");
        assertEquals(5, loaded.getOrderIndex());
        assertTrue(loaded.getQueuedPicks().isEmpty());
    }

    @Test
    void queueButtonIds_fitDiscordCustomIdLimit() {
        DraftManager everyDraftable = new DraftManager(game);
        everyDraftable.setPlayers(DRAFT_ORDER);
        List<Draftable> draftables = List.of(
                TestData.createFactionDraftable(),
                TestData.createSeatDraftable(),
                TestData.createSliceDraftable(),
                TestData.createSpeakerOrderDraftable(),
                TestData.createMantisTileDraftable(),
                TestData.createMahactKingDraftable(),
                TestData.createAndcatReferenceCardsDraftable());
        draftables.forEach(everyDraftable::addDraftable);

        for (Draftable draftable : draftables) {
            for (DraftChoice choice : draftable.getAllDraftChoices()) {
                String id = PublicSnakePickQueue.queueButtonId(everyDraftable, choice);
                assertTrue(id.length() <= 100, id + " is longer than Discord's 100 character custom_id limit");
            }
        }
    }

    @Test
    void pickThatEndsATurn_makesTheNextPlayersQueuedPick() {
        // p2 queued p1's pick first, so the queue falls through to their second choice.
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(0));
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(1));
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<PublicDraftInfoService> draftInfo = mockStatic(PublicDraftInfoService.class);
                MockedStatic<PartialMapService> partialMap = mockStatic(PartialMapService.class)) {
            String result = draftManager.routeCommand(event, game.getPlayer("p1"), seat(0), CommandSource.BUTTON);

            assertEquals(DraftButtonService.DELETE_BUTTON, result);
            assertEquals(List.of(seats.getDraftChoice(seatKey(1))), draftManager.getPlayerPicks("p2", seats.getType()));
            assertEquals(2, orchestrator.getCurrentPlayerIndex());
            messages.verify(() -> MessageHelper.sendMessageToChannel(any(), contains("(from queue)")));
            // A chain of picks refreshes every draftable's buttons, not just the last one picked from.
            draftInfo.verify(() ->
                    PublicDraftInfoService.edit(eq(event), eq(draftManager), any(), eq("p3"), eq("p4"), isNull()));
            partialMap.verify(() -> PartialMapService.tryUpdateMap(eq(draftManager), eq(event), anyBoolean()));
        }
    }

    @Test
    void pickThatEndsATurn_withNothingQueued_refreshesOnlyThePickedDraftable() {
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<PublicDraftInfoService> draftInfo = mockStatic(PublicDraftInfoService.class);
                MockedStatic<PartialMapService> partialMap = mockStatic(PartialMapService.class)) {
            draftManager.routeCommand(event, game.getPlayer("p1"), seat(0), CommandSource.BUTTON);

            assertTrue(draftManager.getPlayerPicks("p2", seats.getType()).isEmpty());
            assertEquals(1, orchestrator.getCurrentPlayerIndex());
            draftInfo.verify(() -> PublicDraftInfoService.edit(
                    eq(event), eq(draftManager), any(), eq("p2"), eq("p3"), eq(seats.getType())));
        }
    }

    @Test
    void chainedPicks_areRecordedInTheOrderTheyWereMade() {
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(1));
        PublicSnakePickQueue.queuePick(draftManager, "p3", "p1", seat(2));
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
        List<String> recorded = new ArrayList<>();

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<PublicDraftInfoService> draftInfo = mockStatic(PublicDraftInfoService.class);
                MockedStatic<PartialMapService> partialMap = mockStatic(PartialMapService.class);
                MockedStatic<GameEventService> events = mockStatic(GameEventService.class)) {
            events.when(() -> GameEventService.commit(any(), eq(GameEventType.DRAFT_PICK), any(), any()))
                    .thenAnswer(invocation -> {
                        Map<String, Object> payload = invocation.getArgument(3);
                        recorded.add((String) payload.get("choice"));
                        return null;
                    });

            draftManager.routeCommand(event, game.getPlayer("p1"), seat(0), CommandSource.BUTTON);
        }

        assertEquals(List.of(seatKey(0), seatKey(1), seatKey(2)), recorded);
    }

    @Test
    void queuedPick_refreshesThePickersOffer_evenWithMoreOfTheirQueueLeft() {
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(1));
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", speaker(0));
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<PublicDraftInfoService> draftInfo = mockStatic(PublicDraftInfoService.class);
                MockedStatic<PartialMapService> partialMap = mockStatic(PartialMapService.class);
                MockedStatic<PublicSnakePickQueue> queue = mockStatic(PublicSnakePickQueue.class, CALLS_REAL_METHODS)) {
            draftManager.routeCommand(event, game.getPlayer("p1"), seat(0), CommandSource.BUTTON);

            // p2's queued seat was taken for them, so their offer must stop listing it.
            queue.verify(() -> PublicSnakePickQueue.postOffer(draftManager, "p2", false));
        }
        assertEquals(List.of(speaker(0)), queueOf("p2"));
    }

    @Test
    void pickAnnouncements_goToTheMainGameChannel_notWhereThePickWasMade() {
        PublicSnakePickQueue.queuePick(draftManager, "p2", "p1", seat(1));
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
        MessageChannel commandChannel = mock(MessageChannel.class);
        when(event.getMessageChannel()).thenReturn(commandChannel);

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<PublicDraftInfoService> draftInfo = mockStatic(PublicDraftInfoService.class);
                MockedStatic<PartialMapService> partialMap = mockStatic(PartialMapService.class)) {
            draftManager.routeCommand(event, game.getPlayer("p1"), seat(0), CommandSource.SLASH_COMMAND);

            messages.verify(() -> MessageHelper.sendMessageToChannel(eq(commandChannel), anyString()), never());
            // Without a Discord connection the game's main channel resolves to null.
            messages.verify(() -> MessageHelper.sendMessageToChannel(isNull(), contains("drafted")), times(2));
        }
    }

    @Test
    void undoDuringTheDraft_repostsOffersToWaitingPlayers_andRemovesTheCurrentPlayers() {
        try (MockedStatic<PublicSnakePickQueue> queue = mockStatic(PublicSnakePickQueue.class)) {
            draftManager.onUndo();

            queue.verify(() -> PublicSnakePickQueue.removeOffers(draftManager, "p1"));
            queue.verify(() -> PublicSnakePickQueue.postOffer(eq(draftManager), eq("p1"), anyBoolean()), never());
            for (String waiting : DRAFT_ORDER.subList(1, DRAFT_ORDER.size())) {
                queue.verify(() -> PublicSnakePickQueue.postOffer(draftManager, waiting, false));
            }
        }
    }

    @Test
    void undoAfterTheDraftEnded_leavesOffersAlone() {
        for (int i = 0; i < DRAFT_ORDER.size(); i++) {
            givePick(DRAFT_ORDER.get(i), seat(i));
            givePick(DRAFT_ORDER.get(i), speaker(i));
        }

        try (MockedStatic<PublicSnakePickQueue> queue = mockStatic(PublicSnakePickQueue.class)) {
            draftManager.onUndo();

            queue.verifyNoInteractions();
        }
    }

    @Test
    void offerUpdatesToOneThread_waitForThePreviousOfferToBeSent() {
        ThreadChannel thread = mock(ThreadChannel.class);
        when(thread.getId()).thenReturn("offer-serialization-thread");
        MessageHistory history = mock(MessageHistory.class);
        when(thread.getHistory()).thenReturn(history);
        @SuppressWarnings("unchecked")
        RestAction<List<Message>> fetch = mock(RestAction.class);
        when(history.retrievePast(anyInt())).thenReturn(fetch);
        CompletableFuture<List<Message>> firstFetch = new CompletableFuture<>();
        when(fetch.submit()).thenReturn(firstFetch, CompletableFuture.completedFuture(List.of()));
        List<Consumer<Message>> sendCallbacks = new ArrayList<>();

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            messages.when(() -> MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                            eq(thread), anyString(), isNull(), any(), any()))
                    .thenAnswer(invocation -> {
                        sendCallbacks.add(invocation.getArgument(4));
                        return null;
                    });

            PublicSnakePickQueue.replaceOffers(thread, "first offer", List.of());
            PublicSnakePickQueue.replaceOffers(thread, "second offer", List.of());
            // The second update must not read the thread history before the first offer exists.
            verify(history, times(1)).retrievePast(anyInt());

            firstFetch.complete(List.of());
            assertEquals(1, sendCallbacks.size());
            verify(history, times(1)).retrievePast(anyInt());

            sendCallbacks.getFirst().accept(mock(Message.class));
            verify(history, times(2)).retrievePast(anyInt());
            assertEquals(2, sendCallbacks.size());

            sendCallbacks.get(1).accept(mock(Message.class));
        }
    }

    private String seat(int index) {
        return seats.makeCommandKey(seatKey(index));
    }

    private String seatKey(int index) {
        return seats.getAllDraftChoices().get(index).choiceKey();
    }

    private String speaker(int index) {
        return speakerOrder.makeCommandKey(
                speakerOrder.getAllDraftChoices().get(index).choiceKey());
    }

    private void givePick(String userId, String command) {
        DraftChoice choice = draftManager.findDraftChoice(command);
        draftManager
                .getPlayerStates()
                .get(userId)
                .getPicks()
                .computeIfAbsent(choice.type(), _ -> new ArrayList<>())
                .add(choice);
    }

    private List<String> queueOf(String userId) {
        return ((PublicSnakeDraftOrchestrator.State)
                        draftManager.getPlayerStates().get(userId).getOrchestratorState())
                .getQueuedPicks();
    }
}
