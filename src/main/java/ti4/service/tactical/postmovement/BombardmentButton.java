package ti4.service.tactical.postmovement;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.service.combat.CombatRollType;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.agent.modules.homebrew.TnelisAgent;
import ti4.service.tactical.PostMovementAbilityButton;
import ti4.service.tactical.PostMovementButtonContext;

public final class BombardmentButton implements PostMovementAbilityButton {
    public boolean enabled(PostMovementButtonContext ctx) {
        return ctx.tile().getUnitHolders().size() > 1
                && (ti4.helpers.ButtonHelper.getTilesOfUnitsWithBombard(ctx.player(), ctx.game())
                                .contains(ctx.tile())
                        || TnelisAgent.bombardingShip(ctx.player(), ctx.tile()).isPresent());
    }

    public List<Button> build(PostMovementButtonContext ctx) {
        List<Button> buttons = new ArrayList<>();
        if (ctx.player().hasTechReady("aobrynfolkrg")) {
            buttons.add(Buttons.red(
                    ctx.player().factionButtonChecker() + "exhaustTech_aobrynfolkrg",
                    "Use Roar of the Gjallarhorn",
                    FactionEmojis.brynfolk));
        }
        buttons.add(rollButton(ctx.player(), ctx.tile()));
        return buttons;
    }

    public static Button rollButton(Player player, Tile tile) {
        String prefix = tile.getUnitHolders().size() > 2 ? "bombardConfirm_combatRoll_" : "combatRoll_";
        return Buttons.gray(
                prefix + tile.getPosition() + "_space_" + CombatRollType.bombardment,
                Msg.of("combat.buttons.bombardment.button"),
                Lang.of(player));
    }
}
