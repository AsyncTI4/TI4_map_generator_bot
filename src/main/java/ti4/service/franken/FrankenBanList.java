package ti4.service.franken;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import ti4.helpers.Constants;

public enum FrankenBanList {
    Weak_Components(
            "Weak Components",
            "Removes less exciting components for a more empowered draft",
            Map.ofEntries(
                    Map.entry(
                            Constants.BREAKTHROUGH,
                            List.of(
                                    "argentbt",
                                    "atokerabt",
                                    "bastionbt",
                                    "cheiranbt",
                                    "edynbt",
                                    "florzenbt",
                                    "gheminabt",
                                    "jolnarbt",
                                    "kaltrimbt",
                                    "kolleccbt",
                                    "mentakbt",
                                    "mortheusbt",
                                    "qhetbt",
                                    "saarbt",
                                    "tnelisbt",
                                    "uydaibt",
                                    "xinbt")),
                    Map.entry(
                            Constants.ABILITY,
                            List.of(
                                    "aetherpassage",
                                    "ancient_knowledge",
                                    "arbiters",
                                    "black_markets",
                                    "conspirators",
                                    "deep_mining",
                                    "devotion",
                                    "facsimile",
                                    "foresight",
                                    "future_sight",
                                    "iconoclasm",
                                    "illusory_presence",
                                    "information_brokers",
                                    "laws_order",
                                    "meditation",
                                    "mercenaries",
                                    "moult",
                                    "munitions",
                                    "orbital_drop",
                                    "projection_of_power",
                                    "quash",
                                    "questing_prince",
                                    "raid_formation",
                                    "reclamation",
                                    "rule_of_two",
                                    "ruthless",
                                    "scrap_metal",
                                    "starfall_gunnery",
                                    "transformation_protocol",
                                    "underhanded_maneuver",
                                    "voidborn")),
                    Map.entry(
                            Constants.BAN_FLEET,
                            List.of(
                                    "arborec",
                                    "kaltrim",
                                    "keleresa",
                                    "keleresm",
                                    "keleresx",
                                    "kyro",
                                    "letnev",
                                    "nekro",
                                    "onyxxa",
                                    "titans",
                                    "toldar",
                                    "winnu",
                                    "zephyrion")),
                    Map.entry(
                            Constants.BAN_HS,
                            List.of(
                                    "arvaxi",
                                    "bastion",
                                    "bentor",
                                    "florzen",
                                    "ghemina",
                                    "hacan",
                                    "kolume",
                                    "naaz",
                                    "nokar",
                                    "saar",
                                    "thrones",
                                    "zephyrion")),
                    Map.entry(Constants.BAN_COMMODITIES, List.of("belkosea")),
                    Map.entry(
                            Constants.LEADER,
                            List.of(
                                    "arboreccommander",
                                    "argentagent",
                                    "argenthero",
                                    "belkoseaagent",
                                    "cheirancommander",
                                    "cymiaecommander",
                                    "dihmohnagent",
                                    "edyncommander",
                                    "firmamentcommander",
                                    "florzenagent",
                                    "gheminaagent",
                                    "hacancommander",
                                    "keleresagent",
                                    "khraskhero",
                                    "kolumehero",
                                    "kortaliagent",
                                    "l1z1xagent",
                                    "l1z1xcommander",
                                    "letnevagent",
                                    "lizhoagent",
                                    "mortheusagent",
                                    "mortheuscommander",
                                    "mortheushero",
                                    "naalucommander",
                                    "nivynagent",
                                    "nivyncommander",
                                    "olradincommander",
                                    "saarcommander",
                                    "saarhero",
                                    "sardakkagent",
                                    "sardakkhero",
                                    "solagent",
                                    "solcommander",
                                    "titansagent",
                                    "tnelisagent",
                                    "veldyragent",
                                    "vyserixagent",
                                    "xanagent",
                                    "yssarilcommander",
                                    "zealotscommander")),
                    Map.entry(
                            Constants.PROMISSORY_NOTE_ID,
                            List.of(
                                    "ambuscade",
                                    "bapnxan",
                                    "crucible",
                                    "dspnatok",
                                    "dspnchei",
                                    "dspncymi",
                                    "dspndihm",
                                    "dspnkjal",
                                    "dspnkolu",
                                    "dspnlizh",
                                    "dspnmirv",
                                    "dspnnoka",
                                    "dspnqhet",
                                    "dspnrhod",
                                    "dspnuyda",
                                    "dspnzeli",
                                    "favor",
                                    "greyfire",
                                    "ragh",
                                    "raisethestandard",
                                    "scepter",
                                    "spynet",
                                    "tekklar")),
                    Map.entry(
                            Constants.TECH,
                            List.of(
                                    "bakalor",
                                    "bio",
                                    "dsaxisb",
                                    "dscheir",
                                    "dsdihmdn",
                                    "dsfreeg",
                                    "dsgledb",
                                    "dskollb",
                                    "dskolly",
                                    "dskortr",
                                    "dskyrog",
                                    "dskyroy",
                                    "dsmirvr",
                                    "dsmortr",
                                    "dsnivyy",
                                    "dsolrab",
                                    "dsrhodb",
                                    "dszelir",
                                    "gr",
                                    "htp",
                                    "ic",
                                    "is",
                                    "l4",
                                    "lgf",
                                    "parasite-firm",
                                    "parasite-obs",
                                    "planesplitter-firm",
                                    "planesplitter-obs",
                                    "sc",
                                    "scc",
                                    "so",
                                    "tp",
                                    "vpw")),
                    Map.entry(
                            Constants.UNIT_ID,
                            List.of(
                                    "augers_flagship",
                                    "axis_flagship",
                                    "axis_mech",
                                    "cabal_mech",
                                    "celdauri_flagship",
                                    "cheiran_flagship",
                                    "cymiae_flagship",
                                    "cymiae_mech",
                                    "dihmohn_mech",
                                    "edyn_flagship",
                                    "florzen_mech",
                                    "freesystems_flagship",
                                    "hacan_flagship",
                                    "kalora_flagship",
                                    "kollecc_mech",
                                    "kolume_flagship",
                                    "lizho_flagship",
                                    "lunarium_flagship",
                                    "mirveda_mech",
                                    "mortheus_mech",
                                    "muaat_flagship",
                                    "mykomentori_flagship",
                                    "mykomentori_mech",
                                    "naaz_flagship",
                                    "nivyn_flagship",
                                    "nokar_flagship",
                                    "nokar_mech",
                                    "nomad_mech",
                                    "onyxxa_mech",
                                    "ralnel_flagship",
                                    "saar_mech",
                                    "titans_flagship",
                                    "uydai_flagship",
                                    "veldyr_flagship",
                                    "xan_mech",
                                    "zealots_flagship",
                                    "zealots_mech",
                                    "zelian_mech")),
                    Map.entry(Constants.TILE_NAME, List.of("102", "21", "22", "23")))),

