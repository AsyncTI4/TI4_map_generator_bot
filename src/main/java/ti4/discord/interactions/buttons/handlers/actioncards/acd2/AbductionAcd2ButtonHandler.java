package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
class AbductionAcd2ButtonHandler {

    @ButtonHandler("resolveAbduction")
    public static void resolveAbduction(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : player.getAbilityNeighbours()) {
            if (p2 == player) continue;
            for (Leader leader : p2.getLeaders()) {
                boolean isAgent = Constants.AGENT.equals(leader.getType());
                boolean isUnlockedCommander = Constants.COMMANDER.equals(leader.getType()) && !leader.isLocked();
                if (!isAgent && !isUnlockedCommander) {
                    continue;
                }
                String label = leader.getName()
                        + (game.isFowMode() ? "" : " (" + p2.getFactionModel().getShortName() + ")");
                buttons.add(Buttons.gray(
                        player.factionButtonChecker() + "abductionTake_" + p2.getFaction() + "_" + leader.getId(),
                        label));
            }
        }
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("ac.effect.noAgents").with("player", player.getRepresentationUnfogged()),
                                    Lang.of(game),
                                    game));
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.agent").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("abductionTake_")
    public static void resolveAbductionTake(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("abductionTake_", "").split("_", 2);
        ButtonHelper.deleteMessage(event);
        if (parts.length < 2) {
            return;
        }
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        Leader leader = target == null ? null : target.unsafeGetLeader(parts[1]);
        if (target == null || leader == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Msg.of("ac.effect.failed").with("card", "_Abduction_"), game);
            return;
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.took")
                                        .with("player", player.getRepresentation())
                                        .with("target", target.getRepresentationNoPing())
                                        .with("leader", leader.getName())
                                        .with("role", leader.getType())
                                        .with("actor", player.getRepresentationNoPing())
                                        .with("owner", target.getRepresentationNoPing()),
                                Lang.of(game),
                                game));
    }
}
