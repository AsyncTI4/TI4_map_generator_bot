package ti4.discord.interactions.commands.help;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.ResourceHelper;
import ti4.game.Game;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.service.game.GameNameService;

public final class HelpFiles {

    private HelpFiles() {}

    @Nullable
    static String resolvePath(String fileName, SupportedLanguage language, Function<String, String> lookup) {
        if (!hasOwnHelpFiles(language)) {
            return lookup.apply(fileName);
        }
        String translated = lookup.apply(translatedName(fileName, language));
        return translated != null ? translated : lookup.apply(fileName);
    }

    static boolean hasTranslation(String fileName) {
        return hasTranslation(fileName, ResourceHelper::getHelpFile);
    }

    static boolean hasTranslation(String fileName, Function<String, String> lookup) {
        return SupportedLanguage.playerSelectable().stream()
                .filter(HelpFiles::hasOwnHelpFiles)
                .anyMatch(language -> lookup.apply(translatedName(fileName, language)) != null);
    }

    public static SupportedLanguage languageFor(GenericInteractionCreateEvent event, String fileName) {
        if (!hasTranslation(fileName)) {
            return SupportedLanguage.EN;
        }
        return Lang.of(event, gameOf(event));
    }

    @Nullable
    public static String read(String fileName, SupportedLanguage language) {
        String path = resolvePath(fileName, language, ResourceHelper::getHelpFile);
        if (path == null) {
            return null;
        }
        try {
            return Files.readString(Paths.get(path));
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean hasOwnHelpFiles(SupportedLanguage language) {
        return language != SupportedLanguage.EN && language != SupportedLanguage.PSEUDO;
    }

    private static String translatedName(String fileName, SupportedLanguage language) {
        return language.tag() + "/" + fileName;
    }

    @Nullable
    private static Game gameOf(GenericInteractionCreateEvent event) {
        Channel channel = event.getChannel();
        if (channel == null) {
            return null;
        }
        String gameName = GameNameService.getGameNameFromChannel(channel);
        if (gameName == null) {
            return null;
        }
        ManagedGame managedGame = GameManager.getManagedGame(gameName);
        return managedGame == null ? null : managedGame.getGame();
    }
}
