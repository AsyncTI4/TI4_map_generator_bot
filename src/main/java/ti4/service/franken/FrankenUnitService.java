package ti4.service.franken;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kryxos.KryxosMutationHandler;
import ti4.draft.DraftCategory;
import ti4.game.Player;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.VeiledHeartService;

@UtilityClass
public class FrankenUnitService {

    public static final String COMBINE_DUPLICATE_UNIT_TYPES = "frankenCombineDuplicateUnitTypes";

    public static boolean isDuplicateUnitCombiningEnabled(Player player) {
        return player != null
                && player.getGame() != null
                && "true".equals(player.getGame().getStoredValue(COMBINE_DUPLICATE_UNIT_TYPES))
                && !player.getGame().isTwilightsFallMode()
                && player.getGame().isFrankenGame();
    }

    public static boolean researchMatchingUnitUpgrades(Player player, String techID) {
        if (!isDuplicateUnitCombiningEnabled(player)) {
            return false;
        }
        UnitModel researchedUnit = Mapper.getUnitModelByTechUpgrade(techID);
        if (researchedUnit == null) {
            return false;
        }
        List<UnitModel> matchingUnits = player.getUnitsOwned().stream()
                .map(Mapper::getUnit)
                .filter(java.util.Objects::nonNull)
                .filter(unit -> researchedUnit.getAsyncId().equalsIgnoreCase(unit.getAsyncId()))
                .toList();
        if (matchingUnits.size() < 2) {
            return false;
        }
        List<UnitModel> matchingUpgrades = Stream.concat(
                        Stream.of(researchedUnit),
                        matchingUnits.stream()
                                .map(UnitModel::getUpgradesToUnitId)
                                .flatMap(java.util.Optional::stream)
                                .map(Mapper::getUnit))
                .filter(java.util.Objects::nonNull)
                .filter(unit -> researchedUnit.getAsyncId().equalsIgnoreCase(unit.getAsyncId()))
                .distinct()
                .toList();
        matchingUpgrades.forEach(unit -> {
            unit.getRequiredTechId().ifPresent(requiredTech -> {
                if (player.getTechs().add(requiredTech)) {
                    KryxosMutationHandler.offerMutation(player, requiredTech);
                }
            });
            unit.getUpgradesFromUnitId().ifPresent(player::removeOwnedUnitByID);
            player.addOwnedUnitByID(unit.getId());
        });
        return true;
    }

    private static void removeDuplicates(Player player, UnitModel addedUnit) {
        boolean keepUpgrades = false;
        if (player.getGame().isTwilightsFallMode()
                && List.of(Units.UnitType.Flagship, Units.UnitType.Mech).contains(addedUnit.getUnitType())) {
            if (addedUnit.getIsUpgrade()) {
                // Adding a TF flagship/mech upgrade never removes existing units
                return;
            }
            // Because the added flagship/mech is not an upgrade, it must belong to a Mahact King.
            // These are normally only added during the draft, which means the franken faction's
            // base factionless flagship/mech may still exist and must be removed.
            // However, it's possible a flagship/mech upgrade has already been drafted.
            // The Mahact King's units should not override that upgrade, so upgrades are kept.
            keepUpgrades = true;
        }
        Stream<UnitModel> unitsToRemove = player.getUnitsByAsyncID(addedUnit.getAsyncId()).stream();
        if (keepUpgrades) {
            unitsToRemove = unitsToRemove.filter(Predicate.not(UnitModel::getIsUpgrade));
        }
        unitsToRemove.map(UnitModel::getAlias).forEach(player::removeOwnedUnitByID);
    }

