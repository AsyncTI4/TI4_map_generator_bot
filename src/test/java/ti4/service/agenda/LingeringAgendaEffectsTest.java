package ti4.service.agenda;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class LingeringAgendaEffectsTest extends BaseTi4Test {

    private Game game;

    @BeforeEach
    void setUpVote() {
        game = new Game();
        game.setRound(2);
        game.setPhaseOfGame("agenda");
        game.setCurrentAgendaInfo("Directive_For/Against_1");
        Player voter = game.addPlayer("voter", "voter");
        voter.setFaction("sol");
        voter.setColor("blue");
        voter.setPlanets(List.of("jord"));
        game.setSpeakerUserID(voter.getUserID());
    }

    @Test
    void votePromptRemindsOfChecksAndBalances() {
        game.setStoredValue("agendaChecksNBalancesAgainst", "true");

        // The heading has to start its line, or Discord shows the "##" as plain text.
        assertThat(votePrompt()).containsPattern("(?m)^## ⚠️ \\*\\*Reminder: _Checks and Balances_");
    }

    // These planets are readied before they are exhausted, so using them to vote costs nothing extra.
    @ParameterizedTest
    @ValueSource(strings = {"agendaConstitution", "agendaArmsReduction", "agendaRevolution", "agendaRepGov"})
    void votePromptLeavesOutEffectsThatDoNotChangeTheVote(String storedEffect) {
        game.setStoredValue(storedEffect, "sol");

        assertThat(votePrompt()).contains("up to vote").doesNotContain("Reminder");
    }

    @ParameterizedTest
    @CsvSource({
        "agendaChecksNBalancesAgainst, Checks and Balances",
        "agendaConstitution, New Constitution",
        "agendaArmsReduction, Arms Reduction",
        "agendaRevolution, Anti-Intellectual Revolution",
        "agendaRepGov, Representative Government",
    })
    void agendaPhaseStartAnnouncesEveryEffect(String storedEffect, String agendaName) {
        game.setStoredValue(storedEffect, "sol");

        assertThat(announcements()).singleElement().asString().startsWith("## ⚠️ **Reminder: _" + agendaName + "_");
    }

    @Test
    void agendaPhaseStartIsSilentWithoutEffects() {
        assertThat(announcements()).isEmpty();
    }

    @Test
    void replacingTheFirstAgendaDoesNotRepeatTheAnnouncement() {
        game.setStoredValue("agendaConstitution", "true");

        assertThat(announcements()).hasSize(1);
        assertThat(announcements()).isEmpty();

        game.setRound(3);
        assertThat(announcements()).hasSize(1);
    }

    @Test
    void executiveOrderDoesNotUseUpTheAnnouncement() {
        game.setStoredValue("agendaConstitution", "true");
        game.setStoredValue("executiveOrder", "keleresm");
        assertThat(announcements()).isEmpty();

        game.removeStoredValue("executiveOrder");
        assertThat(announcements()).hasSize(1);
    }

    private List<String> announcements() {
        try (var messages = mockStatic(MessageHelper.class)) {
            List<String> sent = new ArrayList<>();
            messages.when(() -> MessageHelper.sendMessageToChannel(any(), anyString()))
                    .thenAnswer(call -> {
                        sent.add(call.getArgument(1));
                        return null;
                    });
            LingeringAgendaEffects.announceOnceAtAgendaPhaseStart(game);
            return sent;
        }
    }

    private String votePrompt() {
        try (var messages = mockStatic(MessageHelper.class)) {
            AgendaHelper.startTheVoting(game);
            ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
            messages.verify(() -> MessageHelper.sendMessageToChannelWithButtons(any(), prompt.capture(), anyList()));
            return prompt.getValue();
        }
    }
}
