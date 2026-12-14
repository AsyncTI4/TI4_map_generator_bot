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
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
class MobilizationAcd2ButtonHandler {

    @ButtonHandler("resolveMobilization")
    public static void resolveMobilization(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile == null) {
                continue;
            }
            if (CommandCounterHelper.hasCC(player, tile)
                    && !FoWHelper.otherPlayersHaveUnitsInSystem(player, tile, game)) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "mobilizationProduce_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }

        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("ac.effect.noTokens").with("player", player.getRepresentationUnfogged()),
                                    Lang.of(game),
                                    game));
            return;
        }
        buttons.add(Buttons.cancelDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.produceIn").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("mobilizationProduce_")
    public static void resolveMobilizationProduce(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.replace("mobilizationProduce_", "");
        Tile tile = game.getTileByPosition(pos);
        ButtonHelper.deleteMessage(event);
        if (tile == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Msg.of("ac.effect.failed").with("card", "_Mobilization_"), game);
            return;
        }
        if (!CommandCounterHelper.hasCC(player, tile) || FoWHelper.otherPlayersHaveUnitsInSystem(player, tile, game)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("ac.effect.ineligible"), Lang.of(game), game));
            return;
        }

        List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "mobilization", "place");
        String message = Texts.getBean()
                .render(
                        Msg.of("ac.effect.mobilize")
                                .with("player", player.getRepresentation())
                                .with("system", tile.getRepresentationForButtons(game, player))
                                .with("spend", ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile, true)),
                        Lang.of(game),
                        game);
        MessageHelper.sendSpendSummaryToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }
}
