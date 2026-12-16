package ti4.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import ti4.draft.DraftItem;

class DraftErrataModelTest extends ModelTest<DraftErrataModel> {

    @Override
    public void loadData() {
        type = "DraftErrataModel";
        models = Mapper.getFrankenErrata();
    }

    @Test
    void testDraftErrata() {
        Set<String> draftItems =
                DraftItem.generateAllCards().stream().map(DraftItem::getAlias).collect(Collectors.toSet());
        for (DraftErrataModel model : getModelList()) {
            assertTrue(model.isValid(), model.getAlias() + ": object is invalid");
            assertTrue(validateAlias(model, draftItems), model.getAlias() + ": invalid Alias: ");
            assertTrue(
                    validateAdditionalComponents(model, draftItems),
                    model.getAlias() + ": invalid Additional Components");
            assertTrue(
                    validateOptionalComponents(model, draftItems), model.getAlias() + ": invalid Optional Components");
        }
    }

    private static boolean validateAlias(DraftErrataModel model, Set<String> draftItems) {
        if (draftItems.contains(model.getAlias())) {
            return true;
        }
        System.out.println("FrankenErrata **" + model.getAlias() + "** failed validation due to invalid Alias: `"
                + model.getAlias() + "`");
        return false;
    }

    private static boolean validateAdditionalComponents(DraftErrataModel model, Set<String> draftItems) {
        if (model.getAdditionalComponents() == null) {
            return true;
        }
        List<String> additionalComponents = model.getAdditionalComponents().stream()
                .map(DraftErrataModel::getAlias)
                .toList();

        List<String> expectAddlComps = List.of("COMMANDER:ghostcommander");
        if (expectAddlComps.contains(model.getAlias()) && additionalComponents.isEmpty()) return false;
        if (draftItems.containsAll(additionalComponents)) {
            return true;
        }

        System.out.println("FrankenErrata **" + model.getAlias()
                + "** failed validation due to at least one invalid AdditionalComponent: `" + additionalComponents
                + "`");
        return false;
    }

    private static boolean validateOptionalComponents(DraftErrataModel model, Set<String> draftItems) {
        if (model.getOptionalSwaps() == null) {
            return true;
        }
        List<String> optionalComponents = model.getOptionalSwaps().stream()
                .map(DraftErrataModel::getAlias)
                .toList();

        List<String> expectOptSwaps = List.of("ABILITY:pillage");
        if (expectOptSwaps.contains(model.getAlias()) && optionalComponents.isEmpty()) return false;
        if (draftItems.containsAll(optionalComponents)) {
            return true;
        }

        System.out.println("FrankenErrata **" + model.getAlias()
                + "** failed validation due to at least one invalid OptionalComponent: `" + optionalComponents + "`");
        return false;
    }
}
