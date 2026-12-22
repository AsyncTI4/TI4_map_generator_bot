package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import com.ibm.icu.text.MessagePattern;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Codes such as "infantry", Arg.yesNo(...) and Arg.spaceOrPlanet(...) pick a branch of a {name, select, ...} in the message.
 * ICU renders the "other" branch for a code it does not know, so a typo would show the wrong text without any error.
 * One message can be used from several places, so its codes are collected from all of them before they are compared.
 * Only .with(...) calls chained onto Msg.of("key") are seen, or added later as msg = msg.with(...) to a variable that
 * was declared as Msg msg = Msg.of("key").
 */
class ChoiceArgsTest {

    private static final Path MAIN_SOURCES = Path.of("src", "main", "java");
    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");

    private static final Pattern MSG_OF = Pattern.compile("\\bMsg\\.of\\(\\s*\"([^\"]+)\"\\s*\\)");
    private static final Pattern DECLARED = Pattern.compile("\\bMsg (\\w+) =\\s*Msg\\.of\\(\\s*\"([^\"]+)\"\\s*\\)");
    private static final Pattern REASSIGNED = Pattern.compile("\\b(\\w+) = \\1(?=\\s*\\.\\s*with)");
    private static final Pattern NEXT_CALL = Pattern.compile("\\s*\\.\\s*with\\w*\\(");
    private static final Pattern PLAIN_ARG = Pattern.compile("^\\s*\"(\\w+)\",\\s*(.*)$", Pattern.DOTALL);
    private static final Pattern HELPER_ARG =
            Pattern.compile("^\\s*\"(\\w+)\",\\s*Arg\\.(yesNo|spaceOrPlanet)\\((.*)\\)\\s*$", Pattern.DOTALL);
    private static final Pattern RESULT_LITERAL = Pattern.compile("(?:^|[?:])\\s*\"(\\w+)\"\\s*(?=:|$)");

    /**
     * Some codes are only known at runtime when a call passes a variable. A helper always gives a code, while a plain value
     * is only a code when the message selects on it.
     */
    private record Choice(String key, String name, Set<String> codes, boolean runtimeCodes, boolean fromHelper) {}

