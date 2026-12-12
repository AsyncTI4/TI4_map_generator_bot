package ti4.ai.l1z1x;

import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.AiExperiments;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.PlanetStake;
import ti4.ai.perception.AiPrompt;
import ti4.ai.tactical.TacticalRules;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class AssimilateRules {

    public static final String ABILITY = "assimilate";
    public static final String PREFIX = "assimilate_";
    public static final long GRACE_MILLIS = 90_000L;
    private static final String PDS = "pds";
    private static final String SPACE_DOCK = "sd";
    private static final String BUILD_PREFIX = "tacticalActionBuild_";
    private static final String ASSIMILATED_KEY = "assimilated|";
    private static final String EXPECTED_KEY = "assimilateExpected|";

    public static Optional<AiDecision> next(AiTurnContext context) {
        Player seat = context.seat();
        if (!assimilates(seat)) return Optional.empty();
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
                .map(match -> press(context, match));
    }

    private static boolean assimilates(Player seat) {
        return seat.hasAbility(ABILITY) && AiExperiments.auditFixes(seat);
    }

    private static AiDecision press(AiTurnContext context, Prompts.Match match) {
        String planetName = StringUtils.removeStart(match.button().handlerId(), PREFIX);
        Tile tile = context.game().getTileFromPlanet(planetName);
        if (tile != null && context.isActivePlayer()) {
            context.memory().put(assimilatedKey(context, tile), String.valueOf(context.now()));
        }
        return match.press("assimilate the structures on " + planetName);
    }

    public static Optional<AiDecision> holdProduction(AiTurnContext context, List<AiPrompt> turn, Tile tile) {
        Player seat = context.seat();
        if (!assimilates(seat) || !context.isActivePlayer()) return Optional.empty();
        Game game = context.game();
        boolean structuresToTake = tile.getPlanetUnitHolders().stream()
                .anyMatch(planet -> wonWithStructuresLeft(game, seat, planet.getName()));
        if (structuresToTake) {
            return graceWait(context, EXPECTED_KEY + scope(context, tile), "its Assimilate button");
        }
        Optional<Long> assimilatedAt =
                context.memory().get(assimilatedKey(context, tile)).map(Long::parseLong);
        if (assimilatedAt.isEmpty() || context.now() - assimilatedAt.get() >= GRACE_MILLIS) return Optional.empty();
        if (Prompts.owned(turn, context.faction(), (BUILD_PREFIX + tile.getPosition())::equals)
                .isPresent()) {
            return Optional.empty();
        }
        if (TacticalRules.builtThisAction(context)) return Optional.empty();
        if (Helper.getProductionValue(seat, game, tile, false) <= 0) return Optional.empty();
        return Optional.of(new AiDecision.Wait(
                assimilatedAt.get() + GRACE_MILLIS, "the build button of its assimilated space dock"));
    }

    private static Optional<AiDecision> graceWait(AiTurnContext context, String key, String reason) {
        long since = context.memory().get(key).map(Long::parseLong).orElse(context.now());
        if (!context.memory().has(key)) context.memory().put(key, String.valueOf(since));
        if (context.now() - since >= GRACE_MILLIS) return Optional.empty();
        return Optional.of(new AiDecision.Wait(since + GRACE_MILLIS, reason));
    }

    private static String assimilatedKey(AiTurnContext context, Tile tile) {
        return ASSIMILATED_KEY + scope(context, tile);
    }

    private static String scope(AiTurnContext context, Tile tile) {
        return TacticalRules.actionKey(context) + "|" + tile.getPosition();
    }

    public static double gainedStructures(Game game, Player seat, UnitHolder planet) {
        if (!assimilates(seat)) return 0;
        int docks = foreign(game, seat, planet, UnitType.Spacedock);
        int pds = foreign(game, seat, planet, UnitType.Pds);
        if (!reinforcementsTakeAll(game, seat, docks, pds)) return 0;
        return docks * PlanetStake.SPACE_DOCK + pds * PlanetStake.PDS;
    }

    public static boolean wonWithStructuresLeft(Game game, Player seat, String planetName) {
        UnitHolder planet = ButtonHelper.getUnitHolderFromPlanetName(planetName, game);
        if (planet == null) return false;
        if (BoardView.groundForces(planet, seat) == 0 || BoardView.enemyGroundForcesOn(game, seat, planet)) {
            return false;
        }
        int docks = foreign(game, seat, planet, UnitType.Spacedock);
        int pds = foreign(game, seat, planet, UnitType.Pds);
        return reinforcementsTakeAll(game, seat, docks, pds);
    }

    private static boolean reinforcementsTakeAll(Game game, Player seat, int docks, int pds) {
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
