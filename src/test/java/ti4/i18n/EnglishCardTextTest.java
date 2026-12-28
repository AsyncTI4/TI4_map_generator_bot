package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * A card's {@code getName()}, {@code getNameRepresentation()}, {@code getRepresentation(false)} and
 * {@code getRepresentationEmbed()} are always English. Put into a {@code Msg} or sent as an embed they leave an English
 * card inside a translated message, which no other check sees: the sentence itself has a translation.
 *
 * Use {@code Arg.model(ModelType.TECHNOLOGY, id)}, {@code localizedName(Lang.of(game))} or the overload that takes a
 * language.
 */
class EnglishCardTextTest {

    private static final Path MAIN_SOURCES = Path.of("src", "main", "java");

    private static final String CARD =
            "(?:Leader|Technology|Relic|ActionCard|PromissoryNote|Agenda|SecretObjective|PublicObjective|Explore"
                    + "|Breakthrough|Unit|Ability|Planet)";
    private static final Pattern CARD_VARIABLE = Pattern.compile("\\b" + CARD + "Model (\\w+)\\b");
    private static final Pattern CARD_LOOKUP =
            Pattern.compile("Mapper\\.get(?:" + CARD + "|Tech)\\([^()]*(?:\\([^()]*\\))?[^()]*\\)");
    /** An English name followed by a language is the fallback of a translated lookup. */
    private static final String ENGLISH_NAME =
            "\\.(?:getName|getNameRepresentation|getSimpleRepresentation|getRepresentation)\\((?:true|false)?\\)(?!,\\s*\\w*[lL]ang)";

    private static final Pattern ARGUMENT_NAME = Pattern.compile("\\.with\\(\\s*\"\\w+\",");

    /** Homebrew without Russian text, and models that are read for a public log rather than a game channel. */
    private static final Set<String> HOMEBREW_NAMES = Set.of(
            "homebrew",
            "thirtyk",
            "theodisi",
            "bluereverie",
            "ignisaurora",
            "acd2",
            "monuments",
            "replay",
            "ai",
            "twilight_kart");

    private static final Set<String> HOMEBREW_FILES = Set.of(
            "AlfheimLegendaryButtonHandler.java",
            "BlueReverieHelper.java",
            "DSHelperBreakthroughs.java",
            "HydromorphicHelper.java",
            "IxthLegendaryButtonHandler.java",
            "MutagenService.java",
            "RetreatButtonHandler.java");

    /** Kaltrim's and Toldar's cards, Mirveda's heist objectives and placing a monument are homebrew. */
    private static final Set<String> FILES_WITH_SOME_HOMEBREW_EMBEDS =
            Set.of("ButtonHelperAbilities.java", "ButtonHelperFactionSpecific.java", "ButtonHelperModifyUnits.java");

    @Test
    void messagesNameCardsInTheirOwnLanguage() throws IOException {
        List<String> found = new ArrayList<>();
        for (Path file : javaFiles()) {
            String source = Files.readString(file);
            englishNamesInMessages(source).forEach(text -> found.add(file.getFileName() + ": " + text));
        }
        assertThat(found).isEmpty();
    }

    @Test
    void cardsAreShownInTheLanguageOfTheGame() throws IOException {
        List<String> found = new ArrayList<>();
        for (Path file : javaFiles()) {
            String name = file.getFileName().toString();
            if (isHomebrew(file) || isCommand(file) || FILES_WITH_SOME_HOMEBREW_EMBEDS.contains(name)) {
                continue;
            }
            englishEmbeds(Files.readString(file)).forEach(text -> found.add(name + ": " + text));
        }
        assertThat(found).isEmpty();
    }

    @Test
    void selfTest() {
        String sample = String.join(
                "\n",
                "void sample(Game game, TechnologyModel tech, Game other) {",
                "    Msg.of(\"a.b\").with(\"tech\", tech.getName());",
                "    Msg.of(\"a.b\").with(\"tech\", tech == null ? \"\" : tech.getRepresentation(false));",
                "    Msg.of(\"a.b\").with(\"relic\", Mapper.getRelic(id.replace(\"a\", \"b\")).getName());",
                "    Msg.of(\"a.b\").with(\"tech\", tech.localizedName(Lang.of(game)));",
                "    Msg.of(\"a.b\").with(\"game\", other.getName());",
                "    log(tech.getName());",
                "    send(tech.getRepresentationEmbed());",
                "    send(tech.getRepresentationEmbed(false, false, Lang.of(game)));",
                "}");

        assertThat(englishNamesInMessages(sample)).hasSize(3);
        assertThat(englishEmbeds(sample)).hasSize(1);
    }

    private static List<String> englishNamesInMessages(String source) {
        Pattern englishName = Pattern.compile(cardExpression(source) + ENGLISH_NAME);
        List<String> found = new ArrayList<>();
        Matcher argument = ARGUMENT_NAME.matcher(source);
        while (argument.find()) {
            String value = source.substring(argument.end(), endOfCall(source, argument.end()));
            Matcher matcher = englishName.matcher(value);
            if (matcher.find()) {
                found.add(matcher.group());
            }
        }
        return found;
    }

    private static List<String> englishEmbeds(String source) {
        return Pattern.compile(cardExpression(source) + "\\.getRepresentationEmbed\\((?:true|false|, )*\\)")
                .matcher(source)
                .results()
                .map(match -> match.group())
                .toList();
    }

    private static String cardExpression(String source) {
        Set<String> variables = new HashSet<>();
        Matcher declaration = CARD_VARIABLE.matcher(source);
        while (declaration.find()) {
            variables.add(declaration.group(1));
        }
        String lookup = CARD_LOOKUP.pattern();
        return variables.isEmpty()
                ? "(?:" + lookup + ")"
                : "(?:" + lookup + "|\\b(?:" + String.join("|", variables) + "))";
    }

    private static int endOfCall(String source, int start) {
        int depth = 0;
        for (int i = start; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '(') depth++;
            if (c == ')' && depth-- == 0) return i;
        }
        return source.length();
    }

    private static List<Path> javaFiles() throws IOException {
        try (Stream<Path> files = Files.walk(MAIN_SOURCES)) {
            return files.filter(path -> path.toString().endsWith(".java")).toList();
        }
    }

    private static boolean isHomebrew(Path file) {
        if (HOMEBREW_FILES.contains(file.getFileName().toString())) {
            return true;
        }
        for (Path part : file) {
            if (HOMEBREW_NAMES.contains(part.toString())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isCommand(Path file) {
        return file.toString().replace('\\', '/').contains("/commands/");
    }
}
