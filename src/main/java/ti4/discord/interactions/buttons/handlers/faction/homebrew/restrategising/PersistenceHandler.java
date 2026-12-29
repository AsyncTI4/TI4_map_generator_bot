package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tactical.TacticalActionOutputService;

@UtilityClass
public class PersistenceHandler {
    private static final String KEY = "persistenceActive_";

    public static void clear(Game game, Player player) {
        game.removeStoredValue(KEY + player.getFaction());
    }

    public static void offer(Game game, Player player) {
        clear(game, player);
        if (!player.hasTechReady("ressolg")) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", you may exhaust _Persistence_ to transport infantry and fighters from one eligible system containing your command token.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "exhaustTech_ressolg",
                                "Exhaust Persistence",
                                FactionEmojis.Sol),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    public static void resolve(Game game, Player player) {
        game.setStoredValue(KEY + player.getFaction(), "yes");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " used _Persistence_. You may transport your infantry and fighters out of only **one** system containing your command token and one or more of your non-fighter ships with capacity.");
        TacticalActionOutputService.refreshButtonsAndMessageForChoosingTile(null, game, player);
    }

    public static boolean active(Game game, Player player) {
        return player.hasTech("ressolg")
                && !game.getStoredValue(KEY + player.getFaction()).isEmpty();
    }
}
