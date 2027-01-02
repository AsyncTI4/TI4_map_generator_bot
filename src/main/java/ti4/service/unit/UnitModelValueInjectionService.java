package ti4.service.unit;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronSalvageRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaUnitsHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiUnitHandler;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units.UnitType;
import ti4.model.Mapper;
import ti4.model.MutationModel;
import ti4.model.UnitModel;
import ti4.service.franken.FrankenUnitService;
import ti4.service.game.MonumentsService;
import ti4.service.game.NekroMonumentService;
import ti4.service.map.RefractureRulesService;

@UtilityClass
public class UnitModelValueInjectionService {

    private boolean isKryxosUnit(Player player, UnitModel unit, String id, UnitType type) {
        return unit.getUnitType() == type && id.equals(unit.getId()) && player.hasUnit(id);
    }

    public UnitModel injectPlayerUnitValues(Player player, UnitModel unit) {
        Objects.requireNonNull(player);
        Objects.requireNonNull(unit);

        UnitModel injectedUnit = injectSingleUnitValues(player, unit);
        if (!FrankenUnitService.isDuplicateUnitCombiningEnabled(player)) {
            return injectedUnit;
        }
        List<UnitModel> matchingUnits = player.getUnitsOwned().stream()
                .map(Mapper::getUnit)
                .filter(Objects::nonNull)
                .filter(ownedUnit -> unit.getAsyncId().equalsIgnoreCase(ownedUnit.getAsyncId()))
                .toList();
        if (matchingUnits.size() < 2) {
            return injectedUnit;
        }
        return combineDuplicateUnits(
                player,
                injectedUnit,
                matchingUnits.stream()
                        .map(ownedUnit -> injectSingleUnitValues(player, ownedUnit))
                        .toList());
    }

