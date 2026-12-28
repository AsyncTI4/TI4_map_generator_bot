package ti4.ai.bastion;

import java.util.List;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.CommanderGoals;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;

@UtilityClass
class PhoenixStandard {

    private static final String ABILITY = "phoenixstandard";
    private static final int GALVANIZE_TOKENS = 7;

    static List<ButtonChoice> choices() {
        return List.of(ButtonChoice.of("galvanize a unit that survived the combat", "phoenixStandard_")
                .when(Common.ability(ABILITY))
                .when(context -> CommanderGoals.on(context.seat()))
                .wholeTurn()
                .scoredBy((context, place) -> canGalvanizeAt(context, place) ? 1 : 0)
                .then((context, place) -> context.memory().put(usedKey(context, place), "")));
    }

    private static boolean canGalvanizeAt(AiTurnContext context, String place) {
        Game game = context.game();
        Player seat = context.seat();
        String holderName = StringUtils.substringAfter(place, "_");
        return !context.memory().has(usedKey(context, place))
                && tokensPlaced(game) < GALVANIZE_TOKENS
                && Worth.tile(game, StringUtils.substringBefore(place, "_"))
                        .filter(tile -> combatOver(game, seat, tile, holderName))
                        .map(tile -> tile.getUnitHolders().get(holderName))
                        .filter(holder -> ungalvanizedUnitOn(seat, holder))
                        .isPresent();
    }

    private static String usedKey(AiTurnContext context, String place) {
        return "phoenixStandard|" + context.turnKey() + "|" + place;
    }

    private static boolean combatOver(Game game, Player seat, Tile tile, String holderName) {
        UnitHolder holder = tile.getUnitHolders().get(holderName);
        if (holder == null) return false;
        return BoardView.SPACE.equals(holderName)
                ? !BoardView.hasEnemyShips(game, seat, tile)
                : !BoardView.enemyGroundForcesOn(game, seat, holder);
    }

    private static int tokensPlaced(Game game) {
        return game.getTileMap().values().stream()
                .flatMap(tile -> tile.getUnitHolders().values().stream())
                .mapToInt(UnitHolder::getTotalGalvanizedCount)
                .sum();
    }

    static boolean ungalvanizedUnitOn(Player seat, UnitHolder holder) {
        return holder.getUnitKeysForPlayer(seat).stream()
                .anyMatch(key -> holder.getUnitCount(key) > holder.getGalvanizedUnitCount(key));
    }
}
