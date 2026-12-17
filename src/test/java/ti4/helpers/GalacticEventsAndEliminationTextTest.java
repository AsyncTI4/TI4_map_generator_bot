package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the galactic event, Mahact mech and elimination texts, written as the old English expressions. */
class GalacticEventsAndEliminationTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void galacticEventTextsMatch() {
        assertThat(en(Msg.of("ac.errors.hiddenAgendaTransactions")))
                .isEqualTo(
                        "You cannot make transactions during the agenda phase in Hidden Agenda mode. Cancelling this action card automatically");
        assertThat(en(Msg.of("ac.errors.stellarAtomicsTokenRemoved").with("player", P)))
                .isEqualTo(
                        P + ", the bot thinks you have committed some light war crimes,"
                                + " thus you no longer have your token on the _Stellar Atomics_ event card, and therefore cannot play action cards during the Agenda Phase.");
        assertThat(en(Msg.of("ac.sabotage.wildWildGalaxyPickUp").with("player", P)))
                .isEqualTo(
                        P
                                + ", please pick up the Sabo'd card from the discard, per the _Wild, Wild Galaxy_ galactic event.");
    }

    @Test
    void mahactAndEliminationTextsMatch() {
        assertThat(en(Msg.of("common.faction.mahact.crimsonLoss").with("player", P)))
                .isEqualTo(P + ", please resolve Crimson Legionnaire loss using the buttons.");
        String card = "_Sabotage_ (Action): Cancel 1 action card.";
        assertThat(en(Msg.of("common.elimination.discardedActionCard")
                        .with("name", "Ann")
                        .with("card", card)))
                .isEqualTo("Player: " + "Ann" + " - " + "Discarded action card:" + "\n" + card + "\n");
    }

    @Test
    void russianRowsExist() {
        assertThat(Msg.of("common.faction.mahact.crimsonLoss").with("player", P).build(SupportedLanguage.RU))
                .contains("Crimson Legionnaire")
                .doesNotContain("please");
        assertThat(Msg.of("ac.sabotage.wildWildGalaxyPickUp").with("player", P).build(SupportedLanguage.RU))
                .contains("«Wild, Wild Galaxy»");
    }
}
