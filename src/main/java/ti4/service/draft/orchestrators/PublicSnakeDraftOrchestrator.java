package ti4.service.draft.orchestrators;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import lombok.Getter;
import lombok.Setter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.RandomHelper;
import ti4.helpers.settingsFramework.menus.DraftSystemSettings;
import ti4.helpers.settingsFramework.menus.PublicSnakeDraftSettings;
import ti4.helpers.settingsFramework.menus.SettingsMenu;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.service.draft.DraftButtonService;
import ti4.service.draft.DraftChoice;
import ti4.service.draft.DraftManager;
import ti4.service.draft.DraftManager.CommandSource;
import ti4.service.draft.DraftMessages;
import ti4.service.draft.DraftOrchestrator;
import ti4.service.draft.DraftPlayerManager;
import ti4.service.draft.Draftable;
import ti4.service.draft.DraftableType;
import ti4.service.draft.OrchestratorState;
import ti4.service.draft.PartialMapService;
import ti4.service.draft.PlayerDraftState;
import ti4.service.draft.PlayerSetupState;
import ti4.service.draft.PublicDraftInfoService;

/**
 * This draft orchestrator implements a public snake draft.
 * Players take turns picking one item at a time in a particular order.
 * All choices are visible to all player at all time, as well as all picks.
 * The picks are made in order, but that order "snakes" or reverses direction
 * after each player has made a pick.
 */
@Setter
@Getter
public class PublicSnakeDraftOrchestrator extends DraftOrchestrator {
    /**
     * The per-player state for PublicSnakeDraftOrchestrator.
     * Stores the player's position in the draft order.
     */
    @Setter
    @Getter
    public static class State extends OrchestratorState {
        private int orderIndex;
        private final List<String> queuedPicks = new ArrayList<>();
    }

    static final String BUTTON_PREFIX = "psd_";

    private int currentPlayerIndex;

    private boolean isReversing;

    public void initialize(DraftManager draftManager, List<String> presetPlayerOrder) {
        initializePlayerStates(draftManager);

        if (presetPlayerOrder != null) {
            setDraftOrder(draftManager, presetPlayerOrder);
        } else {
            List<String> shuffledPlayers =
                    new ArrayList<>(draftManager.getPlayerStates().keySet());
            Collections.shuffle(shuffledPlayers, RandomHelper.current());
            setDraftOrder(draftManager, shuffledPlayers);
        }

        currentPlayerIndex = 0;
        isReversing = false;
    }

    public static void setDraftOrder(DraftPlayerManager draftManager, List<String> playerOrder) {
        if (playerOrder.size() != draftManager.getPlayerStates().size()) {
            throw new IllegalArgumentException("Player order size "
                    + playerOrder.size()
                    + " does not match number of players in draft "
                    + draftManager.getPlayerStates().size());
        }
        Set<String> distinctPlayers = new HashSet<>(playerOrder);
        if (distinctPlayers.size() != playerOrder.size()) {
            throw new IllegalArgumentException("Player order contains duplicate players");
        }
        for (String playerUserId : playerOrder) {
            if (!draftManager.getPlayerStates().containsKey(playerUserId)) {
                throw new IllegalArgumentException("Player " + playerUserId + " is not in the draft");
            }
        }

        int orderIndex = 0;
        for (String playerUserId : playerOrder) {
            PlayerDraftState playerState = draftManager.getPlayerStates().get(playerUserId);
            State orchestratorState = (State) playerState.getOrchestratorState();
            orchestratorState.setOrderIndex(orderIndex);
            orderIndex++;
        }
    }

    public static void setPlayerPosition(DraftPlayerManager draftManager, String playerUserId, int position) {
        if (position < 1 || position > draftManager.getPlayerStates().size()) {
            throw new IllegalArgumentException("Position " + position + " is out of bounds for draft with "
                    + draftManager.getPlayerStates().size()
                    + " players");
        }
        if (!draftManager.getPlayerStates().containsKey(playerUserId)) {
            throw new IllegalArgumentException("Player " + playerUserId + " is not in the draft");
        }

        State targetState =
                (State) draftManager.getPlayerStates().get(playerUserId).getOrchestratorState();
        int currentIndex = targetState.getOrderIndex();
        int targetIndex = position - 1;
        if (currentIndex == targetIndex) {
            // No change
            return;
        }

        // Finally set the target player's index
        targetState.setOrderIndex(targetIndex);
    }

