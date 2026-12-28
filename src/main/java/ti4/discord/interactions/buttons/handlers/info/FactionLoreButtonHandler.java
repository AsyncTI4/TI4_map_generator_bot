package ti4.discord.interactions.buttons.handlers.info;

import lombok.experimental.UtilityClass;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Player;
import ti4.service.info.FactionLoreService;

@UtilityClass
class FactionLoreButtonHandler {

    @ButtonHandler(value = FactionLoreService.LORE_BUTTON, save = false)
    public static void showLore(Player player, String buttonID) {
        if (player == null) return;
        FactionLoreService.sendLore(player, buttonID.substring(FactionLoreService.LORE_BUTTON.length()));
    }
}
