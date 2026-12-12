package ti4.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.helpers.Constants;
import ti4.json.JsonMapperManager;
import ti4.model.Mapper;
import ti4.service.objectives.CustomObjective;
import ti4.testUtils.BaseTi4Test;

class GameTest extends BaseTi4Test {

    @Test
    void getActionPhaseTurnOrder() {
        var game = createThreePlayerGame();
        assertThat(game.getActionPhaseTurnOrder("hasThe2")).isEqualTo(2);
        assertThat(game.getActionPhaseTurnOrder("hasThe1")).isEqualTo(1);
        assertThat(game.getActionPhaseTurnOrder("naaluPnPlayer")).isEqualTo(0);
        assertThat(game.getActionPhaseTurnOrder("doesNotExist")).isEqualTo(-1);
    }

    @Test
    void shouldTrackAcPlaysWithPlayersAndCancels() {
        var game = new Game();
        game.setStoredValue("unrelated", "value");
        var player = createPlayer("player1", Set.of(), game);

        game.getGameStats().recordAcPlay(GameStats.OVERRULE, player);
        game.getGameStats().recordAcPlay(GameStats.OVERRULE, player);
        game.getGameStats().recordAcPlay(GameStats.SABOTAGE, player);
        game.getGameStats().markLatestPlayCanceled(GameStats.OVERRULE);

        assertThat(game.getGameStats().getTotalPlays(GameStats.OVERRULE)).isEqualTo(2);
        assertThat(game.getGameStats().getTotalPlays(GameStats.SABOTAGE)).isEqualTo(1);
        assertThat(game.getGameStats().getActionCardPlays())
                .extracting(GameStats.ActionCardPlay::getPlayerId)
                .containsOnly("player1");
        assertThat(game.getGameStats().getActionCardPlays())
                .extracting(GameStats.ActionCardPlay::isCanceled)
                .containsExactly(false, true, false);
        assertThat(game.getStoredValueMap()).containsOnlyKeys("unrelated");
    }

    @Test
    void shouldOnlySerializeCanceledActionCardPlays() {
        var game = new Game();
        var player = createPlayer("player1", Set.of(), game);

        game.getGameStats().recordAcPlay(GameStats.OVERRULE, player);
        game.getGameStats().recordAcPlay(GameStats.SABOTAGE, player);
        game.getGameStats().markLatestPlayCanceled(GameStats.SABOTAGE);

        var json = JsonMapperManager.basic().valueToTree(game.getGameStats()).get("actionCardPlays");
        assertThat(json.get(0).has("canceled")).isFalse();
        assertThat(json.get(0).has("target")).isFalse();
        assertThat(json.get(1).get("canceled").asBoolean()).isTrue();
    }

    @Test
    void shouldTrackAllPeekablePublicObjectivesForOracle() {
        var game = new Game();
        var player = createPlayer("player1", Set.of(), game);
        game.setPublicObjectives1Peekable(new ArrayList<>(List.of("po1a", "po1b")));
        game.setPublicObjectives2Peekable(new ArrayList<>(List.of("po2a")));

        game.peekAtAllUnrevealedPublicObjectives(player);
        game.peekAtAllUnrevealedPublicObjectives(player);

        assertThat(game.getPublicObjectives1Peeked())
                .containsEntry("po1a", List.of("player1"))
                .containsEntry("po1b", List.of("player1"));
        assertThat(game.getPublicObjectives2Peeked()).containsEntry("po2a", List.of("player1"));
    }

    @Test
    void shouldUnrevealStageOnePublicObjectiveAsPeekedByAllPlayers() {
        var game = createThreePlayerGame();
        game.setPublicObjectives1(new ArrayList<>());
        game.setPublicObjectives2(new ArrayList<>());
        game.setPublicObjectives1Peekable(new ArrayList<>(List.of("develop")));
        game.setRevealedPublicObjectives(new LinkedHashMap<>(Map.of("corner", 0)));

        assertThat(game.unrevealPublicObjective(0)).isTrue();

        assertThat(game.getRevealedPublicObjectives()).doesNotContainKey("corner");
        assertThat(game.getPublicObjectives1()).doesNotContain("corner");
        assertThat(game.getPublicObjectives1Peekable()).containsExactly("corner", "develop");
        assertThat(game.getPublicObjectives1Peeked())
                .containsEntry("corner", List.of("hasThe2", "hasThe1", "naaluPnPlayer"));
    }

