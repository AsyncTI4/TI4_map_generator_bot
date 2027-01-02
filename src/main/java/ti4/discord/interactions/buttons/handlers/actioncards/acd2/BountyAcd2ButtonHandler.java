package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperStats;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;

@UtilityClass
class BountyAcd2ButtonHandler {

    @ButtonHandler("resolveBounty")
    public static void resolveBounty(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        ButtonHelperStats.gainTGs(event, game, player, 3, false);

        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            String id = player.factionButtonChecker() + "bountyStep2_" + p2.getFaction();
            buttons.add(Buttons.gray(id, p2.getLocalizedColorName()).withEmoji(Emoji.fromFormatted(p2.fogSafeEmoji())));
        }
        buttons.add(Buttons.red("deleteButtons", Msg.of("ac.effect.capture.button"), Lang.of(game)));

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.bountyTarget")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("bountyStep2_")
    public static void bountyStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.replace("bountyStep2_", ""));
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.player").with("card", Arg.model(ModelType.ACTION_CARD, "bounty")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        // One button per distinct base unit type with a cost of 3 or more.
        Map<String, UnitModel> capturable = new LinkedHashMap<>();
        for (String unitId : p2.getUnitsOwned()) {
            UnitModel model = Player.getUnitByID(unitId);
            if (model != null && model.getCost() >= 3) {
                capturable.putIfAbsent(model.getBaseType(), model);
            }
        }

        ButtonHelper.deleteMessage(event);
        if (capturable.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.expensive")
                            .withPlayer(p2, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game));
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, UnitModel> entry : capturable.entrySet()) {
            UnitModel model = entry.getValue();
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "bountyCapture_" + p2.getFaction() + "_" + entry.getKey(),
                    Msg.of("ac.effect.captureUnit.button").with("unit", model.getBaseType()),
                    Lang.of(game),
                    model.getUnitEmoji()));
        }
        buttons.add(Buttons.red("deleteButtons", Msg.of("ac.effect.capture.button"), Lang.of(game)));

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.bountyUnit")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("bountyCapture_")
    public static void bountyCapture(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String payload = buttonID.replace("bountyCapture_", "");
        int separator = payload.indexOf('_');
        if (separator < 0) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "bounty")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }
        Player p2 = game.getPlayerFromColorOrFaction(payload.substring(0, separator));
        String unit = payload.substring(separator + 1);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "bounty")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.effect.captured")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("unit", unit)
                        .with("target", Arg.player(p2, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game));
        ButtonHelperFactionSpecific.cabalEatsUnit(p2, game, player, 1, unit, event);
    }
}
