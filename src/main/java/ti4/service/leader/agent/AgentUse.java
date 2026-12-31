package ti4.service.leader.agent;

import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;

public record AgentUse<P>(
        Game game, Player user, P payload, String agentName, boolean viaYssaril, GenericInteractionCreateEvent event) {

    public String agentNameFor(Player reader) {
        return game.isFowMode() && reader != user ? fogSafeAgentName(game) : agentName;
    }

    static String fogSafeAgentName(Game game) {
        return Msg.of("common.agent").build(game);
    }

    public AgentOutcome.Message noteToUser(Player about, Msg template) {
        if (about == user) {
            return AgentOutcome.Message.addressedTo(user, template);
        }
        return AgentOutcome.Message.plain(
                user,
                template.withPlayer(about, PlayerForm.FACTION_EMOJI_OR_COLOR).build(user));
    }

    public AgentOutcome.Message noteToUser(Player about, String textAfterName) {
        if (about == user) {
            return AgentOutcome.Message.addressedTo(user, textAfterName);
        }
        return AgentOutcome.Message.plain(user, about.getFactionEmojiOrColor() + textAfterName);
    }
}
