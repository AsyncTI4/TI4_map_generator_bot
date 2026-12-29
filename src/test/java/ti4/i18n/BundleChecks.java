package ti4.i18n;

import com.ibm.icu.text.MessageFormat;
import com.ibm.icu.text.MessagePattern;
import com.ibm.icu.text.PluralRules;
import com.ibm.icu.util.ULocale;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Reusable bundle checks shared by {@link BundleIntegrityTest} (run against the real bundles) and its self-test (run
 * against deliberately broken fixtures). Every check returns human-readable problem strings instead of failing, so the
 * self-test can assert that each kind of breakage is reported.
 */
final class BundleChecks {

    /** A letter, one apostrophe, a letter: in ICU a lone ' starts quoting, so write '' instead. */
    // The bot misspells the Scepter of Emelpar as a joke in English only; translations write its real name.
    private static final Set<String> ARGUMENTS_TRANSLATIONS_MAY_OMIT = Set.of("scrambledScepter");

    private static final Pattern LONE_APOSTROPHE = Pattern.compile("(?<!')[\\p{L}]'(?!')[\\p{L}]");

    /** "key=  value" loses its leading whitespace when loaded; the value must use   instead. */
    private static final Pattern LEADING_WHITESPACE = Pattern.compile("^\\s*([^#!\\s][^=:]*?)\\s*[=:]([ \\t\\f]+)\\S");

    private static final Pattern LOCALE_SUFFIX = Pattern.compile("_([A-Za-z]{2,3}(?:_[A-Za-z0-9]+)*)");

    /** One parsed .properties file that belongs to a basename. */
    record BundleFile(String basename, String tag, Path path, Map<String, String> entries, List<String> rawLines) {

        boolean isBase() {
            return tag.isEmpty();
        }

        String area() {
            return basename.substring(basename.lastIndexOf('/') + 1);
        }

        ULocale locale() {
            return ULocale.forLanguageTag(tag.replace('_', '-'));
        }
    }

    record Result(List<BundleFile> files, List<String> problems) {

        List<String> translationProblems() {
            return problems.stream().filter(this::isInTranslation).toList();
        }

        /** Everything a developer can fix without touching a translated file. */
        List<String> englishProblems() {
            return problems.stream()
                    .filter(problem -> !isInTranslation(problem))
                    .toList();
        }

        private boolean isInTranslation(String problem) {
            return files.stream()
                    .filter(file -> !file.isBase())
                    .anyMatch(file -> problem.startsWith(file.basename() + "_" + file.tag() + ".properties"));
        }

        Map<String, BundleFile> baseFiles() {
            Map<String, BundleFile> bases = new LinkedHashMap<>();
            for (BundleFile file : files) {
                if (file.isBase()) {
                    bases.put(file.basename(), file);
                }
            }
            return bases;
        }
    }

    private BundleChecks() {}

    /**
     * @param root the directory basenames are relative to (src/main/resources for the real bundles)
     * @param scanDir the directory (relative to root) to scan for .properties files
     * @param basenames the basenames the message source loads
     * @param strictDir files under this directory (relative to root) must belong to a basename; "" means every file
     */
    static Result check(Path root, String scanDir, List<String> basenames, String strictDir) throws IOException {
        List<String> problems = new ArrayList<>();
        List<BundleFile> files = new ArrayList<>();

        List<Path> paths;
        Path scanRoot = root.resolve(scanDir);
        if (Files.isDirectory(scanRoot)) {
            try (Stream<Path> walk = Files.walk(scanRoot)) {
                paths = walk.filter(p -> p.toString().endsWith(".properties"))
                        .sorted()
                        .toList();
            }
        } else {
            paths = List.of();
        }

        for (Path path : paths) {
            String relative = root.relativize(path).toString().replace('\\', '/');
            String stem = relative.substring(0, relative.length() - ".properties".length());
            BundleFile file = matchBasename(stem, basenames, path);
            if (file == null) {
                if (strictDir.isEmpty() || relative.startsWith(strictDir + "/")) {
                    problems.add(relative + ": file matches no basename");
                }
                continue;
            }
            files.add(file);
        }

        for (String basename : basenames) {
            boolean hasBase =
                    files.stream().anyMatch(f -> f.isBase() && f.basename().equals(basename));
            if (!hasBase) {
                problems.add(basename + ": basename has no base .properties file");
            }
        }

        Map<String, String> keyOwner = new TreeMap<>();
        Result result = new Result(files, problems);
        Map<String, BundleFile> bases = result.baseFiles();

        for (BundleFile file : files) {
            String name = file.basename() + (file.isBase() ? "" : "_" + file.tag()) + ".properties";
            if ("en".equalsIgnoreCase(file.tag()) || file.tag().toLowerCase().startsWith("en_")) {
                problems.add(name + ": English lives only in the base file, remove the _en file");
            }
            checkRawLines(name, file, problems);
            for (Map.Entry<String, String> entry : new TreeMap<>(file.entries()).entrySet()) {
                checkEntry(name, file, entry.getKey(), entry.getValue(), problems);
            }
            if (file.isBase()) {
                for (String key : file.entries().keySet()) {
                    String previous = keyOwner.putIfAbsent(key, file.basename());
                    if (previous != null) {
                        problems.add(key + ": key appears in more than one base file (" + previous + ", "
                                + file.basename() + ")");
                    }
                }
            } else {
                checkAgainstBase(name, file, bases.get(file.basename()), problems);
            }
        }
        return result;
    }

