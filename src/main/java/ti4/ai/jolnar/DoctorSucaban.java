package ti4.ai.jolnar;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.Threats;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class DoctorSucaban {

    public static final String AGENT = "jolnaragent";
    static final int GARRISON = 1;
    static final int EXPOSED_EXTRA = 1;
    static final int HOME_EXTRA = 1;

    public record Removal(String position, String holder) {

        String handlerSuffix() {
            return position + "_" + holder;
        }
    }

    private record Spare(Removal removal, int count, boolean home) {}

    public static List<Removal> spareInfantry(Game game, Player seat, int cost) {
        if (cost <= 0 || !AiExperiments.auditFixes(seat)) return List.of();
        if (!seat.hasLeader(AGENT) || !seat.hasUnexhaustedLeader(AGENT)) return List.of();
        Set<String> exposed = Threats.reachableByEnemies(game, seat);
        Tile home = seat.getHomeSystemTile();
        List<Spare> spares = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            boolean atHome = home != null && home.getPosition().equals(tile.getPosition());
            int keep =
                    GARRISON + (exposed.contains(tile.getPosition()) ? EXPOSED_EXTRA : 0) + (atHome ? HOME_EXTRA : 0);
            for (Planet planet : tile.getPlanetUnitHolders()) {
                int spare = BoardView.count(planet, seat, UnitType.Infantry) - keep;
                if (spare > 0) spares.add(new Spare(new Removal(tile.getPosition(), planet.getName()), spare, atHome));
            }
        }
        spares.sort(Comparator.comparing(Spare::home)
                .thenComparing(Comparator.comparingInt(Spare::count).reversed())
                .thenComparing(spare -> spare.removal().handlerSuffix()));
        List<Removal> removals = new ArrayList<>();
        for (Spare spare : spares) {
            for (int i = 0; i < spare.count() && removals.size() < cost; i++) removals.add(spare.removal());
        }
        return List.copyOf(removals);
    }
}
