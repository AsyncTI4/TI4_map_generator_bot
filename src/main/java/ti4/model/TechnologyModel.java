package ti4.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import ti4.helpers.PatternHelper;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.UnitEmojis;

@Data
public class TechnologyModel implements ModelInterface, EmbeddableModel {

    private String alias;
    private String name;
    private String shortName;
    private Boolean shrinkName;
    private SortedSet<TechnologyType> types;
    private String requirements;
    private String faction;
    private String baseUpgrade;
    private String text;
    private String notes;
    private String homebrewReplacesID;
    private String imageURL;
    private ComponentSource source;
    private List<String> searchTags = new ArrayList<>();
    private String initials;

    public enum TechnologyType {
        PROPULSION,
        BIOTIC,
        CYBERNETIC,
        WARFARE,
        UNITUPGRADE,
        GENERICTF,
        NONE;

        public String toString() {
            return super.toString().toLowerCase();
        }

        public String emoji() {
            return switch (this) {
                case PROPULSION -> TechEmojis.PropulsionTech.toString();
                case CYBERNETIC -> TechEmojis.CyberneticTech.toString();
                case WARFARE -> TechEmojis.WarfareTech.toString();
                case BIOTIC -> TechEmojis.BioticTech.toString();
                case UNITUPGRADE -> TechEmojis.UnitUpgradeTech.toString();
                case GENERICTF -> TechEmojis.GenericTF.toString();
                case NONE -> "";
            };
        }

        public String readableName() {
            return switch (this) {
                case PROPULSION -> "Propulsion";
                case CYBERNETIC -> "Cybernetic";
                case WARFARE -> "Warfare";
                case BIOTIC -> "Biotic";
                case UNITUPGRADE -> "Unit Upgrade";
                case GENERICTF -> "Generic (TF)";
                case NONE -> "<None>";
            };
        }

        public static final List<TechnologyType> mainFour = List.of(PROPULSION, BIOTIC, CYBERNETIC, WARFARE);
        public static final List<TechnologyType> mainFive =
                List.of(PROPULSION, BIOTIC, CYBERNETIC, WARFARE, UNITUPGRADE);
    }

    public boolean isValid() {
        return alias != null
                && name != null
                && types != null
                && !types.isEmpty()
                // && getRequirements() != null
                // && getFaction() != null
                // && getBaseUpgrade() != null
                && source != null
                && text != null;
    }

    /**
     * @return the first techType in the list of techTypes - this will be broken for techs with multiple types
     * @deprecated Added to handle the switch from [TechnologyType type] -> [List(TechnologyType)] types. Use helpers isPropulsionTech, isCyberneticTech, isBioticTech, isWarfareTech, and isUnitUpgrade instead
     */
    @Deprecated
    @JsonIgnore
    public TechnologyType getType() {
        return types.getFirst();
    }

    @JsonIgnore
    public TechnologyType getFirstType() {
        return types.getFirst();
    }

    @JsonIgnore
    public boolean isType(String type) {
        for (TechnologyType techType : types) {
            if (techType.toString().equalsIgnoreCase(type)) return true;
        }
        return false;
    }

    public boolean isPropulsionTech() {
        return types.contains(TechnologyType.PROPULSION);
    }

    public boolean isCyberneticTech() {
        return types.contains(TechnologyType.CYBERNETIC);
    }

    public boolean isBioticTech() {
        return types.contains(TechnologyType.BIOTIC);
    }

    public boolean isWarfareTech() {
        return types.contains(TechnologyType.WARFARE);
    }

    public boolean isUnitUpgrade() {
        return types.contains(TechnologyType.UNITUPGRADE);
    }

    private boolean isDualPropulsionCybernetic() {
        return isPropulsionTech() && isCyberneticTech();
    }

    private boolean isDualPropulsionBiotic() {
        return isPropulsionTech() && isBioticTech();
    }

    private boolean isDualPropulsionWarfare() {
        return isPropulsionTech() && isWarfareTech();
    }

    private boolean isDualCyberneticBiotic() {
        return isCyberneticTech() && isBioticTech();
    }

    private boolean isDualCyberneticWarfare() {
        return isCyberneticTech() && isWarfareTech();
    }

    private boolean isDualWarfareBiotic() {
        return isWarfareTech() && isBioticTech();
    }

