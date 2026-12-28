package ti4.ai.tactical;

import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiTurnContext;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
class MyruVos {

    static final String AGENT = "firmamentagent";
    private static final String PROTECTED_KEY = "myruVosShips";

    static void protect(Game game, Player seat) {
        game.setStoredValue(PROTECTED_KEY, movement(game, seat, game.getActiveSystem()));
    }

    static boolean protects(Game game, Player active, String position) {
        return movement(game, active, position).equals(game.getStoredValue(PROTECTED_KEY))
                && !active.hasUnexhaustedLeader(AGENT);
    }

    static boolean isWanted(AiTurnContext context, TacticalPlan plan) {
        Game game = context.game();
        Player seat = context.seat();
        return seat.hasUnexhaustedLeader(AGENT)
                && !game.isL1Hero()
                && TacticalRules.departures(plan).stream()
                        .anyMatch(move -> !move.origin().equals(plan.target()))
                && OffenceCover.of(game, seat, plan.target()).stream()
                        .anyMatch(rival ->
                                rival != seat && !seat.getAllianceMembers().contains(rival.getFaction()));
    }

    private static String movement(Game game, Player seat, String position) {
        return String.join("|", seat.getFaction(), String.valueOf(game.getRound()), position);
    }
}
