package ti4.service.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelperTwilightsFall;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.MiscEmojis;
import ti4.service.objectives.SecretsOnlyService;
import ti4.service.option.CulturalExchangeProgramService;
import ti4.service.tigl.TiglSetupService;

@UtilityClass
public class RoundOneService {

    public static void roundOne(GenericInteractionCreateEvent event, Game game) {
        TiglSetupService.enforceLadderRules(game, game.getActionsChannel());
        if (game.isAcd2()) {
            BotLogger.info(
                    Constants.privateStaticVoidPing() + " Action Card Deck 2 game has begun: " + game.gameJumpLinks());
        }
        if ((!game.getStoredValue("useOldPok").isEmpty())) {
            game.validateAndSetRelicDeck(Mapper.getDeck("relics_pok"));
            game.resetRelics();
            game.setThundersEdge(false);
            game.setStrategyCardSet("pok");
            game.validateAndSetActionCardDeck(event, Mapper.getDeck(pokOnlyActionCardDeckAlias(game)));
        } else if (!game.isThundersEdge() && !game.isTwilightsFallMode() && !game.isBaseGameMode()) {
            switchToPokOnlyRelics(game);
            game.removeRelicFromGame("quantumcore");
            game.removeRelicFromGame("thesilverflame");
            game.validateAndSetActionCardDeck(event, Mapper.getDeck(pokOnlyActionCardDeckAlias(game)));
        }
        RoundOneFactionReferences.send(game);
        if (game.isSecretsOnlyMode()) {
            SecretsOnlyService.addModeCards(game);
        }
        game.removeOverruleIfPurged();
        game.setupNeutralPlayer();

        if (game.isTwilightsFallMode()) {
            ButtonHelperTwilightsFall.fixMahactColors(game, event);
            game.setupNeutralPlayer();
            game.setupTwilightsFallMode(event);
        }
        if (game.isThundersEdge() || game.getStoredValue("useOldPok").isEmpty() || game.isTwilightsFallMode()) {
            Tile mr = game.getMecatolTile();
            if (mr != null) {
                String pos = mr.getPosition();
                boolean ingress = mr.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_INGRESS);
                game.removeTile(pos);
                Tile tile = new Tile("112", pos);
                Planet rex = tile.getUnitHolderFromPlanet("mrte");
                rex.addToken(Constants.CUSTODIAN_TOKEN_PNG);
                game.setTile(tile);
                if (ingress) {
                    tile.getSpaceUnitHolder().addToken(Constants.TOKEN_INGRESS);
                }
            }
        }
        CulturalExchangeProgramService.exchangeLeaders(game);
        List<Button> buttons = new ArrayList<>();
        Msg label = Msg.of("setup.roundOne.reveal.button")
                .with(
                        "splice",
                        Arg.yesNo(!game.getStoredValue("needsInauguralSplice").isEmpty()));
        buttons.add(Buttons.green("startOfGameObjReveal", label, Lang.of(game)));

        MessageHelper.sendMessageToChannelWithButtons(
                game.getMainGameChannel(),
                Msg.of("setup.roundOne.pressButtonAfterEveryoneHas").build(game),
                buttons);
        Player speaker = null;
        if (game.getPlayer(game.getSpeakerUserID()) != null) {
            speaker = game.getPlayers().get(game.getSpeakerUserID());
        }
        if (speaker == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("setup.roundOne.speakerNotYetAssignedSecret").build(game));
        }

        for (Player player : game.getRealPlayers()) {
            if (player.hasAbility("fine_print")
                    || player.hasAbility("collateralized_loans")
                    || player.hasAbility("binding_debts")) {
                game.setDebtPoolIcon(Constants.VADEN_DEBT_POOL, MiscEmojis.SharkLoan.toString());
            }

            if (player.hasAbility("questing_prince")) {
                List<Player> others = new ArrayList<>(game.getRealPlayersExcludingThis(player));
                Collections.shuffle(others, RandomHelper.current());
                Tile rex = game.getMecatolTile();
                for (int i = 0; i < others.size(); i++) {
                    Player target = others.get(i);
                    String shrine = (i == 0 ? "special" : "normal");
                    // TODO: fog: planet names still show for tiles the target has not seen.
                    Adjacency adjacency = Adjacency.of(game, target).forEffects();
                    buttons = new ArrayList<>();
                    if (rex != null) {
                        for (String pos : adjacency.into(rex.getPosition())) {
                            Tile tile = game.getTileByPosition(pos);
                            if (tile != null) {
                                for (Planet planet : tile.getPlanetUnitHolders()) {
                                    buttons.add(Buttons.green(
                                            "addShrine_" + planet.getName() + "_" + shrine,
                                            Msg.of("game.roundOne.inTile.button")
                                                    .with(
                                                            "planet",
                                                            Helper.getPlanetRepresentation(planet.getName(), game))
                                                    .with("system", tile.getRepresentationForButtons(game, target))
                                                    .build(game)));
                                }
                            }
                        }
                    }
                    Tile hs = target.getHomeSystemTile();
                    if (hs != null) {
                        for (String pos : adjacency.into(hs.getPosition())) {
                            Tile tile = game.getTileByPosition(pos);
                            if (tile != null) {
                                for (Planet planet : tile.getPlanetUnitHolders()) {
                                    buttons.add(Buttons.green(
                                            "addShrine_" + planet.getName() + "_" + shrine,
                                            Msg.of("game.roundOne.inTile.button")
                                                    .with(
                                                            "planet",
                                                            Helper.getPlanetRepresentation(planet.getName(), game))
                                                    .with("system", tile.getRepresentationForButtons(game, target))
                                                    .build(game)));
                                }
                            }
                        }
                    }
                    if (!buttons.isEmpty()) {
                        MessageHelper.sendMessageToChannelWithButtons(
                                target.getCardsInfoThread(),
                                target.getRepresentation() + ", please choose a planet on which to place a Shrine.",
                                buttons);
                    }
                }
            }
        }
    }

    private static void switchToPokOnlyRelics(Game game) {
        if (!"relics_pok_te".equals(game.getRelicDeckID())) return;

        List<String> thundersEdgeOnlyRelics =
                new ArrayList<>(Mapper.getDeck("relics_pok_te").getNewDeck());
        thundersEdgeOnlyRelics.removeAll(Mapper.getDeck("relics_pok").getNewDeck());
        thundersEdgeOnlyRelics.forEach(game::removeRelicFromGame);
        game.setRelicDeckID("relics_pok");
    }

    private static String pokOnlyActionCardDeckAlias(Game game) {
        return game.isAcd2()
                ? ActionCardDeckAliases.actionDeck2(true, false)
                : ActionCardDeckAliases.standard(true, false);
    }
}
