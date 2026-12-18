package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Muaat commander and Mahact fleet pool reasons, written as the old English expressions. */
class MuaatAndMahactReasonsTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    private static String ru(Msg msg) {
        return msg.build(SupportedLanguage.RU);
    }

    @Test
    void muaatReasonsMatchTheOldStrings() {
        assertThat(en(Msg.of("common.commanders.muaat.reason.unknown"))).isEqualTo("some unknown trigger");
        assertThat(en(Msg.of("common.commanders.muaat.reason.followed").with("strategyCard", "Trade")))
                .isEqualTo("followed **Trade**");
        assertThat(en(Msg.of("common.commanders.muaat.reason.quashed")
                        .with("ability", Arg.model(ModelType.ABILITY, "quash"))))
                .isEqualTo("**Quash**'d");
        assertThat(en(Msg.of("common.commanders.muaat.reason.starForge")
                        .with("faction", Arg.emoji(FactionEmojis.Muaat))
                        .with("ability", Arg.model(ModelType.ABILITY, "star_forge"))))
                .isEqualTo(FactionEmojis.Muaat + "Star Forge");
        assertThat(en(Msg.of("common.commanders.muaat.reason.nullificationField")
                        .with("faction", Arg.emoji(FactionEmojis.Xxcha))
                        .with("techEmoji", Arg.emoji(TechEmojis.CyberneticTech))
                        .with("tech", Arg.model(ModelType.TECHNOLOGY, "nf"))))
                .isEqualTo(FactionEmojis.Xxcha + " " + TechEmojis.CyberneticTech + "Nullification Field");
        assertThat(en(Msg.of("common.commanders.muaat.reason.orbitalDrop")
                        .with("faction", Arg.emoji(FactionEmojis.Sol))
                        .with("ability", Arg.model(ModelType.ABILITY, "orbital_drop"))))
                .isEqualTo(FactionEmojis.Sol + " **Orbital Drop**'d");
        assertThat(en(Msg.of("common.commanders.muaat.reason.inferno")
                        .with("faction", Arg.emoji(FactionEmojis.Muaat))
                        .with("unitEmoji", Arg.emoji(UnitEmojis.flagship))
                        .with("unit", Arg.model(ModelType.UNIT, "muaat_flagship"))))
                .isEqualTo("built with " + FactionEmojis.Muaat + " " + UnitEmojis.flagship + "The Inferno");
        assertThat(en(Msg.of("common.commanders.muaat.reason.scored")
                        .with("emoji", Arg.emoji(CardEmojis.Public2))
                        .with("objective", Arg.model(ModelType.PUBLIC_OBJECTIVE, "galvanize"))))
                .isEqualTo("scored " + CardEmojis.Public2 + " _Galvanize the People_.");
    }

    @Test
    void deliberateEnglishFixes() {
        // Was "used the Entropic Scar." from the tech list (a double period inside the sentence) and a bare
        // "Entropic Scar" from the status phase ("when you Entropic Scar."); both now read the same.
        assertThat(en(Msg.of("common.commanders.muaat.reason.entropicScar"))).isEqualTo("used the Entropic Scar");
    }

    @Test
    void leadFromTheFrontKeepsLowercaseFrom() {
        // The card data spells it "Lead From the Front", so this reason has its own key to keep the old wording;
        // the Russian row carries the overlay name the shared "scored" row would give.
        Msg lead = Msg.of("common.commanders.muaat.reason.scoredLeadFromTheFront")
                .with("emoji", Arg.emoji(CardEmojis.Public1));
        assertThat(en(lead)).isEqualTo("scored " + CardEmojis.Public1 + " _Lead from the Front_.");
        assertThat(ru(lead))
                .isEqualTo(ru(Msg.of("common.commanders.muaat.reason.scored")
                        .with("emoji", Arg.emoji(CardEmojis.Public1))
                        .with("objective", Arg.model(ModelType.PUBLIC_OBJECTIVE, "lead"))));
    }

    @Test
    void mahactReasonsMatchTheOldStrings() {
        assertThat(en(Msg.of("common.mahactTokens.reason.geneticRecombination")
                        .with("tech", Arg.model(ModelType.TECHNOLOGY, "gr"))))
                .isEqualTo("due to defying the will of _Genetic Recombination_");
        assertThat(en(Msg.of("common.mahactTokens.reason.firesOfTheGashlai")
                        .with("note", Arg.model(ModelType.PROMISSORY_NOTE, "fires"))))
                .isEqualTo("due to _Fires of the Gashlai_ being played");
        assertThat(en(Msg.of("common.mahactTokens.reason.malevolency")
                        .with("note", Arg.model(ModelType.PROMISSORY_NOTE, "malevolency"))))
                .isEqualTo("due to _Malevolency_");
        assertThat(en(Msg.of("common.mahactTokens.reason.exchangeProgram")
                        .with("card", Arg.model(ModelType.ACTION_CARD, "exchangeprogram"))))
                .isEqualTo("due to failing to reach an agreement on _Exchange Program_");
    }

    @Test
    void mahactFleetPoolTextsMatch() {
        String reason = "due to _Neuroglaive_";
        assertThat(en(Msg.of("common.mahactTokens.fleetPool.forcedLoss")
                        .with("player", P)
                        .with("emoji", ":red:")
                        .with("reason", reason)))
                .isEqualTo(P + " has been forced to lose the " + ":red:" + " command token from their fleet pool "
                        + reason + ".");
        assertThat(en(Msg.of("common.mahactTokens.fleetPool.mustLose")
                        .with("player", P)
                        .with("reason", reason)))
                .isEqualTo(
                        P + ", you are being forced to lose 1 command token from your fleet pool, " + reason
                                + " You have the option to remove another player's command token from your pool instead of your own.");
        assertThat(en(Msg.of("common.mahactTokens.fleetPool.removed")
                        .with("player", P)
                        .with("reason", reason)
                        .with("change", "(3->2)")))
                .isEqualTo(P + " has removed a command token from their fleet pool " + reason + " " + "(3->2)" + ".");
        assertThat(en(Msg.of("common.mahactTokens.loseOwn.button"))).isEqualTo("Lose your own token");
        assertThat(en(Msg.of("common.mahactTokens.loseOther.button").with("owner", "sol")))
                .isEqualTo("Lose " + "sol" + " token");
        assertThat(en(Msg.of("common.mahactTokens.removedOther")
                        .with("player", P)
                        .with("emoji", ":red:")))
                .isEqualTo(P + " removed " + "the " + ":red:" + " token from their fleet pool.");
        assertThat(en(Msg.of("common.mahactTokens.removedOwn").with("player", P).with("change", "(3->2)")))
                .isEqualTo(P + " removed " + "one of their own tokens from their fleet pool " + "(3->2)");
        assertThat(en(Msg.of("common.mahactTokens.removeError").with("color", "red")))
                .isEqualTo("Error. Unable to remove " + "red" + " token.");
    }

    @Test
    void russianNestsTheReasonAndUsesCardNames() {
        Msg reason = Msg.of("common.commanders.muaat.reason.starForge")
                .with("faction", Arg.emoji(FactionEmojis.Muaat))
                .with("ability", Arg.model(ModelType.ABILITY, "star_forge"));
        String text = ru(Msg.of("common.commanders.muaat.gained")
                .with("player", P)
                .with("tradeGoods", "(0->1)")
                .with("reason", reason));
        assertThat(text).contains("Звёздная Кузня").doesNotContain("when you").doesNotContain("Star Forge");
    }
}
