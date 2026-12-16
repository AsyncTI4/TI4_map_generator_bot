package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class IcuMessageSourceWarmUpTest {

    // Reading a bundle after startup means reading the jar from a button handler on a virtual thread.
    // On 2026-12-15 four such reads held all four carrier threads while the thread holding the jar
    // lock waited for a carrier, and the bot froze. After warmUp, lookups must hit only the cache.
    @Test
    void lookupsAfterWarmUpReadNoBundles() {
        CountingSource source = countingSource();
        source.warmUp();
        assertThat(source.bundleLoads.get()).isPositive();

        int loadsAfterWarmUp = source.bundleLoads.get();
        for (SupportedLanguage lang : SupportedLanguage.values()) {
            source.format(Arg.FOG_SOMEONE, Map.of(), lang.locale());
            source.format("missing.key.for.warm.up.test", Map.of(), lang.locale());
        }

        assertThat(source.bundleLoads.get()).isEqualTo(loadsAfterWarmUp);
    }

    private static CountingSource countingSource() {
        CountingSource source = new CountingSource();
        source.setBasenames(IcuMessageSources.BASENAMES.toArray(String[]::new));
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        source.setBundleClassLoader(IcuMessageSource.class.getClassLoader());
        return source;
    }

    private static final class CountingSource extends IcuMessageSource {
        private final AtomicInteger bundleLoads = new AtomicInteger();

        @Override
        protected ResourceBundle doGetBundle(String basename, Locale locale) {
            bundleLoads.incrementAndGet();
            return super.doGetBundle(basename, locale);
        }
    }
}
