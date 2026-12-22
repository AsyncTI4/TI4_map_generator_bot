package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna;

import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Msg;
import ti4.model.UnitModel;

@UtilityClass
public class AeternaBreakthroughHandler {

    public static boolean hasTwilightDefenseSystem(Player player, Planet planet) {
        if (player == null || planet == null || !player.hasUnlockedBreakthrough("aeternabt")) {
            return false;
        }

        return planet.getUnitKeysForPlayer(player).stream()
                .map(Units.UnitKey::unitType)
                .anyMatch(type -> type == UnitType.Mech || type == UnitType.Spacedock);
    }

    public static boolean hasTwilightDefenseCoverage(Game game, Player player, String tilePosition) {
        if (game == null || player == null || tilePosition == null) {
            return false;
        }

        Set<String> coveredTiles =
                Adjacency.of(game, player).forEffects().withSelf().into(tilePosition);
        coveredTiles.add(tilePosition);

        for (String position : coveredTiles) {
            Tile tile = game.getTileByPosition(position);
            if (tile == null || tile.isScar(game)) {
                continue;
            }

            for (UnitHolder holder : tile.getUnitHolders().values()) {
                if (holder instanceof Planet planet && hasTwilightDefenseSystem(player, planet)) {
                    return true;
                }
            }
        }

        return false;
    }

    public static UnitModel getTwilightDefenseCannon(Player player, Planet planet, boolean deepSpaceCannon) {
        if (!hasTwilightDefenseSystem(player, planet)) {
            return null;
        }

        UnitModel cannon = new UnitModel();
        cannon.setSpaceCannonDieCount(1);
        cannon.setSpaceCannonHitsOn(6);
        cannon.setDeepSpaceCannon(deepSpaceCannon);
        cannon.setName(Msg.of("homebrew.aeternaBreakthrough.spaceCannon")
                .with("planet", Helper.getPlanetRepresentationPlusEmoji(planet.getName()))
                .build(player));
        cannon.setAsyncId(planet.getName() + "aeternabt");
        cannon.setId(planet.getName() + "aeternabt");
        cannon.setBaseType("pds");
        cannon.setFaction(player.getFaction());
        return cannon;
    }
}
