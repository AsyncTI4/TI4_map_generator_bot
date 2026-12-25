package ti4.service.relic;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.FoWHelper;
import ti4.helpers.RegexHelper;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.combat.StartCombatService;
import ti4.service.map.TokenPlanetService;
import ti4.service.planet.AddPlanetService;
import ti4.service.turn.EndTurnService;

@UtilityClass
public class AlluringThroneService {
    private static final String ILLUSTRION = "illustrion";
    private static final String USE_ILLUSTRION = "useIllustrionLegendary_";

    public static void serveIllustrionButtons(Game game, Player player) {
        List<Tile> playerPlanetTiles = player.getPlanets().stream()
                .map(game::getTileFromPlanet)
                .filter(Objects::nonNull)
                .toList();
        Set<Tile> adjToPlanetTiles = playerPlanetTiles.stream()
                .flatMap(t -> Adjacency.of(game, player).forEffects().withSelf().from(t.getPosition()).stream()
                        .map(game::getTileByPosition))
                .collect(Collectors.toSet());

        Predicate<Tile> nonHome = tile -> !tile.isHomeSystem(game)
                && (tile.getTileModel() == null || !tile.getTileModel().isHyperlane());
        Predicate<Tile> nonHomeAndAdj = nonHome.and(adjToPlanetTiles::contains);
        List<Button> illustrionLocations =
                ButtonHelper.getTilesWithPredicateForAction(player, game, "placeIllustrion", nonHomeAndAdj, false);
        String message = Msg.of("explore.alluringThrone.choose").build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, illustrionLocations);
    }

    @ButtonHandler("placeIllustrion_")
    public void resolvePlaceIllustrion(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "placeIllustrion_" + RegexHelper.posRegex(game);
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            String pos = matcher.group("pos");
            Tile tile = game.getTileByPosition(pos);
            if (tile == null
                    || (tile.getTileModel() != null && tile.getTileModel().isHyperlane())) {
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
                return;
            }
            AddTokenCommand.addToken(event, tile, ILLUSTRION, game);
            game.clearPlanetsCache();

            AddPlanetService.addPlanet(player, ILLUSTRION, game, event, false);
            player.getExhaustedPlanets().remove(ILLUSTRION);
            String message = Msg.of("explore.alluringThrone.placed")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .with("system", tile.getRepresentationForButtons(game, player))
                    .build(game);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            ButtonHelper.deleteMessage(event);
        }
    }

    @ButtonHandler("moveIllustrion_")
    public void resolveMoveIllustrion(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "moveIllustrion_" + RegexHelper.posRegex(game, "destination");
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            String destination = matcher.group("destination");
            Tile tile = game.getTileByPosition(destination);
            TokenPlanetService.moveTokenPlanet(game, player, tile, ILLUSTRION);
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            List<Player> playersWithPds2 = ButtonHelper.getPlayersWithPds2Cover(player, game, tile.getPosition());
            if (playersWithPds2.contains(player)) {
                List<Button> spaceCannonButtons = StartCombatService.getSpaceCannonButtons(game, player, tile);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Msg.of("explore.alluringThrone.ifIllustrionHadPdsMay").build(game),
                        spaceCannonButtons);
            }
        }
    }

    public static void offerIllustrionLegendaryAbility(Game game, Tile activeSystem, Player activePlayer) {
        if (game == null
                || activeSystem == null
                || activePlayer == null
                || activeSystem.getUnitHolderFromPlanet(ILLUSTRION) == null
                || activeSystem.getPlanetUnitHolders().stream()
                                .filter(Planet::isLegendary)
                                .count()
                        != 1) {
            return;
        }

        for (Player player : game.getRealPlayers()) {
            if (!player.getPlanets().contains(ILLUSTRION)
                    || player.getExhaustedPlanetsAbilities().contains(ILLUSTRION)
                    || player.getStrategicCC() < 1) {
                continue;
            }
            List<Button> buttons = List.of(
                    Buttons.red(
                            player.factionButtonChecker() + USE_ILLUSTRION + activeSystem.getPosition() + "|"
                                    + FoWHelper.factionOrColorForButtonId(activePlayer),
                            Msg.of("explore.alluringThrone.use.button").build(game)),
                    Buttons.gray(
                            player.factionButtonChecker() + "deleteButtons",
                            Msg.of("common.decline.button").build(player)));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("explore.alluringThrone.offer")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("active", activePlayerName(game, activePlayer))
                            .build(game),
                    buttons);
        }
    }

    @ButtonHandler(USE_ILLUSTRION)
    public void useIllustrionLegendaryAbility(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload = buttonID.substring(USE_ILLUSTRION.length()).split("\\|", 2);
        Tile activeSystem = payload.length == 2 ? game.getTileByPosition(payload[0]) : null;
        Player activePlayer = payload.length == 2 ? game.getPlayerFromColorOrFaction(payload[1]) : null;
        if (activeSystem == null
                || activePlayer == null
                || !activeSystem.getPosition().equals(game.getActiveSystem())
                || activePlayer != game.getActivePlayer()
                || activeSystem.getUnitHolderFromPlanet(ILLUSTRION) == null
                || activeSystem.getPlanetUnitHolders().stream()
                                .filter(Planet::isLegendary)
                                .count()
                        != 1
                || !player.getPlanets().contains(ILLUSTRION)
                || player.getExhaustedPlanetsAbilities().contains(ILLUSTRION)
                || player.getStrategicCC() < 1) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        player.exhaustPlanetAbility(ILLUSTRION);
        player.setStrategicCC(player.getStrategicCC() - 1);
        ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event, "_Alluring Throne_");
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("explore.alluringThrone.used")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("active", activePlayerName(game, activePlayer))
                        .build(game));
        FoWHelper.notifyAffectedInFog(
                game,
                activePlayer == player ? null : activePlayer,
                Msg.of("explore.alluringThrone.ended")
                        .with("active", Arg.player(activePlayer, PlayerForm.REPRESENTATION))
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(game));
        ButtonHelper.deleteMessage(event);
        EndTurnService.endTurnAndUpdateMap(event, game, activePlayer);
    }

    private static String activePlayerName(Game game, Player activePlayer) {
        return game.isFowMode() ? activePlayer.getRepresentationNoPing() : activePlayer.getRepresentationUnfogged();
    }

    public static boolean illustrionFlagshipIgnoresAnomalies(Game game, Player player, Tile tile) {
        return game != null
                && player != null
                && tile != null
                && player.getPlanets().contains(ILLUSTRION)
                && tile.getSpaceUnitHolder().getUnitCount(UnitType.Flagship, player) > 0;
    }
}
