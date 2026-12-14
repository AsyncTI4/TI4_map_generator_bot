package ti4.model;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.Data;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.StringUtils;
import ti4.helpers.AliasHandler;
import ti4.helpers.Helper;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;

@Data
public class FactionModel implements ModelInterface, EmbeddableModel {
    private String alias;
    private String factionName;
    private String shortName;
    private String shortTag;
    private String homeSystem;
    private String startingFleet;
    private int commodities;
    private String complexity;
    private List<String> factionTech;
    private List<String> startingTech;
    private List<String> startingTechOptions;
    private Integer startingTechAmount;
    private List<String> homePlanets;
    private List<String> abilities;
    private List<String> leaders;
    private List<String> promissoryNotes;
    private List<String> units;
    private ComponentSource source;
    private String homebrewReplacesID;
    private String factionSheetFrontImageURL;
    private String factionSheetBackImageURL;
    private String factionReferenceImageURL;
    private String wikiURL;
    private List<String> preferredColours;
    private Integer priorityNumber;
    private String lore;
    private List<String> quotes;
    private String information;

    public boolean isValid() {
        return alias != null
                && factionName != null
                && homeSystem != null
                && startingFleet != null
                && factionTech != null
                && (startingTech != null || (startingTechOptions != null && startingTechAmount != null))
                && homePlanets != null
                && abilities != null
                && leaders != null
                && promissoryNotes != null
                && units != null
                && source != null;
    }

    public String getFactionEmoji() {
        if (homebrewReplacesID != null)
            return FactionEmojis.getFactionIcon(homebrewReplacesID).toString();
        return FactionEmojis.getFactionIcon(alias).toString();
    }

    public String getShortName() {
        return Optional.ofNullable(shortName).orElse(StringUtils.capitalize(alias));
    }

    public String getShortTag() {
        return StringUtils.left(Optional.ofNullable(shortTag).orElse(alias), 3).toUpperCase();
    }

    public List<String> getFactionTech() {
        return new ArrayList<>(factionTech);
    }

    public List<String> getStartingTech() {
        if (startingTech == null) return null;
        return new ArrayList<>(startingTech);
    }

    public int finalStartingTechAmount() {
        int amount = 0;
        if (getStartingTech() != null) amount += getStartingTech().size();
        if (startingTechAmount != null) amount += startingTechAmount;
        if (alias.startsWith("keleres")) amount += 2;
        return amount;
    }

    public List<String> getHomePlanets() {
        return new ArrayList<>(homePlanets);
    }

    public List<String> getAbilities() {
        return new ArrayList<>(abilities);
    }

    public List<String> getLeaders() {
        return new ArrayList<>(leaders);
    }

    public List<String> getPromissoryNotes() {
        return new ArrayList<>(promissoryNotes);
    }

    public List<String> getUnits() {
        return new ArrayList<>(units);
    }

    public Optional<String> getHomebrewReplacesID() {
        return Optional.ofNullable(homebrewReplacesID);
    }

    public String getComplexity() {
        return Optional.ofNullable(complexity).orElse("Not added to bot yet");
    }

    private Optional<String> getFactionSheetFrontImageURL() {
        return Optional.ofNullable(factionSheetFrontImageURL);
    }

    private Optional<String> getFactionSheetBackImageURL() {
        return Optional.ofNullable(factionSheetBackImageURL);
    }

    private Optional<String> getFactionReferenceImageURL() {
        return Optional.ofNullable(factionReferenceImageURL);
    }

    private Optional<String> getWikiURL() {
        return Optional.ofNullable(wikiURL);
    }

    public String getBreakthrough() {
        String breakthrough = alias + "bt";
        if (breakthrough.contains("keleres")) {
            breakthrough = "keleresbt";
        }
        return breakthrough;
    }

    public List<String> getPreferredColours() {
        return Optional.ofNullable(preferredColours)
                .orElse(
                        homebrewReplacesID != null
                                ? Mapper.getFaction(homebrewReplacesID).getPreferredColours()
                                : new ArrayList<>());
    }

    public String getLinksText() {
        StringBuilder sb = new StringBuilder();
        getFactionSheetFrontImageURL()
                .ifPresent(
                        url -> sb.append("[Faction Sheet Front](").append(url).append(")\n"));
        getFactionSheetBackImageURL()
                .ifPresent(url -> sb.append("[Faction Sheet Back](").append(url).append(")\n"));
        getFactionReferenceImageURL()
                .ifPresent(
                        url -> sb.append("[Quick Reference Card](").append(url).append(")\n"));
        getWikiURL().ifPresent(url -> sb.append("[Wiki Link](").append(url).append(")\n"));
        return sb.toString();
    }

