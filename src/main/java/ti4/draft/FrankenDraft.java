package ti4.draft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import ti4.draft.items.AbilityDraftItem;
import ti4.draft.items.AgentDraftItem;
import ti4.draft.items.BlueTileDraftItem;
import ti4.draft.items.BreakthroughDraftItem;
import ti4.draft.items.CommanderDraftItem;
import ti4.draft.items.CommoditiesDraftItem;
import ti4.draft.items.FlagshipDraftItem;
import ti4.draft.items.HeroDraftItem;
import ti4.draft.items.HomeSystemDraftItem;
import ti4.draft.items.MahactKingDraftItem;
import ti4.draft.items.MechDraftItem;
import ti4.draft.items.MonumentDraftItem;
import ti4.draft.items.PNDraftItem;
import ti4.draft.items.RedTileDraftItem;
import ti4.draft.items.SpeakerOrderDraftItem;
import ti4.draft.items.StartingFleetDraftItem;
import ti4.draft.items.StartingTechDraftItem;
import ti4.draft.items.TechDraftItem;
import ti4.draft.items.UnitDraftItem;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.helpers.EronousTiles;
import ti4.helpers.PatternHelper;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.milty.EchoesOfYggdrasilService;
import ti4.service.milty.MiltyDraftHelper;
import ti4.service.milty.MiltyDraftManager;

public class FrankenDraft extends BagDraft {
    public static final String ENABLED_FACTION_SOURCES_KEY = "frankenEnabledFactionSources";

    public FrankenDraft(Game owner) {
        super(owner);
    }

    /**
     * FoW games don't pre-draft map tiles, and table/speaker order is handled separately by the FoW setup
     * wizard - blue tile, red tile, and draft order limits are always 0 in Fog of War, for every Franken
     * draft variant.
     */
    protected boolean isFowExcludedCategory(DraftCategory category) {
        return getOwner().isFowMode()
                && (category == DraftCategory.BLUETILE
                        || category == DraftCategory.REDTILE
                        || category == DraftCategory.DRAFTORDER);
    }

    @Override
    public int getItemLimitForCategory(DraftCategory category) {
        if (isFowExcludedCategory(category)) return 0;
        return switch (category) {
            case ABILITY, BLUETILE -> 3;
            case TECH, REDTILE, STARTINGFLEET -> 2;
            case STARTINGTECH, HOMESYSTEM, PN -> 2;
            case COMMODITIES, FLAGSHIP, MECH -> 2;
            case HERO, COMMANDER, AGENT, BREAKTHROUGH, MONUMENT -> 2;
            case DRAFTORDER -> 1;
            case FACTION, UNIT, PLOT, MAHACTKING -> 0;
        };
    }

    @Override
    public int getKeptItemLimitForCategory(DraftCategory category) {
        if (isFowExcludedCategory(category)) return 0;
        return switch (category) {
            case ABILITY, BLUETILE -> 3;
            case TECH, REDTILE -> 2;
            case STARTINGTECH, HOMESYSTEM, PN -> 1;
            case COMMODITIES, FLAGSHIP, MECH -> 1;
            case HERO, COMMANDER, AGENT, BREAKTHROUGH -> 1;
            case MONUMENT -> getConfiguredMonumentLimit();
            case DRAFTORDER, STARTINGFLEET -> 1;
            case FACTION, UNIT, PLOT, MAHACTKING -> 0;
        };
    }

    protected int getConfiguredMonumentLimit() {
        String configuredLimit = getOwner().getStoredValue("frankenLimit" + DraftCategory.MONUMENT);
        return configuredLimit.isEmpty() ? 2 : Integer.parseInt(configuredLimit);
    }

    public static int getItemLimitForCategory(DraftCategory category, Game game) {
        if (game == null || (category == DraftCategory.MONUMENT && !game.isMonumentsMode())) {
            return 0;
        }
        BagDraft activeDraft = game.getActiveBagDraft();
        int baseLimit = activeDraft == null ? 0 : activeDraft.getItemLimitForCategory(category);
        if (baseLimit > 0 && !game.getStoredValue("frankenLimit" + category).isEmpty()) {
            return Integer.parseInt(game.getStoredValue("frankenLimit" + category));
        }
        return baseLimit;
    }

    @Override
    public String getSaveString() {
        return "franken";
    }

    private static final String[] excludedFactions = {
        "lazax", "admins", "franken", "keleresm", "keleresx", "miltymod", "qulane", "neutral", "obsidian"
    };

