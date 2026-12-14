package ti4.service.draft;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import lombok.Getter;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.map.AddTileListService;

/**
 * Manages the state of the draft, including:
 * - Players involved
 * - Orchestrator
 * - Draftables available
 * - Routing interactions
 * - Lifecycle management (starting draft, ending draft, setting up players,
 * etc)
 * - This includes checking that all components are ready to proceed at each
 * stage.
 * - Validating state consistency
 */
@Getter
public class DraftManager extends DraftPlayerManager {
    public DraftManager(Game game) {
        if (game == null) {
            throw new IllegalArgumentException("Game cannot be null");
        }
        this.game = game;
    }

    private static final String NO_ORCHESTRATOR_MESSAGE =
            "No orchestrator has been set for the draft. Try `/draft manage set_orchestrator`.";

    private final Game game;

    private DraftOrchestrator orchestrator;
    // The order of draftables is assumed to be the correct order for summarizing, applying, etc.
    private final List<Draftable> draftables = new ArrayList<>();

    public enum CommandSource {
        BUTTON,
        SLASH_COMMAND,
        DETERMINISTIC_PICK,
        QUEUED_PICK;

        public boolean isAutomatic() {
            return this == DETERMINISTIC_PICK || this == QUEUED_PICK;
        }
    }

    public static boolean hasDraftManager(Game game) {
        return game.getDraftManagerUnsafe() != null
                || (game.getDraftString() != null && !game.getDraftString().isEmpty());
    }

    // Setup

    @Override
    public void addPlayer(String playerUserId) {
        if (game.getPlayer(playerUserId) == null) {
            throw new IllegalArgumentException("Player " + playerUserId + " is not in the game");
        }
        super.addPlayer(playerUserId);
        if (orchestrator != null) {
            orchestrator.initializePlayerStates(this);
        }
    }

    public void setOrchestrator(DraftOrchestrator orchestrator) {
        if (orchestrator == null) {
            throw new IllegalArgumentException("Orchestrator cannot be null");
        }
        this.orchestrator = orchestrator;
        this.orchestrator.initializePlayerStates(this);
    }

    public void addDraftable(Draftable draftable) {
        if (draftable == null) {
            throw new IllegalArgumentException("Draftable cannot be null");
        }
        for (Draftable d : draftables) {
            if (d.getType().equals(draftable.getType())) {
                throw new IllegalArgumentException("Draftable of type " + draftable.getType() + " is already added");
            }
        }
        draftables.add(draftable);
    }

    public void resetForNewDraft() {
        orchestrator = null;
        draftables.clear();
        DraftEventRecorder.reset(game);
        super.resetForNewDraft();
    }

    // Information Access

    public Draftable getDraftable(DraftableType type) {
        for (Draftable d : draftables) {
            if (d.getType().equals(type)) {
                return d;
            }
        }
        return null;
    }

    public boolean hasBeenPicked(DraftableType type, String choiceKey) {
        return getAllPicksOfType(type).stream().anyMatch(c -> c.choiceKey().equals(choiceKey));
    }

    public DraftChoice findDraftChoice(String command) {
        for (Draftable d : draftables) {
            String commandPrefix = d.getDraftableCommandKey() + "_";
            if (command.startsWith(commandPrefix)) {
                return d.getDraftChoice(command.substring(commandPrefix.length()));
            }
        }
        return null;
    }

    // Interaction handling

