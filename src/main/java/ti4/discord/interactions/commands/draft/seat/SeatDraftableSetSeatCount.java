package ti4.discord.interactions.commands.draft.seat;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.draft.draftables.SeatDraftable;

class SeatDraftableSetSeatCount extends GameStateSubcommand {

    protected SeatDraftableSetSeatCount() {
        super(Constants.DRAFT_SEAT_SET_SEAT_COUNT, "Set the number of seats in the draft", true, false);
        addOption(OptionType.INTEGER, Constants.SEAT_COUNT_OPTION, "The number of seats to set", true, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        SeatDraftable draftable = SeatDraftableGroup.getDraftable(getGame());
        if (draftable == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.seatRequired"), Lang.of(getGame()), getGame()));
            return;
        }
        int numSeats = event.getOption(Constants.SEAT_COUNT_OPTION).getAsInt();
        draftable.setNumSeats(numSeats);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("setup.seatDraftableSetSeatCount.setNumberSeatsDraft")
                                        .with("draftable", String.valueOf(draftable.getNumSeats())),
                                Lang.of(getGame()),
                                getGame()));
        draftable.validateState(getGame().getDraftManager());
    }
}
