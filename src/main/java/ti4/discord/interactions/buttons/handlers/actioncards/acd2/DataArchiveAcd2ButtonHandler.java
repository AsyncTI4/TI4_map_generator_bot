package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

@UtilityClass
class DataArchiveAcd2ButtonHandler {

    @ButtonHandler("resolveDataArchive")
    public static void resolveDataArchive(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = ButtonHelper.getButtonsToExploreAllPlanets(player, game, true);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.dataArchiveAcd2.explorePlanet1").withPlayer(player).build(game),
                buttons);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.dataArchiveAcd2.explorePlanet2").withPlayer(player).build(game),
                buttons);
        if (game.getPhaseOfGame().toLowerCase().contains("agenda")) {
            for (String planet : player.getPlanets()) {
                player.exhaustPlanet(planet);
            }
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("planet.planets.exhaustedAll")
                            .withPlayer(player, PlayerForm.FACTION_EMOJI)
                            .build(game));
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