    private UnitModel injectSingleUnitValues(Player player, UnitModel unit) {
        UnitValueInjection values = getPlayerUnitValueInjection(player, unit);
        UnitModel injectedUnit = values.isEmpty() ? unit : injectValues(unit, values);
        if (player.hasAbility("iterative_morphogenesis")
                && player.hasMutation("gmutation_delta")
                && isKryxosUnit(player, unit, "kryxos_flagship2", UnitType.Flagship)) {
            if (injectedUnit == unit) injectedUnit = copyUnit(unit);
            injectedUnit.setAfbDieCount(injectedUnit.getCombatHitsOn());
            injectedUnit.setAfbHitsOn(injectedUnit.getCombatHitsOn());
        }
        if (player.hasTech("resraly")
                && unit.isNonFighterShip()
                && unit.getCapacityValue() < 1
                && injectedUnit.getCapacityValue() < 1) {
            if (injectedUnit == unit) injectedUnit = copyUnit(unit);
            injectedUnit.setCapacityValue(1);
        }
        if (RefractureRulesService.hasDoubledDemeterCapacity(player.getGame(), player)
                && injectedUnit.getCapacityValue() > 0) {
            if (injectedUnit == unit) {
                injectedUnit = copyUnit(unit);
            }
            injectedUnit.setCapacityValue(injectedUnit.getCapacityValue() * 2);
        }
        String salvageRules = IronSalvageRelicHandler.getUnitRulesText(player, unit.getUnitType());
        if (!salvageRules.isBlank()) {
            if (injectedUnit == unit) injectedUnit = copyUnit(unit);
            String ability = injectedUnit.getAbility().orElse("");
            String appended = ability.isBlank() ? salvageRules : ability + "\n\n" + salvageRules;
            injectedUnit.setAbility(appended.length() <= 1024 ? appended : appended.substring(0, 1021) + "...");
        }
        String requiredTech = unit.getRequiredTechId().orElse("");
        if (player.hasTech(requiredTech)) {
            String mutations = player.getMutations().stream()
                    .map(Mapper::getMutation)
                    .filter(Objects::nonNull)
                    .filter(mutation -> requiredTech.equals(mutation.getTechnology()))
                    .sorted(Comparator.comparing(MutationModel::getName))
                    .map(mutation -> "**" + mutation.getName() + "**: " + Objects.toString(mutation.getText(), ""))
                    .collect(java.util.stream.Collectors.joining("\n\n"));
            if (!mutations.isBlank()) {
                if (injectedUnit == unit) injectedUnit = copyUnit(unit);
                String ability = injectedUnit.getAbility().orElse("");
                String appended = ability.isBlank() ? mutations : ability + "\n\n" + mutations;
                injectedUnit.setAbility(appended.length() <= 1024 ? appended : appended.substring(0, 1021) + "...");
            }
        }
        if (player.getGame().isMonumentsMode() && "nekro_monument".equals(unit.getId())) {
            if (injectedUnit == unit) {
                injectedUnit = copyUnit(unit);
            }
            List<UnitModel> copiedMonuments = NekroMonumentService.getCopiedMonuments(player.getGame(), player);
            String baseAbility = unit.getAbility().orElse("");
            int copiedAbilityStart = baseAbility.indexOf("\n\n**");
            if (copiedAbilityStart >= 0) {
                baseAbility = baseAbility.substring(0, copiedAbilityStart);
            }
            if (!copiedMonuments.isEmpty()) {
                injectedUnit.setMoveValue(Math.max(
                        unit.getMoveValue(),
                        copiedMonuments.stream()
                                .mapToInt(UnitModel::getMoveValue)
                                .max()
                                .orElse(0)));
                injectedUnit.setProductionValue(Math.max(
                        unit.getProductionValue(),
                        copiedMonuments.stream()
                                .mapToInt(UnitModel::getProductionValue)
                                .max()
                                .orElse(0)));
                injectedUnit.setCapacityValue(Math.max(
                        unit.getCapacityValue(),
                        copiedMonuments.stream()
                                .mapToInt(UnitModel::getCapacityValue)
                                .max()
                                .orElse(0)));
                injectedUnit.setFleetSupplyBonus(Math.max(
                        unit.getFleetSupplyBonus(),
                        copiedMonuments.stream()
                                .mapToInt(UnitModel::getFleetSupplyBonus)
                                .max()
                                .orElse(0)));
                injectedUnit.setCapacityUsed(Math.max(
                        unit.getCapacityUsed(),
                        copiedMonuments.stream()
                                .mapToInt(UnitModel::getCapacityUsed)
                                .max()
                                .orElse(0)));
                injectedUnit.setCost(Math.max(
                        unit.getCost(),
                        copiedMonuments.stream()
                                .map(UnitModel::getCost)
                                .max(Float::compare)
                                .orElse(0.0F)));
                injectedUnit.setCombatDieCount(Math.max(
                        unit.getCombatDieCount(),
                        copiedMonuments.stream()
                                .mapToInt(UnitModel::getCombatDieCount)
                                .max()
                                .orElse(0)));
                injectedUnit.setCombatHitsOn(copiedMonuments.stream()
                        .filter(monument -> monument.getCombatDieCount() > 0)
                        .mapToInt(UnitModel::getCombatHitsOn)
                        .min()
                        .orElse(unit.getCombatHitsOn()));
                injectedUnit.setAfbDieCount(Math.max(
                        unit.getAfbDieCount(),
                        copiedMonuments.stream()
                                .mapToInt(UnitModel::getAfbDieCount)
                                .max()
                                .orElse(0)));
                injectedUnit.setAfbHitsOn(copiedMonuments.stream()
                        .filter(monument -> monument.getAfbDieCount() > 0)
                        .mapToInt(UnitModel::getAfbHitsOn)
                        .min()
                        .orElse(unit.getAfbHitsOn()));
                injectedUnit.setBombardDieCount(Math.max(
                        unit.getBombardDieCount(),
                        copiedMonuments.stream()
                                .mapToInt(UnitModel::getBombardDieCount)
                                .max()
                                .orElse(0)));
                injectedUnit.setBombardHitsOn(copiedMonuments.stream()
                        .filter(monument -> monument.getBombardDieCount() > 0)
                        .mapToInt(UnitModel::getBombardHitsOn)
                        .min()
                        .orElse(unit.getBombardHitsOn()));
                injectedUnit.setSpaceCannonDieCount(Math.max(
                        unit.getSpaceCannonDieCount(),
                        copiedMonuments.stream()
                                .mapToInt(UnitModel::getSpaceCannonDieCount)
                                .max()
                                .orElse(0)));
                injectedUnit.setSpaceCannonHitsOn(copiedMonuments.stream()
                        .filter(monument -> monument.getSpaceCannonDieCount() > 0)
                        .mapToInt(UnitModel::getSpaceCannonHitsOn)
                        .min()
                        .orElse(unit.getSpaceCannonHitsOn()));
                injectedUnit.setDeepSpaceCannon(
                        unit.getDeepSpaceCannon() || copiedMonuments.stream().anyMatch(UnitModel::getDeepSpaceCannon));
                injectedUnit.setPlanetaryShield(
                        unit.getPlanetaryShield() || copiedMonuments.stream().anyMatch(UnitModel::getPlanetaryShield));
                injectedUnit.setSustainDamage(
                        unit.getSustainDamage() || copiedMonuments.stream().anyMatch(UnitModel::getSustainDamage));
                injectedUnit.setDisablesPlanetaryShield(unit.getDisablesPlanetaryShield()
                        || copiedMonuments.stream().anyMatch(UnitModel::getDisablesPlanetaryShield));
                injectedUnit.setCanBeDirectHit(
                        unit.getCanBeDirectHit() || copiedMonuments.stream().anyMatch(UnitModel::getCanBeDirectHit));
                injectedUnit.setIsGroundForce(
                        unit.getIsGroundForce() || copiedMonuments.stream().anyMatch(UnitModel::getIsGroundForce));
                String copiedAbilityText = copiedMonuments.stream()
                        .map(monument -> "**" + monument.getName() + "**: "
                                + monument.getAbility().orElse(""))
                        .collect(java.util.stream.Collectors.joining("\n"));
                if (copiedAbilityText.length() <= 1024) {
                    injectedUnit.setAbility(copiedAbilityText);
                } else {
                    injectedUnit.setAbility(copiedAbilityText.substring(0, 1021) + "...");
                }
            } else {
                injectedUnit.setAbility(baseAbility);
            }
        }
        if ("thurviali_mech".equals(unit.getId())) {
            if (injectedUnit == unit) {
                injectedUnit = copyUnit(unit);
            }
            String baseAbility = unit.getAbility().orElse("");
            int copiedAbilityStart = baseAbility.indexOf("\n\n**");
            if (copiedAbilityStart >= 0) {
                baseAbility = baseAbility.substring(0, copiedAbilityStart);
            }
            String copiedAbilityText = ThurvialiUnitHandler.getCoexistingMechOwners(player.getGame(), player).stream()
                    .flatMap(owner -> owner.getUnitsOwned().stream())
                    .map(Mapper::getUnit)
                    .filter(Objects::nonNull)
                    .filter(other -> other.getUnitType() == UnitType.Mech)
                    .filter(other -> other.getAbility().isPresent())
                    .map(other ->
                            "**" + other.getName() + "**: " + other.getAbility().orElse(""))
                    .distinct()
                    .collect(java.util.stream.Collectors.joining("\n"));
            String ability = copiedAbilityText.isBlank() ? baseAbility : baseAbility + "\n\n" + copiedAbilityText;
            injectedUnit.setAbility(ability.length() <= 1024 ? ability : ability.substring(0, 1021) + "...");
        }
        if (player.hasRelic("lightrailordnance_br") && unit.getUnitType() == UnitType.Spacedock) {
            UnitModel pds = player.getUnitFromAsyncID(UnitType.Pds.getValue());
            if (pds != null) {
                injectedUnit = addLightrailOrdnanceAttributes(injectedUnit, pds);
            }
        }
        UnitModel openSourceProfile = Mapper.getUnit(player.getGame().getStoredValue("theodisiOpenSourceRoboticsUnit"));
        if (ButtonHelper.isLawInPlay(player.getGame(), "opensourcerobotics")
                && openSourceProfile != null
                && unit.getUnitType() == openSourceProfile.getUnitType()) {
            if (injectedUnit == unit) injectedUnit = copyUnit(unit);
            String openSourceAbility = openSourceProfile.getAbility().orElse("");
            String openSourceLabel = "**Open Source Robotics — " + openSourceProfile.getName() + "**";
            injectedUnit.setName(unit.getName() + " | " + openSourceProfile.getName());
            injectedUnit.setAbility(
                    openSourceAbility.isBlank() ? openSourceLabel : openSourceLabel + "\n" + openSourceAbility);
            injectedUnit.setProductionValue(openSourceProfile.getProductionValue());
            injectedUnit.setCapacityValue(openSourceProfile.getCapacityValue());
            injectedUnit.setSustainDamage(openSourceProfile.getSustainDamage());
            injectedUnit.setPlanetaryShield(openSourceProfile.getPlanetaryShield());
            injectedUnit.setDeepSpaceCannon(openSourceProfile.getDeepSpaceCannon());
            injectedUnit.setDisablesPlanetaryShield(openSourceProfile.getDisablesPlanetaryShield());
            injectedUnit.setCanBeDirectHit(openSourceProfile.getCanBeDirectHit());
            injectedUnit.setAfbDieCount(openSourceProfile.getAfbDieCount());
            injectedUnit.setAfbHitsOn(openSourceProfile.getAfbHitsOn());
            injectedUnit.setBombardDieCount(openSourceProfile.getBombardDieCount());
            injectedUnit.setBombardHitsOn(openSourceProfile.getBombardHitsOn());
            injectedUnit.setSpaceCannonDieCount(openSourceProfile.getSpaceCannonDieCount());
            injectedUnit.setSpaceCannonHitsOn(openSourceProfile.getSpaceCannonHitsOn());
        }
        return injectedUnit;
    }

