package ti4.discord.interactions.buttons.handlers.faction.thundersedge.ralnel;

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
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.CommandCounterHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.emoji.MiscEmojis;
import ti4.service.planet.AsgardLegendaryService;

@UtilityClass
class RalNelButtonHandler {

    @ButtonHandler("ralnelCStep3_")
    public static void ralnelCStep3(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        ButtonHelper.deleteMessage(event);
        String pos2 = buttonID.split("_")[1];
        Tile targetTile = game.getTileByPosition(pos2);
        CommandCounterHelper.addCC(event, player, targetTile);
        ButtonHelperHeroes.argentHeroStep3(game, player, buttonID);
    }

    @ButtonHandler("ralnelCommander_")
    public static void ralnelCommander(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String pos = buttonID.split("_")[1];
        if (ButtonHelperModifyUnits.getRetreatSystemButtons(player, game, pos, false, false)
                .isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("faction.ralnelCommander.noRetreat").build(game));
            return;
        }
        ButtonHelper.deleteTheOneButton(event);
        List<Button> buttons = ButtonHelperModifyUnits.getRalnelCommanderButtons(player, game, buttonID.split("_")[1]);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("faction.ralnelCommander.using")
                        .with("player", player.getRepresentationUnfogged())
                        .build(game));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("faction.ralnelCommander.chooseSystem")
                        .with("player", player.getRepresentationUnfogged())
                        .build(game),
                buttons);
        if (game.getTileByPosition(pos).isGravityRift()
                && !AsgardLegendaryService.isBifrostBridgeActive(game, player)
                && !player.hasRelic("circletofthevoid")
                && !player.hasTech("tf-crucible")) {
            Button rift = Buttons.green(
                    player.factionButtonChecker() + "getRiftButtons_" + pos,
                    Msg.of("combat.retreat.riftUnits.button"),
                    Lang.of(game),
                    MiscEmojis.GravityRift);
            buttons = new ArrayList<>();
            buttons.add(rift);
            String message2 = Msg.of("common.applicableRiftRetreatingUnitsBeforeChoosing")
                    .with("player", player.getRepresentationUnfogged())
                    .build(game);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message2, buttons);
        }
    }
}
