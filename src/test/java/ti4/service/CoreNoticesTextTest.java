package ti4.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.StringHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the secret objective, status cleanup, Player/Game reminder, area warning, Bastion bombardment and
 * Propagation texts, written as the old English expressions.
 */
class CoreNoticesTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void secretObjectiveAndStatusCleanupMatch() {
        assertThat(en(Msg.of("common.secretObjective.scoredNotice")
                        .with("ping", "@g")
                        .with("phase", "action")))
                .isEqualTo("## " + "@g" + ", a player has scored an Action Phase secret objective.");
        assertThat(en(Msg.of("common.secretObjective.scoredNotice")
                        .with("ping", "@g")
                        .with("phase", "agenda")))
                .isEqualTo("## " + "@g" + ", a player has scored an Agenda Phase secret objective.");
        assertThat(en(Msg.of("common.statusCleanup.autoPassed").with("player", P)))
                .isEqualTo(P
                        + ", at the start of the game you indicated a willingness to auto-pass on \"when\"s and \"after\"s if you had none, and so you have been auto-passed."
                        + " You can undo this during the agenda if necessary, or with this button.");
        assertThat(en(Msg.of("common.statusCleanup.scoringInfo").with("round", 4)))
                .isEqualTo("## End of Round #" + 4 + " Scoring Info");
        String pn = Mapper.getPromissoryNote("red_cf").getName();
        assertThat(en(Msg.of("common.statusCleanup.promissoryReturned")
                        .with("note", Mapper.getPromissoryNote("red_cf").localizedName(SupportedLanguage.EN))
                        .with("owner", "Sol")))
                .isEqualTo("_" + pn + "_ has been returned to " + "Sol" + ".");
    }

    @Test
    void playerAndGameRemindersMatch() {
        assertThat(en(Msg.of("common.player.unknownPlanet").with("player", P).with("planet", "xyz")))
                .isEqualTo(P
                        + " seems to have planets that don't exist. Try removing them with `/planet remove`. The planet ID is `"
                        + "xyz" + "`.");
        assertThat(en(Msg.of("common.twilightsFall.splice.allReacted")
                        .with("player", P)
                        .with("card", "Leadership")))
                .isEqualTo(P + ", everyone has reacted to the **" + "Leadership" + "** splice.");
        String nanoForge = Mapper.getRelic("nanoforge").localizedName(SupportedLanguage.EN);
        assertThat(nanoForge).isEqualTo("Nano-Forge");
        assertThat(en(Msg.of("common.player.nanoForge.button").with("relic", nanoForge)))
                .isEqualTo("Use Nano-Forge Ability");
        assertThat(en(Msg.of("common.player.nanoForge.offer").with("player", P).with("relic", nanoForge)))
                .isEqualTo(
                        P
                                + ", you may choose to exhaust the _Nano-Forge_ legendary ability to ready the planet it's attached to.");
        assertThat(en(Msg.of("common.game.dictatePolicyReminder").with("player", P)))
                .isEqualTo(P + ", a reminder that you have _Dictate Policy_, and a 3rd law just got put into play.");
    }

    @Test
    void areaWarningBastionAndPropagationMatch() {
        assertThat(en(Msg.of("common.areaWarning.noSystems"))).isEqualTo("No systems to show anymore.");
        assertThat(en(Msg.of("common.areaWarning.sent").with("channel", "#maps")))
                .isEqualTo("Systems sent to " + "#maps" + ".");
        assertThat(en(Msg.of("common.areaWarning.system").with("position", "305")))
                .isEqualTo("System " + "305");
        for (int h : new int[] {1, 2}) {
            // The second Bastion roll used to say "autoassign"; both now say "auto-assign".
            assertThat(en(Msg.of("common.bastion.mayAutoAssign")
                            .with("player", P)
                            .with("count", h)))
                    .isEqualTo(P + ", you may auto-assign " + StringHelper.pluralize(h, "hit") + ".");
            assertThat(en(Msg.of("common.bastion.autoAssign.button").with("count", h)))
                    .isEqualTo("Auto-Assign Hit" + (h == 1 ? "" : "s"));
            assertThat(en(Msg.of("combat.rollNote.proxima").with("count", h)))
                    .isEqualTo("\n_Proxima Targeting VI_ canceled " + StringHelper.pluralize(h, "hit")
                            + " automatically.");
        }
        assertThat(en(Msg.of("common.faction.mechReroll.rolledAgainst").with("opponent", "Sol")))
                .isEqualTo("The above result was rolled against " + "Sol" + ".");
        assertThat(en(Msg.of("common.propagation.choose").with("player", P)))
                .isEqualTo(
                        P + ", with **Propagation** you may gain 3 command tokens instead of researching a technology."
                                + " Choose one.");
        assertThat(en(Msg.of("common.propagation.research.button"))).isEqualTo("Research a Technology");
        assertThat(en(Msg.of("common.propagation.gainTokens.button")))
                .isEqualTo("Gain 3 Command Tokens instead (Propagation)");
    }
}
