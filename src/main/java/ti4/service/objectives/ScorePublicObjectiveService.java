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
                MessageHelper.sendMessageToChannel(
                        channel,
                        player.getFactionEmoji() + ", the bot does not believe you meet the requirements to score "
                                + poName + ". The bot has you at " + playerProgress + "/" + threshold
                                + ". If this is a mistake, please report and then you can manually score via `/status po_score` with the number ID of `"
                                + poID + "`.");
                return;
            }
        }
        boolean scored = game.scorePublicObjective(player.getUserID(), poID);
        if (!"action".equalsIgnoreCase(game.getPhaseOfGame())) {
            game.setStoredValue(player.getFaction() + "round" + game.getRound() + "PO", poName);
            FowScoringStatusService.refresh(game, player);
        }
        if (!scored) {
            MessageHelper.sendMessageToChannel(
                    channel,
                    player.getFactionEmoji() + ", no such public objective ID found, or already scored, please retry.");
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
                    String msg = p2.getRepresentationUnfogged() + ", you gained 1 trade good"
                            + " due to your neighbor scoring a public objective while you have Fillipo Rois, the Tnelis commander."
                            + " Your trade goods went from " + (p2.getTg() - 1) + " -> " + p2.getTg() + ".";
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

        String message = player.getRepresentation() + " scored " + emojiName + " _" + poName + "_.";
        MessageHelper.sendMessageToChannel(channel, message);
        if (game.isFowMode()) {
            FoWHelper.pingAllPlayersWithFullStats(game, event, player, message);
        }
        HeroUnlockCheckService.checkIfHeroUnlocked(game, player);
        if (player.hasAbility("dark_purpose") && !poName.toLowerCase().contains("custodian")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " gains 1 command token from **Dark Purpose**.");
            List<Button> buttons = ButtonHelper.getGainCCButtons(player);
            String message2 = player.getRepresentationUnfogged() + ", your current command tokens are "
                    + player.getCCRepresentation() + ". Use buttons to gain 1 command token.";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
        }
        if (game.isMuaatManiaMode()) {
            ButtonHelper.offerMMBoon(player, game);
        }
        if (player.hasTech("tf-yinascendant") && !poName.toLowerCase().contains("custodian")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), player.getRepresentation() + " gains 1 card due to _Yin Ascendant_.");
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.DRAW_1_ABILITY);
            buttons.add(Buttons.DRAW_1_UNIT_UPGRADE);
            buttons.add(Buttons.green("drawSingularNewSpliceCard_genome", "Draw 1 Genome"));
            buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
            String message2 = player.getRepresentationUnfogged() + ", please use these buttons to resolve.";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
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
                        p2.getRepresentation() + " draws 1 secret objective due to their Toldar hero ability.");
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
            String message2 = player.getRepresentationUnfogged()
                    + ", please choose the planets you wish to exhaust to score the objective.";
            if (player.hasLeaderUnlocked("xxchahero")
                    && (poName.toLowerCase().contains("amass wealth")
                            || poName.toLowerCase().contains("hold vast reserves"))) {
                message2 +=
                        "\n-# NB: Xxekir Grom, the Xxcha hero, treats the combined value of each planet you exhaust as"
                                + " __both__ its resources and its influence, so one planet can count toward the resource and the influence requirement of this objective.";
            }
            List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "both");
            List<Integer> unfollowedSCs = player.getUnfollowedSCs();
            if (unfollowedSCs != null
                    && !unfollowedSCs.contains(1)
                    && !game.getPhaseOfGame().contains("action")
                    && !unfollowedSCs.contains(6)
                    && !unfollowedSCs.contains(7)) {
                message2 = player.getRepresentationUnfogged()
                        + ", please choose the planets you wish to exhaust to score the objective.";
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
            Button DoneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS;
            buttons.add(DoneExhausting);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
        }
        if (poName.contains("Negotiate Trade Routes")) {
            int oldtg = player.getTg();
            if (oldtg > 4) {
                player.setTg(oldtg - 5);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + ", automatically deducted 5 trade goods (" + oldtg + "->"
                                + player.getTg() + ").");
            } else {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        "Didn't deduct 5 trade goods because you don't have 5 trade goods.");
            }
        }
        if (poName.contains("Centralize Galactic Trade")) {
            int oldtg = player.getTg();
            if (oldtg > 9) {
                player.setTg(oldtg - 10);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + ", automatically deducted 10 trade goods (" + oldtg + "->"
                                + player.getTg() + ").");
            } else {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        "Didn't deduct 10 trade goods because you don't have 10 trade goods.");
            }
        }
        if (poName.contains("Lead From the Front")) {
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
                                player, game, event, "scored " + CardEmojis.Public2 + " _Galvanize the People_.");
                    }
                    player.setStrategicCC(currentStrat - requiredSpend);
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getRepresentation()
                                    + ", 6 command tokens have automatically been deducted from your strategy pool ("
                                    + currentStrat + "->" + player.getStrategicCC() + ")");
                } else {
                    String currentCC = player.getCCRepresentation();
                    int subtract = requiredSpend - currentStrat;
                    for (int x = 0; x < currentStrat; x++) {
                        ButtonHelperCommanders.resolveMuaatCommanderCheck(
                                player, game, event, "scored " + CardEmojis.Public2 + " _Galvanize the People_.");
                    }
                    player.setStrategicCC(0);
                    player.setTacticalCC(currentTact - subtract);
                    if (currentStrat == 0) {
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                player.getRepresentation()
                                        + ", 6 command tokens have automatically been deducted from your tactic pool ("
                                        + currentCC + "->" + player.getCCRepresentation() + ")");
                    } else {
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                player.getRepresentation()
                                        + ", " + subtract + " and " + currentStrat
                                        + " command tokens (6 total) have automatically been deducted from your tactic and/or strategy pools respectively ("
                                        + currentCC + "->" + player.getCCRepresentation() + ")");
                    }
                }
            } else {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + ", you do not have 6 command tokens in your tactic and/or strategy pools. No command tokens have been removed.");
            }
        }
    }

    private static void handleLeadFromTheFront(GenericInteractionCreateEvent event, Game game, Player player) {
        boolean hasReadiedEmelpar = player.hasRelicReady("emelpar");
        int requiredSpend = hasReadiedEmelpar ? 2 : 3;

        int currentStrat = player.getStrategicCC();
        int currentTact = player.getTacticalCC();

        if (currentStrat + currentTact < requiredSpend) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    String.format(
                            "%s, you do not have %d command tokens in your tactic and/or strategy pools. No command tokens have been removed.",
                            player.getRepresentation(), requiredSpend));
            return;
        }

        int spentFromStrat = Math.min(currentStrat, requiredSpend);
        for (int x = 0; x < spentFromStrat; x++) {
            ButtonHelperCommanders.resolveMuaatCommanderCheck(
                    player, game, event, "scored " + CardEmojis.Public1 + " _Lead from the Front_.");
        }
        player.setStrategicCC(currentStrat - spentFromStrat);

        int spentFromTactics = requiredSpend - spentFromStrat;
        player.setTacticalCC(currentTact - spentFromTactics);

        StringBuilder commandTokenMessage = new StringBuilder();
        commandTokenMessage.append(player.getRepresentation());

        if (spentFromStrat > 0) {
            commandTokenMessage.append(String.format(
                    " %d command token%s %s deducted from your strategy pool.",
                    spentFromStrat, spentFromStrat == 1 ? "" : "s", spentFromStrat == 1 ? "was" : "were"));
        }

        if (spentFromTactics > 0) {
            commandTokenMessage.append(String.format(
                    " %d command token%s %s deducted from your tactic pool.",
                    spentFromTactics, spentFromTactics == 1 ? "" : "s", spentFromTactics == 1 ? "was" : "were"));
        }

        if (hasReadiedEmelpar) {
            commandTokenMessage.append(" Scepter of Emelpar was used.");
        }

        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), commandTokenMessage.toString());
        if ("action".equalsIgnoreCase(game.getPhaseOfGame())) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.REDISTRIBUTE_CCs);
            buttons.add(Buttons.gray("deleteButtons", "Decline"));
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "You may have wanted to spend differently than how the CCs were automatically spent. You can use this button to rearrange what you spent.",
                    buttons);
        }
    }
}
