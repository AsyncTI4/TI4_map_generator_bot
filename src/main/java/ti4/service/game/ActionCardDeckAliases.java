package ti4.service.game;

import lombok.experimental.UtilityClass;

@UtilityClass
public class ActionCardDeckAliases {

    public static String standard(boolean pok, boolean thundersEdge) {
        if (thundersEdge) return pok ? "action_cards_te" : "action_cards_basete";
        return pok ? "action_cards_pok" : "action_cards_basegame";
    }

    public static String actionDeck2(boolean pok, boolean thundersEdge) {
        return "action_deck_2" + (pok ? "_pok" : "") + (thundersEdge ? "_te" : "");
    }
}
