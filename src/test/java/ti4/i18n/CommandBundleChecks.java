package ti4.i18n;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;

/**
 * Checks a slash-command translation bundle the way Discord and CommandLocalization will treat it, so a stale key or an
 * overlong translation fails the build instead of being silently dropped at registration time. Returns problem strings
 * rather than failing, so a self-test can assert that each kind of breakage is reported.
 */
public final class CommandBundleChecks {

    /** Discord caps localized descriptions and choice names at the same length as the English ones. */
    static final int MAX_LOCALIZED_LENGTH =
            Math.min(OptionData.MAX_DESCRIPTION_LENGTH, OptionData.MAX_CHOICE_NAME_LENGTH);

    private CommandBundleChecks() {}

    /**
     * Problems in every {@code <basename>_<tag>.properties} next to {@code <basename>.properties} under
     * {@code resourcesRoot}. Each translated key must exist in the English base file, be one CommandLocalization
     * actually sends (a description or a choice name), and have a non-blank value within Discord's 100 characters. A
     * file whose tag is not a supported language is reported too, since CommandLocalization would never load it.
     */
    public static List<String> problems(String basename, Path resourcesRoot) {
        Path base = resourcesRoot.resolve(basename + ".properties");
        if (!Files.isRegularFile(base)) {
            return List.of("missing base file " + base);
        }
        Properties english = read(base);
        List<String> problems = new ArrayList<>();
        for (Path translated : translatedFiles(base)) {
            problems.addAll(problemsIn(translated, stemOf(base), english));
        }
        return problems;
    }

    /** CommandLocalization over the bundles at {@code basename} on the test classpath, for tests outside ti4.i18n. */
    public static CommandLocalization localization(String basename) {
        return CommandLocalization.load(basename, CommandBundleChecks.class.getClassLoader());
    }

    private static List<String> problemsIn(Path translated, String stem, Properties english) {
        String file = translated.getFileName().toString();
        List<String> problems = new ArrayList<>();
        String tag = file.substring(stem.length() + 1, file.length() - ".properties".length());
        boolean loadable = SupportedLanguage.parse(tag.replace('_', '-'))
                .filter(language -> language != SupportedLanguage.EN && language != SupportedLanguage.PSEUDO)
                .isPresent();
        if (!loadable) {
            problems.add(file + ": '" + tag + "' is not a supported non-English language, so it is never loaded");
        }
        Properties entries = read(translated);
        for (String key : new TreeSet<>(entries.stringPropertyNames())) {
            String value = entries.getProperty(key);
            if (!CommandLocalization.isLocalizable(key)) {
                problems.add(file + ": " + key + " is not localizable");
            } else if (!english.containsKey(key)) {
                problems.add(file + ": " + key + " is not in the English commands bundle (stale or misspelled key)");
            } else if (value.isBlank()) {
                problems.add(file + ": " + key + " is blank");
            } else if (!CommandLocalization.validName(key, value)) {
                problems.add(file + ": " + key + " is not a valid slash-command name");
            } else if (value.length() > MAX_LOCALIZED_LENGTH) {
                problems.add(file + ": " + key + " is " + value.length() + " characters, over Discord's "
                        + MAX_LOCALIZED_LENGTH);
            }
        }
        return problems;
    }

    private static List<Path> translatedFiles(Path base) {
        String stem = stemOf(base);
        Pattern pattern = Pattern.compile(Pattern.quote(stem) + "_([A-Za-z0-9_]+)\\.properties");
        try (Stream<Path> siblings = Files.list(base.getParent())) {
            return siblings.filter(path ->
                            pattern.matcher(path.getFileName().toString()).matches())
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String stemOf(Path base) {
        String name = base.getFileName().toString();
        return name.substring(0, name.length() - ".properties".length());
    }

    private static Properties read(Path path) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return properties;
    }
}
