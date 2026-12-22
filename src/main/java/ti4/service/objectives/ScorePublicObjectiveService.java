package ti4.service.objectives;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraAbilityHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.BreakthroughHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.StatusHelper;
import ti4.helpers.thirtyk.ThirtyKExploreHooks;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.fow.FowScoringStatusService;
import ti4.service.game.EndedGameScoringGuardService;
import ti4.service.info.ListPlayerInfoService;
import ti4.service.leader.HeroUnlockCheckService;

@UtilityClass
public class ScorePublicObjectiveService {

    public static void scorePO(GenericInteractionCreateEvent event, Game game, Player player, int poID) {
        MessageChannel channel = player.getCorrectChannel();
        if (EndedGameScoringGuardService.sendPromptIfGameEnded(game, channel)) {
            return;
        }
        String both = getNameNEMoji(game, poID);
        String poName = both.split("_")[0];
        String id = "";
        Map<String, Integer> revealedPublicObjectives = game.getRevealedPublicObjectives();
        for (Map.Entry<String, Integer> po : revealedPublicObjectives.entrySet()) {
            if (po.getValue().equals(poID)) {
                id = po.getKey();
                break;
            }
        }
        if (Mapper.getPublicObjective(id) != null && event instanceof ButtonInteractionEvent) {
            int threshold = ListPlayerInfoService.getObjectiveThreshold(id, game);
            int playerProgress = ListPlayerInfoService.getPlayerProgressOnObjective(id, game, player);
            if (playerProgress < threshold) {
                MessageHelper.sendMessageToCorrectChannel(
                        player,
                        Msg.of("status.score.requirementsNotMet")
                                .with("faction", Arg.raw(player.getFactionEmoji()))
                                .with("objective", Arg.raw(poName))
                                .with("progress", Arg.raw(String.valueOf(playerProgress)))
                                .with("threshold", Arg.raw(String.valueOf(threshold)))
                                .with("id", Arg.raw(String.valueOf(poID))));
                return;
            }
        }
        boolean scored = game.scorePublicObjective(player.getUserID(), poID);
        if (!"action".equalsIgnoreCase(game.getPhaseOfGame())) {
            game.setStoredValue(player.getFaction() + "round" + game.getRound() + "PO", poName);
            FowScoringStatusService.refresh(game, player);
        }
        if (!scored) {
            MessageHelper.sendMessageToCorrectChannel(
                    player, Msg.of("status.score.notFound").with("faction", Arg.raw(player.getFactionEmoji())));
        } else {
            StatusHelper.recordObjectiveScored(game, player, id, "PUBLIC");
            int tgBefore = player.getTg();
            informAboutScoring(event, channel, game, player, poID);
            ThirtyKExploreHooks.afterPublicObjectiveScored(game, player, id, tgBefore);
            KaloraAbilityHandler.onPublicObjectiveScored(game, player, id);
            for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                if (p2.hasLeaderUnlocked("syndicatecommander")
                        && p2.getAbilityNeighbours().contains(player)) {
                    p2.setTg(p2.getTg() + 1);
                    // TODO: message names the Tnelis commander (Fillipo Rois); should it be the Syndicate commander?
                    String msg = Msg.of("status.scoringBonus.neighbor")
                            .with("player", p2.getRepresentationUnfogged())
                            .with("before", p2.getTg() - 1)
                            .with("after", p2.getTg())
                            .build(game);
                    MessageHelper.sendMessageToChannel(p2.getCorrectChannel(), msg);
                    ButtonHelperAbilities.pillageCheck(p2, game);
                    // TODO: p2 gained the trade good; should this be resolveArtunoCheck(p2, 1)?
                    ButtonHelperAgents.resolveArtunoCheck(player, 1);
                }
            }
        }
        Helper.checkEndGame(game, player);
    }

    private static String getNameNEMoji(Game game, int poID) {
        String id = "";
        Map<String, Integer> revealedPublicObjectives = game.getRevealedPublicObjectives();
        for (Map.Entry<String, Integer> po : revealedPublicObjectives.entrySet()) {
            if (po.getValue().equals(poID)) {
                id = po.getKey();
                break;
            }
        }
        Map<String, String> publicObjectivesState1 = Mapper.getPublicObjectivesStage1();
        Map<String, String> publicObjectivesState2 = Mapper.getPublicObjectivesStage2();
        String poName1 = publicObjectivesState1.get(id);
        String poName2 = publicObjectivesState2.get(id);
        String poName = CustomObjective.englishName(id);
        String emojiName = "Custom";
        if (poName1 != null) {
            poName = poName1;
            emojiName = CardEmojis.Public1alt.toString();
        } else if (poName2 != null) {
            poName = poName2;
            emojiName = CardEmojis.Public2alt.toString();
        }
        return poName + "_" + emojiName;
    }

    private static void informAboutScoring(
            GenericInteractionCreateEvent event, MessageChannel channel, Game game, Player player, int poID) {
        String both = getNameNEMoji(game, poID);
        String id = "";
        Map<String, Integer> revealedPublicObjectives = game.getRevealedPublicObjectives();
        for (Map.Entry<String, Integer> po : revealedPublicObjectives.entrySet()) {
            if (po.getValue().equals(poID)) {
                id = po.getKey();
                break;
            }
        }
        String poName = both.split("_")[0];
        String emojiName = both.split("_")[1];

        String message = Msg.of("status.score.scored")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("emoji", Arg.raw(emojiName))
                .with("objective", Arg.raw(poName))
                .build(Lang.of(player));
        MessageHelper.sendMessageToChannel(channel, message);
        if (game.isFowMode()) {
            FoWHelper.pingAllPlayersWithFullStats(game, event, player, message);
        }
        HeroUnlockCheckService.checkIfHeroUnlocked(game, player);
        if (player.hasAbility("dark_purpose") && !poName.toLowerCase().contains("custodian")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " "
                            + Msg.of("status.scoringBonus.dark").build(game));
            List<Button> buttons = ButtonHelper.getGainCCButtons(player);
            String message2 = player.getRepresentationUnfogged()
                    + Msg.of("status.scoringBonus.tokens").build(game) + " "
                    + player.getCCRepresentation()
                    + Msg.of("status.scoringBonus.gain").build(game);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
        }
        if (game.isMuaatManiaMode()) {
            ButtonHelper.offerMMBoon(player, game);
        }
        if (player.hasTech("tf-yinascendant") && !poName.toLowerCase().contains("custodian")) {
            SupportedLanguage lang = Lang.of(player);
            MessageHelper.sendMessageToCorrectChannel(
                    player,
                    Msg.of("status.score.yinAscendant").with("player", Arg.player(player, PlayerForm.REPRESENTATION)));
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.drawOneAbility(Lang.of(game)));
            buttons.add(Buttons.drawOneUnitUpgrade(Lang.of(game)));
            buttons.add(Buttons.green(
                    "drawSingularNewSpliceCard_genome", Msg.of("status.score.yinAscendant.genome.button"), lang));
            buttons.add(Buttons.doneRedDeleteButtons(lang));
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player,
                    Msg.of("status.score.yinAscendant.resolve").with("player", Arg.player(player, PlayerForm.UNFOGGED)),
                    buttons);
        }
        if (!poName.toLowerCase().contains("custodian")
                && (player.hasAbility("yin_breakthrough") || player.hasUnlockedBreakthrough("yinbt"))) {
            boolean soToPo = false;
            for (String so : game.getSoToPoList()) {
                if (Mapper.getSecretObjectivesJustNames().get(so) != null
                        && Mapper.getSecretObjectivesJustNames().get(so).equalsIgnoreCase(id)) {
                    soToPo = true;
                }
            }
            if (Mapper.getPublicObjective(id) != null || Mapper.getSecretObjective(id) != null || soToPo) {
                BreakthroughHelper.resolveYinBreakthroughAbility(game, player);
            }
        }
        String idC = "";
        for (Entry<String, Integer> po : game.getRevealedPublicObjectives().entrySet()) {
            if (po.getValue().equals(poID)) {
                idC = po.getKey();
                break;
            }
        }
        if (ButtonHelperHeroes.isToldarHeroObjective(game, idC)) {
            Player p2 = game.getPlayerFromColorOrFaction(game.getStoredValue("toldarHeroPlayer"));
            if (p2 != null && !p2.getFaction().equalsIgnoreCase(player.getFaction())) {
                MessageHelper.sendMessageToChannel(
                        p2.getCorrectChannel(),
                        p2.getRepresentation() + " "
                                + Msg.of("status.scoringBonus.draw").build(game));
                DrawSecretService.drawSO(event, game, p2);
            }
        }
        if (game.isOmegaPhaseMode()) {
            // Omega Phase objectives require you to have, not spend. Skip all the spending checks.
            return;
        }
        if (poName.toLowerCase().contains("sway the council")
                || poName.toLowerCase().contains("erect a monument")
                || poName.toLowerCase().contains("found a golden age")
                || poName.toLowerCase().contains("amass wealth")
                || poName.toLowerCase().contains("manipulate galactic law")
                || poName.toLowerCase().contains("hold vast reserves")) {
            SupportedLanguage lang = Lang.of(player);
            String exhaustPrompt = Msg.of("status.score.exhaustPlanets")
                    .with("player", Arg.player(player, PlayerForm.UNFOGGED))
                    .build(lang);
            String message2 = exhaustPrompt;
            if (player.hasLeaderUnlocked("xxchahero")
                    && (poName.toLowerCase().contains("amass wealth")
                            || poName.toLowerCase().contains("hold vast reserves"))) {
                message2 +=
                        "\n" + Msg.of("status.score.exhaustPlanets.xxchaHero").build(lang);
            }
            List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "both");
            List<Integer> unfollowedSCs = player.getUnfollowedSCs();
            if (unfollowedSCs != null
                    && !unfollowedSCs.contains(1)
                    && !game.getPhaseOfGame().contains("action")
                    && !unfollowedSCs.contains(6)
                    && !unfollowedSCs.contains(7)) {
                message2 = exhaustPrompt;
                game.setStoredValue("resetSpend", "sup");
                for (String planet : player.getPlanets()) {
                    if (!player.getExhaustedPlanets().contains(planet)) {
                        player.exhaustPlanet(planet);
                        player.addSpentThing(planet);
                    }
                }
                message2 += "\n" + Helper.buildSpentThingsMessage(player, game, "both");
                buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "both");
            }
            buttons.add(Buttons.doneExhaustingPlanets(lang));
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
        }
        if (poName.contains("Negotiate Trade Routes")) {
            deductTradeGoods(player, 5);
        }
        if (poName.contains("Centralize Galactic Trade")) {
            deductTradeGoods(player, 10);
        }
        if ("lead".equals(id)) {
            handleLeadFromTheFront(event, game, player);
        }
        if (poName.contains("Galvanize the People")) {
            int currentStrat = player.getStrategicCC();
            int currentTact = player.getTacticalCC();
            int requiredSpend = 6;
            if (player.hasRelicReady("emelpar")) {
                requiredSpend--;
            }
            if (currentStrat + currentTact >= requiredSpend) {
                if (currentStrat >= requiredSpend) {
                    for (int x = 0; x < requiredSpend; x++) {
                        ButtonHelperCommanders.resolveMuaatCommanderCheck(
                                player,
                                game,
                                event,
                                Msg.of("common.commanders.muaat.reason.scored")
                                        .with("emoji", Arg.emoji(CardEmojis.Public2))
                                        .with("objective", Arg.model(ModelType.PUBLIC_OBJECTIVE, "galvanize")));
                    }
                    player.setStrategicCC(currentStrat - requiredSpend);
                    MessageHelper.sendMessageToCorrectChannel(
                            player,
                            Msg.of("status.score.galvanize.fromStrategy")
                                    .withPlayer(player, PlayerForm.REPRESENTATION)
                                    .with("before", Arg.raw(String.valueOf(currentStrat)))
                                    .with("after", Arg.raw(String.valueOf(player.getStrategicCC()))));
                } else {
                    String currentCC = player.getCCRepresentation();
                    int subtract = requiredSpend - currentStrat;
                    for (int x = 0; x < currentStrat; x++) {
                        ButtonHelperCommanders.resolveMuaatCommanderCheck(
                                player,
                                game,
                                event,
                                Msg.of("common.commanders.muaat.reason.scored")
                                        .with("emoji", Arg.emoji(CardEmojis.Public2))
                                        .with("objective", Arg.model(ModelType.PUBLIC_OBJECTIVE, "galvanize")));
                    }
                    player.setStrategicCC(0);
                    player.setTacticalCC(currentTact - subtract);
                    if (currentStrat == 0) {
                        MessageHelper.sendMessageToCorrectChannel(
                                player,
                                Msg.of("status.score.galvanize.fromTactic")
                                        .withPlayer(player, PlayerForm.REPRESENTATION)
                                        .with("before", Arg.raw(currentCC))
                                        .with("after", Arg.raw(player.getCCRepresentation())));
                    } else {
                        MessageHelper.sendMessageToCorrectChannel(
                                player,
                                Msg.of("status.score.galvanize.fromBoth")
                                        .withPlayer(player, PlayerForm.REPRESENTATION)
                                        .with("tactic", Arg.raw(String.valueOf(subtract)))
                                        .with("strategy", Arg.raw(String.valueOf(currentStrat)))
                                        .with("before", Arg.raw(currentCC))
                                        .with("after", Arg.raw(player.getCCRepresentation())));
                    }
                }
            } else {
                MessageHelper.sendMessageToCorrectChannel(
                        player,
                        Msg.of("status.score.commandTokensShort")
                                .withPlayer(player, PlayerForm.REPRESENTATION)
                                .with("amount", Arg.raw("6")));
            }
        }
    }

    private static void handleLeadFromTheFront(GenericInteractionCreateEvent event, Game game, Player player) {
        boolean hasReadiedEmelpar = player.hasRelicReady("emelpar");
        int requiredSpend = hasReadiedEmelpar ? 2 : 3;

        int currentStrat = player.getStrategicCC();
        int currentTact = player.getTacticalCC();

        if (currentStrat + currentTact < requiredSpend) {
            MessageHelper.sendMessageToCorrectChannel(
                    player,
                    Msg.of("status.score.commandTokensShort")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .with("amount", Arg.raw(String.valueOf(requiredSpend))));
            return;
        }

        int spentFromStrat = Math.min(currentStrat, requiredSpend);
        for (int x = 0; x < spentFromStrat; x++) {
            ButtonHelperCommanders.resolveMuaatCommanderCheck(
                    player,
                    game,
                    event,
                    Msg.of("common.commanders.muaat.reason.scored")
                            .with("emoji", Arg.emoji(CardEmojis.Public1))
                            .with("objective", Arg.model(ModelType.PUBLIC_OBJECTIVE, "lead")));
        }
        player.setStrategicCC(currentStrat - spentFromStrat);

        int spentFromTactics = requiredSpend - spentFromStrat;
        player.setTacticalCC(currentTact - spentFromTactics);

        MessageHelper.sendMessageToCorrectChannel(
                player,
                Msg.of("status.score.leadFromTheFront.spent")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("strategy", Arg.count(spentFromStrat))
                        .with("tactic", Arg.count(spentFromTactics))
                        .with("emelpar", Arg.raw(hasReadiedEmelpar ? "yes" : "no")));
        if ("action".equalsIgnoreCase(game.getPhaseOfGame())) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.REDISTRIBUTE_CCs);
            buttons.add(Buttons.declineDeleteButtonsGray(Lang.of(player)));
            MessageHelper.sendMessageToCorrectChannelWithButtons(player, Msg.of("status.score.redistribute"), buttons);
        }
    }

    private static void deductTradeGoods(Player player, int amount) {
        int oldtg = player.getTg();
        if (oldtg < amount) {
            MessageHelper.sendMessageToCorrectChannel(
                    player, Msg.of("status.score.tradeGoodsShort").with("amount", Arg.raw(String.valueOf(amount))));
            return;
        }
        player.setTg(oldtg - amount);
        MessageHelper.sendMessageToCorrectChannel(
                player,
                Msg.of("status.score.tradeGoodsDeducted")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("amount", Arg.raw(String.valueOf(amount)))
                        .with("before", Arg.raw(String.valueOf(oldtg)))
                        .with("after", Arg.raw(String.valueOf(player.getTg()))));
    }
}
