package ti4.service.franken;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Player;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.GenericCardModel;
import ti4.model.Mapper;

@UtilityClass
public class FrankenPlotService {

    public static void addPlot(GenericInteractionCreateEvent event, Player player, String itemID) {
        player.setPlotCard(itemID);
        GenericCardModel model = Mapper.getPlot(itemID);
        String msg = Msg.of("setup.frankenPlot.addedPlotCard")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("name", model.getNameRepresentation(Lang.of(player)))
                .build(player);
        MessageHelper.sendEphemeralMessageToEventChannel(event, msg);
    }

    public static void removePlot(GenericInteractionCreateEvent event, Player player, String itemID) {
        player.getPlotCardsRaw().remove(itemID);
        player.removePlotCardFaction(itemID);
        GenericCardModel model = Mapper.getPlot(itemID);
        String msg = Msg.of("setup.frankenPlot.removedPlotCard")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("name", model.getNameRepresentation(Lang.of(player)))
                .build(player);
        MessageHelper.sendEphemeralMessageToEventChannel(event, msg);
    }
}
