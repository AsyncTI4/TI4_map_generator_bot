package ti4.service.map;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.SearchText;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

class MapTemplateTextTest extends BaseTi4Test {

    @Test
    void everyTemplateHasARussianNameAndDescription() {
        assertThat(Mapper.getMapTemplates()).isNotEmpty().allSatisfy(template -> {
            assertThat(MapTemplateText.name(template, SupportedLanguage.RU)).matches(SearchText::hasCyrillic);
            if (template.getDescr() != null) {
                assertThat(MapTemplateText.description(template, SupportedLanguage.RU))
                        .matches(SearchText::hasCyrillic);
            }
        });
    }

    @Test
    void englishKeepsTheAliasAndDescription() {
        assertThat(Mapper.getMapTemplates()).allSatisfy(template -> {
            assertThat(MapTemplateText.name(template, SupportedLanguage.EN)).isEqualTo(template.getAlias());
            assertThat(MapTemplateText.description(template, SupportedLanguage.EN))
                    .isEqualTo(template.getDescr());
        });
    }
}
