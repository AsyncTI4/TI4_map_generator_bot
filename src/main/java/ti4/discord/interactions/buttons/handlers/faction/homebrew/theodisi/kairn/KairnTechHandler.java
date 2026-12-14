package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class KairnTechHandler {
    private static final String SURVEYORS_LENS = "thkairny";
    private static final String EXHAUST_LENS = "kairnExhaustLens";
    private static final String SURVEY_PLANET = "surveyTargetPlanet_";
    private static final String READY_LENS = "kairnReadyLens_";
    private static final String DECLINE_READY_LENS = "kairnDeclineReadyLens_";
    private static final String FRAGMENT_WINDOW = "kairnLensFragment_";
    private static final String USED_LENS = "kairnLensUsed_";

    public static void clearSurveyorsLensFragmentWindows(Game game) {
        for (Player player : game.getRealPlayers()) {
            game.removeStoredValue(FRAGMENT_WINDOW + player.getFaction());
            game.removeStoredValue(USED_LENS + player.getFaction());
        }
    }

    public static boolean hasUsedSurveyorsLens(Game game, Player player) {
        return game != null
                && player != null
                && !game.getStoredValue(USED_LENS + player.getFaction()).isEmpty();
    }

    private static final Set<String> EXPLORATION_TRAITS =
            Set.of(Constants.CULTURAL, Constants.HAZARDOUS, Constants.INDUSTRIAL);

    // Surveyor's Lens
    public static Button getSurveyorsLensButton(Player player) {
        return Buttons.green(
                player.factionButtonChecker() + EXHAUST_LENS, "Exhaust Surveyor's Lens", FactionEmojis.kairn);
    }

    @ButtonHandler(EXHAUST_LENS)
    public static void resolveLensExhaust(ButtonInteractionEvent event, Game game, Player player) {
        if (game == null
                || player == null
                || !player.hasTechReady(SURVEYORS_LENS)
                || hasUsedSurveyorsLens(game, player)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        Tile activeTile = game.getTileByPosition(game.getActiveSystem());
        if (activeTile == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.exploreActive"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (Planet planet : activeTile.getPlanetUnitHolders()) {
            if (planet.getPlanetTypes().stream().anyMatch(EXPLORATION_TRAITS::contains)) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + SURVEY_PLANET + planet.getName(),
                        "Explore " + planet.getRepresentation(game)));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(Msg.of("common.kairnTech.thereNoExplorablePlanetsActive"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        game.removeStoredValue(FRAGMENT_WINDOW + player.getFaction());
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + ", please choose the planet to explore using _Surveyor's Lens_.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(SURVEY_PLANET)
    public static void resolveExploreSurveyPlanet(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (game == null || player == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String planetName = buttonID.replace(SURVEY_PLANET, "");
        Tile tile = game.getTileFromPlanet(planetName);
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        if (!player.hasTechReady(SURVEYORS_LENS)
                || hasUsedSurveyorsLens(game, player)
                || tile == null
                || planet == null
                || !tile.getPosition().equals(game.getActiveSystem())) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(Msg.of("common.kairnTech.planetNoLongerEligibleSurveyor"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> buttons = ButtonHelper.getPlanetExplorationButtons(game, planet, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.trait"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        player.exhaustTech(SURVEYORS_LENS);
        game.setStoredValue(USED_LENS + player.getFaction(), "used");
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + ", please choose how to explore " + planet.getRepresentation(game)
                        + " using _Surveyor's Lens_.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    public static void offerSurveyorsLensReady(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            Tile tile,
            String planetName,
            String cardID) {
        if (event == null
                || game == null
                || player == null
                || planetName == null
                || cardID == null
                || !player.hasTech(SURVEYORS_LENS)
                || player.hasTechReady(SURVEYORS_LENS)) {
            return;
        }

        Tile exploredTile = tile == null ? game.getTileFromPlanet(planetName) : tile;
        Planet exploredPlanet = game.getUnitHolderFromPlanet(planetName);
        if (exploredTile == null
                || exploredPlanet == null
                || exploredPlanet.getUnitCount(UnitType.Infantry, player) < 1) {
            return;
        }

        String window = cardID + "|" + planetName;
        game.setStoredValue(FRAGMENT_WINDOW + player.getFaction(), window);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + ", you gained a relic fragment. You may remove 1 infantry from "
                        + exploredPlanet.getRepresentation(game) + " to ready _Surveyor's Lens_.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + READY_LENS + window,
                                "Remove 1 Infantry to Ready Surveyor's Lens"),
                        Buttons.red(player.factionButtonChecker() + DECLINE_READY_LENS + window, "Decline")));
    }

    @ButtonHandler(READY_LENS)
    public static void readyLens(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (game == null || player == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String window = buttonID.substring(READY_LENS.length());
        String[] payload = window.split("\\|", 2);
        if (payload.length != 2 || !window.equals(game.getStoredValue(FRAGMENT_WINDOW + player.getFaction()))) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String planetName = payload[1];
        Tile tile = game.getTileFromPlanet(planetName);
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        if (tile == null || planet == null || planet.getUnitCount(UnitType.Infantry, player) < 1) {
            game.removeStoredValue(FRAGMENT_WINDOW + player.getFaction());
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.noInfantry"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        int removed = RemoveUnitService.removeUnit(event, tile, game, player, planet, UnitType.Infantry, 1).stream()
                .mapToInt(RemoveUnitService.RemovedUnit::getTotalRemoved)
                .sum();
        game.removeStoredValue(FRAGMENT_WINDOW + player.getFaction());
        if (removed < 1) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.noInfantry"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        player.refreshTech(SURVEYORS_LENS);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + " removed 1 infantry from " + planet.getRepresentation(game)
                        + " and readied _Surveyor's Lens_.");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(DECLINE_READY_LENS)
    public static void declineReadyLens(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (game == null || player == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String window = buttonID.substring(DECLINE_READY_LENS.length());
        if (window.equals(game.getStoredValue(FRAGMENT_WINDOW + player.getFaction()))) {
            game.removeStoredValue(FRAGMENT_WINDOW + player.getFaction());
        }
        ButtonHelper.deleteMessage(event);
    }
}
