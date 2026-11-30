package ti4.helpers;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.NonNull;
import ti4.discord.JdaService;
import ti4.model.Mapper;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.UnitEmojis;

@UtilityClass
public class Units {

    private static final String EMDASH = "—";
    private static final Pattern UNIT_PATTERN =
            Pattern.compile(RegexHelper.colorRegex(null) + EMDASH + RegexHelper.unitTypeRegex());
    private static final Map<UnitType, Map<String, UnitKey>> keys = new ConcurrentHashMap<>();

    /**
     * <H3> DO NOT ADD NEW VALUES TO THIS OBJECT. </H3>
     * <p>
     * It is being used as a key in some major hashmaps which causes issues when we attempt to save/restore from JSON as JSON map keys have to be strings, not JSON objects. This forces us to use custom mappers to resolve.
     * </p>
     */
    public record UnitKey(UnitType unitType, String colorID) {

        @Override
        public int hashCode() {
            return 31 * Objects.hashCode(unitType == null ? null : unitType.name()) + Objects.hashCode(colorID);
        }

        @JsonIgnore
        public String getColor() {
            return AliasHandler.resolveColor(colorID);
        }

        public String asyncID() {
            return unitType.toString();
        }

        public String unitName() {
            return unitType.plainName();
        }

        public String unitTypeVal() {
            return unitType.getValue();
        }

        public String humanReadableName() {
            return unitType.humanReadableName();
        }

        public TI4Emoji unitEmoji() {
            return unitType.getUnitTypeEmoji();
        }

        @JsonIgnore
        public String getFileName() {
            if (JdaService.testingMode) {
                return getFileName(false);
            }
            return getFileName(RenderRandom.oneIn("unit.destroyerEye", Constants.EYE_CHANCE));
        }

        public String getFileName(boolean eyes) {
            if (unitType == UnitType.Destroyer && eyes) {
                return String.format("%s_dd_eyes.png", colorID);
            }
            if (unitType == UnitType.Celagrom
                    || unitType == UnitType.Lady
                    || unitType == UnitType.Cavalry
                    || unitType == UnitType.Aurelion
                    || unitType == UnitType.Deep) {
                return String.format("%s_%s.png", colorID, "fs");
            }
            if (unitType == UnitType.TyrantsLament) {
                return "TyrantsLament.png";
            }
            if (unitType == UnitType.PlenaryOrbital) {
                return "PlenaryOrbital.png";
            }

            return String.format("%s_%s.png", colorID, asyncID());
        }

        public @NonNull String toString() {
            return String.format("%s—%s", colorID, unitType.humanReadableName());
        }

        public String outputForSave() {
            return String.format("%s%s%s", colorID, EMDASH, asyncID());
        }

        public UnitKey(@JsonProperty("unitType") UnitType unitType, @JsonProperty("colorID") String colorID) {
            this.unitType = unitType;
            this.colorID = colorID;
        }
    }

    @Getter
    public enum UnitType {
        Infantry("gf"),
        Mech("mf"),
        Pds("pd"),
        Spacedock("sd"),
        Monument("monument"), // ground based
        Fighter("ff"),
        Destroyer("dd"),
        Cruiser("ca"),
        Carrier("cv"),
        Dreadnought("dn"),
        Flagship("fs"),
        Warsun("ws"), // ships
        PlenaryOrbital("plenaryorbital"),
        TyrantsLament("tyrantslament"),
        Lady("lady"),
        Celagrom("celagrom"),
        Aurelion("aurelion"),
        Cavalry("cavalry"), // relics
        StarfallPds("starfallpds"),
        MetaliVoidArmaments("metalivoidarmaments"),
        ProjectionOfPower("projectionofpower"),
        ZelianPlanet("zelianplanet"),
        Deep("thedeep");

        public final String value;

        UnitType(String value) {
            this.value = value;
        }

        public String humanReadableName() {
            return switch (this) {
                case Infantry -> "Infantry";
                case Mech -> "Mech";
                case Pds, StarfallPds -> "PDS";
                case Spacedock -> "Space Dock";
                case Fighter -> "Fighter";
                case Destroyer -> "Destroyer";
                case Cruiser -> "Cruiser";
                case Carrier -> "Carrier";
                case Dreadnought -> "Dreadnought";
                case Flagship -> "Flagship";
                case Warsun -> "Warsun";
                case PlenaryOrbital -> "Plenary Orbital";
                case TyrantsLament -> "Tyrant's Lament";
                case Cavalry -> "The Cavalry";
                case Lady -> "The Lady";
                case Celagrom -> "The Celagrom";
                case Aurelion -> "The Aurelion Station";
                case Monument -> "Monument";
                case MetaliVoidArmaments -> "Metali Void Armaments";
                case ProjectionOfPower -> "Projection of Power";
                case ZelianPlanet -> "Zelian Planet";
                case Deep -> "The Deep";
            };
        }

