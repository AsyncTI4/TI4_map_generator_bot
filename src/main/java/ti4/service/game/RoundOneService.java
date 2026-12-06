package ti4.service.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import ti4.ResourceHelper;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelperTwilightsFall;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.helpers.adjacency.Adjacency;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageUploads;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.MiscEmojis;
import ti4.service.leader.UnlockLeaderService;
import ti4.service.objectives.SecretsOnlyService;
import ti4.service.tigl.TiglSetupService;

@UtilityClass
public class RoundOneService {

    public static void roundOne(GenericInteractionCreateEvent event, Game game) {
        TiglSetupService.enforceLadderRules(game, game.getActionsChannel());
        if (game.isAcd2()) {
            BotLogger.info(
                    Constants.privateStaticVoidPing() + " Action Card Deck 2 game has begun: " + game.gameJumpLinks());
        }
        if (!game.isFowMode()) {
            StringBuilder message =
                    new StringBuilder("Here are the quick reference cards for the factions in this game.");
            List<FileUpload> files = new ArrayList<>();
            for (Player player : game.getRealPlayers()) {
                String path = ResourceHelper.getResourceFromFolder(
                        "quick_reference/" + (game.isThundersEdge() ? "TE/" : "PoK/"),
                        player.getFaction().toLowerCase() + ".png");
                if (path == null) {
                    message.append("\n- Could not get quick reference for ")
                            .append(player.getFaction())
                            .append(".");
                } else {
                    files.add(ImageUploads.createFileUpload(ImageHelper.read(path), player.getFaction() + "_ref"));
                }
            }
            if (!files.isEmpty() && files.size() <= 10) {
                message.append(
                        "\n-# A reminder that these reference cards are general overviews, and not specific mechanical text.");
                MessageHelper.sendMessageWithFiles(game.getActionsChannel(), files, message.toString(), true, false);
            }
        }

        if ((!game.getStoredValue("useOldPok").isEmpty())) {
            game.validateAndSetRelicDeck(Mapper.getDeck("relics_pok"));
            game.resetRelics();
            game.setThundersEdge(false);
            game.setStrategyCardSet("pok");
            game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_pok"));
        } else if (!game.isThundersEdge() && !game.isTwilightsFallMode() && !game.isBaseGameMode()) {
            game.removeRelicFromGame("quantumcore");
            game.removeRelicFromGame("thesilverflame");
            game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_pok"));
        }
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
        if (game.isCulturalExchangeProgramMode()) {
            List<String> factions = new ArrayList<>(game.getRealFactions());
            Collections.shuffle(factions, RandomHelper.current());
            factions.remove("firmament");
            for (Player player : game.getRealPlayers()) {
                if ("firmament".equalsIgnoreCase(player.getFaction())) {
                    continue;
                }
                List<Leader> pantheonLeaders = pantheonLeaders(player);
                String faction = factions.removeFirst();
                player.initLeadersForFaction(faction);
                for (Leader leader : List.copyOf(player.getLeaders())) {
                    if (leader.getId().contains("commander")) {
                        UnlockLeaderService.unlockLeader(leader.getId(), game, player);
                    }
                }
                pantheonLeaders.forEach(player::addLeader);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + ", due to _Cultural Exchange Program_, you have received the leaders of "
                                + Mapper.getFaction(faction).getFactionName() + " this game.");
            }
        }
        List<Button> buttons = new ArrayList<>();
        String message = "Reveal Objectives and Start Strategy Phase";
        if (!game.getStoredValue("needsInauguralSplice").isEmpty()) {
            message = "Reveal Objectives and Start Inaugural Splice";
        }
        buttons.add(Buttons.green("startOfGameObjReveal", message));

        MessageHelper.sendMessageToChannelWithButtons(
                game.getMainGameChannel(), "Press this button after everyone has discarded.", buttons);
        Player speaker = null;
        if (game.getPlayer(game.getSpeakerUserID()) != null) {
            speaker = game.getPlayers().get(game.getSpeakerUserID());
        }
        if (speaker == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    "Speaker is not yet assigned. Secret objectives have been dealt, but please assign speaker soon (command is `/player speaker`).");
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
                                            Helper.getPlanetRepresentation(planet.getName(), game) + " In Tile "
                                                    + tile.getRepresentationForButtons(game, target)));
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
                                            Helper.getPlanetRepresentation(planet.getName(), game) + " In Tile "
                                                    + tile.getRepresentationForButtons(game, target)));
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

    private static String getTeActionCardDeckAlias(Game game) {
        if (!game.isAcd2()) {
            return game.isProphecyOfKings() ? "action_cards_te" : "action_cards_basete";
        }
        return game.isProphecyOfKings() ? "action_deck_2_pok_te" : "action_deck_2_te";
    }

    private static List<Leader> pantheonLeaders(Player player) {
        return player.getLeaders().stream()
                .filter(leader -> Constants.CALL_OF_THE_HAUNTED_LEADERS.contains(leader.getId()))
                .toList();
    }
}
