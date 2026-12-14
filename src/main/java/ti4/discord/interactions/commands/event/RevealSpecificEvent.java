package ti4.discord.interactions.commands.event;

import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.EventModel;
import ti4.model.Mapper;

class RevealSpecificEvent extends GameStateSubcommand {

    public RevealSpecificEvent() {
        super(Constants.REVEAL_SPECIFIC, "Reveal a specific Event by ID", true, false);
        addOptions(new OptionData(OptionType.STRING, Constants.EVENT_ID, "Event ID (text ID found in /search events)")
                .setRequired(true)
                .setAutoComplete(true));
        addOption(OptionType.BOOLEAN, Constants.FORCE, "Force reveal the Event (even if it's not in the deck)");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String eventID = event.getOption(Constants.EVENT_ID, "", OptionMapping::getAsString);
        if (!Mapper.isValidEvent(eventID)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.revealSpecificEvent.noSuchEventIdFound"),
                                    Lang.of(getGame()),
                                    getGame()));
            return;
        }

        Game game = getGame();
        boolean force = event.getOption(Constants.FORCE, Boolean.FALSE, OptionMapping::getAsBoolean);
        if (!game.revealEvent(eventID, force)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Texts.getBean().render(Msg.of("common.game.eventRetry"), Lang.of(game), game));
            return;
        }

        revealEvent(event, event.getChannel(), eventID);
    }

    private static void revealEvent(GenericInteractionCreateEvent event, MessageChannel channel, String eventID) {
        EventModel eventModel = Mapper.getEvent(eventID);
        if (eventModel != null) {
            channel.sendMessageEmbeds(eventModel.getRepresentationEmbed(false, null, Lang.of(event, null)))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        } else {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.revealSpecificEvent.somethingWentWrong"),
                                    Lang.of(event, null),
                                    null));
        }
    }
}
