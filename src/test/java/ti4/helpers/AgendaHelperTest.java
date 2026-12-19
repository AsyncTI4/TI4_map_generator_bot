package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;

import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.model.Mapper;
import ti4.service.emoji.MiscEmojis;
import ti4.testUtils.BaseTi4Test;

class AgendaHelperTest extends BaseTi4Test {

    @Test
    void publicSupportAddsVotesAndDrawsOncePerVoterPerAgenda() {
        Game game = new Game();
        game.setCurrentAgendaInfo("Directive_For or Against_1");
        Player first = game.addPlayer("first", "first");
        first.setFaction("sol");
        first.setColor("blue");
        Player second = game.addPlayer("second", "second");
        second.setFaction("hacan");
        second.setColor("yellow");
        game.recordPublicSupport("Against", "sol");
        try (var cards = mockStatic(ActionCardHelper.class)) {
            assertThat(AgendaHelper.recordAgendaVote(game, first, "against", 0)).isZero();
            assertThat(AgendaHelper.recordAgendaVote(game, second, "for", 2)).isEqualTo(2);
            cards.verifyNoInteractions();
            game.removeOutcomeAgendaVote("for");
            game.setCurrentAgendaVote("against", "sol_Relic Rider");
            assertThat(AgendaHelper.recordAgendaVote(game, first, "against", 4)).isEqualTo(7);
            assertThat(first.getSpentThingsThisWindow()).contains("publicSupport_3");
            assertThat(AgendaHelper.recordAgendaVote(game, second, "against", 1))
                    .isEqualTo(4);
            assertThat(game.getCurrentAgendaVotes()).containsEntry("against", "sol_Relic Rider;sol_7;hacan_4");
            game.setCurrentAgendaVote("against", "sol_Relic Rider;hacan_4");
            first.resetSpentThings();
            assertThat(AgendaHelper.recordAgendaVote(game, first, "against", 2)).isEqualTo(5);
            cards.verify(() -> ActionCardHelper.drawActionCards(first, 1));
            cards.verify(() -> ActionCardHelper.drawActionCards(second, 1));

            game.resetCurrentAgendaVotes();
            game.recordPublicSupport("against", "sol");
            assertThat(AgendaHelper.recordAgendaVote(game, first, "against", 1)).isEqualTo(4);
            cards.verify(() -> ActionCardHelper.drawActionCards(first, 1), times(2));
        }
    }

    @Test
    void publicSupportHidesThePlayerInFog() {
        Game game = new Game();
        game.setCurrentAgendaInfo("Directive_For or Against_1");
        game.setFowMode(true);
        game.recordPublicSupport("for", "blue");

        assertThat(AgendaSummaryHelper.getSummaryOfVotesWithoutHeader(game))
                .contains("For: 0. (Someone-Public Support)");
    }

    @Test
    void publicSupportIsShownBeforeVotingAndAlongsideRidersWithoutChangingVotes() {
        Game game = new Game();
        game.setCurrentAgendaInfo("Directive_For or Against_1");
        game.recordPublicSupport("against", "sol");

        assertThat(AgendaSummaryHelper.getSummaryOfVotesWithoutHeader(game))
                .contains("Against: 0. (", "-Public Support)");
        assertThat(game.getCurrentAgendaVotes()).isEmpty();

        game.setCurrentAgendaVote("Against", "hacan_Relic Rider;xxcha_4");
        assertThat(AgendaSummaryHelper.getSummaryOfVotesWithoutHeader(game))
                .contains("Against: 4. (", "-Relic Rider, ", "-Public Support)")
                .containsOnlyOnce("Against:");
        assertThat(AgendaSummaryHelper.getCurrentOutcomeVoteCounts(game)).containsExactly(Map.entry("Against", 4));

        game.resetCurrentAgendaVotes();
        assertThat(AgendaSummaryHelper.getSummaryOfVotesWithoutHeader(game)).doesNotContain("Public Support");
    }

    @Test
    void getPossibleWhenNamesOmitsAgendaActionCardsForCensuredPlayers() {
        Player player = censuredPlayer();
        player.addAbility("quash");
        player.setStrategicCC(1);
        player.setActionCard("veto", 1);

        assertThat(AgendaWhensAftersHelper.getPossibleWhenNames(player))
                .contains(Mapper.getAbility("quash").getName())
                .doesNotContain(Mapper.getActionCard("veto").getName());
    }

    @Test
    void getPossibleAfterNamesOmitsAgendaActionCardsForCensuredPlayers() {
        Player player = censuredPlayer();
        player.addAbility("conspirators");
        player.setActionCard("sanction", 1);

        assertThat(AgendaWhensAftersHelper.getPossibleAfterNames(player))
                .contains(Mapper.getAbility("conspirators").getName())
                .doesNotContain(Mapper.getActionCard("sanction").getName());
    }

    @Test
    void deadlyPlotIsPlayableDuringTheAgendaPhase() {
        assertThat(AgendaHelper.isDeadlyPlotPlayable(new Game())).isTrue();
    }