    private static BundleFile matchBasename(String stem, List<String> basenames, Path path) throws IOException {
        for (String basename : basenames) {
            if (stem.equals(basename)) {
                return load(basename, "", path);
            }
            if (stem.startsWith(basename + "_")) {
                Matcher matcher = LOCALE_SUFFIX.matcher(stem.substring(basename.length()));
                if (matcher.matches()) {
                    return load(basename, matcher.group(1), path);
                }
            }
        }
        return null;
    }

    private static BundleFile load(String basename, String tag, Path path) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        Map<String, String> entries = new LinkedHashMap<>();
        for (String key : properties.stringPropertyNames()) {
            entries.put(key, properties.getProperty(key));
        }
        List<String> rawLines = Files.readAllLines(path, StandardCharsets.UTF_8);
        return new BundleFile(basename, tag, path, entries, rawLines);
    }

    private static void checkRawLines(String name, BundleFile file, List<String> problems) {
        for (String line : file.rawLines()) {
            Matcher matcher = LEADING_WHITESPACE.matcher(line);
            if (matcher.find()) {
                problems.add(name + " " + matcher.group(1).trim()
                        + ": leading whitespace after '=' is dropped when loaded, write \\u0020 instead");
            }
        }
    }

    private static void checkEntry(String name, BundleFile file, String key, String value, List<String> problems) {
        String where = name + " " + key;
        if (value.isEmpty()) {
            problems.add(where + ": empty value");
            return;
        }
        String prefix = key.contains(".") ? key.substring(0, key.indexOf('.')) : key;
        if (!prefix.equals(file.area())) {
            problems.add(where + ": key must start with '" + file.area() + ".'");
        }
        Matcher apostrophe = LONE_APOSTROPHE.matcher(value);
        if (apostrophe.find()) {
            problems.add(
                    where + ": lone apostrophe in '" + apostrophe.group() + "', write '' for a literal apostrophe");
        }
        MessagePattern pattern;
        try {
            pattern = new MessagePattern(value);
            new MessageFormat(value, ULocale.ENGLISH);
        } catch (IllegalArgumentException e) {
            problems.add(where + ": pattern does not parse: " + e.getMessage());
            return;
        }
        if (!file.isBase()) {
            checkPluralKeywords(where, file.locale(), pattern, problems);
        }
    }

    private static boolean argumentsMatch(Set<String> localizedArgs, Set<String> baseArgs) {
        Set<String> required = new TreeSet<>(baseArgs);
        required.removeAll(ARGUMENTS_TRANSLATIONS_MAY_OMIT);
        return baseArgs.containsAll(localizedArgs) && localizedArgs.containsAll(required);
    }

    private static void checkAgainstBase(String name, BundleFile file, BundleFile base, List<String> problems) {
        if (base == null) {
            return;
        }
        for (Map.Entry<String, String> entry : new TreeMap<>(file.entries()).entrySet()) {
            String key = entry.getKey();
            String baseValue = base.entries().get(key);
            if (baseValue == null) {
                problems.add(name + " " + key + ": key missing from the base file");
                continue;
            }
            Set<String> localizedArgs = argumentNames(entry.getValue());
            Set<String> baseArgs = argumentNames(baseValue);
            if (localizedArgs != null && baseArgs != null && !argumentsMatch(localizedArgs, baseArgs)) {
                problems.add(name + " " + key + ": argument names " + localizedArgs + " differ from base " + baseArgs);
            }
        }
    }

    /** Named and numbered arguments of a pattern, or null if it does not parse (reported elsewhere). */
    static Set<String> argumentNames(String value) {
        MessagePattern pattern;
        try {
            pattern = new MessagePattern(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
        Set<String> names = new TreeSet<>();
        for (int i = 0; i < pattern.countParts(); i++) {
            MessagePattern.Part part = pattern.getPart(i);
            if (part.getType() == MessagePattern.Part.Type.ARG_NAME
                    || part.getType() == MessagePattern.Part.Type.ARG_NUMBER) {
                names.add(pattern.getSubstring(part));
            }
        }
        return names;
    }

    private static void checkPluralKeywords(
            String where, ULocale locale, MessagePattern pattern, List<String> problems) {
        for (int i = 0; i < pattern.countParts(); i++) {
            MessagePattern.Part part = pattern.getPart(i);
            if (part.getType() != MessagePattern.Part.Type.ARG_START) {
                continue;
            }
            MessagePattern.ArgType argType = part.getArgType();
            PluralRules.PluralType pluralType;
            if (argType == MessagePattern.ArgType.PLURAL) {
                pluralType = PluralRules.PluralType.CARDINAL;
            } else if (argType == MessagePattern.ArgType.SELECTORDINAL) {
                pluralType = PluralRules.PluralType.ORDINAL;
            } else {
                continue;
            }
            Set<String> selectors = directSelectors(pattern, i);
            Set<String> required =
                    new TreeSet<>(PluralRules.forLocale(locale, pluralType).getKeywords());
            required.removeAll(selectors);
            if (!required.isEmpty()) {
                problems.add(where + ": " + argType.name().toLowerCase() + " block lacks " + required + " for "
                        + locale.toLanguageTag());
            }
        }
    }

    /** The selectors of the plural/selectordinal argument starting at argStart, skipping nested messages. */
    private static Set<String> directSelectors(MessagePattern pattern, int argStart) {
        Set<String> selectors = new TreeSet<>();
        int limit = pattern.getLimitPartIndex(argStart);
        for (int j = argStart + 1; j < limit; j++) {
            MessagePattern.Part part = pattern.getPart(j);
            if (part.getType() == MessagePattern.Part.Type.ARG_SELECTOR) {
                selectors.add(pattern.getSubstring(part));
            } else if (part.getType() == MessagePattern.Part.Type.MSG_START) {
                j = pattern.getLimitPartIndex(j);
            }
        }
        return selectors;
    }
}
