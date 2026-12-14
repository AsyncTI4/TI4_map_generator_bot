package ti4.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.UnitHolder;
import ti4.helpers.AliasHandler;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thundersedge.TeHelperUnits;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Source.ComponentSource;
import ti4.service.combat.CombatRollType;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;

@Data
public class UnitModel implements ModelInterface, EmbeddableModel {
    private String id;
    private String baseType;
    private String asyncId;
    private String name;
    private String subtitle;
    private String upgradesFromUnitId;
    private String upgradesToUnitId;
    private String requiredTechId;
    private String faction;
    private Boolean isUpgrade;
    private List<String> eligiblePlanetTypes;
    private List<String> ineligiblePlanetTypes;
    private int moveValue;
    private int productionValue;
    private String basicProduction;
    private int capacityValue;
    private int fleetSupplyBonus;
    private int capacityUsed;
    private float cost;
    private int combatHitsOn;
    private int combatDieCount;
    private int afbHitsOn;
    private int afbDieCount;
    private int bombardHitsOn;
    private int bombardDieCount;
    private int spaceCannonHitsOn;
    private int spaceCannonDieCount;
    private Boolean deepSpaceCannon;
    private Boolean planetaryShield;
    private Boolean sustainDamage;
    private Boolean disablesPlanetaryShield;
    private Boolean canBeDirectHit;
    private Boolean isStructure;
    private Boolean isMonument;
    private Boolean isGroundForce;
    private Boolean isShip;
    private Boolean isSpaceOnly;
    private Boolean isPlanetOnly;
    private String ability;
    private String notes;
    private String flavourText;
    private String unlock; // for Flagshipping homebrew
    private String homebrewReplacesID;
    private String automationID;
    private String imageURL;
    private ComponentSource source;
    private ComponentSource secondarySource;
    private List<String> searchTags = new ArrayList<>();

    // Source: units.json - source of json:
    // https://docs.google.com/spreadsheets/d/1nbHylJyn4VURCRKX8ePmOrLa6dAsc504ww0BPZXIRxU/edit?usp=sharing
    // Google Sheet to JSON script:
    // https://gist.githubusercontent.com/pamelafox/1878143/raw/6c23f71231ce1fa09be2d515f317ffe70e4b19aa/exportjson.js?utm_source=thenewstack&utm_medium=website&utm_content=inline-mention&utm_campaign=platform
    // From: https://thenewstack.io/how-to-convert-google-spreadsheet-to-json-formatted-text/

    public boolean isValid() {
        return id != null
                && !id.isEmpty()
                && baseType != null
                && name != null
                && asyncId != null
                && source != null
                && (getFaction().isEmpty()
                        || Mapper.isValidFaction(getFaction().orElse("").toLowerCase()))
                && new HashSet<>(List.of(
                                "CULTURAL",
                                "HAZARDOUS",
                                "INDUSTRIAL",
                                "TECH_SPECIALTY",
                                "BIOTIC",
                                "CYBERNETIC",
                                "WARFARE",
                                "PROPULSION",
                                "LEGENDARY",
                                "LIGHTNING",
                                "SUPERNOVA",
                                "HOME_PLANET",
                                "MECATOL_REX",
                                "EMPTY_NONANOMALY",
                                "EMPTY"))
                        .containsAll(getEligiblePlanetTypes().stream()
                                .map(String::toUpperCase)
                                .toList())
                && new HashSet<>(List.of(
                                "CULTURAL",
                                "HAZARDOUS",
                                "INDUSTRIAL",
                                "TECH_SPECIALTY",
                                "BIOTIC",
                                "CYBERNETIC",
                                "WARFARE",
                                "PROPULSION",
                                "LEGENDARY",
                                "LIGHTNING",
                                "SUPERNOVA",
                                "HOME_PLANET",
                                "MECATOL_REX",
                                "EMPTY_NONANOMALY",
                                "EMPTY"))
                        .containsAll(getIneligiblePlanetTypes().stream()
                                .map(String::toUpperCase)
                                .toList());
    }

