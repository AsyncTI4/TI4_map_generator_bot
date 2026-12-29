package ti4.service.leader;

import lombok.experimental.UtilityClass;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.AsynchronousLeviesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantUnitsHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.CombatTempModHelper;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.LeaderModel;
import ti4.model.TemporaryCombatModifierModel;
import ti4.service.emoji.MiscEmojis;
import ti4.service.franken.FrankenAlternateTextService;

@UtilityClass
public class ExhaustLeaderService {

    public static void offerAfterAgentAbilityExhaust(Game game) {
        TheodisiMonumentsHandler.offerHallOfReverence(game);
    }

    public static void exhaustLeader(Game game, Player player, Leader leader) {
        exhaustLeader(game, player, leader, null);
    }

    public static void exhaustLeader(Game game, Player player, Leader leader, Integer tgCount) {
        leader.setExhausted(true);
        LeaderModel leaderModel = leader.getLeaderModel().orElse(null);
        String message = "Exhausted: ";
        if (leaderModel != null) {
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(),
                    message,
                    FrankenAlternateTextService.getLeaderEmbed(
                            game, leaderModel, false, true, false, false, game.isTwilightsFallMode()));
        } else {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message + leader.getId());
        }

        if (Constants.AGENT.equals(leader.getType())) {
            AsynchronousLeviesHandler.offer(game, player);
            boolean isRevenantRisingAttachedAgent =
                    RevenantBreakthroughHandler.isRevenantRisingAttachedAgent(game, player, leader);
            if (!isRevenantRisingAttachedAgent && player.hasUnit("revenant_mech")) {
                RevenantUnitsHandler.doRevenantMechCheck(game, player);
            }
            if (!isRevenantRisingAttachedAgent) {
                RevenantTechHandler.getProduceShipsInSystemsWithShipsButtons(game, player);
            }
        }

        if (tgCount != null) {
            StringBuilder sb = new StringBuilder();
            leader.setTgCount(tgCount);
            String leaderName = leaderModel.getName();
            if ("nomadagentartuno".equals(leaderModel.getId())) {
                leaderName = "Artuno the Betrayer, a Nomad agent";
            }

            sb.append(tgCount)
                    .append(" trade good")
                    .append(tgCount == 1 ? "" : "s")
                    .append(" were placed on top of ")
                    .append(leaderName)
                    .append(".");
            if (leader.getTgCount() != tgCount) {
                sb.append(" *(")
                        .append(tgCount)
                        .append(MiscEmojis.getTGorNomadCoinEmoji(game))
                        .append(" total)*\n");
            }
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), sb.toString());
        }

        TemporaryCombatModifierModel possibleCombatMod = CombatTempModHelper.getPossibleTempModifier(
                Constants.LEADER, leader.getId(), player.getNumberOfTurns());
        if (possibleCombatMod != null) {
            player.addNewTempCombatMod(possibleCombatMod);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.combatModifierAppliedNextTime").build(game));
        }
        if (game.isTwilightsFallMode()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "### Note that in Twilight's Fall, genomes can be cancelled by the _Shatter_ action card."
                            + " You are encouraged to ping the table and ask for any *Shatter*s if this genome is important, and likely to be _Shatter_'d."
                            + " Otherwise, just assume no _Shatter_ and fix later if necessary.");
        }
        RevenantBreakthroughHandler.exhaustRevenantRisingForAttachedAgent(game, player, leader);
    }
}