    @Override
    public void initializePlayerStates(DraftPlayerManager draftManager) {
        for (PlayerDraftState playerState : draftManager.getPlayerStates().values()) {
            if (playerState.getOrchestratorState() == null || !(playerState.getOrchestratorState() instanceof State)) {
                State orchestratorState = new State();
                playerState.setOrchestratorState(orchestratorState);
            }
        }
    }

    @Override
    public void sendDraftButtons(DraftManager draftManager) {
        List<String> playerOrder = getDraftOrder(draftManager);
        String currentPlayerUserId = getCurrentPlayer(playerOrder);
        Player activePlayer = draftManager.getGame().getPlayer(currentPlayerUserId);
        draftManager.getGame().updateActivePlayer(activePlayer);
        PublicDraftInfoService.send(
                draftManager,
                playerOrder,
                currentPlayerUserId,
                getNextPlayer(playerOrder),
                List.of(getReprintDraftButton(draftManager)));
    }

    @Override
    public String applyDraftChoice(
            GenericInteractionCreateEvent event,
            DraftManager draftManager,
            String playerUserId,
            DraftChoice choice,
            CommandSource source) {
        List<String> playerOrder = getDraftOrder(draftManager);

        // Picks are made one player at a time, with all buttons visible.
        // Ensure this is the current player
        if (!playerUserId.equals(getCurrentPlayer(playerOrder))) {
            return DraftButtonService.USER_MISTAKE_PREFIX
                    + Texts.getBean()
                            .render(
                                    Msg.of("setup.draft.snake.wrongTurn"),
                                    Lang.of(draftManager.getGame()),
                                    draftManager.getGame());
        }
        // Ensure no one else has picked this choice
        if (!draftManager
                .getPlayersWithChoiceKey(choice.type(), choice.choiceKey())
                .isEmpty()) {
            return DraftButtonService.USER_MISTAKE_PREFIX
                    + Texts.getBean()
                            .render(
                                    Msg.of("setup.draft.snake.taken"),
                                    Lang.of(draftManager.getGame()),
                                    draftManager.getGame());
        }

        // Persist the choice in Player State.
        Map<DraftableType, List<DraftChoice>> playerChoices =
                draftManager.getPlayerStates().get(playerUserId).getPicks();
        playerChoices.computeIfAbsent(choice.type(), _ -> new ArrayList<>()).add(choice);

        // Send announcement of pick
        Player player = draftManager.getGame().getPlayer(playerUserId);
        StringBuilder sb = new StringBuilder();
        sb.append(player.getPing())
                .append(" "
                        + Texts.getBean()
                                .render(
                                        Msg.of("setup.draft.snake.picked"),
                                        Lang.of(draftManager.getGame()),
                                        draftManager.getGame())
                        + " ");
        if (source == CommandSource.DETERMINISTIC_PICK) {
            sb.append(Texts.getBean()
                            .render(
                                    Msg.of("setup.draft.snake.auto"),
                                    Lang.of(draftManager.getGame()),
                                    draftManager.getGame())
                    + " ");
        } else if (source == CommandSource.SLASH_COMMAND) {
            sb.append(Texts.getBean()
                            .render(
                                    Msg.of("setup.draft.snake.forced"),
                                    Lang.of(draftManager.getGame()),
                                    draftManager.getGame())
                    + " ");
        } else if (source == CommandSource.QUEUED_PICK) {
            sb.append(Texts.getBean()
                            .render(
                                    Msg.of("setup.draft.snake.queued"),
                                    Lang.of(draftManager.getGame()),
                                    draftManager.getGame())
                    + " ");
        }

        sb.append(DraftMessages.choice(draftManager.getGame(), choice)).append("!");
        MessageHelper.sendMessageToChannel(draftManager.getGame().getMainGameChannel(), sb.toString());

        // Move the draft to the next player
        advanceToNextPlayer(playerOrder);
        if (!playerUserId.equals(getCurrentPlayer(playerOrder))) {
            PublicSnakePickQueue.postOffer(draftManager, playerUserId, false);
        }

        // Delete buttons when they're picked.
        return DraftButtonService.DELETE_BUTTON;
    }