    private UnitModel addLightrailOrdnanceAttributes(UnitModel spaceDock, UnitModel pds) {
        UnitModel enhancedSpaceDock = copyUnit(spaceDock);
        enhancedSpaceDock.setMoveValue(Math.max(spaceDock.getMoveValue(), pds.getMoveValue()));
        enhancedSpaceDock.setProductionValue(Math.max(spaceDock.getProductionValue(), pds.getProductionValue()));
        enhancedSpaceDock.setCapacityValue(Math.max(spaceDock.getCapacityValue(), pds.getCapacityValue()));
        enhancedSpaceDock.setFleetSupplyBonus(Math.max(spaceDock.getFleetSupplyBonus(), pds.getFleetSupplyBonus()));
        enhancedSpaceDock.setCapacityUsed(Math.max(spaceDock.getCapacityUsed(), pds.getCapacityUsed()));
        enhancedSpaceDock.setCost(Math.max(spaceDock.getCost(), pds.getCost()));
        enhancedSpaceDock.setCombatDieCount(Math.max(spaceDock.getCombatDieCount(), pds.getCombatDieCount()));
        enhancedSpaceDock.setCombatHitsOn(getBestHitsOn(
                List.of(spaceDock, pds),
                UnitModel::getCombatDieCount,
                UnitModel::getCombatHitsOn,
                spaceDock.getCombatHitsOn()));
        enhancedSpaceDock.setAfbDieCount(Math.max(spaceDock.getAfbDieCount(), pds.getAfbDieCount()));
        enhancedSpaceDock.setAfbHitsOn(getBestHitsOn(
                List.of(spaceDock, pds), UnitModel::getAfbDieCount, UnitModel::getAfbHitsOn, spaceDock.getAfbHitsOn()));
        enhancedSpaceDock.setBombardDieCount(Math.max(spaceDock.getBombardDieCount(), pds.getBombardDieCount()));
        enhancedSpaceDock.setBombardHitsOn(getBestHitsOn(
                List.of(spaceDock, pds),
                UnitModel::getBombardDieCount,
                UnitModel::getBombardHitsOn,
                spaceDock.getBombardHitsOn()));
        enhancedSpaceDock.setSpaceCannonDieCount(
                Math.max(spaceDock.getSpaceCannonDieCount(), pds.getSpaceCannonDieCount()));
        enhancedSpaceDock.setSpaceCannonHitsOn(getBestHitsOn(
                List.of(spaceDock, pds),
                UnitModel::getSpaceCannonDieCount,
                UnitModel::getSpaceCannonHitsOn,
                spaceDock.getSpaceCannonHitsOn()));
        enhancedSpaceDock.setDeepSpaceCannon(spaceDock.getDeepSpaceCannon() || pds.getDeepSpaceCannon());
        enhancedSpaceDock.setPlanetaryShield(spaceDock.getPlanetaryShield() || pds.getPlanetaryShield());
        enhancedSpaceDock.setSustainDamage(spaceDock.getSustainDamage() || pds.getSustainDamage());
        enhancedSpaceDock.setDisablesPlanetaryShield(
                spaceDock.getDisablesPlanetaryShield() || pds.getDisablesPlanetaryShield());
        enhancedSpaceDock.setCanBeDirectHit(spaceDock.getCanBeDirectHit() || pds.getCanBeDirectHit());
        enhancedSpaceDock.setIsStructure(spaceDock.getIsStructure() || pds.getIsStructure());
        enhancedSpaceDock.setIsMonument(spaceDock.getIsMonument() || pds.getIsMonument());
        enhancedSpaceDock.setIsGroundForce(spaceDock.getIsGroundForce() || pds.getIsGroundForce());
        enhancedSpaceDock.setIsShip(spaceDock.getIsShip() || pds.getIsShip());
        enhancedSpaceDock.setIsSpaceOnly(spaceDock.getIsSpaceOnly() || pds.getIsSpaceOnly());
        enhancedSpaceDock.setIsPlanetOnly(spaceDock.getIsPlanetOnly() || pds.getIsPlanetOnly());
        String pdsAbility = pds.getAbility().orElse("");
        if (!pdsAbility.isBlank()) {
            String spaceDockAbility = spaceDock.getAbility().orElse("");
            String ability = spaceDockAbility.isBlank()
                    ? "**" + pds.getName() + "**: " + pdsAbility
                    : spaceDockAbility + "\n\n**" + pds.getName() + "**: " + pdsAbility;
            enhancedSpaceDock.setAbility(ability.length() <= 1024 ? ability : ability.substring(0, 1021) + "...");
        }
        return enhancedSpaceDock;
    }

