package ti4.i18n;

import java.util.Optional;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.ai.AiSeats;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.ManagedGame;
import ti4.settings.users.UserSettingsManager;

public final class Lang {

    private Lang() {}

    public static SupportedLanguage of(@Nullable Game game) {
        if (game == null || !LanguageFeature.isEnabled(game) || AiSeats.hasAiSeat(game)) {
            return SupportedLanguage.EN;
        }
        return SupportedLanguage.fromTag(game.getLanguage());
    }

    public static SupportedLanguage of(@Nullable ManagedGame managedGame) {
        if (managedGame == null || !LanguageFeature.isEnabled(managedGame) || AiSeats.hasAiSeat(managedGame)) {
            return SupportedLanguage.EN;
        }
        return SupportedLanguage.fromTag(managedGame.getLanguageTag());
    }

    public static SupportedLanguage of(@Nullable Player player) {
        if (player == null) {
            return SupportedLanguage.EN;
        }
        Game game = player.getGame();
        if (game == null || !LanguageFeature.isEnabled(game) || AiSeats.hasAiSeat(game)) {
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
        if (!isEnabledFor(event, game) || (game != null && AiSeats.hasAiSeat(game))) {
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
}
