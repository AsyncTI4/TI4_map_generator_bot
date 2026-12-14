package ti4.i18n;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record Msg(String key, Map<String, Object> args) {

    public Msg {
        Objects.requireNonNull(key, "key");
        args = args == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(args));
    }

    public static Msg of(String key) {
        return new Msg(key, Map.of());
    }

    public Msg with(String name, Object value) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        Map<String, Object> copy = new LinkedHashMap<>(args);
        copy.put(name, value);
        return new Msg(key, copy);
    }
}