    private UnitModel combineDuplicateUnits(Player player, UnitModel representative, List<UnitModel> units) {
        UnitModel combined = copyUnit(representative);
        List<UnitModel> displayedUnits =
                units.stream().filter(unit -> unit.getFaction().isPresent()).toList();
        if (displayedUnits.isEmpty()) {
            displayedUnits = units;
        }
        combined.setName(displayedUnits.stream()
                .map(UnitModel::getName)
                .distinct()
                .collect(java.util.stream.Collectors.joining(" / ")));
        combined.setMoveValue(
                units.stream().mapToInt(UnitModel::getMoveValue).max().orElse(combined.getMoveValue()));
        combined.setProductionValue(
                units.stream().mapToInt(UnitModel::getProductionValue).max().orElse(combined.getProductionValue()));
        combined.setBasicProduction(units.stream()
                .map(UnitModel::getBasicProduction)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(combined.getBasicProduction()));
        int combinedCapacity = combined.getCapacityValue();
        int bestOtherCapacity = Integer.MIN_VALUE;
        boolean hasAeternaFlagship = false;
        for (UnitModel unit : units) {
            combinedCapacity = Math.max(combinedCapacity, unit.getCapacityValue());
            if ("aeterna_flagship".equals(unit.getId())) {
                hasAeternaFlagship = true;
            } else {
                bestOtherCapacity = Math.max(bestOtherCapacity, unit.getCapacityValue());
            }
        }
        if (hasAeternaFlagship && bestOtherCapacity != Integer.MIN_VALUE) {
            int cryptCapacityBonus = 2 * AeternaUnitsHandler.getCryptTokenCount(player.getGame(), player);
            combinedCapacity = Math.max(combinedCapacity, bestOtherCapacity + cryptCapacityBonus);
        }
        combined.setCapacityValue(combinedCapacity);
        combined.setFleetSupplyBonus(
                units.stream().mapToInt(UnitModel::getFleetSupplyBonus).max().orElse(combined.getFleetSupplyBonus()));
        combined.setCapacityUsed(
                units.stream().mapToInt(UnitModel::getCapacityUsed).max().orElse(combined.getCapacityUsed()));
        combined.setCost(
                units.stream().map(UnitModel::getCost).min(Float::compare).orElse(combined.getCost()));
        combined.setCombatDieCount(
                units.stream().mapToInt(UnitModel::getCombatDieCount).max().orElse(combined.getCombatDieCount()));
        combined.setCombatHitsOn(getBestHitsOn(
                units, UnitModel::getCombatDieCount, UnitModel::getCombatHitsOn, combined.getCombatHitsOn()));
        combined.setAfbDieCount(
                units.stream().mapToInt(UnitModel::getAfbDieCount).max().orElse(combined.getAfbDieCount()));
        combined.setAfbHitsOn(
                getBestHitsOn(units, UnitModel::getAfbDieCount, UnitModel::getAfbHitsOn, combined.getAfbHitsOn()));
        if (player.hasAbility("iterative_morphogenesis")
                && player.hasMutation("gmutation_delta")
                && units.stream().anyMatch(unit -> isKryxosUnit(player, unit, "kryxos_flagship2", UnitType.Flagship))) {
            List<UnitModel> otherUnits = units.stream()
                    .filter(unit -> !"kryxos_flagship2".equals(unit.getId()))
                    .toList();
            int combatValue = combined.getCombatHitsOn();
            int otherDice = otherUnits.stream()
                    .mapToInt(UnitModel::getAfbDieCount)
                    .max()
                    .orElse(0);
            int otherHitsOn =
                    getBestHitsOn(otherUnits, UnitModel::getAfbDieCount, UnitModel::getAfbHitsOn, combatValue);
            combined.setAfbDieCount(Math.max(combatValue, otherDice));
            combined.setAfbHitsOn(Math.min(combatValue, otherHitsOn));
        }
        combined.setBombardDieCount(
                units.stream().mapToInt(UnitModel::getBombardDieCount).max().orElse(combined.getBombardDieCount()));
        combined.setBombardHitsOn(getBestHitsOn(
                units, UnitModel::getBombardDieCount, UnitModel::getBombardHitsOn, combined.getBombardHitsOn()));
        combined.setSpaceCannonDieCount(units.stream()
                .mapToInt(UnitModel::getSpaceCannonDieCount)
                .max()
                .orElse(combined.getSpaceCannonDieCount()));
        combined.setSpaceCannonHitsOn(getBestHitsOn(
                units,
                UnitModel::getSpaceCannonDieCount,
                UnitModel::getSpaceCannonHitsOn,
                combined.getSpaceCannonHitsOn()));
        combined.setIsUpgrade(units.stream().anyMatch(UnitModel::getIsUpgrade));
        combined.setDeepSpaceCannon(units.stream().anyMatch(UnitModel::getDeepSpaceCannon));
        combined.setPlanetaryShield(units.stream().anyMatch(UnitModel::getPlanetaryShield));
        combined.setSustainDamage(units.stream().anyMatch(UnitModel::getSustainDamage));
        combined.setDisablesPlanetaryShield(units.stream().anyMatch(UnitModel::getDisablesPlanetaryShield));
        combined.setCanBeDirectHit(units.stream().anyMatch(UnitModel::getCanBeDirectHit));
        combined.setIsStructure(units.stream().anyMatch(UnitModel::getIsStructure));
        combined.setIsMonument(units.stream().anyMatch(UnitModel::getIsMonument));
        combined.setIsGroundForce(units.stream().anyMatch(UnitModel::getIsGroundForce));
        combined.setIsShip(units.stream().anyMatch(UnitModel::getIsShip));
        combined.setIsSpaceOnly(units.stream().anyMatch(UnitModel::getIsSpaceOnly));
        combined.setIsPlanetOnly(units.stream().anyMatch(UnitModel::getIsPlanetOnly));
        LinkedHashMap<String, String> abilities = new LinkedHashMap<>();
        for (UnitModel ownedUnit : displayedUnits) {
            ownedUnit
                    .getAbility()
                    .filter(ability -> !ability.isBlank())
                    .ifPresent(
                            ability -> abilities.putIfAbsent(ability, "**" + ownedUnit.getName() + "**: " + ability));
        }
        String combinedAbility = String.join("\n", abilities.values());
        combined.setAbility(
                combinedAbility.length() <= 1024 ? combinedAbility : combinedAbility.substring(0, 1021) + "...");
        return combined;
    }

    private int getBestHitsOn(
            List<UnitModel> units,
            java.util.function.ToIntFunction<UnitModel> dieCount,
            java.util.function.ToIntFunction<UnitModel> hitsOn,
            int fallback) {
        return units.stream()
                .filter(unit -> dieCount.applyAsInt(unit) > 0)
                .mapToInt(hitsOn)
                .min()
                .orElse(fallback);
    }