    @Test
    void deadlyPlotIsNotPlayableOnAnExecutiveOrderAgenda() {
        // Executive Order resolves an agenda during the action phase; Deadly Plot only works "during the agenda phase".
        Game game = new Game();
        game.setStoredValue("executiveOrder", "keleresm");

        assertThat(AgendaHelper.isDeadlyPlotPlayable(game)).isFalse();
    }

    @Test
    void getSummaryOfVotesUsesPlanetNameForElectPlanetOutcome() {
        Game game = new Game();
        Player player = playerWithFaction(game, "arborec");
        game.setPlayers(Map.of(player.getUserID(), player));
        game.setCurrentAgendaInfo("agenda_Elect Planet");
        game.setCurrentAgendaVote("mrte", "arborec_14");

        assertThat(AgendaSummaryHelper.getSummaryOfVotes(game, true))
                .contains("Mecatol Rex: 14")
                .doesNotContain("Mrte: 14");
    }

    @Test
    void buildSpentThingsMessageForVotingUsesPlanetNameForElectPlanetOutcome() {
        Game game = new Game();
        Player player = playerWithFaction(game, "arborec");
        game.setCurrentAgendaInfo("agenda_Elect Planet");
        game.setStoredValue("latestOutcomeVotedFor" + player.getFaction(), "mrte");

        assertThat(Helper.buildSpentThingsMessageForVoting(player, game, false))
                .contains("outcome \"Mecatol Rex\"")
                .doesNotContain("outcome \"Mrte\"");
    }

    @Test
    void getSummaryOfVotesFormatsStrategyCardOutcomeWithEmoji() {
        Game game = new Game();
        Player player = playerWithFaction(game, "arborec");
        game.setPlayers(Map.of(player.getUserID(), player));
        game.setCurrentAgendaInfo("agenda_Elect Strategy Card");
        game.setCurrentAgendaVote("4", "arborec_10");

        String summary = AgendaSummaryHelper.getSummaryOfVotes(game, true);
        assertThat(summary).contains("**Construction**");
    }

    @Test
    void getSummaryOfVotesDoesNotThrowForNonNumericStrategyCardOutcome() {
        Game game = new Game();
        Player player = playerWithFaction(game, "arborec");
        game.setPlayers(Map.of(player.getUserID(), player));
        game.setCurrentAgendaInfo("agenda_Elect Strategy Card");
        game.setCurrentAgendaVote("Construction", "arborec_10");

        String summary = AgendaSummaryHelper.getSummaryOfVotes(game, true);
        assertThat(summary).contains("Construction: 10");
    }

    @Test
    void getVoteCountMessageShowsTotalVotesNormally() {
        Game game = voteCountGame();

        assertThat(AgendaHelper.getVoteCountMessage(game)).contains("Total votes:");
    }

    @Test
    void getVoteCountMessageOmitsTotalVotesForRepresentativeGovernment() {
        Game game = voteCountGame();
        game.setLaws(Map.of("rep_govt", 1));

        assertThat(AgendaHelper.getVoteCountMessage(game)).doesNotContain("Total votes:");
    }

    @Test
    void getVoteCountMessageShowsTotalVotesWhenExecutiveOrderDisablesRepresentativeGovernment() {
        Game game = voteCountGame();
        game.setLaws(Map.of("rep_govt", 1));
        game.setStoredValue("executiveOrder", "active");

        assertThat(AgendaHelper.getVoteCountMessage(game)).contains("Total votes:");
    }

    @Test
    void getVoteCountMessageStrikesPlayersWhoCannotVoteAndDropsThemFromTotal() {
        Game game = voteCountGame();
        game.setTile(new Tile("30", "301"));
        // mellon has 2 influence, zohbat has 1
        game.getPlayer("speaker").addPlanet("mellon");
        game.getPlayer("player").addPlanet("zohbat");
        game.setStoredValue("AssassinatedReps", "hacan");

        String message = AgendaHelper.getVoteCountMessage(game);

        assertThat(message)
                .contains("Total votes: 2")
                .contains("~~vote count: **" + MiscEmojis.influence + " 1**~~ (can't vote)");
    }

    @Test
    void getVoteCountMessageCountsEveryoneWhenAllCanVote() {
        Game game = voteCountGame();
        game.setTile(new Tile("30", "301"));
        game.getPlayer("speaker").addPlanet("mellon");
        game.getPlayer("player").addPlanet("zohbat");

        assertThat(AgendaHelper.getVoteCountMessage(game))
                .contains("Total votes: 3")
                .doesNotContain("can't vote");
    }

    private static Player censuredPlayer() {
        Game game = new Game();
        game.setLaws(Map.of("censure", 1));
        game.setLawsInfo(Map.of("censure", "faction"));
        return playerWithFaction(game, "faction");
    }

    private static Player playerWithFaction(Game game, String faction) {
        Player player = new Player("userId", "userName", game);
        player.setFaction(faction);
        return player;
    }

    private static Game voteCountGame() {
        Game game = new Game();
        Player speaker = game.addPlayer("speaker", "speaker");
        speaker.setFaction("arborec");
        speaker.setColor("green");
        game.setSpeaker(speaker);

        Player player = game.addPlayer("player", "player");
        player.setFaction("hacan");
        player.setColor("yellow");

        return game;
    }
}
