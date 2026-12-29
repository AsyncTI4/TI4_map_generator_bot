package ti4.draft.items;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.game.Game;
import ti4.helpers.PatternHelper;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.model.DraftErrataModel;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.UnitEmojis;

public class FlagshipDraftItem extends DraftItem {

    public FlagshipDraftItem(String itemId) {
        super(DraftCategory.FLAGSHIP, itemId);
    }

    @JsonIgnore
    @Override
    public String getTitle(Game game) {
        return getUnit().getNameRepresentation(null, Lang.of(game));
    }

    @JsonIgnore
    private UnitModel getUnit() {
        return Mapper.getUnit(getItemId());
    }

    @JsonIgnore
    @Override
    public String getLongDescriptionImpl(Game game) {
        return getLongDescriptionImpl();
    }

    @JsonIgnore
    @Override
    public String getShortDescription() {
        UnitModel unit = getUnit();
        if (unit == null) {
            return getAlias();
        }
        return unit.getName();
    }

    @JsonIgnore
    @Override
    public String getLongDescriptionImpl() {
        UnitModel unit = getUnit();
        if (unit == null) {
            return getItemId();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Cost: ");
        float cost = unit.getCost();
        sb.append(cost == (int) cost ? "" + (int) cost : "" + cost); // type shenanigans
        sb.append(" Combat: ");
        sb.append(unit.getCombatHitsOn());
        if (unit.getCombatDieCount() > 1) {
            sb.append("x").append(unit.getCombatDieCount());
        }
        sb.append(" Move: ");
        sb.append(unit.getMoveValue());
        sb.append(" Capacity: ");
        sb.append(unit.getCapacityValue());
        sb.append(' ');
        if (unit.getSustainDamage()) {
            sb.append("SUSTAIN DAMAGE ");
        }
        if (unit.getAfbDieCount() > 0) {
            sb.append("ANTI-FIGHTER BARRAGE ")
                    .append(unit.getAfbHitsOn())
                    .append("x")
                    .append(unit.getAfbDieCount())
                    .append(' ');
        }
        if (unit.getAbility().isPresent()) sb.append(unit.getAbility().get());
        return sb.toString();
    }

    @JsonIgnore
    @Override
    public TI4Emoji getItemEmoji() {
        return UnitEmojis.flagship;
    }

    public static List<DraftItem> buildAllDraftableItems(List<FactionModel> factions) {
        List<DraftItem> allItems = buildAllItems(factions);
        DraftErrataModel.filterUndraftablesAndShuffle(allItems, DraftCategory.FLAGSHIP);
        return allItems;
    }

    public static List<DraftItem> buildAllItems(List<FactionModel> factions) {
        List<DraftItem> allItems = new ArrayList<>();
        Map<String, UnitModel> allUnits = Mapper.getUnits();
        for (FactionModel faction : factions) {
            var units = faction.getUnits();
            units.removeIf(
                    (String unit) -> !"flagship".equals(allUnits.get(unit).getBaseType()));
            allItems.add(generate(DraftCategory.FLAGSHIP, units.getFirst()));
        }
        return allItems;
    }

    public static List<DraftItem> buildAllDraftableItems(List<FactionModel> factions, Game game) {
        List<DraftItem> allItems = buildAllItems(factions, game);
        DraftErrataModel.filterUndraftablesAndShuffle(allItems, DraftCategory.FLAGSHIP);
        return allItems;
    }

    private static List<DraftItem> buildAllItems(List<FactionModel> factions, Game game) {
        List<DraftItem> allItems = new ArrayList<>();
        Map<String, UnitModel> allUnits = Mapper.getUnits();
        String[] results = PatternHelper.FIN_SEPERATOR_PATTERN.split(game.getStoredValue("bannedFSs"));
        for (FactionModel faction : factions) {
            if (Arrays.asList(results).contains(faction.getAlias())) {
                continue;
            }
            var units = faction.getUnits();
            units.removeIf(
                    (String unit) -> !"flagship".equals(allUnits.get(unit).getBaseType()));
            allItems.add(generate(DraftCategory.FLAGSHIP, units.getFirst()));
        }
        return allItems;
    }

    @JsonIgnore
    @Override
    public String getNotes(SupportedLanguage language) {
        return getUnit().localizedNotes(language);
    }
}
