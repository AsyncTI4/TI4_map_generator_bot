package ti4.service.draft.orchestrators;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.draft.DraftButtonService;
import ti4.service.draft.DraftChoice;
import ti4.service.draft.DraftManager;
import ti4.service.draft.DraftMessages;
import ti4.service.draft.Draftable;
import ti4.service.draft.PlayerDraftState;

@UtilityClass
class PublicSnakePickQueue {
    static final String QUEUE_ACTION = "queue_";
    static final String CLEAR_QUEUE_ACTION = "clearqueue";

    private static final String ORCHESTRATOR_BUTTON_PREFIX =
            DraftButtonService.DRAFT_BUTTON_SERVICE_PREFIX + PublicSnakeDraftOrchestrator.BUTTON_PREFIX;
    private static final String QUEUE_BUTTON_PREFIX = ORCHESTRATOR_BUTTON_PREFIX + QUEUE_ACTION;
    private static final String CLEAR_QUEUE_BUTTON_ID = ORCHESTRATOR_BUTTON_PREFIX + CLEAR_QUEUE_ACTION;
    private static final int OFFER_HISTORY_DEPTH = 50;
    private static final long OFFER_SEND_TIMEOUT_SECONDS = 10;
    private static final Map<String, CompletableFuture<Void>> OFFER_UPDATES = new ConcurrentHashMap<>();

    String queuePick(DraftManager draftManager, String playerUserId, String currentPlayerUserId, String command) {
        String blocked = whyQueueIsLocked(draftManager, playerUserId, currentPlayerUserId);
        if (blocked != null) {
            return DraftButtonService.USER_MISTAKE_PREFIX + blocked;
        }
        List<String> queue = getQueue(draftManager, playerUserId);
        if (queue.contains(command)) {
            return DraftButtonService.USER_MISTAKE_PREFIX
                    + Texts.getBean()
                            .render(
                                    Msg.of("setup.draft.queue.duplicate"),
                                    Lang.of(draftManager.getGame()),
                                    draftManager.getGame());
        }
        DraftChoice choice = draftManager.findDraftChoice(command);
        if (choice == null) {
            return DraftButtonService.USER_MISTAKE_PREFIX
                    + Texts.getBean()
                            .render(
                                    Msg.of("setup.draft.queue.invalid"),
                                    Lang.of(draftManager.getGame()),
                                    draftManager.getGame());
        }
        String unavailable = whyUnavailable(draftManager, playerUserId, choice);
        if (unavailable != null) {
            return DraftButtonService.USER_MISTAKE_PREFIX + unavailable;
        }
        queue.add(command);
        return null;
    }

    String clearQueue(DraftManager draftManager, String playerUserId) {
        String blocked = whyQueueIsLocked(draftManager, playerUserId, null);
        if (blocked != null) {
            return DraftButtonService.USER_MISTAKE_PREFIX + blocked;
        }
        getQueue(draftManager, playerUserId).clear();
        return null;
    }

    String takeNextPick(DraftManager draftManager, String playerUserId) {
        List<String> queue = getQueue(draftManager, playerUserId);
        if (queue == null) {
            return null;
        }
        while (!queue.isEmpty()) {
            String command = queue.removeFirst();
            if (isAvailable(draftManager, playerUserId, command)) {
                return command;
            }
        }
        return null;
    }

    boolean hasAvailablePick(DraftManager draftManager, String playerUserId) {
        List<String> queue = getQueue(draftManager, playerUserId);
        return queue != null && queue.stream().anyMatch(command -> isAvailable(draftManager, playerUserId, command));
    }

    List<DraftChoice> getQueueableChoices(DraftManager draftManager, String playerUserId) {
        List<String> queue = getQueue(draftManager, playerUserId);
        List<DraftChoice> choices = new ArrayList<>();
        if (queue == null) {
            return choices;
        }
        for (Draftable draftable : draftManager.getDraftables()) {
            for (DraftChoice choice : draftable.getAllDraftChoices()) {
                if (!queue.contains(draftable.makeCommandKey(choice.choiceKey()))
                        && whyUnavailable(draftManager, playerUserId, choice) == null) {
                    choices.add(choice);
                }
            }
        }
        return choices;
    }

    String queueButtonId(DraftManager draftManager, DraftChoice choice) {
        return QUEUE_BUTTON_PREFIX + commandFor(draftManager, choice);
    }

    void postOffer(DraftManager draftManager, String playerUserId, boolean ping) {
        Player player = draftManager.getGame().getPlayer(playerUserId);
        List<String> queue = getQueue(draftManager, playerUserId);
        if (player == null || queue == null) {
            return;
        }
        queue.removeIf(command -> !isAvailable(draftManager, playerUserId, command));

        List<Button> buttons = new ArrayList<>();
        for (DraftChoice choice : getQueueableChoices(draftManager, playerUserId)) {
            buttons.add(DraftMessages.choiceButton(draftManager.getGame(), choice)
                    .withCustomId(queueButtonId(draftManager, choice)));
        }
        if (!queue.isEmpty()) {
            buttons.add(Buttons.red(
                    CLEAR_QUEUE_BUTTON_ID, Msg.of("setup.draft.queue.clear.button"), Lang.of(draftManager.getGame())));
        }
        ThreadChannel thread = buttons.isEmpty() ? player.getExistingCardsInfoThread() : player.getCardsInfoThread();
        if (thread == null) {
            return;
        }
        String message = buttons.isEmpty() ? null : describeQueue(draftManager, player, queue, ping);
        replaceOffers(thread, message, buttons);
    }

