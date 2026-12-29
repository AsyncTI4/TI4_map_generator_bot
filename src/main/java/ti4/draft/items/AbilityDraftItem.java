package ti4.draft.items;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.game.Game;
import ti4.helpers.PatternHelper;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.model.AbilityModel;
import ti4.model.DraftErrataModel;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.emoji.TI4Emoji;

public class AbilityDraftItem extends DraftItem {

    public AbilityDraftItem(String itemId) {
        super(DraftCategory.ABILITY, itemId);
    }

    @JsonIgnore
    @Override
    public String getTitle(Game game) {
        AbilityModel ability = getAbilityModel();
        return ability.getNameRepresentation(Lang.of(game));
    }

    @JsonIgnore
    @Override
    public String getShortDescription() {
        return getAbilityModel().getName();
    }

    @JsonIgnore
    @Override
    public String getLongDescriptionImpl(Game game) {
        return getLongDescriptionImpl();
    }

    @JsonIgnore
    @Override
    protected String getLongDescriptionImpl() {
        AbilityModel abilityModel = getAbilityModel();
        StringBuilder sb = new StringBuilder();
        if (abilityModel.getPermanentEffect().isPresent()) {
            sb.append(abilityModel.getPermanentEffect().get()).append('\n');
        }
        if (abilityModel.getWindow().isPresent()
                && abilityModel.getWindowEffect().isPresent()) {
            sb.append("*")
                    .append(abilityModel.getWindow().get())
                    .append(":* ")
                    .append(abilityModel.getWindowEffect().get());
        }
        return sb.toString();
    }

    @JsonIgnore
    @Override
    public TI4Emoji getItemEmoji() {
        return getAbilityModel().getFactionEmoji();
    }

    @JsonIgnore
    private AbilityModel getAbilityModel() {
        return Mapper.getAbility(getItemId());
    }

    public static List<DraftItem> buildAllDraftableItems(List<FactionModel> factions, Game game) {
        List<DraftItem> allItems = buildAllItems(factions, game);
        DraftErrataModel.filterUndraftablesAndShuffle(allItems, DraftCategory.ABILITY, game.isTwilightsFallMode());
        return allItems;
    }

    public static List<DraftItem> buildAllDraftableItems(List<FactionModel> factions) {
        List<DraftItem> allItems = buildAllItems(factions);
        DraftErrataModel.filterUndraftablesAndShuffle(allItems, DraftCategory.ABILITY);
        return allItems;
    }

    private static List<DraftItem> buildAllItems(List<FactionModel> factions, Game game) {
        List<DraftItem> allItems = new ArrayList<>();
        for (FactionModel faction : factions) {
            String[] results = PatternHelper.FIN_SEPERATOR_PATTERN.split(game.getStoredValue("bannedAbilities"));
            for (String ability : faction.getAbilities()) {
                if (Arrays.asList(results).contains(ability)) {
                    continue;
                }
                allItems.add(generate(DraftCategory.ABILITY, ability));
            }
        }
        return allItems;
    }

    public static List<DraftItem> buildAllItems(List<FactionModel> factions) {
        List<DraftItem> allItems = new ArrayList<>();
        for (FactionModel faction : factions) {
            for (String ability : faction.getAbilities()) {
                allItems.add(generate(DraftCategory.ABILITY, ability));
            }
        }
        return allItems;
    }

    @JsonIgnore
    @Override
    public String getNotes(SupportedLanguage language) {
        return getAbilityModel().localizedNotes(language);
    }
}