    public String getFactionSheetMessage() {
        if (getFactionSheetFrontImageURL().isEmpty()
                && getFactionSheetBackImageURL().isEmpty()) return null;

        StringBuilder sb = new StringBuilder("## Faction Sheet: ");
        getFactionSheetFrontImageURL()
                .ifPresent(url -> sb.append("[Front](").append(url).append(") "));
        getFactionSheetBackImageURL()
                .ifPresent(url -> sb.append("[Back](").append(url).append(") "));
        getWikiURL().ifPresent(url -> sb.append("[Wiki Link](").append(url).append(")"));
        return sb.toString();
    }

    public String getNameRepresentation() {
        return getFactionEmoji() + " _" + factionName + "_ " + source.emoji();
    }

    @Override
    public MessageEmbed getRepresentationEmbed() {
        return getRepresentationEmbed(false, false);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, boolean includeAliases) {
        return getRepresentationEmbed(includeID, includeAliases, SupportedLanguage.EN);
    }

    public MessageEmbed getRepresentationEmbed(boolean includeID, boolean includeAliases, SupportedLanguage language) {
        EmbedBuilder eb = new EmbedBuilder();

        // TITLE
        String prefix = getFactionEmoji() + " __**";
        String suffix = "**__" + source.emoji();
        String display = Mapper.getLocalizedText().field(ModelType.FACTION, alias, "name", factionName, language);
        int nameLimit = MessageEmbed.TITLE_MAX_LENGTH - prefix.length() - suffix.length();
        eb.setTitle(prefix + StringUtils.abbreviate(String.valueOf(display), nameLimit) + suffix);
        getWikiURL().ifPresent(eb::setUrl);

        getFactionSheetFrontImageURL().ifPresent(eb::setImage);

        // FOOTER
        StringBuilder footer = new StringBuilder();
        if (includeID)
            footer.append(Texts.getBean()
                    .render(
                            Msg.of("common.embed.cardSource")
                                    .with("id", String.valueOf(alias))
                                    .with("source", String.valueOf(source)),
                            language,
                            null));
        if (includeAliases)
            footer.append("\n")
                    .append(Texts.getBean()
                            .render(
                                    Msg.of("common.embed.tokenAliases")
                                            .with(
                                                    "aliases",
                                                    String.valueOf(AliasHandler.getFactionAliasEntryList(alias))),
                                    language,
                                    null));
        eb.setFooter(footer.toString());

        eb.setColor(Color.black);
        return eb.build();
    }

    public MessageEmbed fancyEmbed() {
        return fancyEmbeds().getFirst();
    }

    public List<MessageEmbed> fancyEmbeds() {
        return fancyEmbeds(SupportedLanguage.EN);
    }

    public List<MessageEmbed> fancyEmbeds(SupportedLanguage language) {
        List<FancyEmbedField> fields = getFancyEmbedFields(language);
        List<MessageEmbed> embeds = new ArrayList<>();
        EmbedBuilder builder = newFancyEmbedBuilder(language, false);
        int embedLength = builder.length();
        int fieldCount = 0;
        for (FancyEmbedField field : fields) {
            List<String> values = splitFancyEmbedFieldValue(field.value());
            for (int index = 0; index < values.size(); index++) {
                String name = index == 0
                        ? StringUtils.abbreviate(field.name(), 256)
                        : getContinuedFancyEmbedFieldName(language, field.name(), index);
                String value = values.get(index);
                if (fieldCount == 25 || embedLength + name.length() + value.length() > 6000) {
                    embeds.add(builder.build());
                    builder = newFancyEmbedBuilder(language, true);
                    embedLength = builder.length();
                    fieldCount = 0;
                }
                builder.addField(name, value, field.inline());
                embedLength += name.length() + value.length();
                fieldCount++;
            }
        }
        embeds.add(builder.build());
        return embeds;
    }

