package ti4.ai.promissory;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.promissory.CombatNoteSale.Offer;
import ti4.ai.promissory.CombatNoteSale.SaleNote;
import ti4.ai.trade.TradeRules;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.MapPositionMapper;
import ti4.testUtils.BaseTi4Test;

// The table sells War Funding (Letnev) and Tekklar Legion (Sardakk) only in the window where the buyer uses it at once:
// the owner, who is not in the combat and does not care who wins it, offers the note for 1 trade good. The sale is a
// transaction (LRR 94), so only the active player may buy, only from a neighbour, and only once per turn with that
// neighbour. War Funding is offered after both sides rolled a space combat round, when the active player missed;
// Tekklar Legion as a ground combat starts. Outside that window the owner keeps the note, so nobody sits on it all
// game.
class CombatNoteSaleTest extends BaseTi4Test {

    private static final String SPACE = "space";
    private static final String LODOR = "lodor";
    private static final String THIRD_ID = "200000000000000002";

    private AiTestGame test;
    private Player letnev;
    private String position;
    private Tile tile;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.setVp(10);
        letnev = test.addSeat(AiTestGame.SECOND_AI_ID, "letnev", "green");
        letnev.addOwnedPromissoryNoteByID("war_funding");
        letnev.setPromissoryNote("war_funding");
        position = AiTestGame.neighbourOf(AiTestGame.HOME);
        tile = test.place("26", position);
        test.nekro.setTg(2);
        test.sol.setTg(2);
        test.isActive(test.nekro, "action");
        test.game.setActiveSystem(position);
    }

    // A cruiser in the next system makes the seller a neighbour of everyone in the fight.
    private void nextDoor(Player seller) {
        String spot = MapPositionMapper.getAdjacentTilePositions(position).stream()
                .filter(candidate -> !"x".equals(candidate) && test.game.getTileByPosition(candidate) == null)
                .findFirst()
                .orElseThrow();
        test.units(test.place("27", spot), SPACE, seller, UnitType.Cruiser, 1);
    }

    private void closeSpaceFight() {
        test.units(tile, SPACE, test.nekro, UnitType.Dreadnought, 3);
        test.units(tile, SPACE, test.sol, UnitType.Dreadnought, 3);
        nextDoor(letnev);
    }

    // Both sides rolled the first round; the bot keeps the active player's missed dice in "warFundingRolls<faction>".
    private void bothRolledWithMisses() {
        rolled(1);
        test.game.setStoredValue("warFundingRollsnekro", ";2_5_dreadnought");
    }

    private void rolled(int round) {
        test.game.setStoredValue("combatRoundTrackernekro" + position + SPACE, String.valueOf(round));
        test.game.setStoredValue("combatRoundTrackersol" + position + SPACE, String.valueOf(round));
    }

    private AiPrompt roll(String holder) {
        return prompt("start", PromptSource.COMBAT_THREAD, NOW, "combatRoll_" + position + "_" + holder);
    }

    private AiTurnContext sellerContext(Player seller, String holder) {
        return test.contextFor(seller, Set.of(), NOW, roll(holder));
    }

    private static List<String> ids(AiDecision.Post post) {
        return post.buttons().stream().map(Button::getCustomId).toList();
    }

    private static AiPrompt offerPrompt(AiDecision.Post post, long created) {
        return prompt("offer", PromptSource.COMBAT_THREAD, created, ids(post), List.of());
    }

    private AiDecision.Post warFundingOffer() {
        return (AiDecision.Post)
                CombatNoteSale.offer(sellerContext(letnev, SPACE)).orElseThrow();
    }

    private Offer soldWarFunding() {
        Offer offer = new Offer(SaleNote.WAR_FUNDING, position, SPACE, 2, 1, "nekro", "nekro");
        CombatNoteSale.recordSale(test.game, letnev, test.nekro, offer, NOW);
        letnev.removePromissoryNote("war_funding");
        test.nekro.setPromissoryNote("war_funding");
        return offer;
    }

    // ---- War Funding ----

    @Test
    void offersWarFundingToTheActivePlayerOnceBothSidesRolled() {
        closeSpaceFight();
        bothRolledWithMisses();

        AiDecision.Post post = warFundingOffer();

        assertThat(ids(post))
                .containsExactly(
                        "FFCC_nekro_noteSaleBuy_wf_" + position + "_space_2_1_nekro_nekro",
                        "FFCC_nekro_noteSaleNo_wf_" + position + "_space_2_1_nekro_nekro");
        assertThat(post.text()).contains("War Funding").contains("1 trade good");
    }

    // Sold before the roll, the buyer could not use it at once and would keep it.
    @Test
    void doesNotOfferWarFundingBeforeTheRoll() {
        closeSpaceFight();

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    @Test
    void doesNotOfferWarFundingWhenTheActivePlayerHasNoMisses() {
        closeSpaceFight();
        rolled(1);

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    @Test
    void doesNotOfferWarFundingWhileOnlyOneSideHasRolled() {
        closeSpaceFight();
        bothRolledWithMisses();
        test.game.setStoredValue("combatRoundTrackersol" + position + SPACE, "0");

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    @Test
    void offersWarFundingOncePerCombat() {
        closeSpaceFight();
        bothRolledWithMisses();
        AiTurnContext context = sellerContext(letnev, SPACE);

        assertThat(CombatNoteSale.offer(context)).isPresent();
        assertThat(CombatNoteSale.offer(context)).isEmpty();
    }

    // LRR 94: players transact only with neighbours.
    @Test
    void doesNotOfferWarFundingToAPlayerWhoIsNotANeighbour() {
        test.units(tile, SPACE, test.nekro, UnitType.Dreadnought, 3);
        test.units(tile, SPACE, test.sol, UnitType.Dreadnought, 3);
        bothRolledWithMisses();

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    // LRR 94: one transaction with each neighbour per turn.
    @Test
    void doesNotOfferWarFundingOnceItTransactedWithTheBuyerThisTurn() {
        closeSpaceFight();
        bothRolledWithMisses();
        AiTurnContext context = sellerContext(letnev, SPACE);
        TradeRules.useTradeWindow(context, test.nekro);

        assertThat(CombatNoteSale.offer(context)).isEmpty();
    }

    // Six dreadnoughts against one fighter: rerolls change nothing, so the note is not worth offering.
    @Test
    void doesNotOfferWarFundingForASettledFight() {
        test.units(tile, SPACE, test.nekro, UnitType.Dreadnought, 6);
        test.units(tile, SPACE, test.sol, UnitType.Fighter, 1);
        nextDoor(letnev);
        bothRolledWithMisses();

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    @Test
    void doesNotOfferWarFundingWhenTheActivePlayerCannotPay() {
        closeSpaceFight();
        bothRolledWithMisses();
        test.nekro.setTg(0);

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    @Test
    void doesNotSellWarFundingIntoItsOwnFight() {
        test.units(tile, SPACE, letnev, UnitType.Dreadnought, 3);
        test.units(tile, SPACE, test.sol, UnitType.Dreadnought, 3);
        test.isActive(letnev, "action");
        bothRolledWithMisses();

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    // Letnev cares who wins a fight in a system where it holds a planet.
    @Test
    void doesNotSellWarFundingWhenItHasAPlanetInTheSystem() {
        closeSpaceFight();
        bothRolledWithMisses();
        letnev.addPlanet(LODOR);

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    // Helping a player two points from the goal win a fight is not something Letnev is indifferent to.
    @Test
    void doesNotSellWarFundingWhenAFighterIsCloseToWinning() {
        closeSpaceFight();
        bothRolledWithMisses();
        test.points(test.sol, 8);

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    @Test
    void cannotSellWarFundingItNoLongerHolds() {
        closeSpaceFight();
        bothRolledWithMisses();
        letnev.removePromissoryNote("war_funding");
        test.sol.setPromissoryNote("war_funding");

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    @Test
    void theActivePlayerBuysWarFundingForACloseFight() {
        closeSpaceFight();
        bothRolledWithMisses();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);

        Optional<AiDecision> decision = CombatNoteSale.answer(test.contextFor(test.nekro, Set.of(), NOW, offer));

        assertThat(AiTestGame.pressedId(decision.orElseThrow()))
                .isEqualTo("FFCC_nekro_noteSaleBuy_wf_" + position + "_space_2_1_nekro_nekro");
    }

    @Test
    void aBuyerWithoutTradeGoodsDeclines() {
        closeSpaceFight();
        bothRolledWithMisses();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);
        test.nekro.setTg(0);

        Optional<AiDecision> decision = CombatNoteSale.answer(test.contextFor(test.nekro, Set.of(), NOW, offer));

        assertThat(AiTestGame.pressedId(decision.orElseThrow())).contains("noteSaleNo_");
    }

    // The window closes when the next round is rolled: the misses on offer are gone.
    @Test
    void aBuyerDeclinesOnceTheNextRoundIsRolled() {
        closeSpaceFight();
        bothRolledWithMisses();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);
        test.game.setStoredValue("combatRoundTracker" + "nekro" + position + SPACE, "2");

        Optional<AiDecision> decision = CombatNoteSale.answer(test.contextFor(test.nekro, Set.of(), NOW, offer));

        assertThat(AiTestGame.pressedId(decision.orElseThrow())).contains("noteSaleNo_");
    }

    @Test
    void aBuyerDeclinesOnceItTransactedWithTheSellerThisTurn() {
        closeSpaceFight();
        bothRolledWithMisses();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);
        AiTurnContext buyer = test.contextFor(test.nekro, Set.of(), NOW, offer);
        TradeRules.useTradeWindow(buyer, letnev);

        assertThat(AiTestGame.pressedId(CombatNoteSale.answer(buyer).orElseThrow()))
                .contains("noteSaleNo_");
    }

    // A button left over from an earlier combat in the same system: another game round.
    @Test
    void aBuyerDeclinesAnOfferFromAnEarlierCombat() {
        closeSpaceFight();
        bothRolledWithMisses();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);
        test.game.setRound(3);

        Optional<AiDecision> decision = CombatNoteSale.answer(test.contextFor(test.nekro, Set.of(), NOW, offer));

        assertThat(AiTestGame.pressedId(decision.orElseThrow())).contains("noteSaleNo_");
    }

    @Test
    void doesNotAnswerAnOfferTwice() {
        closeSpaceFight();
        bothRolledWithMisses();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);
        AiDecision.Press press =
                (AiDecision.Press) CombatNoteSale.answer(test.contextFor(test.nekro, Set.of(), NOW, offer))
                        .orElseThrow();
        Set<String> pressed = Set.of(AiTurnContext.pressKey(press.prompt(), press.button()));

        assertThat(CombatNoteSale.answer(test.contextFor(test.nekro, pressed, NOW, offer)))
                .isEmpty();
    }

    // Holding stops the fighters assigning hits (and rolling on) before the buyer has had the chance to reroll.
    @Test
    void bothSidesHoldWhileTheOfferIsOpen() {
        closeSpaceFight();
        bothRolledWithMisses();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);

        assertThat(CombatNoteSale.holdRoll(test.contextFor(test.sol, Set.of(), NOW + 1_000L, offer)))
                .containsInstanceOf(AiDecision.Wait.class);
        assertThat(CombatNoteSale.holdRoll(test.contextFor(test.nekro, Set.of(), NOW + 1_000L, offer)))
                .containsInstanceOf(AiDecision.Wait.class);
        assertThat(CombatNoteSale.holdRoll(test.contextFor(letnev, Set.of(), NOW + 1_000L, offer)))
                .isEmpty();
    }

    @Test
    void stopsHoldingOnceTheOfferIsStale() {
        closeSpaceFight();
        bothRolledWithMisses();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);
        long later = NOW + CombatNoteSale.PATIENCE_MILLIS + 1_000L;

        assertThat(CombatNoteSale.holdRoll(test.contextFor(test.sol, Set.of(), later, offer)))
                .isEmpty();
    }

    // Once bought, the offer buttons are gone; the opponent still waits for the reroll before assigning hits.
    @Test
    void theOpponentWaitsForTheBuyerToPlayTheWarFundingItBought() {
        closeSpaceFight();
        bothRolledWithMisses();
        soldWarFunding();

        assertThat(CombatNoteSale.holdRoll(test.contextFor(test.sol, Set.of(), NOW + 1_000L)))
                .containsInstanceOf(AiDecision.Wait.class);
        assertThat(CombatNoteSale.holdRoll(test.contextFor(letnev, Set.of(), NOW + 1_000L)))
                .isEmpty();
        long later = NOW + CombatNoteSale.PATIENCE_MILLIS + 1_000L;
        assertThat(CombatNoteSale.holdRoll(test.contextFor(test.sol, Set.of(), later)))
                .isEmpty();
    }

    // Playing War Funding returns it to Letnev, which ends the hold.
    @Test
    void stopsWaitingOnceTheBoughtWarFundingIsPlayed() {
        closeSpaceFight();
        bothRolledWithMisses();
        soldWarFunding();
        test.nekro.removePromissoryNote("war_funding");
        letnev.setPromissoryNote("war_funding");

        assertThat(CombatNoteSale.holdRoll(test.contextFor(test.sol, Set.of(), NOW + 1_000L)))
                .isEmpty();
    }

    // An AI buyer plays the note it bought right away, in the same window.
    @Test
    void theBuyerPlaysTheWarFundingItBoughtAtOnce() {
        closeSpaceFight();
        bothRolledWithMisses();
        soldWarFunding();
        AiPrompt combat = prompt(
                "combat", PromptSource.COMBAT_THREAD, NOW, "combatRoll_" + position + "_" + SPACE, "resolveWarfunding");

        Optional<AiDecision> decision = CombatNotes.play(test.contextFor(test.nekro, Set.of(), NOW, combat));

        assertThat(AiTestGame.pressedId(decision.orElseThrow())).isEqualTo("resolveWarfunding");
    }

    // The sale used the turn's one transaction between the two: both sides remember it.
    @Test
    void aCompletedSaleUsesTheTradeWindowOfBothSides() {
        closeSpaceFight();
        bothRolledWithMisses();
        soldWarFunding();
        AiTurnContext seller = test.contextFor(letnev, Set.of(), NOW);
        AiTurnContext buyer = test.contextFor(test.nekro, Set.of(), NOW);
        AiTurnContext bystander = test.contextFor(test.sol, Set.of(), NOW);

        CombatNoteSale.observe(seller);
        CombatNoteSale.observe(buyer);
        CombatNoteSale.observe(bystander);

        assertThat(TradeRules.tradeWindowUsed(seller, test.nekro)).isTrue();
        assertThat(TradeRules.tradeWindowUsed(buyer, letnev)).isTrue();
        assertThat(TradeRules.tradeWindowUsed(bystander, letnev)).isFalse();
        assertThat(TradeRules.tradeWindowUsed(bystander, test.nekro)).isFalse();
    }

    @Test
    void aSaleFromAnEarlierTurnUsesNoWindow() {
        closeSpaceFight();
        bothRolledWithMisses();
        soldWarFunding();
        test.isActive(test.sol, "action");
        AiTurnContext seller = test.contextFor(letnev, Set.of(), NOW);

        CombatNoteSale.observe(seller);

        assertThat(TradeRules.tradeWindowUsed(seller, test.nekro)).isFalse();
    }

    // ---- Tekklar Legion ----

    private Player sardakkWithTekklar() {
        letnev.removePromissoryNote("war_funding");
        Player sardakk = test.addSeat(THIRD_ID, "sardakk", "red");
        sardakk.addOwnedPromissoryNoteByID("tekklar");
        sardakk.setPromissoryNote("tekklar");
        nextDoor(sardakk);
        return sardakk;
    }

    private void groundFight(int nekroInfantry, int solInfantry) {
        test.units(tile, LODOR, test.nekro, UnitType.Infantry, nekroInfantry);
        test.units(tile, LODOR, test.sol, UnitType.Infantry, solInfantry);
    }

    // Only the active player may transact (LRR 94), so the defender is never offered the note.
    @Test
    void offersTekklarLegionToTheActivePlayerAsAGroundCombatStarts() {
        Player sardakk = sardakkWithTekklar();
        groundFight(2, 2);

        AiDecision.Post post = (AiDecision.Post)
                CombatNoteSale.offer(sellerContext(sardakk, LODOR)).orElseThrow();

        assertThat(ids(post))
                .containsExactly(
                        "FFCC_nekro_noteSaleBuy_tk_" + position + "_lodor_2_0_nekro_nekro",
                        "FFCC_nekro_noteSaleNo_tk_" + position + "_lodor_2_0_nekro_nekro");
    }

    @Test
    void doesNotOfferTekklarLegionWhenTheActivePlayerIsNotInTheFight() {
        Player sardakk = sardakkWithTekklar();
        groundFight(2, 2);
        Player third = test.addSeat("200000000000000003", "hacan", "yellow");
        test.isActive(third, "action");

        assertThat(CombatNoteSale.offer(sellerContext(sardakk, LODOR))).isEmpty();
    }

    // The note is played "at the start of an invasion combat": once a round has been rolled it is too late.
    @Test
    void doesNotOfferTekklarLegionOnceTheCombatHasStarted() {
        Player sardakk = sardakkWithTekklar();
        groundFight(2, 2);
        test.game.setStoredValue("combatRoundTrackernekro" + position + LODOR, "1");
        test.game.setStoredValue("combatRoundTrackersol" + position + LODOR, "1");

        assertThat(CombatNoteSale.offer(sellerContext(sardakk, LODOR))).isEmpty();
    }

    @Test
    void doesNotOfferTekklarLegionInSpace() {
        Player sardakk = sardakkWithTekklar();
        closeSpaceFight();

        assertThat(CombatNoteSale.offer(sellerContext(sardakk, SPACE))).isEmpty();
    }

    @Test
    void aSideThatAlreadyOutnumbersTheDefendersDoesNotBuyTekklarLegion() {
        Player sardakk = sardakkWithTekklar();
        groundFight(2, 2);
        AiPrompt offer = offerPrompt(
                (AiDecision.Post)
                        CombatNoteSale.offer(sellerContext(sardakk, LODOR)).orElseThrow(),
                NOW);
        test.units(tile, LODOR, test.nekro, UnitType.Infantry, 5);

        Optional<AiDecision> decision = CombatNoteSale.answer(test.contextFor(test.nekro, Set.of(), NOW, offer));

        assertThat(AiTestGame.pressedId(decision.orElseThrow())).contains("noteSaleNo_");
    }

    @Test
    void theActivePlayerBuysTekklarLegionForAnEvenGroundCombat() {
        Player sardakk = sardakkWithTekklar();
        groundFight(2, 2);
        AiPrompt offer = offerPrompt(
                (AiDecision.Post)
                        CombatNoteSale.offer(sellerContext(sardakk, LODOR)).orElseThrow(),
                NOW);

        Optional<AiDecision> decision = CombatNoteSale.answer(test.contextFor(test.nekro, Set.of(), NOW, offer));

        assertThat(AiTestGame.pressedId(decision.orElseThrow()))
                .isEqualTo("FFCC_nekro_noteSaleBuy_tk_" + position + "_lodor_2_0_nekro_nekro");
    }

    // ---- button ids ----

    @Test
    void anOfferIdKeepsAPlanetNameWithUnderscores() {
        Offer offer = new Offer(SaleNote.TEKKLAR_LEGION, "401", "some_planet", 2, 0, "sol", "sol");

        assertThat(Offer.parse(CombatNoteSale.BUY_PREFIX + offer.suffix())).contains(offer);
        assertThat(Offer.parse(CombatNoteSale.BUY_PREFIX + "xx_401_space_2_0_sol_sol"))
                .isEmpty();
    }

    // Buttons posted before offers carried the game round and active player no longer parse.
    @Test
    void anOldOfferIdWithoutTheCombatInstanceDoesNotParse() {
        assertThat(Offer.parse(CombatNoteSale.BUY_PREFIX + "tk_401_lodor_0_sol"))
                .isEmpty();
    }

    @Test
    void offerIdsFitInADiscordCustomId() {
        Offer offer = new Offer(
                SaleNote.WAR_FUNDING, "1234", "averyverylongplanetname", 12, 15, "deepwrought", "deepwrought");

        assertThat(CombatNoteSale.buyId(offer)).hasSizeLessThanOrEqualTo(100);
        assertThat(CombatNoteSale.declineId(offer)).hasSizeLessThanOrEqualTo(100);
    }
}
