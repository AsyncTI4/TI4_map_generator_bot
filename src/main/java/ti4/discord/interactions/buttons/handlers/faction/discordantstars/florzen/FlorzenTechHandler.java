package ti4.discord.interactions.buttons.handlers.faction.discordantstars.florzen;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tech.PlayerTechService;
import ti4.service.turn.EndTurnService;

@UtilityClass
public class FlorzenTechHandler {
    private static final String TECH = "dsflorg";
    private static final String PRESET = "florzenBlackmailPreset_";

    public static Button presetButton(Player player) {
        return Buttons.gray(
                player.factionButtonChecker() + "florzenBlackmailPreset",
                "Preset Blackmail Programs",
                FactionEmojis.florzen);
    }

    @ButtonHandler("florzenBlackmailPreset")
    private static void choosePlayer(Game game, Player player) {
        if (!canUse(player)) return;
        List<Button> buttons = new ArrayList<>();
        for (Player target : game.getRealPlayersExcludingThis(player)) {
            if (game.isFowMode() && !FoWHelper.canSeeStatsOfPlayer(game, target, player)) continue;
            buttons.add(FoWHelper.fogSafeTargetButton(
                    player.factionButtonChecker() + "florzenBlackmailPlayer_" + target.getFaction(),
                    "blue",
                    target,
                    player));
        }
        buttons.add(Buttons.red(player.factionButtonChecker() + "florzenBlackmailClear", "Clear Preset"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                "Choose a player for _Blackmail Programs_, or clear your preset.",
                buttons);
    }

    @ButtonHandler("florzenBlackmailPlayer_")
    private static void chooseCard(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Player target = game.getPlayerFromColorOrFaction(buttonID.substring("florzenBlackmailPlayer_".length()));
        if (!canUse(player)
                || target == null
                || target == player
                || (game.isFowMode() && !FoWHelper.canSeeStatsOfPlayer(game, target, player))) return;
        List<Button> buttons = new ArrayList<>();
        for (int sc : target.getSCs()) {
            if (!game.getPlayedSCs().contains(sc)) {
                buttons.add(Buttons.blue(
                        player.factionButtonChecker() + "florzenBlackmailSet_" + target.getFaction() + "|" + sc,
                        Helper.getSCName(sc, game)));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), "That player has no unexhausted strategy cards.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                "Choose an unexhausted strategy card to preset _Blackmail Programs_ against.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("florzenBlackmailSet_")
    private static void setPreset(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("florzenBlackmailSet_".length()).split("\\|", 2);
        if (parts.length != 2 || !canUse(player)) return;
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        int sc = NumberUtils.toInt(parts[1], -1);
        if (target == null
                || target == player
                || !target.getSCs().contains(sc)
                || game.getPlayedSCs().contains(sc)
                || (game.isFowMode() && !FoWHelper.canSeeStatsOfPlayer(game, target, player))) return;
        game.setStoredValue(PRESET + player.getFaction(), target.getFaction() + "|" + sc);
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                "_Blackmail Programs_ is preset against " + target.getColorDisplayName() + " playing "
                        + Helper.getSCName(sc, game) + ".");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("florzenBlackmailClear")
    private static void clearPreset(Game game, Player player, ButtonInteractionEvent event) {
        game.removeStoredValue(PRESET + player.getFaction());
        MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), "Cleared your _Blackmail Programs_ preset.");
        ButtonHelper.deleteMessage(event);
    }

    public static boolean interruptPreset(Game game, Player target, int sc, GenericInteractionCreateEvent event) {
        for (Player owner : game.getRealPlayersExcludingThis(target)) {
            String key = PRESET + owner.getFaction();
            if (!game.getStoredValue(key).equals(target.getFaction() + "|" + sc)) continue;
            game.removeStoredValue(key);
            if (!canUse(owner)) continue;
            PlayerTechService.exhaustTechAndResolve(
                    event, game, owner, TECH + "_" + target.getFaction() + "|" + sc + "|preset");
            return true;
        }
        return false;
    }

    public static void offerReaction(Game game, Player target, int sc) {
        for (Player owner : game.getRealPlayersExcludingThis(target)) {
            if (!canUse(owner)
                    || !game.getStoredValue(PRESET + owner.getFaction()).isEmpty()) continue;
            Button use = Buttons.red(
                    owner.factionButtonChecker() + "exhaustTech_" + TECH + "_" + target.getFaction() + "|" + sc
                            + "|reaction",
                    "Use Blackmail Programs",
                    FactionEmojis.florzen);
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCardsInfoThread(),
                    owner.getRepresentationUnfogged()
                            + ", another player played a strategy card. You have a strategy token and may use _Blackmail Programs_.",
                    List.of(use, Buttons.DECLINE_DELETE_BUTTONS_GRAY));
        }
    }

    public static boolean canResolve(Game game, Player owner, String context) {
        String[] parts = context.split("\\|", 3);
        if (parts.length != 3 || !canUse(owner)) return false;
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        int sc = NumberUtils.toInt(parts[1], -1);
        if (target == null || target == owner || !target.getSCs().contains(sc)) return false;
        return switch (parts[2]) {
            case "preset" -> !game.getPlayedSCs().contains(sc);
            case "reaction" ->
                target == game.getActivePlayer() && game.getPlayedSCs().contains(sc);
            default -> false;
        };
    }

    private static boolean canUse(Player player) {
        return player.hasTechReady(TECH) && player.getStrategicCC() > 0;
    }

    public static void resolve(Game game, Player owner, String context, GenericInteractionCreateEvent event) {
        String[] parts = context.split("\\|", 3);
        if (parts.length != 3) return;
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        int sc = NumberUtils.toInt(parts[1], -1);
        if (target == null || sc < 0) return;
        owner.setStrategicCC(owner.getStrategicCC() - 1);
        if ("reaction".equals(parts[2])) {
            game.setSCPlayed(sc, false);
            if (event instanceof ButtonInteractionEvent buttonEvent) ButtonHelper.deleteMessage(buttonEvent);
        }
        String message = target.getRepresentation()
                + ", your strategic action was stopped by _Blackmail Programs_. Your turn ends, and your strategy card remains ready.";
        if ("reaction".equals(parts[2])) {
            message +=
                    "\n-# Please manually undo any automatic effects from playing the strategy card. This is probably only relevant for trade but is stated just in case.";
        }
        MessageHelper.sendMessageToChannel(target.getCorrectChannel(), message);
        EndTurnService.endTurnAndUpdateMap(event, game, target);
    }
}
