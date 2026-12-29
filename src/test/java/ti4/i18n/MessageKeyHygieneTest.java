package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Keeps message keys easy to find and reuse: the same English text lives under one key, and keys are named after what
 * the text is about, not after a Java class or a catch-all section.
 */
class MessageKeyHygieneTest {

    private static final Path MAIN_SOURCES = Path.of("src", "main", "java");
    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");
    private static final Path DUPLICATE_ALLOWLIST =
            Path.of("src", "test", "resources", "i18n", "duplicate_text_allowlist.txt");

    /** A button label and a sentence may need different translations, so text is only compared within one kind. */
    private static final Pattern KIND =
            Pattern.compile("\\.(button|select|placeholder|modalTitle|modalLabel|embedField|embedTitle)$");

    /**
     * Clauses that still depend on the text around them: a reason or place handed to a message that many callers share,
     * the last line of a list of any length, a label that follows a unit icon, or a word used by code whose own text is not localized yet. An optional
     * clause of one message does not belong here, it goes inside that message as {x, select, yes{...} other{}}.
     */
    private static final Set<String> ALLOWED_CONTINUATIONS = Set.of(
            "agenda.extra.sanction",
            "agenda.voteCount.xxchaAlliance",
            "agenda.voteCount.xxchaCommander",
            "combat.combatRoll.on",
            "common.mahactTokens.reason.exchangeProgram",
            "common.mahactTokens.reason.firesOfTheGashlai",
            "common.mahactTokens.reason.malevolency",
            "common.payment.freelancers",
            "common.payment.totalBoth",
            "common.payment.totalInfluence",
            "common.payment.totalResources",
            "faction.mahactTokens.reason.geneticRecombination",
            "homebrew.migoAbility.afterGainingControlOf",
            "homebrew.migoAbility.fromTheirNevermenOn",
            "homebrew.monuments.onPlanet.button",
            "homebrew.zephyrionUnit.on",
            "setup.draft.next",
            "tactical.reaction.neuroReason",
            "turn.spendable.tradeGoods");

    private static final Pattern CONTINUATION = Pattern.compile(
            "^(?:\\\\u0020|\\s)*(?:[,.;:!?](?!\\.\\.)|(?:and|or|but|due to|for|on|in|at|from|to|by|with|of|as"
                    + "|after|than|into)\\s)|,(?:\\\\u0020|\\s)*$");
    // A faction's own emoji (`flavorFaction.getFactionEmoji()`) is fine; a player's names their faction in Fog of War.
    private static final Pattern RAW_FACTION_EMOJI =
            Pattern.compile("\\.with\\(\\s*\"\\w+\",\\s*(?!\\w*[fF]action\\.)[\\w.()]+\\.getFactionEmoji\\(\\)\\s*\\)");
    private static final Pattern RAW_PLAYER =
            Pattern.compile("\\.with\\(\\s*\"player\",\\s*(?:Arg\\.raw\\(\\s*)?\\w+\\."
                    + "getRepresentation(?:|NoPing|Unfogged|UnfoggedNoPing)\\(\\)");

