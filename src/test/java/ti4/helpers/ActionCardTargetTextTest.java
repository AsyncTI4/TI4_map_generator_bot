package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the action card resolution prompts of ActionCardHelper (1-6b). Each expected value is the text the old
 * code built: introMsg = rep + ", " + introBody, followed by String.format(targetMsg, target).
 */
class ActionCardTargetTextTest extends BaseTi4Test {

    private static final String REP = "<@123> (red)";
    private static final String CARD = "Plague";
    private static final String OLD_TARGET =
            " A reminder that you should declare which %s you are targeting now, before other players choose whether they will Sabo.";
    private static final String OLD_TARGET_WITH_PLAYER =
            ", a reminder that you should declare which %s you are targeting now, before other players choose whether they will Sabo.";

    private static final Map<String, String> TARGETS = Map.ofEntries(
            Map.entry("technology", "technology"),
            Map.entry("planet", "planet"),
            Map.entry("planets", "planets"),
            Map.entry("player", "player"),
            Map.entry("systemAndPlayer", "system and player"),
            Map.entry("system", "system"),
            Map.entry("ship", "ship"),
            Map.entry("ships", "ships"),
            Map.entry("infantry", "infantry"),
            Map.entry("groundForces", "ground forces"),
            Map.entry("spaceDock", "space dock"),
            Map.entry("law", "law"),
            Map.entry(
                    "returnedTechnology",
                    "technology you are returning (but not which technology you are researching)"));

    private static final Map<String, String> TARGETS_WITH_PLAYER = Map.of(
            "system", "system",
            "shipIfMultiple", "ship (if multiple)",
            "planetIfMultiple", "planet (if multiple)",
            "groundForces", "ground forces");

    @Test
    void introMatchesOldConcatenation() {
        for (boolean sabo : new boolean[] {false, true}) {
            String oldBody =
                    (sabo ? "after checking for Sabos, " : "") + "please use buttons to resolve _" + CARD + "_.";
            assertThat(en(intro("ac.target.intro", sabo).with("player", Arg.raw(REP))))
                    .isEqualTo(REP + ", " + oldBody);
            assertThat(en(intro("ac.target.introBody", sabo))).isEqualTo(oldBody);
        }
    }

    @Test
    void declareMatchesOldTargetMessage() {
        TARGETS.forEach((selector, noun) -> assertThat(
                        " " + en(Msg.of("ac.target.declare").with("target", selector)))
                .isEqualTo(String.format(OLD_TARGET, noun)));
    }

    @Test
    void declareWithPlayerMatchesOldTargetMessage() {
        TARGETS_WITH_PLAYER.forEach((selector, noun) -> assertThat(en(Msg.of("ac.target.declareWithPlayer")
                        .with("player", Arg.raw(REP))
                        .with("target", selector)))
                .isEqualTo(REP + String.format(OLD_TARGET_WITH_PLAYER, noun)));
    }

    @Test
    void reminderSentencesMatch() {
        assertThat(" " + en(Msg.of("ac.target.researching")))
                .isEqualTo(
                        " A reminder that since you are researching,"
                                + " you need not declare what technology you will get until after other players have chosen whether they will Sabo.");
        assertThat(en(Msg.of("ac.target.declareRetreat")))
                .isEqualTo(
                        "A reminder that you should declare which system you are retreating to now, before other players choose whether they will Sabo.");
        assertThat(" " + en(Msg.of("ac.target.infiltrateWarning")))
                .isEqualTo(" Warning, this will not work if the player has already removed their structures.");
        assertThat("\n" + en(Msg.of("ac.target.declareGls")))
                .isEqualTo(
                        "\n-# Make sure to declare _Graviton Laser System_, should you so wish, before pressing this button.");
        assertThat("\n" + en(Msg.of("ac.target.lash")))
                .isEqualTo(
                        "\nJust tell the opponent what unit to destroy. They can use the assign hits button to do so.");
        assertThat(en(Msg.of("ac.target.noActiveSystem")))
                .isEqualTo("The active system is currently non-existent, so this card cannot be automated.");
        assertThat(en(Msg.of("ac.target.diplomaticPressure")))
                .isEqualTo(
                        "Please resolve _Diplomatic Pressure_ now. If any Sabo occurs, they will be able to ignore the buttons they are offered.");
    }

