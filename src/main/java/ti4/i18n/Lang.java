package ti4.i18n;

import java.util.Collection;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.interactions.commands.CommandInteractionPayload;
import ti4.discord.DiscordLanguageConstants;
import ti4.discord.interactions.commands.SlashCommandManager;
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

    public static SupportedLanguage of(GenericInteractionCreateEvent event, @Nullable Game game) {
        if (game != null) {
            return of(game);
        }
        return isCommandWithoutGame(event) ? ofClient(event) : ofChannelOrClient(event);
    }

    public static SupportedLanguage ofClient(GenericInteractionCreateEvent event) {
        return SupportedLanguage.fromDiscordLocale(event.getUserLocale())
                .orElseGet(() -> forChannel(event.getChannel()));
    }

    private static boolean isCommandWithoutGame(GenericInteractionCreateEvent event) {
        if (!(event instanceof CommandInteractionPayload command)) return false;
        String fullCommandName = command.getFullCommandName();
        return fullCommandName != null && SlashCommandManager.isWithoutGame(fullCommandName);
    }

    private static SupportedLanguage ofChannelOrClient(GenericInteractionCreateEvent event) {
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
