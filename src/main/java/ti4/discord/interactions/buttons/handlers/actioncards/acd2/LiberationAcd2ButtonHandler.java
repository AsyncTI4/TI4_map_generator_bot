package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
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
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.ModelType;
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
                    Msg.of("ac.liberationAcd2.noPlanets").withPlayer(player).build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.liberationAcd2.choosePlanet").withPlayer(player).build(game),
                buttons);
    }

    @ButtonHandler("resolveLiberationStep2_")
    public static void resolveLiberationStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.replace("resolveLiberationStep2_", "");
        Tile tile = game.getTileFromPlanet(planet);
        if (tile == null || !player.hasPlanet(planet)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.planet").with("card", Arg.model(ModelType.ACTION_CARD, "liberation")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        AddUnitService.addUnits(event, tile, game, player.getColor(), "2 inf " + planet);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.liberationAcd2.placed2InfantryOn")
                        .withPlayer(player)
                        .with("planet", Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game))
                        .build(game));

        List<Button> exploreButtons = ButtonHelper.getPlanetExplorationButtons(
                game, ButtonHelper.getUnitHolderFromPlanetName(planet, game), player);
        if (exploreButtons == null || exploreButtons.isEmpty()) {
            readyPlanet(player, game, planet);
            return;
        }

        // Exploring deletes this message, so the player can only take one of the two options.
        String planetName = Helper.getPlanetRepresentation(planet, game);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "liberationReady_" + planet,
                Msg.of("common.ready.button").with("name", planetName),
                game));
        buttons.addAll(exploreButtons);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.liberationAcd2.readyOrExplore")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", planetName)
                        .build(game),
                buttons);
    }

    @ButtonHandler("liberationReady_")
    public static void resolveLiberationReady(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.substring("liberationReady_".length());
        ButtonHelper.deleteMessage(event);
        if (!player.hasPlanet(planet)) return;
        readyPlanet(player, game, planet);
    }

    private static void readyPlanet(Player player, Game game, String planet) {
        PlanetService.refreshPlanet(player, planet);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.liberationAcd2.readied")
                        .withPlayer(player)
                        .with("planet", Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game))
                        .build(game));
    }
}