    public String routeCommand(
            GenericInteractionCreateEvent event, Player player, String command, CommandSource commandSource) {
        for (Draftable d : draftables) {
            String commandPrefix = d.getDraftableCommandKey() + "_";
            if (command.startsWith(commandPrefix)) {
                String innerCommand = command.substring(commandPrefix.length());
                for (DraftChoice choice : d.getAllDraftChoices()) {
                    if (innerCommand.equals(choice.choiceKey())) {
                        if (whatsStoppingDraftEnd() == null) {
                            return Texts.getBean().render(Msg.of("setup.draft.end.late"), Lang.of(game), game);
                        }

                        if (orchestrator == null) {
                            throw new IllegalStateException("Draft choice command issued, but no orchestrator is set");
                        }

                        // TODO: Add a public method to handle draft picks, which orchestrators can also use for
                        // deterministic picks
                        // It would pick up from this point, and continue right until the tryEndDraft() call.

                        String validationError = d.isValidDraftChoice(this, player.getUserID(), choice);
                        if (validationError != null) {
                            return validationError;
                        }
                        // More validation, and add the button to the player's state
                        String status =
                                orchestrator.applyDraftChoice(event, this, player.getUserID(), choice, commandSource);
                        if (DraftButtonService.isError(status)) {
                            return status;
                        }
                        DraftEventRecorder.recordPick(this, player, d, choice, commandSource);
                        // Side effects, if any
                        d.postApplyDraftPick(event, this, player.getUserID(), choice);
                        orchestrator.onDraftPickApplied(event, this, choice, commandSource);

                        // After this choice, check if the draft is over.
                        // (Auto picks will trigger this method in their own call stack)
                        if (!commandSource.isAutomatic()) {
                            tryEndDraft(event);
                        }

                        return status;
                    }
                }

                return d.handleCustomCommand(event, this, player.getUserID(), innerCommand);
            }
        }

        if (orchestrator != null && command.startsWith(orchestrator.getButtonPrefix())) {
            String innerButtonID =
                    command.substring(orchestrator.getButtonPrefix().length());
            return orchestrator.handleCustomButtonPress(event, this, player.getUserID(), innerButtonID);
        }

        throw new IllegalArgumentException("Button ID " + command + " not recognized by draft manager");
    }

    public void onUndo() {
        if (canStartDraft() && whatsStoppingDraftEnd() != null) {
            orchestrator.onUndoDuringDraft(this);
        }
    }

    // Lifecycle management

    /**
     * Whenever something blocking the draft from starting is resolved, this should
     * be called.
     */
    public void tryStartDraft() {
        if (!canStartDraft()) {
            return;
        }

        DraftEventRecorder.recordStarted(this);
        orchestrator.sendDraftButtons(this);
        orchestrator.onDraftStart(this);
        for (Draftable draftable : draftables) {
            draftable.onDraftStart(this);
        }
    }

    private boolean canStartDraft() {
        if (draftables.isEmpty() || orchestrator == null) {
            return false;
        }

        // Consider checking for minimal draftables here...something that provides a
        // faction,
        // something that builds a map, etc.

        return whatsStoppingDraftStart() == null;
    }

    private String whatsStoppingDraftStart() {
        if (draftables.isEmpty()) {
            return Texts.getBean().render(Msg.of("setup.draft.end.missing"), Lang.of(game), game);
        }
        for (Draftable d : draftables) {
            String reason = d.whatsStoppingDraftStart(this);
            if (reason != null) {
                return reason;
            }
        }
        if (orchestrator == null) {
            return NO_ORCHESTRATOR_MESSAGE;
        }
        return orchestrator.whatsStoppingDraftStart(this);
    }

    public void tryEndDraft(GenericInteractionCreateEvent event) {
        if (whatsStoppingDraftEnd() != null) {
            return;
        }

        endDraft(event);
    }

