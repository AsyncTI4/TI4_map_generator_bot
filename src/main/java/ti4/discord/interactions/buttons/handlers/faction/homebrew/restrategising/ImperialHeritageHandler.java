package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tech.PlayerTechService;

@UtilityClass
public class ImperialHeritageHandler {
    public static boolean hasLegendaryAbility(Player player) {
        Game game = player.getGame();
        return game != null
                && player.hasTech("reswiny")
                && player.getPlanets().stream()
                        .map(game::getUnitHolderFromPlanet)
                        .anyMatch(planet -> planet != null && planet.getLegendaryAbilityName() != null);
    }

    public static void offer(Player player, String planetName) {
        Game game = player.getGame();
        if (game == null || !player.hasTechReady("reswiny")) return;
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        if (planet == null || planet.getLegendaryAbilityName() == null) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", you may exhaust _Imperial Heritage_ to ready "
                        + planet.getLegendaryAbilityName() + ".",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "imperialHeritage_" + planetName,
                                "Use Imperial Heritage",
                                FactionEmojis.Winnu),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    @ButtonHandler("imperialHeritage_")
    public static void use(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planet = buttonID.substring("imperialHeritage_".length());
        if (!player.hasTechReady("reswiny")
                || !player.getPlanets().contains(planet)
                || !player.getExhaustedPlanetsAbilities().contains(planet)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        PlayerTechService.exhaustTechAndResolve(event, game, player, "reswiny_" + planet);
        ButtonHelper.deleteMessage(event);
    }

    public static void ready(Game game, Player player, String planetName) {
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        if (planet == null
                || !player.getPlanets().contains(planetName)
                || !player.getExhaustedPlanetsAbilities().contains(planetName)) return;
        player.refreshPlanetAbility(planetName);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " readied _" + planet.getLegendaryAbilityName()
                        + "_ using _Imperial Heritage_.");
    }
}
