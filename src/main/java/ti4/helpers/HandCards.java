package ti4.helpers;

import java.util.Map;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;

@UtilityClass
public class HandCards {

    @Nullable
    public static String findCardId(Map<String, Integer> cards, int cardNumber) {
        for (Map.Entry<String, Integer> card : cards.entrySet()) {
            if (card.getValue() == cardNumber) {
                return card.getKey();
            }
        }
        return null;
    }
}
