package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.agenda.LookAgendaService;
import ti4.testUtils.BaseTi4Test;

class LocalizedCardViewsTest extends BaseTi4Test {

    @TempDir
    Path overlays;

    private LocalizedText localized;

    @BeforeEach
    void loadCardNames() throws IOException {
        writeOverlay("action_cards", """
                {"dh1": {"name": "Проверка попадания"}}
                """);
        writeOverlay("agendas", """
                {"mutiny": {"name": "Проверка голосования"}, "constitution": {"name": "%s"}}
                """.formatted("Г".repeat(400)));
        writeOverlay("relics", """
                {"obsidian": {"name": "Проверка реликвии"}}
                """);
        writeOverlay("promissory_notes", """
                {"<color>_sftt": {"name": "Проверка обещания"}}
                """);
        localized = new LocalizedText(DataTranslations.load(overlays));
    }

    @Test
    void actionCardNameOverlayPreservesTheActiveVariantAndFooter() {
        var card = Mapper.getActionCard("dh1");
        Game game = new Game();
        game.setWildWildGalaxyMode(true);

        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS)) {
            mapper.when(Mapper::getLocalizedText).thenReturn(localized);
            var english = card.getRepresentationEmbed(true, true, game);
            var russian = card.getRepresentationEmbed(true, true, game, SupportedLanguage.RU);

            assertThat(english.getTitle()).contains("Direct Hit");
            assertThat(russian.getTitle()).contains("Проверка попадания");
            assertThat(russian.getDescription())
                    .isEqualTo(english.getDescription())
                    .contains("or mech");
            assertThat(russian.getFooter().getText())
                    .isEqualTo(english.getFooter().getText().replace("Source: ", "Источник: "));
            assertThat(card.getRepresentation(game, SupportedLanguage.RU)).contains("_Проверка попадания_");
            var untranslated = Mapper.getActionCard("sabo1");
            assertThat(untranslated
                            .getRepresentationEmbed(false, false, game, SupportedLanguage.RU)
                            .getTitle())
                    .contains(untranslated.getName());
        }
    }

    @Test
    void twilightKartStarflareUsesTheSameOverrideInPlainTextAndEmbeds() {
        Game game = mock(Game.class);
        when(game.isTwilightKart()).thenReturn(true);
        var card = Mapper.getActionCard("tf-starflare");
        String englishOverride = "Select a system that contains your ships";
        assertThat(card.getRepresentationJustText(game)).contains(englishOverride);
        assertThat(card.getRepresentationEmbed(false, false, game).getDescription())
                .contains(englishOverride);

        String russianOverride = "Выберите систему, в которой есть ваши корабли";
        assertThat(card.getRepresentationJustText(game, SupportedLanguage.RU)).contains(russianOverride);
        assertThat(card.getRepresentationEmbed(false, false, game, SupportedLanguage.RU)
                        .getDescription())
                .contains(russianOverride);
        assertThat(card.getRepresentationJustText(null, SupportedLanguage.RU)).endsWith(card.getText());
    }

    @Test
    void agendaRepresentationsLocalizeTheHeadingAndLimitTheTitle() {
        var agenda = Mapper.getAgenda("mutiny");
        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS)) {
            mapper.when(Mapper::getLocalizedText).thenReturn(localized);

            var english = agenda.getRepresentationEmbed(true);
            var russian = agenda.getRepresentationEmbed(true, SupportedLanguage.RU);
            assertThat(english.getTitle()).contains("Mutiny");
            assertThat(english.getDescription()).startsWith("**Directive:** *For/Against*\n");
            assertThat(russian.getTitle()).contains("Проверка голосования");
            assertThat(russian.getDescription())
                    .startsWith("**Директива:** *За/против*\n")
                    .endsWith(english.getDescription()
                            .substring(english.getDescription().indexOf('\n')));
            assertThat(russian.getFooter().getText())
                    .isEqualTo(english.getFooter().getText().replace("Source: ", "Источник: "));
            assertThat(agenda.getRepresentation(12, SupportedLanguage.RU))
                    .contains("(12) - Проверка голосования", "> **Директива:** *За/против*");
            var longTitle = Mapper.getAgenda("constitution").getRepresentationEmbed(SupportedLanguage.RU);
            assertThat(longTitle.getTitle())
                    .hasSize(MessageEmbed.TITLE_MAX_LENGTH)
                    .contains("...__");
        }
    }

    @Test
    void agendaHeadingFallsBackForCustomTypesAndTargets() {
        var agenda = new AgendaModel();
        agenda.setName("Custom agenda");
        agenda.setType("Council Charter");
        agenda.setTarget("Choose a faction's home system");
        agenda.setSource(ComponentSource.testsource);

        assertThat(agenda.getRepresentationEmbed(SupportedLanguage.RU).getDescription())
                .isEqualTo("**Council Charter:** *Choose a faction's home system*\n");
    }

    @Test
    void agendaPeekUsesTheRecipientsLanguageAndKeepsHandCardsHidden() {
        Game game = new Game();
        game.setAgendas(List.of("mutiny", "constitution"));
        game.getSentAgendas().put("constitution", 4);
        Player player = mock(Player.class);
        when(player.getRepresentationUnfogged()).thenReturn("Player");
        assertThat(AgendaModel.agendaIsInSomeonesHandEmbed().getDescription())
                .isEqualTo("This agenda is in somebody's hand");
        var outgoing = ArgumentCaptor.<List<MessageEmbed>>captor();

        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS);
                var lang = mockStatic(Lang.class, CALLS_REAL_METHODS);
                var messages = mockStatic(MessageHelper.class)) {
            mapper.when(Mapper::getLocalizedText).thenReturn(localized);
            lang.when(() -> Lang.of(player)).thenReturn(SupportedLanguage.RU);
            lang.when(() -> Lang.of(game)).thenReturn(SupportedLanguage.EN);

            LookAgendaService.lookAtAgendas(game, player, 2, false);

            messages.verify(() ->
                    MessageHelper.sendMessageEmbedsToCardsInfoThread(eq(player), anyString(), outgoing.capture()));
            assertThat(outgoing.getValue()).hasSize(2);
            assertThat(outgoing.getValue().getFirst().getTitle()).contains("Проверка голосования");
            MessageEmbed hidden = outgoing.getValue().getLast();
            assertThat(hidden.getTitle()).contains("Нет сведений").doesNotContain("Constitution", "Г");
            assertThat(hidden.getDescription()).isEqualTo("Эта повестка находится у одного из игроков");
        }
    }

    @Test
    void relicAndColoredNoteEmbedsUseLocalizedNamesAndPreserveTheirDetails() {
        var relic = Mapper.getRelic("obsidian");
        var note = Mapper.getPromissoryNote("red_sftt");
        try (var mapper = mockStatic(Mapper.class, CALLS_REAL_METHODS)) {
            mapper.when(Mapper::getLocalizedText).thenReturn(localized);

            var originalRelic = relic.getRepresentationEmbed(true, true);
            var translatedRelic = relic.getRepresentationEmbed(true, true, SupportedLanguage.RU);
            assertThat(translatedRelic.getTitle()).contains("Проверка реликвии");
            assertThat(translatedRelic.getDescription()).isEqualTo(originalRelic.getDescription());
            assertThat(translatedRelic.getFooter().getText())
                    .isEqualTo(originalRelic.getFooter().getText().replace("Source: ", "Источник: "));
            assertThat(Mapper.getRelic("shard")
                            .getRepresentationEmbed(SupportedLanguage.RU)
                            .getTitle())
                    .isEqualTo(Mapper.getRelic("shard").getRepresentationEmbed().getTitle());

            var originalNote = note.getRepresentationEmbed(false, true, true);
            var translatedNote = note.getRepresentationEmbed(false, true, true, SupportedLanguage.RU);
            assertThat(translatedNote.getTitle()).contains("Проверка обещания", "(red)");
            assertThat(originalNote.getTitle()).contains(note.getName());
            assertThat(translatedNote.getDescription()).isEqualTo(originalNote.getDescription());
            assertThat(translatedNote.getFooter().getText())
                    .isEqualTo(originalNote
                            .getFooter()
                            .getText()
                            .replace("Source: ", "Источник: ")
                            .replace(
                                    "Play area card. Sent directly to play area when received.",
                                    "Карта игровой зоны. При получении сразу помещается в игровую зону.")
                            .replace(
                                    "Play area card. Must be played from hand to enter play area.",
                                    "Карта игровой зоны. Чтобы поместить её в игровую зону, разыграйте её с руки.")
                            .replace("Attachment: ", "Прикрепление: "));
            assertThat(note.getRepresentationEmbed(true, false, false, SupportedLanguage.RU)
                            .getDescription())
                    .isNull();
        }
    }

    private void writeOverlay(String type, String content) throws IOException {
        Path dir = Files.createDirectories(overlays.resolve("ru").resolve(type));
        Files.writeString(dir.resolve("test.json"), content);
    }
}