    @Override
    public void onDraftPickApplied(
            GenericInteractionCreateEvent event, DraftManager draftManager, DraftChoice choice, CommandSource source) {
        List<String> playerOrder = getDraftOrder(draftManager);
        String nextPlayerUserId = getCurrentPlayer(playerOrder);
        if (makeAutomaticPick(event, draftManager, nextPlayerUserId)) {
            return;
        }

        // It is time to update the draft display and ping the next player in line.
        PartialMapService.tryUpdateMap(draftManager, event, true);
        PublicDraftInfoService.edit(
                event,
                draftManager,
                playerOrder,
                nextPlayerUserId,
                getNextPlayer(playerOrder),
                source.isAutomatic() ? null : choice.type());
        PublicDraftInfoService.pingCurrentPlayer(
                draftManager, nextPlayerUserId, List.of(), List.of(), List.of(getReprintDraftButton(draftManager)));

        Player activePlayer = draftManager.getGame().getPlayer(nextPlayerUserId);
        draftManager.getGame().updateActivePlayer(activePlayer);
    }

    private boolean makeAutomaticPick(
            GenericInteractionCreateEvent event, DraftManager draftManager, String playerUserId) {
        String command = findDeterministicPick(draftManager, playerUserId);
        CommandSource source = CommandSource.DETERMINISTIC_PICK;
        if (command == null) {
            command = PublicSnakePickQueue.takeNextPick(draftManager, playerUserId);
            source = CommandSource.QUEUED_PICK;
        }
        if (command == null) {
            return false;
        }

        Game game = draftManager.getGame();
        String status = draftManager.routeCommand(event, game.getPlayer(playerUserId), command, source);
        if (!DraftButtonService.isError(status)) {
            return true;
        }
        BotLogger.warning(new LogOrigin(event, game), "Automatic draft pick `" + command + "` failed: " + status);
        return false;
    }

    private String findDeterministicPick(DraftManager draftManager, String playerUserId) {
        // Do automated picking when there's only deterministic picks.
        int simultaneousPicks = 1;
        // TODO: Support editing more than 1 draftable's buttons per button-press,
        // so that we can support multiple deterministic picks at once.
        // if (currentPlayerIndex == 0 && isReversing) simultaneousPicks = 2;
        // else if (currentPlayerIndex == playerOrder.size() - 1 && !isReversing) simultaneousPicks = 2;
        List<DraftChoice> totalPossiblePicks = new ArrayList<>();
        for (Draftable draftable : draftManager.getDraftables()) {
            List<DraftChoice> deterministicPicks =
                    draftable.getDeterministicPick(draftManager, playerUserId, simultaneousPicks);
            if (deterministicPicks == null) {
                return null;
            }

            totalPossiblePicks.addAll(deterministicPicks);
            if (totalPossiblePicks.size() > simultaneousPicks) break;
        }

        // If 1+ deterministic picks are found amongst the draftables, AND there are no more deterministic picks
        // than there are picks at this time, AND there are no non-deterministic picks available, apply the only
        // possible picks automatically.
        if (totalPossiblePicks.size() != simultaneousPicks) {
            return null;
        }
        DraftChoice forcedPick = totalPossiblePicks.getFirst();
        return draftManager.getDraftable(forcedPick.type()).makeCommandKey(forcedPick.choiceKey());
    }

    @Override
    public String save() {
        return currentPlayerIndex + SAVE_SEPARATOR + isReversing;
    }

    @Override
    public void load(String data) {
        String[] tokens = data.split(SAVE_SEPARATOR, 2);
        if (tokens.length != 2) {
            throw new IllegalArgumentException("Invalid data for PublicSnakeDraftOrchestrator: " + data);
        }
        currentPlayerIndex = Integer.parseInt(tokens[0]);
        isReversing = Boolean.parseBoolean(tokens[1]);
    }

