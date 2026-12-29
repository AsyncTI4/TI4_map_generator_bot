package ti4.discord.interactions.buttons.handlers.faction.discordantstars.veldyr;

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
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.service.transaction.SendPromissoryService;

@UtilityClass
public class VeldyrAbilityHandler {
    public static void offerTargetedAcquisition(Player player) {
        if (!player.hasAbility("targeted_acquisition")) return;
        List<Button> buttons = new ArrayList<>();
        for (Player neighbor : player.getAbilityNeighbours()) {
            if (neighbor.isRealPlayer()) {
                buttons.add(FoWHelper.fogSafeTargetButton(
                        player.factionButtonChecker() + "targetedAcquisitionPlayer_" + neighbor.getColor(),
                        "green",
                        neighbor,
                        player));
            }
        }
        buttons.add(Buttons.declineDeleteButtons(Lang.of(player)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("homebrew.targetedAcquisition.offer").withPlayer(player).build(player),
                buttons);
    }

    @ButtonHandler("targetedAcquisitionPlayer_")
    public static void choosePlayer(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Player target = game.getPlayerFromColorOrFaction(buttonID.substring("targetedAcquisitionPlayer_".length()));
        if (!player.hasAbility("targeted_acquisition") || target == null) return;
        List<Button> buttons = new ArrayList<>();
        for (String note : player.getPromissoryNotes().keySet()) {
            if (!note.startsWith("dspnveld")
                    || !player.ownsPromissoryNote(note)
                    || player.getPromissoryNotesInPlayArea().contains(note)) continue;
            PromissoryNoteModel model = Mapper.getPromissoryNotes().get(note);
            if (model != null) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "targetedAcquisitionNote_" + target.getColor() + "_" + note,
                        model.localizedName(Lang.of(player))));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("homebrew.targetedAcquisition.noNotes").build(game));
            return;
        }
        buttons.add(Buttons.declineDeleteButtons(Lang.of(player)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("homebrew.targetedAcquisition.chooseNote").build(game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("targetedAcquisitionNote_")
    public static void sendNote(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("targetedAcquisitionNote_".length()).split("_", 2);
        if (parts.length != 2 || !player.hasAbility("targeted_acquisition")) return;
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        String note = parts[1];
        if (target == null
                || !note.startsWith("dspnveld")
                || !player.ownsPromissoryNote(note)
                || !player.getPromissoryNotes().containsKey(note)
                || player.getPromissoryNotesInPlayArea().contains(note)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("homebrew.targetedAcquisition.unavailable").build(game));
            return;
        }
        SendPromissoryService.sendPromissoryToPlayer(event, game, player, target, note);
        ButtonHelper.deleteMessage(event);
    }
}