    public boolean hasMoreThanOneType() {
        return types.size() > 1;
    }

    public boolean isFactionTech() {
        return getFaction().isPresent();
    }

    public String getImageFileModifier() {
        if (types.size() == 2) {
            if (isDualPropulsionBiotic()) {
                return "propulsionbiotic";
            } else if (isDualPropulsionCybernetic()) {
                return "propulsioncybernetic";
            } else if (isDualPropulsionWarfare()) {
                return "propulsionwarfare";
            } else if (isDualCyberneticBiotic()) {
                return "cyberneticbiotic";
            } else if (isDualCyberneticWarfare()) {
                return "cyberneticwarfare";
            } else if (isDualWarfareBiotic()) {
                return "warfarebiotic";
            }
        }
        return getType().toString();
    }

    public static final Comparator<TechnologyModel> sortByTechRequirements = TechnologyModel::sortTechsByRequirements;

    public static int sortTechsByRequirements(TechnologyModel t1, TechnologyModel t2) {
        int r1 = t1.getRequirements().orElse("").length();
        int r2 = t2.getRequirements().orElse("").length();
        if (r1 != r2) return r1 < r2 ? -1 : 1;

        int factionOrder = sortFactionTechsFirst(t1, t2);
        return factionOrder == 0 ? t1.name.compareTo(t2.name) : factionOrder;
    }

    public static int sortFactionTechsFirst(TechnologyModel t1, TechnologyModel t2) {
        if (t1.getFaction().isEmpty() && t2.getFaction().isEmpty()) return 0;
        if (t1.getFaction().isPresent() && t2.getFaction().isPresent()) return 0;
        if (t1.getFaction().isPresent() && t2.getFaction().isEmpty()) return 1;
        return -1;
    }

    public static int sortFactionTechsLast(TechnologyModel t1, TechnologyModel t2) {
        return sortFactionTechsFirst(t1, t2) * -1;
    }

    public static final Comparator<TechnologyModel> sortByType = TechnologyModel::sortByType;

    private static int sortByType(TechnologyModel t1, TechnologyModel t2) {
        return t1.getType().compareTo(t2.getType());
    }

    public Optional<String> getBaseUpgrade() {
        return Optional.ofNullable(baseUpgrade);
    }

    public Optional<String> getFaction() {
        return Optional.ofNullable(faction);
    }

    public Optional<String> getRequirements() {
        return Optional.ofNullable(requirements);
    }

    public Optional<String> getHomebrewReplacesID() {
        return Optional.ofNullable(homebrewReplacesID);
    }

    public String getShortName() {
        if (getHomebrewReplacesID().isEmpty()) {
            return Optional.ofNullable(shortName).orElse(name);
        }
        return Optional.ofNullable(shortName)
                .orElse(Mapper.getTech(getHomebrewReplacesID().get()).getShortName());
    }

    public boolean getShrinkName() {
        if (getHomebrewReplacesID().isEmpty()) {
            return Optional.ofNullable(shrinkName).orElse(false);
        }
        return Optional.ofNullable(shrinkName)
                .orElse(Mapper.getTech(getHomebrewReplacesID().get()).getShrinkName());
    }

    public String getInitials() {
        if (getHomebrewReplacesID().isEmpty()) {
            return Optional.ofNullable(initials).orElse(name.substring(0, 1));
        }
        return Optional.ofNullable(initials)
                .orElse(Mapper.getTech(getHomebrewReplacesID().get()).getInitials());
    }

    public String getRepresentation(boolean includeCardText) {
        return getRepresentation(includeCardText, SupportedLanguage.EN);
    }

