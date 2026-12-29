package ti4.service.unit;

import lombok.experimental.UtilityClass;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;

@UtilityClass
public class UnitMessages {

    public Msg name(UnitType type) {
        return Msg.of("common.unitType.name").with("unit", type.plainName()).with("name", type.humanReadableName());
    }

    public Msg state(UnitState state) {
        return state == UnitState.none
                ? Msg.EMPTY
                : Msg.of("common.unitState.name").with("state", state.name());
    }

    public Msg withState(UnitState state, UnitType type) {
        return state == UnitState.none
                ? name(type)
                : Msg.of("common.unitState.unit").with("state", state(state)).with("unit", name(type));
    }

    public Msg counted(int count, UnitState state, UnitType type) {
        return Msg.of("common.unitState.counted")
                .with("count", count)
                .with("state", state.name())
                .with("unit", type.plainName())
                .with("name", type.humanReadableName());
    }
}