    @Test
    void everyChoiceMatchesTheOptionsOfItsMessage() throws IOException {
        List<BundleChecks.BundleFile> bundles = BundleChecks.check(
                        MAIN_RESOURCES, "i18n", IcuMessageSources.BASENAMES, "i18n/messages")
                .files();
        List<Choice> choices = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN_SOURCES)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                choices.addAll(choices(Files.readString(file)));
            }
        }

        List<String> problems = new ArrayList<>();
        for (Choice choice : merged(choices)) {
            for (BundleChecks.BundleFile bundle : bundles) {
                String text = bundle.entries().get(choice.key());
                if (text != null) {
                    problems(choice, text)
                            .forEach(problem -> problems.add(bundle.path().getFileName() + ": " + problem));
                }
            }
        }

        assertThat(choices).hasSizeGreaterThan(200);
        assertThat(problems).isEmpty();
    }

    @Test
    void selfTestReadsChoicesFromSource() {
        assertThat(choices("""
                Msg.of("a.one")
                        .withPlayer(p, PlayerForm.UNFOGGED)
                        .with("text", f(")", x))
                        .with("place", Arg.spaceOrPlanet("space".equals(name)))
                        .with("how", q ? "queue" : "x".equals(y) ? "auto" : "other")
                        .build(game);
                Msg.of("a.two").with("result", result.option).with("many", Arg.yesNo(n > 1))
                        .with("trait", shown ? trait : "none");
                """))
                .containsExactly(
                        new Choice("a.one", "text", Set.of(), true, false),
                        new Choice("a.one", "place", Set.of("space", "planet"), false, true),
                        new Choice("a.one", "how", Set.of("queue", "auto", "other"), false, false),
                        new Choice("a.two", "result", Set.of(), true, false),
                        new Choice("a.two", "many", Set.of("yes", "no"), false, true),
                        new Choice("a.two", "trait", Set.of("none"), true, false));
    }

    @Test
    void selfTestReportsMismatches() {
        Choice moved = new Choice("a.x", "moved", Set.of("yes", "no"), false, true);
        assertThat(problems(moved, "Moved{moved, select, yes{ from {origin}} other{}}."))
                .isEmpty();
        assertThat(problems(moved, "Moved{moved, select, ye{ from {origin}} other{}}."))
                .hasSize(2);
        assertThat(problems(moved, "Moved {moved}.")).hasSize(1);

        Choice how = new Choice("a.y", "how", Set.of("auto", "force", "other"), false, false);
        assertThat(problems(how, "{how, select, auto{A} force{F} other{O}}")).isEmpty();
        assertThat(problems(how, "{how, select, auto{A} other{O}}")).hasSize(1);

        Choice runtime = new Choice("a.z", "result", Set.of(), true, false);
        assertThat(problems(runtime, "{result, select, any{A} other{O}}")).isEmpty();
        assertThat(problems(runtime, "{result}")).isEmpty();
    }

    @Test
    void selfTestCollectsCodesFromEveryCall() {
        String text = "Move {unit, select, infantry{I} mech{M} other{?}}";
        List<Choice> calls = choices("""
                Msg.of("a.x").with("unit", "infantry");
                Msg.of("a.x").with("unit", "mech");
                """);
        assertThat(merged(calls))
                .hasSize(1)
                .allSatisfy(choice -> assertThat(problems(choice, text)).isEmpty());

        List<Choice> reassigned = choices("""
                Msg move = Msg.of("a.x").with("unit", "infantry");
                if (mech) move = move.with("unit", "mech");
                """);
        assertThat(merged(reassigned))
                .containsExactly(new Choice("a.x", "unit", Set.of("infantry", "mech"), false, false));

        List<Choice> typo = choices("""
                Msg.of("a.x").with("unit", "infantry");
                Msg.of("a.x").with("unit", "mceh");
                """);
        assertThat(problems(merged(typo).getFirst(), text)).hasSize(1);
    }

    private static List<Choice> merged(List<Choice> choices) {
        Map<String, Choice> byArgument = new TreeMap<>();
        for (Choice choice : choices) {
            byArgument.merge(choice.key() + " " + choice.name(), choice, (a, b) -> {
                Set<String> codes = new TreeSet<>(a.codes());
                codes.addAll(b.codes());
                return new Choice(
                        a.key(),
                        a.name(),
                        codes,
                        a.runtimeCodes() || b.runtimeCodes(),
                        a.fromHelper() || b.fromHelper());
            });
        }
        return List.copyOf(byArgument.values());
    }

    private static List<String> problems(Choice choice, String text) {
        Set<String> options = selectOptions(text).get(choice.name());
        String where = choice.key() + " {" + choice.name() + "}";
        if (options == null) return choice.fromHelper() ? List.of(where + " is not a select") : List.of();

        List<String> problems = new ArrayList<>();
        Set<String> unknownOptions = new TreeSet<>(options);
        unknownOptions.removeAll(choice.codes());
        unknownOptions.remove("other");
        if (!unknownOptions.isEmpty() && !choice.runtimeCodes())
            problems.add(where + " has options no code picks: " + unknownOptions);

        // One code may be left to the "other" branch, as "no" usually is.
        Set<String> unmatchedCodes = new TreeSet<>(choice.codes());
        unmatchedCodes.removeAll(options);
        int allowed = choice.codes().contains("other") ? 0 : 1;
        if (unmatchedCodes.size() > allowed) problems.add(where + " has no option for " + unmatchedCodes);
        return problems;
    }

    private static Map<String, Set<String>> selectOptions(String text) {
        MessagePattern pattern = new MessagePattern(text);
        Map<String, Set<String>> options = new TreeMap<>();
        for (int i = 0; i < pattern.countParts(); i++) {
            MessagePattern.Part start = pattern.getPart(i);
            if (start.getType() != MessagePattern.Part.Type.ARG_START
                    || start.getArgType() != MessagePattern.ArgType.SELECT) {
                continue;
            }
            Set<String> names =
                    options.computeIfAbsent(pattern.getSubstring(pattern.getPart(i + 1)), name -> new TreeSet<>());
            int limit = pattern.getLimitPartIndex(i);
            for (int j = i + 2; j < limit; j++) {
                MessagePattern.Part part = pattern.getPart(j);
                if (part.getType() == MessagePattern.Part.Type.ARG_SELECTOR) {
                    names.add(pattern.getSubstring(part));
                } else if (part.getType() == MessagePattern.Part.Type.MSG_START) {
                    j = pattern.getLimitPartIndex(j);
                }
            }
        }
        return options;
    }

    private static List<Choice> choices(String source) {
        List<Choice> choices = new ArrayList<>();
        Matcher message = MSG_OF.matcher(source);
        while (message.find()) {
            choices.addAll(chainedChoices(source, message.group(1), message.end()));
        }
        Matcher reassigned = REASSIGNED.matcher(source);
        while (reassigned.find()) {
            String key = declaredKey(source.substring(0, reassigned.start()), reassigned.group(1));
            if (key != null) choices.addAll(chainedChoices(source, key, reassigned.end()));
        }
        return choices;
    }

    private static String declaredKey(String before, String variable) {
        String key = null;
        Matcher declared = DECLARED.matcher(before);
        while (declared.find()) {
            if (declared.group(1).equals(variable)) key = declared.group(2);
        }
        return key;
    }

    private static List<Choice> chainedChoices(String source, String key, int from) {
        List<Choice> choices = new ArrayList<>();
        Matcher call = NEXT_CALL.matcher(source).region(from, source.length());
        while (call.lookingAt()) {
            int end = closingParenthesis(source, call.end());
            String arguments = source.substring(call.end(), end);
            Matcher helper = HELPER_ARG.matcher(arguments);
            Matcher plain = PLAIN_ARG.matcher(arguments);
            if (helper.find()) {
                Set<String> codes = "yesNo".equals(helper.group(2)) ? Set.of("yes", "no") : Set.of("space", "planet");
                choices.add(new Choice(key, helper.group(1), codes, false, true));
            } else if (plain.find()) {
                String value = plain.group(2);
                choices.add(new Choice(key, plain.group(1), codes(value), hasRuntimeResult(value), false));
            }
            call.region(end + 1, source.length());
        }
        return choices;
    }

    private static Set<String> codes(String argument) {
        Set<String> codes = new TreeSet<>();
        Matcher literal = RESULT_LITERAL.matcher(argument);
        while (literal.find()) {
            codes.add(literal.group(1));
        }
        return codes;
    }

    /** A ternary chain has one result more than it has question marks. */
    private static boolean hasRuntimeResult(String argument) {
        long questionMarks = argument.chars().filter(c -> c == '?').count();
        return RESULT_LITERAL.matcher(argument).results().count() < questionMarks + 1;
    }

    private static int closingParenthesis(String source, int from) {
        int depth = 0;
        boolean quoted = false;
        for (int i = from; i < source.length(); i++) {
            char c = source.charAt(i);
            if (quoted && c == '\\') {
                i++;
            } else if (c == '"') {
                quoted = !quoted;
            } else if (!quoted && c == '(') {
                depth++;
            } else if (!quoted && c == ')' && depth-- == 0) {
                return i;
            }
        }
        throw new IllegalArgumentException("Unbalanced parentheses");
    }
}
