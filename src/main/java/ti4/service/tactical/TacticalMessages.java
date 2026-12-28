package ti4.service.tactical;

import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.service.unit.UnitMessages;

@UtilityClass
public class TacticalMessages {

    public static Msg reversedAll(String playerEmoji) {
        return Msg.of("tactical.move.reversedAll").with("player", playerEmoji);
    }

    public static Msg reverseIncomplete(String playerEmoji) {
        return Msg.of("tactical.move.reverseIncomplete").with("player", playerEmoji);
    }

    public static Msg movementFinished(boolean movedAllUnits) {
        return Msg.of(movedAllUnits ? "tactical.move.movedAll" : "tactical.move.nothingMoved");
    }

    public static Msg buildButton(int productionValue) {
        return Msg.of("tactical.move.build.button").with("value", productionValue);
    }

    public static Msg landButton(int count, @Nullable String allyColor, UnitState state, UnitType unit, String planet) {
        return landingButton("tactical.landing.land.button", count, allyColor, state, unit, planet);
    }

    public static Msg unlandButton(
            int count, @Nullable String allyColor, UnitState state, UnitType unit, String planet) {
        return landingButton("tactical.landing.unland.button", count, allyColor, state, unit, planet);
    }

    private static Msg landingButton(
            String key, int count, @Nullable String allyColor, UnitState state, UnitType unit, String planet) {
        return withOwner(Msg.of(key), allyColor)
                .with("count", count)
                .with("unit", UnitMessages.withState(state, unit))
                .with("planet", planet);
    }

    private static Msg withOwner(Msg msg, @Nullable String allyColor) {
        return msg.with("whose", allyColor == null ? "own" : "ally")
                .with("color", allyColor == null ? Msg.EMPTY : Arg.color(allyColor));
    }

    public static Msg landed(String playerEmoji, int count, @Nullable String allyColor, UnitType unit, String planet) {
        return landing("tactical.landing.landed", playerEmoji, count, allyColor, unit, planet);
    }

    public static Msg undidLanding(
            String playerEmoji, int count, @Nullable String allyColor, UnitType unit, String planet) {
        return landing("tactical.landing.undid", playerEmoji, count, allyColor, unit, planet);
    }

    private static Msg landing(
            String key, String playerEmoji, int count, @Nullable String allyColor, UnitType unit, String planet) {
        return withOwner(Msg.of(key), allyColor)
                .with("player", playerEmoji)
                .with("count", count)
                .with("unit", UnitMessages.name(unit))
                .with("planet", planet);
    }

    public static Msg summaryHeader(String system) {
        return Msg.of("tactical.summary.header").with("system", system);
    }

    public static Msg fromSystem(String system, boolean condensed) {
        return Msg.of(condensed ? "tactical.summary.fromSystemCondensed" : "tactical.summary.fromSystem")
                .with("system", system);
    }

    public static Msg distance(int distance, boolean condensed) {
        if (condensed) {
            return Msg.of("tactical.summary.distanceCondensed").with("distance", distance);
        }
        return Msg.of("tactical.summary.distance").with("distance", distance);
    }

    public static Msg moved(
            int count, @Nullable String allyColor, String state, String unitEmoji, @Nullable String planet) {
        return withOwner(Msg.of("tactical.summary.moved"), allyColor)
                .with("count", count)
                .with("state", state)
                .with("unit", unitEmoji)
                .with("from", Arg.spaceOrPlanet(planet == null))
                .with("planet", planet == null ? "" : planet);
    }

    public static Msg fromElsewhere(String units) {
        return Msg.of("tactical.summary.fromElsewhere").with("units", units);
    }

    public static Msg exceedsMove(int distance, int moveValue, String bonus) {
        return Msg.of("tactical.summary.exceedsMove")
                .with("distance", distance)
                .with("move", moveValue)
                .with("bonus", bonus);
    }

    public static Msg gravityRifts(int bonus) {
        return Msg.of("tactical.summary.gravityRifts").with("bonus", bonus);
    }

    public static Msg deployMechButton(String planet) {
        return Msg.of("tactical.ability.deployMech.button").with("planet", planet);
    }
}
