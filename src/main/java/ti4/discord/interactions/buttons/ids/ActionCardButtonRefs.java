package ti4.discord.interactions.buttons.ids;

import org.apache.commons.lang3.StringUtils;
import ti4.model.ActionCardModel;
import ti4.model.Mapper;

public final class ActionCardButtonRefs {

    private ActionCardButtonRefs() {}

    public static boolean isCardId(String reference) {
        return StringUtils.isNotBlank(reference) && Mapper.isValidActionCard(reference);
    }

    public static String cardName(String reference) {
        if (!isCardId(reference)) {
            return reference;
        }
        return Mapper.getActionCard(reference).getName();
    }

    public static boolean namesSameCardAs(String reference, String actionCardId) {
        if (reference == null || actionCardId == null) {
            return false;
        }
        ActionCardModel actionCard = Mapper.findActionCard(actionCardId);
        return actionCard != null && cardName(reference).equalsIgnoreCase(actionCard.getName());
    }
}