    @Override
    public String savePlayerState(OrchestratorState state) {
        if (!(state instanceof State psdState)) {
            throw new IllegalArgumentException("Invalid state type for PublicSnakeDraftOrchestrator: "
                    + state.getClass().getSimpleName());
        }
        List<String> tokens = new ArrayList<>();
        tokens.add(String.valueOf(psdState.getOrderIndex()));
        tokens.addAll(psdState.getQueuedPicks());
        return String.join(SAVE_SEPARATOR, tokens);
    }

    @Override
    public OrchestratorState loadPlayerState(String data) {
        String[] tokens = data.split(SAVE_SEPARATOR);
        State state = new State();
        state.setOrderIndex(Integer.parseInt(tokens[0]));
        state.getQueuedPicks().addAll(Arrays.asList(tokens).subList(1, tokens.length));
        return state;
    }

    @Override
    public String validateState(DraftManager draftManager) {
        if (currentPlayerIndex < 0
                || currentPlayerIndex >= draftManager.getPlayerStates().size()) {
            return "Invalid 'current player' index: " + currentPlayerIndex
                    + ". Fix it with `/draft public_snake set_current_player`.";
        }
        // Ensure all players have a valid State, with unique and valid order indices.
        Set<Integer> distinctOrderIndices = new HashSet<>();
        for (Map.Entry<String, PlayerDraftState> entry :
                draftManager.getPlayerStates().entrySet()) {
            String playerUserId = entry.getKey();
            PlayerDraftState playerState = entry.getValue();
            OrchestratorState orchestratorState = playerState.getOrchestratorState();
            if (!(orchestratorState instanceof State state)) {
                return "Player " + playerUserId
                        + " has invalid draft state (missing or weird type). Try `/draft manage set_orchestrator public_snake` (this will reset the draft order).";
            }
            if (state.getOrderIndex() < 0
                    || state.getOrderIndex() >= draftManager.getPlayerStates().size()) {
                return "Player " + playerUserId + " has out of bounds order index: " + state.getOrderIndex()
                        + ". Fix it with `/draft public_snake set_order`.";
            }
            if (distinctOrderIndices.contains(state.getOrderIndex())) {
                return "Duplicate order index found: " + state.getOrderIndex()
                        + ". Fix it with `/draft public_snake set_order`.";
            }
            distinctOrderIndices.add(state.getOrderIndex());
        }
        if (distinctOrderIndices.size() != draftManager.getPlayerStates().size()) {
            return "Player order indices are not unique. Fix it with `/draft public_snake set_order`.";
        }

        return null;
    }

    @Override
    public String getButtonPrefix() {
        return BUTTON_PREFIX;
    }

    private Button getReprintDraftButton(DraftManager draftManager) {
        return Buttons.gray(
                DraftButtonService.DRAFT_BUTTON_SERVICE_PREFIX + getButtonPrefix() + "reprintdraft",
                Msg.of("setup.draft.reprint.button"),
                Lang.of(draftManager.getGame()));
    }

    @Override
    public String handleCustomButtonPress(
            GenericInteractionCreateEvent event, DraftManager draftManager, String playerUserId, String buttonId) {

        if ("reprintdraft".equals(buttonId)) {
            List<String> playerOrder = getDraftOrder(draftManager);
            PublicDraftInfoService.send(
                    draftManager,
                    playerOrder,
                    getCurrentPlayer(playerOrder),
                    getNextPlayer(playerOrder),
                    List.of(getReprintDraftButton(draftManager)));
            return null;
        }
        if (buttonId.startsWith(PublicSnakePickQueue.QUEUE_ACTION)) {
            String command = buttonId.substring(PublicSnakePickQueue.QUEUE_ACTION.length());
            String currentPlayerUserId = getCurrentPlayer(getDraftOrder(draftManager));
            return updateQueue(
                    draftManager,
                    playerUserId,
                    PublicSnakePickQueue.queuePick(draftManager, playerUserId, currentPlayerUserId, command));
        }
        if (PublicSnakePickQueue.CLEAR_QUEUE_ACTION.equals(buttonId)) {
            return updateQueue(draftManager, playerUserId, PublicSnakePickQueue.clearQueue(draftManager, playerUserId));
        }

        return "Unknown button action: " + buttonId;
    }

