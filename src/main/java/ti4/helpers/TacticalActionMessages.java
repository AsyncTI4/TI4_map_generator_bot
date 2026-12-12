package ti4.helpers;

import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;

@UtilityClass
class TacticalActionMessages {

    static Msg representation(String key, Player player) {
        return withPlayer(key, player, PlayerForm.REPRESENTATION);
    }

    static Msg unfogged(String key, Player player) {
        return withPlayer(key, player, PlayerForm.UNFOGGED);
    }

    static Msg noPing(String key, Player player) {
        return withPlayer(key, player, PlayerForm.REPRESENTATION_NO_PING);
    }

    static Msg factionEmoji(String key, Player player) {
        return withPlayer(key, player, PlayerForm.FACTION_EMOJI);
    }

    private static Msg withPlayer(String key, Player player, PlayerForm form) {
        return Msg.of(key).with("player", Arg.player(player, form));
    }

    static Msg cabalCommander(String fighterEmoji, String infantryEmoji) {
        return Msg.of("tactical.build.cabalCommander")
                .with("fighter", Arg.raw(fighterEmoji))
                .with("infantry", Arg.raw(infantryEmoji));
    }

    static Msg empyreanAgent(Player player, boolean withYssarilAgent) {
        return unfogged(
                withYssarilAgent ? "tactical.afterMove.empyreanAgentYssaril" : "tactical.afterMove.empyreanAgent",
                player);
    }

    static Msg takeActionCardButton(String color) {
        return Msg.of("tactical.afterMove.takeActionCard.button").with("color", Arg.raw(color));
    }

    static Msg voidwatchOwe(Player player, Player owner) {
        return representation("tactical.afterMove.voidwatchOwe", player)
                .with("owner", Arg.player(owner, PlayerForm.REPRESENTATION));
    }

    static Msg spaceCannonTitle(String pdsEmoji) {
        return Msg.of("tactical.spaceCannon.title").with("pds", Arg.raw(pdsEmoji));
    }

    static Msg spaceCannonPlayerCount(int count) {
        return Msg.of("tactical.spaceCannon.playerCount").with("count", Arg.count(count));
    }

    static Msg spaceCannonCoverage(Player player, String system, String position) {
        return unfogged("tactical.spaceCannon.coverage", player)
                .with("system", Arg.raw(system))
                .with("position", Arg.raw(position));
    }

    static Msg dummySpaceCannonCoverage(boolean neutral, String system, String position) {
        return Msg.of("tactical.spaceCannon.dummyCoverage")
                .with("neutral", neutral ? "yes" : "no")
                .with("system", Arg.raw(system))
                .with("position", Arg.raw(position));
    }

    static Msg tilesAwayButton(int distance) {
        return Msg.of("tactical.start.tilesAway.button").with("distance", String.valueOf(distance));
    }

    static Msg activated(Player player, String system) {
        return noPing("tactical.activation.activated", player).with("system", Arg.raw(system));
    }

    static Msg activationFogNotice(Player recipient, String system, Player activePlayer) {
        return unfogged("tactical.activation.fogNotice", recipient)
                .with("system", Arg.raw(system))
                .with("by", Arg.player(activePlayer, PlayerForm.FACTION_EMOJI_OR_COLOR));
    }

    static Msg spaceCannonDice(Player owner, int dice) {
        return noPing("tactical.activation.spaceCannonDice", owner).with("count", Arg.count(dice));
    }

    static Msg spaceCannonRange(Player player, String owners, String total) {
        return noPing("tactical.activation.spaceCannonRange", player)
                .with("owners", Arg.raw(owners))
                .with("total", Arg.raw(total));
    }

    static Msg spaceCannonTotal(int dice) {
        return Msg.of("tactical.activation.spaceCannonTotal").with("count", Arg.count(dice));
    }

    static Msg l1z1xAgent(Player player, String agent) {
        return unfogged("tactical.activation.l1z1xAgent", player).with("agent", Arg.raw(agent));
    }

    static Msg flipBreachButton(boolean breachIsActive) {
        return Msg.of("tactical.activation.flipBreach.button").with("state", breachIsActive ? "inactive" : "active");
    }

    static Msg activeSystemFleet(String summary) {
        return Msg.of("tactical.activation.activeSystemFleet").with("summary", Arg.raw(summary));
    }

