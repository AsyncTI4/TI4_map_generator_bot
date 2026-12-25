package ti4.service.breakthrough;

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
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.combat.StartCombatService;
import ti4.service.map.TokenPlanetService;
import ti4.service.planet.AddPlanetService;

@UtilityClass
public class StellarGenesisService {

    public static void serveAvernusButtons(Game game, Player player) {
        List<Tile> playerPlanetTiles = player.getPlanets().stream()
                .map(game::getTileFromPlanet)
                .filter(Objects::nonNull)
                .toList();
        Set<Tile> adjToPlanetTiles = playerPlanetTiles.stream()
                .flatMap(t -> FoWHelper.getAdjacentTiles(game, t.getPosition(), player, false).stream()
                        .map(game::getTileByPosition))
                .collect(Collectors.toSet());

        Predicate<Tile> nonHome = tile -> !tile.isHomeSystem(game);
        Predicate<Tile> nonHomeAndAdj = nonHome.and(adjToPlanetTiles::contains);
        List<Button> avernusLocations =
                ButtonHelper.getTilesWithPredicateForAction(player, game, "placeAvernus", nonHomeAndAdj, false);
        String message = Msg.of("faction.stellarGenesis.choose").build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, avernusLocations);
    }

    @ButtonHandler("placeAvernus_")
    public void resolvePlaceAvernus(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "placeAvernus_" + RegexHelper.posRegex(game);
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            String pos = matcher.group("pos");
            Tile tile = game.getTileByPosition(pos);
            AddTokenCommand.addToken(event, tile, Constants.AVERNUS, game);
            game.clearPlanetsCache();

            AddPlanetService.addPlanet(player, Constants.AVERNUS, game, event, false);
            player.getExhaustedPlanets().remove(Constants.AVERNUS);
            String message = Msg.of("faction.stellarGenesis.placed")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .with("tile", tile.getRepresentationForButtons(game, player))
                    .build(game);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            ButtonHelper.deleteMessage(event);
        }
    }

    @ButtonHandler("moveAvernus_")
    public void resolveMoveAvernus(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "moveAvernus_" + RegexHelper.posRegex(game, "destination");
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            String destination = matcher.group("destination");
            Tile tile = game.getTileByPosition(destination);
            if (tile.isHomeSystem(game)) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("faction.stellarGenesis.home")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .build(game));
                return;
            }
            TokenPlanetService.moveTokenPlanet(game, player, tile, Constants.AVERNUS);
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            List<Player> playersWithPds2 = ButtonHelper.getPlayersWithPds2Cover(player, game, tile.getPosition());
            if (playersWithPds2.contains(player)) {
                List<Button> spaceCannonButtons = StartCombatService.getSpaceCannonButtons(game, player, tile);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Msg.of("faction.stellarGenesis.ifAvernusHadPdsMay").build(game),
                        spaceCannonButtons);
            }
        }
    }
}
