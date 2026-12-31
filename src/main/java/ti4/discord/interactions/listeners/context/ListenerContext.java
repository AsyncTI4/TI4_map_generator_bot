package ti4.discord.interactions.listeners.context;

import java.util.Collections;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.interactions.Interaction;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.apache.commons.lang3.function.Consumers;
import ti4.contest.replay.buttons.CombatDoubleOrBustButtonIds;
import ti4.contest.replay.buttons.CombatSideBetButtonIds;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaAbilityHandler;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.routing.ComponentIdEnvelope;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.metadata.AutoPingMetadataManager;
import ti4.service.event.EventAuditService;
import ti4.service.franken.AuctionFrankenDraftService;
import ti4.service.game.GameNameService;
import ti4.service.map.PlayerAreaPreview;
import ti4.service.megagame.MegagameGmAccess;
import ti4.service.testbed.TestBedService;
import ti4.service.tournament.TournamentSetupAccess;
import ti4.settings.users.UserSettingsManager;

@Getter
public abstract class ListenerContext {

    private final long creationStartTime;
    private final long creationEndTime;
    protected boolean contextIsValid = true;
    protected final ComponentIdEnvelope envelope;
    protected final Game game;
    protected Player player;
    protected MessageChannel privateChannel, mainGameChannel;
    final GenericInteractionCreateEvent event;

    @Setter
    protected boolean shouldSave = true;

    public abstract GenericInteractionCreateEvent getEvent();

    protected abstract String getContextType();

    public boolean isValid() {
        return contextIsValid;
    }

    public String getComponentID() {
        return envelope.handlerId();
    }

    public String getOrigComponentID() {
        return envelope.rawId();
    }

    private boolean allowsNonPlayerInteraction() {
        String componentID = getComponentID();
        return "showGameAgain".equalsIgnoreCase(componentID)
                || (componentID != null && componentID.contains("refreshViewOfSystem"))
                || componentID.startsWith(PlayerAreaPreview.BUTTON_PREFIX)
                || (AuctionFrankenDraftService.ACTION_PREFIX + ";showDrafted").equals(componentID)
                || AuctionFrankenDraftService.REFRESH_BUTTON.equals(componentID)
                || componentID.startsWith(CombatSideBetButtonIds.PREFIX)
                || componentID.startsWith(CombatDoubleOrBustButtonIds.PREFIX)
                || MegagameGmAccess.allowsSeatlessGm(game, event.getMember(), componentID)
                || TournamentSetupAccess.allowsSeatlessAdmin(game, event.getMember(), componentID);
    }

    ListenerContext(GenericInteractionCreateEvent event, String compID) {
        creationStartTime = System.currentTimeMillis();

        this.event = event;
        envelope = ComponentIdEnvelope.decode(compID);

        String gameName = GameNameService.getGameNameFromChannel(event);
        game = GameManager.isValid(gameName)
                ? GameManager.getManagedGame(gameName).getGame()
                : null;
        player = null;
        privateChannel = event.getMessageChannel();
        mainGameChannel = event.getMessageChannel();

        if (game != null) {
            String userID = event.getUser().getId();
            Player clickerPlayer = CommandHelper.getPlayerFromGame(game, event.getMember(), userID);
            player = TestBedService.resolveActingPlayerForComponent(game, event, clickerPlayer);
            if (player != null && player != clickerPlayer && !TestBedService.isPanelComponent(compID)) {
                TestBedService.logActingAs(game, event.getUser().getName(), player, getContextType() + " " + compID);
            }

            if (player == null && !allowsNonPlayerInteraction()) {
                String message = Msg.of("common.interaction.outside")
                        .with("user", event.getUser().getAsMention())
                        .build(game);
                if (event instanceof IReplyCallback replyCallback) {
                    if (replyCallback.isAcknowledged()) {
                        replyCallback
                                .getHook()
                                .sendMessage(message)
                                .setEphemeral(true)
                                .queue(Consumers.nop(), BotLogger::catchRestError);
                    } else {
                        replyCallback
                                .reply(message)
                                .setEphemeral(true)
                                .queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                } else {
                    event.getMessageChannel().sendMessage(message).queue(Consumers.nop(), BotLogger::catchRestError);
                }
                contextIsValid = false;
                creationEndTime = System.currentTimeMillis();
                return;
            }

            if ("button".equals(getContextType())) {
                game.increaseButtonPressCount();
            }

            if (game.isFowMode()) {
                if (player != null && player.isRealPlayer() && player.getPrivateChannel() == null) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Msg.of("common.interaction.private").build(game));
                    privateChannel = null;
                } else if (player != null) {
                    privateChannel = player.getPrivateChannel();
                }
            }

            if (game.getMainGameChannel() != null) {
                mainGameChannel = game.getMainGameChannel();
            }

            if (envelope.spoofedFaction() != null) {
                player = game.getPlayerFromColorOrFaction(envelope.spoofedFaction());
            }

            if (player != null
                    && game.getActivePlayerID() != null
                    && player.getUserID().equalsIgnoreCase(game.getActivePlayerID())) {
                AutoPingMetadataManager.delayPing(gameName);
            }
        }

