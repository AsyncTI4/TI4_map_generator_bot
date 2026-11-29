package ti4.ai.l1z1x;

import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.eval.BoardView;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class AssimilateRules {

    public static final String ABILITY = "assimilate";
    public static final String PREFIX = "assimilate_";
    private static final String PDS = "pds";
    private static final String SPACE_DOCK = "sd";

    public static Optional<AiDecision> next(AiTurnContext context) {
        Player seat = context.seat();
        if (!seat.hasAbility(ABILITY)) return Optional.empty();
        Game game = context.game();
        return Prompts.newestFirst(context.prompts()).stream()
                .flatMap(prompt -> prompt.enabledButtons().stream()
                        .filter(button -> button.isOwnedBy(seat.getFaction())
                                && button.handlerId().startsWith(PREFIX))
                        .filter(button -> !context.alreadyPressed(prompt, button))
                        .filter(button ->
                                wonWithStructuresLeft(game, seat, StringUtils.removeStart(button.handlerId(), PREFIX)))
                        .map(button -> new Prompts.Match(prompt, button)))
                .findFirst()
                .map(match -> match.press("assimilate the structures on "
                        + StringUtils.removeStart(match.button().handlerId(), PREFIX)));
    }

    public static boolean wonWithStructuresLeft(Game game, Player seat, String planetName) {
        UnitHolder planet = ButtonHelper.getUnitHolderFromPlanetName(planetName, game);
        if (planet == null) return false;
        if (BoardView.groundForces(planet, seat) == 0 || BoardView.enemyGroundForcesOn(game, seat, planet)) {
            return false;
        }
        int docks = foreign(game, seat, planet, UnitType.Spacedock);
        int pds = foreign(game, seat, planet, UnitType.Pds);
        if (docks + pds == 0) return false;
        return room(game, seat, SPACE_DOCK) >= docks && room(game, seat, PDS) >= pds;
    }

    private static int foreign(Game game, Player seat, UnitHolder planet, UnitType type) {
        return game.getRealPlayers().stream()
                .filter(other -> other != seat)
                .mapToInt(other -> BoardView.count(planet, other, type))
                .sum();
    }

    private static int room(Game game, Player seat, String asyncId) {
        int cap = seat.getUnitCap(asyncId);
        if (cap <= 0) return Integer.MAX_VALUE;
        return cap - ButtonHelper.getNumberOfUnitsOnTheBoard(game, seat, asyncId);
    }
}
