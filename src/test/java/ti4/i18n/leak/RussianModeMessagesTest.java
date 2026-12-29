package ti4.i18n.leak;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.StatusHelper;
import ti4.helpers.omega_phase.OmegaPhaseModStatusHelper;
import ti4.helpers.omega_phase.PriorityTrackHelper;
import ti4.helpers.omega_phase.VoiceOfTheCouncilHelper;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.objectives.CustomObjective;
import ti4.service.objectives.ObjectiveNames;
import ti4.service.objectives.fog.FogSecretHooks;
import ti4.testUtils.BaseTi4Test;

/** Messages of the optional modes, the fog secret objectives and the names of objectives the bot makes up. */
class RussianModeMessagesTest extends BaseTi4Test {

    private static final SupportedLanguage EN = SupportedLanguage.EN;
    private static final SupportedLanguage RU = SupportedLanguage.RU;

    private Game game;
    private Player sol;
    private Player hacan;

    @BeforeEach
    void setUpGame() {
        game = new Game();
        game.newGameSetup();
        game.setName("modemessages");
        game.setLanguage("ru");
        sol = seat("1", "sol", "blue");
        hacan = seat("2", "hacan", "green");
    }

    @Test
    void generatedObjectiveNamesAreTranslatedButStoredInEnglish() {
        assertThat(ObjectiveNames.name("Total War VPs (sol)", EN)).isEqualTo("Total War VPs (sol)");
        assertThat(ObjectiveNames.name("Unravel Maw of Worlds", EN)).isEqualTo("Unravel Maw of Worlds");

        assertThat(ObjectiveNames.name("Total War VPs (sol)", RU)).doesNotContainPattern("[A-Za-z]");
        assertThat(ObjectiveNames.name("Total War VPs 2", RU)).endsWith(" 2").doesNotContainPattern("[A-Za-z]");
        assertThat(ObjectiveNames.name("Bounty VPs", RU)).doesNotContainPattern("[A-Za-z]");
        assertThat(ObjectiveNames.name("Monument on Mecatol Rex", RU))
                .contains(Mapper.getPlanet("mr").localizedName(RU))
                .doesNotContainPattern("[A-Za-z]");
        assertThat(ObjectiveNames.name("Unravel Maw of Worlds", RU))
                .contains(Mapper.getRelic("mawofworlds").localizedName(RU));
    }

    @Test
    void statusPhaseScoringButtonsNameObjectivesInTheGamesLanguage() {
        game.addCustomPO(CustomObjective.POLITICAL_CENSURE, 1);
        game.revealStage1();
        game.revealStage2();

        List<Button> russian = StatusHelper.getScoreObjectiveButtons(game, "");
        assertThat(russian).isNotEmpty().allSatisfy(button -> {
            assertThat(button.getCustomId()).startsWith(Constants.PO_SCORING);
            assertThat(button.getLabel()).doesNotContainPattern("[A-Za-z]");
        });

        game.setLanguage("en");
        assertThat(StatusHelper.getScoreObjectiveButtons(game, ""))
                .extracting(button -> button.getLabel().replaceFirst("^\\(\\d+\\) ", ""))
                .contains("Political Censure");
    }

    @Test
    void omegaPhaseMessagesAreRussian() {
        List<String> sent = sentBy(() -> {
            OmegaPhaseModStatusHelper.PrintGreeting(game);
            PriorityTrackHelper.AssignPlayerToPriority(game, sol, 1);
            PriorityTrackHelper.AssignPlayerToPriority(game, sol, null);
            PriorityTrackHelper.AssignPlayerToPriority(game, hacan, 1);
            PriorityTrackHelper.AssignPlayerToPriority(game, hacan, -1);
            PriorityTrackHelper.AssignPlayerToPriority(game, hacan, -1);
            PriorityTrackHelper.PrintPriorityTrack(game);
            VoiceOfTheCouncilHelper.ResetVoiceOfTheCouncil(game);
            VoiceOfTheCouncilHelper.ElectVoiceOfTheCouncil(game, sol);
            VoiceOfTheCouncilHelper.ElectVoiceOfTheCouncil(game, hacan);
        });

        assertThat(sent).hasSize(9);
        assertThat(sent).noneMatch(EnglishText::hasEnglishPhrase);
        assertThat(sent.getFirst().length()).isLessThan(2000);
        assertThat(sent.getLast()).contains("больше не _«Глас Совета»_");
    }

    @Test
    void fogSecretOfferIsRussianUpToTheObjectiveName() {
        game.setFowMode(true);
        game.resetSecretObjectiveDeck(Mapper.getDeck("secret_objectives_pok_fog"));
        sol.setSecret("decidingwordfog");
        game.setSpeaker(sol);

        List<String> offers = new ArrayList<>();
        List<Button> buttons = new ArrayList<>();
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            messages.when(() -> MessageHelper.sendMessageToChannelWithButtons(any(), anyString(), anyList()))
                    .thenAnswer(call -> {
                        offers.add(call.getArgument(1));
                        buttons.addAll(call.getArgument(2));
                        return null;
                    });
            FogSecretHooks.onSpeakerBrokeTie(game);
        }

        assertThat(offers).singleElement().asString().contains("Как председатель, вы определили исход");
        assertThat(buttons).hasSize(2);
        assertThat(buttons.getFirst().getLabel()).startsWith("Выполнить «");
        assertThat(buttons.getLast().getLabel()).isEqualTo("Отказаться");
    }

    private List<String> sentBy(Runnable action) {
        List<String> sent = new ArrayList<>();
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            messages.when(() -> MessageHelper.sendMessageToChannel(any(), anyString()))
                    .thenAnswer(call -> {
                        sent.add(call.getArgument(1));
                        return null;
                    });
            messages.when(() -> MessageHelper.sendMessageToChannelAndPin(any(), anyString()))
                    .thenAnswer(call -> {
                        sent.add(call.getArgument(1));
                        return null;
                    });
            action.run();
        }
        return sent;
    }

    private Player seat(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(game, faction);
        player.setColor(color);
        return player;
    }
}
