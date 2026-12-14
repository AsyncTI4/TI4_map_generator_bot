package ti4.i18n;

import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import org.springframework.stereotype.Service;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.Mapper;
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

    public String render(Msg msg, SupportedLanguage lang, @Nullable Game game) {
        Map<String, Object> resolved = new LinkedHashMap<>();
        msg.args().forEach((name, value) -> resolved.put(name, resolve(value, lang, game)));
        String rendered = source.format(msg.key(), resolved, lang.locale());
        return lang == SupportedLanguage.PSEUDO ? PseudoLocalizer.decorate(rendered) : rendered;
    }

    public boolean hasKey(String key) {
        return source.hasKey(key);
    }

    IcuMessageSource source() {
        return source;
    }

    private Object resolve(@Nullable Object value, SupportedLanguage lang, @Nullable Game game) {
        return switch (value) {
            case null -> "null";
            case Arg.Count count -> count.value();
            case Arg.Decimal decimal -> decimal.value();
            case Arg.Raw raw -> raw.text();
            case Arg.Emoji emoji -> emoji.text();
            case Arg.Model model -> Mapper.getLocalizedText().name(model.type(), model.id(), lang);
            case Arg.PlayerName playerName -> playerText(playerName, lang, game);
            case String text -> text;
            case Number number -> number;
            default -> value.toString();
        };
    }

    private String playerText(Arg.PlayerName playerName, SupportedLanguage lang, @Nullable Game game) {
        Player player = playerName.player();
        return switch (playerName.form()) {
            case ACTOR_OR_ANON -> actorOrAnon(playerName, lang, game);
            case REPRESENTATION -> player.getRepresentation();
            case REPRESENTATION_NO_PING -> player.getRepresentationNoPing();
            case UNFOGGED -> player.getRepresentationUnfogged();
            case UNFOGGED_NO_PING -> player.getRepresentation(true, false);
            case FACTION_EMOJI -> player.fogSafeEmoji();
            case FACTION_EMOJI_OR_COLOR -> player.getFactionEmojiOrColor();
        };
    }

    private String actorOrAnon(Arg.PlayerName playerName, SupportedLanguage lang, @Nullable Game game) {
        Player player = playerName.player();
        Game playerGame = game != null ? game : player.getGame();
        if (playerGame != null && playerGame.isFowMode()) {
            String fogKey = playerName.fogKey() != null ? playerName.fogKey() : Arg.FOG_SOMEONE;
            return format(fogKey, null, lang);
        }
        return playerName.ping() ? player.getRepresentation() : player.getRepresentationNoPing();
    }

    private static final class FallbackHolder {
        private static final Texts INSTANCE = new Texts(IcuMessageSources.create());
    }
}
