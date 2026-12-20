package ti4.i18n;

import java.util.Collection;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.RecruitmentHub;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.service.game.GameNameService;

public final class Lang {

    private static final String AI_SEAT_ID_PREFIX = "7100000";
    private static final int AI_SEAT_ID_LENGTH = 16;

    private Lang() {}

    public static SupportedLanguage of(@Nullable Game game) {
        if (game == null || hasAiSeat(game.getPlayers().keySet())) {
            return SupportedLanguage.EN;
        }
        return SupportedLanguage.fromTag(game.getLanguage());
    }

    public static SupportedLanguage of(@Nullable ManagedGame managedGame) {
        if (managedGame == null || hasAiSeat(managedGame.getPlayerIds())) {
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
        ManagedGame managed = gameForChannel(event.getChannel());
        if (managed != null) return of(managed);
        if (RecruitmentHub.RUSSIAN.contains(event.getChannel())) return RecruitmentHub.RUSSIAN.language();
        return SupportedLanguage.fromDiscordLocale(event.getUserLocale()).orElse(SupportedLanguage.EN);
    }

    public static SupportedLanguage forChannel(@Nullable Channel channel) {
        ManagedGame managed = gameForChannel(channel);
        if (managed == null && RecruitmentHub.RUSSIAN.contains(channel)) return RecruitmentHub.RUSSIAN.language();
        return of(managed);
    }

    @Nullable
    private static ManagedGame gameForChannel(@Nullable Channel channel) {
        if (channel == null || channel.getName() == null) return null;
        String name = GameNameService.getGameNameFromChannel(channel);
        return name == null ? null : GameManager.getManagedGame(name);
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
