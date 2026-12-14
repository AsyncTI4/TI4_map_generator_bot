package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/**
 * The Spring bean and the no-context fallback must be built the same way, so they cannot render different text. Uses
 * a plain Spring context (not Spring Boot) and never touches the static SpringContext holder.
 */
class TextsFallbackParityTest {

    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");
    private static final List<String> TEST_BASENAMES = List.of("i18n/test/sample");

    private static final Map<String, Object> SAMPLE_ARGS =
            Map.of("n", 21, "d", 1234.5, "name", "NAME", "player", "PLAYER", "count", 3);

    @Test
    void springBeanAndFallbackRenderTheSame() throws IOException {
        try (AnnotationConfigApplicationContext context =
                new AnnotationConfigApplicationContext(I18nConfiguration.class, Texts.class)) {
            Texts bean = context.getBean(Texts.class);
            Texts fallback = Texts.fallback();

            assertThat(bean.source().getBasenameSet())
                    .containsExactlyElementsOf(fallback.source().getBasenameSet());

            BundleChecks.Result bundles =
                    BundleChecks.check(MAIN_RESOURCES, "i18n", IcuMessageSources.BASENAMES, "i18n/messages");
            for (BundleChecks.BundleFile base : bundles.baseFiles().values()) {
                for (String key : base.entries().keySet()) {
                    for (SupportedLanguage language : SupportedLanguage.values()) {
                        assertThat(bean.format(key, SAMPLE_ARGS, language))
                                .as("%s in %s", key, language)
                                .isEqualTo(fallback.format(key, SAMPLE_ARGS, language));
                    }
                }
            }

            // The bean must not become the ApplicationContext's own message source.
            assertThat(context.containsBean("icuMessageSource")).isTrue();
            assertThat(context.containsBean("messageSource")
                            && context.getBean("messageSource") instanceof IcuMessageSource)
                    .isFalse();
        }
    }

    @Test
    void factoryBuildsIdenticalSourcesForTestBundles() {
        Texts first = new Texts(IcuMessageSources.create(TEST_BASENAMES));
        Texts second = new Texts(IcuMessageSources.create(TEST_BASENAMES));

        for (String key :
                List.of("sample.count", "sample.decimal", "sample.baseOnly", "sample.apostrophe", "sample.braces")) {
            for (SupportedLanguage language : SupportedLanguage.values()) {
                assertThat(first.format(key, SAMPLE_ARGS, language))
                        .as("%s in %s", key, language)
                        .isEqualTo(second.format(key, SAMPLE_ARGS, language));
            }
        }
    }

    @Test
    void getBeanFallsBackWithoutSpringContext() {
        // Plain unit tests run without the Spring Boot context, so getBean must not throw.
        assertThat(Texts.getBean()).isNotNull();
        assertThat(Texts.getBean().hasKey("no.such.key")).isFalse();
    }
}
