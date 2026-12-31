package ti4.service.tactical.planet;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tactical.LandingContext;
import ti4.service.tactical.PlanetAbilityButton;
import ti4.service.tactical.TacticalMessages;

public final class CrimsonDeployButton implements PlanetAbilityButton {
    public boolean enabled(LandingContext ctx) {
        UnitKey mech = Units.getUnitKey(UnitType.Mech, ctx.mainPlayer.getColor());
        boolean hasReinforcement = ButtonHelperFactionSpecific.vortexButtonAvailable(ctx.game, mech);

        boolean teCondition = ctx.mainPlayer.hasUnit("crimson_mech")
                && (!ctx.tile.isScar() || ctx.mainPlayer.hasTech("resjolr"))
                && (!ButtonHelper.isLawInPlay(ctx.game, "articles_war") || ctx.mainPlayer.hasTech("resjolr"))
                && (ctx.tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_BREACH_ACTIVE)
                        || FoWHelper.otherPlayersHaveShipsInSystem(ctx.mainPlayer, ctx.tile, ctx.game))
                && hasReinforcement;
        boolean tkCondition = ctx.mainPlayer.hasUnit("tk-revenant")
                && (!ctx.tile.isScar() || ctx.mainPlayer.hasTech("resjolr"))
                && ctx.tile.containsPlayersUnitsWithModelCondition(ctx.mainPlayer, UnitModel::isNonFighterShip)
                && hasReinforcement;
        return teCondition || tkCondition;
    }

    public List<Button> build(LandingContext ctx) {
        String id = "revenantDeploy_" + ctx.planetName;
        return List.of(Buttons.green(
                id, TacticalMessages.deployMechButton(ctx.planetRep), Lang.of(ctx.mainPlayer), FactionEmojis.Crimson));
    }
}
