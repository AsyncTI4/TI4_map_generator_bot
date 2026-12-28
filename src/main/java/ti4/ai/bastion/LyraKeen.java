package ti4.ai.bastion;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.CombatLosses;
import ti4.ai.component.Common;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitKey;
import ti4.model.UnitModel;

@UtilityClass
class LyraKeen {

    static final double MIN_DESTROYED = 4;
    private static final String CHOSEN_KEY = "lyraKeen";

    static List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("answer a destroyed galvanized unit with Lyra Keen", "purgeBastionHero_")
                        .when(Common.unlocked("bastionhero"))
                        .scoredBy((context, position) -> worthPurging(context) ? 1 : 0)
                        .then((context, position) -> lostGalvanized(context)
                                .ifPresent(unit -> context.memory().put(CHOSEN_KEY, unit.getBaseType()))),
                ButtonChoice.of("roll for the unit that was destroyed", "courageousFire_")
                        .when(context -> context.memory().has(CHOSEN_KEY))
                        .scoredBy(LyraKeen::isChosen));
    }

    static boolean worthPurging(AiTurnContext context) {
        Optional<UnitModel> unit = lostGalvanized(context);
        Optional<Tile> tile = CombatLosses.activeSystem(context);
        return unit.isPresent()
                && tile.isPresent()
                && expectedDestroyed(context.game(), context.seat(), tile.get(), unit.get()) >= MIN_DESTROYED;
    }

    static double expectedDestroyed(Game game, Player seat, Tile tile, UnitModel unit) {
        double chance = Math.clamp((11.0 - unit.getCombatHitsOn()) / 10, 0, 1);
        double worth = 0;
        for (UnitHolder holder : tile.getUnitHolders().values()) {
            for (UnitKey key : holder.getUnitKeys()) {
                Player owner = game.getPlayerFromColorOrFaction(key.getColor());
                if (owner == null || !owner.isRealPlayer()) return 0;
                if (owner == seat || seat.getAllianceMembers().contains(owner.getFaction())) continue;
                worth += holder.getUnitCount(key) * Worth.unit(owner, key.unitType());
            }
        }
        return chance * worth;
    }

    private static Optional<UnitModel> lostGalvanized(AiTurnContext context) {
        return CombatLosses.galvanizedUnits(context).keySet().stream()
                .map(type -> BoardView.model(context.seat(), type))
                .flatMap(Optional::stream)
                .filter(unit -> unit.getCombatHitsOn() > 0)
                .min(Comparator.comparingInt(UnitModel::getCombatHitsOn));
    }

    private static double isChosen(AiTurnContext context, String argument) {
        return argument.endsWith("_bastionhero")
                        && context.memory()
                                .get(CHOSEN_KEY)
                                .filter(chosen -> argument.startsWith(chosen + "_"))
                                .isPresent()
                ? 1
                : 0;
    }
}