    static Msg removeUnitButton(String unit, String system, String planet) {
        Msg msg = Msg.of(planet == null ? "tactical.remove.fromSpace.button" : "tactical.remove.fromPlanet.button")
                .with("unit", Arg.raw(unit))
                .with("system", Arg.raw(system));
        return planet == null ? msg : msg.with("planet", Arg.raw(planet));
    }

    static Msg removedUnit(Player player, String color, String unit, String holder, String system) {
        return noPing("tactical.remove.removed", player)
                .with("color", Arg.raw(color))
                .with("unit", Arg.raw(unit))
                .with("inSpace", "space".equals(holder) ? "yes" : "no")
                .with("holder", Arg.raw(StringUtils.capitalize(holder)))
                .with("system", Arg.raw(system));
    }

    static Msg captureUnitButton(String unit, String system, String holder) {
        boolean inSpace = "space".equals(holder);
        String key = inSpace ? "tactical.capture.fromSpace.button" : "tactical.capture.fromPlanet.button";
        Msg msg = Msg.of(key).with("unit", Arg.raw(unit)).with("system", Arg.raw(system));
        return inSpace ? msg : msg.with("holder", Arg.raw(StringUtils.capitalize(holder)));
    }

    static Msg capturedUnit(Player player, String unit, String holder, String system, Player captor) {
        return noPing("tactical.capture.captured", player)
                .with("unit", Arg.raw(unit))
                .with("inSpace", "space".equals(holder) ? "yes" : "no")
                .with("holder", Arg.raw(StringUtils.capitalize(holder)))
                .with("system", Arg.raw(system))
                .with("captor", Arg.player(captor, PlayerForm.REPRESENTATION));
    }

    static Msg infiltrated(Player player, int pds, int docks, String planet) {
        return noPing("tactical.infiltrate.replaced", player)
                .with("pds", String.valueOf(pds))
                .with("docks", Arg.count(docks))
                .with("total", Arg.count(pds + docks))
                .with("planet", Arg.raw(planet));
    }

    static Msg infiltrateBuild(Player player, String planet) {
        return noPing("tactical.infiltrate.build", player).with("planet", Arg.raw(planet));
    }

    static Msg retreatToButton(String system) {
        return Msg.of("tactical.retreat.toSystem.button").with("system", Arg.raw(system));
    }

    static Msg retreatGroundButton(String unitType, int count, String planet) {
        String key = switch (unitType) {
            case "infantry" -> "tactical.retreat.infantry.button";
            case "mech" -> "tactical.retreat.mech.button";
            case "pds" -> "tactical.retreat.pds.button";
            default -> "tactical.retreat.spacedock.button";
        };
        Object amount = "infantry".equals(unitType) ? String.valueOf(count) : Arg.count(count);
        return Msg.of(key).with("count", amount).with("planet", Arg.raw(planet));
    }

    static Msg retreatedGround(Player player, int count, String unitType, String planet, String system) {
        return withPlayer("tactical.retreat.groundUnits", player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                .with("count", String.valueOf(count))
                .with("unitType", Arg.raw(unitType))
                .with("planet", Arg.raw(planet))
                .with("system", Arg.raw(system));
    }

    static Msg retreatedGroundMirror(Player player, int count, String unitType, String planet) {
        return noPing("tactical.retreat.groundUnitsMirror", player)
                .with("count", String.valueOf(count))
                .with("unitType", Arg.raw(unitType))
                .with("planet", Arg.raw(planet));
    }

    static Msg combatOrCoexistence(Player player, String planet) {
        return representation("tactical.landing.combatOrCoexistence", player).with("planet", Arg.raw(planet));
    }

    static Msg offerCoexistence(Player player, String planet) {
        return representation("tactical.landing.offerCoexistence", player).with("planet", Arg.raw(planet));
    }

    static Msg keleresMech(Player player, int mechs) {
        return unfogged("tactical.landing.keleresMech", player).with("mechs", Arg.count(mechs));
    }

    static Msg convertFighterButton(String planet) {
        return Msg.of("tactical.landing.convertFighter.button").with("planet", Arg.raw(planet));
    }

    static Msg convertedFighter(Player player, String planet) {
        return representation("tactical.landing.convertedFighter", player).with("planet", Arg.raw(planet));
    }
}
