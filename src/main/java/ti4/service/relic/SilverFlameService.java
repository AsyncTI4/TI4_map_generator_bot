package ti4.service.relic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.game.persistence.GameManager;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.DisasterWatchHelper;
import ti4.helpers.Helper;
import ti4.helpers.RelicExploreTexts;
import ti4.helpers.SecretObjectiveHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.async.DrumrollService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.DiceEmojis;
import ti4.service.emoji.TileEmojis;
import ti4.service.map.AddTileService;
import ti4.service.map.FractureService;

@UtilityClass
public class SilverFlameService {

    public String rep() {
        return Mapper.getRelic("thesilverflame").getSimpleRepresentation(false);
    }

    public void rollSilverFlame(Game game, Player player) {
        silverFlameDrumroll(game, player, 10);
    }

    private List<Button> silverFlameResolveButtons(Game game, Player player, Die resultDie) {
        String ffcc = player.factionButtonChecker();
        SupportedLanguage lang = RelicExploreTexts.lang(player);
        Button good = Buttons.green(
                ffcc + "resolveSilverFlamePoint",
                Msg.of("explore.relic.silverFlame.point.button"),
                lang,
                CardEmojis.Public1alt);
        Button bad = Buttons.red(
                ffcc + "resolveSilverFlamePurge",
                Msg.of("explore.relic.silverFlame.purge.button"),
                lang,
                TileEmojis.TileRedBack);

        // TODO: other mykomentori related buttons
        // if (player.getPromissoryNotesInPlayArea().contains("dspnmyko") &&
        // game.getStoredValue("usedGiftInsight").isBlank())
        //     resolveButtons.add(Buttons.blue("rerollSilverFlame", "Reroll with Gift of Insight", CardEmojis.PN));

        return new ArrayList<>(HeartOfIxthService.makeHeartOfIxthButtons(game, player, good, bad, resultDie));
    }

    private void silverFlameDrumroll(Game game, Player flamePlayer, int target) {
        String gameName = game.getName();
        String watchPartyMsg =
                flamePlayer.getRepresentation() + " is rolling for _The Silver Flame_ in " + gameName + "!";
        watchPartyMsg += " They are currently at " + flamePlayer.getTotalVictoryPoints() + "/" + game.getVp()
                + " victory points";
        watchPartyMsg +=
                (flamePlayer.getTotalVictoryPoints() + 1 == game.getVp()) ? "; this is for all the marbles." : ".";
        if (flamePlayer.hasRelicReady("heartofixth")) {
            watchPartyMsg += " They have the _Heart of Ixth_, so only need to roll a 9!";
        } else if (HeartOfIxthService.isHeartAvailable(game)) {
            watchPartyMsg += " Somebody else has the _Heart of Ixth_ though! 😱";
        }
        DisasterWatchHelper.postTileInFlameWatch(game, null, flamePlayer.getHomeSystemTile(), 0, watchPartyMsg);

        Runnable onCompletion = () -> {
            Game silverFlameGame = GameManager.getManagedGame(gameName).getGame();
            resolveSilverFlameRoll(silverFlameGame, silverFlameGame.getPlayer(flamePlayer.getUserID()), target);
        };
        String drumrollMessage = RelicExploreTexts.text(
                RelicExploreTexts.withRaw(
                        RelicExploreTexts.withPlayer(
                                Msg.of("explore.relic.silverFlame.rolling"), flamePlayer, PlayerForm.REPRESENTATION),
                        "relic",
                        rep()),
                flamePlayer);
        DrumrollService.doDrumroll(flamePlayer.getCorrectChannel(), drumrollMessage, 5, onCompletion);
    }