    // TODO: Add TF Nomad FS, 3 TF Mechs, TK Xxcha flag, Lightrail, PinkTF Flagship
    private UnitValueInjection getPlayerUnitValueInjection(Player player, UnitModel unit) {
        IntegerValueInjection integers = IntegerValueInjection.create();
        FloatValueInjection floats = FloatValueInjection.create();
        BooleanValueInjection booleans = BooleanValueInjection.create();

        if (player.hasTech("tharcanumpmy")
                && player.getPlanets().contains("fabricatestation")
                && unit.getUnitType() == UnitType.Flagship) {
            integers.productionValue(3);
        }

        if ("aeterna_flagship".equals(unit.getId())) {
            int tokenCount = AeternaUnitsHandler.getCryptTokenCount(player.getGame(), player);
            if (tokenCount > 0) {
                integers.capacityValue(2 * tokenCount);
            }
        }

        if (player.getGame().isMonumentsMode()
                && "pinktf_monument".equals(unit.getId())
                && player.getGame().getTileMap().values().stream()
                        .anyMatch(tile -> ButtonHelper.doesPlayerHaveUnitHere("pinktf_monument", player, tile))) {
            booleans.isGroundForce(true).isPlanetOnly(false).isSpaceOnly(false);
            if (player.hasUnit("tf-valefarprime")) {
                floats.cost(-1);
            }
        }

        if (player.hasAbility("iterative_morphogenesis")
                && player.hasMutation("cmutation_alpha")
                && isKryxosUnit(player, unit, "kryxos_mech2", UnitType.Mech)) {
            integers.moveValue(1);
            booleans.isShip(true).isGroundForce(true).isPlanetOnly(false).isSpaceOnly(false);
        }

        if (player.hasUnlockedBreakthrough("xytherisbt")
                && player.hasUpgradedUnit("pds2")
                && unit.getUnitType() == UnitType.Pds) {
            integers.combatDieCount(1)
                    .combatHitsOn(5)
                    .spaceCannonHitsOn(5, true)
                    .capacityUsed(1);
            booleans.isGroundForce(true)
                    .isShip(true)
                    .isPlanetOnly(false)
                    .isSpaceOnly(false)
                    .sustainDamage(true)
                    .canBeDirectHit(true);
        }

        if (player.getGame().isMonumentsMode()
                && "toldar_monumenthonor".equals(unit.getId())
                && MonumentsService.hasMonument(player.getGame(), player, "toldar_monumenthonor")) {
            if (player.getHonorCounter() >= 2) {
                integers.productionValue(2);
            }
            if (player.getHonorCounter() >= 5) {
                booleans.planetaryShield(true);
            }
            if (player.getHonorCounter() == 8) {
                integers.spaceCannonDieCount(3).spaceCannonHitsOn(4);
            }
        }

        if (player.hasAbility("destroyer_customrig") && "destroyer".equalsIgnoreCase(unit.getBaseType())) {
            integers.combatHitsOn(-1);
        }

        if (player.hasRelic("salvage_war_sun") && unit.getUnitType() == UnitType.Warsun) {
            floats.cost(-2);
            integers.moveValue(1);
        }
        if (player.hasRelic("salvage_flagship") && unit.getUnitType() == UnitType.Flagship) {
            integers.moveValue(1);
            if (unit.getSpaceCannonDieCount() < 1) {
                integers.spaceCannonDieCount(1, true).spaceCannonHitsOn(6, true);
            }
            if (unit.getBombardDieCount() < 1) {
                integers.bombardDieCount(1, true).bombardHitsOn(6, true);
            }
            if (unit.getAfbDieCount() < 1) {
                integers.afbDieCount(1, true).afbHitsOn(6, true);
            }
        }
        if (player.hasRelic("salvage_dreadnought") && unit.getUnitType() == UnitType.Dreadnought) {
            integers.capacityValue(1);
        }
        if (player.hasRelic("salvage_carrier") && unit.getUnitType() == UnitType.Carrier) {
            integers.combatHitsOn(-1);
        }
        if (player.hasRelic("salvage_cruiser") && unit.getUnitType() == UnitType.Cruiser) {
            floats.cost(-1);
        }
        if (player.hasRelic("salvage_destroyer") && unit.getUnitType() == UnitType.Destroyer) {
            integers.combatHitsOn(-1);
        }

        if (player.hasAbility("cruiser_customrig") && "cruiser".equalsIgnoreCase(unit.getBaseType())) {
            floats.cost(-1);
        }

        if (player.hasAbility("carrier_customrig") && "carrier".equalsIgnoreCase(unit.getBaseType())) {
            booleans.sustainDamage(true).canBeDirectHit(true);
        }

        if (player.hasAbility("dreadnought_customrig") && "dreadnought".equalsIgnoreCase(unit.getBaseType())) {
            integers.capacityValue(1);
        }

        if (ScrapyardAbilitiesHandler.isRigActive(player, "destroyer_customrig")
                && "destroyer".equalsIgnoreCase(unit.getBaseType())) {
            integers.capacityValue(0, true);
        }

        if (ScrapyardAbilitiesHandler.isRigActive(player, "cruiser_customrig")
                && "cruiser".equalsIgnoreCase(unit.getBaseType())) {
            booleans.isGroundForce(true).isSpaceOnly(false);
        }

        if (ScrapyardAbilitiesHandler.isRigActive(player, "dreadnought_customrig")
                && "dreadnought".equalsIgnoreCase(unit.getBaseType())) {
            integers.bombardDieCount(3);
            booleans.sustainDamage(false).disablesPlanetaryShield(true);
        }

        if (player.hasAbility("shielded_transports") && unit.getSustainDamage() && unit.isNonFighterShip()) {
            integers.capacityValue(1);
        }

        if (player.hasAbility("radiant_grafting_flight") && unit.getIsStructure()) {
            if (unit.getMoveValue() < 1) {
                integers.moveValue(1, true);
            }
            booleans.isShip(true).isPlanetOnly(false).isSpaceOnly(false);
            if (player.hasAbility("radiant_grafting_scales")) {
                booleans.canBeDirectHit(true);
            }
        }

        if (player.hasAbility("radiant_grafting_claws") && unit.getIsStructure()) {
            if (unit.getCombatDieCount() < 1) {
                integers.combatDieCount(1, true);
            }
            if (unit.getCombatHitsOn() == 0 || unit.getCombatHitsOn() > 6) {
                integers.combatHitsOn(6, true);
            }
            booleans.isGroundForce(true);
        }

        if (player.hasAbility("radiant_grafting_parturition")
                && (unit.getUnitType() == UnitType.Spacedock || unit.getUnitType() == UnitType.Pds)) {
            floats.cost(4, true);
        }

        if (player.hasAbility("radiant_grafting_scales") && unit.getIsStructure()) {
            booleans.sustainDamage(true);
        }

        if (player.hasAbility("radiant_grafting_phalanges") && unit.getUnitType() == UnitType.Mech) {
            if (unit.getProductionValue() < 1) {
                integers.productionValue(1, true);
            }
            if (unit.getSpaceCannonDieCount() < 1) {
                integers.spaceCannonDieCount(1, true);
            }
            if (unit.getSpaceCannonHitsOn() == 0 || unit.getSpaceCannonHitsOn() > 9) {
                integers.spaceCannonHitsOn(9, true);
            }
            booleans.isStructure(true);
        }

        if (player.hasUnlockedBreakthrough("atokerabt") && unit.getIsStructure()) {
            integers.combatHitsOn(7, true);
            integers.combatDieCount(1, true);
            booleans.isGroundForce(true).sustainDamage(true);
        }

        if (player.getPlanets().contains("muspelheim") && unit.getUnitType() == UnitType.Pds) {
            integers.productionValue(1);
        }

        if (player.ownsUnit("valhavn_flagship") && unit.getUnitType() == UnitType.Flagship) {
            integers.spaceCannonDieCount(2);
            integers.spaceCannonHitsOn(
                    Math.max(1, 10 - ButtonHelper.getNumberOfUnitsOnTheBoard(player.getGame(), player, "pds", false)));
        }

        if (player.hasAbility("iterative_morphogenesis")
                && player.hasMutation("cmutation_beta")
                && isKryxosUnit(player, unit, "kryxos_mech2", UnitType.Mech)) {
            integers.bombardDieCount(1).bombardHitsOn(6);
        }

        if (player.hasAbility("iterative_morphogenesis")
                && player.hasMutation("cmutation_delta")
                && isKryxosUnit(player, unit, "kryxos_mech2", UnitType.Mech)) {
            integers.spaceCannonDieCount(1).spaceCannonHitsOn(8);
        }

        if (player.hasAbility("iterative_morphogenesis")
                && player.hasMutation("gmutation_alpha")
                && isKryxosUnit(player, unit, "kryxos_flagship2", UnitType.Flagship)) {
            integers.moveValue(2).combatHitsOn(-2);
        }

        if (player.hasAbility("iterative_morphogenesis")
                && player.hasMutation("gmutation_beta")
                && isKryxosUnit(player, unit, "kryxos_flagship2", UnitType.Flagship)) {
            integers.capacityValue(6);
        }

        if (player.hasAbility("iterative_morphogenesis")
                && player.hasMutation("gmutation_delta")
                && isKryxosUnit(player, unit, "kryxos_flagship2", UnitType.Flagship)) {
            floats.cost(-2);
        }

        return UnitValueInjection.of(integers, floats, booleans);
    }

