package ti4.service.objectives;

import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public enum CustomObjective {
    CUSTODIANS("custodians", "Custodian/Imperial"),
    IMPERIAL_RIDER("imperial_rider", "Imperial Rider"),
    POLITICAL_CENSURE("political_censure", "Political Censure"),
    SEED_OF_AN_EMPIRE("seed_of_an_empire", "Seed of an Empire"),
    STYX_WIN("styx_win", "Styx Win"),
    IXTHIAN_REX_POINT("ixthian_rex_point", "Ixthian Rex Point"),
    SHARD_OF_THE_THRONE("shard_of_the_throne", "Shard of the Throne"),
    CROWN_OF_EMPHIDIA("crown_of_emphidia", "The Crown of Emphidia"),
    CONTROL_ORDINIAN("control_ordinian", "Control Ordinian"),
    LIBERATE_ORDINIAN("liberate_ordinian", "Liberate Ordinian"),
    STELLAR_ATOMICS("stellar_atomics", "Stellar Atomics"),
    ASCEND("ascend", "Ascend"),
    ZEALOUS_ORTHODOXY("zealous_orthodoxy", "Zealous Orthodoxy"),
    COATL_CONTROL("coatl_control", "Coatl Control"),
    COATL_HS("coatl_hs", "Coatl HS"),
    STARLIGHT_THRONE("starlight_throne", "The Starlight Throne"),
    VOICE_OF_THE_COUNCIL("voice_of_the_council", "Voice of the Council"),
    SOVEREIGN_CROWN("sovereign_crown", "Sovereign Crown");

    private static final Pattern NUMBERED_KEY = Pattern.compile("(.+) \\((\\d+)\\)");

    private final String id;
    private final String legacyName;

    CustomObjective(String id, String legacyName) {
        this.id = id;
        this.legacyName = legacyName;
    }

    public String id() {
        return id;
    }

    public String legacyName() {
        return legacyName;
    }

    public String storageKey() {
        return id;
    }

    public String numberedStorageKey(int number) {
        return storageKey() + " (" + number + ")";
    }

    public String numberedLegacyName(int number) {
        return legacyName + " (" + number + ")";
    }

    public static boolean scoresRepeatedly(String key) {
        return fromKey(key)
                .filter(objective ->
                        objective == CUSTODIANS || objective == IMPERIAL_RIDER || objective == SOVEREIGN_CROWN)
                .isPresent();
    }

    public boolean matches(String key) {
        return fromKey(key).filter(this::equals).isPresent()
                || numberedBase(key)
                        .flatMap(CustomObjective::fromKey)
                        .filter(this::equals)
                        .isPresent();
    }

    public static Optional<CustomObjective> fromKey(String key) {
        if (key == null) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(objective -> objective.id.equals(key) || objective.legacyName.equals(key))
                .findFirst();
    }

    public static Optional<CustomObjective> fromKeyOrNumbered(String key) {
        return fromKey(key).or(() -> numberedBase(key).flatMap(CustomObjective::fromKey));
    }

    public static Optional<Integer> numberOf(String key) {
        if (key == null) {
            return Optional.empty();
        }
        Matcher matcher = NUMBERED_KEY.matcher(key);
        if (!matcher.matches() || fromKey(matcher.group(1)).isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(Integer.parseInt(matcher.group(2)));
    }

    public static String englishName(String key) {
        Optional<CustomObjective> exact = fromKey(key);
        if (exact.isPresent()) {
            return exact.get().legacyName;
        }
        Optional<Integer> number = numberOf(key);
        if (number.isPresent()) {
            return fromKeyOrNumbered(key).orElseThrow().legacyName + " (" + number.get() + ")";
        }
        return key;
    }

    private static Optional<String> numberedBase(String key) {
        if (key == null) {
            return Optional.empty();
        }
        Matcher matcher = NUMBERED_KEY.matcher(key);
        return matcher.matches() ? Optional.of(matcher.group(1)) : Optional.empty();
    }
}