    private static final Pattern ARGUMENT_NAME = Pattern.compile("(?<=\\{)\\w+(?=\\s*[,}])");
    private static final Pattern END_PUNCTUATION = Pattern.compile("[.:!]+$");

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
                .as("These keys have the same English text apart from argument names, capitals or end punctuation."
                        + " Reuse one key, or if the translations must differ add the"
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
    void messagesDoNotStartMidSentence() throws IOException {
        Map<String, String> entries = messageEntries();
        entries.keySet().removeAll(ALLOWED_CONTINUATIONS);

        assertThat(continuations(entries))
                .as("Write the whole sentence in one message: '{player}, please ...' with withPlayer, and optional"
                        + " clauses as {x, select, yes{ and ...} other{}}")
                .isEmpty();
    }

    @Test
    void playersArePassedAsPlayerArguments() throws IOException {
        assertThat(sourcesMatching(RAW_PLAYER))
                .as("Use withPlayer(player, PlayerForm.X) or Arg.player(player, PlayerForm.X) instead of the text")
                .isEmpty();
    }

    @Test
    void factionEmojisArePassedFogSafe() throws IOException {
        assertThat(sourcesMatching(RAW_FACTION_EMOJI))
                .as(
                        "getFactionEmoji() names the faction in Fog of War. Use withFaction(player), withPlayer(player, PlayerForm.FACTION_EMOJI)"
                                + " or Arg.player(player, PlayerForm.FACTION_EMOJI)")
                .isEmpty();
    }

    @Test
    void selfTestReportsRawFactionEmojis() {
        assertThat(RAW_FACTION_EMOJI
                        .matcher(".with(\"faction\", player.getFactionEmoji())")
                        .find())
                .isTrue();
        assertThat(RAW_FACTION_EMOJI
                        .matcher(".with(\"emoji\", flavorFaction.getFactionEmoji())")
                        .find())
                .isFalse();
    }

    private static List<String> sourcesMatching(Pattern pattern) throws IOException {
        List<String> matching = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN_SOURCES)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                if (pattern.matcher(Files.readString(file)).find()) {
                    matching.add(file.toString());
                }
            }
        }
        return matching;
    }

    @Test
    void selfTestReportsContinuationsAndRawPlayers() {
        assertThat(continuations(Map.of(
                        "a.x", ", please choose.",
                        "a.y", "...and more",
                        "a.z", "{player}, hello",
                        "a.reason", "\\u0020due to _Neuroglaive_",
                        "a.dangling", "After the others are done,",
                        "a.forbidden", "forbidden")))
                .containsExactlyInAnyOrder("a.x", "a.reason", "a.dangling");
        assertThat(RAW_PLAYER
                        .matcher(".with(\"player\", p1.getRepresentationNoPing())")
                        .find())
                .isTrue();
        assertThat(RAW_PLAYER
                        .matcher(".with(\"player\", Arg.raw(p1.getRepresentation()))")
                        .find())
                .isTrue();
        assertThat(RAW_PLAYER.matcher(".withPlayer(p1, PlayerForm.UNFOGGED)").find())
                .isFalse();
    }

    @Test
    void selfTestReportsDuplicatesAndBadNames() {
        Map<String, String> entries = Map.of(
                "turn.end.button", "End Turn",
                "scs.finish.button", "End Turn",
                "status.turnEnded", "End Turn",
                "common.done.button", "Done");
        assertThat(duplicateGroups(entries)).containsExactly(Set.of("turn.end.button", "scs.finish.button"));

        assertThat(duplicateGroups(Map.of(
                        "tech.ready", "{player} readied {tech}.",
                        "planet.ready", "{player} Readied {planet}",
                        "leader.ready", "{player} readied {player}.")))
                .containsExactly(Set.of("tech.ready", "planet.ready"));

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
                .computeIfAbsent(kindOf(key) + "|" + comparable(text), k -> new TreeSet<>())
                .add(key));
        return keysByText.values().stream().filter(keys -> keys.size() > 1).collect(Collectors.toSet());
    }

    /** Drops what does not make a new message: argument names, capital letters and the punctuation at the end. */
    private static String comparable(String text) {
        Map<String, String> argumentNumbers = new HashMap<>();
        String numbered = ARGUMENT_NAME
                .matcher(text)
                .replaceAll(match ->
                        argumentNumbers.computeIfAbsent(match.group(), name -> String.valueOf(argumentNumbers.size())));
        return END_PUNCTUATION
                .matcher(numbered.strip().toLowerCase(Locale.ROOT))
                .replaceAll("");
    }

    private static String kindOf(String key) {
        Matcher matcher = KIND.matcher(key);
        return matcher.find() ? matcher.group(1) : "message";
    }

    private static List<String> continuations(Map<String, String> entries) {
        return entries.entrySet().stream()
                .filter(entry -> CONTINUATION.matcher(entry.getValue()).find())
                .map(Map.Entry::getKey)
                .toList();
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