    public static List<FactionModel> getDraftableFactionsForGame(Game game) {
        List<FactionModel> factionSet = getAllFrankenLegalFactions(game);
        String[] results = PatternHelper.FIN_SEPERATOR_PATTERN.split(game.getStoredValue("bannedFactions"));
        Set<ComponentSource> enabledFactionSources = getEnabledFactionSources(game);
        if (!game.isDiscordantStarsMode()) {
            factionSet.removeIf(factionModel -> factionModel.getSource().isDs()
                    && !factionModel.getSource().isTe()
                    && !enabledFactionSources.contains(factionModel.getSource()));
        }
        if (!game.isBlueReverieMode()) {
            factionSet.removeIf(factionModel -> factionModel.getSource().isBr()
                    && !factionModel.getSource().isTe()
                    && !enabledFactionSources.contains(factionModel.getSource()));
        }
        factionSet.removeIf(factionModel -> contains(results, factionModel.getAlias()));

        return factionSet;
    }

    private static boolean contains(String[] array, String target) {
        for (String str : array) {
            if (str.equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    public static List<FactionModel> getAllFrankenLegalFactions(@Nullable Game game) {
        List<FactionModel> factionSet = Mapper.getFactionsValues();
        List<String> excludedFactions = Arrays.asList(FrankenDraft.excludedFactions);
        Set<ComponentSource> enabledFactionSources = getEnabledFactionSources(game);

        factionSet.removeIf((FactionModel model) -> {
            if (excludedFactions.contains(model.getAlias())) {
                return true;
            }
            if (enabledFactionSources.contains(model.getSource())) {
                return false;
            }
            if ((game == null || game.isThundersEdge()) && model.getSource().isTe()) {
                return false;
            }
            if ((game == null || game.isDiscordantStarsMode())
                    && model.getSource().isDs()) {
                return false;
            }
            if ((game == null || game.isBlueReverieMode()) && model.getSource().isBr()) {
                return false;
            }
            if ((game == null || game.initializeFrankenSettings().isLostLegaciesEnabled())
                    && model.getSource() == ComponentSource.theodisi) {
                return false;
            }
            if ((game == null || game.initializeFrankenSettings().isWftvEnabled())
                    && model.getSource() == ComponentSource.wftv) {
                return false;
            }
            return !model.getSource().isPok();
        });
        return factionSet;
    }

    public static boolean enableFactionSource(Game game, ComponentSource source) {
        Set<ComponentSource> sources = getEnabledFactionSources(game);
        if (!sources.add(source)) {
            return false;
        }
        game.setStoredValue(ENABLED_FACTION_SOURCES_KEY, encodeFactionSources(sources));
        return true;
    }

    public static Set<ComponentSource> getEnabledFactionSources(@Nullable Game game) {
        return getFactionSources(game, ENABLED_FACTION_SOURCES_KEY);
    }

    public static boolean disableFactionSource(Game game, ComponentSource source) {
        Set<ComponentSource> sources = getEnabledFactionSources(game);
        if (!sources.remove(source)) {
            return false;
        }
        if (sources.isEmpty()) {
            game.removeStoredValue(ENABLED_FACTION_SOURCES_KEY);
        } else {
            game.setStoredValue(ENABLED_FACTION_SOURCES_KEY, encodeFactionSources(sources));
        }
        return true;
    }

    private static Set<ComponentSource> getFactionSources(@Nullable Game game, String key) {
        Set<ComponentSource> sources = new java.util.LinkedHashSet<>();
        if (game == null) {
            return sources;
        }
        for (String sourceId : PatternHelper.FIN_SEPERATOR_PATTERN.split(game.getStoredValue(key))) {
            ComponentSource source = ComponentSource.fromString(sourceId);
            if (source != null) {
                sources.add(source);
            }
        }
        return sources;
    }

    private static String encodeFactionSources(Set<ComponentSource> sources) {
        return sources.stream()
                .map(ComponentSource::toString)
                .collect(java.util.stream.Collectors.joining(Constants.FIN_SEPARATOR));
    }

    @Override
    public List<DraftBag> generateBags(Game game) {
        Map<DraftCategory, List<DraftItem>> allDraftableItems = getDraftableItems(game);

        List<DraftBag> bags = new ArrayList<>();

        Map<DraftCategory, Integer> missingItems = new HashMap<>();
        for (int i = 0; i < game.getRealPlayers().size(); i++) {
            DraftBag bag = new DraftBag();

            for (Map.Entry<DraftCategory, List<DraftItem>> draftableCollection : allDraftableItems.entrySet()) {
                DraftCategory category = draftableCollection.getKey();
                int categoryLimit = getItemLimitForCategory(category, game);
                for (int j = 0; j < categoryLimit; j++) {
                    if (!draftableCollection.getValue().isEmpty()) {
                        bag.Contents.add(draftableCollection.getValue().removeFirst());
                    } else {
                        missingItems.compute(category, (c, x) -> x == null ? 1 : x + 1);
                    }
                }
            }

            if (!missingItems.isEmpty()) {
                StringBuilder issue = new StringBuilder(
                        game.getPing() + " an issue was encountered while building the franken draft.");
                issue.append("\nOne or more bags are missing components.");
                for (var e : missingItems.entrySet()) {
                    issue.append("\n> ")
                            .append(e.getKey().toString())
                            .append(" is missing ")
                            .append(e.getValue())
                            .append(" components.");
                }
                MessageHelper.sendMessageToChannel(game.getActionsChannel(), issue.toString());
                return null;
            }
            bags.add(bag);
        }

        return bags;
    }

    public static Map<DraftCategory, List<DraftItem>> getDraftableItems(Game game) {
        Map<DraftCategory, List<DraftItem>> allDraftableItems = new HashMap<>();
        List<FactionModel> allDraftableFactions = getDraftableFactionsForGame(game);

        var abilities = AbilityDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.ABILITY, abilities);

        var techs = TechDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.TECH, techs);

        var bts = BreakthroughDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.BREAKTHROUGH, bts);

        var agents = AgentDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.AGENT, agents);

