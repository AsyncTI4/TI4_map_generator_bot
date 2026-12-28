package ti4.service.agenda;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mockStatic;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.message.MessageHelper;
import ti4.testUtils.BaseTi4Test;

class LingeringAgendaEffectsTest extends BaseTi4Test {

    private Game game;
    private Player voter;

    @BeforeEach
    void setUpVote() {
        game = new Game();
        game.setCurrentAgendaInfo("Directive_For/Against_1");
        voter = addPlayer("voter", "sol", "blue");
        voter.setPlanets(List.of("jord"));
        game.setSpeakerUserID(voter.getUserID());
    }

    @Test
    void votePromptIsUnchangedWithoutLingeringEffects() {
        assertThat(votePrompt()).contains("up to vote").doesNotContain("Reminder");
    }

    @ParameterizedTest
    @CsvSource({
        "agendaChecksNBalancesAgainst, Checks and Balances",
        "agendaConstitution, New Constitution",
        "agendaArmsReduction, Arms Reduction",
        "agendaRevolution, Anti-Intellectual Revolution",
    })
    void votePromptRemindsOfEffectsThatHitEveryone(String storedEffect, String agendaName) {
        game.setStoredValue(storedEffect, "true");

        // The heading has to start its line, or Discord shows the "##" as plain text.
        assertThat(votePrompt()).containsPattern("(?m)^## ⚠️ \\*\\*Reminder: _" + agendaName + "_");
    }

    @Test
    void votePromptListsEveryLingeringEffect() {
        game.setStoredValue("agendaChecksNBalancesAgainst", "true");
        game.setStoredValue("agendaArmsReduction", "true");

        assertThat(votePrompt()).contains("Checks and Balances", "Arms Reduction");
    }

    @Test
    void representativeGovernmentOnlyRemindsPlayersWhoVotedAgainst() {
        Player other = addPlayer("other", "hacan", "yellow");
        game.setStoredValue("agendaRepGov", "sol");

        assertThat(LingeringAgendaEffects.reminderFor(voter, game)).contains("Representative Government");
        assertThat(LingeringAgendaEffects.reminderFor(other, game)).isEmpty();
    }

    private Player addPlayer(String id, String faction, String color) {
        Player player = game.addPlayer(id, id);
        player.setFaction(faction);
        player.setColor(color);
        return player;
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