    void removeOffers(DraftManager draftManager, String playerUserId) {
        Player player = draftManager.getGame().getPlayer(playerUserId);
        if (player != null) {
            replaceOffers(player.getExistingCardsInfoThread(), null, List.of());
        }
    }

    private String whyQueueIsLocked(DraftManager draftManager, String playerUserId, String currentPlayerUserId) {
        if (getQueue(draftManager, playerUserId) == null) {
            return Texts.getBean()
                    .render(
                            Msg.of("setup.draft.queue.outside"),
                            Lang.of(draftManager.getGame()),
                            draftManager.getGame());
        }
        if (draftManager.whatsStoppingDraftEnd() == null) {
            return Texts.getBean()
                    .render(Msg.of("setup.draft.queue.ended"), Lang.of(draftManager.getGame()), draftManager.getGame());
        }
        if (playerUserId.equals(currentPlayerUserId)) {
            return Texts.getBean()
                    .render(Msg.of("setup.draft.queue.now"), Lang.of(draftManager.getGame()), draftManager.getGame());
        }
        return null;
    }

    private boolean isAvailable(DraftManager draftManager, String playerUserId, String command) {
        DraftChoice choice = draftManager.findDraftChoice(command);
        return choice != null && whyUnavailable(draftManager, playerUserId, choice) == null;
    }

    private String whyUnavailable(DraftManager draftManager, String playerUserId, DraftChoice choice) {
        if (!draftManager
                .getPlayersWithChoiceKey(choice.type(), choice.choiceKey())
                .isEmpty()) {
            return Texts.getBean()
                    .render(Msg.of("setup.draft.queue.taken"), Lang.of(draftManager.getGame()), draftManager.getGame());
        }
        String invalid =
                draftManager.getDraftable(choice.type()).isValidDraftChoice(draftManager, playerUserId, choice);
        return StringUtils.removeStart(invalid, DraftButtonService.USER_MISTAKE_PREFIX);
    }

    private String commandFor(DraftManager draftManager, DraftChoice choice) {
        return draftManager.getDraftable(choice.type()).makeCommandKey(choice.choiceKey());
    }

    private List<String> getQueue(DraftManager draftManager, String playerUserId) {
        PlayerDraftState playerState = draftManager.getPlayerStates().get(playerUserId);
        if (playerState == null
                || !(playerState.getOrchestratorState() instanceof PublicSnakeDraftOrchestrator.State state)) {
            return null;
        }
        return state.getQueuedPicks();
    }

    private String describeQueue(DraftManager draftManager, Player player, List<String> queue, boolean ping) {
        StringBuilder sb = new StringBuilder(ping ? player.getRepresentation() : player.getRepresentationNoPing());
        sb.append(Texts.getBean()
                .render(Msg.of("setup.draft.queue.offer"), Lang.of(draftManager.getGame()), draftManager.getGame()));
        if (queue.isEmpty()) {
            sb.append(Texts.getBean()
                    .render(
                            Msg.of("setup.draft.queue.empty"),
                            Lang.of(draftManager.getGame()),
                            draftManager.getGame()));
            return sb.toString();
        }
        sb.append(Texts.getBean()
                .render(Msg.of("setup.draft.queue.title"), Lang.of(draftManager.getGame()), draftManager.getGame()));
        int position = 1;
        for (String command : queue) {
            sb.append("\n").append(position++).append(". ");
            sb.append(DraftMessages.choice(draftManager.getGame(), draftManager.findDraftChoice(command)));
        }
        return sb.toString();
    }

    void replaceOffers(ThreadChannel thread, String message, List<Button> buttons) {
        if (thread == null) {
            return;
        }
        String threadId = thread.getId();
        CompletableFuture<Void> update = OFFER_UPDATES.compute(
                threadId,
                (_, previous) -> Objects.requireNonNullElse(previous, CompletableFuture.<Void>completedFuture(null))
                        .exceptionally(_ -> null)
                        .thenCompose(_ -> replaceOffersNow(thread, message, buttons)));
        update.whenComplete((_, _) -> OFFER_UPDATES.remove(threadId, update));
    }

    private CompletableFuture<Void> replaceOffersNow(ThreadChannel thread, String message, List<Button> buttons) {
        return thread.getHistory()
                .retrievePast(OFFER_HISTORY_DEPTH)
                .submit()
                .exceptionally(error -> {
                    BotLogger.catchRestError(error);
                    return List.of();
                })
                .thenCompose(PublicSnakePickQueue::deleteOffers)
                .thenCompose(_ -> sendOffer(thread, message, buttons));
    }

    private CompletableFuture<Void> deleteOffers(List<Message> history) {
        return CompletableFuture.allOf(history.stream()
                .filter(PublicSnakePickQueue::isOffer)
                .map(offer -> offer.delete().submit().exceptionally(error -> {
                    BotLogger.catchRestError(error);
                    return null;
                }))
                .toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<Void> sendOffer(ThreadChannel thread, String message, List<Button> buttons) {
        CompletableFuture<Void> sent = new CompletableFuture<>();
        if (message == null) {
            sent.complete(null);
            return sent;
        }
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                thread, message, null, buttons, _ -> sent.complete(null));
        return sent.completeOnTimeout(null, OFFER_SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private boolean isOffer(Message message) {
        return message.getAuthor().getId().equals(JdaService.getBotId())
                && message.getComponentTree().findAll(Button.class).stream()
                        .map(Button::getCustomId)
                        .anyMatch(id ->
                                id != null && (id.startsWith(QUEUE_BUTTON_PREFIX) || CLEAR_QUEUE_BUTTON_ID.equals(id)));
    }
}
