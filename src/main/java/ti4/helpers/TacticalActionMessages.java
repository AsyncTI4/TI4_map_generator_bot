package ti4.helpers;

import lombok.experimental.UtilityClass;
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
}
