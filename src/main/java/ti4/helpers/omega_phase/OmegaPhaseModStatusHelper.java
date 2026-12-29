package ti4.helpers.omega_phase;

import ti4.game.Game;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

public final class OmegaPhaseModStatusHelper {
    public static void PrintGreeting(Game game) {
        String greeting =
                Msg.of("setup.omegaPhase.greeting").with("ping", game.getPing()).build(game);
        MessageHelper.sendMessageToChannelAndPin(game.getActionsChannel(), greeting);
    }
}
