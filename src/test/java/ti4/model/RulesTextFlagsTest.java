package ti4.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * The rules-text checks moved onto the models read the English text fields. These pin the exact English matching
 * they replaced, including its case quirks.
 */
class RulesTextFlagsTest {

    private static ActionCardModel actionCard(String window, String text) {
        ActionCardModel card = new ActionCardModel();
        card.setWindow(window);
        card.setText(text);
        return card;
    }

    private static PromissoryNoteModel promissoryNote(String text) {
        PromissoryNoteModel note = new PromissoryNoteModel();
        note.setText(text);
        return note;
    }

    @Test
    void actionWindowIsOnlyTheBareWordAction() {
        assertThat(actionCard("Action", "x").isActionWindow()).isTrue();
        assertThat(actionCard("action", "x").isActionWindow()).isTrue();
        // Cards printed with "ACTION:" never counted as component actions here.
        assertThat(actionCard("ACTION:", "x").isActionWindow()).isFalse();
        assertThat(actionCard("At the start of combat", "x").isActionWindow()).isFalse();
    }

    @Test
    void windowStartingWithActionAcceptsBothSpellings() {
        assertThat(actionCard("Action", "x").hasWindowStartingWithAction()).isTrue();
        assertThat(actionCard("ACTION:", "x").hasWindowStartingWithAction()).isTrue();
        assertThat(actionCard("After an agenda is revealed", "x").hasWindowStartingWithAction())
                .isFalse();
    }

    @Test
    void cancelableUnlessTextSaysOtherwise() {
        assertThat(actionCard("Action", "Gain 2 trade goods.").isCancelable()).isTrue();
        assertThat(actionCard("Action", "This card cannot be canceled.").isCancelable())
                .isFalse();
    }

    @Test
    void promissoryNoteReturnTimings() {
        assertThat(promissoryNote("Return this card at the start of the status phase.")
                        .returnsAtStartOfStatusPhase())
                .isTrue();
        assertThat(promissoryNote("return this card at the beginning of the status phase")
                        .returnsAtStartOfStatusPhase())
                .isTrue();
        assertThat(promissoryNote("Return this card at the end of the status phase.")
                        .returnsAtStartOfStatusPhase())
                .isFalse();

        assertThat(promissoryNote("RETURN THIS CARD at the END OF THE STATUS PHASE")
                        .returnsAtEndOfStatusPhase())
                .isTrue();
        assertThat(promissoryNote("Return this card at the start of the status phase.")
                        .returnsAtEndOfStatusPhase())
                .isFalse();

        assertThat(promissoryNote(
                                "If you activate a system that contains 1 or more of the owner's units, return this card")
                        .returnsWhenActivatingSystemWithOwnerUnits())
                .isTrue();
        // The old check was case sensitive on "return this card".
        assertThat(promissoryNote("Return this card when you activate a system that contains their units")
                        .returnsWhenActivatingSystemWithOwnerUnits())
                .isFalse();
    }

    @Test
    void relicAndBreakthroughActionAbilities() {
        RelicModel relic = new RelicModel();
        relic.setText("Action: Exhaust this card.");
        assertThat(relic.hasActionAbility()).isTrue();
        relic.setText("ACTION: Purge this card.");
        assertThat(relic.hasActionAbility()).isTrue();
        relic.setText("action: lower case never matched.");
        assertThat(relic.hasActionAbility()).isFalse();

        BreakthroughModel breakthrough = new BreakthroughModel();
        breakthrough.setText("ACTION: Exhaust this card.");
        assertThat(breakthrough.hasActionAbility()).isTrue();
        breakthrough.setText("Action: mixed case never matched.");
        assertThat(breakthrough.hasActionAbility()).isFalse();
    }

    @Test
    void leaderActionWindow() {
        LeaderModel leader = new LeaderModel();
        leader.setAbilityWindow("ACTION:");
        assertThat(leader.hasActionWindow()).isTrue();
        leader.setAbilityWindow("action:");
        assertThat(leader.hasActionWindow()).isTrue();
        leader.setAbilityWindow("At the start of a round:");
        assertThat(leader.hasActionWindow()).isFalse();
    }
}
