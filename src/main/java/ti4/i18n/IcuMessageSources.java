package ti4.i18n;

import java.util.List;
import java.util.stream.Stream;

public final class IcuMessageSources {

    public static final List<String> MESSAGE_AREAS = List.of(
            "common",
            "turn",
            "scs",
            "tactical",
            "combat",
            "ac",
            "explore",
            "status",
            "agenda",
            "transaction",
            "cardsinfo",
            "setup",
            "fow",
            "cron",
            "faction",
            "leader",
            "tech",
            "planet",
            "map",
            "game",
            "tf",
            "homebrew",
            "stats",
            "command");

    public static final String IMAGE_BASENAME = "i18n/image";
    public static final String DATA_VOCAB_BASENAME = "i18n/data_vocab";

    public static final List<String> BASENAMES = Stream.concat(
                    MESSAGE_AREAS.stream().map(IcuMessageSources::messageBasename),
                    Stream.of(IMAGE_BASENAME, DATA_VOCAB_BASENAME))
            .toList();

    private IcuMessageSources() {}

    public static String messageBasename(String area) {
        return "i18n/messages/" + area;
    }

    public static IcuMessageSource create() {
        return create(BASENAMES);
    }

    public static IcuMessageSource create(List<String> basenames) {
        IcuMessageSource source = new IcuMessageSource();
        source.setBasenames(basenames.toArray(String[]::new));
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        source.setBundleClassLoader(IcuMessageSource.class.getClassLoader());
        return source;
    }
}
