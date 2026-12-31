package ti4.i18n;

import java.util.regex.Pattern;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;

@UtilityClass
public class FracturePositions {

    private static final Pattern POSITION = Pattern.compile("(?<![\\w:/-])frac(\\d+)\\b");
    private static final Pattern RUSSIAN_POSITION =
            Pattern.compile("(?:разлом|фрак)(\\d+)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    @Nullable
    public String localized(@Nullable String text, SupportedLanguage language) {
        if (text == null || language != SupportedLanguage.RU || !text.contains("frac")) return text;
        return POSITION.matcher(text)
                .replaceAll(match -> Msg.of("image.position.fracture")
                        .with("number", match.group(1))
                        .build(language));
    }

    @Nullable
    public String canonical(@Nullable String text) {
        return text == null ? null : RUSSIAN_POSITION.matcher(text).replaceAll("frac$1");
    }
}
