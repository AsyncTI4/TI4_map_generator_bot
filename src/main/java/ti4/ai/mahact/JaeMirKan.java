package ti4.ai.mahact;

import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.KitLeaders;
import ti4.ai.component.Worth;
import ti4.game.Player;
import ti4.game.Tile;

@UtilityClass
public class JaeMirKan {

    private static final String AGENT = "mahactagent";
    private static final String FOLLOW = "exhaustAgent_mahactagent_";
    private static final String REMOVE_TOKEN = "removeCCFromBoard_mahactAgent";
    private static final double HOME = 5;

    public static Optional<Match> playButton(AiTurnContext context, int initiative) {
        if (!context.seat().hasUnexhaustedLeader(AGENT) || !KitLeaders.on(context.seat())) return Optional.empty();
        String handler = FOLLOW + initiative;
        return Prompts.owned(Prompts.newestFirst(context.prompts()), context.faction(), handler::equals)
                .filter(match -> match.prompt().isHidden())
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
    }

    static ButtonChoice removeToken() {
        return ButtonChoice.of("remove the command token its owner gains least from", REMOVE_TOKEN)
                .scoredBy(JaeMirKan::leastUseful);
    }

    static double leastUseful(AiTurnContext context, String argument) {
        List<String> parts = Worth.tokens(argument);
        Player owner = context.game().getPlayerFromColorOrFaction(parts.getFirst());
        Tile tile = context.game().getTileByPosition(parts.getLast());
        if (owner == null || tile == null) return 0;
        double reopened = Worth.everything(owner, tile)
                + Common.neighbours(context.game(), tile)
                        .mapToDouble(near -> Worth.fleet(owner, near))
                        .sum()
                + (tile == owner.getHomeSystemTile() ? HOME : 0);
        return 1 / (1 + reopened);
    }
}