    private List<FancyEmbedField> getFancyEmbedFields(SupportedLanguage language) {
        List<FancyEmbedField> fields = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (String id : getAbilities()) {
            AbilityModel model = Mapper.getAbility(id);
            sb.append(Mapper.getLocalizedText().field(ModelType.ABILITY, id, "name", model.getName(), language))
                    .append(":");
            if (model.getPermanentEffect().isPresent()) {
                String effect = model.getPermanentEffect().get().replace("\n", "");
                sb.append("\n> - ").append(effect);
            }
            if (model.getWindow().isPresent() && model.getWindowEffect().isPresent()) {
                String effect = model.getWindowEffect().get().replace("\n", "");
                sb.append("\n> ").append(model.getWindow().get()).append(":");
                sb.append("\n> - ").append(effect);
            }
            sb.append('\n');
        }
        if (!sb.isEmpty()) {
            fields.add(new FancyEmbedField(
                    Texts.getBean().render(Msg.of("common.embed.abilities"), language, null), sb.toString(), false));
        }

        // Faction Tech
        sb = new StringBuilder();
        for (String id : getFactionTech()) {
            TechnologyModel model = Mapper.getTech(id);
            sb.append(model.getCondensedReqsEmojis(false))
                    .append(' ')
                    .append(Mapper.getLocalizedText()
                            .field(ModelType.TECHNOLOGY, id, "name", model.getName(), language));
            sb.append("\n> ").append(model.getText()).append('\n');
        }
        if (!sb.isEmpty()) {
            fields.add(new FancyEmbedField(
                    Texts.getBean().render(Msg.of("common.embed.tech"), language, null), sb.toString(), false));
        }

        // Special Units
        sb = new StringBuilder();
        for (String id : getUnits()) {
            UnitModel model = Mapper.getUnit(id);
            if (model.getFaction().isEmpty()) continue;
            sb.append(model.getUnitEmoji())
                    .append(' ')
                    .append(Mapper.getLocalizedText().field(ModelType.UNIT, id, "name", model.getName(), language));
            if (model.getAbility().isPresent())
                sb.append("\n> ").append(model.getAbility().get());
            sb.append('\n');
        }
        if (!sb.isEmpty()) {
            fields.add(new FancyEmbedField(
                    Texts.getBean().render(Msg.of("common.embed.units"), language, null), sb.toString(), false));
        }

        // Promissory Notes
        for (String id : getPromissoryNotes()) {
            PromissoryNoteModel model = Mapper.getPromissoryNote(id);
            if (model == null) continue;
            fields.add(new FancyEmbedField(
                    Texts.getBean()
                            .render(
                                    Msg.of("common.embed.note")
                                            .with(
                                                    "name",
                                                    Mapper.getLocalizedText()
                                                            .field(
                                                                    ModelType.PROMISSORY_NOTE,
                                                                    id,
                                                                    "name",
                                                                    model.getName(),
                                                                    language)),
                                    language,
                                    null),
                    "> " + model.getText().replace("\n", "\n> "),
                    false));
        }

        // Leaders
        for (String id : getLeaders()) {
            LeaderModel model = Mapper.getLeader(id);
            if (model == null) continue;
            sb = new StringBuilder();
            if (!StringUtils.isBlank(model.getAbilityWindow())) {
                sb.append("> **").append(model.getAbilityWindow()).append("**\n");
            }
            if (!StringUtils.isBlank(model.getAbilityText())) {
                sb.append("> ")
                        .append(model.getAbilityText().replace("\n", "\n> "))
                        .append('\n');
            }
            if (sb.isEmpty()) {
                sb.append(Texts.getBean().render(Msg.of("common.embed.noAbility"), language, null));
            }
            fields.add(new FancyEmbedField(
                    Texts.getBean()
                            .render(
                                    Msg.of("common.embed.leader")
                                            .with("emoji", model.getLeaderEmoji())
                                            .with(
                                                    "name",
                                                    Mapper.getLocalizedText()
                                                            .field(
                                                                    ModelType.LEADER,
                                                                    id,
                                                                    "name",
                                                                    model.getName(),
                                                                    language))
                                            .with(
                                                    "faction",
                                                    Mapper.getLocalizedText()
                                                            .shortName(
                                                                    ModelType.FACTION, alias, getShortName(), language))
                                            .with("role", model.getType()),
                                    language,
                                    null),
                    sb.toString(),
                    false));
        }

        sb = new StringBuilder();
        TileModel homeSystemTile = TileHelper.getTileById(homeSystem);
        sb.append("**").append(homeSystem).append("**");
        if (homeSystemTile != null && !StringUtils.isBlank(homeSystemTile.getName())) {
            sb.append(" — ")
                    .append(Mapper.getLocalizedText()
                            .field(ModelType.SYSTEM, homeSystem, "name", homeSystemTile.getName(), language));
        }
        for (String planetId : getHomePlanets()) {
            PlanetModel planet = Mapper.getPlanet(planetId);
            if (planet == null) continue;
            sb.append("\n> **")
                    .append(Mapper.getLocalizedText()
                            .field(ModelType.PLANET, planetId, "name", planet.getName(), language))
                    .append("** (")
                    .append(planet.getResources())
                    .append("/")
                    .append(planet.getInfluence())
                    .append(")");
            if (!planet.getPlanetTypes().isEmpty()) {
                sb.append(" — ").append(planet.getPlanetTypes());
            }
        }
        fields.add(new FancyEmbedField(
                Texts.getBean().render(Msg.of("common.embed.home"), language, null), sb.toString(), false));

        sb = new StringBuilder();
        sb.append(Helper.getUnitListEmojis(startingFleet)).append('\n');
        if (!startingFleet.isEmpty()) {
            fields.add(new FancyEmbedField(
                    Texts.getBean().render(Msg.of("common.embed.fleet"), language, null), sb.toString(), false));
        }

        sb = new StringBuilder();
        if (getStartingTech() != null && !getStartingTech().isEmpty()) {
            for (String id : getStartingTech()) {
                TechnologyModel model = Mapper.getTech(id);
                sb.append(model.getCondensedReqsEmojis(false))
                        .append(' ')
                        .append(Mapper.getLocalizedText()
                                .field(ModelType.TECHNOLOGY, id, "name", model.getName(), language));
                // sb.append("\n> ").append(model.getText().replace("\n","\n> ")).append('\n');
            }
        } else {
            if (startingTechOptions != null && startingTechAmount != 0 && !startingTechOptions.isEmpty()) {
                sb.append(Texts.getBean()
                        .render(Msg.of("common.embed.pickTech").with("count", startingTechAmount), language, null));
                for (String id : startingTechOptions) {
                    TechnologyModel model = Mapper.getTech(id);
                    sb.append(model.getCondensedReqsEmojis(false))
                            .append(' ')
                            .append(Mapper.getLocalizedText()
                                    .field(ModelType.TECHNOLOGY, id, "name", model.getName(), language));
                    // sb.append("\n> ").append(model.getText().replace("\n","\n> ")).append('\n');
                }
            }
        }
        if (factionName.toLowerCase().contains("keleres")) {
            sb = new StringBuilder();
            sb.append(Texts.getBean().render(Msg.of("common.embed.keleres"), language, null));
        }
        if (!sb.isEmpty()) {
            fields.add(new FancyEmbedField(
                    Texts.getBean().render(Msg.of("common.embed.startTech"), language, null), sb.toString(), false));
        }

        return fields;
    }

