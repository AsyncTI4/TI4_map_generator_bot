package ti4.i18n;

import java.util.Collection;
import java.util.Optional;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.ManagedGame;
import ti4.settings.users.UserSettingsManager;

public final class Lang {

    private static final String AI_SEAT_ID_PREFIX = "7100000";
    private static final int AI_SEAT_ID_LENGTH = 16;

    private Lang() {}

    public static SupportedLanguage of(@Nullable Game game) {
        if (game == null || !LanguageFeature.isEnabled(game) || hasAiSeat(game)) {
            return SupportedLanguage.EN;
        }
        return SupportedLanguage.fromTag(game.getLanguage());
    }

    public static SupportedLanguage of(@Nullable ManagedGame managedGame) {
        if (managedGame == null || !LanguageFeature.isEnabled(managedGame) || hasAiSeat(managedGame.getPlayerIds())) {
            return SupportedLanguage.EN;
        }
        return SupportedLanguage.fromTag(managedGame.getLanguageTag());
    }

    public static SupportedLanguage of(@Nullable Player player) {
        if (player == null) {
            return SupportedLanguage.EN;
        }
        Game game = player.getGame();
        if (game == null || !LanguageFeature.isEnabled(game) || hasAiSeat(game)) {
            return of(game);
        }
        return preferredLanguage(player.getUserID()).orElseGet(() -> of(game));
    }

    public static SupportedLanguage forCorrectChannel(@Nullable Player player) {
        if (player == null) {
            return SupportedLanguage.EN;
        }
        Game game = player.getGame();
        return game != null && game.isFowMode() ? of(player) : of(game);
    }

    public static SupportedLanguage of(GenericInteractionCreateEvent event, @Nullable Game game) {
        if (!isEnabledFor(event, game) || (game != null && hasAiSeat(game))) {
            return of(game);
        }
        return preferredLanguage(event.getUser().getId())
                .or(() -> SupportedLanguage.fromDiscordLocale(event.getUserLocale()))
                .orElseGet(() -> of(game));
    }

    private static boolean isEnabledFor(GenericInteractionCreateEvent event, @Nullable Game game) {
        if (game != null) {
            return LanguageFeature.isEnabled(game);
        }
        Guild guild = event.getGuild();
        return guild != null && LanguageFeature.isEnabledForGuild(guild.getId());
    }

    // TODO: UserSettingsManager.get queries the DB on every call; cache it before Phase 1 traffic
    private static Optional<SupportedLanguage> preferredLanguage(@Nullable String userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return SupportedLanguage.parse(UserSettingsManager.get(userId).getLanguage())
                .filter(language -> language != SupportedLanguage.PSEUDO);
    }

    private static boolean hasAiSeat(Game game) {
        return hasAiSeat(game.getPlayers().keySet());
    }

    // TODO: use ti4.ai.AiSeats.hasAiSeat once the AI branch merges
    private static boolean hasAiSeat(Collection<String> userIds) {
        return userIds.stream().anyMatch(Lang::isAiSeatId);
    }

    private static boolean isAiSeatId(String userId) {
        return userId != null
                && userId.length() == AI_SEAT_ID_LENGTH
                && userId.startsWith(AI_SEAT_ID_PREFIX)
                && userId.chars().allMatch(Character::isDigit);
    }
}