    private void resolveSilverFlameRoll(Game game, Player flamePlayer, int target) {
        Die result = new Die(target);

        String dice;
        boolean definitePoint = false;
        if (flamePlayer.hasRelicReady("heartofixth") && result.getResult() == 9) {
            dice = DiceEmojis.d10blue_9.toString();
            definitePoint = true;
        } else if (HeartOfIxthService.isHeartAvailable(game)
                && !flamePlayer.hasRelicReady("heartofixth")
                && result.getResult() >= 9) {
            dice = DiceEmojis.getGrayDieEmoji(result.getResult());
        } else {
            dice = result.getGreenDieIfSuccessOrRedDieIfFailure();
            definitePoint = result.getResult() == 10;
        }

        boolean allTheMarbles = definitePoint && (flamePlayer.getTotalVictoryPoints() + 1 == game.getVp());
        String resultMsg = "## " + flamePlayer.getRepresentation() + " rolled " + dice + " for _The Silver Flame_! ";
        if (allTheMarbles) {
            resultMsg += "\nEnjoy all the marbles.";
        }
        DisasterWatchHelper.sendMessageInFlameWatch(game, resultMsg);
        List<Button> buttons = silverFlameResolveButtons(game, flamePlayer, result);

        MessageHelper.sendMessageToCorrectChannelWithButtons(
                flamePlayer,
                RelicExploreTexts.withRaw(
                                RelicExploreTexts.withPlayer(
                                        Msg.of("explore.relic.silverFlame.rolled"),
                                        flamePlayer,
                                        PlayerForm.REPRESENTATION),
                                "dice",
                                dice)
                        .with("marbles", allTheMarbles ? "yes" : "no")
                        .with("buttons", buttons.size() == 1 ? "one" : "other"),
                buttons);
    }

    @ButtonHandler("resolveSilverFlame")
    private void resolveSilverFlame(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (HeartOfIxthService.waitForHeartToResolve(event, game, player)) return;

        if (buttonID.contains("Point")) resolveSilverFlamePoint(event, game, player, buttonID);
        if (buttonID.contains("Purge")) resolveSilverFlamePurge(event, game, player, buttonID);
    }

