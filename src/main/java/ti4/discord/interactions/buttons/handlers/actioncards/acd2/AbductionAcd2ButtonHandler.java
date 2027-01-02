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
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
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
                Msg label = Msg.of("ac.abductionAcd2.leader.button")
                        .with("leader", Arg.model(ModelType.LEADER, leader.getId()))
                        .with("showFaction", Arg.yesNo(!game.isFowMode()))
                        .with("faction", p2.getFactionModel().localizedShortName(Lang.of(game)));
                buttons.add(Buttons.gray(
                        player.factionButtonChecker() + "abductionTake_" + p2.getFaction() + "_" + leader.getId(),
                        label,
                        game));
            }
        }
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.noAgents")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.agent")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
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
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "abduction")),
                    game);
            return;
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.effect.took")
                        .withPlayer(player)
                        .with("target", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING))
                        .with("leader", Arg.model(ModelType.LEADER, leader.getId()))
                        .with("role", leader.getType())
                        .with("actor", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                        .with("owner", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game));
    }
}
