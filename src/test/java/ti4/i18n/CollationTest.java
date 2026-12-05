package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import ti4.model.ActionCardModel;
import ti4.model.ColorModel;
import ti4.model.DeckModel;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.StrategyCardSetModel;
import ti4.model.TechnologyModel;
import ti4.model.TileHelper;
import ti4.testUtils.BaseTi4Test;

class CollationTest extends BaseTi4Test {

    // Glyph-coverage test data only: single Cyrillic letters, no words. Listed in Russian alphabetical order,
    // which differs from code point order for YO (U+0451 sorts after YA by code point, after YE alphabetically).
    private static final List<String> CYRILLIC_ALPHABET = List.of(
            "а", "б", "в", "г", "д", "е", "ё", "ж", "з", "и", "й", "к", "л", "м", "н", "о", "п", "р", "с", "т", "у",
            "ф", "х", "ц", "ч", "ш", "щ", "ъ", "ы", "ь", "э", "ю", "я");

    @Test
    void englishIgnoringCaseIsExactlyCaseInsensitiveOrder() {
        List<String> corpus = labelCorpus();
        assertThat(corpus).hasSizeGreaterThan(500);

        assertThat(sorted(corpus, Collation.ignoringCase(SupportedLanguage.EN)))
                .containsExactlyElementsOf(sorted(corpus, String.CASE_INSENSITIVE_ORDER));
        assertThat(Collation.ignoringCase(SupportedLanguage.EN)).isSameAs(String.CASE_INSENSITIVE_ORDER);
    }

    @Test
    void englishNaturalIsExactlyNaturalOrder() {
        List<String> corpus = labelCorpus();

        assertThat(sorted(corpus, Collation.natural(SupportedLanguage.EN)))
                .containsExactlyElementsOf(sorted(corpus, Comparator.naturalOrder()));
    }

    @Test
    void pseudoSortsAsEnglish() {
        List<String> corpus = labelCorpus();

        assertThat(sorted(corpus, Collation.ignoringCase(SupportedLanguage.PSEUDO)))
                .containsExactlyElementsOf(sorted(corpus, String.CASE_INSENSITIVE_ORDER));
        assertThat(sorted(corpus, Collation.natural(SupportedLanguage.PSEUDO)))
                .containsExactlyElementsOf(sorted(corpus, Comparator.naturalOrder()));
    }

    @Test
    void russianCollatorOrdersCyrillicLettersAlphabetically() {
        List<String> shuffled = new ArrayList<>(CYRILLIC_ALPHABET);
        Collections.shuffle(shuffled, new Random(7));

        assertThat(sorted(shuffled, Collation.ignoringCase(SupportedLanguage.RU)))
                .containsExactlyElementsOf(CYRILLIC_ALPHABET);
        assertThat(sorted(shuffled, Collation.natural(SupportedLanguage.RU)))
                .containsExactlyElementsOf(CYRILLIC_ALPHABET);
        // Code point order puts YO last, which is why a collator is needed at all.
        assertThat(sorted(shuffled, Comparator.naturalOrder())).isNotEqualTo(CYRILLIC_ALPHABET);
    }

    @Test
    void russianIgnoringCaseMixesUpperAndLowerCase() {
        String upperA = "А";
        String lowerB = "б";
        String upperV = "В";

        assertThat(sorted(List.of(upperV, lowerB, upperA), Collation.ignoringCase(SupportedLanguage.RU)))
                .containsExactly(upperA, lowerB, upperV);
        assertThat(Collation.ignoringCase(SupportedLanguage.RU).compare("Mecatol", "mecatol"))
                .isZero();
        assertThat(Collation.natural(SupportedLanguage.RU).compare("Mecatol", "mecatol"))
                .isNotZero();
    }

    @Test
    void russianCollatorIsDeterministicForLatinLabels() {
        List<String> corpus = labelCorpus();
        List<String> first = sorted(corpus, Collation.ignoringCase(SupportedLanguage.RU));
        Collections.reverse(corpus);

        assertThat(sameOrder(
                        sorted(corpus, Collation.ignoringCase(SupportedLanguage.RU)),
                        first,
                        Collation.ignoringCase(SupportedLanguage.RU)))
                .isTrue();
    }

    @Test
    void russianCollatorIsSafeFromEightThreads() throws Exception {
        List<String> corpus = new ArrayList<>(labelCorpus());
        corpus.addAll(CYRILLIC_ALPHABET);
        corpus.addAll(CYRILLIC_ALPHABET.stream().map(String::toUpperCase).toList());
        Collections.shuffle(corpus, new Random(11));
        List<String> expectedCase = sorted(corpus, Collation.ignoringCase(SupportedLanguage.RU));
        List<String> expectedNatural = sorted(corpus, Collation.natural(SupportedLanguage.RU));

        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<Boolean>> jobs = new ArrayList<>();
            for (int i = 0; i < 64; i++) {
                long seed = i;
                jobs.add(() -> {
                    List<String> copy = new ArrayList<>(corpus);
                    Collections.shuffle(copy, new Random(seed));
                    List<String> natural = new ArrayList<>(copy);
                    copy.sort(Collation.ignoringCase(SupportedLanguage.RU));
                    natural.sort(Collation.natural(SupportedLanguage.RU));
                    // Labels that differ only in case tie under ignoringCase, so their relative order follows the
                    // shuffle.
                    return sameOrder(copy, expectedCase, Collation.ignoringCase(SupportedLanguage.RU))
                            && natural.equals(expectedNatural);
                });
            }
            for (Future<Boolean> result : pool.invokeAll(jobs)) {
                assertThat(result.get()).isTrue();
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static boolean sameOrder(List<String> actual, List<String> expected, Comparator<String> comparator) {
        if (actual.size() != expected.size()) return false;
        for (int i = 0; i < actual.size(); i++) {
            if (comparator.compare(actual.get(i), expected.get(i)) != 0) return false;
        }
        return true;
    }

    private static List<String> sorted(List<String> values, Comparator<String> comparator) {
        List<String> copy = new ArrayList<>(values);
        copy.sort(comparator);
        return copy;
    }

    private static List<String> labelCorpus() {
        List<String> labels = new ArrayList<>();
        TileHelper.getAllPlanetModels().stream().map(PlanetModel::getName).forEach(labels::add);
        Mapper.getTechs().values().stream().map(TechnologyModel::getName).forEach(labels::add);
        Mapper.getFactions().values().stream().map(FactionModel::getFactionName).forEach(labels::add);
        Mapper.getActionCards().values().stream().map(ActionCardModel::getName).forEach(labels::add);
        Mapper.getDecks().values().stream().map(DeckModel::getName).forEach(labels::add);
        Mapper.getStrategyCardSets().values().stream()
                .map(StrategyCardSetModel::getName)
                .forEach(labels::add);
        Mapper.getColors().stream().map(ColorModel::getName).forEach(labels::add);
        labels.removeIf(Objects::isNull);
        Collections.shuffle(labels, new Random(42));
        return labels;
    }
}