    public String getAlias() {
        return id;
    }

    private String getImageFileSuffix() {
        return "_" + asyncId + ".png";
    }

    public String getColorAsyncID(String color) {
        color = AliasHandler.resolveColor(color);
        color = Mapper.getColorID(color);
        return color + getImageFileSuffix();
    }

    private String getFactionEmoji() {
        FactionModel factionModel = Mapper.getFaction(getFaction().orElse(""));
        if (factionModel != null) {
            return factionModel.getFactionEmoji();
        }
        return "";
    }

    public UnitType getUnitType() {
        return Units.findUnitType(asyncId);
    }

    public TI4Emoji getUnitEmoji() {
        if (getUnitType() == null) return TI4Emoji.getRandomGoodDog();
        return getUnitType().getUnitTypeEmoji();
    }

    public String getUnitRepresentation() {
        String unitString = getUnitEmoji() + " " + name + getFactionEmoji();
        if (getAbility().isPresent()) {
            unitString += ": " + getAbility().get();
        }
        return unitString;
    }

    @JsonIgnore
    public String getRulesText() {
        StringBuilder sb = new StringBuilder(getStatsText());
        if (getAbility().isPresent()) sb.append(getAbility().get()).append(' ');
        return sb.toString();
    }

    @JsonIgnore
    public String getStatsText() {
        StringBuilder sb = new StringBuilder();
        if (getCost() > 0) {
            sb.append("Cost: ");
            float cost = getCost();
            if (cost == 0.5f) {
                sb.append("1(x2)");
            } else {
                sb.append(cost == (int) cost ? "" + (int) cost : "" + cost);
            }
        }
        if (getCombatHitsOn() > 0) {
            sb.append(" Combat: ")
                    .append(rollText(getCombatHitsOn(), getCombatDieCount()))
                    .append(' ');
        }

        if (getSustainDamage()) {
            sb.append("SUSTAIN DAMAGE ");
        }
        if (getAfbDieCount() > 0) {
            sb.append("ANTI-FIGHTER BARRAGE ")
                    .append(rollText(getAfbHitsOn(), getAfbDieCount()))
                    .append(' ');
        }
        if (getSpaceCannonDieCount() > 0) {
            sb.append("SPACE CANNON ")
                    .append(rollText(getSpaceCannonHitsOn(), getSpaceCannonDieCount()))
                    .append(' ');
        }
        if (getBombardDieCount() > 0) {
            sb.append("BOMBARDMENT ")
                    .append(rollText(getBombardHitsOn(), getBombardDieCount()))
                    .append(' ');
        }
        if (getProductionValue() > 0) {
            sb.append("PRODUCTION ");
            sb.append(getProductionValue());
            sb.append(' ');
        }
        if (getCapacityValue() > 0) {
            sb.append("Capacity ");
            sb.append(getCapacityValue());
            sb.append(' ');
        }
        if (getMoveValue() > 0) {
            sb.append("Move ");
            sb.append(getMoveValue());
            sb.append(' ');
        }
        return sb.toString();
    }

    private static String rollText(int hitsOn, int dieCount) {
        return dieCount > 1 ? hitsOn + "x" + dieCount : String.valueOf(hitsOn);
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeAliases) {
        return getRepresentationEmbed(includeAliases, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeAliases, SupportedLanguage language) {
        String factionEmoji = getFaction().isEmpty()
                ? ""
                : Mapper.getFaction(getFaction().get()).getFactionEmoji();
        TI4Emoji unitEmoji = getUnitEmoji();

        EmbedBuilder eb = new EmbedBuilder();

        String prefix = factionEmoji + unitEmoji + " __";
        String suffix = "__ " + getSourceEmoji();
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        String name = Mapper.getLocalizedText().field(ModelType.UNIT, id, "name", this.name, language);
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(name), nameLimit) + suffix, null);
        if (getSubtitle().isPresent()) {
            eb.setDescription("-# " + getSubtitle().get() + " " + getPlanetPlacementRestrictions());
        }

