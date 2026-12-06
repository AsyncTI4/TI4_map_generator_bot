package ti4.ai.winnu;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.StrategyCard;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.scoring.ObjectiveValue;
import ti4.ai.scoring.ScoringStakes;
import ti4.ai.secrets.SecretDrawValue;
import ti4.ai.secrets.SecretDraws;
import ti4.ai.strategy.PrimaryValues;
import ti4.ai.strategy.StrategyCardRules;
import ti4.ai.turn.ComponentChoice;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// Mathis Mathinus (Winnu hero): ACTION, perform the primary of any strategy card, then choose other players who may
// perform its secondary, then purge. The AI uses it for Imperial when that scores: from the component action menu it
// plays the hero, picks Imperial from the bot's unowned "winnuHero_<initiative>" buttons, lets nobody follow, and then
// resolves the primary from the card message the bot posts (with no follow buttons).
class MathisMathinusRulesTest extends BaseTi4Test {

    private static final int IMPERIAL = 8;
    private static final long LATER = NOW + 1_000L;

    private WinnuTestBoard board;
    private AiPrompt turn;

    @BeforeEach
    void setUp() {
        board = new WinnuTestBoard();
        board.winnuActive("action");
        board.unlockLeader(MathisMathinusRules.HERO);
        for (int card = 1; card <= IMPERIAL; card++) board.test.game.setScTradeGood(card, 0);
        turn = prompt("turn", PromptSource.PUBLIC, NOW, "FFCC_winnu_componentAction", "FFCC_winnu_passForRound");
    }

    // Holding Mecatol Rex, Imperial is a point: worth playing the hero before passing.
    @Test
    void playsTheHeroForTheImperialPointBeforePassing() {
        board.holdMecatol();

        assertThat(MathisMathinusRules.beforePassing(context(Set.of(), turn), List.of(turn))
                        .map(AiTestGame::pressedId))
                .contains("FFCC_winnu_componentAction");
    }

    // One point is not enough to give up a tactical action for: that waits for two points or the win.
    @Test
    void keepsItsTacticalActionForASinglePoint() {
        board.holdMecatol();

        assertThat(MathisMathinusRules.insteadOfTacticalAction(context(Set.of(), turn), List.of(turn)))
                .isEmpty();
    }

    @Test
    void playsItInsteadOfATacticalActionWhenThePointWinsTheGame() {
        board.holdMecatol();
        board.test.game.setVp(10);
        board.test.points(board.winnu, 9);

        assertThat(MathisMathinusRules.insteadOfTacticalAction(context(Set.of(), turn), List.of(turn))
                        .map(AiTestGame::pressedId))
                .contains("FFCC_winnu_componentAction");
    }

    @Test
    void keepsTheHeroWhenImperialScoresNothing() {
        assertThat(MathisMathinusRules.beforePassing(context(Set.of(), turn), List.of(turn)))
                .isEmpty();
    }

    @Test
    void walksThroughTheHeroPrompts() {
        board.holdMecatol();
        AiTurnContext start = context(Set.of(), turn);
        MathisMathinusRules.beforePassing(start, List.of(turn));

        AiPrompt menu = prompt("menu", PromptSource.PUBLIC, LATER, "FFCC_winnu_componentActionRes_leader_winnuhero");
        assertThat(MathisMathinusRules.next(context(Set.of(), menu)).map(AiTestGame::pressedId))
                .contains("FFCC_winnu_componentActionRes_leader_winnuhero");

        AiPrompt picks = prompt("picks", PromptSource.PUBLIC, LATER, "winnuHero_1", "winnuHero_7", "winnuHero_8");
        assertThat(MathisMathinusRules.next(context(Set.of(), picks)).map(AiTestGame::pressedId))
                .contains("winnuHero_" + IMPERIAL);

        AiPrompt followers = prompt(
                "followers",
                PromptSource.PUBLIC,
                LATER,
                List.of(
                        "FFCC_winnu_winnuHeroAllowFollow_8_sol",
                        "FFCC_winnu_winnuHeroAllowFollow_8_nekro",
                        "deleteButtons"),
                List.of("Sol", "Nekro", "Done Choosing"));
        assertThat(MathisMathinusRules.next(context(Set.of(), followers)).map(AiTestGame::pressedId))
                .contains("deleteButtons");
    }

