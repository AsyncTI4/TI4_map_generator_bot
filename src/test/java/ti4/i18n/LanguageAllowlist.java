package ti4.i18n;

import java.lang.reflect.Field;
import java.util.Map;
import ti4.settings.GlobalSettings;
import ti4.settings.GlobalSettings.ImplementedSettings;

/**
 * Sets the language_allowlist (and DEBUG) global settings for a test and puts the previous state back afterwards.
 * GlobalSettings has no remove, and a stored null would make getAsBoolean unbox null, so a setting that was absent
 * before the test is removed from the backing map directly. setSetting also rewrites global_settings.json; the build
 * instructions restore that file with git afterwards.
 */
public final class LanguageAllowlist {

    private static final String KEY = ImplementedSettings.LANGUAGE_ALLOWLIST.toString();
    private static final String DEBUG = ImplementedSettings.DEBUG.toString();

    private final Map<String, Object> settings = backingMap();
    private final boolean hadAllowlist = settings.containsKey(KEY);
    private final Object previousAllowlist = settings.get(KEY);
    private final boolean hadDebug = settings.containsKey(DEBUG);
    private final Object previousDebug = settings.get(DEBUG);

    public static LanguageAllowlist capture() {
        return new LanguageAllowlist();
    }

    public void set(Object value) {
        GlobalSettings.setSetting(KEY, value);
    }

    public void clear() {
        backingMap().remove(KEY);
    }

    public void setDebug(boolean value) {
        GlobalSettings.setSetting(DEBUG, value);
    }

    public void restore() {
        Map<String, Object> current = backingMap();
        if (hadAllowlist) current.put(KEY, previousAllowlist);
        else current.remove(KEY);
        if (hadDebug) current.put(DEBUG, previousDebug);
        else current.remove(DEBUG);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> backingMap() {
        try {
            Field field = GlobalSettings.class.getDeclaredField("settings");
            field.setAccessible(true);
            return (Map<String, Object>) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
