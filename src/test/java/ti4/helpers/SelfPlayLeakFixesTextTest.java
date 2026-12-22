package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ti4.i18n.Arg;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.emoji.MiscEmojis;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the English texts a Russian self-play leak sweep found, written as the old English expressions.
 * Each Russian row must also render without falling back to English.
 */
class SelfPlayLeakFixesTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    private static String ru(Msg msg) {
        return msg.build(SupportedLanguage.RU);
    }

    private static void assertBoth(Msg msg, String oldEnglish) {
        assertThat(en(msg)).isEqualTo(oldEnglish);
        assertThat(ru(msg)).isNotEqualTo(oldEnglish).doesNotContain("{");
    }

    @Test
    void agentUseLabel() {
        assertBoth(
                Msg.of("common.agent.use.button")
                        .with("clever", "no")
                        .with("agent", Arg.raw("Nekro Agent"))
                        .with("planet", "none"),
                "Use Nekro Agent");
        assertBoth(
                Msg.of("common.agent.use.button")
                        .with("clever", "yes")
                        .with("agent", Arg.raw("N'orr Agent"))
                        .with("planet", Arg.raw("Lodor")),
                "Use Clever Clever N'orr Agent on Lodor");
        assertThat(ru(Msg.of("common.agent.use.button")
                        .with("clever", "no")
                        .with("agent", Arg.model(ModelType.LEADER, "sardakkagent"))
                        .with("planet", Arg.model(ModelType.PLANET, "lodor"))))
                .startsWith("Использовать «")
                .contains(" на ");
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "techSkip|Exhaust 1 technology specialty planet",
                "tradeGoods|Spend 3 trade goods",
                "fiveRes|Spend 5 resources",
                "fiveInf|Spend 5 influence",
                "secret|Discard 1 secret objective",
                "actionCards|Discard 2 action cards"
            })
    void expeditionOptions(String expedition, String oldEnglish) {
        assertBoth(Msg.of("common.expeditions.option.button").with("expedition", expedition), oldEnglish);
    }

    @ParameterizedTest
    @CsvSource({"propulsion,Propulsion", "biotic,Biotic", "cybernetic,Cybernetic", "warfare,Warfare"})
    void technologyTypeButtons(String type, String readable) {
        assertBoth(Msg.of("common.techUse.freeTech.button").with("type", type), "Get a " + readable + " Technology");
        assertBoth(Msg.of("common.buttons.getUnitUpgradeTechnology"), "Get a Unit Upgrade Technology");
    }

    @Test
    void technologyChoiceTexts() {
        assertBoth(
                Msg.of("common.techChoice.unitUpgrade").with("player", P).with("none", "yes"),
                P + ", there is no unit upgrade technology you can research right now.");
        assertBoth(
                Msg.of("common.techChoice.unitUpgrade").with("player", P).with("none", "no"),
                P + ", please choose which unit upgrade technology you wish to research.");
        assertBoth(
                Msg.of("common.techChoice.type").with("player", P),
                P + ", what type of technology do you wish to get?");
        assertBoth(
                Msg.of("common.techChoice.choose").with("player", P),
                P + ", please choose which technology you wish to get.");
        assertBoth(
                Msg.of("common.techChoice.prerequisitesNote").with("otherTech", Msg.of("common.game.otherTech.button")),
                " The buttons shown correspond to technologies that the bot believes you meet the prerequisites for."
                        + " To get a technology that isn't shown, please use the \"Get Other Technology\" button.");
    }

    @Test
    void speakerAndDiplomacy() {
        assertBoth(
                Msg.of("common.speaker.assigned")
                        .with("emoji", Arg.emoji(MiscEmojis.SpeakerToken))
                        .with("player", P),
                MiscEmojis.SpeakerToken + " Speaker has been assigned to " + P + ".");
        assertBoth(
                Msg.of("common.diplomacy.chooseSystem").with("player", P),
                P + ", please choose the system you wish to Diplo.");
    }

    @Test
    void hacanFlagship() {
        Arg.Value flagship = Arg.model(ModelType.UNIT, "hacan_flagship");
        for (int added : new int[] {1, 5}) {
            assertBoth(
                    Msg.of("common.hacanFlagship.add.button")
                            .with("count", added)
                            .with("flagship", flagship),
                    "Add " + added + " hit" + (added > 1 ? "s" : "") + " with Wrath of Kenara");
        }
        assertBoth(Msg.of("common.hacanFlagship.startOver.button"), "Start over");
        assertBoth(Msg.of("common.hacanFlagship.finish.button").with("count", 3), "Finish & Produce 3 Hit(s)");
        assertBoth(
                Msg.of("common.hacanFlagship.prompt")
                        .with("player", P)
                        .with("dice", "4")
                        .with("flagship", flagship)
                        .with("fog", "no")
                        .with("tg", "27"),
                P + ", there are 4 dice eligible to produce an additional hit using the _Wrath of Kenara_ flagship"
                        + " ability.\n-# You currently have 27 trade goods.");
        assertBoth(
                Msg.of("common.hacanFlagship.fogTradeGoods").with("tg", "27").with("flagship", flagship),
                "You currently have 27 trade goods to use for the Wrath of Kenara.");
        assertBoth(
                Msg.of("common.hacanFlagship.spent")
                        .with("player", P)
                        .with("hits", 1)
                        .with("gain", Arg.raw(" (27 -> 26)")),
                P + " has spent 1 trade goods (27 -> 26) to score 1 additional hits.");
    }

    @Test
    void autoFactories() {
        assertBoth(
                Msg.of("common.autoFactories.gained")
                        .with("player", P)
                        .with("breakthrough", Arg.raw("_Auto-Factories_"))
                        .with("change", Arg.raw("(3->4)")),
                P + " gained a command token into their fleet pool from _Auto-Factories_.\n-# Fleet pool increased"
                        + " from (3->4).");
        assertBoth(
                Msg.of("common.autoFactories.regulations")
                        .with("player", P)
                        .with("breakthrough", Arg.raw("_Auto-Factories_"))
                        .with("law", Arg.model(ModelType.AGENDA, "regulations")),
                P + ", you cannot gain a command token from _Auto-Factories_ because _Fleet Regulations_ is a law"
                        + " in play, which is limiting fleet pool to 4 tokens.");
    }

    @Test
    void nekroHeroExploreAndRoundOne() {
        assertBoth(
                Msg.of("common.nekroHero.scoured")
                        .with("emoji", Arg.raw("<N>"))
                        .with("count", 6)
                        .with("before", "21")
                        .with("after", "27")
                        .with("planet", Arg.raw("Meer")),
                "<N> gained 6 trade goods (21->27) from scouring Meer.");
        assertBoth(
                Msg.of("common.nekroHero.scoured")
                        .with("emoji", Arg.raw("<N>"))
                        .with("count", 1)
                        .with("before", "0")
                        .with("after", "1")
                        .with("planet", Arg.raw("Meer")),
                "<N> gained 1 trade good (0->1) from scouring Meer.");
        assertBoth(
                Msg.of("common.nekroHero.casualties")
                        .with("player", P)
                        .with("units", Arg.raw("<inf>"))
                        .with("planet", Arg.raw("Meer")),
                P + ", your <inf> on Meer have become the latest casualties in the Nekro Virus War Upon Life.\n");
        assertBoth(Msg.of("explore.declined.reaction"), "declined exploration card.");
        assertBoth(
                Msg.of("setup.roundOne.reveal.button").with("splice", "no"),
                "Reveal Objectives and Start Strategy Phase");
        assertBoth(
                Msg.of("setup.roundOne.reveal.button").with("splice", "yes"),
                "Reveal Objectives and Start Inaugural Splice");
    }
}
