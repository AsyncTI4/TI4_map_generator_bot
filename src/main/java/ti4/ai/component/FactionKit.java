package ti4.ai.component;

import java.util.List;

public interface FactionKit {

    default List<ButtonChoice> choices() {
        return List.of();
    }

    default List<ComponentAbility> abilities() {
        return List.of();
    }
}
