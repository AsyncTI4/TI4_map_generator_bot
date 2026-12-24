package ti4.helpers;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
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

    private static final Set<String> TEMPORARY_PERSISTENCE_TYPES = Set.of(
            Constants.MOD_TEMP_ONE_ROUND,
            Constants.MOD_TEMP_ONE_UNIT_ABILITY_ROLL,
            Constants.MOD_TEMP_ONE_COMBAT,
            Constants.MOD_TEMP_ONE_TACTICAL_ACTION);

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
            boolean applies = modifier.getApplyToOpponent() == isApplyToOpponent && appliesToRoll(modifier, rollType);
            if (applies) {
                currentRoundResults.add(new NamedCombatModifierModel(
                        modifier, Mapper.getRelatedName(mod.getRelatedID(), mod.getRelatedType())));
            }
            if (isUsedUpBy(modifier, applies, rollType)) {
                player.removeTempMod(mod);
            }
        }
        return List.copyOf(currentRoundResults);
    }

    private static boolean appliesToRoll(CombatModifierModel modifier, CombatRollType rollType) {
        return lastsOneUnitAbilityRoll(modifier)
                ? rollType != CombatRollType.combatround
                : modifier.getForCombatAbility() == rollType;
    }

    private static boolean isUsedUpBy(CombatModifierModel modifier, boolean applies, CombatRollType rollType) {
        if (lastsOneUnitAbilityRoll(modifier)) return applies;
        return Constants.MOD_TEMP_ONE_ROUND.equals(modifier.getPersistenceType()) && rollType != CombatRollType.AFB;
    }

    private static boolean lastsOneUnitAbilityRoll(CombatModifierModel modifier) {
        return Constants.MOD_TEMP_ONE_UNIT_ABILITY_ROLL.equals(modifier.getPersistenceType());
    }

    public static TemporaryCombatModifierModel getPossibleTempModifier(
            String relatedType, String relatedID, int currentTurnCount) {
        return Mapper.getCombatModifiers().values().stream()
                .filter(modifier -> modifier.isRelevantTo(relatedType, relatedID))
                .filter(modifier -> TEMPORARY_PERSISTENCE_TYPES.contains(modifier.getPersistenceType()))
                .findFirst()
                .map(modifier -> new TemporaryCombatModifierModel(relatedType, relatedID, modifier, currentTurnCount))
                .orElse(null);
    }
}
