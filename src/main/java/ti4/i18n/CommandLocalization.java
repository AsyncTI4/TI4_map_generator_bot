package ti4.i18n;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.localization.LocalizationFunction;
import ti4.logging.BotLogger;

public final class CommandLocalization implements LocalizationFunction {

    public static final String BASENAME = "i18n/commands";

    private static final Pattern SLASH_NAME = Pattern.compile("[-_\\p{Ll}\\p{Lo}\\p{Lm}\\p{N}]{1,32}");

    private static final int MAX_LOCALIZED_LENGTH =
            Math.min(OptionData.MAX_DESCRIPTION_LENGTH, OptionData.MAX_CHOICE_NAME_LENGTH);

    private final Map<DiscordLocale, ResourceBundle> bundles;
    private final Set<String> warnedOverlong = ConcurrentHashMap.newKeySet();

    private CommandLocalization(Map<DiscordLocale, ResourceBundle> bundles) {
        this.bundles = bundles;
    }

    static CommandLocalization load(String basename, ClassLoader loader) {
        Map<DiscordLocale, ResourceBundle> bundles = new EnumMap<>(DiscordLocale.class);
        for (SupportedLanguage language : SupportedLanguage.values()) {
            if (language == SupportedLanguage.EN || language == SupportedLanguage.PSEUDO) {
                continue;
            }
            DiscordLocale locale = DiscordLocale.from(language.locale());
            if (locale == DiscordLocale.UNKNOWN) {
                continue;
            }
            String path = basename + "_" + language.tag().replace('-', '_') + ".properties";
            ResourceBundle bundle = readBundle(path, loader);
            if (bundle != null) {
                bundles.put(locale, bundle);
            }
        }
        return new CommandLocalization(Collections.unmodifiableMap(bundles));
    }

    @Nullable
    private static ResourceBundle readBundle(String path, ClassLoader loader) {
        try (InputStream in = loader.getResourceAsStream(path)) {
            if (in == null) {
                return null;
            }
            return new PropertyResourceBundle(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            BotLogger.critical("Slash-command translations in " + path + " could not be read and are ignored", e);
            return null;
        }
    }

    @Nullable
    public static LocalizationFunction production() {
        CommandLocalization production = Production.INSTANCE;
        return production.isEmpty() ? null : production;
    }

    static String displayCommand(Arg.SlashCommand command, SupportedLanguage language) {
        StringBuilder display = new StringBuilder(displayCommand(command.text(), language));
        for (Arg.CommandOption option : command.options()) {
            display.append(" ")
                    .append(displayOptionName(command.text(), option.name(), language))
                    .append(": ")
                    .append(option.value());
        }
        return display.toString();
    }

    private static String displayOptionName(String commandText, String optionName, SupportedLanguage language) {
        LocalizationFunction localization = production();
        if (localization == null || language == SupportedLanguage.EN || language == SupportedLanguage.PSEUDO) {
            return optionName;
        }
        String commandPath = commandText.substring(1).replace(' ', '.');
        String key = commandPath + ".options." + optionName + ".name";
        return localization.apply(key).getOrDefault(DiscordLocale.from(language.locale()), optionName);
    }

    static String displayCommand(String text, SupportedLanguage language) {
        if (language == SupportedLanguage.EN || language == SupportedLanguage.PSEUDO) return text;
        int slash = text.indexOf('/');
        if (slash < 0 || (slash > 0 && !text.substring(0, slash).endsWith(" used: "))) return text;
        LocalizationFunction localization = production();
        if (localization == null) return text;
        DiscordLocale locale = DiscordLocale.from(language.locale());
        String[] parts = text.substring(slash + 1).split(" ", 4);
        String path = "";
        for (int i = 0; i < Math.min(parts.length, 3); i++) {
            if (!SLASH_NAME.matcher(parts[i]).matches()) break;
            path = path.isEmpty() ? parts[i] : path + "." + parts[i];
            String translated = localization.apply(path + ".name").get(locale);
            if (translated == null) break;
            parts[i] = translated;
        }
        return text.substring(0, slash + 1) + String.join(" ", parts);
    }

    public boolean isEmpty() {
        return bundles.isEmpty();
    }

    public Set<DiscordLocale> locales() {
        return bundles.keySet();
    }

    @Override
    public Map<DiscordLocale, String> apply(String key) {
        Map<DiscordLocale, String> translations = new HashMap<>();
        if (!isLocalizable(key)) {
            return translations;
        }
        bundles.forEach((locale, bundle) -> {
            String value = translationOrNull(bundle, key);
            if (value == null || value.isBlank()) {
                return;
            }
            if (!validName(key, value)) return;
            if (value.length() > MAX_LOCALIZED_LENGTH) {
                warnOverlongOnce(key, locale, value.length());
                return;
            }
            translations.put(locale, value);
        });
        return translations;
    }

    static boolean isLocalizable(String key) {
        return key.endsWith(".description")
                || (key.endsWith(".name") && (key.contains(".choices.") || !key.contains(" ")));
    }

    static boolean validName(String key, String value) {
        return !key.endsWith(".name")
                || key.contains(".choices.")
                || SLASH_NAME.matcher(value).matches();
    }

    @Nullable
    private static String translationOrNull(ResourceBundle bundle, String key) {
        return bundle.containsKey(key) ? bundle.getString(key) : null;
    }

    private void warnOverlongOnce(String key, DiscordLocale locale, int length) {
        if (warnedOverlong.add(key + "|" + locale.getLocale())) {
            BotLogger.warning("Slash-command translation " + key + " (" + locale.getLocale() + ") is " + length
                    + " characters, over Discord's " + MAX_LOCALIZED_LENGTH + "; sent in English");
        }
    }

    private static final class Production {
        private static final CommandLocalization INSTANCE = load(BASENAME, CommandLocalization.class.getClassLoader());
    }
}
