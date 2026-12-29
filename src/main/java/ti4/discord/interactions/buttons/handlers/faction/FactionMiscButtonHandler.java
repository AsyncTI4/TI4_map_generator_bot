package ti4.discord.interactions.buttons.handlers.faction;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.Helper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.leader.CommanderUnlockCheckService;

@UtilityClass
class FactionMiscButtonHandler {

    @ButtonHandler("declareUse_")
    public static void declareUse(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String used = buttonID.split("_")[1];
        String msg = "Aetherstream".equals(used)
                ? Msg.of("tech.aetherstream.using")
                        .withFaction(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .with("tech", Arg.model(ModelType.TECHNOLOGY, "as"))
                        .build(game)
                : player.getFactionEmojiOrColor() + " is using " + used;
        if (msg.contains("Vaylerian")) {
            msg = Msg.of("leader.vaylerianCommander.using")
                    .withFaction(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                    .build(game);
        }
        if (msg.contains("Tnelis")) {
            msg = Msg.of("leader.tnelisCommander.using")
                    .withFaction(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                    .build(game);
            String pos = buttonID.split("_")[2];
            List<Button> buttons =
                    ButtonHelper.getButtonsForRemovingAllUnitsInSystem(player, game, game.getTileByPosition(pos));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    Msg.of("leader.tnelisCommander.assignHit")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game),
                    buttons);
            game.setStoredValue("tnelisCommanderTracker", player.getFaction());
        }
        if (msg.contains("Ghemina")) {
            msg = player.getFactionEmojiOrColor()
                    + " is using Jarl Vel & Jarl Jotrun, the Ghemina commanders, to gain 1 trade good after winning the space combat.";
            player.setTg(player.getTg() + 1);
            ButtonHelperAgents.resolveArtunoCheck(player, 1);
            ButtonHelperAbilities.pillageCheck(player, game);
        }
        if (msg.contains("Lightning")) {
            msg = player.getFactionEmojiOrColor()
                    + " is using _Lightning Drives_ to give each ship not transporting fighters or infantry a +1 move boost."
                    + "\n-# A ship transporting just mechs gets this boost.";
        }
        if (msg.contains("Impactor")) {
            msg = player.getFactionEmojiOrColor()
                    + " is using _Reality Field Impactor_ to nullify the effects of one anomaly for this tactical action.";
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("unlockCommander_")
    public static void unlockCommander(ButtonInteractionEvent event, Player player, String buttonID) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        CommanderUnlockCheckService.checkPlayer(player, buttonID.split("_")[1]);
    }

    @ButtonHandler("nightbloomBuild")
    public static void nightbloomBuild(ButtonInteractionEvent event, Player player, Game game) {
        List<Button> flagButtons = new ArrayList<>();
        for (Tile tile1 : game.getTileMap().values()) {
            if (Helper.getProductionValue(player, game, tile1, false) > 0) {
                String pos1 = tile1.getPosition();
                flagButtons.add(
                        Buttons.blue(player.factionButtonChecker() + "anarchy7Build_" + pos1, "Build in " + pos1));
            }
        }
        String flagMessage = player.getRepresentationUnfogged()
                + ", you may build in a system your flagship moved out of or through. The bot does not know which systems these are so it is offering you all systems, but not all are legal.";
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), flagMessage, flagButtons);
    }

    @ButtonHandler("fogAllianceAgentStep3_")
    public static void fogAllianceAgentStep3(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        ButtonHelper.deleteMessage(event);
        ButtonHelperHeroes.argentHeroStep3(game, player, buttonID);
    }

    @ButtonHandler(value = "getAgentSelection_", save = false)
    public static void getAgentSelection(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        List<Button> buttons = ButtonHelper.getButtonsForAgentSelection(game, buttonID.split("_")[1]);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("faction.chooseTargetAgent")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("useTA_")
    public static void useTA(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String ta = buttonID.replace("useTA_", "") + "_ta";
        PromissoryNoteHelper.resolvePNPlay(ta, player, game, event);
        ButtonHelper.deleteMessage(event);
    }
}
