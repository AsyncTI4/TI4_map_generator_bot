package ti4.i18n.leak;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.draft.DraftButtonService;
import ti4.service.draft.DraftChoice;
import ti4.service.draft.DraftManager;
import ti4.service.draft.Draftable;
import ti4.service.draft.MantisBuildImageGeneratorService;
import ti4.service.draft.NucleusSpecs;
import ti4.service.draft.draftables.AndcatReferenceCardsDraftable;
import ti4.service.draft.draftables.FactionDraftable;
import ti4.service.draft.draftables.MahactKingDraftable;
import ti4.service.draft.draftables.MantisTileDraftable;
import ti4.service.draft.draftables.SeatDraftable;
import ti4.service.draft.draftables.SliceDraftable;
import ti4.service.draft.draftables.SpeakerOrderDraftable;
import ti4.service.draft.orchestrators.PublicSnakeDraftOrchestrator;
import ti4.testUtils.BaseTi4Test;

/** Draft errors, the reasons a draft cannot start, end or set up its players, and Mantis map building. */
class RussianDraftProblemsTest extends BaseTi4Test {

    // Command options and data ids stay in Latin letters, so they are removed before looking for English.
    private static final String ENGLISH_WORD = "[A-Za-z]{4,}";

    private Game game;
    private DraftManager draftManager;
    private Player sol;

    @BeforeEach
    void setUpGame() {
        game = new Game();
        game.newGameSetup();
        game.setName("draftproblems");
        game.setLanguage("ru");
        sol = seat("1", "sol", "blue");
        seat("2", "hacan", "green");
        game.setMapTemplateID(Mapper.getDefaultMapTemplateForPlayerCount(6).getAlias());
        draftManager = game.getDraftManager();
        draftManager.setPlayers(List.of("1", "2"));
    }

    @Test
    void tooFewOptionsAreReportedInRussian() {
        SeatDraftable seats = new SeatDraftable();
        SpeakerOrderDraftable order = new SpeakerOrderDraftable();
        order.setNumPicks(1);
        for (Draftable draftable : List.of(
                new FactionDraftable(),
                new MahactKingDraftable(),
                new AndcatReferenceCardsDraftable(),
                new SliceDraftable(),
                seats,
                order)) {
            assertRussian(draftable.validateState(draftManager));
        }
        assertRussian(new SliceDraftable().whatsStoppingDraftStart(draftManager));

        seats.setNumSeats(9);
        assertThat(seats.validateState(draftManager)).contains("9").contains("/карта шаблон_карты");
    }

    @Test
    void englishGamesKeepTheirEnglishText() {
        game.setLanguage("en");

        assertThat(new FactionDraftable().validateState(draftManager))
                .isEqualTo(
                        "Number of factions (0) is less than number of players (2). Add more factions with `/draft faction add`.");
        assertThat(speakerOrder().whatsStoppingDraftEnd(draftManager))
                .contains("needs to make 1 more pick in the category Speaker Order!");
    }

    @Test
    void missingPicksAreReportedInRussian() {
        assertThat(speakerOrder().whatsStoppingDraftEnd(draftManager))
                .contains("вам осталось сделать 1 выбор")
                .doesNotContain("needs to make");
        assertThat(new AndcatReferenceCardsDraftable().whatsStoppingSetup(draftManager))
                .startsWith("Ждём, пока");
        assertThat(draftManager.whatsStoppingDraftEnd()).startsWith("Организатор драфта не задан");
    }

    @Test
    void referenceCardPackagesThatCannotBeFilledAreReportedInRussian() {
        assertRussian(new AndcatReferenceCardsDraftable()
                .initialize(game, 50, List.of(ComponentSource.base, ComponentSource.pok), List.of()));
    }

    @Test
    void unknownActionsAreReportedInRussian() {
        for (Draftable draftable : List.of(new SeatDraftable(), new SliceDraftable(), speakerOrder())) {
            assertThat(draftable.handleCustomCommand(null, draftManager, "1", "x"))
                    .isEqualTo("Неизвестная команда: x");
        }
        assertThat(new FactionDraftable().handleCustomCommand(null, draftManager, "1", "x"))
                .isEqualTo("Неизвестное действие кнопки: x");
    }

    @Test
    void settingsProblemsWithoutAGameUseTheLanguageOfThePresser() {
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
        when(event.getUserLocale()).thenReturn(DiscordLocale.RUSSIAN);

        assertRussian(new SliceDraftable().applySetupMenuChoices(event, null));
        assertRussian(new PublicSnakeDraftOrchestrator().applySetupMenuChoices(event, null));
    }

