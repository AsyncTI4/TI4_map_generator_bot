package ti4.discord.interactions.buttons.handlers.combat;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.ids.AutoAssignGroundHitsButtonIds;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.service.combat.CombatHitButtons;

@UtilityClass
public class SpaceCannonDefenceHitButtons {

    public static List<Button> beforeACancel(Player target, Tile tile, String planet, int hits) {
        List<Button> buttons = assignment(target, tile, planet, hits, "deleteThis_groundcombat");
        buttons.add(CombatHitButtons.cancelHit(
                target.factionButtonChecker()
                        + CancelSpaceCannonDefenceHitsButtonId.of(tile.getPosition(), hits, planet),
                Lang.forCorrectChannel(target)));
        return buttons;
    }

    public static List<Button> afterACancel(Player target, Tile tile, String planet, int hits) {
        return assignment(target, tile, planet, hits, "_groundcombat");
    }

    private static List<Button> assignment(Player target, Tile tile, String planet, int hits, String manualSuffix) {
        SupportedLanguage lang = Lang.forCorrectChannel(target);
        List<Button> buttons = new ArrayList<>();
        buttons.add(CombatHitButtons.autoAssign(
                target.factionButtonChecker() + AutoAssignGroundHitsButtonIds.format(planet, hits), hits, lang));
        buttons.add(CombatHitButtons.manualAssign("getDamageButtons_" + tile.getPosition() + manualSuffix, hits, lang));
        return buttons;
    }
}