        var commanders = CommanderDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.COMMANDER, commanders);

        var heroes = HeroDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.HERO, heroes);

        var comms = CommoditiesDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.COMMODITIES, comms);

        var flags = FlagshipDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.FLAGSHIP, flags);

        var mechs = MechDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.MECH, mechs);

        var homes = HomeSystemDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.HOMESYSTEM, homes);

        var pns = PNDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.PN, pns);

        var fleet = StartingFleetDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.STARTINGFLEET, fleet);

        var stTechs = StartingTechDraftItem.buildAllDraftableItems(allDraftableFactions, game);
        allDraftableItems.put(DraftCategory.STARTINGTECH, stTechs);

        var units = UnitDraftItem.buildAllDraftableItems(game);
        allDraftableItems.put(DraftCategory.UNIT, units);

        if (game.isMonumentsMode()) {
            allDraftableItems.put(DraftCategory.MONUMENT, MonumentDraftItem.buildAllDraftableItems(game));
        }

        var kings = MahactKingDraftItem.buildAllDraftableItems(game);
        allDraftableItems.put(DraftCategory.MAHACTKING, kings);

        var positions = SpeakerOrderDraftItem.buildAllDraftableItems(game);
        allDraftableItems.put(DraftCategory.DRAFTORDER, positions);

        MiltyDraftManager draftManager = game.getMiltyDraftManager();
        draftManager.clear();
        initFrankenDraftTiles(draftManager, game);
        allDraftableItems.put(DraftCategory.REDTILE, RedTileDraftItem.buildAllDraftableItems(draftManager, game));
        allDraftableItems.put(DraftCategory.BLUETILE, BlueTileDraftItem.buildAllDraftableItems(draftManager, game));

        return allDraftableItems;
    }

    protected static void initFrankenDraftTiles(MiltyDraftManager draftManager, Game game) {
        List<ComponentSource> sources = new ArrayList<>(List.of(
                ComponentSource.base,
                ComponentSource.codex1,
                ComponentSource.codex2,
                ComponentSource.codex3,
                ComponentSource.codex4,
                ComponentSource.pok));
        if (game.isDiscordantStarsMode()) {
            sources.add(ComponentSource.ds);
        }
        if (game.isUnchartedSpaceStuff()) {
            sources.add(ComponentSource.uncharted_space);
        }
        if (game.isLostLegaciesTiles()) {
            sources.add(ComponentSource.theodisi);
        }
        if (EronousTiles.OFFERED && Boolean.parseBoolean(game.getStoredValue(Constants.INCLUDE_ERONOUS_TILES))) {
            sources.add(ComponentSource.eronous);
        }
        if ((!game.isBaseGameMode() && game.getStoredValue("useOldPok").isEmpty()) || game.isTwilightsFallMode()) {
            sources.add(ComponentSource.thunders_edge);
        }
        MiltyDraftHelper.initDraftTiles(draftManager, sources);
        EchoesOfYggdrasilService.addTiles(game, draftManager);
    }

    @Override
    public int getBagSize() {
        return 33;
    }
}
