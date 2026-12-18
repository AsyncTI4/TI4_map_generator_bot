package ti4.service.leader;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the UnlockLeaderService texts, written as the old English expressions. */
class UnlockLeaderServiceTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    @Test
    void unlockMessagesMatch() {
        for (String type : new String[] {"agent", "commander", "hero", "envoy"}) {
            assertThat(Msg.of("common.unlockLeader.unlockedType")
                            .with("player", P)
                            .with("type", type)
                            .build(SupportedLanguage.EN))
                    .isEqualTo(P + " has unlocked their " + type + ".");
        }
        assertThat(Msg.of("common.unlockLeader.unlocked")
                        .with("player", P)
                        .with("leader", "M'aban")
                        .build(SupportedLanguage.EN))
                .isEqualTo(P + " unlocked " + "M'aban" + ".");
        assertThat(Msg.of("common.unlockLeader.naaluCommander")
                        .with("player", P)
                        .build(SupportedLanguage.EN))
                .isEqualTo(P + ", you may use M'aban, the Naalu Commander, via button in your `#cards-info` thread.");
    }

    @Test
    void xxchaHeroRemindersMatch() {
        assertThat(Msg.of("common.unlockLeader.xxchaHeroReminder")
                        .with("player", P)
                        .with("both", "yes")
                        .build(SupportedLanguage.EN))
                .isEqualTo(
                        "Reminder, " + P
                                + ", that officially Xxekir Grom remains locked until after both objectives have been scored;"
                                + " you cannot use the ability to pay for any requirements of the unlocking objectives (if they're spendies).");
        assertThat(Msg.of("common.unlockLeader.xxchaHeroReminder")
                        .with("player", P)
                        .with("both", "no")
                        .build(SupportedLanguage.EN))
                .isEqualTo(
                        "Reminder, " + P
                                + ", that officially Xxekir Grom remains locked until after the objective has been scored;"
                                + " you cannot use the ability to pay for any requirements of the unlocking objective (if it's a spendie).");
    }
}
