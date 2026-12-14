package ti4.service.tournament;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.service.tournament.TournamentPlayStats.Tally;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.GameStatEvent;

class TournamentPlayStatsTest {

    @Test
    void combatsAreCountedOncePerFightForAttackerAndDefender() {
        // Payloads as ButtonHelperTacticalAction.logTacticalAction writes them: a space combat with its rolls and a
        // ground combat on Mecatol, then the invasion takes the planet from the defender.
        String subEvents = """
                [
                  {"type":"COMBAT","kind":"space","tile":"000","planet":null,"vsFaction":"hacan"},
                  {"type":"COMBAT_ROLL","kind":"combatround","tile":"000","planet":null,"faction":"sol",
                   "vsFaction":"hacan","hits":2,"expectedHitsTimes10":18,"units":{"dn":1}},
                  {"type":"COMBAT_ROLL","kind":"combatround","tile":"000","planet":null,"faction":"hacan",
                   "vsFaction":"sol","hits":0,"expectedHitsTimes10":6,"units":{"ca":1}},
                  {"type":"COMBAT","kind":"ground","tile":"000","planet":"mr","vsFaction":"hacan"},
                  {"type":"CONTROL_ESTABLISHED","planet":"mr","faction":"sol","previousOwner":"hacan"},
                  {"type":"PRODUCTION","tile":"000","units":{"dd":1},"cost":1}
                ]""";

        TournamentPlayStats stats = TournamentPlayStats.of(List.of(tactical("sol", subEvents)));

        Tally sol = stats.of("sol");
        Tally hacan = stats.of("hacan");
        assertThat(sol.combatsStarted()).isEqualTo(2);
        assertThat(sol.spaceCombats()).isEqualTo(1);
        assertThat(sol.groundCombats()).isEqualTo(1);
        assertThat(sol.planetsTaken()).isEqualTo(1);
        assertThat(hacan.combatsDefended()).isEqualTo(2);
        assertThat(hacan.combatsStarted()).isZero();
        assertThat(stats.combats()).isEqualTo(2);
    }

    @Test
    void fogSpaceCombatsAreFoundFromTheirRolls() {
        // In fog StartCombatService stages no COMBAT sub-event for a space combat; the rolls still show it.
        String subEvents = """
                [
                  {"type":"COMBAT_ROLL","kind":"AFB","tile":"201","planet":null,"faction":"sol","vsFaction":"jolnar",
                   "hits":1,"expectedHitsTimes10":5,"units":{}},
                  {"type":"COMBAT_ROLL","kind":"combatround","tile":"201","planet":null,"faction":"jolnar",
                   "vsFaction":"sol","hits":1,"expectedHitsTimes10":5,"units":{}},
                  {"type":"COMBAT_ROLL","kind":"combatround","tile":"201","planet":null,"faction":"sol",
                   "vsFaction":"jolnar","hits":1,"expectedHitsTimes10":5,"units":{}}
                ]""";

        TournamentPlayStats stats = TournamentPlayStats.of(List.of(tactical("sol", subEvents)));

        assertThat(stats.of("sol").combatsStarted()).isEqualTo(1);
        assertThat(stats.of("jolnar").combatsDefended()).isEqualTo(1);
    }

    @Test
    void topLevelEventsCountTechsTradesTakenPlanetsAndRoundStarts() {
        List<GameStatEvent> events = List.of(
                // Round 1 has no ROUND_STARTED (StartPhaseService writes it from round 2 on); GAME_STARTED marks it.
                event(GameEventType.GAME_STARTED, null, 1, 1000, "{\"players\":[]}"),
                event(GameEventType.TECH_RESEARCHED, "sol", 1, 2000, "{\"techId\":\"amd\"}"),
                event(GameEventType.TRANSACTION, "sol", 1, 3000, "{\"from\":\"sol\",\"to\":\"hacan\",\"items\":[]}"),
                // Settling an empty planet is not taking it from someone.
                event(GameEventType.CONTROL_ESTABLISHED, "hacan", 1, 4000, "{\"planet\":\"jord\"}"),
                event(
                        GameEventType.CONTROL_ESTABLISHED,
                        "hacan",
                        1,
                        5000,
                        "{\"planet\":\"mr\",\"previousOwner\":\"sol\"}"),
                event(GameEventType.ROUND_STARTED, null, 2, 9000, "{\"round\":2}"),
                event(GameEventType.TACTICAL_ACTION, "sol", 2, 9500, "not json"));

        TournamentPlayStats stats = TournamentPlayStats.of(events);

        assertThat(stats.of("sol").techs()).isEqualTo(1);
        assertThat(stats.of("sol").trades()).isEqualTo(1);
        assertThat(stats.of("hacan").trades()).isEqualTo(1);
        assertThat(stats.of("hacan").planetsTaken()).isEqualTo(1);
        assertThat(stats.roundStarts()).containsEntry(1, 1_000L).containsEntry(2, 9_000L);
        assertThat(stats.hasEvents()).isTrue();
        assertThat(TournamentPlayStats.of(List.of()).hasEvents()).isFalse();
    }

    private static GameStatEvent tactical(String faction, String subEvents) {
        return event(GameEventType.TACTICAL_ACTION, faction, 1, 1000, "{\"subEvents\":" + subEvents + "}");
    }

    private static GameStatEvent event(String archetype, String faction, int round, long timestamp, String payload) {
        return new GameStatEvent(archetype, faction, round, timestamp, payload);
    }
}