    @Test
    void shouldUnrevealStageTwoPublicObjectiveAsPeekedByAllPlayers() {
        var game = createThreePlayerGame();
        game.setPublicObjectives1(new ArrayList<>());
        game.setPublicObjectives2(new ArrayList<>());
        game.setPublicObjectives2Peekable(new ArrayList<>(List.of("galvanize")));
        game.setRevealedPublicObjectives(new LinkedHashMap<>(Map.of("centralize_trade", 1)));

        assertThat(game.unrevealPublicObjective(1)).isTrue();

        assertThat(game.getRevealedPublicObjectives()).doesNotContainKey("centralize_trade");
        assertThat(game.getPublicObjectives2()).doesNotContain("centralize_trade");
        assertThat(game.getPublicObjectives2Peekable()).containsExactly("centralize_trade", "galvanize");
        assertThat(game.getPublicObjectives2Peeked())
                .containsEntry("centralize_trade", List.of("hasThe2", "hasThe1", "naaluPnPlayer"));
    }

    @Test
    void shouldFullyRemoveSecretObjectiveConvertedToPublicWhenRemovedByName() {
        var game = new Game();
        String secretId = "accept_bribes_pbd100";
        String secretName = Mapper.getSecretObjective(secretId).getName();
        game.addToSoToPoList(secretId);
        game.addCustomPO(secretName, 1);

        game.removeRevealedObjective(secretName);

        assertThat(game.getSoToPoList()).doesNotContain(secretId);
        assertThat(game.getRevealedPublicObjectives()).doesNotContainKey(secretName);
        assertThat(game.getCustomPublicVP()).doesNotContainKey(secretName);
    }

    @Test
    void shouldFullyRemoveSecretObjectiveConvertedToPublicWhenRemovedById() {
        var game = new Game();
        String secretId = "accept_bribes_pbd100";
        String secretName = Mapper.getSecretObjective(secretId).getName();
        game.addToSoToPoList(secretId);
        game.addCustomPO(secretName, 1);

        game.removeRevealedObjective(secretId);

        assertThat(game.getSoToPoList()).doesNotContain(secretId);
        assertThat(game.getRevealedPublicObjectives()).doesNotContainKey(secretName);
    }

    @Test
    void shouldOnlyRecordActionCardsThatWerePlayed() {
        var game = createSinglePlayerGame();
        var player = game.getPlayer("player1");
        player.setActionCard("sabo1");
        player.setActionCard("mb1");

        game.discardActionCard("player1", player.getActionCards().get("sabo1"), true);
        game.discardActionCard("player1", player.getActionCards().get("mb1"));

        assertThat(game.getDiscardActionCards()).containsOnlyKeys("sabo1", "mb1");
        assertThat(game.getPlayedActionCards()).containsExactly("sabo1");
    }

    @Test
    void shouldForgetAPlayedActionCardOnceItLeavesTheDiscard() {
        var game = createSinglePlayerGame();
        var player = game.getPlayer("player1");
        player.setActionCard("sabo1");
        game.discardActionCard("player1", player.getActionCards().get("sabo1"), true);

        assertThat(game.pickActionCard("player1", game.getDiscardActionCards().get("sabo1")))
                .isTrue();

        assertThat(game.getPlayedActionCards()).isEmpty();

        // Discarding it again without playing it must not resurrect the old record.
        game.discardActionCard("player1", player.getActionCards().get("sabo1"));
        assertThat(game.getPlayedActionCards()).isEmpty();
    }

    @Test
    void shouldRemoveACustomPublicObjective() {
        var game = new Game();
        Integer poId = game.addCustomPO("Political Censure", 1);

        assertThat(game.removeCustomPO(poId)).isTrue();

        assertThat(game.getRevealedPublicObjectives()).doesNotContainKey("Political Censure");
        assertThat(game.getCustomPublicVP()).doesNotContainKey("Political Censure");
    }

    @Test
    void shouldNotRemoveANonCustomPublicObjective() {
        // Regression test for https://github.com/AsyncTI4/TI4_map_generator_bot/issues/1395:
        // /status remove_custom_po was purging real Stage I/II objectives, not just custom ones.
        var game = new Game();
        game.setRevealedPublicObjectives(new LinkedHashMap<>(Map.of("centralize_trade", 5)));

        assertThat(game.removeCustomPO(5)).isFalse();
        assertThat(game.removeCustomPO("centralize_trade")).isFalse();

        assertThat(game.getRevealedPublicObjectives()).containsEntry("centralize_trade", 5);
    }