    public UnitModel injectValues(UnitModel unit, UnitValueInjection values) {
        Objects.requireNonNull(unit);
        Objects.requireNonNull(values);

        UnitModel injectedUnit = copyUnit(unit);
        applyIntegerValues(injectedUnit, values.integerValues());
        applyFloatValues(injectedUnit, values.floatValues());
        applyBooleanValues(injectedUnit, values.booleanValues());
        return injectedUnit;
    }

    /**
     * Applies a combat- or action-local value injection to a copied unit model.
     *
     * <p>The caller is responsible for storing and clearing the condition that makes this temporary injection apply.
     */
    public UnitModel injectTemporaryValues(UnitModel unit, UnitValueInjection values) {
        return injectValues(unit, values);
    }

    public UnitModel injectValues(UnitModel unit, IntegerValueInjection values) {
        Objects.requireNonNull(unit);
        Objects.requireNonNull(values);

        UnitModel injectedUnit = copyUnit(unit);
        applyIntegerValues(injectedUnit, values);
        return injectedUnit;
    }

    public UnitModel injectValues(UnitModel unit, FloatValueInjection values) {
        Objects.requireNonNull(unit);
        Objects.requireNonNull(values);

        UnitModel injectedUnit = copyUnit(unit);
        applyFloatValues(injectedUnit, values);
        return injectedUnit;
    }

    public UnitModel injectValues(UnitModel unit, BooleanValueInjection values) {
        Objects.requireNonNull(unit);
        Objects.requireNonNull(values);

        UnitModel injectedUnit = copyUnit(unit);
        applyBooleanValues(injectedUnit, values);
        return injectedUnit;
    }

    private void applyIntegerValues(UnitModel unit, IntegerValueInjection values) {
        if (values.moveValue != null)
            unit.setMoveValue(
                    inject(unit.getMoveValue(), values.moveValue, values.overrides.contains(Value.MOVE_VALUE)));
        if (values.productionValue != null)
            unit.setProductionValue(inject(
                    unit.getProductionValue(),
                    values.productionValue,
                    values.overrides.contains(Value.PRODUCTION_VALUE)));
        if (values.capacityValue != null)
            unit.setCapacityValue(inject(
                    unit.getCapacityValue(), values.capacityValue, values.overrides.contains(Value.CAPACITY_VALUE)));
        if (values.fleetSupplyBonus != null)
            unit.setFleetSupplyBonus(inject(
                    unit.getFleetSupplyBonus(),
                    values.fleetSupplyBonus,
                    values.overrides.contains(Value.FLEET_SUPPLY_BONUS)));
        if (values.capacityUsed != null)
            unit.setCapacityUsed(inject(
                    unit.getCapacityUsed(), values.capacityUsed, values.overrides.contains(Value.CAPACITY_USED)));
        if (values.combatHitsOn != null)
            unit.setCombatHitsOn(inject(
                    unit.getCombatHitsOn(), values.combatHitsOn, values.overrides.contains(Value.COMBAT_HITS_ON)));
        if (values.combatDieCount != null)
            unit.setCombatDieCount(inject(
                    unit.getCombatDieCount(),
                    values.combatDieCount,
                    values.overrides.contains(Value.COMBAT_DIE_COUNT)));
        if (values.afbHitsOn != null)
            unit.setAfbHitsOn(
                    inject(unit.getAfbHitsOn(), values.afbHitsOn, values.overrides.contains(Value.AFB_HITS_ON)));
        if (values.afbDieCount != null)
            unit.setAfbDieCount(
                    inject(unit.getAfbDieCount(), values.afbDieCount, values.overrides.contains(Value.AFB_DIE_COUNT)));
        if (values.bombardHitsOn != null)
            unit.setBombardHitsOn(inject(
                    unit.getBombardHitsOn(), values.bombardHitsOn, values.overrides.contains(Value.BOMBARD_HITS_ON)));
        if (values.bombardDieCount != null)
            unit.setBombardDieCount(inject(
                    unit.getBombardDieCount(),
                    values.bombardDieCount,
                    values.overrides.contains(Value.BOMBARD_DIE_COUNT)));
        if (values.spaceCannonHitsOn != null)
            unit.setSpaceCannonHitsOn(inject(
                    unit.getSpaceCannonHitsOn(),
                    values.spaceCannonHitsOn,
                    values.overrides.contains(Value.SPACE_CANNON_HITS_ON)));
        if (values.spaceCannonDieCount != null)
            unit.setSpaceCannonDieCount(inject(
                    unit.getSpaceCannonDieCount(),
                    values.spaceCannonDieCount,
                    values.overrides.contains(Value.SPACE_CANNON_DIE_COUNT)));
    }

    private void applyFloatValues(UnitModel unit, FloatValueInjection values) {
        if (values.cost != null)
            unit.setCost(inject(unit.getCost(), values.cost, values.overrides.contains(Value.COST)));
    }

