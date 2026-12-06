package ti4.service.option;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.RandomHelper;
import ti4.model.GalacticEventModel;
import ti4.model.Mapper;
import ti4.service.tournament.TournamentSetupAccess;
import ti4.testUtils.BaseTi4Test;

class PlayersChoiceEventServiceTest extends BaseTi4Test {

    @AfterEach
    void unseed() {
        RandomHelper.unseedThisThread();
    }

    private static Game gameWithPlayers(int count) {
        Game game = new Game();
        game.setName("pctest");
        game.setPlayersChoiceMode(true);
        for (int i = 1; i <= count; i++) {
            game.addPlayer("user" + i, "User " + i);
        }
        return game;
    }

    @Test
    void drawsTwoDifferentEvents() {
        for (long seed = 0; seed < 50; seed++) {
            RandomHelper.seedThisThread(seed);
            List<String> drawn = PlayersChoiceEventService.drawEvents(
                    List.of("total_war", "total_war", "total_war", "hidden_agenda", "weird_wormholes"));
            assertThat(drawn).hasSize(2).doesNotHaveDuplicates();
        }
    }

    @Test
    void everyoneOnTheSameEventPutsOnlyThatEventInPlay() {
        assertThat(PlayersChoiceEventService.drawEvents(List.of("total_war", "total_war", "total_war")))
                .containsExactly("total_war");
    }

    @Test
    void eachPickIsATicket() {
        // 5 of 6 tickets are Total War, so it should come out first far more often than Hidden Agenda.
        int totalWarFirst = 0;
        for (long seed = 0; seed < 600; seed++) {
            RandomHelper.seedThisThread(seed);
            List<String> drawn = PlayersChoiceEventService.drawEvents(
                    List.of("total_war", "total_war", "total_war", "total_war", "total_war", "hidden_agenda"));
            if ("total_war".equals(drawn.getFirst())) totalWarFirst++;
        }
        assertThat(totalWarFirst).isBetween(420, 560);
    }

    @Test
    void drawHappensOnlyOnceEveryoneHasPicked() {
        Game game = gameWithPlayers(3);
        Player first = game.getPlayer("user1");

        PlayersChoiceEventService.recordPick(game, first, "total_war");
        PlayersChoiceEventService.recordPick(game, game.getPlayer("user2"), "total_war");
        assertThat(PlayersChoiceEventService.isDrawn(game)).isFalse();
        assertThat(game.isTotalWarMode()).isFalse();

        PlayersChoiceEventService.recordPick(game, game.getPlayer("user3"), "hidden_agenda");

        assertThat(PlayersChoiceEventService.isDrawn(game)).isTrue();
        assertThat(game.isTotalWarMode()).isTrue();
        assertThat(game.isHiddenAgendaMode()).isTrue();
    }

    @Test
    void changingAPickReplacesIt() {
        Game game = gameWithPlayers(2);
        Player first = game.getPlayer("user1");

        PlayersChoiceEventService.recordPick(game, first, "total_war");
        PlayersChoiceEventService.recordPick(game, first, "weird_wormholes");

        assertThat(PlayersChoiceEventService.picks(game)).containsExactly(Map.entry("user1", "weird_wormholes"));
        assertThat(PlayersChoiceEventService.isDrawn(game)).isFalse();
    }

    @Test
    void picksAreRefusedAfterTheDraw() {
        Game game = gameWithPlayers(1);
        Player only = game.getPlayer("user1");
        PlayersChoiceEventService.recordPick(game, only, "total_war");

        String reply = PlayersChoiceEventService.recordPick(game, only, "hidden_agenda");

        assertThat(reply).contains("already been drawn");
        assertThat(game.isHiddenAgendaMode()).isFalse();
    }

    @Test
    void eventsOutsideThePoolAreRefused() {
        Game game = gameWithPlayers(1);

        PlayersChoiceEventService.recordPick(game, game.getPlayer("user1"), "minor_factions");

        assertThat(PlayersChoiceEventService.picks(game)).isEmpty();
        assertThat(game.isMinorFactionsMode()).isFalse();
    }

    @Test
    void dummySeatsDoNotPick() {
        Game game = gameWithPlayers(1);
        Player seat = game.addPlayer("seat", "Seat");
        seat.setDummy(true);

        PlayersChoiceEventService.recordPick(game, game.getPlayer("user1"), "total_war");

        assertThat(PlayersChoiceEventService.isDrawn(game)).isTrue();
    }

    @Test
    void tournamentSetupGameNeverDraws() {
        Game game = gameWithPlayers(1);
        game.setStoredValue(TournamentSetupAccess.SETUP_GAME_KEY, "7");

        PlayersChoiceEventService.recordPick(game, game.getPlayer("user1"), "total_war");

        assertThat(PlayersChoiceEventService.isDrawn(game)).isFalse();
        assertThat(game.isTotalWarMode()).isFalse();
    }

    @Test
    void poolFitsInOneSelectMenu() {
        assertThat(PlayersChoiceEventService.POOL).hasSize(17);
        assertThat(PlayersChoiceEventService.POOL.stream().map(PlayersChoiceEventService.PoolEvent::id))
                .doesNotHaveDuplicates();
    }

    @Test
    void everyPoolEventHasACardToShow() {
        // The cards-info pick list shows each event's card text, so a missing card would show a bare name.
        for (PlayersChoiceEventService.PoolEvent event : PlayersChoiceEventService.POOL) {
            GalacticEventModel model = Mapper.getGalacticEvent(event.id());
            assertThat(model).as(event.id()).isNotNull();
            assertThat(model.isValid()).as(event.id()).isTrue();
        }
    }

    @Test
    void randomPickRecordsAnEventFromThePool() {
        Game game = gameWithPlayers(2);

        String reply = PlayersChoiceEventService.recordRandomPick(game, game.getPlayer("user1"));

        String picked = PlayersChoiceEventService.picks(game).get("user1");
        assertThat(PlayersChoiceEventService.findEvent(picked)).isPresent();
        assertThat(reply)
                .contains(PlayersChoiceEventService.findEvent(picked).get().name());
    }

    @Test
    void drawnEventsComeBackAfterTheirFlagsAreReset() {
        // Re-applying a tournament setup copies the template's event flags over the table's own.
        Game game = gameWithPlayers(1);
        PlayersChoiceEventService.recordPick(game, game.getPlayer("user1"), "total_war");
        game.setTotalWarMode(false);

        PlayersChoiceEventService.reapplyDrawn(game);

        assertThat(game.isTotalWarMode()).isTrue();
    }

    @Test
    void reapplyingWithNothingDrawnChangesNothing() {
        Game game = gameWithPlayers(1);

        PlayersChoiceEventService.reapplyDrawn(game);

        assertThat(game.isTotalWarMode()).isFalse();
        assertThat(game.isHiddenAgendaMode()).isFalse();
    }

    @Test
    void aPlayerWhoseFactionWasSavedAsNullIsNotSetUp() {
        // Saved games store an unset faction as the text "null", which once made every fresh game look set up.
        Game game = gameWithPlayers(1);
        Player player = game.getPlayer("user1");

        player.setFaction("null");
        assertThat(PlayersChoiceEventService.hasFaction(player)).isFalse();

        player.setFaction("sol");
        assertThat(PlayersChoiceEventService.hasFaction(player)).isTrue();
    }
}