        public String plainName() {
            return switch (this) {
                case Infantry -> "infantry";
                case Mech -> "mech";
                case Pds, StarfallPds -> "pds";
                case Spacedock -> "spacedock";
                case Fighter -> "fighter";
                case Destroyer -> "destroyer";
                case Cruiser -> "cruiser";
                case Carrier -> "carrier";
                case Dreadnought -> "dreadnought";
                case Flagship -> "flagship";
                case Warsun -> "warsun";
                case PlenaryOrbital -> "plenaryorbital";
                case TyrantsLament -> "tyrantslament";
                case Cavalry -> "cavalry";
                case Lady -> "lady";
                case Celagrom -> "celagrom";
                case Aurelion -> "aurelion";
                case Monument -> "monument";
                case MetaliVoidArmaments -> "metalivoidarmaments";
                case ProjectionOfPower -> "projectionofpower";
                case ZelianPlanet -> "zelianplanet";
                case Deep -> "thedeep";
            };
        }

        public TI4Emoji getUnitTypeEmoji() {
            return switch (this) {
                case Infantry -> UnitEmojis.infantry;
                case Mech -> UnitEmojis.mech;
                case Pds, StarfallPds -> UnitEmojis.pds;
                case Spacedock -> UnitEmojis.spacedock;
                case PlenaryOrbital -> UnitEmojis.PlenaryOrbital;
                case Fighter -> UnitEmojis.fighter;
                case Destroyer -> UnitEmojis.destroyer;
                case Cruiser -> UnitEmojis.cruiser;
                case Carrier -> UnitEmojis.carrier;
                case Dreadnought -> UnitEmojis.dreadnought;
                case Flagship, Cavalry, Lady, Celagrom, Aurelion, Deep -> UnitEmojis.flagship;
                case TyrantsLament -> UnitEmojis.TyrantsLament;
                case Warsun -> UnitEmojis.warsun;
                case Monument -> UnitEmojis.Monument;
                case MetaliVoidArmaments -> ExploreEmojis.Relic;
                case ProjectionOfPower -> UnitEmojis.spacedock;
                case ZelianPlanet -> MiscEmojis.resources;
            };
        }

        @Override
        public String toString() {
            return value;
        }

        @JsonCreator
        public static UnitType fromJson(String unitType) {
            if (unitType == null) {
                return null;
            }

            UnitType resolved = findUnitType(unitType);
            if (resolved != null) {
                return resolved;
            }

            for (UnitType candidate : values()) {
                if (candidate.name().equalsIgnoreCase(unitType)) {
                    return candidate;
                }
            }

            throw new IllegalArgumentException("Unknown unit type: " + unitType);
        }
    }

    public enum UnitState {
        none, // . . 0000
        dmg, // . . 0001
        glv, // . . 0010
        dmg_glv, // 0011
        hll,
        dmg_hll,
        glv_hll,
        dmg_glv_hll,
        ;

        public static final int DMG = 0b0000001;
        public static final int GLV = 0b0000010;
        public static final int HLL = 0b0000100;

        public static UnitState of(boolean damaged, boolean galvanized) {
            return of(damaged, galvanized, false);
        }

        public static UnitState of(boolean damaged, boolean galvanized, boolean hallowed) {
            int ord = 0;
            ord |= damaged ? DMG : 0;
            ord |= galvanized ? GLV : 0;
            ord |= hallowed ? HLL : 0;
            return values()[ord];
        }

        public boolean isDamaged() {
            return (ordinal() & DMG) > 0;
        }

        public boolean isGalvanized() {
            return (ordinal() & GLV) > 0;
        }

        public boolean isHallowed() {
            return (ordinal() & HLL) > 0;
        }

        public static List<UnitState> defaultRemoveOrder() {
            return List.of(dmg_hll, dmg, hll, none, dmg_glv_hll, dmg_glv, glv_hll, glv);
        }

        public static List<UnitState> defaultAddOrder() {
            return List.of(glv_hll, glv, dmg_glv_hll, dmg_glv, hll, none, dmg_hll, dmg);
        }

        public static List<UnitState> defaultAddStatusOrder() {
            return List.of(none, dmg, glv, dmg_glv, hll, dmg_hll, glv_hll, dmg_glv_hll);
        }

        public static List<UnitState> defaultRemoveStatusOrder() {
            return List.of(dmg_hll, dmg, dmg_glv_hll, dmg_glv, glv_hll, glv, hll, none);
        }

