package ti4.i18n;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.emoji.TI4Emoji;

public record Msg(String key, Map<String, Object> args) implements Arg.Value {

    public static final Msg EMPTY = new Msg("", Map.of());

    public Msg {
        Objects.requireNonNull(key, "key");
        args = args == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(args));
    }

    public static Msg of(String key) {
        return new Msg(key, Map.of());
    }

    public Msg with(String name, String value) {
        return withArgument(name, value);
    }

    public Msg with(String name, Number value) {
        return withArgument(name, value);
    }

    public Msg with(String name, Arg.Value value) {
        return withArgument(name, value);
    }

    public Msg with(String name, TI4Emoji emoji) {
        return withArgument(name, Arg.emoji(Objects.requireNonNull(emoji, "emoji")));
    }

    private Msg withArgument(String name, Object value) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        Map<String, Object> copy = new LinkedHashMap<>(args);
        copy.put(name, value);
        return new Msg(key, copy);
    }

    public Msg withPlayer(Player player) {
        return withPlayer(player, Arg.PlayerForm.REPRESENTATION);
    }

    public Msg withPlayer(Player player, Arg.PlayerForm form) {
        return with("player", Arg.player(player, form));
    }

    public Msg withFaction(Player player) {
        return withFaction(player, Arg.PlayerForm.FACTION_EMOJI);
    }

    public Msg withFaction(Player player, Arg.PlayerForm form) {
        return with("faction", Arg.player(player, form));
    }

    public boolean isEmpty() {
        return key.isEmpty();
    }

    public String build(SupportedLanguage lang) {
        return Texts.getBean().build(this, lang);
    }

    public String build(@Nullable Game game) {
        return build(Lang.of(game));
    }

    public String build(@Nullable Player player) {
        return build(Lang.of(player));
    }
}
