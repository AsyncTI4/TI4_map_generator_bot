package ti4.i18n;

import javax.annotation.Nullable;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.ai.AiSeats;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.service.game.GameNameService;

public final class Lang {

    private Lang() {}

    public static SupportedLanguage of(@Nullable Game game) {
        if (game == null || AiSeats.hasAiSeat(game)) {
            return SupportedLanguage.EN;
        }
        return SupportedLanguage.fromTag(game.getLanguage());
    }

    public static SupportedLanguage of(@Nullable ManagedGame managedGame) {
        if (managedGame == null || AiSeats.hasAiSeat(managedGame)) {
            return SupportedLanguage.EN;
        }
        return SupportedLanguage.fromTag(managedGame.getLanguageTag());
    }

    public static SupportedLanguage of(@Nullable Player player) {
        return player == null ? SupportedLanguage.EN : of(player.getGame());
    }

    public static SupportedLanguage forCorrectChannel(@Nullable Player player) {
        return of(player);
    }

    public static SupportedLanguage of(GenericInteractionCreateEvent event, @Nullable Game game) {
        if (game != null) {
            return of(game);
        }
        var channel = event.getChannel();
        if (channel != null) {
            String name = GameNameService.getGameNameFromChannel(channel);
            ManagedGame managed = name == null ? null : GameManager.getManagedGame(name);
            if (managed != null) {
                return of(managed);
            }
        }
        return SupportedLanguage.fromDiscordLocale(event.getUserLocale()).orElse(SupportedLanguage.EN);
    }
}
