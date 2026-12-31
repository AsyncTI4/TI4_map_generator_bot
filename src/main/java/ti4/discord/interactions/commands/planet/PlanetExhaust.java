package ti4.discord.interactions.commands.planet;

import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.DiscordantStarsHelper;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

public class PlanetExhaust extends PlanetAddRemove {

    public PlanetExhaust() {
        super(Constants.PLANET_EXHAUST, "Exhaust Planet");
    }

    @Override
    public void doAction(GenericInteractionCreateEvent event, Player player, String planet, Game game) {
        doAction(player, planet, game);
    }

    public static void doAction(Player player, String planet, Game game) {
        doAction(player, planet, game, true);
    }

    public static void doAction(Player player, String planet, Game game, boolean triggerOlradin) {
        if (!player.getPlanets().contains(planet)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("planet.planets.notOwned")
                            .withPlayer(player)
                            .with("planet", Helper.getPlanetName(planet, Lang.of(game)))
                            .build(game));
        }
        if (!player.hasPlanetReady(planet)) return;
        if (triggerOlradin) {
            DiscordantStarsHelper.handleOlradinPoliciesWhenExhaustingPlanets(game, player, planet);
        }
        player.exhaustPlanet(planet);
    }
}
