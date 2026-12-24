package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.List;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.planet.PlanetService;
import ti4.service.unit.AddUnitService;

@UtilityClass
class LiberationAcd2ButtonHandler {

    @ButtonHandler("resolveLiberation")
    public static void resolveLiberation(Player player, Game game, ButtonInteractionEvent event) {
        Tile activeSystem = game.getTileByPosition(game.getCurrentActiveSystem());
        Stream<String> liberationPlanets = activeSystem == null
                ? player.getPlanets().stream()
                : activeSystem.getPlanetUnitHolders().stream().map(Planet::getName);
        List<Button> buttons = liberationPlanets
                .map(planet ->
                        Buttons.green("resolveLiberationStep2_" + planet, Helper.getPlanetRepresentation(planet, game)))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " has no planets to target with _Liberation_.");
            ButtonHelper.deleteMessage(event);
            return;
        }

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose the planet you just gained for _Liberation_.",
                buttons);
    }

    @ButtonHandler("resolveLiberationStep2_")
    public static void resolveLiberationStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.replace("resolveLiberationStep2_", "");
        Tile tile = game.getTileFromPlanet(planet);
        if (tile == null || !player.hasPlanet(planet)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Msg.of("ac.effect.planet").with("card", "_Liberation_"), game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        AddUnitService.addUnits(event, tile, game, player.getColor(), "2 inf " + planet);
        PlanetService.refreshPlanet(player, planet);

        List<Button> buttons = ButtonHelper.getPlanetExplorationButtons(
                game, ButtonHelper.getUnitHolderFromPlanetName(planet, game), player);
        if (buttons != null && !buttons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("ac.brutalOccupationAcd2.pleasePressTheButtonToExplore")
                            .with("faction", player.getFactionEmoji())
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game),
                    buttons);
        }

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.liberationAcd2.placed2InfantryOnAndReadied")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("planet", Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game))
                        .build(game));
    }
}
