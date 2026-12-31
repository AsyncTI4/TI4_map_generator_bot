package ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur;

import java.util.List;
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
import ti4.service.emoji.FactionEmojis;
import ti4.service.transaction.SendPromissoryService;

@UtilityClass
public class ValdyrjurPromissoryHandler {

    private static final String FAVOR = "aopnvaldyrjur";
    private static final String SAGA = "attachment_sagatoken.png";
    private static final String SELECT_PLANET = "selectValkyriesFavorPlanet_";

    public static void offerValkyriesFavor(Game game, Player player) {
        List<Button> buttons = player.getPlanets().stream()
                .map(game::getUnitHolderFromPlanet)
                .filter(planet -> planet != null && !isHomeSystemPlanet(game, planet) && !planet.isLegendary())
                .map(planet -> Buttons.green(
                        player.factionButtonChecker() + SELECT_PLANET + planet.getName(),
                        Helper.getPlanetRepresentation(planet.getName(), game),
                        FactionEmojis.valdyrjur))
                .toList();
        if (!buttons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + ", please choose a planet for _Valkyrie's Favor_.",
                    buttons);
        }
    }

    @ButtonHandler(SELECT_PLANET)
    public static void attachSaga(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planetName = buttonID.substring(SELECT_PLANET.length());
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        if (!player.getPromissoryNotesInPlayArea().contains(FAVOR)
                || planet == null
                || !player.getPlanets().contains(planetName)
                || isHomeSystemPlanet(game, planet)
                || planet.isLegendary()) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        planet.addToken(SAGA);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.valdyrjurPromissory.attachedTheSagaTokenToWith")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    public static void returnValkyriesFavor(Game game) {
        Player owner = game.getPNOwner(FAVOR);
        for (Player holder : game.getRealPlayers()) {
            if (!holder.getPromissoryNotesInPlayArea().contains(FAVOR)) {
                continue;
            }
            game.getTileMap()
                    .values()
                    .forEach(tile -> tile.getPlanetUnitHolders().forEach(planet -> planet.removeToken(SAGA)));
            if (owner != null && holder != owner) {
                SendPromissoryService.returnPromissoryFromPlayAreaToOwner(null, game, holder, owner, FAVOR);
            }
        }
    }

    private static boolean isHomeSystemPlanet(Game game, Planet planet) {
        Tile tile = game.getTileFromPlanet(planet.getName());
        return tile != null && tile.isHomeSystem(game);
    }
}
