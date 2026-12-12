package ti4.discord.interactions.commands.help;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.helpers.Storage;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.service.game.GameNameService;

class HelpFilesTest {

    private static final String FILE = "HowToPlayTI4.txt";

    @BeforeAll
    static void pointAtRepoResources() {
        // Same fallback as BaseTi4Test: outside docker the env var is unset.
        if (System.getenv(Storage.ENV_VAR_RESOURCE_PATH) == null) {
            Storage.setResourcePath("./src/main/resources");
        }
    }

    private static Function<String, String> lookup(Map<String, String> files, List<String> asked) {
        return name -> {
            asked.add(name);
            return files.get(name);
        };
    }

    @Test
    void englishReadsTheBaseFileWithoutProbingTranslations() {
        List<String> asked = new ArrayList<>();
        Function<String, String> lookup =
                lookup(Map.of(FILE, "/help/" + FILE, "ru/" + FILE, "/help/ru/" + FILE), asked);

        assertThat(HelpFiles.resolvePath(FILE, SupportedLanguage.EN, lookup)).isEqualTo("/help/" + FILE);
        assertThat(asked).containsExactly(FILE);
    }

    @Test
    void pseudoReadsTheBaseFile() {
        List<String> asked = new ArrayList<>();
        Function<String, String> lookup = lookup(Map.of(FILE, "/help/" + FILE, "en-XA/" + FILE, "/x"), asked);

        assertThat(HelpFiles.resolvePath(FILE, SupportedLanguage.PSEUDO, lookup))
                .isEqualTo("/help/" + FILE);
        assertThat(asked).containsExactly(FILE);
    }

    @Test
    void russianPrefersTheTranslatedFile() {
        List<String> asked = new ArrayList<>();
        Function<String, String> lookup =
                lookup(Map.of(FILE, "/help/" + FILE, "ru/" + FILE, "/help/ru/" + FILE), asked);

        assertThat(HelpFiles.resolvePath(FILE, SupportedLanguage.RU, lookup)).isEqualTo("/help/ru/" + FILE);
        assertThat(asked).containsExactly("ru/" + FILE);
    }

    @Test
    void russianFallsBackToTheBaseFile() {
        List<String> asked = new ArrayList<>();
        Function<String, String> lookup = lookup(Map.of(FILE, "/help/" + FILE), asked);

        assertThat(HelpFiles.resolvePath(FILE, SupportedLanguage.RU, lookup)).isEqualTo("/help/" + FILE);
        assertThat(asked).containsExactly("ru/" + FILE, FILE);
    }

    @Test
    void missingBaseFileResolvesToNull() {
        Function<String, String> lookup = lookup(Map.of(), new ArrayList<>());

        assertThat(HelpFiles.resolvePath(FILE, SupportedLanguage.EN, lookup)).isNull();
        assertThat(HelpFiles.resolvePath(FILE, SupportedLanguage.RU, lookup)).isNull();
    }

    @Test
    void hasTranslationOnlyProbesNonEnglishLanguages() {
        List<String> asked = new ArrayList<>();

        assertThat(HelpFiles.hasTranslation(FILE, lookup(Map.of(FILE, "/help/" + FILE), asked)))
                .isFalse();
        assertThat(asked).containsExactly("ru/" + FILE);
        assertThat(HelpFiles.hasTranslation(FILE, lookup(Map.of("ru/" + FILE, "/help/ru/" + FILE), new ArrayList<>())))
                .isTrue();
    }

    @Test
    void repositoryShipsNoTranslatedHelpFilesYet() {
        // Guards the "identical to master" claim: with no help/<lang>/ files, /help never loads a game.
        for (String file : List.of(
                "HowToPlayTI4.txt",
                "Absol.txt",
                "DS.txt",
                "FoWHelp.txt",
                "FoWPlusHelp.txt",
                "Monuments.txt",
                "NewPlayerIntro.txt")) {
            assertThat(HelpFiles.hasTranslation(file)).as(file).isFalse();
        }
    }

    @Test
    void readReturnsTheEnglishFileText() {
        assertThat(HelpFiles.read(FILE, SupportedLanguage.EN)).isNotBlank();
        assertThat(HelpFiles.read(FILE, SupportedLanguage.RU)).isEqualTo(HelpFiles.read(FILE, SupportedLanguage.EN));
        assertThat(HelpFiles.read("NoSuchHelpFile.txt", SupportedLanguage.EN)).isNull();
    }

    @Test
    void languageForSkipsGameLookupWhenNothingIsTranslated() {
        GenericInteractionCreateEvent event = mock(GenericInteractionCreateEvent.class);
        try (MockedStatic<GameNameService> gameNames = mockStatic(GameNameService.class);
                MockedStatic<Lang> lang = mockStatic(Lang.class)) {
            assertThat(HelpFiles.languageFor(event, FILE)).isEqualTo(SupportedLanguage.EN);

            gameNames.verify(() -> GameNameService.getGameNameFromChannel(any(Channel.class)), never());
            lang.verifyNoInteractions();
        }
        verifyNoInteractions(event);
    }
}