    // The 2026-11-29 audit: the hero went unused in 27 of 47 games because it only fired for an Imperial point. When
    // the game can end this round (a rival two points from the goal), the Winnu plays it before passing even when
    // Imperial scores nothing, so the purge-once hero is never left unused at the end of the game.
    @Test
    void playsTheHeroBeforePassingWhenTheGameCanEnd() {
        board.test.game.setVp(10);
        board.test.points(board.test.sol, 8);

        assertThat(MathisMathinusRules.lastChance(board.test.game, board.winnu)).isTrue();
        assertThat(MathisMathinusRules.beforePassing(context(Set.of(), turn), List.of(turn))
                        .map(AiTestGame::pressedId))
                .contains("FFCC_winnu_componentAction");
    }

    // On the last chance the hero takes whichever of Imperial, Technology or Warfare is worth most, and the pick step
    // presses that card, not always Imperial.
    @Test
    void picksTheCardItChoseOnTheLastChance() {
        board.test.game.setVp(10);
        board.test.points(board.test.sol, 8);
        int chosen = MathisMathinusRules.best(board.test.game, board.winnu)
                .orElseThrow()
                .initiative();
        MathisMathinusRules.beforePassing(context(Set.of(), turn), List.of(turn));

        AiPrompt menu = prompt("menu", PromptSource.PUBLIC, LATER, "FFCC_winnu_componentActionRes_leader_winnuhero");
        MathisMathinusRules.next(context(Set.of(), menu));
        AiPrompt picks =
                prompt("picks", PromptSource.PUBLIC, LATER, "winnuHero_1", "winnuHero_6", "winnuHero_7", "winnuHero_8");

        assertThat(MathisMathinusRules.next(context(Set.of(), picks)).map(AiTestGame::pressedId))
                .contains("winnuHero_" + chosen);
    }

    @Test
    void theGameCannotEndYetEarlyOn() {
        board.test.game.setVp(10);
        board.test.points(board.test.sol, 3);

        assertThat(MathisMathinusRules.lastChance(board.test.game, board.winnu)).isFalse();
    }

    // Review finding: with the leader on 7 of 10 entering the final round nobody is within 2 points, but a leader can
    // still score 3 in one status phase (a stage II and a secret, or Imperial), so the game can end: use the hero.
    @Test
    void theGameCanEndWithTheLeaderThreePointsAway() {
        board.test.game.setVp(10);
        board.test.points(board.test.sol, 7);

        assertThat(MathisMathinusRules.lastChance(board.test.game, board.winnu)).isTrue();
    }

    // Once the late round is reached (half the goal in rounds) the hero is used before passing whatever the score, so
    // a slow game does not end with it unused.
    @Test
    void theLateRoundIsALastChance() {
        board.test.game.setVp(10);
        board.test.game.setRound(5);

        assertThat(MathisMathinusRules.lastChance(board.test.game, board.winnu)).isTrue();
    }

    // Review finding: the planner value of Imperial assumes holding the card for the rest of the round (a Mecatol Rex
    // take, a secret only worth the strategy token a follower spends). The hero resolves it right now and lets nobody
    // follow, so without Mecatol or a public to score it is worth exactly a secret draw.
    @Test
    void valuesImperialAsWhatItResolvesToNow() {
        board.test.game.setVp(10);
        board.test.game.setRound(3);
        Tile next = board.test.place("26", AiTestGame.neighbourOf(WinnuTestBoard.MECATOL_POSITION));
        board.test.units(next, "space", board.winnu, UnitType.Carrier, 1);
        board.test.units(next, "space", board.winnu, UnitType.Infantry, 2);

        assertThat(SecretDraws.worthDrawing(board.test.game, board.winnu)).isTrue();
        assertThat(SecretDrawValue.of(board.test.game, board.winnu)).isGreaterThan(0.0);
        // The holder's planner value (what the hero used before the fix) is not what Imperial resolves to now.
        assertThat(PrimaryValues.now(board.test.game, board.winnu, List.of(IMPERIAL)))
                .doesNotContainEntry(IMPERIAL, SecretDrawValue.of(board.test.game, board.winnu));
        assertThat(MathisMathinusRules.values(board.test.game, board.winnu))
                .containsEntry(IMPERIAL, SecretDrawValue.of(board.test.game, board.winnu));
    }

    // Holding Mecatol Rex, Imperial resolved now is the point it scores (1 VP), with no secret draw.
    @Test
    void valuesImperialHoldingMecatolAsItsPoint() {
        board.test.game.setVp(10);
        board.holdMecatol();

        assertThat(MathisMathinusRules.imperialNow(board.test.game, board.winnu))
                .isEqualTo(ObjectiveValue.VICTORY_POINT_VALUE);
    }

    // Imperial is the default: on a tie with Technology or Warfare it wins.
    @Test
    void prefersImperialOnATie() {
        Map<Integer, Double> values = new LinkedHashMap<>();
        values.put(6, 5.0);
        values.put(7, 5.0);
        values.put(IMPERIAL, 5.0);

        assertThat(MathisMathinusRules.choose(board.test.game, values).map(MathisMathinusRules.Choice::initiative))
                .contains(IMPERIAL);
    }

