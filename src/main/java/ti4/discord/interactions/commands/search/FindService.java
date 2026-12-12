package ti4.discord.interactions.commands.search;

import static ti4.i18n.SearchText.normalize;
import static ti4.i18n.SearchText.words;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.commands.search.FindRegistry.FindItem;
import ti4.discord.interactions.commands.search.FindRegistry.FindSpec;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.SearchText;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;

@UtilityClass
public class FindService {

    private static final String ALL = "all";
    private static final Set<ComponentSource> DEFAULT_SOURCES =
            Set.of(ComponentSource.base, ComponentSource.pok, ComponentSource.thunders_edge);

    public static void execute(SlashCommandInteractionEvent event) {
        String typeKey = event.getOption(Constants.SEARCH_TYPE, null, OptionMapping::getAsString);
        if (StringUtils.isBlank(typeKey)) {
            SearchHelper.sendSearchEmbedsToEventChannel(event, List.of());
            return;
        }

        SupportedLanguage language = Lang.of(event, null);
        String query = event.getOption(Constants.SEARCH, "", OptionMapping::getAsString);
        boolean allTypes = isAllType(typeKey);
        boolean allQuery = isAllKeyword(query);
        if (allTypes && allQuery) {
            SearchHelper.sendSearchMessageToEventChannel(
                    event, Texts.getBean().format("data_vocab.find.tooManyResults", null, language));
            return;
        }

        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));

        List<FindItem> items = filteredItems(typeKey, query, source, language);
        if (!allQuery && !allTypes) {
            FindItem exactMatch = findExactMatch(items, query);
            if (exactMatch == null) {
                exactMatch = findExactMatch(getItems(typeKey, source), query);
            }
            if (exactMatch != null) {
                SearchHelper.sendSearchEmbedsToEventChannel(
                        event, List.of(exactMatch.exactEmbed().apply(language)));
                return;
            }
        }

        List<MessageEmbed> embeds = items.stream()
                .limit(10)
                .map(item -> item.listEmbed().apply(language))
                .toList();
        SearchHelper.sendSearchEmbedsToEventChannel(event, embeds);
    }

    public static List<Command.Choice> autoCompleteType(CommandAutoCompleteInteractionEvent event) {
        return typeChoices(event.getFocusedOption().getValue(), Lang.of(event, null));
    }

    static List<Command.Choice> typeChoices(String query, SupportedLanguage language) {
        String entered = normalize(query);
        Stream<Command.Choice> allChoice =
                Stream.of(typeChoice(ALL, "ALL", query, entered, language)).filter(Objects::nonNull);
        Stream<Command.Choice> typeChoices = FindRegistry.getTypes().stream()
                .map(type -> typeChoice(type.key(), type.displayName(), query, entered, language))
                .filter(Objects::nonNull);
        return Stream.concat(allChoice, typeChoices).limit(25).toList();
    }

    private static Command.Choice typeChoice(
            String key, String english, String query, String entered, SupportedLanguage language) {
        String label = localizedLabel("type", key, english, language);
        String forMatching =
                SearchText.hasCyrillic(query) ? localizedLabel("type", key, english, SupportedLanguage.RU) : label;
        if (!contains(key, entered) && !contains(english, entered) && !contains(forMatching, entered)) return null;
        return new Command.Choice(label, key);
    }

    public static List<Command.Choice> autoCompleteSource(CommandAutoCompleteInteractionEvent event) {
        String typeKey = event.getOption(Constants.SEARCH_TYPE, null, OptionMapping::getAsString);
        return sourceChoices(typeKey, event.getFocusedOption().getValue(), Lang.of(event, null));
    }

    static List<Command.Choice> sourceChoices(String typeKey, String query, SupportedLanguage language) {
        String entered = normalize(query);
        SupportedLanguage matchLanguage = SearchText.hasCyrillic(query) ? SupportedLanguage.RU : language;
        return availableSources(typeKey).stream()
                .filter(source -> contains(source.toString(), entered)
                        || contains(source.prettyName(), entered)
                        || contains(
                                localizedLabel("source", source.toString(), source.prettyName(), matchLanguage),
                                entered))
                .limit(25)
                .map(source -> new Command.Choice(
                        StringUtils.abbreviate(
                                localizedLabel("source", source.toString(), source.prettyName(), language), 100),
                        source.toString()))
                .toList();
    }

    private static String localizedLabel(String group, String key, String english, SupportedLanguage language) {
        if (language.isEnglish()) return english;
        String pattern = "data_vocab.find." + group + "." + key;
        Texts texts = Texts.getBean();
        return texts.hasKey(pattern) ? texts.format(pattern, null, language) : english;
    }

    public static List<Command.Choice> autoCompleteQuery(CommandAutoCompleteInteractionEvent event) {
        String typeKey = event.getOption(Constants.SEARCH_TYPE, null, OptionMapping::getAsString);
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));
        return queryChoices(typeKey, event.getFocusedOption().getValue(), source, Lang.of(event, null));
    }

    static List<Command.Choice> queryChoices(
            String typeKey, String query, ComponentSource source, SupportedLanguage language) {
        FindSpec type = getType(typeKey);
        boolean twilightsFall = type != null
                && (Constants.SEARCH_GENOMES.equals(type.key()) || Constants.SEARCH_PARADIGMS.equals(type.key()));
        return filteredItems(typeKey, StringUtils.isBlank(query) ? ALL : query, source, language).stream()
                .filter(item ->
                        StringUtils.isNotBlank(item.alias()) && item.alias().length() <= 100)
                .limit(25)
                .map(item -> new Command.Choice(
                        StringUtils.abbreviate(choiceName(item, language, twilightsFall), 100), item.alias()))
                .toList();
    }

    private static String choiceName(FindItem item, SupportedLanguage language, boolean twilightsFall) {
        LeaderModel leader = twilightsFall ? Mapper.getLeader(item.alias()) : null;
        String name = leader != null && leader.getTFName().isPresent()
                ? item.translatedField("tfName", language)
                : item.translatedField("name", language);
        if (name == null && leader != null) name = leader.getTFNameIfAble();
        return name == null
                ? StringUtils.defaultIfBlank(item.autoCompleteName(), item.alias())
                : name + " [" + item.source() + "]";
    }

    private static List<ComponentSource> availableSources(String typeKey) {
        return getAllItems(typeKey).stream()
                .map(FindItem::source)
                .distinct()
                .filter(source -> !source.isHiddenFromSearch())
                .sorted(sourceComparator())
                .toList();
    }

    private static Comparator<ComponentSource> sourceComparator() {
        return Comparator.comparingInt((ComponentSource source) -> DEFAULT_SOURCES.contains(source) ? 0 : 1)
                .thenComparing(ComponentSource::prettyName);
    }

    static List<FindItem> filteredItems(
            String typeKey, String query, ComponentSource selectedSource, SupportedLanguage language) {
        List<FindItem> items = getItems(typeKey, selectedSource);
        if (isAllKeyword(query)) {
            return items.stream()
                    .sorted(Comparator.comparing(FindItem::autoCompleteName))
                    .toList();
        }

        String normalizedQuery = normalize(query);
        SupportedLanguage matchLanguage = SearchText.hasCyrillic(query) ? SupportedLanguage.RU : language;
        return items.stream()
                .map(item -> new RankedItem(item, score(item, normalizedQuery, matchLanguage)))
                .filter(item -> item.score() > 0)
                .sorted(Comparator.comparingInt(RankedItem::score)
                        .reversed()
                        .thenComparing(item -> item.item().autoCompleteName()))
                .map(RankedItem::item)
                .toList();
    }

    private static List<FindItem> getItems(String typeKey, ComponentSource selectedSource) {
        return getAllItems(typeKey).stream()
                .filter(item -> matchesSource(item, selectedSource))
                .toList();
    }

    private static List<FindItem> getAllItems(String typeKey) {
        FindSpec type = getType(typeKey);
        if (!isAllType(typeKey) && type == null) return List.of();

        Stream<FindItem> items = isAllType(typeKey)
                ? FindRegistry.getTypes().stream().flatMap(spec -> spec.items().get().stream())
                : type.items().get().stream();
        return items.toList();
    }

    private static FindSpec getType(String typeKey) {
        if (StringUtils.isBlank(typeKey) || isAllType(typeKey)) return null;
        FindSpec type = FindRegistry.getType(typeKey);
        if (type != null || !SearchText.hasCyrillic(typeKey)) return type;
        String entered = normalize(typeKey);
        return FindRegistry.getTypes().stream()
                .filter(candidate -> entered.equals(normalize(
                        localizedLabel("type", candidate.key(), candidate.displayName(), SupportedLanguage.RU))))
                .findFirst()
                .orElse(null);
    }

    private static boolean isAllType(String value) {
        return isAllKeyword(value) || "все".equals(normalize(value));
    }

    private static FindItem findExactMatch(List<FindItem> items, String query) {
        String normalizedQuery = normalize(query);
        return items.stream()
                .filter(item -> normalize(item.alias()).equals(normalizedQuery))
                .findFirst()
                .orElse(null);
    }

    private static boolean matchesSource(FindItem item, ComponentSource selectedSource) {
        if (selectedSource != null) return item.source() == selectedSource;
        return DEFAULT_SOURCES.contains(item.source());
    }

    private static boolean isAllKeyword(String value) {
        return ALL.equals(normalize(value));
    }

    private static int score(FindItem item, String query, SupportedLanguage language) {
        if (StringUtils.isBlank(query)) return 0;

        int score = 0;
        score = Math.max(score, scoreText(query, item.alias(), 1000, 850));
        score = Math.max(score, scoreText(query, item.autoCompleteName(), 950, 800));
        score = Math.max(score, scoreText(query, item.nameRepresentation(), 900, 750));
        score = Math.max(score, scoreText(query, item.translatedField("name", language), 960, 820));
        score = Math.max(score, scoreText(query, item.translatedField("shortName", language), 955, 815));
        if (item.modelType() == ModelType.PLANET) {
            score = Math.max(score, scoreText(query, item.translatedField("artworkName", language), 940, 790));
        }
        if (item.modelType() == ModelType.LEADER) {
            score = Math.max(score, scoreText(query, item.translatedField("tfName", language), 960, 820));
            score = Math.max(score, scoreText(query, item.translatedField("tfShortName", language), 955, 815));
        }
        if (item.hasTextSearch()) {
            score = Math.max(score, scoreText(query, item.textSearchBlob(), 650, 500));
        }
        if (item.matches(query)) score += 100;
        return score;
    }

    private static int scoreText(String query, String text, int exactScore, int containsScore) {
        String normalizedText = normalize(text);
        if (normalizedText.equals(query)) return exactScore;
        if (normalizedText.startsWith(query)) return containsScore + 50 - normalizedText.length();
        if (normalizedText.contains(query)) return containsScore - normalizedText.indexOf(query);
        return scoreWords(query, text, containsScore - 100);
    }

    private static int scoreWords(String query, String text, int allWordsScore) {
        List<String> queryWords = words(query);
        List<String> textWords = words(text);
        if (queryWords.isEmpty() || textWords.isEmpty()) return 0;

        long matchedWords = queryWords.stream()
                .filter(queryWord -> textWords.stream().anyMatch(textWord -> textWord.contains(queryWord)))
                .count();
        if (matchedWords != queryWords.size()) return 0;

        return allWordsScore - textWords.size();
    }

    private static boolean contains(String value, String search) {
        return normalize(value).contains(search);
    }

    private record RankedItem(FindItem item, int score) {}
}
