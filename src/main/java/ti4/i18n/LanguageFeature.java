package ti4.i18n;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.Guild;
import ti4.game.Game;
import ti4.game.persistence.ManagedGame;
import ti4.settings.GlobalSettings;
import ti4.settings.GlobalSettings.ImplementedSettings;

public final class LanguageFeature {

    private static final String EVERYWHERE = "*";

    private record ParsedAllowlist(String raw, Set<String> tokens) {}

    private static volatile ParsedAllowlist cached = new ParsedAllowlist("", Set.of());

    private LanguageFeature() {}

    public static boolean isEnabled(@Nullable Game game) {
        if (game == null) {
            return false;
        }
        Set<String> tokens = allowlist();
        return allows(tokens, game.getName()) || allows(tokens, game.getGuildID());
    }

    public static boolean isEnabled(@Nullable ManagedGame managedGame) {
        if (managedGame == null) {
            return false;
        }
        Set<String> tokens = allowlist();
        Guild guild = managedGame.getGuild();
        return allows(tokens, managedGame.getName()) || (guild != null && allows(tokens, guild.getId()));
    }

    public static boolean isEnabledForGuild(@Nullable String guildId) {
        return allows(allowlist(), guildId);
    }

    public static boolean pseudoAllowed() {
        return ImplementedSettings.DEBUG.getAsBoolean(false);
    }

    private static boolean allows(Set<String> tokens, @Nullable String candidate) {
        if (tokens.isEmpty()) {
            return false;
        }
        if (tokens.contains(EVERYWHERE)) {
            return true;
        }
        return candidate != null && !candidate.isBlank() && tokens.contains(normalize(candidate));
    }

    private static Set<String> allowlist() {
        Object value = GlobalSettings.getSetting(ImplementedSettings.LANGUAGE_ALLOWLIST.toString(), Object.class, null);
        if (value == null) {
            return Set.of();
        }
        String raw = String.valueOf(value);
        ParsedAllowlist current = cached;
        if (current.raw().equals(raw)) {
            return current.tokens();
        }
        ParsedAllowlist parsed = new ParsedAllowlist(raw, parse(raw));
        cached = parsed;
        return parsed.tokens();
    }

    private static Set<String> parse(String raw) {
        return Arrays.stream(raw.split("[,\\s]+"))
                .map(String::trim)
                .filter(token -> !token.isEmpty())
                .map(LanguageFeature::normalize)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static String normalize(String token) {
        return token.trim().toLowerCase(Locale.ROOT);
    }
}
