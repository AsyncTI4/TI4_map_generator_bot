package ti4.image.playerarea;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import ti4.helpers.Constants;
import ti4.helpers.Storage;
import ti4.i18n.SupportedLanguage;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.model.Mapper;

final class EmojiImages {

    private static final String SPEAKER_TOKEN = "SpeakerToken";
    private static final float DIMMED = 0.35f;

    private EmojiImages() {}

    private static final class Index {
        private static final Map<String, String> PATHS = scan();

        private static Map<String, String> scan() {
            Map<String, String> paths = new HashMap<>();
            File root = Storage.getAppEmojiDirectory();
            if (root != null && root.exists()) {
                collect(root, paths);
            }
            return Map.copyOf(paths);
        }

        private static void collect(File folder, Map<String, String> paths) {
            File[] entries = folder.listFiles();
            if (entries == null) return;
            for (File entry : entries) {
                if (entry.isDirectory()) {
                    collect(entry, paths);
                } else if (isImage(entry.getName())) {
                    paths.putIfAbsent(key(entry.getName()), entry.getAbsolutePath());
                }
            }
        }

        private static boolean isImage(String name) {
            return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".webp");
        }

        private static String key(String fileName) {
            int dot = fileName.lastIndexOf('.');
            return fileName.substring(0, dot).toLowerCase(Locale.ROOT);
        }
    }

    @Nullable
    static BufferedImage get(@Nullable String name, int size) {
        if (name == null) return null;
        String path = Index.PATHS.get(name.toLowerCase(Locale.ROOT));
        return path == null ? null : ImageHelper.readScaled(path, size, size);
    }

    @Nullable
    static BufferedImage getWithHeight(String name, int height) {
        return withHeight(Index.PATHS.get(name.toLowerCase(Locale.ROOT)), height);
    }

    @Nullable
    private static BufferedImage withHeight(@Nullable String path, int height) {
        BufferedImage original = path == null ? null : ImageHelper.read(path);
        if (original == null) return null;
        int width = Math.max(1, Math.round((float) height * original.getWidth() / original.getHeight()));
        return ImageHelper.readScaled(path, width, height);
    }

    @Nullable
    static BufferedImage speakerToken(SupportedLanguage language, int size) {
        if (language.isEnglish()) return get(SPEAKER_TOKEN, size);
        return ImageHelper.readScaled(localizedSpeakerPath(language), size, size);
    }

    @Nullable
    static BufferedImage speakerTokenWithHeight(SupportedLanguage language, int height) {
        if (language.isEnglish()) return getWithHeight(SPEAKER_TOKEN, height);
        return withHeight(localizedSpeakerPath(language), height);
    }

    @Nullable
    private static String localizedSpeakerPath(SupportedLanguage language) {
        return ImageResources.token(Mapper.getTokenID(Constants.SPEAKER), language);
    }

    static boolean exists(@Nullable String name) {
        return name != null && Index.PATHS.containsKey(name.toLowerCase(Locale.ROOT));
    }

    static int draw(Graphics2D g2, @Nullable BufferedImage icon, int x, int y, boolean dim) {
        if (icon == null) return 0;
        Composite before = g2.getComposite();
        if (dim) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, DIMMED));
        }
        g2.drawImage(icon, x, y, null);
        g2.setComposite(before);
        return icon.getWidth();
    }
}
