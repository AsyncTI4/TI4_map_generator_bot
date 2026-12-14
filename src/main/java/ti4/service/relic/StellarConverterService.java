package ti4.service.relic;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.DisasterWatchHelper;
import ti4.helpers.RandomHelper;
import ti4.helpers.RelicExploreTexts;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.testbed.TestBedService;
import ti4.service.unit.DestroyUnitService;

@UtilityClass
public class StellarConverterService {

    public static void resolveStellar(Game game, ButtonInteractionEvent event, String buttonID, Player player) {
        secondHalfOfStellar(game, buttonID.split("_")[1], event, player);
        ButtonHelper.deleteMessage(event);
    }

    public static void secondHalfOfStellar(
            Game game, String planetName, GenericInteractionCreateEvent event, Player player) {
        Tile tile = game.getTileFromPlanet(planetName);
        if (tile == null) {
            MessageHelper.replyToMessage(event, systemNotFound(event, game));
            return;
        }
        UnitHolder unitHolder = tile.getUnitHolderFromPlanet(planetName);
        if (unitHolder == null) {
            MessageHelper.replyToMessage(event, systemNotFound(event, game));
            return;
        }

        Msg message1 = RandomHelper.isOneInX(20)
                ? Msg.of("explore.relic.stellarConverter.heyStellar")
                : Msg.of("explore.relic.stellarConverter.disturbance");
        DisasterWatchHelper.postTileInDisasterWatch(
                game, event, tile, 1, "Moments before disaster in game " + game.getName() + ".");
        MessageHelper.sendMessageToChannel(game.getActionsChannel(), message1, game);
        Player p = null;
        for (Player p2 : game.getRealPlayers()) {
            if (p2.getPlanets().contains(planetName)) {
                p = p2;
                MessageHelper.sendMessageToCorrectChannel(
                        p2,
                        RelicExploreTexts.withRaw(
                                RelicExploreTexts.withPlayer(
                                        Msg.of("explore.relic.stellarConverter.regret"), p2, PlayerForm.UNFOGGED),
                                "planet",
                                Mapper.getPlanet(planetName).getName()));
                DestroyUnitService.destroyAllUnits(event, tile, game, unitHolder, false);
            }
        }
        game.removePlanet(unitHolder);
        unitHolder.removeAllTokens();
        unitHolder.addToken(Constants.WORLD_DESTROYED_PNG);

        StringBuilder message2 = new StringBuilder();
        message2.append(Mapper.getPlanet(planetName).getName());
        message2.append(" has been _Stellar Converter_'d");
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                RelicExploreTexts.withRaw(
                                        Msg.of("explore.relic.stellarConverter.converted"),
                                        "planet",
                                        Mapper.getPlanet(planetName).getName()),
                                Lang.of(event, game),
                                game));

        message2.append(" by ");
        if (player == null) {
            player = TestBedService.resolveActingPlayer(
                    game, event, game.getPlayer(event.getUser().getId()));
        }
        message2.append(player.getRepresentation());
        DisasterWatchHelper.postTileInDisasterWatch(game, event, tile, 0, message2 + ".");
        if (game.isConventionsOfWarAbandonedMode()
                && tile.isHomeSystem(game)
                && tile.getPlanetUnitHolders().isEmpty()
                && p != null) {
            if (event instanceof ButtonInteractionEvent buttonEvent) {
                ButtonHelper.eliminatePlayer(game, buttonEvent, "eliminatePlayer_" + p.getFaction());
            }
        }
    }

    private static String systemNotFound(GenericInteractionCreateEvent event, Game game) {
        return Texts.getBean()
                .render(Msg.of("explore.relic.stellarConverter.systemNotFound"), Lang.of(event, game), game);
    }
}