    private EmbedBuilder newFancyEmbedBuilder(SupportedLanguage language, boolean continued) {
        String display = Mapper.getLocalizedText().field(ModelType.FACTION, alias, "name", factionName, language);
        String title = getFactionEmoji() + " " + display + source.emoji();
        String suffix = continued ? " " + Texts.getBean().render(Msg.of("common.embed.continued"), language, null) : "";
        return new EmbedBuilder()
                .setTitle(StringUtils.abbreviate(title, MessageEmbed.TITLE_MAX_LENGTH - suffix.length()) + suffix)
                .setDescription("\n" + MiscEmojis.comm(commodities));
    }

    private static List<String> splitFancyEmbedFieldValue(String value) {
        List<String> values = new ArrayList<>();
        while (value.length() > 1024) {
            int splitIndex = value.lastIndexOf('\n', 1024);
            if (splitIndex <= 0) {
                splitIndex = 1024;
            }
            values.add(value.substring(0, splitIndex));
            value = value.substring(splitIndex).stripLeading();
        }
        values.add(value);
        return values;
    }

    private static String getContinuedFancyEmbedFieldName(SupportedLanguage language, String name, int index) {
        String suffix = " "
                + Texts.getBean().render(Msg.of("common.embed.continuedPart").with("part", index + 1), language, null);
        return StringUtils.abbreviate(name, 256 - suffix.length()) + suffix;
    }

    private record FancyEmbedField(String name, String value, boolean inline) {}

    @Override
    public boolean search(String searchString) {
        searchString = searchString.toLowerCase();
        return factionName.contains(searchString)
                || alias.contains(searchString)
                || getShortTag().contains(searchString)
                || source.toString().contains(searchString)
                || alias.equals(AliasHandler.resolveFaction(searchString));
    }

    @Override
    public String getAutoCompleteName() {
        return factionName + " [" + source + "]";
    }

    public String getFactionNameWithSourceEmoji() {
        return factionName + source.emoji();
    }

    public String getFactionTitle() {
        return getFactionEmoji() + " __**" + factionName + "**__" + source.emoji();
    }
}