    private Game createSinglePlayerGame() {
        var game = new Game();
        var player = createPlayer("player1", Set.of(), game);
        game.setPlayers(new LinkedHashMap<>(Map.of("player1", player)));
        return game;
    }

    private Game createThreePlayerGame() {
        var game = new Game();
        game.setName("threePlayerGame");
        var naaluPnPlayer = createPlayer("naaluPnPlayer", Set.of(7, 3), game);
        naaluPnPlayer.setFaction("naalu");
        naaluPnPlayer.setColor("blue");
        naaluPnPlayer.addPromissoryNoteToPlayArea(Constants.NAALU_PN);
        var hasThe2 = createPlayer("hasThe2", Set.of(2, 5), game);
        hasThe2.setFaction("arborec");
        hasThe2.setColor("green");
        var hasThe1 = createPlayer("hasThe1", Set.of(8, 1), game);
        hasThe1.setFaction("jolnar");
        hasThe1.setColor("red");

        var players = new LinkedHashMap<String, Player>();
        players.put("hasThe2", hasThe2);
        players.put("hasThe1", hasThe1);
        players.put("naaluPnPlayer", naaluPnPlayer);
        game.setPlayers(players);
        return game;
    }

    @Test
    void customObjectiveIsStoredUnderItsId() {
        var game = new Game();
        Integer poId = game.addCustomPO(CustomObjective.POLITICAL_CENSURE, 1);

        assertThat(game.getCustomPublicVP()).containsKey("political_censure");
        assertThat(game.getRevealedPublicObjectives()).containsEntry("political_censure", poId);
    }

    @Test
    void addingAnObjectiveAgainReusesItsLegacyKey() {
        var game = new Game();
        game.addCustomPO("Political Censure", 1);

        Integer readded = game.addCustomPO(CustomObjective.POLITICAL_CENSURE, 1);

        assertThat(game.getCustomPublicVP()).containsOnlyKeys("Political Censure");
        assertThat(game.getRevealedPublicObjectives()).containsOnlyKeys("Political Censure");
        assertThat(game.revealedIndex(CustomObjective.POLITICAL_CENSURE)).isEqualTo(readded);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Stellar Atomics", "stellar_atomics"})
    void customObjectiveLookupsReadLegacyNameAndId(String storedKey) {
        // Dual-read: older saves hold the English name, later saves will hold the id.
        var game = new Game();
        Integer poId = game.addCustomPO(storedKey, 0);
        game.scorePublicObjective("player1", poId);

        assertThat(game.hasCustomPO(CustomObjective.STELLAR_ATOMICS)).isTrue();
        assertThat(game.customPOKey(CustomObjective.STELLAR_ATOMICS)).contains(storedKey);
        assertThat(game.revealedIndex(CustomObjective.STELLAR_ATOMICS)).isEqualTo(poId);
        assertThat(game.isScoredBy(CustomObjective.STELLAR_ATOMICS, "player1")).isTrue();
        assertThat(game.isScoredBy(CustomObjective.STELLAR_ATOMICS, "player2")).isFalse();
        assertThat(game.hasScoredEntry(CustomObjective.STELLAR_ATOMICS)).isTrue();

        assertThat(game.removeCustomPO(CustomObjective.STELLAR_ATOMICS)).isTrue();
        assertThat(game.getCustomPublicVP()).isEmpty();
        assertThat(game.isRevealed(CustomObjective.STELLAR_ATOMICS)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Custodian/Imperial", "custodians"})
    void custodiansScoreRepeatedlyUnderEitherKey(String storedKey) {
        var game = new Game();
        Integer poId = game.addCustomPO(storedKey, 1);

        assertThat(game.scorePublicObjective("player1", poId)).isTrue();
        assertThat(game.scorePublicObjective("player1", poId)).isTrue();
        assertThat(game.getScoredPublicObjectives().get(storedKey)).containsExactly("player1", "player1");
    }

    @Test
    void missingCustomObjectiveReadsAsAbsent() {
        var game = new Game();

        assertThat(game.hasCustomPO(CustomObjective.ASCEND)).isFalse();
        assertThat(game.revealedIndex(CustomObjective.ASCEND)).isNull();
        assertThat(game.isScoredBy(CustomObjective.ASCEND, "player1")).isFalse();
        assertThat(game.removeCustomPO(CustomObjective.ASCEND)).isFalse();
    }

    private Player createPlayer(String userId, Set<Integer> strategyCards, Game game) {
        var player = new Player(userId, "", game);
        player.setSCs(strategyCards);
        return player;
    }
}
