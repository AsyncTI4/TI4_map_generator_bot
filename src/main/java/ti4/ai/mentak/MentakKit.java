package ti4.ai.mentak;

import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.FactionKit;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.ai.tactical.CombatForecast;
import ti4.game.Player;
import ti4.game.Tile;

public final class MentakKit implements FactionKit {

    private static final double HERO_WIN = 0.6;
    private static final double HERO_PRIZE = 5.0;

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("pillage a neighbor", "pillage_")
                        .when(Common.ability("pillage"))
                        .scoredBy(MentakKit::pillage)
                        .repeated(),
                ButtonChoice.of("draw a card with Suffi An", "exhaustAgent_mentakagent_")
                        .when(Common.agentHolder("mentakagent")),
                ButtonChoice.of("take a promissory note with S'ula Mentarion", "mentakCommander_")
                        .when(Common.unlocked("mentakcommander")),
                ButtonChoice.of("roll for Ambush", "rollForAmbush_").when(Common.ability("ambush")),
                ButtonChoice.of("capture the enemy fleet with Ipswitch", "purgeMentakHero_")
                        .when(Common.unlocked("mentakhero"))
                        .scoredBy(MentakKit::heroPrize));
    }

    private static double pillage(AiTurnContext context, String argument) {
        return argument.contains("checkedcomm") ? 1 : 2;
    }

    static double heroPrize(AiTurnContext context, String argument) {
        String position = argument.isEmpty() ? context.game().getActiveSystem() : argument;
        Tile tile = context.game()
                .getTileByPosition(
                        Worth.tokens(position).isEmpty()
                                ? position
                                : Worth.tokens(position).getFirst());
        if (tile == null) return 0;
        Player seat = context.seat();
        double win = CombatForecast.spaceOutlook(context.game(), seat, tile.getPosition())
                .map(CombatForecast.SpaceOutlook::win)
                .orElse(0.0);
        if (win < HERO_WIN) return 0;
        double fleet = context.game().getRealPlayers().stream()
                .filter(other -> other != seat && BoardView.hasOwnShips(other, tile))
                .mapToDouble(other -> Worth.fleet(other, tile))
                .sum();
        return win * fleet - HERO_PRIZE;
    }
}
