package ti4.i18n;

import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.ai.AiSeats;
import ti4.discord.DiscordLanguageConstants;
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

    public static SupportedLanguage of(GenericInteractionCreateEvent event, @Nullable Game game) {
        if (game != null) {
            return of(game);
        }
        if (DiscordLanguageConstants.RUSSIAN.contains(event.getChannel()))
            return DiscordLanguageConstants.RUSSIAN.language();
        ManagedGame managed = gameForChannel(event.getChannel());
        if (managed != null) return of(managed);
        return SupportedLanguage.fromDiscordLocale(event.getUserLocale()).orElse(SupportedLanguage.EN);
    }

    public static SupportedLanguage forChannel(@Nullable Channel channel) {
        if (DiscordLanguageConstants.RUSSIAN.contains(channel)) return DiscordLanguageConstants.RUSSIAN.language();
        return of(gameForChannel(channel));
    }

    @Nullable
    private static ManagedGame gameForChannel(@Nullable Channel channel) {
        if (channel == null || channel.getName() == null) return null;
        String name = GameNameService.getGameNameFromChannel(channel);
        return name == null ? null : GameManager.getManagedGame(name);
    }
}
