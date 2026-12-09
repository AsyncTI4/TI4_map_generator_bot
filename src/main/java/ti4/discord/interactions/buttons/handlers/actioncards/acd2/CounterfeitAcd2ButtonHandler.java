package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

@UtilityClass
class CounterfeitAcd2ButtonHandler {

    @ButtonHandler("resolveCounterfeit")
    public static void resolveCounterfeit(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player target : game.getRealPlayers()) {
            if (target.getActualRelics().isEmpty()) continue;
            buttons.add(FoWHelper.fogSafeTargetButton(
                    player.factionButtonChecker() + "counterfeitTarget_" + target.getFaction(),
                    "gray",
                    target,
                    player));
        }
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "No player has a relic to target with _Counterfeit_.");
            return;
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", choose the player who drew the relic.",
                buttons);
    }

    @ButtonHandler("counterfeitTarget_")
    public static void resolveCounterfeitTarget(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player target = game.getPlayerFromColorOrFaction(buttonID.substring("counterfeitTarget_".length()));
        if (target == null) return;
        String drawn = newestRealRelic(target);
        if (drawn == null) return;
        ButtonHelper.deleteMessage(event);

        String relicName = Mapper.getRelic(drawn).getName();
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(target.factionButtonChecker() + "counterfeitPurge_" + drawn, "Purge " + relicName));
        buttons.add(Buttons.red(target.factionButtonChecker() + "counterfeitFleet", "Spend 1 Fleet Pool Token"));
        MessageHelper.sendMessageToChannelWithButtons(
                target.getCorrectChannel(),
                target.getRepresentationUnfogged() + ", _Counterfeit_ was played on the relic you drew. You may purge _"
                        + relicName + "_ to gain a relic; if you do not, you must spend 1 token from your fleet pool.",
                buttons);
    }

    @ButtonHandler("counterfeitPurge_")
    public static void counterfeitPurge(Player player, ButtonInteractionEvent event, String buttonID) {
        String relicId = buttonID.substring("counterfeitPurge_".length());
        if (!player.hasRelic(relicId)) return;
        ButtonHelper.deleteMessage(event);
        String relicName = Mapper.getRelic(relicId).getName();
        player.removeRelic(relicId);
        player.removeExhaustedRelic(relicId);
        MessageHelper.sendMessageToChannelWithButton(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + " purged _" + relicName
                        + "_ for _Counterfeit_. Use the button to gain a relic.",
                Buttons.green(player.factionButtonChecker() + "drawRelic", "Draw Relic"));
    }

    @ButtonHandler("counterfeitFleet")
    public static void counterfeitFleet(Player player, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        int before = player.getFleetCC();
        if (before > 0) {
            player.setFleetCC(before - 1);
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " kept the relic and spent 1 token from their fleet pool for _Counterfeit_ (" + before + "->"
                        + player.getFleetCC() + ").");
    }

    /** The relic just drawn is the newest real relic in the player's list. */
    private static String newestRealRelic(Player player) {
        List<String> relics = player.getRelics();
        for (int i = relics.size() - 1; i >= 0; i--) {
            if (player.getActualRelics().contains(relics.get(i))) {
                return relics.get(i);
            }
        }
        return null;
    }
}
