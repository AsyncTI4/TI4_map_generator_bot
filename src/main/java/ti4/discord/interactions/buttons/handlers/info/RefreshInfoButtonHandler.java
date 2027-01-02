package ti4.discord.interactions.buttons.handlers.info;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.i18n.Lang;
import ti4.message.MessageHelper;
import ti4.service.game.MonumentsService;

@UtilityClass
class RefreshInfoButtonHandler {

    @ButtonHandler(value = "refreshInfoButtons", save = false)
    public static void sendRefreshInfoButtons(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                null,
                getRefreshInfoButtons(game, player).stream()
                        .map(button -> Buttons.localizedInfoButton(button, Lang.of(game)))
                        .toList());
    }

    private static List<Button> getRefreshInfoButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>(getBaseRefreshInfoButtons(game));
        if (player == null) return buttons;
        if (game.isMonumentsMode() && MonumentsService.hasMonument(player)) {
            addBeforeFactionEmbed(buttons, Buttons.REFRESH_MONUMENT_INFO);
        }
        if (ActionCardHelper.usesPlots(player)) {
            addBeforeFactionEmbed(buttons, Buttons.refreshPlotInfo(player));
        }
        return buttons;
    }

    private static void addBeforeFactionEmbed(List<Button> buttons, Button button) {
        int factionDisplay = buttons.indexOf(Buttons.FACTION_EMBED);
        buttons.add(factionDisplay < 0 ? buttons.size() : factionDisplay, button);
    }

    private static List<Button> getBaseRefreshInfoButtons(Game game) {
        if (game == null) return Buttons.REFRESH_INFO_BUTTONS;
        if (game.isTwilightsFallMode()) return Buttons.REFRESH_INFO_BUTTONS_TF;
        if (game.isThundersEdge()) return Buttons.REFRESH_INFO_BUTTONS_TE;
        return Buttons.REFRESH_INFO_BUTTONS;
    }
}