    /**
     * End the selection of draft choices, and begin doing post-draft work.
     * If any component needs to get player interaction to complete its work, it
     * should send buttons now.
     * If all components are ready to setup players, do so here. Otherwise call
     * trySetupPlayers() whenever something blocking is resolved.
     *
     * @param event
     */
    public void endDraft(GenericInteractionCreateEvent event) {
        if (orchestrator == null) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), NO_ORCHESTRATOR_MESSAGE);
            return;
        }
        String blockingReason = whatsStoppingDraftEnd();
        if (blockingReason != null) {
            // If you got this accidentally, it means you called endDraft() instead of
            // tryEndDraft().
            // If there was an issue and someone used a slash command to force-end the
            // draft, that's fine.
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("setup.draft.end.force"), Lang.of(game), game) + " "
                            + blockingReason);
        }

        DraftEventRecorder.recordEnded(this);
        // Clear active player
        game.updateActivePlayer(null);

        // Make all the draft components do their end-of-draft work
        orchestrator.onDraftEnd(this);
        for (Draftable draftable : draftables) {
            draftable.onDraftEnd(this);
        }

        // If nothing is blocking setup, do it now. Otherwise wait.
        String blockingSetup = whatsStoppingSetup();
        if (blockingSetup != null) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    game.getPing() + Texts.getBean().render(Msg.of("setup.draft.end.pending"), Lang.of(game), game));
        } else {
            trySetupPlayers(event);
        }
    }

    /**
     * Determine whether all lifecycle components are ready to end the picking of
     * draft
     * choices.
     *
     * @return Null if ready to end the draft, or a SPECIFIC message describing what
     *         is being waited on.
     */
    public String whatsStoppingDraftEnd() {
        for (Draftable d : draftables) {
            String reason = d.whatsStoppingDraftEnd(this);
            if (reason != null) {
                return reason;
            }
        }
        if (orchestrator == null) {
            return NO_ORCHESTRATOR_MESSAGE;
        }
        return orchestrator.whatsStoppingDraftEnd(this);
    }

    /**
     * Attempt to do player setup and start the game. If any component is not ready,
     * return without doing anything.
     *
     * @param event
     */
    public void trySetupPlayers(GenericInteractionCreateEvent event) {
        if (whatsStoppingSetup() != null) {
            return;
        }

        setupPlayers(event);
    }

    public void setupPlayers(GenericInteractionCreateEvent event) {
        String blockingReason = whatsStoppingSetup();
        if (blockingReason != null) {
            // If you got this accidentally, it means you called setupPlayers() instead of
            // trySetupPlayers().
            // If there was an issue and someone used a slash command to force-setup the
            // players, that's fine.
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("setup.draft.end.forceSetup"), Lang.of(game), game) + " "
                            + blockingReason);
        }

        for (String userId : playerStates.keySet()) {
            // Collect all the setup decisions in a common object
            PlayerSetupState playerSetupState = new PlayerSetupState();
            var postSetupActions = new ArrayList<Consumer<Player>>();
            for (Draftable draftable : draftables) {
                Consumer<Player> postSetupAction = draftable.setupPlayer(this, userId, playerSetupState);
                if (postSetupAction != null) {
                    postSetupActions.add(postSetupAction);
                }
            }

            Player player = game.getPlayer(userId);

            // Do common setup chores
            PlayerSetupService.setupPlayer(playerSetupState, player, game, event);

            // Do special setup chores from each component
            for (Consumer<Player> action : postSetupActions) {
                action.accept(player);
            }
        }

        // Transition to end of setup
        game.setPhaseOfGame("playerSetup");
        AddTileListService.finishSetup(game, event);
        ButtonHelper.updateMap(game, event);
    }

    public String whatsStoppingSetup() {
        for (Draftable d : draftables) {
            String result = d.whatsStoppingSetup(this);
            if (result != null) {
                return result;
            }
        }
        if (orchestrator == null) {
            return NO_ORCHESTRATOR_MESSAGE;
        }
        return orchestrator.whatsStoppingSetup(this);
    }

    /**
     * Check that all required fields are set and that all shared state is
     * consistent.
     */
    public void validateState() {
        // Errors that can't be fixed with slash commands, and should never happen
        super.validateState();

        MessageChannel issueChannel = game.getMainGameChannel();
        if (draftables.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    issueChannel, Texts.getBean().render(Msg.of("setup.draft.end.options"), Lang.of(game), game));
        }
        if (orchestrator == null) {
            MessageHelper.sendMessageToChannel(
                    issueChannel, Texts.getBean().render(Msg.of("setup.draft.end.method"), Lang.of(game), game));
        }
        if (playerStates.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    issueChannel, Texts.getBean().render(Msg.of("setup.draft.end.players"), Lang.of(game), game));
        }
        if (orchestrator != null) {
            String validationError = orchestrator.validateState(this);
            if (validationError != null) {
                MessageHelper.sendMessageToChannel(
                        issueChannel,
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.draftManager.draftProblemOrchestratorReports")
                                                .with("validationError", String.valueOf(validationError)),
                                        Lang.of(getGame()),
                                        getGame()));
            }
        }
        for (Draftable d : draftables) {
            String validationError = d.validateState(this);
            if (validationError != null) {
                MessageHelper.sendMessageToChannel(
                        issueChannel,
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.draftManager.draftProblemDraftableReports")
                                                .with("d", String.valueOf(d.getDisplayName()))
                                                .with("validationError", String.valueOf(validationError)),
                                        Lang.of(getGame()),
                                        getGame()));
            }
        }

        // TODO:
        // All DraftChoices and Draftables conform to stated requirements for their
        // given strings,
        // e.g. getChoiceKey() is non-null, non-empty, lowercase alpha-numeric only,
        // etc.

        // TODO:
        // All DraftChoices across all Draftables have unique choice keys.
    }
}
