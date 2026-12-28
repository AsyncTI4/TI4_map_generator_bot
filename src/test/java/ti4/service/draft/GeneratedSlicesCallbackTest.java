package ti4.service.draft;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.persistence.QueuedGameUpdates;
import ti4.helpers.settingsFramework.menus.DraftSystemSettings;
import ti4.message.MessageHelper;
import ti4.service.draft.NucleusSliceGeneratorService.NucleusOutcome;
import ti4.service.draft.draftables.SliceDraftable;
import ti4.service.milty.MiltyDraftSlice;
import ti4.testUtils.BaseTi4Test;

/** Slices are generated after the button handler saved, so they must end up on a reloaded game. */
class GeneratedSlicesCallbackTest extends BaseTi4Test {

    private static final String SLICES = "19,20,21,39,40;22,23,24,41,42";

    private MockedStatic<MessageHelper> messages;
    private MockedStatic<SliceGenerationPipeline> pipeline;
    private QueuedGameUpdates updates;
    private ButtonInteractionEvent event;
    private Game game;
    private Consumer<Boolean> miltyCallback;
    private Consumer<NucleusOutcome> nucleusCallback;
    private SliceDraftable generationTarget;

    @BeforeEach
    void setUp() {
        messages = mockStatic(MessageHelper.class);
        updates = new QueuedGameUpdates();
        pipeline = mockStatic(SliceGenerationPipeline.class);
        pipeline.when(() -> SliceGenerationPipeline.queue(any(), any(SliceDraftable.class), any(), any(), any()))
                .thenAnswer(invocation -> {
                    generationTarget = invocation.getArgument(1);
                    miltyCallback = invocation.getArgument(4);
                    return null;
                });
        pipeline.when(() -> SliceGenerationPipeline.queue(any(), any(Game.class), any(), any()))
                .thenAnswer(invocation -> {
                    nucleusCallback = invocation.getArgument(3);
                    return null;
                });
        event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
        game = new Game();
        game.newGameSetup();
        game.setName("generated-slices-test");
        for (int i = 1; i <= 6; i++) {
            game.addPlayer("user" + i, "player" + i);
        }
    }

    @AfterEach
    void tearDown() {
        pipeline.close();
        updates.close();
        messages.close();
    }

    @Test
    void miltySlicesReachTheReloadedDraft() {
        applySliceSettings(new DraftSystemSettings(game, null));

        finishMiltyGeneration();
        game.setStoredValue("savedMeanwhile", "kept");
        Game current = updates.runNextOnReloadOf(game);

        assertThat(slicesOf(current)).isEqualTo(SLICES);
        assertThat(current.getStoredValue("savedMeanwhile")).isEqualTo("kept");
        assertThat(slicesOf(game)).isEmpty();
    }

    @Test
    void failedMiltyGenerationChangesNothing() {
        applySliceSettings(new DraftSystemSettings(game, null));

        miltyCallback.accept(false);

        assertThat(updates.size()).isZero();
    }

    @Test
    void generatedSlicesAreDroppedWhenTheDraftWasReplaced() {
        applySliceSettings(new DraftSystemSettings(game, null));
        finishMiltyGeneration();
        game.getDraftManager().resetForNewDraft();

        Game current = updates.runNextOnReloadOf(game);

        assertThat(current.getDraftManager().getDraftable(SliceDraftable.TYPE)).isNull();
    }

    @Test
    void nucleusTilesAndSlicesReachTheReloadedGame() {
        DraftSystemSettings settings = new DraftSystemSettings(game, null);
        settings.setupNucleusPreset();
        settings.getSliceSettings().getMapTemplate().setChosenKey("6pStandardNucleus");
        applySliceSettings(settings);

        nucleusCallback.accept(new NucleusOutcome(slices(), null, Map.of("101", "25", "102", "26")));
        Game current = updates.runNextOnReloadOf(game);

        assertThat(slicesOf(current)).isEqualTo(SLICES);
        assertThat(current.getTileByPosition("101").getTileID()).isEqualTo("25");
        assertThat(current.getTileByPosition("102").getTileID()).isEqualTo("26");
    }

    @Test
    void miltyStartSetsThePhaseOnTheReloadedGame() {
        MessageCreateAction send = mock(MessageCreateAction.class);
        when(event.getMessageChannel().sendMessage(anyString())).thenReturn(send);
        doAnswer(invocation -> {
                    invocation.<Consumer<Message>>getArgument(0).accept(mock(Message.class));
                    return null;
                })
                .when(send)
                .queue(any());

        assertThat(DraftSetupService.startFromSettings(event, game.initializeMiltySettings()))
                .isNull();
        finishMiltyGeneration();
        Game current = updates.runNextOnReloadOf(game);

        assertThat(slicesOf(current)).isEqualTo(SLICES);
        assertThat(current.getPhaseOfGame()).isEqualTo("miltydraft");
        assertThat(game.getPhaseOfGame()).isNotEqualTo("miltydraft");
    }

    // DraftSetupService adds the draftable to the draft only after its settings are applied.
    private void applySliceSettings(DraftSystemSettings settings) {
        SliceDraftable draftable = new SliceDraftable();
        assertThat(draftable.applySetupMenuChoices(event, settings)).isNull();
        game.getDraftManager().addDraftable(draftable);
    }

    private void finishMiltyGeneration() {
        generationTarget.initialize(slices());
        miltyCallback.accept(true);
    }

    private static List<MiltyDraftSlice> slices() {
        return DraftSliceHelper.parseSlicesFromString(SLICES);
    }

    private static String slicesOf(Game game) {
        return game.getDraftManager().getDraftable(SliceDraftable.TYPE).save();
    }
}
