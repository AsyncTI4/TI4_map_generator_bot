package ti4.service.info;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.franken.FrankenAlternateTextService;

@UtilityClass
public class LeaderInfoService {

    public static void sendLeadersInfo(Game game, Player player, GenericInteractionCreateEvent event) {
        String headerText = player.getRepresentationNoPing() + " Somebody" + CommandHelper.getHeaderText(event);
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, headerText);
        sendLeadersInfo(game, player);
    }

    public static void sendLeadersInfo(Game game, Player player) {
        // LEADERS
        SupportedLanguage language = Lang.of(player);
        List<MessageEmbed> leaderEmbeds = getPlayersLeaderEmbeds(player, language);
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCardsInfoThread(), "**Leaders Information:**", leaderEmbeds, getLeaderButtons());

        // PROMISSORY NOTES
        List<MessageEmbed> allianceEmbeds = new ArrayList<>();
        Map<String, Integer> promissoryNotes = player.getPromissoryNotes();
        List<String> promissoryNotesInPlayArea = player.getPromissoryNotesInPlayArea();
        if (promissoryNotes != null) {
            // PLAY AREA PROMISSORY NOTES
            for (Map.Entry<String, Integer> pn : promissoryNotes.entrySet()) {
                if (promissoryNotesInPlayArea.contains(pn.getKey())) {
                    PromissoryNoteModel pnModel = Mapper.getPromissoryNote(pn.getKey());
                    if ("Alliance".equals(pnModel.getName())) {
                        String color = pnModel.getColor().orElse(null);
                        for (Player otherPlayer : game.getPlayers().values()) {
                            if (otherPlayer.getColor().equalsIgnoreCase(color)) {
                                Leader playerLeader = otherPlayer.unsafeGetLeader(Constants.COMMANDER);
                                if (playerLeader == null) {
                                    continue;
                                }
                                allianceEmbeds.add(playerLeader.getLeaderEmbed(null, language));
                            }
                        }
                    }
                }
            }
        }
        if (!allianceEmbeds.isEmpty()) {
            MessageHelper.sendMessageToChannelWithEmbeds(
                    player.getCardsInfoThread(), "**Alliance Commanders:**", allianceEmbeds);
        }

        // ADD YSSARIL AGENT REFERENCE
        List<MessageEmbed> yssarilEmbeds = new ArrayList<>();
        if (player.hasLeader("yssarilagent")) {
            for (Player otherPlayer : game.getPlayers().values()) {
                if (otherPlayer != player) {
                    for (String leaderID : otherPlayer.getLeaderIDs()) {
                        if (leaderID.contains("agent") && (Mapper.getLeader(leaderID) != null)) {
                            yssarilEmbeds.add(FrankenAlternateTextService.getLeaderEmbed(
                                    game,
                                    Mapper.getLeader(leaderID),
                                    false,
                                    true,
                                    false,
                                    false,
                                    game.isTwilightsFallMode(),
                                    language));
                        }
                    }
                }
            }
        }
        if (!yssarilEmbeds.isEmpty()) {
            MessageHelper.sendMessageToChannelWithEmbeds(
                    player.getCardsInfoThread(),
                    LeaderEmojis.YssarilAgent + "**Clever, Clever Agents:**",
                    yssarilEmbeds);
        }

        // ADD MAHACT IMPERIA REFERENCE
        List<MessageEmbed> imperiaEmbeds = new ArrayList<>();
        if (player.hasAbility("imperia") || player.hasAbility("imperia_y")) {
            for (Player otherPlayer : game.getPlayers().values()) {
                if (otherPlayer != player) {
                    if (player.getMahactCC().contains(otherPlayer.getColor())) {
                        Leader leader = otherPlayer.unsafeGetLeader(Constants.COMMANDER);
                        if (leader == null) {
                            continue;
                        }
                        imperiaEmbeds.add(leader.getLeaderEmbed(game, language));
                    }
                }
            }
        }
        if (!imperiaEmbeds.isEmpty()) {
            MessageHelper.sendMessageToChannelWithEmbeds(
                    player.getCardsInfoThread(),
                    "**Commanders from " + FactionEmojis.Mahact + " Imperia:**",
                    imperiaEmbeds);
        }

        List<MessageEmbed> lichEmbeds = new ArrayList<>();
        Player lichPoolOwner = game.getRevenantCommanderOwner(player);
        if (lichPoolOwner != null) {
            for (Player otherPlayer : game.getRealPlayers()) {
                if (otherPlayer.equals(lichPoolOwner)
                        || lichPoolOwner.getDebtTokenCount(otherPlayer.getColor(), "lich") < 1) {
                    continue;
                }

                Leader commander = game.getRevenantLichCommander(lichPoolOwner, otherPlayer);
                if (commander != null) {
                    lichEmbeds.add(Game.getUnlockedLeaderCopy(commander).getLeaderEmbed(game, language));
                }
            }
        }
        if (!lichEmbeds.isEmpty()) {
            MessageHelper.sendMessageToChannelWithEmbeds(
                    player.getCardsInfoThread(),
                    "**Commanders from " + FactionEmojis.revenant + " Allure of Darkness:**",
                    lichEmbeds);
        }
    }

    private static List<Button> getLeaderButtons() {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.REFRESH_LEADER_INFO);
        return buttons;
    }

    private static List<MessageEmbed> getPlayersLeaderEmbeds(Player player, SupportedLanguage language) {
        List<MessageEmbed> embeds = new ArrayList<>();
        for (Leader leader : player.getLeaders()) {
            embeds.add(leader.getLeaderEmbed(player.getGame(), language));
        }
        return embeds;
    }
}
