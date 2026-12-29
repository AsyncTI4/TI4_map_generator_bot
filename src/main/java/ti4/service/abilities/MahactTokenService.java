package ti4.service.abilities;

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
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.service.emoji.ColorEmojis;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class MahactTokenService {
    private static final String PRIMACY_DEBT_POOL = "Primacy";

    public void addMahactToken(Game game, Player player, String color) {
        if (player.getMahactCC().contains(color)) {
            return;
        }

        player.addMahactCC(color);
        if (player.hasAbility("primacy")) {
            if (game.getDebtPoolIcon(PRIMACY_DEBT_POOL) == null) {
                game.setDebtPoolIcon(PRIMACY_DEBT_POOL, FactionEmojis.Mahact.emojiString());
            }
            player.addDebtTokens(color, 1, PRIMACY_DEBT_POOL);
        }

        if ("action".equals(game.getPhaseOfGame()) && player.hasTech("resmahy")) {
            List<Button> buttons = List.of(
                    Buttons.blue(player.factionButtonChecker() + "gainComms_1", "Gain 1 Commodity"),
                    Buttons.green(player.factionButtonChecker() + "convertAllComms", "Convert All Commodities"),
                    Buttons.DECLINE_DELETE_BUTTONS);

            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", you may use _Courts of Ixth_ to gain 1 commodity or convert your commodities to trade goods.",
                    buttons);
        }
    }

    public void removeMahactToken(Player player, String color) {
        if (!player.getMahactCC().contains(color)) {
            return;
        }

        player.removeMahactCC(color);
        player.clearAllDebtTokens(color, PRIMACY_DEBT_POOL);
    }

    public void removeFleetCC(Game game, Player player, String reason) {
        removeFleetCommandToken(game, player, reason);
    }

    public void removeFleetCC(Game game, Player player, Msg reason) {
        removeFleetCommandToken(game, player, reason);
    }

    private void removeFleetCommandToken(Game game, Player player, Object reason) {
        if (!(player.hasAbility("primacy"))
                && (player.hasAbility("edict") || player.hasAbility("imperia"))
                && !player.getMahactCC().isEmpty()) {
            if (player.getFleetCC() == 0 && player.getMahactCC().size() == 1) {
                // exactly 1 token in fleet
                String color = player.getMahactCC().getFirst();
                Player p2 = game.getPlayerFromColorOrFaction(color);
                Msg message = Msg.of("faction.mahactTokens.fleetPool.forcedLoss")
                        .with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION))
                        .with("emoji", Arg.player(p2, PlayerForm.FACTION_EMOJI))
                        .with("reason", reason);
                removeMahactToken(player, color);
                MessageHelper.sendMessageToCorrectChannel(player, message);
                ButtonHelper.checkFleetInEveryTile(player, game);
            } else {
                Msg message = Msg.of("faction.mahactTokens.fleetPool.mustLose")
                        .with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION))
                        .with("reason", reason);
                List<Button> options = removeFleetTokenOptions(game, player, true, false);
                MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                        player.getCorrectChannel(), message.build(Lang.of(player)), options);
            }
        } else {
            Msg message = Msg.of("faction.mahactTokens.fleetPool.removed")
                    .with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION))
                    .with("reason", reason)
                    .with("change", Arg.raw(player.gainFleetCC(-1)));
            MessageHelper.sendMessageToCorrectChannel(player, message);
            ButtonHelper.checkFleetInEveryTile(player, game);
        }
    }

    public List<Button> removeFleetTokenOptions(Game game, Player player, boolean includeSelf, boolean keepButtons) {
        List<Button> buttons = new ArrayList<>();
        if (player.hasAbility("primacy") || (!player.hasAbility("edict") && !player.hasAbility("imperia"))) {
            return buttons;
        }
        String prefix = player.factionButtonChecker() + "loseMahactCC_";
        String suffix = keepButtons ? "_keep" : "";
        SupportedLanguage lang = Lang.of(player);
        String owner;
        String emoji;

        if (includeSelf && player.getFleetCC() > 0) {
            emoji = player.getFactionEmoji();
            buttons.add(Buttons.gray(
                    prefix + player.getColor() + suffix, Msg.of("faction.mahactTokens.loseOwn.button"), lang, emoji));
        }
        for (String color : player.getMahactCC()) {
            Player p2 = game.getPlayerFromColorOrFaction(color);
            if (p2 != null && !game.isFowMode()) {
                String faction = game.getPlayerFromColorOrFaction(color).getFaction();
                emoji = p2.getFactionEmoji();
                owner = faction;
            } else {
                owner = color;
                emoji = ColorEmojis.getColorEmoji(color).emojiString();
            }

            buttons.add(Buttons.red(
                    prefix + color + suffix,
                    Msg.of("faction.mahactTokens.loseOther.button").with("owner", Arg.raw(owner)),
                    lang,
                    emoji));
        }
        return buttons;
    }

    @ButtonHandler("loseMahactCC_")
    private void loseMahactCC(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Arg.Value remover = Arg.player(player, Arg.PlayerForm.REPRESENTATION_NO_PING);
        Msg msg;
        String color = buttonID.split("_")[1];
        boolean delAll = !buttonID.endsWith("_keep");
        boolean delOne = false;

        if (player.getMahactCC().contains(color)) {
            removeMahactToken(player, color);
            Player p2 = game.getPlayerFromColorOrFaction(color);
            msg = Msg.of("faction.mahactTokens.removedOther")
                    .with("player", remover)
                    .with("emoji", Arg.player(p2, PlayerForm.FACTION_EMOJI));
            delOne = true;

        } else if (color.equals(player.getColor())) {
            msg = Msg.of("faction.mahactTokens.removedOwn")
                    .with("player", remover)
                    .with("change", Arg.raw(player.gainFleetCC(-1)));
            if (player.getFleetCC() == 0) delOne = true;

        } else {
            msg = Msg.of("faction.mahactTokens.removeError").with("color", Arg.color(color));
            delAll = delOne = false;
        }

        MessageHelper.sendMessageToCorrectChannel(player, msg);
        ButtonHelper.checkFleetInEveryTile(player, game);
        if (delAll) ButtonHelper.deleteAllButtons(event);
        else if (delOne) ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }
}