    private void applyBooleanValues(UnitModel unit, BooleanValueInjection values) {
        if (values.isUpgrade != null) unit.setIsUpgrade(values.isUpgrade);
        if (values.deepSpaceCannon != null) unit.setDeepSpaceCannon(values.deepSpaceCannon);
        if (values.planetaryShield != null) unit.setPlanetaryShield(values.planetaryShield);
        if (values.sustainDamage != null) unit.setSustainDamage(values.sustainDamage);
        if (values.disablesPlanetaryShield != null) unit.setDisablesPlanetaryShield(values.disablesPlanetaryShield);
        if (values.canBeDirectHit != null) unit.setCanBeDirectHit(values.canBeDirectHit);
        if (values.isStructure != null) unit.setIsStructure(values.isStructure);
        if (values.isMonument != null) unit.setIsMonument(values.isMonument);
        if (values.isGroundForce != null) unit.setIsGroundForce(values.isGroundForce);
        if (values.isShip != null) unit.setIsShip(values.isShip);
        if (values.isSpaceOnly != null) unit.setIsSpaceOnly(values.isSpaceOnly);
        if (values.isPlanetOnly != null) unit.setIsPlanetOnly(values.isPlanetOnly);
    }

    private UnitModel copyUnit(UnitModel unit) {
        UnitModel copy = new UnitModel();
        for (Field field : UnitModel.class.getDeclaredFields()) {
            try {
                field.setAccessible(true);
                Object value = field.get(unit);
                if (value instanceof List<?> list) {
                    value = new ArrayList<>(list);
                }
                field.set(copy, value);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Could not copy unit value " + field.getName(), e);
            }
        }
        return copy;
    }

    private int inject(int currentValue, int injectedValue, boolean override) {
        return override ? injectedValue : currentValue + injectedValue;
    }

    private float inject(float currentValue, float injectedValue, boolean override) {
        return override ? injectedValue : currentValue + injectedValue;
    }

    private enum Value {
        MOVE_VALUE,
        PRODUCTION_VALUE,
        CAPACITY_VALUE,
        FLEET_SUPPLY_BONUS,
        CAPACITY_USED,
        COMBAT_HITS_ON,
        COMBAT_DIE_COUNT,
        AFB_HITS_ON,
        AFB_DIE_COUNT,
        BOMBARD_HITS_ON,
        BOMBARD_DIE_COUNT,
        SPACE_CANNON_HITS_ON,
        SPACE_CANNON_DIE_COUNT,
        COST
    }

    public record UnitValueInjection(
            IntegerValueInjection integerValues, FloatValueInjection floatValues, BooleanValueInjection booleanValues) {

        public UnitValueInjection {
            integerValues = integerValues == null ? IntegerValueInjection.empty() : integerValues;
            floatValues = floatValues == null ? FloatValueInjection.empty() : floatValues;
            booleanValues = booleanValues == null ? BooleanValueInjection.empty() : booleanValues;
        }

        public static UnitValueInjection empty() {
            return new UnitValueInjection(null, null, null);
        }

        public static UnitValueInjection of(IntegerValueInjection integerValues) {
            return new UnitValueInjection(integerValues, null, null);
        }

        public static UnitValueInjection of(FloatValueInjection floatValues) {
            return new UnitValueInjection(null, floatValues, null);
        }

        public static UnitValueInjection of(BooleanValueInjection booleanValues) {
            return new UnitValueInjection(null, null, booleanValues);
        }

        public static UnitValueInjection of(
                IntegerValueInjection integerValues,
                FloatValueInjection floatValues,
                BooleanValueInjection booleanValues) {
            return new UnitValueInjection(integerValues, floatValues, booleanValues);
        }

        private boolean isEmpty() {
            return integerValues.isEmpty() && floatValues.isEmpty() && booleanValues.isEmpty();
        }
    }

    public static final class IntegerValueInjection {
        private final Set<Value> overrides = EnumSet.noneOf(Value.class);
        private Integer moveValue;
        private Integer productionValue;
        private Integer capacityValue;
        private Integer fleetSupplyBonus;
        private Integer capacityUsed;
        private Integer combatHitsOn;
        private Integer combatDieCount;
        private Integer afbHitsOn;
        private Integer afbDieCount;
        private Integer bombardHitsOn;
        private Integer bombardDieCount;
        private Integer spaceCannonHitsOn;
        private Integer spaceCannonDieCount;

        private IntegerValueInjection() {}

        public static IntegerValueInjection create() {
            return new IntegerValueInjection();
        }

        private static IntegerValueInjection empty() {
            return new IntegerValueInjection();
        }

        public IntegerValueInjection moveValue(int moveValue) {
            this.moveValue = moveValue;
            return this;
        }

        public IntegerValueInjection moveValue(int moveValue, boolean override) {
            return moveValue(moveValue).override(Value.MOVE_VALUE, override);
        }

        public IntegerValueInjection productionValue(int productionValue) {
            this.productionValue = productionValue;
            return this;
        }

        public IntegerValueInjection productionValue(int productionValue, boolean override) {
            return productionValue(productionValue).override(Value.PRODUCTION_VALUE, override);
        }

        public IntegerValueInjection capacityValue(int capacityValue) {
            this.capacityValue = capacityValue;
            return this;
        }

        public IntegerValueInjection capacityValue(int capacityValue, boolean override) {
            return capacityValue(capacityValue).override(Value.CAPACITY_VALUE, override);
        }

        public IntegerValueInjection fleetSupplyBonus(int fleetSupplyBonus) {
            this.fleetSupplyBonus = fleetSupplyBonus;
            return this;
        }

        public IntegerValueInjection fleetSupplyBonus(int fleetSupplyBonus, boolean override) {
            return fleetSupplyBonus(fleetSupplyBonus).override(Value.FLEET_SUPPLY_BONUS, override);
        }

        public IntegerValueInjection capacityUsed(int capacityUsed) {
            this.capacityUsed = capacityUsed;
            return this;
        }

        public IntegerValueInjection capacityUsed(int capacityUsed, boolean override) {
            return capacityUsed(capacityUsed).override(Value.CAPACITY_USED, override);
        }

        public IntegerValueInjection combatHitsOn(int combatHitsOn) {
            this.combatHitsOn = combatHitsOn;
            return this;
        }

        public IntegerValueInjection combatHitsOn(int combatHitsOn, boolean override) {
            return combatHitsOn(combatHitsOn).override(Value.COMBAT_HITS_ON, override);
        }

        public IntegerValueInjection combatDieCount(int combatDieCount) {
            this.combatDieCount = combatDieCount;
            return this;
        }

