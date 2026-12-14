package ti4.discord.interactions.commands.draft.seat;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.MapTemplateModel;
import ti4.model.Mapper;
import ti4.service.draft.draftables.SeatDraftable;

class SeatDraftableSetSeatsForMapTemplate extends GameStateSubcommand {

    protected SeatDraftableSetSeatsForMapTemplate() {
        super(Constants.DRAFT_SEAT_SET_FOR_MAP, "Set the number of seats based on a map template", true, false);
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
        String mapTemplateId = getGame().getMapTemplateID();
        if (mapTemplateId == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.template"), Lang.of(getGame()), getGame()));
            return;
        }
        MapTemplateModel mapTemplate = Mapper.getMapTemplate(mapTemplateId);
        if (mapTemplate == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.seatDraftableSetSeatsForMapTemplate.unknownMapTemplate")
                                            .with("mapTemplateId", String.valueOf(mapTemplateId)),
                                    Lang.of(getGame()),
                                    getGame()));
            return;
        }
        int numSeats = mapTemplate.getPlayerCount();
        draftable.setNumSeats(numSeats);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("setup.seatDraftableSetSeatsForMapTemplate.setNumberSeatsDraftBased")
                                        .with("draftable", String.valueOf(draftable.getNumSeats()))
                                        .with("mapTemplate", String.valueOf(mapTemplate.getAlias())),
                                Lang.of(getGame()),
                                getGame()));
        draftable.validateState(getGame().getDraftManager());
    }
}
