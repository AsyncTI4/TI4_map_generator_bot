package ti4.i18n;

import java.util.Map;
import javax.annotation.Nullable;
import org.springframework.stereotype.Service;
import ti4.spring.context.SpringContext;

@Service
public class Texts {

    private final IcuMessageSource source;

    public Texts(IcuMessageSource icuMessageSource) {
        source = icuMessageSource;
    }

    public static Texts getBean() {
        return SpringContext.isInitialized() ? SpringContext.getBean(Texts.class) : fallback();
    }

    static Texts fallback() {
        return FallbackHolder.INSTANCE;
    }

    public String format(String key, @Nullable Map<String, ?> args, SupportedLanguage lang) {
        return source.format(key, args, lang.locale());
    }

    public boolean hasKey(String key) {
        return source.hasKey(key);
    }

    IcuMessageSource source() {
        return source;
    }

    private static final class FallbackHolder {
        private static final Texts INSTANCE = new Texts(IcuMessageSources.create());
    }
}
