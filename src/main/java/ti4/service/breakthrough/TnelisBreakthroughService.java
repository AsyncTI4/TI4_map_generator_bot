package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.objectives.DiscardSecretService;
import ti4.service.objectives.DrawSecretService;

public final class TnelisBreakthroughService {
    private TnelisBreakthroughService() {}

    public static void addCombatButton(List<Button> buttons, Player player, String position) {
        if (player.hasUnlockedBreakthrough("tnelisbt")) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "tnelisBtUse_" + position,
                    "Use Hidden Hardpoints",
                    FactionEmojis.tnelis));
        }
    }

    public static void sendCombatReminder(Game game, Player player, String planetName) {
        if (!player.hasUnlockedBreakthrough("tnelisbt")) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation() + ", if your units were coexisting on "
                        + Helper.getPlanetRepresentation(planetName, game)
                        + " when combat started, _Hidden Hardpoints_ allows you to draw 1 secret objective.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "tnelisBtDraw",
                                "Draw 1 Secret Objective",
                                FactionEmojis.tnelis),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    @ButtonHandler("tnelisBtDraw")
    public static void draw(ButtonInteractionEvent event, Game game, Player player) {
        if (!player.hasUnlockedBreakthrough("tnelisbt")) return;
        DrawSecretService.drawSO(event, game, player);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("tnelisBtUse_")
    public static void offerDiscard(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String position = buttonID.substring("tnelisBtUse_".length());
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Integer> secret : player.getSecretsUnscored().entrySet()) {
            buttons.add(Buttons.blue(
                    player.factionButtonChecker() + "tnelisBtDiscard_" + position + "|" + secret.getValue(),
                    "Discard " + Mapper.getSecretObjective(secret.getKey()).getName()));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), "You have no unscored secret objectives to discard.");
            return;
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), "Choose a secret objective to discard for _Hidden Hardpoints_:", buttons);
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("tnelisBtDiscard_")
    public static void discard(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("tnelisBtDiscard_".length()).split("\\|", 2);
        Tile tile = game.getTileByPosition(parts[0]);
        if (tile == null || !player.hasUnlockedBreakthrough("tnelisbt")) return;
        int objective = Integer.parseInt(parts[1]);
        if (!player.getSecretsUnscored().containsValue(objective)
                || !DiscardSecretService.discardSO(player, objective, game)) return;
        ButtonHelper.deleteMessage(event);
        List<Planet> planets = tile.getPlanetUnitHolders();
        if (planets.size() == 1) {
            resolve(event, game, player, planets.getFirst().getName());
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Planet planet : planets) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "tnelisBtPlanet_" + tile.getPosition() + "|" + planet.getName(),
                    Helper.getPlanetRepresentation(planet.getName(), game)));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), "There are no planets in that combat system.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), "Choose the planet where combat is taking place:", buttons);
    }

    @ButtonHandler("tnelisBtPlanet_")
    public static void choosePlanet(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("tnelisBtPlanet_".length()).split("\\|", 2);
        Tile tile = game.getTileByPosition(parts[0]);
        if (tile == null || tile.getUnitHolderFromPlanet(parts[1]) == null) return;
        resolve(event, game, player, parts[1]);
        ButtonHelper.deleteMessage(event);
    }

    private static void resolve(ButtonInteractionEvent event, Game game, Player player, String planetName) {
        if (!ButtonHelperAbilities.resolveCoexistence(event, game, player, planetName)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "The units could not enter coexistence on " + Helper.getPlanetRepresentation(planetName, game)
                            + ".");
            return;
        }
        String planet = Helper.getPlanetRepresentation(planetName, game);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " used _Hidden Hardpoints_ to enter coexistence on " + planet
                        + ". The ground combat ends in a draw.");
        if (game.isFowMode()) {
            for (Player other :
                    ButtonHelper.getPlayersWithUnitsOnAPlanet(game, game.getUnitHolderFromPlanet(planetName))) {
                if (other != player)
                    MessageHelper.sendMessageToChannel(
                            other.getCorrectChannel(),
                            "The ground combat on " + planet
                                    + " ended in a draw; units entered coexistence using _Hidden Hardpoints_.");
            }
        }
    }
}
