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
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// The table sells War Funding (Letnev) and Tekklar Legion (Sardakk) only in the window where the buyer uses it at once:
// the owner, who is not in the combat and does not care who wins it, offers the note for 1 trade good. War Funding
// goes to the active player as a space combat round starts; Tekklar Legion to either side as a ground combat starts.
// Outside that window the owner keeps the note, so nobody sits on it all game.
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

    private void closeSpaceFight() {
        test.units(tile, SPACE, test.nekro, UnitType.Dreadnought, 3);
        test.units(tile, SPACE, test.sol, UnitType.Dreadnought, 3);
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

    // ---- War Funding ----

    @Test
    void offersWarFundingToTheActivePlayerOnly() {
        closeSpaceFight();

        AiDecision.Post post = warFundingOffer();

        assertThat(ids(post))
                .containsExactly(
                        "FFCC_nekro_noteSaleBuy_wf_" + position + "_space_0_nekro",
                        "FFCC_nekro_noteSaleNo_wf_" + position + "_space_0_nekro");
        assertThat(post.text()).contains("War Funding").contains("1 trade good");
    }

    @Test
    void offersWarFundingOncePerCombat() {
        closeSpaceFight();
        AiTurnContext context = sellerContext(letnev, SPACE);

        assertThat(CombatNoteSale.offer(context)).isPresent();
        assertThat(CombatNoteSale.offer(context)).isEmpty();
    }

    // Six dreadnoughts against one fighter: rerolls change nothing, so the note is not worth offering.
    @Test
    void doesNotOfferWarFundingForASettledFight() {
        test.units(tile, SPACE, test.nekro, UnitType.Dreadnought, 6);
        test.units(tile, SPACE, test.sol, UnitType.Fighter, 1);

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    @Test
    void doesNotOfferWarFundingWhenTheActivePlayerCannotPay() {
        closeSpaceFight();
        test.nekro.setTg(0);

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    @Test
    void doesNotSellWarFundingIntoItsOwnFight() {
        test.units(tile, SPACE, letnev, UnitType.Dreadnought, 3);
        test.units(tile, SPACE, test.sol, UnitType.Dreadnought, 3);
        test.isActive(letnev, "action");

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    // Letnev cares who wins a fight in a system where it holds a planet.
    @Test
    void doesNotSellWarFundingWhenItHasAPlanetInTheSystem() {
        closeSpaceFight();
        letnev.addPlanet(LODOR);

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    // Helping a player two points from the goal win a fight is not something Letnev is indifferent to.
    @Test
    void doesNotSellWarFundingWhenAFighterIsCloseToWinning() {
        closeSpaceFight();
        test.points(test.sol, 8);

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    @Test
    void cannotSellWarFundingItNoLongerHolds() {
        closeSpaceFight();
        letnev.removePromissoryNote("war_funding");
        test.sol.setPromissoryNote("war_funding");

        assertThat(CombatNoteSale.offer(sellerContext(letnev, SPACE))).isEmpty();
    }

    @Test
    void theActivePlayerBuysWarFundingForACloseFight() {
        closeSpaceFight();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);

        Optional<AiDecision> decision = CombatNoteSale.answer(test.contextFor(test.nekro, Set.of(), NOW, offer));

        assertThat(AiTestGame.pressedId(decision.orElseThrow()))
                .isEqualTo("FFCC_nekro_noteSaleBuy_wf_" + position + "_space_0_nekro");
    }

    @Test
    void aBuyerWithoutTradeGoodsDeclines() {
        closeSpaceFight();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);
        test.nekro.setTg(0);

        Optional<AiDecision> decision = CombatNoteSale.answer(test.contextFor(test.nekro, Set.of(), NOW, offer));

        assertThat(AiTestGame.pressedId(decision.orElseThrow())).contains("noteSaleNo_");
    }

    @Test
    void aBuyerDeclinesOnceItHasRolled() {
        closeSpaceFight();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);
        test.game.setStoredValue("combatRoundTracker" + "nekro" + position + SPACE, "1");

        Optional<AiDecision> decision = CombatNoteSale.answer(test.contextFor(test.nekro, Set.of(), NOW, offer));

        assertThat(AiTestGame.pressedId(decision.orElseThrow())).contains("noteSaleNo_");
    }

    @Test
    void doesNotAnswerAnOfferTwice() {
        closeSpaceFight();
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);
        AiDecision.Press press =
                (AiDecision.Press) CombatNoteSale.answer(test.contextFor(test.nekro, Set.of(), NOW, offer))
                        .orElseThrow();
        Set<String> pressed = Set.of(AiTurnContext.pressKey(press.prompt(), press.button()));

        assertThat(CombatNoteSale.answer(test.contextFor(test.nekro, pressed, NOW, offer)))
                .isEmpty();
    }

    @Test
    void bothSidesHoldTheirRollWhileTheOfferIsOpen() {
        closeSpaceFight();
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
        AiPrompt offer = offerPrompt(warFundingOffer(), NOW);
        long later = NOW + CombatNoteSale.PATIENCE_MILLIS + 1_000L;

        assertThat(CombatNoteSale.holdRoll(test.contextFor(test.sol, Set.of(), later, offer)))
                .isEmpty();
    }

    // ---- Tekklar Legion ----

    private Player sardakkWithTekklar() {
        letnev.removePromissoryNote("war_funding");
        Player sardakk = test.addSeat(THIRD_ID, "sardakk", "red");
        sardakk.addOwnedPromissoryNoteByID("tekklar");
        sardakk.setPromissoryNote("tekklar");
        return sardakk;
    }

    private void groundFight(int nekroInfantry, int solInfantry) {
        test.units(tile, LODOR, test.nekro, UnitType.Infantry, nekroInfantry);
        test.units(tile, LODOR, test.sol, UnitType.Infantry, solInfantry);
    }

    @Test
    void offersTekklarLegionToBothSidesAsAGroundCombatStarts() {
        Player sardakk = sardakkWithTekklar();
        groundFight(2, 2);

        AiDecision.Post post = (AiDecision.Post)
                CombatNoteSale.offer(sellerContext(sardakk, LODOR)).orElseThrow();

        assertThat(ids(post))
                .containsExactly(
                        "FFCC_nekro_noteSaleBuy_tk_" + position + "_lodor_0_nekro",
                        "FFCC_nekro_noteSaleNo_tk_" + position + "_lodor_0_nekro",
                        "FFCC_sol_noteSaleBuy_tk_" + position + "_lodor_0_sol",
                        "FFCC_sol_noteSaleNo_tk_" + position + "_lodor_0_sol");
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
    void aDefenderInAnEvenGroundCombatBuysTekklarLegion() {
        Player sardakk = sardakkWithTekklar();
        groundFight(2, 2);
        AiPrompt offer = offerPrompt(
                (AiDecision.Post)
                        CombatNoteSale.offer(sellerContext(sardakk, LODOR)).orElseThrow(),
                NOW);

        Optional<AiDecision> decision = CombatNoteSale.answer(test.contextFor(test.sol, Set.of(), NOW, offer));

        assertThat(AiTestGame.pressedId(decision.orElseThrow()))
                .isEqualTo("FFCC_sol_noteSaleBuy_tk_" + position + "_lodor_0_sol");
    }

    // ---- button ids ----

    @Test
    void anOfferIdKeepsAPlanetNameWithUnderscores() {
        Offer offer = new Offer(SaleNote.TEKKLAR_LEGION, "401", "some_planet", 0, "sol");

        assertThat(Offer.parse(CombatNoteSale.BUY_PREFIX + offer.suffix())).contains(offer);
        assertThat(Offer.parse(CombatNoteSale.BUY_PREFIX + "xx_401_space_0_sol"))
                .isEmpty();
    }

    @Test
    void offerIdsFitInADiscordCustomId() {
        Offer offer = new Offer(SaleNote.WAR_FUNDING, "401", "space", 3, "keleresm");

        assertThat(CombatNoteSale.buyId(offer)).hasSizeLessThanOrEqualTo(100);
    }
}