        public static List<UnitState> unitRenderOrder() {
            return List.of(none, dmg, glv, dmg_glv, hll, dmg_hll, glv_hll, dmg_glv_hll);
        }

        public static List<Integer> emptyList() {
            List<Integer> ls = new ArrayList<>();
            for (int i = 0; i < values().length; i++) ls.add(0);
            return ls;
        }

        public String humanDescr() {
            return switch (this) {
                case none -> "";
                case dmg -> "Damaged";
                case glv -> "Galvanized";
                case dmg_glv -> "Dmg+Galv";
                case hll -> "Hallowed";
                case dmg_hll -> "Dmg+Hallowed";
                case glv_hll -> "Galv+Hallowed";
                case dmg_glv_hll -> "Dmg+Galv+Hallowed";
            };
        }

        public TI4Emoji stateEmoji() {
            return switch (this) {
                case none -> null;
                case dmg -> UnitEmojis.Damaged;
                case glv -> UnitEmojis.Galvanized;
                case dmg_glv -> UnitEmojis.DamagedGalvanized;
                case hll, dmg_hll, glv_hll, dmg_glv_hll -> null;
            };
        }

        public TI4Emoji stateEmojiWithBlank() {
            return switch (this) {
                case none -> UnitEmojis.Blank;
                case dmg -> UnitEmojis.Damaged;
                case glv -> UnitEmojis.Galvanized;
                case dmg_glv -> UnitEmojis.DamagedGalvanized;
                case hll, dmg_hll, glv_hll, dmg_glv_hll -> UnitEmojis.Blank;
            };
        }
    }

    public static UnitState findUnitState(String state) {
        return switch (state) {
            case "none" -> UnitState.none;
            case "dmg", "damaged", "damage" -> UnitState.dmg;
            case "glv", "galvanized", "galv" -> UnitState.glv;
            case "dmg_glv" -> UnitState.dmg_glv;
            case "hll", "hallowed", "hallow" -> UnitState.hll;
            case "dmg_hll" -> UnitState.dmg_hll;
            case "glv_hll" -> UnitState.glv_hll;
            case "dmg_glv_hll" -> UnitState.dmg_glv_hll;
            case null, default -> null;
        };
    }

    public static UnitType findUnitType(String unitType) {
        return switch (AliasHandler.resolveUnit(unitType)) {
            case "gf" -> UnitType.Infantry;
            case "mf" -> UnitType.Mech;
            case "pd", "pds" -> UnitType.Pds;
            case "sd", "csd" -> UnitType.Spacedock;
            case "monument" -> UnitType.Monument;
            case "ff" -> UnitType.Fighter;
            case "dd" -> UnitType.Destroyer;
            case "ca" -> UnitType.Cruiser;
            case "cv" -> UnitType.Carrier;
            case "dn" -> UnitType.Dreadnought;
            case "fs" -> UnitType.Flagship;
            case "ws" -> UnitType.Warsun;
            case "plenaryorbital" -> UnitType.PlenaryOrbital;
            case "tyrantslament" -> UnitType.TyrantsLament;
            case "lady" -> UnitType.Lady;
            case "celagrom" -> UnitType.Celagrom;
            case "aurelion" -> UnitType.Aurelion;
            case "cavalry" -> UnitType.Cavalry;
            case "starfallpds" -> UnitType.StarfallPds;
            case "metaliafb" -> UnitType.MetaliVoidArmaments;
            case "projectionafb" -> UnitType.ProjectionOfPower;
            case "zelianplanet" -> UnitType.ZelianPlanet;
            case "thedeep" -> UnitType.Deep;
            default -> null;
        };
    }

    public static UnitKey getUnitKey(String unitType, String color) {
        UnitType u = findUnitType(unitType);
        if (color == null || u == null) return null;
        return lookupKey(u, color);
    }

    public static UnitKey getUnitKey(UnitType unitType, String color) {
        return lookupKey(unitType, color);
    }

    private static UnitKey lookupKey(UnitType type, String color) {
        String colorID = Mapper.getColorID(color);
        if (type == null || colorID == null) {
            return null;
        }
        var map = keys.computeIfAbsent(type, _ -> new ConcurrentHashMap<>());
        return map.computeIfAbsent(colorID, _ -> new UnitKey(type, colorID));
    }

    @Nullable
    public static UnitKey parseID(String id) {
        if (id.contains(".png")) {
            id = id.replace(".png", "").replace("_", EMDASH).replace("-", EMDASH);
        }

        Matcher unitParser = UNIT_PATTERN.matcher(id);
        if (unitParser.matches()) {
            String colorID = unitParser.group("color");
            String unitType = unitParser.group("unittype");
            return getUnitKey(unitType, colorID);
        }
        return null;
    }
}
