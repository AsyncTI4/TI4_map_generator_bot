package ti4.discord.interactions.buttons.handlers.actioncards.theodisi;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.NewStuffHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.explore.ExploreService;

@UtilityClass
class DarkEnergySpikeLLButtonHandler {
    private static final String RESOLVE_DARK_ENERGY_SPIKE = "resolveDarkEnergySpike";
    private static final String SELECT_DARK_ENERGY_SPIKE_SYSTEM = "selectDarkEnergySpikeSystem_";

    @ButtonHandler(RESOLVE_DARK_ENERGY_SPIKE)
    public static void resolveDarkEnergySpike(ButtonInteractionEvent event, Game game, Player player) {
        List<Button> buttons = getSystemButtons(game, player);
        String message = player.getRepresentationNoPing()
                + ", choose the system whose frontier deck you wish to explore with _Dark Energy Spike_.";
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                message,
                NewStuffHelper.buttonPagination(
                        buttons, player.factionButtonChecker() + SELECT_DARK_ENERGY_SPIKE_SYSTEM, 0));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(SELECT_DARK_ENERGY_SPIKE_SYSTEM)
    public static void selectDarkEnergySpikeSystem(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        List<Button> buttons = getSystemButtons(game, player);
        String message = player.getRepresentationNoPing()
                + ", choose the system whose frontier deck you wish to explore with _Dark Energy Spike_.";
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event,
                event.getMessageChannel(),
                buttons,
                message,
                player.factionButtonChecker() + SELECT_DARK_ENERGY_SPIKE_SYSTEM,
                buttonID)) return;

        Tile tile = game.getTileByPosition(buttonID.substring(SELECT_DARK_ENERGY_SPIKE_SYSTEM.length()));
        if (tile == null) return;
        if (game.isFowMode() && !FoWHelper.getTilePositionsToShow(game, player).contains(tile.getPosition())) return;

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("ac.darkEnergySpikeLL.usedDarkEnergySpikeToExplore")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game));

        ExploreService.expFront(event, tile, game, player, true);
    }

    private static List<Button> getSystemButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        Set<String> visibleNow = game.isFowMode() ? FoWHelper.getTilePositionsToShow(game, player) : Set.of();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getTileModel() != null && tile.getTileModel().isHyperlane()) continue;
            if (game.isFowMode() && !visibleNow.contains(tile.getPosition())) continue;
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + SELECT_DARK_ENERGY_SPIKE_SYSTEM + tile.getPosition(),
                    tile.getRepresentationForButtons(game, player)));
        }
        return buttons;
    }
}
