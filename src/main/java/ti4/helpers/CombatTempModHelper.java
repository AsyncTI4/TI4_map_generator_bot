package ti4.helpers;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.game.Player;
import ti4.game.UnitHolder;
import ti4.model.CombatModifierModel;
import ti4.model.Mapper;
import ti4.model.NamedCombatModifierModel;
import ti4.model.TemporaryCombatModifierModel;
import ti4.model.TileModel;
import ti4.service.combat.CombatRollType;

@UtilityClass
public class CombatTempModHelper {

    public static void initializeNewTempMods(Player player, TileModel tile, UnitHolder holder) {
        List<TemporaryCombatModifierModel> unusedMods = player.getNewTempCombatModifiers();
        unusedMods = unusedMods.stream()
                .filter(mod -> mod.getUseInTurn() == player.getNumberOfTurns())
                .toList();
        for (TemporaryCombatModifierModel mod : unusedMods) {
            mod.setUseInSystem(tile.getId());
            mod.setUseInUnitHolder(holder.getName());
            player.addTempCombatMod(mod);
        }
        player.clearNewTempCombatModifiers();
    }

    public static void activateQueuedOpponentMods(Player modOwner, TileModel tile, UnitHolder holder) {
        List<TemporaryCombatModifierModel> queued = modOwner.getNewTempCombatModifiers().stream()
                .filter(mod -> mod.getUseInTurn() == modOwner.getNumberOfTurns())
                .filter(mod -> mod.getModifier().getApplyToOpponent())
                .filter(mod -> Constants.MOD_TEMP_ONE_TACTICAL_ACTION.equals(
                        mod.getModifier().getPersistenceType()))
                .toList();
        for (TemporaryCombatModifierModel mod : queued) {
            modOwner.getNewTempCombatModifiers().remove(mod);
            mod.setUseInSystem(tile.getId());
            mod.setUseInUnitHolder(holder.getName());
            modOwner.addTempCombatMod(mod);
        }
    }

    public static void ensureValidTempMods(Player player, TileModel tile, UnitHolder holder) {
        List<TemporaryCombatModifierModel> tempMods = new ArrayList<>(player.getTempCombatModifiers());

        for (TemporaryCombatModifierModel mod : tempMods) {
            if (mod.getUseInTurn() != player.getNumberOfTurns()) {
                player.removeTempMod(mod);
                continue;
            }

            switch (mod.getModifier().getPersistenceType()) {
                case Constants.MOD_TEMP_ONE_COMBAT -> {
                    if (!mod.getUseInUnitHolder().equals(holder.getName())
                            || !mod.getUseInSystem().equals(tile.getId())) {
                        player.removeTempMod(mod);
                    }
                }
                case Constants.MOD_TEMP_ONE_TACTICAL_ACTION -> {
                    if (!mod.getUseInSystem().equals(tile.getId())) {
                        player.removeTempMod(mod);
                    }
                }
            }
        }
    }

    public static List<NamedCombatModifierModel> buildCurrentRoundTempNamedModifiers(
            Player player, TileModel tile, UnitHolder holder, boolean isApplyToOpponent, CombatRollType rollType) {
        ensureValidTempMods(player, tile, holder);
        List<TemporaryCombatModifierModel> tempMods = new ArrayList<>(player.getTempCombatModifiers());
        List<NamedCombatModifierModel> currentRoundResults = new ArrayList<>();
        for (TemporaryCombatModifierModel mod : tempMods) {
            CombatModifierModel modifier = mod.getModifier();
            boolean unitAbilityRoll = Constants.MOD_TEMP_ONE_UNIT_ABILITY_ROLL.equals(modifier.getPersistenceType());
            boolean matchesRoll = unitAbilityRoll
                    ? rollType != CombatRollType.combatround
                    : modifier.getForCombatAbility() == rollType;
            boolean applies = matchesRoll && modifier.getApplyToOpponent() == isApplyToOpponent;
            if (applies) {
                currentRoundResults.add(new NamedCombatModifierModel(
                        modifier, Mapper.getRelatedName(mod.getRelatedID(), mod.getRelatedType())));
            }
            if ((unitAbilityRoll && applies)
                    || (Constants.MOD_TEMP_ONE_ROUND.equals(modifier.getPersistenceType())
                            && rollType != CombatRollType.AFB)) {
                player.removeTempMod(mod);
            }
        }
        return List.copyOf(currentRoundResults);
    }

    public static TemporaryCombatModifierModel getPossibleTempModifier(
            String relatedType, String relatedID, int currentTurnCount) {
        TemporaryCombatModifierModel result = null;
        var combatModifiers = Mapper.getCombatModifiers();
        Optional<CombatModifierModel> relevantMod = combatModifiers.values().stream()
                .filter(modifier -> modifier.isRelevantTo(relatedType, relatedID)
                        && (Constants.MOD_TEMP_ONE_ROUND.equals(modifier.getPersistenceType())
                                || Constants.MOD_TEMP_ONE_UNIT_ABILITY_ROLL.equals(modifier.getPersistenceType())
                                || Constants.MOD_TEMP_ONE_COMBAT.equals(modifier.getPersistenceType())
                                || Constants.MOD_TEMP_ONE_TACTICAL_ACTION.equals(modifier.getPersistenceType())))
                .findFirst();
        if (relevantMod.isPresent()) {
            result = new TemporaryCombatModifierModel(relatedType, relatedID, relevantMod.get(), currentTurnCount);
        }
        return result;
    }
}
