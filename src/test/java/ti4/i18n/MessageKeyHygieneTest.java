package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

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
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Keeps message keys easy to find and reuse: the same English text lives under one key, and keys are named after what
 * the text is about, not after a Java class or a catch-all section.
 */
class MessageKeyHygieneTest {

    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");
    private static final Path DUPLICATE_ALLOWLIST =
            Path.of("src", "test", "resources", "i18n", "duplicate_text_allowlist.txt");

    /** A button label and a sentence may need different translations, so text is only compared within one kind. */
    private static final Pattern KIND =
            Pattern.compile("\\.(button|select|placeholder|modalTitle|modalLabel|embedField|embedTitle)$");

    private static final Pattern CLASS_NAMED_SECTION =
            Pattern.compile("\\.(?:(?:button|te|tk|dS)Helper\\w*|\\w+(?:Handlers?|ButtonHandler|Helper))(?=\\.)");
    private static final Pattern CATCH_ALL_SECTION =
            Pattern.compile("^common\\.(?:game|gameplay|faction|action|misc|other|text|message|button|buttons)\\.");

    @Test
    void sameEnglishTextLivesUnderOneKey() throws IOException {
        Set<Set<String>> allowed = allowedGroups();
        Set<Set<String>> duplicates = duplicateGroups(messageEntries());

        Set<Set<String>> unexpected = duplicates.stream()
                .filter(group -> allowed.stream().noneMatch(allowedGroup -> allowedGroup.containsAll(group)))
                .collect(Collectors.toSet());

        assertThat(unexpected)
                .as("These keys have identical English text. Reuse one key, or if the translations must differ add the"
                        + " group to " + DUPLICATE_ALLOWLIST)
                .isEmpty();
    }

    @Test
    void duplicateAllowlistHasNoStaleGroups() throws IOException {
        assertThat(duplicateGroups(messageEntries()))
                .as("Remove groups from " + DUPLICATE_ALLOWLIST + " once their keys no longer share the same text")
                .containsAll(allowedGroups());
    }

    @Test
    void keysAreNotNamedAfterClassesOrCatchAlls() throws IOException {
        assertThat(badlyNamed(messageEntries().keySet()))
                .as("Name the section after the feature or component the text is about")
                .isEmpty();
    }

    @Test
    void selfTestReportsDuplicatesAndBadNames() {
        Map<String, String> entries = Map.of(
                "turn.end.button", "End Turn",
                "scs.finish.button", "End Turn",
                "status.turnEnded", "End Turn",
                "common.done.button", "Done");
        assertThat(duplicateGroups(entries)).containsExactly(Set.of("turn.end.button", "scs.finish.button"));

        assertThat(badlyNamed(Set.of(
                        "common.game.x",
                        "faction.buttonHelperHeroes.x",
                        "homebrew.ashenAbilityHandler.x.button",
                        "common.gameEnd.x",
                        "faction.yin.x")))
                .containsExactlyInAnyOrder(
                        "common.game.x", "faction.buttonHelperHeroes.x", "homebrew.ashenAbilityHandler.x.button");
    }

    private static Map<String, String> messageEntries() throws IOException {
        List<String> messageBasenames = IcuMessageSources.MESSAGE_AREAS.stream()
                .map(IcuMessageSources::messageBasename)
                .toList();
        BundleChecks.Result result = BundleChecks.check(MAIN_RESOURCES, "i18n", messageBasenames, "i18n/messages");
        Map<String, String> entries = new TreeMap<>();
        result.baseFiles().values().forEach(file -> entries.putAll(file.entries()));
        return entries;
    }

    private static Set<Set<String>> duplicateGroups(Map<String, String> entries) {
        Map<String, Set<String>> keysByText = new TreeMap<>();
        entries.forEach((key, text) -> keysByText
                .computeIfAbsent(kindOf(key) + "|" + text, k -> new TreeSet<>())
                .add(key));
        return keysByText.values().stream().filter(keys -> keys.size() > 1).collect(Collectors.toSet());
    }

    private static String kindOf(String key) {
        Matcher matcher = KIND.matcher(key);
        return matcher.find() ? matcher.group(1) : "message";
    }

    private static List<String> badlyNamed(Set<String> keys) {
        List<String> bad = new ArrayList<>();
        for (String key : keys) {
            if (CLASS_NAMED_SECTION.matcher(key).find()
                    || CATCH_ALL_SECTION.matcher(key).find()) {
                bad.add(key);
            }
        }
        return bad;
    }

    private static Set<Set<String>> allowedGroups() throws IOException {
        return Files.readAllLines(DUPLICATE_ALLOWLIST).stream()
                .map(String::strip)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .map(line -> Set.of(line.split("\\s+")))
                .collect(Collectors.toSet());
    }
}
