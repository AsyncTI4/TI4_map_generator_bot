package ti4.ai.component;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.HOME;
import static ti4.ai.AiTestGame.NOW;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiSeats;
import ti4.ai.AiTestGame;
import ti4.ai.firmament.VosHollow;
import ti4.ai.mahact.JaeMirKan;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.tactical.CombatRules;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// When each combat hero or agent is worth spending, and which unit or hit it is spent on.
class HeroAndAgentChoicesTest extends BaseTi4Test {

    private static final String SEAT = "7100000555555555";
    private static final String SPACE = "space";

    private AiTestGame test;
    private Tile lodor;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        lodor = test.place("26", HOME);
        test.game.setActiveSystem(HOME);
    }

    private Player seat(String faction, String... unlockedHeroes) {
        Player seat = test.addSeat(SEAT, faction, "red");
        seat.setAbilities(new HashSet<>(Mapper.getFaction(faction).getAbilities()));
        Mapper.getFaction(faction).getLeaders().forEach(seat::addLeader);
        Stream.of(unlockedHeroes)
                .forEach(hero -> seat.getLeader(hero).orElseThrow().setLocked(false));
        test.isActive(seat, "action");
        return seat;
    }

    private static AiPrompt thread(String id, long created, String... handlers) {
        return AiTestGame.prompt(id, PromptSource.COMBAT_THREAD, created, handlers);
    }

    private static AiPrompt combat(Player seat, String... handlers) {
        return thread("combat", NOW, owned(seat, handlers));
    }

    private static String[] owned(Player seat, String... handlers) {
        return Arrays.stream(handlers)
                .map(handler -> "FFCC_" + seat.getFaction() + "_" + handler)
                .toArray(String[]::new);
    }

    private Optional<String> choose(Player seat, AiPrompt... prompts) {
        return FactionKits.choose(test.contextFor(seat, Set.of(), NOW, prompts))
                .map(AiTestGame::pressedId)
                .map(id -> id.replace("FFCC_" + seat.getFaction() + "_", ""));
    }

    private void remove(Player owner, UnitType type, int count) {
        lodor.getSpaceUnitHolder().removeUnit(Units.getUnitKey(type, owner.getColorID()), count);
    }

    @Test
    void bastionAnswersALostUnitWithDameBriarButNeverAnUntouchedFleet() {
        Player bastion = seat("bastion");
        test.units(lodor, SPACE, bastion, UnitType.Cruiser, 2);
        AiPrompt agent = combat(bastion, "getAgentSelection_bastionagent");

        assertThat(choose(bastion, agent)).isEmpty();

        remove(bastion, UnitType.Cruiser, 1);
        assertThat(choose(bastion, agent)).contains("getAgentSelection_bastionagent");
    }

    // A ship that retreats is still on the board, so it is not a loss.
    @Test
    void aRetreatIsNotALoss() {
        Player bastion = seat("bastion");
        test.units(lodor, SPACE, bastion, UnitType.Cruiser, 2);
        AiPrompt agent = combat(bastion, "getAgentSelection_bastionagent");
        choose(bastion, agent);

        remove(bastion, UnitType.Cruiser, 1);
        test.units(test.place("27", AiTestGame.neighbourOf(HOME)), SPACE, bastion, UnitType.Cruiser, 1);

        assertThat(choose(bastion, agent)).isEmpty();
    }

    // Phoenix Standard: at the end of a combat, one unit that took part is galvanized. The bot's reminder comes when
    // the
    // combat starts, so the button waits until the enemy is gone, however long the fight takes, and is used once.
    @Test
    void bastionGalvanizesOnceTheCombatIsOver() {
        Player bastion = seat("bastion");
        test.units(lodor, SPACE, bastion, UnitType.Cruiser, 2);
        test.units(lodor, SPACE, test.sol, UnitType.Destroyer, 1);
        String offer = "phoenixStandard_" + HOME + "_space";
        AiPrompt reminder = AiTestGame.prompt("reminder", PromptSource.AI_THREAD, NOW, owned(bastion, offer));

        assertThat(choose(bastion, reminder)).isEmpty();

        remove(test.sol, UnitType.Destroyer, 1);
        long anHourLater = NOW + 3_600_000L;
        assertThat(FactionKits.choose(test.contextFor(bastion, Set.of(), anHourLater, reminder))
                        .map(AiTestGame::pressedId))
                .contains("FFCC_bastion_" + offer);
        AiPrompt again = AiTestGame.prompt("again", PromptSource.AI_THREAD, NOW, owned(bastion, offer));
        assertThat(choose(bastion, again)).isEmpty();
    }

    // Only seven galvanize tokens exist.
    @Test
    void bastionDoesNotGalvanizeAnEighthUnit() {
        Player bastion = seat("bastion");
        test.units(lodor, SPACE, bastion, UnitType.Fighter, 9);
        lodor.getSpaceUnitHolder().addGalvanizedUnit(Units.getUnitKey(UnitType.Fighter, bastion.getColorID()), 7);

        assertThat(choose(bastion, combat(bastion, "phoenixStandard_" + HOME + "_space")))
                .isEmpty();
    }

    // Homesick Phantom holds ships until a space combat. A new cruiser is stored when another ship stays behind.
    @Test
    void crimsonStoresNewWarshipsButLeavesAShipBehind() {
        Player crimson = seat("crimson", "crimsonhero");
        String store = "cloakedFleets_" + HOME + "_ca";
        test.units(lodor, SPACE, crimson, UnitType.Cruiser, 1);
        assertThat(choose(crimson, AiTestGame.prompt("a", PromptSource.AI_THREAD, NOW, store, "deleteButtons")))
                .contains("deleteButtons");

        test.units(lodor, SPACE, crimson, UnitType.Cruiser, 1);
        assertThat(choose(crimson, AiTestGame.prompt("b", PromptSource.AI_THREAD, NOW, store, "deleteButtons")))
                .contains(store);
        assertThat(choose(
                        crimson,
                        AiTestGame.prompt(
                                "c", PromptSource.AI_THREAD, NOW, "cloakedFleets_" + HOME + "_cv", "deleteButtons")))
                .contains("deleteButtons");
    }

    // The stored fleet joins one battle only, so it waits for a fight it can turn.
    @Test
    void crimsonReleasesTheStoredShipsOnlyWhereTheyTurnTheBattle() {
        Player crimson = seat("crimson", "crimsonhero");
        crimson.getNombox().addUnit(Units.getUnitKey(UnitType.Dreadnought, crimson.getColorID()), 2);
        test.units(lodor, SPACE, crimson, UnitType.Cruiser, 1);
        test.units(lodor, SPACE, test.sol, UnitType.Dreadnought, 1);
        String release = "purgeRedCreussHero_" + HOME;
        assertThat(choose(crimson, combat(crimson, release))).contains(release);

        remove(test.sol, UnitType.Dreadnought, 1);
        test.units(lodor, SPACE, test.sol, UnitType.Fighter, 1);
        test.units(lodor, SPACE, crimson, UnitType.Cruiser, 3);
        assertThat(choose(crimson, combat(crimson, release))).isEmpty();
    }

    // The bot offers this wash at the start of a turn, and an unanswered offer once ran into the turn timeout. Both
    // sides must agree, so the AI only presses it for another AI seat.
    @Test
    void crimsonWashesWithAnotherAiSeatThatGainsAboutAsMuch() {
        Player crimson = seat("crimson");
        crimson.setCommodities(2);
        Player partner = test.addSeat(AiSeats.ID_PREFIX + "123456789", "hacan", "green");
        partner.setCommodities(3);
        String wash = "FFCC_crimson_redCreussWashFull_" + partner.getUserID();
        assertThat(choose(crimson, AiTestGame.prompt("even", PromptSource.PUBLIC, NOW, wash, "deleteButtons")))
                .contains(wash.replace("FFCC_crimson_", ""));

        partner.setCommodities(5);
        assertThat(choose(crimson, AiTestGame.prompt("lopsided", PromptSource.PUBLIC, NOW, wash, "deleteButtons")))
                .contains("deleteButtons");

        String human = "FFCC_crimson_redCreussWashFull_"
                + test.game.addPlayer("human", "human").getUserID();
        assertThat(choose(crimson, AiTestGame.prompt("human", PromptSource.PUBLIC, NOW, human, "deleteButtons")))
                .contains("deleteButtons");
    }

    // Agency Supply Network: a second production in another system. The system the action is in has already produced.
    @Test
    void keleresProducesAgainOnlyInAnotherSystem() {
        Player keleres = seat("keleresm");
        keleres.addTech("asn");
        keleres.setTg(10);
        String here = "asnStep2_" + HOME + "_tacticalAction";
        assertThat(choose(keleres, AiTestGame.prompt("a", PromptSource.AI_THREAD, NOW, here, "deleteButtons")))
                .contains("deleteButtons");

        String beside = AiTestGame.neighbourOf(HOME);
        Tile quann = test.place("25", beside);
        keleres.addPlanet("quann");
        test.units(quann, "quann", keleres, UnitType.Spacedock, 1);
        String there = "asnStep2_" + beside + "_tacticalAction";
        assertThat(choose(keleres, AiTestGame.prompt("b", PromptSource.AI_THREAD, NOW, here, there, "deleteButtons")))
                .contains(there);
    }

    @Test
    void bastionPurgesLyraKeenOnlyAgainstAFleetWorthTheHero() {
        Player bastion = seat("bastion", "bastionhero");
        test.units(lodor, SPACE, bastion, UnitType.Dreadnought, 1);
        lodor.getSpaceUnitHolder().addGalvanizedUnit(Units.getUnitKey(UnitType.Dreadnought, bastion.getColorID()), 1);
        test.units(lodor, SPACE, test.sol, UnitType.Destroyer, 1);
        AiPrompt hero = combat(bastion, "purgeBastionHero_" + HOME);
        choose(bastion, hero);

        remove(bastion, UnitType.Dreadnought, 1);
        assertThat(choose(bastion, hero)).isEmpty();

        test.units(lodor, SPACE, test.sol, UnitType.Dreadnought, 4);
        assertThat(choose(bastion, hero)).contains("purgeBastionHero_" + HOME);
        String own = "courageousFire_dreadnought_5_bastionhero";
        assertThat(choose(bastion, thread("roll", NOW, owned(bastion, "courageousFire_fighter_9_bastionhero", own))))
                .contains(own);
    }

    @Test
    void tellurianCancelsAHitThatWouldSinkARealShip() {
        Player titans = seat("titans");
        test.units(lodor, SPACE, titans, UnitType.Fighter, 2);
        test.units(lodor, SPACE, titans, UnitType.Cruiser, 2);
        test.units(lodor, SPACE, test.sol, UnitType.Fighter, 1);
        AiPrompt start = combat(titans, "exhaustAgent_titansagent");

        assertThat(choose(titans, start, hits(titans, 1))).isEmpty();
        assertThat(choose(titans, start, hits(titans, 3))).contains("exhaustAgent_titansagent");
        assertThat(choose(titans, start, hits(titans, 3))).contains("cancelSpaceHits_" + HOME + "_3");
        assertThat(choose(titans, hits(titans, 2))).isEmpty();
    }

    private static AiPrompt hits(Player seat, int hits) {
        String assign = "FFCC_" + seat.getFaction() + "_autoAssignSpaceHits_" + HOME + "_" + hits;
        return thread("hits" + hits, NOW, assign, "cancelSpaceHits_" + HOME + "_" + hits);
    }

    @Test
    void theThundarianVoidsARoundOnlyTheEnemyHitIn() {
        Player nomad = seat("nomad");
        test.units(lodor, SPACE, nomad, UnitType.Dreadnought, 2);
        lodor.getSpaceUnitHolder().addDamagedUnit(Units.getUnitKey(UnitType.Dreadnought, nomad.getColorID()), 2);
        test.units(lodor, SPACE, test.sol, UnitType.Cruiser, 3);
        AiPrompt agent = combat(nomad, "exhaustAgent_nomadagentthundarian");
        assertThat(choose(nomad, agent)).isEmpty();

        rolled(nomad, 1);
        rolled(test.sol, 1);
        AiPrompt taken = hits(nomad, 2);
        assertThat(choose(nomad, agent, taken)).contains("exhaustAgent_nomadagentthundarian");

        // Nobody assigns the voided hits afterwards.
        nomad.getLeader("nomadagentthundarian").orElseThrow().setExhausted(true);
        assertThat(CombatRules.next(test.contextFor(nomad, Set.of(), NOW, taken)))
                .isEmpty();
    }

    @Test
    void theThundarianKeepsARoundTheEnemyHasAlreadyPaidFor() {
        Player nomad = seat("nomad");
        test.units(lodor, SPACE, nomad, UnitType.Cruiser, 2);
        test.units(lodor, SPACE, test.sol, UnitType.Cruiser, 3);
        AiPrompt agent = combat(nomad, "exhaustAgent_nomadagentthundarian");
        choose(nomad, agent);

        rolled(nomad, 1);
        rolled(test.sol, 1);
        remove(test.sol, UnitType.Cruiser, 1);

        assertThat(choose(nomad, agent, hits(nomad, 2))).isEmpty();
    }

    private void rolled(Player player, int round) {
        test.game.setStoredValue("combatRoundTracker" + player.getFaction() + HOME + SPACE, String.valueOf(round));
    }

    @Test
    void vosHollowMakesAnAiOpponentDestroyTheSameShip() {
        Player obsidian = seat("obsidian");
        Player enemy = test.nekro;
        test.units(lodor, SPACE, obsidian, UnitType.Dreadnought, 2);
        test.units(lodor, SPACE, enemy, UnitType.Dreadnought, 1);
        AiPrompt agent = combat(obsidian, "getAgentSelection_obsidianagent");
        assertThat(choose(obsidian, agent)).isEmpty();

        remove(obsidian, UnitType.Dreadnought, 1);
        assertThat(choose(obsidian, agent)).contains("getAgentSelection_obsidianagent");
        assertThat(choose(obsidian, thread("who", NOW, owned(obsidian, "exhaustAgent_obsidianagent_obsidian"))))
                .contains("exhaustAgent_obsidianagent_obsidian");

        AiPrompt start = thread("start", NOW, "getDamageButtons_" + HOME + "_spacecombat");
        assertThat(obeys(enemy, start)).contains("getDamageButtons_" + HOME + "_spacecombat");
        String ship = "FFCC_nekro_assignHits_" + HOME + "_1_dn_" + enemy.getColorID();
        String fighter = "FFCC_nekro_assignHits_" + HOME + "_1_ff_" + enemy.getColorID();
        AiPrompt losses = thread("losses", NOW, fighter, ship, "deleteButtons");
        assertThat(obeys(enemy, start, losses)).contains(ship);
        assertThat(obeys(enemy, start, losses)).contains("deleteButtons");
        assertThat(obeys(enemy, start, losses)).isEmpty();
    }

    private Optional<String> obeys(Player seat, AiPrompt... prompts) {
        return VosHollow.obey(test.contextFor(seat, Set.of(), NOW, prompts)).map(AiTestGame::pressedId);
    }

    @Test
    void mahactRemovesTheTokenThatReopensTheLeast() {
        Player mahact = seat("mahact");
        test.units(lodor, SPACE, test.sol, UnitType.Dreadnought, 3);
        String far = "319";
        test.place("27", far);
        String busy = "removeCCFromBoard_mahactAgentsol_" + HOME;
        String empty = "removeCCFromBoard_mahactAgentsol_" + far;

        assertThat(choose(mahact, combat(mahact, busy, empty))).contains(empty);
    }

    @Test
    void mahactFollowsWithItsAgentOnlyWhileItIsReady() {
        Player mahact = seat("mahact");
        AiPrompt follow =
                AiTestGame.prompt("follow", PromptSource.AI_THREAD, NOW, "FFCC_mahact_exhaustAgent_mahactagent_7");
        assertThat(JaeMirKan.playButton(test.contextFor(mahact, Set.of(), NOW, follow), 7))
                .isPresent();
        assertThat(JaeMirKan.playButton(test.contextFor(mahact, Set.of(), NOW, follow), 2))
                .isEmpty();

        mahact.getLeader("mahactagent").orElseThrow().setExhausted(true);
        assertThat(JaeMirKan.playButton(test.contextFor(mahact, Set.of(), NOW, follow), 7))
                .isEmpty();
    }

    @Test
    void mercerNeverStripsAPlanetOfItsLastGroundForce() {
        Player nomad = seat("nomad");
        nomad.addPlanet("lodor");
        Tile other = test.place("27", AiTestGame.neighbourOf(HOME));
        nomad.addPlanet("newalbion");
        test.units(other, "newalbion", nomad, UnitType.Infantry, 1);

        String move = "mercerMove_lodor_" + other.getPosition() + "_newalbion_infantry";
        String done = "deleteButtons";
        AiPrompt offer = AiTestGame.prompt("mercer", PromptSource.PUBLIC, NOW, "FFCC_nomad_" + move, done);
        assertThat(choose(nomad, offer)).contains(done);
    }

    @Test
    void combatLossesAreEmptyBeforeAnyShot() {
        Player titans = seat("titans");
        test.units(lodor, SPACE, titans, UnitType.Cruiser, 1);

        assertThat(CombatLosses.units(test.contextFor(titans, Set.of(), NOW))).isEmpty();
        assertThat(List.copyOf(CombatLosses.galvanizedUnits(test.contextFor(titans, Set.of(), NOW))
                        .keySet()))
                .isEmpty();
    }

    // The control half of an A/B run plays without these leaders, everything else unchanged.
    @Test
    void aControlSeatKeepsTheLeadersUnused() {
        Player bastion = seat("bastion");
        AiExperiments.disable(bastion, Set.of(Experiment.KIT_LEADERS));
        test.units(lodor, SPACE, bastion, UnitType.Cruiser, 2);
        AiPrompt agent = combat(bastion, "getAgentSelection_bastionagent");
        choose(bastion, agent);
        remove(bastion, UnitType.Cruiser, 1);

        assertThat(choose(bastion, agent)).isEmpty();
    }

    @Test
    void aControlMahactFollowsWithoutItsAgent() {
        Player mahact = seat("mahact");
        AiExperiments.disable(mahact, Set.of(Experiment.KIT_LEADERS));
        AiPrompt follow =
                AiTestGame.prompt("follow", PromptSource.AI_THREAD, NOW, "FFCC_mahact_exhaustAgent_mahactagent_7");

        assertThat(JaeMirKan.playButton(test.contextFor(mahact, Set.of(), NOW, follow), 7))
                .isEmpty();
    }
}
