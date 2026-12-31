package ti4.discord.interactions.commands.event;

import java.util.Map;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.EmbedMessages;
import ti4.message.MessageHelper;
import ti4.model.EventModel;
import ti4.model.Mapper;

class PlayEvent extends GameStateSubcommand {

    public PlayEvent() {
        super(Constants.EVENT_PLAY, "Play an event from your hand", true, true);
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.EVENT_ID,
                        "Event Card ID, which is found between (), or name/part of name")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String eventIDOption = StringUtils.substringBefore(
                event.getOption(Constants.EVENT_ID, "", OptionMapping::getAsString)
                        .toLowerCase(),
                " ");
        int eventNumericalID;
        try {
            eventNumericalID = Integer.parseInt(eventIDOption);
        } catch (Exception e) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("homebrew.playEvent.eventIdMustBeNumeric").build(getGame()));
            return;
        }

        Player player = getPlayer();
        if (!player.getEvents().containsValue(eventNumericalID)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("homebrew.playEvent.playerDoesNotEventHand")
                            .with("eventNumericalID", String.valueOf(eventNumericalID))
                            .build(getGame()));
            return;
        }

        int numericID = eventNumericalID;
        String eventID = player.getEvents().entrySet().stream()
                .filter(e -> numericID == e.getValue())
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        EventModel eventModel = Mapper.getEvent(eventID);
        if (eventModel == null) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("homebrew.playEvent.eventIdCouldNotBe")
                            .with("eventID", String.valueOf(eventID))
                            .build(getGame()));
            return;
        }

        playEventFromHand(event, getGame(), player, eventModel);
    }

    private static void playEventFromHand(
            GenericInteractionCreateEvent event, Game game, Player player, EventModel eventModel) {
        game.discardEvent(eventModel.getAlias());
        player.removeEvent(eventModel.getAlias());

        EmbedMessages.create(game.getActionsChannel(), eventModel.getRepresentationEmbed(false, null, Lang.of(game)))
                .queue(Consumers.nop(), BotLogger::catchRestError);

        Integer discardedEventNumericalID = game.getDiscardedEvents().get(eventModel.getAlias());

        if (eventModel.staysInPlay()) {
            game.addEventInEffect(discardedEventNumericalID);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.playEvent.eventNowEffect")
                            .with("eventModel", String.valueOf(eventModel.getAlias()))
                            .build(game));
        }
    }
}
