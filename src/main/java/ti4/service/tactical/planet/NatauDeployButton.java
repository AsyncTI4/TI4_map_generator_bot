package ti4.service.tactical.planet;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tactical.LandingContext;
import ti4.service.tactical.PlanetAbilityButton;

public final class NatauDeployButton implements PlanetAbilityButton {
    @Override
    public boolean enabled(LandingContext ctx) {
        return canDeploy(ctx.game, ctx.mainPlayer, ctx.tile.getPosition())
                && ButtonHelperFactionSpecific.vortexButtonAvailable(
                        ctx.game, Units.getUnitKey(UnitType.Mech, ctx.mainPlayer.getColor()));
    }

    @Override
    public List<Button> build(LandingContext ctx) {
        return List.of(
                Buttons.green("natauDeploy_" + ctx.planetName, "Deploy Mech On " + ctx.planetRep, FactionEmojis.natau));
    }

    public static boolean canDeploy(ti4.game.Game game, ti4.game.Player player, String position) {
        ti4.game.Tile tile = game.getTileByPosition(position);
        return player.hasUnit("natau_mech")
                && position.equals(game.getActiveSystem())
                && tile != null
                && (isAnomalyWithPlayersShips(game, player, tile)
                        || Adjacency.of(game, player).forEffects().from(position).stream()
                                .map(game::getTileByPosition)
                                .anyMatch(adjacent -> isAnomalyWithPlayersShips(game, player, adjacent)));
    }

    private static boolean isAnomalyWithPlayersShips(ti4.game.Game game, ti4.game.Player player, ti4.game.Tile tile) {
        return tile != null && tile.isAnomaly(game, player) && FoWHelper.playerHasActualShipsInSystem(player, tile);
    }
}
