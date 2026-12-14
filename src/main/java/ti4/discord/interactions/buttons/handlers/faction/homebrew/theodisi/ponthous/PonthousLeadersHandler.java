package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous;

import java.util.ArrayList;
import java.util.List;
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
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.combat.CombatRollService;
import ti4.service.unit.DestroyUnitService;

@UtilityClass
public class PonthousLeadersHandler {
    private static final String HERO_PLANET = "selectPonthousHeroPlanet_";
    private static final String HERO_SYSTEM = "selectPonthousHeroOpponentSystem_";

    // Hero
    public static void startPonthousHero(GenericInteractionCreateEvent event, Game game, Player player) {
        if (game == null || player == null) {
            return;
        }

        List<Button> planets = new ArrayList<>();
        for (String planetName : player.getPlanets()) {
            Planet planet = game.getUnitHolderFromPlanet(planetName);
            if (planetName == null) continue;
            if (planet.isLegendary() || planet.isHomePlanet()) {
                continue;
            }

            planets.add(Buttons.green(
                    player.factionButtonChecker() + HERO_PLANET + planetName,
                    Helper.getPlanetRepresentation(planetName, game)));
        }

        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", please choose the planet to use for _Star-Sacrifice_.",
                planets);
    }

    @ButtonHandler(HERO_PLANET)
    public static void ponthousHeroStep2(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (game == null || player == null) {
            return;
        }

        String planetName = buttonID.replace(HERO_PLANET, "");
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        Tile tile = game.getTileFromPlanet(planetName);
        if (planet == null) {
            return;
        }

        DestroyUnitService.destroyAllUnits(event, tile, game, planet, false);
        game.removePlanet(planet);
        planet.removeAllTokens();
        planet.addToken(Constants.THEODISI_WORLD_DESTROYED_PNG);

        int h = planet.getResources() + planet.getInfluence();

        List<Button> buttons = new ArrayList<>();

        if (tile == null) {
            return;
        }

        for (String adjacentPos : Adjacency.of(game, player).forEffects().from(tile.getPosition())) {
            Tile adjacentTile = game.getTileByPosition(adjacentPos);
            if (adjacentTile == null
                    || adjacentTile.getTileModel().isHyperlane()
                    || !FoWHelper.otherPlayersHaveShipsInSystem(player, adjacentTile, game)
                    || adjacentTile.isHomeSystem()) {
                continue;
            }

            buttons.add(Buttons.red(
                    player.factionButtonChecker() + HERO_SYSTEM + adjacentPos + "|" + h,
                    adjacentTile.getRepresentationForButtons(game, player)));
        }

        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.ponthousLeaders.destroyedAllUnitsPurgedAll")
                                        .with("planet", planet.getRepresentation(game))
                                        .with("count", h),
                                Lang.of(game),
                                game),
                buttons);

        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(HERO_SYSTEM)
    public static void resolvePonthousHero(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (game == null || player == null) {
            return;
        }

        String[] payload = buttonID.substring(HERO_SYSTEM.length()).split("\\|", 2);
        if (payload.length != 2) {
            return;
        }
        String adjacentPos = payload[0];
        String h = payload[1];

        Tile adjacentTile = game.getTileByPosition(adjacentPos);
        int hits = h == null ? 0 : Integer.parseInt(h);
        if (adjacentTile == null || hits == 0) {
            return;
        }

        Player opponent = CombatRollService.getOpponent(player, List.of(adjacentTile.getSpaceUnitHolder()), game);
        if (opponent == null) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("common.ponthousLeaders.noOpposingShipsWereFound"), Lang.of(game), game));
            return;
        }

        List<Button> hitButtons = new ArrayList<>();

        hitButtons.add(Buttons.red(
                opponent.factionButtonChecker() + "getDamageButtons_" + adjacentTile.getPosition()
                        + "deleteThis_spacecombat",
                "Manually Assign " + hits + " Hit" + (hits == 1 ? "" : "s")));

        FoWHelper.sendButtonsToAffected(
                game,
                event.getMessageChannel(),
                opponent,
                opponent.getRepresentation() + ", please assign " + hits + " produced hit" + (hits == 1 ? "" : "s")
                        + ". These hits are produced against your non-fighter ships.",
                hitButtons);

        ButtonHelper.deleteMessage(event);
    }
}