        if (!isPressedByOwner()) {
            handlePlayerHittingButtonTheyDoNotOwn(getEvent());
            contextIsValid = false;
            creationEndTime = System.currentTimeMillis();
            return;
        }

        creationEndTime = System.currentTimeMillis();
    }

    private boolean isPressedByOwner() {
        String owner = envelope.ownerFaction();
        if (owner == null || player == null) return true;
        String presser = player.getFaction();
        return owner.equals(presser)
                || ("firmament".equals(owner) && presser.contains("obsidian"))
                || hasGrantedHolderAccess(owner);
    }

    private boolean hasGrantedHolderAccess(String holderFaction) {
        if (!(getEvent() instanceof GenericComponentInteractionCreateEvent componentEvent)) return false;
        return OnyxxaAbilityHandler.hasGrantedHolderAccess(game, componentEvent.getMessage(), player, holderFaction);
    }

    private void handlePlayerHittingButtonTheyDoNotOwn(Interaction event) {
        var userSettings = UserSettingsManager.get(player.getUserID());
        Boolean prefersEphemeral = userSettings.getPrefersWrongButtonEphemeral();
        boolean shouldAskPreference = prefersEphemeral == null;
        boolean sendEphemeral = prefersEphemeral == null || prefersEphemeral;
        String message = Msg.of("common.interaction.wrong")
                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                .build(game);
        List<Button> buttons = Collections.emptyList();
        if (shouldAskPreference) {
            message += Msg.of("common.interaction.preference").build(game);
            buttons = List.of(
                    Buttons.green("wrongButtonEphemeral_true", Msg.of("common.yes.button"), Lang.of(game)),
                    Buttons.red("wrongButtonEphemeral_false", Msg.of("common.no.button"), Lang.of(game)));
        }
        if (event instanceof IReplyCallback replyCallback) {
            if (replyCallback.isAcknowledged()) {
                var messageAction = replyCallback.getHook().sendMessage(message).setEphemeral(sendEphemeral);
                if (shouldAskPreference) {
                    messageAction.setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons));
                }
                messageAction.queue(Consumers.nop(), BotLogger::catchRestError);
            } else {
                var replyAction = replyCallback.reply(message).setEphemeral(sendEphemeral);
                if (shouldAskPreference) {
                    replyAction.setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons));
                }
                replyAction.queue(Consumers.nop(), BotLogger::catchRestError);
            }
        } else {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
        }
    }

    public void save() {
        if (!shouldSave) return;
        if (game != null) {
            GameManager.save(game, EventAuditService.getReason(getEvent()));
        }
    }
}