    @Test
    void nucleusSettingsProblemsAreReportedInRussian() {
        assertRussian(NucleusSpecs.validateSpecsForGame(new NucleusSpecs(6, 7), game)
                .build(game)
                .replace(game.getMapTemplateID(), ""));
    }

    @Test
    void mantisPickProblemsAreReportedInRussian() {
        MantisTileDraftable tiles = mantisTiles();
        assertRussian(tiles.whatsStoppingDraftEnd(draftManager).replace(sol.getRepresentation(), ""));
        assertRussian(tiles.whatsStoppingSetup(draftManager));

        for (String blue : List.of("20", "21", "22")) pick(tiles, "1", blue);
        assertThat(tiles.isValidDraftChoice(draftManager, "1", choice(tiles, "23")))
                .isEqualTo(
                        DraftButtonService.USER_MISTAKE_PREFIX + "Вы уже выбрали максимальное число синих тайлов (3).");
    }

    @Test
    void mantisMapBuildingAnswersInRussian() {
        MantisTileDraftable tiles = mantisTiles();
        draftManager.addDraftable(tiles);
        SpeakerOrderDraftable order = speakerOrder();
        draftManager.addDraftable(order);
        for (String blue : List.of("20", "21", "22")) pick(tiles, "1", blue);
        for (String blue : List.of("23", "24", "25")) pick(tiles, "2", blue);
        draftManager
                .getPlayerStates()
                .get("1")
                .getPicks()
                .put(
                        SpeakerOrderDraftable.TYPE,
                        new ArrayList<>(List.of(order.getAllDraftChoices().getFirst())));

        assertThat(tiles.handleCustomCommand(null, draftManager, "1", "mbuild_dance"))
                .isEqualTo("Ошибка. Неизвестное действие при построении карты: dance");

        List<String> sent = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        // Without the mocked image the bot would look for the previous one in a channel that does not exist here.
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class);
                MockedStatic<MantisBuildImageGeneratorService> images =
                        mockStatic(MantisBuildImageGeneratorService.class)) {
            messages.when(() -> MessageHelper.sendMessageToChannel(any(), anyString()))
                    .thenAnswer(call -> {
                        sent.add(call.getArgument(1));
                        return null;
                    });
            messages.when(() -> MessageHelper.sendMessageToChannel(any(), anyString(), anyList()))
                    .thenAnswer(call -> {
                        sent.add(call.getArgument(1));
                        call.<List<Button>>getArgument(2).forEach(button -> labels.add(button.getLabel()));
                        return null;
                    });
            tiles.handleCustomCommand(null, draftManager, "1", "mbuild_repost");
        }

        assertThat(sent)
                .anySatisfy(text -> assertThat(text)
                        .contains("выберите позицию для тайла")
                        .contains("Можно сделать пересдачу")
                        .doesNotContain("can pick a position"));
        assertThat(labels).contains("Пересдача", "Показать построение ещё раз");
    }

    private static void assertRussian(String text) {
        assertThat(text).containsPattern("[А-Яа-я]");
        assertThat(text.replaceAll("`[^`]*`", "").replace("Mantis", "").replace("Nucleus", ""))
                .doesNotContainPattern(ENGLISH_WORD);
    }

    private static SpeakerOrderDraftable speakerOrder() {
        SpeakerOrderDraftable order = new SpeakerOrderDraftable();
        order.setNumPicks(2);
        return order;
    }

    private static MantisTileDraftable mantisTiles() {
        MantisTileDraftable tiles = new MantisTileDraftable();
        List<String> ids = new ArrayList<>();
        for (int id = 20; id <= 50; id++) ids.add(String.valueOf(id));
        tiles.load(String.join(",", ids));
        tiles.setMulligans(1);
        tiles.setExtraBlues(0);
        tiles.setExtraReds(0);
        return tiles;
    }

    private static DraftChoice choice(MantisTileDraftable tiles, String tileId) {
        return tiles.getDraftChoice(MantisTileDraftable.makeChoiceKey(tileId));
    }

    private void pick(MantisTileDraftable tiles, String userId, String tileId) {
        draftManager
                .getPlayerStates()
                .get(userId)
                .getPicks()
                .computeIfAbsent(MantisTileDraftable.TYPE, type -> new ArrayList<>())
                .add(choice(tiles, tileId));
    }

    private Player seat(String userId, String faction, String color) {
        Player player = game.addPlayer(userId, faction);
        player.setFaction(game, faction);
        player.setColor(color);
        return player;
    }
}
