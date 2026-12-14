package ti4.service.tactical;

import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;

@UtilityClass
public class TacticalMessages {

    public static SupportedLanguage lang(Player player) {
        return Lang.forCorrectChannel(player);
    }

    public static String render(Msg msg, Player player, Game game) {
        return render(msg, lang(player), game);
    }

    public static String render(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }

    public static Msg reversedAll(String playerEmoji) {
        return Msg.of("tactical.move.reversedAll").with("player", Arg.raw(playerEmoji));
    }

    public static Msg reverseIncomplete(String playerEmoji) {
        return Msg.of("tactical.move.reverseIncomplete").with("player", Arg.raw(playerEmoji));
    }

    public static Msg movementFinished(boolean movedAllUnits) {
        return Msg.of(movedAllUnits ? "tactical.move.movedAll" : "tactical.move.nothingMoved");
    }

    public static Msg buildButton(int productionValue) {
        return Msg.of("tactical.move.build.button").with("value", String.valueOf(productionValue));
    }

    public static Msg landButton(int count, String owner, String state, String unit, String planet) {
        return landingButton("tactical.landing.land.button", count, owner, state, unit, planet);
    }

    public static Msg unlandButton(int count, String owner, String state, String unit, String planet) {
        return landingButton("tactical.landing.unland.button", count, owner, state, unit, planet);
    }

    private static Msg landingButton(String key, int count, String owner, String state, String unit, String planet) {
        return Msg.of(key)
                .with("count", String.valueOf(count))
                .with("owner", Arg.raw(owner))
                .with("state", Arg.raw(state))
                .with("unit", Arg.raw(unit))
                .with("planet", Arg.raw(planet));
    }

    public static Msg landed(String playerEmoji, int count, String owner, String unit, String planet) {
        return landing("tactical.landing.landed", playerEmoji, count, owner, unit, planet);
    }

    public static Msg undidLanding(String playerEmoji, int count, String owner, String unit, String planet) {
        return landing("tactical.landing.undid", playerEmoji, count, owner, unit, planet);
    }

    private static Msg landing(String key, String playerEmoji, int count, String owner, String unit, String planet) {
        return Msg.of(key)
                .with("player", Arg.raw(playerEmoji))
                .with("count", String.valueOf(count))
                .with("owner", Arg.raw(owner))
                .with("unit", Arg.raw(unit))
                .with("planet", Arg.raw(planet));
    }

    public static Msg summaryHeader(String system) {
        return Msg.of("tactical.summary.header").with("system", Arg.raw(system));
    }

    public static Msg fromSystem(String system, boolean condensed) {
        return Msg.of(condensed ? "tactical.summary.fromSystemCondensed" : "tactical.summary.fromSystem")
                .with("system", Arg.raw(system));
    }

    public static Msg distance(int distance, boolean condensed) {
        if (condensed) {
            return Msg.of("tactical.summary.distanceCondensed").with("distance", String.valueOf(distance));
        }
        return Msg.of("tactical.summary.distance").with("distance", Arg.count(distance));
    }

    public static Msg moved(int count, String owner, String state, String unitEmoji) {
        return Msg.of("tactical.summary.moved")
                .with("count", String.valueOf(count))
                .with("owner", Arg.raw(owner))
                .with("state", Arg.raw(state))
                .with("unit", Arg.raw(unitEmoji));
    }

    public static Msg fromPlanet(String planet) {
        return Msg.of("tactical.summary.fromPlanet").with("planet", Arg.raw(planet));
    }

    public static Msg fromElsewhere(String units) {
        return Msg.of("tactical.summary.fromElsewhere").with("units", Arg.raw(units));
    }

    public static Msg exceedsMove(int distance, int moveValue, String bonus) {
        return Msg.of("tactical.summary.exceedsMove")
                .with("distance", String.valueOf(distance))
                .with("move", String.valueOf(moveValue))
                .with("bonus", bonus);
    }

    public static Msg gravityRifts(int bonus) {
        return Msg.of("tactical.summary.gravityRifts").with("bonus", String.valueOf(bonus));
    }

    public static Msg deployMechButton(String planet) {
        return Msg.of("tactical.ability.deployMech.button").with("planet", Arg.raw(planet));
    }
}
