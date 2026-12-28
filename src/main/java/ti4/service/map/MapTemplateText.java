package ti4.service.map;

import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.MapTemplateModel;

@UtilityClass
public class MapTemplateText {

    public static String name(MapTemplateModel template, SupportedLanguage language) {
        return Msg.of("setup.mapTemplate.name")
                .with("template", template.getAlias())
                .build(language);
    }

    @Nullable
    public static String description(MapTemplateModel template, SupportedLanguage language) {
        if (template.getDescr() == null) return null;
        return Msg.of("setup.mapTemplate.description")
                .with("template", template.getAlias())
                .with("description", template.getDescr())
                .build(language);
    }
}