    public String getRepresentation(boolean includeCardText, SupportedLanguage language) {
        String techName = language == SupportedLanguage.EN ? name : localizedName(language);
        TechnologyType techType = getType();
        String techFaction = getFaction().orElse("");
        String factionEmoji = "";
        if (!techFaction.isBlank())
            factionEmoji = FactionEmojis.getFactionIcon(techFaction).toString();
        String techEmoji = techType.emoji();
        StringBuilder sb = new StringBuilder();
        sb.append(techEmoji).append("_").append(techName).append("_").append(factionEmoji);
        sb.append(source.emoji());
        if (includeCardText) {
            sb.append("\n> ")
                    .append(localizedText(language).replace("\n", "\n> "))
                    .append('\n');
            if (notes != null) {
                sb.append("> -# [")
                        .append(localizedNotes(language).replace("\n", "\n> -# "))
                        .append("]\n");
            }
        }
        return sb.toString();
    }

    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false, false);
    }

    public String localizedText(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.TECHNOLOGY, alias, "text", text, language);
    }

    public String localizedNotes(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.TECHNOLOGY, alias, "notes", notes, language);
    }

    public String localizedName(SupportedLanguage language) {
        return Mapper.getLocalizedText().field(ModelType.TECHNOLOGY, alias, "name", name, language);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, boolean includeRequirements) {
        return getRepresentationEmbed(includeID, includeRequirements, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(
            boolean includeID, boolean includeRequirements, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();

        // TITLE
        StringBuilder prefix = new StringBuilder();
        for (TechnologyType techType : types) {
            prefix.append(techType.emoji());
        }
        prefix.append("**__");
        StringBuilder suffix = new StringBuilder("__**");
        getFaction().ifPresent(faction -> suffix.append(FactionEmojis.getFactionIcon(faction)));
        suffix.append(source.emoji());
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(localizedName(language)), nameLimit) + suffix);

        // DESCRIPTION
        StringBuilder description = new StringBuilder();
        if (includeRequirements) {
            String requirements = Texts.getBean()
                    .format("data_vocab.tech.requirements", Map.of("icons", getRequirementsEmoji()), language);
            description.append('*').append(requirements).append("*\n");
        }
        description.append(localizedText(language));
        if (notes != null) {
            description
                    .append("\n-# [")
                    .append(localizedNotes(language).replace("\n", "\n-# "))
                    .append("]\n");
        }
        eb.setDescription(description.toString());

        // FOOTER
        StringBuilder footer = new StringBuilder();
        if (includeID)
            footer.append(Msg.of("common.embed.cardSource")
                    .with("id", String.valueOf(alias))
                    .with("source", String.valueOf(source))
                    .build(language));
        eb.setFooter(footer.toString());

        eb.setColor(getEmbedColor());
        return eb.build();
    }

    public String getNameRepresentation() {
        return getNameRepresentation(SupportedLanguage.EN);
    }

    public String getNameRepresentation(SupportedLanguage language) {
        StringBuilder title = new StringBuilder();
        String factionEmoji = "";
        String techFaction = getFaction().orElse("");
        if (!techFaction.isBlank())
            factionEmoji = FactionEmojis.getFactionIcon(techFaction).toString();
        String techEmoji = getCondensedReqsEmojis(false);
        title.append(factionEmoji)
                .append(techEmoji)
                .append(" _")
                .append(language == SupportedLanguage.EN ? name : localizedName(language))
                .append("_ ")
                .append(source.emoji());
        return title.toString();
    }

    private Color getEmbedColor() {
        return switch (getType()) {
            case PROPULSION -> Color.blue; // Color.decode("#00FF00");
            case CYBERNETIC -> Color.yellow;
            case BIOTIC -> Color.green;
            case WARFARE -> Color.red;
            case UNITUPGRADE -> Color.black;
            default -> Color.white;
        };
    }

    public TI4Emoji getSingleTechEmoji() {
        return TechEmojis.getBasicTechEmoji(getType().toString());
    }

    public String getCondensedReqsEmojis(boolean single) {
        String reqs = getRequirements().orElse("");
        if (single && "arcanum".equalsIgnoreCase(getFaction().orElse("")) && types.size() == 2) {
            if (isBioticTech() && isPropulsionTech()) return TechEmojis.BioticPropulsion.toString();
            if (isBioticTech() && isCyberneticTech()) return TechEmojis.BioticCybernetic.toString();
            if (isBioticTech() && isWarfareTech()) return TechEmojis.BioticWarfare.toString();
            if (isCyberneticTech() && isPropulsionTech()) return TechEmojis.CyberneticPropulsion.toString();
            if (isCyberneticTech() && isWarfareTech()) return TechEmojis.CyberneticWarfare.toString();
            if (isWarfareTech() && isPropulsionTech()) return TechEmojis.WarfarePropulsion.toString();
        }
        StringBuilder output = new StringBuilder();
        Set<TechnologyType> types = new HashSet<>(this.types);
        for (TechnologyType type : types) {
            switch (type) {
                case PROPULSION -> {
                    String blues = PatternHelper.NON_B_PATTERN.matcher(reqs).replaceAll("");
                    switch (blues) {
                        case "" -> output.append(TechEmojis.PropulsionDisabled);
                        case "B" -> output.append(TechEmojis.PropulsionTech);
                        case "BB" -> output.append(TechEmojis.Propulsion2);
                        case "BBB" -> output.append(TechEmojis.Propulsion3);
                        case "BBBB" -> output.append(TechEmojis.Propulsion4);
                    }
                }
                case CYBERNETIC -> {
                    String yellows = PatternHelper.NON_Y_PATTERN.matcher(reqs).replaceAll("");
                    switch (yellows) {
                        case "" -> output.append(TechEmojis.CyberneticDisabled);
                        case "Y" -> output.append(TechEmojis.CyberneticTech);
                        case "YY" -> output.append(TechEmojis.Cybernetic2);
                        case "YYY" -> output.append(TechEmojis.Cybernetic3);
                        case "YYYY" -> output.append(TechEmojis.Cybernetic4);
                    }
                }
                case BIOTIC -> {
                    String greens = PatternHelper.NON_G_PATTERN.matcher(reqs).replaceAll("");
                    switch (greens) {
                        case "" -> output.append(TechEmojis.BioticDisabled);
                        case "G" -> output.append(TechEmojis.BioticTech);
                        case "GG" -> output.append(TechEmojis.Biotic2);
                        case "GGG" -> output.append(TechEmojis.Biotic3);
                        case "GGGG" -> output.append(TechEmojis.Biotic4);
                    }
                }
                case WARFARE -> {
                    String reds = PatternHelper.NON_R_PATTERN.matcher(reqs).replaceAll("");
                    switch (reds) {
                        case "" -> output.append(TechEmojis.WarfareDisabled);
                        case "R" -> output.append(TechEmojis.WarfareTech);
                        case "RR" -> output.append(TechEmojis.Warfare2);
                        case "RRR" -> output.append(TechEmojis.Warfare3);
                        case "RRRR" -> output.append(TechEmojis.Warfare4);
                    }
                }
                case UNITUPGRADE -> {
                    String unitType = getBaseUpgrade().isEmpty()
                            ? alias
                            : getBaseUpgrade().get();
                    switch (unitType) {
                        case "inf2" -> output.append(UnitEmojis.infantry);
                        case "ff2" -> output.append(UnitEmojis.fighter);
                        case "pds2" -> output.append(UnitEmojis.pds);
                        case "sd2" -> output.append(UnitEmojis.spacedock);
                        case "dd2" -> output.append(UnitEmojis.destroyer);
                        case "cr2" -> output.append(UnitEmojis.cruiser);
                        case "cv2" -> output.append(UnitEmojis.carrier);
                        case "dn2" -> output.append(UnitEmojis.dreadnought);
                        case "ws" -> output.append(UnitEmojis.warsun);
                        default -> output.append(upgradedUnitEmoji());
                    }
                }
                case GENERICTF -> output.append(TechEmojis.GenericTF);
                default -> {}
            }
            if (single) return output.toString();
        }
        return output.toString();
    }

    private TI4Emoji upgradedUnitEmoji() {
        UnitModel unit = Mapper.getUnitModelByTechUpgrade(alias);
        return unit == null ? UnitEmojis.flagship : unit.getUnitEmoji();
    }

    public String getRequirementsEmoji() {
        if (getRequirements().isPresent()) {
            String reqs = getRequirements().get();
            reqs = reqs.replace("B", TechEmojis.PropulsionTech.toString());
            reqs = reqs.replace("Y", TechEmojis.CyberneticTech.toString());
            reqs = reqs.replace("G", TechEmojis.BioticTech.toString());
            reqs = reqs.replace("R", TechEmojis.WarfareTech.toString());
            return reqs;
        }
        return "None";
    }

    public boolean search(String searchString) {
        return alias.toLowerCase().contains(searchString)
                || name.toLowerCase().contains(searchString)
                || getFaction().orElse("").contains(searchString)
                || searchTags.contains(searchString);
    }

    public String getAutoCompleteName() {
        StringBuilder sb = new StringBuilder(name);
        if (getFaction().isPresent()) sb.append(" (").append(getFaction().get()).append(")");
        sb.append(" [").append(source).append("]");
        return sb.toString();
    }
}