        String values = getValuesText(language);
        if (!values.isEmpty())
            eb.addField(Texts.getBean().render(Msg.of("common.embed.values"), language, null), values, true);
        String dice = getDiceText(language);
        if (!dice.isEmpty())
            eb.addField(Texts.getBean().render(Msg.of("common.embed.rolls"), language, null), dice, true);
        String other = getOtherText(language);
        if (!other.isEmpty())
            eb.addField(Texts.getBean().render(Msg.of("common.embed.traits"), language, null), other, true);
        if (notes != null) {
            eb.addField(
                    Texts.getBean().render(Msg.of("common.embed.ability"), language, null),
                    getAbility().orElse("") + "\n-# [" + notes + "]",
                    false);
        } else if (getAbility().isPresent()) {
            eb.addField(
                    Texts.getBean().render(Msg.of("common.embed.ability"), language, null),
                    getAbility().get(),
                    false);
        }
        if (getUnlock().isPresent())
            eb.addField(
                    Texts.getBean().render(Msg.of("common.embed.unlock"), language, null),
                    getUnlock().get(),
                    false);
        // if (getImageURL() != null) eb.setThumbnail(getImageURL());

        if (includeAliases)
            eb.setFooter(Texts.getBean()
                    .render(
                            Msg.of("common.embed.unit.footer")
                                    .with("id", id)
                                    .with("aliases", String.valueOf(getAsyncIDAliases()))
                                    .with("source", String.valueOf(source)),
                            language,
                            null));