    private static String updateQueue(DraftManager draftManager, String playerUserId, String queueError) {
        if (queueError == null) {
            PublicSnakePickQueue.postOffer(draftManager, playerUserId, false);
        }
        return queueError;
    }

    @Override
    public void onDraftStart(DraftManager draftManager) {
        postOffersToWaitingPlayers(draftManager, true);
    }

    @Override
    public void onUndoDuringDraft(DraftManager draftManager) {
        PublicSnakePickQueue.removeOffers(draftManager, getCurrentPlayer(getDraftOrder(draftManager)));
        postOffersToWaitingPlayers(draftManager, false);
    }

    private void postOffersToWaitingPlayers(DraftManager draftManager, boolean ping) {
        String currentPlayerUserId = getCurrentPlayer(getDraftOrder(draftManager));
        for (String playerUserId : draftManager.getPlayerStates().keySet()) {
            if (!playerUserId.equals(currentPlayerUserId)) {
                PublicSnakePickQueue.postOffer(draftManager, playerUserId, ping);
            }
        }
    }

    @Override
    public void onDraftEnd(DraftManager draftManager) {
        for (String playerUserId : draftManager.getPlayerStates().keySet()) {
            PublicSnakePickQueue.removeOffers(draftManager, playerUserId);
        }
    }

    @Override
    public String whatsStoppingDraftEnd(DraftManager draftManager) {
        // This draft mode doesn't impose any additional requirements beyond what the
        // draftables require.
        return null;
    }

    @Override
    public Consumer<Player> setupPlayer(
            DraftManager draftManager, String playerUserId, PlayerSetupState playerSetupState) {
        // This draft mode doesn't do any player setup itself, the draftables handle
        // everything.
        return null;
    }

    @Override
    public String applySetupMenuChoices(GenericInteractionCreateEvent event, SettingsMenu menu) {
        if (!(menu instanceof DraftSystemSettings draftSystemSettings)) {
            return "Error: Could not find parent draft system settings.";
        }
        Game game = draftSystemSettings.getGame();
        if (game == null) {
            return "Error: Could not find game instance.";
        }
        PublicSnakeDraftSettings snakeSettings = draftSystemSettings.getPublicSnakeDraftSettings();
        if (snakeSettings.getPresetDraftOrder().isVal()) {
            List<String> presetOrder = snakeSettings.getOrderedPlayerIds();
            if (presetOrder == null
                    || presetOrder.size()
                            != draftSystemSettings.getPlayerUserIds().size()) {
                return "Error: Preset draft order is enabled, but the order is incomplete.";
            }

            initialize(game.getDraftManager(), presetOrder);
        } else {
            initialize(game.getDraftManager(), null);
        }

        return null;
    }

    public static List<String> getDraftOrder(DraftManager draftManager) {
        List<String> playerOrder = new ArrayList<>();
        int numPlayers = draftManager.getPlayerStates().size();
        for (int i = 0; i < numPlayers; i++) {
            for (String playerUserId : draftManager.getPlayerStates().keySet()) {
                State orchestratorState =
                        (State) draftManager.getPlayerStates().get(playerUserId).getOrchestratorState();
                if (orchestratorState.getOrderIndex() == i) {
                    playerOrder.add(playerUserId);
                    break;
                }
            }
        }
        return playerOrder;
    }

    private String getCurrentPlayer(List<String> playerOrder) {
        return playerOrder.get(currentPlayerIndex);
    }

    private String getNextPlayer(List<String> playerOrder) {
        int nextIndex = currentPlayerIndex + (isReversing ? -1 : 1);
        if (nextIndex < 0 || nextIndex >= playerOrder.size()) {
            // When you get to an end of the snake, the next player is the current player
            // repeated.
            return playerOrder.get(currentPlayerIndex);
        }

        return playerOrder.get(nextIndex);
    }

    private void advanceToNextPlayer(List<String> playerOrder) {
        currentPlayerIndex += isReversing ? -1 : 1;
        if (currentPlayerIndex < 0) {
            currentPlayerIndex = 0;
            isReversing = false;
        } else if (currentPlayerIndex >= playerOrder.size()) {
            currentPlayerIndex = playerOrder.size() - 1;
            isReversing = true;
        }
    }
}