    private void resolveSilverFlamePoint(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String flame = "The Silver Flame";
        Integer id = game.getRevealedPublicObjectives().getOrDefault(flame, null);

        boolean added = id == null;
        if (added) {
            id = game.addCustomPO(flame, 1);
        }
        game.scorePublicObjective(player.getUserID(), id);
        Helper.checkEndGame(game, player);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                RelicExploreTexts.withPlayer(
                                Msg.of("explore.relic.silverFlame.scored"), player, PlayerForm.REPRESENTATION)
                        .with("added", added ? "yes" : "no"),
                RelicExploreTexts.lang(player),
                game);
        ButtonHelper.deleteAllButtons(event);
        FractureService.enterPlayOrExplain(null, game, player, null);
    }

    private void resolveSilverFlamePurge(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile homeSystem = player.getHomeSystemTile();
        if (homeSystem == null) {
            MessageHelper.sendMessageToCorrectChannel(player, Msg.of("explore.relic.silverFlame.noHomeSystem"));
            BotLogger.error(Constants.jazzPing() + " Missing Home System");
            return;
        }

        game.setStoredValue("silverFlamed", player.getFaction());

        // count units
        Map<UnitKey, Integer> allUnitsCount = new HashMap<>();
        List<UnitType> singles = List.of(UnitType.Infantry, UnitType.Fighter);
        for (UnitHolder uh : homeSystem.getUnitHolders().values()) {
            for (UnitKey key : uh.getUnitsByState().keySet()) {
                int uhAmt = singles.contains(key.unitType()) ? 1 : uh.getUnitCount(key);
                allUnitsCount.put(key, allUnitsCount.getOrDefault(key, 0) + uhAmt);
            }
        }

        // purge units
        StringBuilder purgedUnitLines = new StringBuilder();
        for (Entry<UnitKey, Integer> entry : allUnitsCount.entrySet()) {
            UnitKey key = entry.getKey();
            Player owner = game.getPlayerFromColorOrFaction(key.colorID());
            if (owner == null) continue;

            int quantity = entry.getValue();
            owner.setUnitCap(key.asyncID(), owner.getUnitCap(key.asyncID()) - quantity);
            purgedUnitLines
                    .append("\n> ")
                    .append(owner.fogSafeEmoji())
                    .append(key.unitEmoji())
                    .append(" (x")
                    .append(quantity)
                    .append(")");
        }

        // Post messages
        String message = "## " + rep() + " was used to purge the " + player.fogSafeEmoji() + " home system in "
                + game.getName() + ".";

        if (!allUnitsCount.isEmpty()) {
            message += "\nAlso purged the following units from the game:" + purgedUnitLines;
        }
        DisasterWatchHelper.sendMessageInFlameWatch(game, message);
        String localMessage = RelicExploreTexts.text(
                RelicExploreTexts.withRaw(Msg.of("explore.relic.silverFlame.purged"), "relic", rep())
                        .with("emoji", Arg.raw(player.fogSafeEmoji()))
                        .with("game", Arg.raw(game.getName()))
                        .with("units", allUnitsCount.isEmpty() ? "no" : "yes"),
                player);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), localMessage + purgedUnitLines);

        // remove all planets
        boolean controlsAPlanet = false;
        for (Planet planet : homeSystem.getPlanetUnitHolders()) {
            for (Player p : game.getRealPlayers()) {
                if (p.hasPlanet(planet.getName())) p.removePlanet(buttonID);
            }
            if (!planet.isSpaceStation(game)
                    && player.getPlanetsForScoring(false).contains(planet)) {
                controlsAPlanet = true;
            }
        }

        game.removeTile(homeSystem.getPosition());
        String planetTileName = AliasHandler.resolveTile("silver_flame");
        Tile tile = new Tile(planetTileName, homeSystem.getPosition());
        AddTileService.addTile(game, tile);
        FractureService.enterPlayOrExplain(null, game, player, null);
        ButtonHelper.deleteAllButtons(event);

        if (controlsAPlanet && player.getSecretsUnscored().containsKey("bam")) {
            List<Button> scoreButtons = new ArrayList<>();
            String ffcc = player.factionButtonChecker();
            SupportedLanguage ownerLang = Lang.of(player);
            scoreButtons.add(Buttons.green(
                    ffcc + "scoreSilverFlameBAM",
                    Msg.of("explore.relic.silverFlame.scoreMartyr.button"),
                    ownerLang,
                    CardEmojis.SecretObjectiveAlt));
            scoreButtons.add(Buttons.declineDeleteButtons(ownerLang));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    Msg.of("explore.relic.silverFlame.offerMartyr"),
                    ownerLang,
                    game,
                    scoreButtons);
        }
    }

    @ButtonHandler("scoreSilverFlameBAM")
    private void scoreSilverFlameBAM(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Map<String, Integer> secretObjectives = player.getSecrets();
        Integer idValue = null;
        if (secretObjectives != null && !secretObjectives.isEmpty()) {
            for (Map.Entry<String, Integer> so : secretObjectives.entrySet()) {
                if ("bam".equals(so.getKey())) {
                    idValue = so.getValue();
                    break;
                }
            }
        }
        if (idValue == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("explore.relic.silverFlame.martyrNotFound"), game);
            return;
        }
        MessageChannel channel = game.isFowMode() ? player.getCardsInfoThread() : game.getMainGameChannel();
        SecretObjectiveHelper.scoreSO(event, game, player, idValue, channel);
        if (!game.isFowMode() && (player.getTotalVictoryPoints() == game.getVp())) {
            DisasterWatchHelper.sendMessageInFlameWatch(
                    game,
                    "### Just According to _Keikaku_ - " + player.getRepresentation() + " has won " + game.getName()
                            + " by scoring _Become A Martyr_.");
        } else if (!game.isFowMode()) {
            DisasterWatchHelper.sendMessageInFlameWatch(
                    game,
                    "### Every _Silver Flame_ has a silver lining; " + player.getRepresentation()
                            + " has scored _Become A Martyr_ in " + game.getName() + ".");
        }
    }
}