    @Test
    void playerRemindersMatch() {
        assertThat(withRep("ac.target.declareBribery"))
                .isEqualTo(
                        REP
                                + ", a reminder that you should declare how many trade goods you are spending now, before other players choose whether they will Sabo.");
        assertThat(withRep("ac.target.declareInvestments"))
                .isEqualTo(
                        REP
                                + ", a reminder that you should declare how you are distributing the trade goods now, before other players choose whether they will Sabo.");
        assertThat(withRep("ac.target.chooseStrategyCard"))
                .isEqualTo(REP + " Use buttons to choose which strategy card will be the target of your AC.");
        assertThat(withRep("ac.target.archaeologicalExpedition"))
                .isEqualTo(
                        REP
                                + ", after checking for Sabos, please use buttons to explore a planet type thrice and gain any fragments.");
    }

    @Test
    void buttonLabelsMatch() {
        assertThat(en(Msg.of("common.resolve.button").with("card", Arg.raw(CARD))))
                .isEqualTo("Resolve " + CARD);
        assertThat(en(Msg.of("ac.resolve.anyone.button").with("card", Arg.raw(CARD))))
                .isEqualTo("Resolve " + CARD + " (Anyone can press this)");
        assertThat(en(Msg.of("ac.resolve.strategyCard.button")
                        .with("number", "7")
                        .with("name", Arg.raw("Technology"))))
                .isEqualTo("7 Technology");
        assertThat(en(Msg.of("common.exhaustGravitonLaserSystem.button"))).isEqualTo("Exhaust Graviton Laser System");
        assertThat(en(Msg.of("ac.resolve.infantryEveryPlanet.button"))).isEqualTo("1 Infantry On Every Planet");
        assertThat(en(Msg.of("ac.resolve.fighterEveryShip.button"))).isEqualTo("1 Fighter With Every Ship");
        assertThat(en(Msg.of("ac.resolve.manipulate.button"))).isEqualTo("Resolve Manipulate");
        assertThat(en(Msg.of("common.discard1Ability.button"))).isEqualTo("Discard 1 Ability");
        assertThat(en(Msg.of("ac.resolve.drawGenome.button"))).isEqualTo("Draw 1 Genome (Agent)");
        assertThat(en(Msg.of("common.initiateAbilitySplice.button"))).isEqualTo("Initiate Ability Splice");
        assertThat(en(Msg.of("ac.resolve.spliceGenome.button"))).isEqualTo("Initiate Genome (Agent) Splice");
        assertThat(en(Msg.of("common.initiateUnitUpgradeSplice.button"))).isEqualTo("Initiate Unit Upgrade Splice");
        assertThat(en(Msg.of("ac.resolve.liftToken.button"))).isEqualTo("Lift a Command Token");
        assertThat(en(Msg.of("ac.resolve.placeToken.button"))).isEqualTo("Place a Command Token");
        assertThat(en(Msg.of("common.convert1CommodityTradeGood.button")))
                .isEqualTo("Convert 1 Commodity to Trade Good");
        assertThat(en(Msg.of("common.gain1Commodity.button"))).isEqualTo("Gain 1 Commodity");
        assertThat(en(Msg.of("common.drawParadigm.button"))).isEqualTo("Draw Paradigm");
        assertThat(en(Msg.of("ac.resolve.revealAgenda.button"))).isEqualTo("Reveal next Agenda");
    }

    private static Msg intro(String key, boolean sabo) {
        return Msg.of(key).with("sabo", sabo ? "yes" : "no").with("card", Arg.raw(CARD));
    }

    private static String withRep(String key) {
        return en(Msg.of(key).with("player", Arg.raw(REP)));
    }

    private static String en(Msg msg) {
        return Texts.getBean().build(msg, SupportedLanguage.EN);
    }
}
