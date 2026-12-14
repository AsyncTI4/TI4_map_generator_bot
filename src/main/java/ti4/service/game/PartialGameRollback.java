package ti4.service.game;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.apache.commons.lang3.function.Consumers;
import ti4.game.Game;
import ti4.game.persistence.GameManager;
import ti4.logging.BotLogger;

final class PartialGameRollback {

    private Role role;
    private Game game;
    private final List<GuildChannel> channels = new ArrayList<>();
    private boolean kept;

    Role role(Role created) {
        role = created;
        return created;
    }

    Game game(Game created) {
        game = created;
        return created;
    }

    <T extends GuildChannel> T channel(T created) {
        channels.add(created);
        return created;
    }

    void keep() {
        kept = true;
    }

    void undoUnlessKept() {
        if (kept) return;
        try {
            for (GuildChannel channel : channels.reversed()) {
                channel.delete().queue(Consumers.nop(), BotLogger::catchRestError);
            }
            if (game != null && !GameManager.delete(game.getName())) {
                BotLogger.warning("Could not delete the half-created game " + game.getName());
            }
            if (role != null) role.delete().complete();
        } catch (RuntimeException e) {
            BotLogger.warning("Could not fully remove a half-created game", e);
        }
    }
}
