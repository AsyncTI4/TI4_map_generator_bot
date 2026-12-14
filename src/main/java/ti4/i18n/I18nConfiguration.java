package ti4.i18n;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class I18nConfiguration {

    @Bean
    IcuMessageSource icuMessageSource() {
        return IcuMessageSources.create();
    }
}