    // Research for a stage II objective (or Warfare to reach the Styx) can beat Imperial when it is worth more.
    @Test
    void takesTechnologyWhenItIsWorthMore() {
        Map<Integer, Double> values = new LinkedHashMap<>();
        values.put(6, 2.0);
        values.put(7, 9.0);
        values.put(IMPERIAL, 3.0);

        assertThat(MathisMathinusRules.choose(board.test.game, values).map(MathisMathinusRules.Choice::card))
                .contains(StrategyCard.TECHNOLOGY);
    }

    // The primary comes from the hero's card message, which has no follow buttons; holding Mecatol it scores the point.
    @Test
    void resolvesThePrimaryFromTheHerosCardMessage() {
        board.holdMecatol();
        AiTurnContext start = context(Set.of(), turn);
        StrategyCardRules.beginOverruledPrimary(start, IMPERIAL);
        AiPrompt card = AiTestGame.withContent(
                prompt("card", PromptSource.PUBLIC, LATER, "sc_draw_so", "score_imperial", "scoreAnObjective"),
                board.test.game.getSCEmojiWordRepresentation(IMPERIAL) + " played by " + board.winnu.getRepresentation()
                        + ".\n\nPlease indicate your choice with these buttons.");

        assertThat(StrategyCardRules.resolvePrimary(context(Set.of(), card)).map(AiTestGame::pressedId))
                .contains("score_imperial");
    }

    // For the turn ranker a single point is an ordinary option worth one point in trade goods, not a must.
    @Test
    void offersTheSinglePointToTheTurnRanker() {
        board.holdMecatol();
        AiTurnContext start = context(Set.of(), turn);

        Optional<ComponentChoice> choice = MathisMathinusRules.option(start, List.of(turn));

        assertThat(choice).isPresent();
        assertThat(choice.get().name()).isEqualTo("Mathis Mathinus");
        assertThat(choice.get().gain()).isEqualTo(ScoringStakes.scoreValue(board.test.game, board.winnu, 1));
        assertThat(choice.get().spend()).isEqualTo(ComponentChoice.HERO_KEEP);
        assertThat(choice.get().must()).isFalse();
    }

    // The winning point is what insteadOfTacticalAction plays regardless of tactics, so the ranker gets it as a must.
    @Test
    void theWinningPointIsAMust() {
        board.holdMecatol();
        board.test.game.setVp(10);
        board.test.points(board.winnu, 9);

        Optional<ComponentChoice> choice = MathisMathinusRules.option(context(Set.of(), turn), List.of(turn));

        assertThat(choice).isPresent();
        assertThat(choice.get().gain()).isEqualTo(ScoringStakes.WIN_VALUE);
        assertThat(choice.get().must()).isTrue();
    }

    @Test
    void noOptionWhenImperialScoresNothing() {
        assertThat(MathisMathinusRules.option(context(Set.of(), turn), List.of(turn)))
                .isEmpty();
    }

    @Test
    void noOptionWithoutTheComponentActionMenu() {
        board.holdMecatol();
        AiPrompt passOnly = prompt("turn", PromptSource.PUBLIC, NOW, "FFCC_winnu_passForRound");

        assertThat(MathisMathinusRules.option(context(Set.of(), passOnly), List.of(passOnly)))
                .isEmpty();
    }

    @Test
    void noOptionOnceTheHeroIsUnderway() {
        board.holdMecatol();
        MathisMathinusRules.beforePassing(context(Set.of(), turn), List.of(turn));

        assertThat(MathisMathinusRules.option(context(Set.of(), turn), List.of(turn)))
                .isEmpty();
    }

    // Ranking must not start the hero: memory stays untouched until the ranker takes the option.
    @Test
    void rankingLeavesMemoryAloneAndTakingOpensTheMenu() {
        board.holdMecatol();
        AiTurnContext start = context(Set.of(), turn);
        Map<String, String> before = start.memory().snapshot();

        ComponentChoice choice =
                MathisMathinusRules.option(start, List.of(turn)).orElseThrow();

        assertThat(start.memory().snapshot()).isEqualTo(before);
        assertThat(choice.take().apply(start, List.of(turn)).map(AiTestGame::pressedId))
                .contains("FFCC_winnu_componentAction");
        assertThat(MathisMathinusRules.option(start, List.of(turn))).isEmpty();
    }

    private AiTurnContext context(Set<String> pressed, AiPrompt... prompts) {
        return board.test.contextFor(board.winnu, pressed, NOW, prompts);
    }
}