        return eb.build();
    }

    public String getNameRepresentation() {
        return getNameRepresentation(null);
    }

    public String getNameRepresentation(UnitState state) {
        String name = this.name == null ? "" : this.name;
        String stateStr =
                (state == null || state == UnitState.none) ? "" : (state.stateEmoji() + " " + state.humanDescr());
        return stateStr + " " + getFactionEmoji() + " " + getUnitEmoji() + " _" + name + "_ " + getSourceEmoji();
    }

    private String getSourceEmoji() {
        return source.emoji();
    }

    public int getCombatDieCountForAbility(CombatRollType rollType) {
        return switch (rollType) {
            case combatround -> getCombatDieCount();
            case AFB -> getAfbDieCount();
            case bombardment -> getBombardDieCount();
            case SpaceCannonOffence, SpaceCannonDefence -> getSpaceCannonDieCount();
        };
    }

    public int getCombatDieCountForAbility(CombatRollType rollType, Player player) {
        return switch (rollType) {
            case combatround -> getCombatDieCount();
            case AFB -> getAfbDieCount(player);
            case bombardment -> getBombardDieCount(player);
            case SpaceCannonOffence, SpaceCannonDefence -> getSpaceCannonDieCount(player);
        };
    }

    public int getAfbDieCount(Player player) {
        return getAfbDieCount(player, true);
    }

    private int getAfbDieCount(Player player, boolean allowShrapnelTurrets) {
        if (allowShrapnelTurrets && shouldUseShrapnelTurrets(player)) {
            return 2;
        }
        if (afbDieCount == 0
                && isWarsunOrDreadnought()
                && player.getGame().playerHasLeaderUnlockedOrAlliance(player, "zeliancommander")) {
            return 1;
        }
        if (afbDieCount == 0 && "pinktf_flagship".equalsIgnoreCase(id)) {
            UnitModel dd = player.getUnitByType(UnitType.Destroyer);
            UnitModel ca = player.getUnitByType(UnitType.Cruiser);
            UnitModel dn = player.getUnitByType(UnitType.Dreadnought);
            return Stream.of(dd, ca, dn)
                    .filter(UnitModel::getIsUpgrade)
                    .max(Comparator.comparing(m -> m.getExpectedAfbHits(player, allowShrapnelTurrets)))
                    .map(m -> m.getAfbDieCount(player, allowShrapnelTurrets))
                    .orElse(0);
        }
        return afbDieCount;
    }

    private double getExpectedAfbHits(Player player) {
        return getExpectedAfbHits(player, true);
    }

    private double getExpectedAfbHits(Player player, boolean allowShrapnelTurrets) {
        return getAfbDieCount(player, allowShrapnelTurrets)
                * ((10 - getAfbHitsOn(player, allowShrapnelTurrets)) / 10.0d);
    }

    private boolean shouldUseShrapnelTurrets(Player player) {
        return capacityValue > 0
                && player.getFaction().equalsIgnoreCase(player.getGame().getStoredValue("ShrapnelTurretsFaction"))
                && getExpectedAfbHits(player, false) < 0.6;
    }

    private double getExpectedBombardHits(Player player) {
        return getBombardDieCount(player) * ((10 - getBombardHitsOn(player)) / 10.0d);
    }

    private boolean isWarsunOrDreadnought() {
        return "warsun".equalsIgnoreCase(baseType) || "dreadnought".equalsIgnoreCase(baseType);
    }

    public int getSpaceCannonDieCount(Player player) {
        if (player.getGame().getStoredValue("EBSFaction").equalsIgnoreCase(player.getFaction())) {
            if ("spacedock".equalsIgnoreCase(baseType)) {
                return 3;
            }
        }
        if (player.hasRelic("lightrailordnance")) {
            if ("spacedock".equalsIgnoreCase(baseType)) {
                return 2;
            }
        }
        if (player.hasUnit("ralnel_destroyer2") && "destroyer".equalsIgnoreCase(baseType)) {
            return 1;
        }
        if (player.hasUnit("tk-shellofloncara") && "flagship".equalsIgnoreCase(baseType)) {
            return 3;
        }

        return spaceCannonDieCount;
    }

    public int getSpaceCannonHitsOn(Player player) {
        if (player.getGame().getStoredValue("EBSFaction").equalsIgnoreCase(player.getFaction())
                || player.hasRelic("lightrailordnance")) {
            if ("spacedock".equalsIgnoreCase(baseType)) {
                return 5;
            }
        }
        if (player.hasUnit("ralnel_destroyer2") && "destroyer".equalsIgnoreCase(baseType)) {
            if (player.hasTech("pds2")) {
                return 5;
            } else {
                return 6;
            }
        }
        if (player.hasUnit("tk-shellofloncara") && "flagship".equalsIgnoreCase(baseType)) {
            return 5;
        }
        return spaceCannonHitsOn;
    }

    public int getAfbHitsOn(Player player) {
        return getAfbHitsOn(player, true);
    }

    private int getAfbHitsOn(Player player, boolean allowShrapnelTurrets) {
        if (allowShrapnelTurrets && shouldUseShrapnelTurrets(player)) {
            return 8;
        }
        if (afbDieCount == 0
                && isWarsunOrDreadnought()
                && player.getGame().playerHasLeaderUnlockedOrAlliance(player, "zeliancommander")) {
            return 5;
        }
        if (afbDieCount == 0 && "pinktf_flagship".equalsIgnoreCase(id)) {
            UnitModel dd = player.getUnitByType(UnitType.Destroyer);
            UnitModel ca = player.getUnitByType(UnitType.Cruiser);
            UnitModel dn = player.getUnitByType(UnitType.Dreadnought);
            return Stream.of(dd, ca, dn)
                    .filter(UnitModel::getIsUpgrade)
                    .max(Comparator.comparing(m -> m.getExpectedAfbHits(player, allowShrapnelTurrets)))
                    .map(model -> model.getAfbHitsOn(player, allowShrapnelTurrets))
                    .orElse(0);
        }
        return afbHitsOn;
    }

    public int getBombardDieCount(Player player) {
        if ("pinktf_flagship".equalsIgnoreCase(id)) {
            UnitModel dd = player.getUnitByType(UnitType.Destroyer);
            UnitModel ca = player.getUnitByType(UnitType.Cruiser);
            UnitModel dn = player.getUnitByType(UnitType.Dreadnought);
            return Stream.of(dd, ca, dn)
                    .filter(UnitModel::getIsUpgrade)
                    .max(Comparator.comparing(m -> m.getExpectedBombardHits(player)))
                    .map(m -> m.getBombardDieCount(player))
                    .orElse(0);
        }
        if (!player.getGame().getStoredValue("BlitzFaction").equalsIgnoreCase(player.getFaction())) {
            if (player.getGame().getStoredValue("TnelisAgentFaction").equalsIgnoreCase(player.getFaction())
                    && bombardDieCount == 0
                    && afbDieCount > 0) {
                return afbDieCount;
            }
            return bombardDieCount;
        } else {
            if (getIsShip() && !"fighter".equalsIgnoreCase(baseType) && bombardDieCount == 0) {
                return 1;
            } else {
                return bombardDieCount;
            }
        }
    }

    private int getBombardHitsOn(Player player) {
        if ("pinktf_flagship".equalsIgnoreCase(id)) {
            UnitModel dd = player.getUnitByType(UnitType.Destroyer);
            UnitModel ca = player.getUnitByType(UnitType.Cruiser);
            UnitModel dn = player.getUnitByType(UnitType.Dreadnought);
            return Stream.of(dd, ca, dn)
                    .filter(UnitModel::getIsUpgrade)
                    .max(Comparator.comparing(m -> m.getExpectedBombardHits(player)))
                    .map(m -> m.getBombardHitsOn(player))
                    .orElse(0);
        }
        if (!player.getGame().getStoredValue("BlitzFaction").equalsIgnoreCase(player.getFaction())) {
            if (player.getGame().getStoredValue("TnelisAgentFaction").equalsIgnoreCase(player.getFaction())
                    && bombardDieCount == 0
                    && afbDieCount > 0) {
                return afbHitsOn;
            }
            return bombardHitsOn;
        } else {
            if (isShip != null && isShip && !"fighter".equalsIgnoreCase(baseType) && bombardDieCount == 0) {
                return 6;
            } else {
                return bombardHitsOn;
            }
        }
    }

    public int getCombatDieHitsOnForAbility(CombatRollType rollType) {
        return switch (rollType) {
            case combatround -> getCombatHitsOn();
            case AFB -> getAfbHitsOn();
            case bombardment -> getBombardHitsOn();
            case SpaceCannonOffence, SpaceCannonDefence -> getSpaceCannonHitsOn();
        };
    }

    public int getCombatDieHitsOnForAbility(CombatRollType rollType, Player player) {
        return switch (rollType) {
            case combatround -> getCombatHitsOn();
            case AFB -> getAfbHitsOn(player);
            case bombardment -> getBombardHitsOn(player);
            case SpaceCannonOffence, SpaceCannonDefence -> getSpaceCannonHitsOn(player);
        };
    }

    public int getCombatDieHitsOnForAbility(CombatRollType rollType, Player player, UnitHolder uH) {
        return switch (rollType) {
            case combatround -> getCombatHitsOn();
            case AFB -> getAfbHitsOn(player);
            case bombardment -> getBombardHitsOn(player);
            case SpaceCannonOffence, SpaceCannonDefence -> getSpaceCannonHitsOn(player);
        };
    }

    private String getAsyncIDAliases() {
        String aliases = AliasHandler.getUnitListForHelp().getOrDefault(asyncId, asyncId);
        return asyncId + "=" + aliases;
    }

    private String getValuesText(SupportedLanguage language) {
        return getCostText(language) + getMoveText(language) + getProductionText(language) + getCapacityText(language);
    }

    private String getDiceText(SupportedLanguage language) {
        return getCombatText(language) + getAFBText(language) + getBombardText(language) + getSpaceCannonText(language);
    }

    private String getOtherText(SupportedLanguage language) {
        return getPlanetaryShieldText(language) + getSustainDamageText(language);
    }

    private String getCostText(SupportedLanguage language) {
        if (cost >= 1) {
            return Texts.getBean()
                    .render(
                            Msg.of("common.embed.unit.cost")
                                    .with("value", MiscEmojis.getResourceEmoji(Math.round(cost))),
                            language,
                            null);
        } else if (cost == 0.5) {
            return Texts.getBean()
                    .render(
                            Msg.of("common.embed.unit.costPair")
                                    .with("value", MiscEmojis.Resources_1)
                                    .with("unit", getUnitEmoji()),
                            language,
                            null);
        }
        return "";
    }

    private String getMoveText(SupportedLanguage language) {
        if (moveValue > 0) {
            return Texts.getBean().render(Msg.of("common.embed.unit.move").with("value", moveValue), language, null);
        }
        return "";
    }

    private String getProductionText(SupportedLanguage language) {
        if ("res".equals(basicProduction)) {
            return Texts.getBean()
                    .render(
                            Msg.of("common.embed.unit.productionMultiple")
                                    .with("value", MiscEmojis.resources)
                                    .with("dice", productionValue),
                            language,
                            null);
        }
        if (basicProduction != null) {
            return Texts.getBean()
                    .render(
                            Msg.of("common.embed.unit.productionSpecial").with("value", productionValue),
                            language,
                            null);
        }
        if (productionValue > 0) {
            return Texts.getBean()
                    .render(Msg.of("common.embed.unit.production").with("value", productionValue), language, null);
        }
        return "";
    }

    private String getCapacityText(SupportedLanguage language) {
        if (capacityValue > 0) {
            return Texts.getBean()
                    .render(Msg.of("common.embed.unit.capacity").with("value", capacityValue), language, null);
        }
        return "";
    }

    private String getCombatText(SupportedLanguage language) {
        if (combatDieCount == 1) {
            return Texts.getBean()
                    .render(Msg.of("common.embed.unit.combat").with("value", combatHitsOn), language, null);
        } else if (combatDieCount > 1) {
            return Texts.getBean()
                    .render(
                            Msg.of("common.embed.unit.combatMultiple")
                                    .with("value", combatHitsOn)
                                    .with("dice", combatDieCount),
                            language,
                            null);
        } else if ("winnu_flagship".equals(id)) {
            return Texts.getBean()
                    .render(Msg.of("common.embed.unit.combatWinnu").with("value", combatHitsOn), language, null);
        }
        return "";
    }

    private String getAFBText(SupportedLanguage language) {
        if (afbDieCount == 1) {
            return Texts.getBean()
                    .render(Msg.of("common.embed.unit.antifighter").with("value", afbHitsOn), language, null);
        } else if (afbDieCount >= 2) {
            return Texts.getBean()
                    .render(
                            Msg.of("common.embed.unit.antifighterMultiple")
                                    .with("value", afbHitsOn)
                                    .with("dice", afbDieCount),
                            language,
                            null);
        }
        return "";
    }

    private String getBombardText(SupportedLanguage language) {
        if (bombardDieCount == 1) {
            return Texts.getBean()
                    .render(Msg.of("common.embed.unit.bombardment").with("value", bombardHitsOn), language, null);
        } else if (bombardDieCount >= 2) {
            return Texts.getBean()
                    .render(
                            Msg.of("common.embed.unit.bombardmentMultiple")
                                    .with("value", bombardHitsOn)
                                    .with("dice", bombardDieCount),
                            language,
                            null);
        }
        return "";
    }

    private String getSpaceCannonText(SupportedLanguage language) {
        if (spaceCannonDieCount == 1) {
            return Texts.getBean()
                    .render(Msg.of("common.embed.unit.space").with("value", spaceCannonHitsOn), language, null);
        } else if (spaceCannonDieCount >= 2) {
            return Texts.getBean()
                    .render(
                            Msg.of("common.embed.unit.spaceMultiple")
                                    .with("value", spaceCannonHitsOn)
                                    .with("dice", spaceCannonDieCount),
                            language,
                            null);
        }
        return "";
    }

    private String getPlanetaryShieldText(SupportedLanguage language) {
        if (getPlanetaryShield()) {
            return Texts.getBean().render(Msg.of("common.embed.unit.planetary"), language, null);
        }
        return "";
    }

    private String getSustainDamageText(SupportedLanguage language) {
        if (getSustainDamage()) {
            return Texts.getBean().render(Msg.of("common.embed.unit.sustain"), language, null);
        }
        return "";
    }

    public boolean search(String searchString) {
        return name.toLowerCase().contains(searchString)
                || getFaction().orElse("").toLowerCase().contains(searchString)
                || id.toLowerCase().contains(searchString)
                || baseType.toLowerCase().contains(searchString)
                || getSubtitle().orElse("").toLowerCase().contains(searchString)
                || searchTags.contains(searchString);
    }

    public static int sortFactionUnitsFirst(UnitModel a, UnitModel b) {
        boolean fa = a.getFaction().isEmpty();
        boolean fb = b.getFaction().isEmpty();
        if (fa && fb) return 0;
        if (!fa && !fb) return 0;
        if (!fa) return -1;
        return 1;
    }

    public String getAutoCompleteName() {
        StringBuilder sb = new StringBuilder();
        sb.append(name).append(" (");
        if (getFaction().isPresent()) sb.append(getFaction().get()).append(' ');
        sb.append(baseType).append(") [");
        sb.append(source).append("]");
        return sb.toString();
    }

    public boolean getDeepSpaceCannon(Player player) {
        if (player.hasRelic("lightrailordnance")) {
            if ("spacedock".equalsIgnoreCase(baseType)) {
                return true;
            }
        }
        if (player.hasUnit("ralnel_destroyer2") && "destroyer".equalsIgnoreCase(baseType)) {
            return false;
        }
        if (player.hasUnit("tk-shellofloncara") && "flagship".equalsIgnoreCase(baseType)) {
            return true;
        }
        return getDeepSpaceCannon();
    }

    public boolean getDeepSpaceCannon() {
        return Optional.ofNullable(deepSpaceCannon).orElse(false);
    }

    public boolean getPlanetaryShield() {
        return Optional.ofNullable(planetaryShield).orElse(false);
    }

    public boolean getSustainDamage() {
        return Optional.ofNullable(sustainDamage).orElse(false);
    }

    public boolean getSustainDamage(Player player, UnitHolder space) {
        Game game = player.getGame();
        boolean base = getSustainDamage();
        boolean adjQuietus = TeHelperUnits.affectedByQuietus(game, player, space);
        return !adjQuietus && base;
    }

    public boolean getDisablesPlanetaryShield() {
        return Optional.ofNullable(disablesPlanetaryShield).orElse(false);
    }

    public boolean getCanBeDirectHit() {
        return Optional.ofNullable(canBeDirectHit).orElse(false);
    }

    public boolean getIsStructure() {
        return Optional.ofNullable(isStructure).orElse(false);
    }

    public boolean getIsMonument() {
        return Optional.ofNullable(isMonument).orElse(false);
    }

    public boolean getIsGroundForce() {
        return Optional.ofNullable(isGroundForce).orElse(false);
    }

    public boolean getIsShip() {
        return Optional.ofNullable(isShip).orElse(false);
    }

    @JsonIgnore
    public boolean isNonFighterShip() {
        return getIsShip() && getUnitType() != UnitType.Fighter;
    }

    public boolean getIsSpaceOnly() {
        return Optional.ofNullable(isSpaceOnly).orElse(getIsShip());
    }

    public boolean getIsPlanetOnly() {
        return Optional.ofNullable(isPlanetOnly).orElse(getIsStructure());
    }

    public Optional<String> getUpgradesFromUnitId() {
        return Optional.ofNullable(upgradesFromUnitId);
    }

    public Optional<String> getUpgradesToUnitId() {
        return Optional.ofNullable(upgradesToUnitId);
    }

    public boolean getIsUpgrade() {
        if (isUpgrade != null) {
            return isUpgrade;
        }
        return upgradesFromUnitId != null;
    }

    public Optional<String> getRequiredTechId() {
        return Optional.ofNullable(requiredTechId);
    }

    private Optional<String> getSubtitle() {
        return Optional.ofNullable(subtitle);
    }

    public Optional<String> getFaction() {
        return Optional.ofNullable(faction);
    }

    public Optional<String> getAbility() {
        return Optional.ofNullable(ability);
    }

    private Optional<String> getUnlock() {
        return Optional.ofNullable(unlock);
    }

    public Optional<String> getHomebrewReplacesID() {
        return Optional.ofNullable(homebrewReplacesID);
    }

    public List<String> getEligiblePlanetTypes() {
        return Optional.ofNullable(eligiblePlanetTypes).orElse(Collections.emptyList());
    }

    public List<String> getIneligiblePlanetTypes() {
        return Optional.ofNullable(ineligiblePlanetTypes).orElse(Collections.emptyList());
    }

    public boolean canBePlacedOnPlanetTypes(Collection<String> planetTypes) {
        if (planetTypes == null) {
            return false;
        }
        List<String> normalizedTypes = planetTypes.stream()
                .filter(Objects::nonNull)
                .map(String::toUpperCase)
                .toList();
        return (getEligiblePlanetTypes().isEmpty()
                        || getEligiblePlanetTypes().stream()
                                .map(String::toUpperCase)
                                .anyMatch(normalizedTypes::contains))
                && getIneligiblePlanetTypes().stream().map(String::toUpperCase).noneMatch(normalizedTypes::contains);
    }

    private String getMonumentPlanetTypeEmoji(String planetType) {
        return switch (planetType.toLowerCase()) {
            case "cultural", "industrial", "hazardous" ->
                ExploreEmojis.getTraitEmoji(planetType).toString();
            case "legendary" -> MiscEmojis.LegendaryPlanet.toString();
            case "lightning" -> PlanetEmojis.Lightning.toString();
            case "supernova" -> MiscEmojis.Supernova.toString();
            case "home_planet" -> getFactionEmoji();
            case "empty", "empty_nonanomaly" -> ExploreEmojis.Frontier.toString();
            case "tech_specialty" -> TechEmojis.NonUnitTechSkip.toString();
            case "biotic", "cybernetic", "warfare", "propulsion" ->
                TechEmojis.getBasicTechEmoji(planetType).toString();
            case "mecatol_rex" -> PlanetEmojis.Mecatol.toString();
            default -> TI4Emoji.getRandomGoodDog().toString();
        };
    }

    private String getPlanetPlacementRestrictions() {
        StringBuilder sb = new StringBuilder();
        for (String type : getEligiblePlanetTypes()) {
            sb.append(getMonumentPlanetTypeEmoji(type));
        }
        if (!getIneligiblePlanetTypes().isEmpty()) {
            if (!sb.isEmpty()) {
                sb.append(" · ");
            }
            sb.append("Not: ");
            for (String type : getIneligiblePlanetTypes()) {
                sb.append(getMonumentPlanetTypeEmoji(type));
            }
        }
        return sb.toString();
    }
}