        public IntegerValueInjection combatDieCount(int combatDieCount, boolean override) {
            return combatDieCount(combatDieCount).override(Value.COMBAT_DIE_COUNT, override);
        }

        public IntegerValueInjection afbHitsOn(int afbHitsOn) {
            this.afbHitsOn = afbHitsOn;
            return this;
        }

        public IntegerValueInjection afbHitsOn(int afbHitsOn, boolean override) {
            return afbHitsOn(afbHitsOn).override(Value.AFB_HITS_ON, override);
        }

        public IntegerValueInjection afbDieCount(int afbDieCount) {
            this.afbDieCount = afbDieCount;
            return this;
        }

        public IntegerValueInjection afbDieCount(int afbDieCount, boolean override) {
            return afbDieCount(afbDieCount).override(Value.AFB_DIE_COUNT, override);
        }

        public IntegerValueInjection bombardHitsOn(int bombardHitsOn) {
            this.bombardHitsOn = bombardHitsOn;
            return this;
        }

        public IntegerValueInjection bombardHitsOn(int bombardHitsOn, boolean override) {
            return bombardHitsOn(bombardHitsOn).override(Value.BOMBARD_HITS_ON, override);
        }

        public IntegerValueInjection bombardDieCount(int bombardDieCount) {
            this.bombardDieCount = bombardDieCount;
            return this;
        }

        public IntegerValueInjection bombardDieCount(int bombardDieCount, boolean override) {
            return bombardDieCount(bombardDieCount).override(Value.BOMBARD_DIE_COUNT, override);
        }

        public IntegerValueInjection spaceCannonHitsOn(int spaceCannonHitsOn) {
            this.spaceCannonHitsOn = spaceCannonHitsOn;
            return this;
        }

        public IntegerValueInjection spaceCannonHitsOn(int spaceCannonHitsOn, boolean override) {
            return spaceCannonHitsOn(spaceCannonHitsOn).override(Value.SPACE_CANNON_HITS_ON, override);
        }

        public IntegerValueInjection spaceCannonDieCount(int spaceCannonDieCount) {
            this.spaceCannonDieCount = spaceCannonDieCount;
            return this;
        }

        public IntegerValueInjection spaceCannonDieCount(int spaceCannonDieCount, boolean override) {
            return spaceCannonDieCount(spaceCannonDieCount).override(Value.SPACE_CANNON_DIE_COUNT, override);
        }

        private IntegerValueInjection override(Value value, boolean override) {
            if (override) {
                overrides.add(value);
            } else {
                overrides.remove(value);
            }
            return this;
        }

        private boolean isEmpty() {
            return moveValue == null
                    && productionValue == null
                    && capacityValue == null
                    && fleetSupplyBonus == null
                    && capacityUsed == null
                    && combatHitsOn == null
                    && combatDieCount == null
                    && afbHitsOn == null
                    && afbDieCount == null
                    && bombardHitsOn == null
                    && bombardDieCount == null
                    && spaceCannonHitsOn == null
                    && spaceCannonDieCount == null;
        }
    }

    public static final class FloatValueInjection {
        private final Set<Value> overrides = EnumSet.noneOf(Value.class);
        private Float cost;

        private FloatValueInjection() {}

        public static FloatValueInjection create() {
            return new FloatValueInjection();
        }

        private static FloatValueInjection empty() {
            return new FloatValueInjection();
        }

        public FloatValueInjection cost(float cost) {
            this.cost = cost;
            return this;
        }

        public FloatValueInjection cost(float cost, boolean override) {
            this.cost = cost;
            if (override) {
                overrides.add(Value.COST);
            } else {
                overrides.remove(Value.COST);
            }
            return this;
        }

        private boolean isEmpty() {
            return cost == null;
        }
    }

    public static final class BooleanValueInjection {
        private Boolean isUpgrade;
        private Boolean deepSpaceCannon;
        private Boolean planetaryShield;
        private Boolean sustainDamage;
        private Boolean disablesPlanetaryShield;
        private Boolean canBeDirectHit;
        private Boolean isStructure;
        private Boolean isMonument;
        private Boolean isGroundForce;
        private Boolean isShip;
        private Boolean isSpaceOnly;
        private Boolean isPlanetOnly;

        private BooleanValueInjection() {}

        public static BooleanValueInjection create() {
            return new BooleanValueInjection();
        }

        private static BooleanValueInjection empty() {
            return new BooleanValueInjection();
        }

        public BooleanValueInjection isUpgrade(boolean isUpgrade) {
            this.isUpgrade = isUpgrade;
            return this;
        }

        public BooleanValueInjection deepSpaceCannon(boolean deepSpaceCannon) {
            this.deepSpaceCannon = deepSpaceCannon;
            return this;
        }

        public BooleanValueInjection planetaryShield(boolean planetaryShield) {
            this.planetaryShield = planetaryShield;
            return this;
        }

        public BooleanValueInjection sustainDamage(boolean sustainDamage) {
            this.sustainDamage = sustainDamage;
            return this;
        }

        public BooleanValueInjection disablesPlanetaryShield(boolean disablesPlanetaryShield) {
            this.disablesPlanetaryShield = disablesPlanetaryShield;
            return this;
        }

        public BooleanValueInjection canBeDirectHit(boolean canBeDirectHit) {
            this.canBeDirectHit = canBeDirectHit;
            return this;
        }

        public BooleanValueInjection isStructure(boolean isStructure) {
            this.isStructure = isStructure;
            return this;
        }

        public BooleanValueInjection isMonument(boolean isMonument) {
            this.isMonument = isMonument;
            return this;
        }

        public BooleanValueInjection isGroundForce(boolean isGroundForce) {
            this.isGroundForce = isGroundForce;
            return this;
        }

        public BooleanValueInjection isShip(boolean isShip) {
            this.isShip = isShip;
            return this;
        }

        public BooleanValueInjection isSpaceOnly(boolean isSpaceOnly) {
            this.isSpaceOnly = isSpaceOnly;
            return this;
        }

        public BooleanValueInjection isPlanetOnly(boolean isPlanetOnly) {
            this.isPlanetOnly = isPlanetOnly;
            return this;
        }

        private boolean isEmpty() {
            return isUpgrade == null
                    && deepSpaceCannon == null
                    && planetaryShield == null
                    && sustainDamage == null
                    && disablesPlanetaryShield == null
                    && canBeDirectHit == null
                    && isStructure == null
                    && isMonument == null
                    && isGroundForce == null
                    && isShip == null
                    && isSpaceOnly == null
                    && isPlanetOnly == null;
        }
    }
}