    public static void addUnits(
            GenericInteractionCreateEvent event, Player player, List<String> unitIDs, boolean dupes) {
        SupportedLanguage language = Lang.of(player);
        StringBuilder sb = new StringBuilder(
                        Msg.of("setup.frankenUnit.added").withPlayer(player).build(player))
                .append('\n');
        for (String unitID : unitIDs) {
            if (VeiledHeartService.canBeVeiled(player.getGame(), unitID)) {
                VeiledHeartService.addVeiledCard(player, unitID);
                sb.append("> ")
                        .append(Msg.of("setup.frankenUnit.veiled").build(language))
                        .append('\n');
                continue;
            }
            if (player.ownsUnit(unitID)) {
                sb.append("> ")
                        .append(Msg.of("setup.frankenUnit.alreadyOwned")
                                .with("id", unitID)
                                .build(player));
            } else {
                UnitModel unitModel = Mapper.getUnit(unitID);
                if (!dupes && !isDuplicateUnitCombiningEnabled(player)) {
                    removeDuplicates(player, unitModel);
                }
                String unitText = unitID;
                DraftCategory category = FrankenAlternateTextService.getUnitCategory(unitID);
                if (category != null) {
                    unitText = FrankenAlternateTextService.getRepresentationWithAlternateText(
                            player.getGame(),
                            category,
                            unitID,
                            unitModel.getNameRepresentation(null, language),
                            unitModel.getUnitRepresentation(language));
                }
                sb.append("> ").append(unitText);
                player.addOwnedUnitByID(unitID);
                if (player.getGame().isMonumentsMode() && unitModel.getUnitType() == UnitType.Monument) {
                    player.setUnitCap("monument", 1);
                }
            }
            if ("naaz_mech".equalsIgnoreCase(unitID)) {
                player.addOwnedUnitByID("naaz_mech_space");
                sb.append("> naaz_mech_space");
            }
            sb.append('\n');
        }
        MessageHelper.sendEphemeralMessageToEventChannel(event, sb.toString());
    }

    public static void removeUnits(GenericInteractionCreateEvent event, Player player, List<String> unitIDs) {
        StringBuilder sb = new StringBuilder(
                        Msg.of("setup.frankenUnit.removed").withPlayer(player).build(player))
                .append('\n');
        for (String unitID : unitIDs) {
            if (player.getGame().isVeiledHeartMode() && VeiledHeartService.hasVeiledCard(player, unitID)) {
                VeiledHeartService.removeVeiledCard(player, unitID);
                sb.append("> ")
                        .append(Msg.of("setup.frankenUnit.veiledRemoved")
                                .with("id", unitID)
                                .build(player))
                        .append('\n');
            } else {
                if (!player.ownsUnit(unitID)) {
                    sb.append("> ")
                            .append(Msg.of("setup.frankenUnit.missing")
                                    .with("id", unitID)
                                    .build(player));
                } else {
                    sb.append("> ").append(unitID);
                }
                sb.append('\n');
                player.removeOwnedUnitByID(unitID);
                UnitModel u = Mapper.getUnit(unitID);
                if (u.getUnitType() != UnitType.Flagship
                        && u.getUnitType() != UnitType.Mech
                        && (!isDuplicateUnitCombiningEnabled(player)
                                || player.getUnitsByAsyncID(u.getAsyncId()).isEmpty())) {
                    String replacementUnit = u.getBaseType();
                    player.addOwnedUnitByID(replacementUnit);
                }

                if ("naaz_mech".equalsIgnoreCase(unitID)) {
                    player.removeOwnedUnitByID("naaz_mech_space");
                }
            }
        }
        MessageHelper.sendEphemeralMessageToEventChannel(event, sb.toString());
    }

    public static void removeMonuments(GenericInteractionCreateEvent event, Player player, List<String> monumentIDs) {
        StringBuilder sb = new StringBuilder(player.getRepresentation()).append(" removed monuments:\n");
        for (String monumentID : monumentIDs) {
            if (!player.ownsUnit(monumentID)) {
                sb.append("> ").append(monumentID).append(" (player did not have this monument)");
            } else {
                sb.append("> ").append(monumentID);
                player.removeOwnedUnitByID(monumentID);
            }
            sb.append('\n');
        }
        MessageHelper.sendEphemeralMessageToEventChannel(event, sb.toString());
    }
}
