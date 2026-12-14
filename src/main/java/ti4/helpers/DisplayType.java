package ti4.helpers;

import lombok.Getter;

@Getter
public enum DisplayType {
    all("all"),
    map("map"),
    stats("stats"),
    split("split"),
    system("system"),
    wormholes("wormholes"),
    anomalies("anomalies"),
    legendaries("legendaries"),
    empties("empties"),
    exile("exile"),
    aetherstream("aetherstream"),
    spacecannon("space_cannon_offense"),
    traits("traits"),
    techskips("technology_specialties"),
    attachments("attachments"),
    faunus("faunus"),
    shipless("shipless"),
    googly("googly"),
    landscape("landscape"),
    unlocked("unlocked_units"); // Master Display Type = Map, force HexBorder = Solid, hide locked units (have a CC of
    // their
    // colour in their system)

    private final String value;

    DisplayType(String value) {
        this.value = value;
    }
}
