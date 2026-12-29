package ti4.i18n;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import ti4.json.JsonMapperManager;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public final class DataTranslations {

    private static final JsonMapper JSON = JsonMapperManager.basic()
            .rebuild()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private record Key(SupportedLanguage language, ModelType type, String id) {}

    private static final String HOMEBREW_FILE_PREFIX = "homebrew_";
    private static final String HOMEBREW_REWORK_FILE_PREFIX = "homebrew_rework_";

    private enum NamePriority {
        OFFICIAL,
        TWILIGHTS_FALL,
        HOMEBREW,
        HOMEBREW_REWORK
    }

    private record NameKey(SupportedLanguage language, ModelType type, String name) {}

    private final Map<Key, Map<String, String>> entries;
    private final Map<NameKey, String> idsByUnambiguousName;

    private DataTranslations(Map<Key, Map<String, String>> entries, Map<Key, NamePriority> homebrewPriorities) {
        this.entries = Map.copyOf(entries);
        Map<NameKey, Key> keysByName = new HashMap<>();
        Set<NameKey> ambiguousNames = new HashSet<>();
        List<String> aliasFields = List.of("name", "artworkName");
        Comparator<Key> byPriority = Comparator.comparing(key -> priority(key, homebrewPriorities));
        entries.entrySet().stream().sorted(Map.Entry.comparingByKey(byPriority)).forEach(entry -> {
            Key key = entry.getKey();
            for (String field : aliasFields) {
                String name = entry.getValue().get(field);
                if (name == null || name.contains("<")) continue;
                String normalized = SearchText.normalize(name);
                if (normalized.isEmpty()) continue;
                NameKey nameKey = new NameKey(key.language(), key.type(), normalized);
                Key existing = keysByName.putIfAbsent(nameKey, key);
                if (existing == null || existing.equals(key)) continue;
                if (byPriority.compare(existing, key) < 0) continue;
                ambiguousNames.add(nameKey);
            }
        });
        keysByName.keySet().removeAll(ambiguousNames);
        idsByUnambiguousName = keysByName.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey, entry -> entry.getValue().id()));
    }

    private static NamePriority priority(Key key, Map<Key, NamePriority> homebrewPriorities) {
        NamePriority homebrewPriority = homebrewPriorities.get(key);
        if (homebrewPriority != null) return homebrewPriority;
        return isTwilightsFallId(key.id()) ? NamePriority.TWILIGHTS_FALL : NamePriority.OFFICIAL;
    }

    @Nullable
    private static NamePriority homebrewPriority(String fileName) {
        if (fileName.startsWith(HOMEBREW_REWORK_FILE_PREFIX)) return NamePriority.HOMEBREW_REWORK;
        return fileName.startsWith(HOMEBREW_FILE_PREFIX) ? NamePriority.HOMEBREW : null;
    }

    private static boolean isTwilightsFallId(String id) {
        return id.startsWith("tf-") || id.startsWith("tf_");
    }

    @Nullable
    String exactId(ModelType type, String name, SupportedLanguage language) {
        return idsByUnambiguousName.get(new NameKey(language, type, SearchText.normalize(name)));
    }

    public static DataTranslations empty() {
        return new DataTranslations(Map.of(), Map.of());
    }

    public static DataTranslations load(Path root) throws IOException {
        if (Files.notExists(root)) {
            return empty();
        }
        Map<Key, Map<String, String>> entries = new HashMap<>();
        Map<Key, NamePriority> homebrewPriorities = new HashMap<>();
        try (var paths = Files.walk(root)) {
            for (Path file : paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList()) {
                loadFile(file, root.relativize(file), entries, homebrewPriorities);
            }
        }
        return new DataTranslations(entries, homebrewPriorities);
    }

    private static void loadFile(
            Path file, Path relative, Map<Key, Map<String, String>> entries, Map<Key, NamePriority> homebrewPriorities)
            throws IOException {
        if (relative.getNameCount() != 3) {
            throw invalid(relative, "expected a language directory and a model folder");
        }
        String tag = relative.getName(0).toString();
        SupportedLanguage language = SupportedLanguage.playerSelectable().stream()
                .filter(candidate -> !candidate.isEnglish() && candidate.tag().equals(tag))
                .findFirst()
                .orElseThrow(() -> invalid(relative, "unknown overlay locale"));
        ModelType type = ModelType.forDataFolder(relative.getName(1).toString())
                .orElseThrow(() -> invalid(relative, "unknown model folder"));

        JsonNode document;
        try (var input = Files.newInputStream(file)) {
            document = JSON.readTree(input);
        } catch (JacksonException e) {
            throw invalid(relative, "invalid JSON");
        }
        if (!document.isObject()) {
            throw invalid(relative, "expected an object keyed by model ID");
        }
        NamePriority homebrewPriority = homebrewPriority(relative.getFileName().toString());
        for (var entry : document.properties()) {
            String id = entry.getKey();
            if (!id.equals(type.baseId(id))) {
                throw invalid(relative, "unknown or generated model ID " + id);
            }
            Map<String, String> fields = readFields(relative, type, id, entry.getValue());
            Key key = new Key(language, type, id);
            if (entries.putIfAbsent(key, fields) != null) {
                throw invalid(relative, "duplicate model ID " + id);
            }
            if (homebrewPriority != null) homebrewPriorities.put(key, homebrewPriority);
        }
    }

    private static Map<String, String> readFields(Path relative, ModelType type, String id, JsonNode node)
            throws IOException {
        if (!node.isObject() || node.isEmpty()) {
            throw invalid(relative, "expected display fields for " + id);
        }
        Map<String, String> fields = new HashMap<>();
        for (var field : node.properties()) {
            if (!type.supportsDisplayField(field.getKey())) {
                throw invalid(relative, "unknown display field " + id + "/" + field.getKey());
            }
            if (!field.getValue().isString() || field.getValue().stringValue().isBlank()) {
                throw invalid(relative, "expected nonblank text for " + id + "/" + field.getKey());
            }
            fields.put(field.getKey(), field.getValue().stringValue());
        }
        return Map.copyOf(fields);
    }

    private static IOException invalid(Path relative, String detail) {
        return new IOException(relative + ": " + detail);
    }

    @Nullable
    String find(ModelType type, @Nullable String id, String field, SupportedLanguage language) {
        return entries.getOrDefault(new Key(language, type, id), Map.of()).get(field);
    }
}
