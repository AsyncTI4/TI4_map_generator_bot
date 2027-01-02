package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;

@UtilityClass
public class MigoTechHandler {
    private static final String LAGH_METAL_ATTRACTORS = "bemigob";
    private static final String LAGH_METAL_ACTIVE = "laghMetalAttractors_";
    private static final String USE_LAGH_METAL_ATTRACTORS = "migoUseLaghMetalAttractors_";

    public static void offerSynapticFeedbackLoop(Player player, Game game, TechnologyModel technology) {
        if (!player.hasTech("bemigog") || technology == null) return;
        List<Button> buttons = new ArrayList<>();
        for (String planetName : player.getExhaustedPlanets()) {
            var planet = game.getUnitHolderFromPlanet(planetName);
            if (!player.hasPlanet(planetName)
                    || planet == null
                    || TechnologyType.mainFour.stream()
                            .noneMatch(type -> technology.isType(type.toString()) && planet.hasTechSpecialty(type)))
                continue;
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "readyPlanetWithSFL_" + planetName + "|" + technology.getAlias(),
                    Msg.of("common.ready.button")
                            .with("name", Helper.getPlanetRepresentation(planetName, game))
                            .build(game)));
        }
        if (buttons.isEmpty()) return;
        buttons.add(Buttons.red("deleteButtons", "Decline"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", you may ready a planet with a matching technology specialty using _Synaptic Feedback Loop_ after researching "
                        + technology.getNameRepresentation(Lang.of(game)) + ".",
                buttons);
    }

    @ButtonHandler("readyPlanetWithSFL_")
    public static void readyPlanetWithSFL(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("readyPlanetWithSFL_".length()).split("\\|", 2);
        if (parts.length != 2) return;
        String planetName = parts[0];
        TechnologyModel technology = Mapper.getTech(parts[1]);
        var planet = game.getUnitHolderFromPlanet(planetName);
        if (!player.hasTech("bemigog")
                || technology == null
                || planet == null
                || !player.hasPlanet(planetName)
                || !player.getExhaustedPlanets().contains(planetName)
                || TechnologyType.mainFour.stream()
                        .noneMatch(type -> technology.isType(type.toString()) && planet.hasTechSpecialty(type))) {
            return;
        }

        player.refreshPlanet(planetName);
        ButtonHelper.deleteMessage(event);

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.migoTech.readiedUsingSynapticFeedbackLoop")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game));
    }

    public static void offerLaghMetalAttractors(Game game, Player player, Tile tile) {
        boolean hasSpecialtyPlanet = tile.getPlanetUnitHolders().stream()
                .anyMatch(planet -> MigoAbilityHandler.hasTechSpecialty(game, planet.getName()));

        if (!player.hasTechReady(LAGH_METAL_ATTRACTORS) || !hasSpecialtyPlanet) {
            return;
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", you may exhaust _Lagh-Metal Attractors_ to give each of your ships +1 MOVE during this tactical action.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + USE_LAGH_METAL_ATTRACTORS + tile.getPosition(),
                                "Use Lagh-Metal Attractors"),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    @ButtonHandler(USE_LAGH_METAL_ATTRACTORS)
    public static void useLaghMetalAttractors(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String position = buttonID.substring(USE_LAGH_METAL_ATTRACTORS.length());
        Tile tile = game.getTileByPosition(position);

        boolean hasSpecialtyPlanet = tile != null
                && tile.getPlanetUnitHolders().stream()
                        .anyMatch(planet -> MigoAbilityHandler.hasTechSpecialty(game, planet.getName()));

        if (!position.equals(game.getActiveSystem())
                || !player.hasTechReady(LAGH_METAL_ATTRACTORS)
                || !hasSpecialtyPlanet) {
            return;
        }

        player.exhaustTech(LAGH_METAL_ATTRACTORS);
        game.setStoredValue(LAGH_METAL_ACTIVE + player.getFaction(), "yes");

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " exhausted _Lagh-Metal Attractors_; each of their ships has +1 MOVE during this tactical action.");
        ButtonHelper.deleteMessage(event);
    }

    public static boolean hasLaghMetalAttractorsMovementBonus(Game game, Player player) {
        return !game.getStoredValue(LAGH_METAL_ACTIVE + player.getFaction()).isEmpty();
    }

    public static void clearLaghMetalAttractorsMovementBonus(Game game) {
        for (Player player : game.getRealPlayers()) {
            game.removeStoredValue(LAGH_METAL_ACTIVE + player.getFaction());
        }
    }
}