    OP_Components(
            "OP Components",
            "Removes high powered components for a more balanced draft",
            Map.ofEntries(
                    Map.entry(
                            Constants.BREAKTHROUGH,
                            List.of(
                                    "deepwroughtbt",
                                    "ghostbt",
                                    "lanefirbt",
                                    "mirvedabt",
                                    "sardakkbt",
                                    "solbt",
                                    "zealotsbt")),
                    Map.entry(
                            Constants.ABILITY,
                            List.of(
                                    "autonetic_memory",
                                    "classified_developments",
                                    "liberate",
                                    "pillage",
                                    "plague_reservoir",
                                    "prescience",
                                    "raider_coves",
                                    "strategic_fluidity",
                                    "sundered",
                                    "technological_singularity",
                                    "telepathic",
                                    "the_company")),
                    Map.entry(Constants.BAN_HS, List.of("crimson")),
                    Map.entry(
                            Constants.LEADER,
                            List.of(
                                    "edynhero",
                                    "jolnaragent",
                                    "kyrohero",
                                    "lanefirhero",
                                    "mahactcommander",
                                    "mahactcommander_y",
                                    "naaluagent-te",
                                    "tnelishero",
                                    "winnuhero")),
                    Map.entry(
                            Constants.TECH,
                            List.of("asn", "dsbelkff", "dssarcdd", "dsuydab", "dt2", "exo2", "lw2", "nf", "qdn")),
                    Map.entry(Constants.UNIT_ID, List.of("mahact_mech_y")),
                    Map.entry(Constants.TILE_NAME, List.of("115", "99"))));

    private final String id;

    @Getter
    private final String description;

    @Getter
    private final Map<String, List<String>> bansByType;

    FrankenBanList(String id, String description, Map<String, List<String>> bansByType) {
        this.id = id;
        this.description = description;
        this.bansByType = bansByType;
    }

    public String getName() {
        return id;
    }

    public List<String> getFlattenedBans() {
        List<String> out = new ArrayList<>();

        for (Map.Entry<String, List<String>> e : bansByType.entrySet()) {
            for (String v : e.getValue()) {
                out.add(e.getKey() + ": " + v);
            }
        }

        return Collections.unmodifiableList(out);
    }

    public static FrankenBanList fromString(String id) {
        if (id == null) {
            return null;
        }

        for (FrankenBanList list : values()) {
            if (list.id.equalsIgnoreCase(id)) {
                return list;
            }
        }

        return null;
    }

    public static List<String> getAvailableBanListNames() {
        List<String> names = new ArrayList<>();

        for (FrankenBanList list : values()) {
            names.add(list.id);
        }

        return names;
    }

    public static List<FrankenBanList> getAllBanLists() {
        return Arrays.asList(values());
    }

    @Override
    public String toString() {
        return id;
    }

    public String getAutoCompleteName() {
        return id + ": " + description;
    }

    public boolean search(String searchString) {
        if (searchString == null) {
            return false;
        }

        String lower = searchString.toLowerCase();

        if (id.toLowerCase().contains(lower)) {
            return true;
        }

        if (description.toLowerCase().contains(lower)) {
            return true;
        }

        for (Map.Entry<String, List<String>> e : bansByType.entrySet()) {
            if (e.getKey().toLowerCase().contains(lower)) {
                return true;
            }

            for (String v : e.getValue()) {
                if (v.toLowerCase().contains(lower)) {
                    return true;
                }
            }
        }

        return false;
    }

    public List<String> getBansForType(String type) {
        return bansByType.getOrDefault(type, Collections.emptyList());
    }
}
