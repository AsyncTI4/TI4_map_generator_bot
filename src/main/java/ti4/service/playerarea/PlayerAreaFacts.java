package ti4.service.playerarea;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisBreakthroughHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.HydromorphicHelper;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.AbilityModel;
import ti4.model.BreakthroughModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.PromissoryNoteModel;
import ti4.model.RelicModel;
import ti4.model.TechnologyModel;
import ti4.service.map.PlayerAreaSupplies;
import ti4.service.map.ReinforcementStock;

public record PlayerAreaFacts(
        Header header,
        Map<Category, List<Item>> items,
        Map<String, PlanetDetails> planetDetails,
        boolean hidesSecrets) {

    public enum Category {
        TECH(Msg.of("fow.area.tech.button")),
        PLANETS(Msg.of("common.planets.button")),
        LEADERS(Msg.of("fow.area.leaders.button")),
        CARDS(Msg.of("fow.area.cards.button")),
        SECRETS(Msg.of("fow.area.secrets.button")),
        UNITS(Msg.of("common.units.button")),
        ABILITIES(Msg.of("fow.area.abilities.button")),
        EXTRAS(Msg.of("fow.area.extras.button"));

        private final Msg label;

        Category(Msg label) {
            this.label = label;
        }

        public String label() {
            return label(SupportedLanguage.EN);
        }

        public String label(SupportedLanguage lang) {
            return label.build(lang);
        }
    }

    public enum Kind {
        TECH,
        FACTION_TECH_NOT_RESEARCHED,
        BREAKTHROUGH,
        SECRET,
        PLANET,
        LEADER,
        BORROWED_COMMANDER,
        RELIC,
        PROMISSORY,
        OWN_PROMISSORY,
        UNIT,
        ABILITY
    }

    public enum State {
        READY,
        ACTIVE,
        EXHAUSTED,
        LOCKED,
        PURGED
    }

    public record Item(Kind kind, String id, String name, State state, int amount, int resources, int influence) {

        static Item of(Kind kind, String id, String name, State state) {
            return new Item(kind, id, name, state, 0, 0, 0);
        }

        public boolean isSpent() {
            return state == State.EXHAUSTED || state == State.LOCKED || state == State.PURGED;
        }
    }

    public record FleetStats(float resources, int hitPoints, float expectedHits) {}

    public record Header(
            int victoryPoints,
            int victoryGoal,
            List<Integer> strategyCards,
            boolean passed,
            boolean speaker,
            boolean active,
            List<Integer> needsToFollow,
            int tactics,
            int fleet,
            int strategy,
            int extraFleetSupply,
            int tokensInReinforcements,
            int tradeGoods,
            int commodities,
            int commodityLimit,
            List<String> fragments,
            int secrets,
            int actionCards,
            int promissories,
            int hydromorphicCards,
            FleetStats space,
            FleetStats ground) {

        public static final int NOT_SHOWN = -1;
    }

    public static final Predicate<Player> NOTHING_HIDDEN = owner -> false;
    private static final String TYRIS_BREAKTHROUGH = "tyrisbt";
    private static final String SINGULARITY_PREFIX = "tf-singularity";
    private static final List<String> DEEPSPACE_LANES = List.of("dslaner", "tf-dslaner");
    private static final String HIDDEN_NOTE_ID = "hiddennote";
    private static final String HIDDEN_COMMANDER_ID = "hiddencommander";
    private static final Comparator<Item> BY_NAME = Comparator.comparing(Item::name, String.CASE_INSENSITIVE_ORDER);
    private static final Comparator<Item> READY_FIRST =
            Comparator.comparing(Item::isSpent).thenComparing(BY_NAME);

    public List<Item> in(Category category) {
        return items.getOrDefault(category, List.of());
    }

    public PlanetDetails planet(String planetId) {
        return planetDetails.getOrDefault(planetId, PlanetDetails.NONE);
    }

    public static List<Player> seatsVisibleTo(Game game, @Nullable Player viewer, boolean seesAll) {
        if (!seesAll && (viewer == null || !viewer.isRealPlayer())) {
            return List.of();
        }
        List<Player> seats = new ArrayList<>(game.getRealPlayers().stream()
                .filter(seat -> seesAll || FoWHelper.canSeeStatsOfPlayerInCurrentFog(game, seat, viewer))
                .sorted(Comparator.comparing(Player::getColor))
                .toList());
        if (viewer != null && seats.remove(viewer)) {
            seats.addFirst(viewer);
        }
        return seats;
    }

    public static Predicate<Player> hiddenOwnersFor(
            Game game, Player areaOwner, @Nullable Player viewer, boolean seesAll) {
        if (!game.isFowMode() || seesAll || areaOwner == viewer) {
            return NOTHING_HIDDEN;
        }
        return owner -> viewer == null || !FoWHelper.canSeeStatsOfPlayerInCurrentFog(game, owner, viewer);
    }

    public static PlayerAreaFacts of(Game game, Player player, Predicate<Player> hiddenOwners) {
        Map<Category, List<Item>> items = new EnumMap<>(Category.class);
        List<Item> techs = new ArrayList<>(techs(game, player));
        techs.addAll(breakthroughs(game, player));
        techs.addAll(factionTechsNotResearched(player));
        items.put(Category.TECH, techs);
        items.put(Category.PLANETS, planets(game, player));
        List<Item> leaders = new ArrayList<>(leaders(game, player));
        leaders.addAll(borrowedCommanders(game, player, hiddenOwners));
        items.put(Category.LEADERS, leaders);
        items.put(Category.CARDS, cards(game, player, hiddenOwners));
        items.put(Category.SECRETS, secrets(game, player));
        items.put(Category.UNITS, units(game, player));
        items.put(Category.ABILITIES, abilities(player));
        Map<String, PlanetDetails> planetDetails = new LinkedHashMap<>();
        for (Item planet : items.get(Category.PLANETS)) {
            planetDetails.putIfAbsent(planet.id(), PlanetDetails.of(game, player, planet.id(), hiddenOwners));
        }
        return new PlayerAreaFacts(
                header(game, player), items, Map.copyOf(planetDetails), hiddenOwners != NOTHING_HIDDEN);
    }

    private static Header header(Game game, Player player) {
        List<Integer> strategyCards = new ArrayList<>(player.getSCs());
        strategyCards.sort(Comparator.naturalOrder());
        return new Header(
                player.getTotalVictoryPoints(),
                game.getVp(),
                strategyCards,
                player.isPassed(),
                player.isSpeaker(),
                isActive(game, player),
                List.copyOf(player.getUnfollowedSCs()),
                player.getTacticalCC(),
                player.getFleetCC(),
                player.getStrategicCC(),
                extraFleetSupply(player),
                player.getCommandTokenLimit() - Helper.getCCCount(game, player.getColor()),
                player.getTg(),
                player.getCommodities(),
                player.getCommoditiesTotal(),
                List.copyOf(player.getFragments()),
                player.getSo(),
                player.getAcCount(),
                game.isTwilightsFallMode() ? Header.NOT_SHOWN : player.getPnCount(),
                HydromorphicHelper.shouldShowInPlayerArea(player)
                        ? player.getHydromorphicCards().size()
                        : Header.NOT_SHOWN,
                fleet(player, "space"),
                fleet(player, "ground"));
    }

    private static boolean isActive(Game game, Player player) {
        return player.getUserID().equals(game.getActivePlayerID()) && "action".equals(game.getPhaseOfGame());
    }

    private static int extraFleetSupply(Player player) {
        int extra = 0;
        if (player.hasAbility("edict") || player.hasAbility("edict_y")) {
            extra += player.getMahactCC().size();
        }
        if (player.hasAbility("armada")) {
            extra += 2;
        }
        return extra;
    }

    private static List<Item> breakthroughs(Game game, Player player) {
        List<Item> breakthroughs = new ArrayList<>();
        for (String id : player.getBreakthroughIDs()) {
            BreakthroughModel model = player.getBreakthroughModel(id);
            boolean shown = model != null
                    && ((game.isThundersEdge() && !game.isTwilightsFallMode())
                            || player.hasUnlockedBreakthrough(model.getID()));
            if (shown) {
                breakthroughs.add(new Item(
                        Kind.BREAKTHROUGH,
                        id,
                        model.getName(),
                        breakthroughState(player, id),
                        Math.max(0, player.getBreakthroughTGs(id)),
                        0,
                        0));
            }
        }
        return breakthroughs;
    }

    private static State breakthroughState(Player player, String id) {
        if (!player.isBreakthroughUnlocked(id)) return State.LOCKED;
        if (player.isBreakthroughExhausted(id)) return State.EXHAUSTED;
        if (player.isBreakthroughActive(id)) return State.ACTIVE;
        return State.READY;
    }

    private static List<Item> secrets(Game game, Player player) {
        Map<String, String> names = Mapper.getSecretObjectivesJustNames();
        List<Item> secrets = new ArrayList<>();
        Map<String, Integer> scored = new LinkedHashMap<>(player.getSecretsScored());
        for (String madePublic : game.getSoToPoList()) {
            scored.remove(withoutExtraSuffix(madePublic));
        }
        scored.forEach((id, number) -> {
            if (names.containsKey(id) && number != null) {
                secrets.add(new Item(Kind.SECRET, id, names.get(id), State.READY, number, 0, 0));
            }
        });
        if (player.isSearchWarrant()) {
            player.getSecrets().forEach((id, number) -> {
                if (names.containsKey(id) && number != null) {
                    secrets.add(new Item(Kind.SECRET, id, names.get(id), State.EXHAUSTED, number, 0, 0));
                }
            });
        }
        return secrets;
    }

    private static String withoutExtraSuffix(String id) {
        return id.replace("extra1", "").replace("extra2", "");
    }

    private static List<Item> factionTechsNotResearched(Player player) {
        return player.getNotResearchedFactionTechs().stream()
                .map(Mapper::getTech)
                .filter(model -> model != null && !model.isUnitUpgrade())
                .map(model ->
                        Item.of(Kind.FACTION_TECH_NOT_RESEARCHED, model.getAlias(), model.getName(), State.LOCKED))
                .toList();
    }

    private static List<Item> techs(Game game, Player player) {
        List<String> owned = new ArrayList<>(player.getTechs());
        if (player.hasUnlockedBreakthrough(TYRIS_BREAKTHROUGH)) {
            TyrisBreakthroughHandler.getTyrisBTTechs(player, game).stream()
                    .filter(tech -> !owned.contains(tech))
                    .forEach(owned::add);
        }
        List<TechnologyModel> models = new ArrayList<>();
        for (String tech : owned) {
            TechnologyModel model = Mapper.getTech(tech);
            if (model != null) {
                models.add(model);
            }
        }
        models.sort(Comparator.comparing(
                        (TechnologyModel model) -> model.getFirstType().ordinal())
                .thenComparing(TechnologyModel::sortTechsByRequirements));
        List<Item> techs = new ArrayList<>(models.stream()
                .map(model -> new Item(
                        Kind.TECH,
                        model.getAlias(),
                        model.getName(),
                        techExhausted(player, model.getAlias()) ? State.EXHAUSTED : State.READY,
                        DEEPSPACE_LANES.contains(model.getAlias()) ? Math.max(0, player.getAtsCount()) : 0,
                        0,
                        0))
                .toList());
        player.getPurgedTechs().stream()
                .map(Mapper::getTech)
                .filter(model -> model != null && !owned.contains(model.getAlias()))
                .sorted(Comparator.comparing(TechnologyModel::getName))
                .forEach(model -> techs.add(Item.of(Kind.TECH, model.getAlias(), model.getName(), State.PURGED)));
        return techs;
    }

    private static boolean techExhausted(Player player, String tech) {
        List<String> exhausted = player.getExhaustedTechs();
        if (exhausted.contains(tech)) {
            return true;
        }
        List<String> singularities = player.getSingularityTechs();
        int index = singularities.indexOf(tech);
        if (index < 0) {
            return false;
        }
        String letters = singularityLetters(player, singularities.size());
        return exhausted.contains(SINGULARITY_PREFIX + Character.toLowerCase(letters.charAt(index)));
    }

    private static String singularityLetters(Player player, int count) {
        StringBuilder letters = new StringBuilder();
        for (char letter : new char[] {'x', 'y', 'z'}) {
            if (player.hasTech(SINGULARITY_PREFIX + letter)) {
                letters.append(letter);
            }
        }
        while (letters.length() < count) {
            letters.append('q');
        }
        return letters.toString();
    }

    private static List<Item> planets(Game game, Player player) {
        List<Item> planets = new ArrayList<>();
        for (String planetId : player.getPlanets()) {
            PlanetModel model = Mapper.getPlanet(planetId);
            Planet planet = game.getPlanetsInfo().get(planetId);
            String name = model == null ? planetId : model.getName();
            boolean spent = player.getExhaustedPlanets().contains(planetId) || heldByAnother(game, player, planetId);
            State state = spent ? State.EXHAUSTED : State.READY;
            int resources = planet != null ? planet.getResources() : model == null ? 0 : model.getResources();
            int influence = planet != null ? planet.getInfluence() : model == null ? 0 : model.getInfluence();
            planets.add(new Item(Kind.PLANET, planetId, name, state, 0, resources, influence));
        }
        for (String planetId : game.getPlanetsPlayerIsCoexistingOn(player)) {
            PlanetModel model = Mapper.getPlanet(planetId);
            Planet planet = game.getPlanetsInfo().get(planetId);
            if (model == null || planet == null || player.getPlanets().contains(planetId)) {
                continue;
            }
            planets.add(new Item(
                    Kind.PLANET,
                    planetId,
                    model.getName(),
                    State.EXHAUSTED,
                    0,
                    planet.getResources(),
                    planet.getInfluence()));
        }
        planets.sort(READY_FIRST);
        return planets;
    }

    private static boolean heldByAnother(Game game, Player player, String planetId) {
        return game.getRealPlayers().stream()
                .anyMatch(other -> other != player && other.getPlanets().contains(planetId));
    }

    private static List<Item> leaders(Game game, Player player) {
        return player.getLeaders().stream()
                .sorted(Comparator.comparingInt(PlayerAreaFacts::leaderRank)
                        .thenComparing(leader -> leader.getName(game), String.CASE_INSENSITIVE_ORDER))
                .map(leader -> new Item(
                        Kind.LEADER,
                        leader.getId(),
                        leader.getName(game),
                        leaderState(leader),
                        Math.max(0, leader.getTgCount()),
                        0,
                        0))
                .toList();
    }

    private static List<Item> borrowedCommanders(Game game, Player player, Predicate<Player> hiddenOwners) {
        Collection<Player> sources = game.isMinorFactionsMode() ? game.getRealPlayers() : game.getRealPlayersNDummies();
        List<Item> borrowed = new ArrayList<>();
        if (player.hasAbility("imperia") || player.hasAbility("imperia_y")) {
            for (Player other : sources) {
                if (other == player || !player.getMahactCC().contains(other.getColor())) {
                    continue;
                }
                Leader commander = other.unsafeGetLeader(Constants.COMMANDER);
                if (commander != null) {
                    borrowed.add(borrowedCommander(game, other, commander, "Imperia", hiddenOwners, borrowed.size()));
                }
            }
        }
        Player lichPoolOwner = game.getRevenantCommanderOwner(player);
        if (lichPoolOwner != null) {
            for (Player other : sources) {
                if (other.equals(lichPoolOwner) || lichPoolOwner.getDebtTokenCount(other.getColor(), "lich") < 1) {
                    continue;
                }
                Leader commander = game.getRevenantLichCommander(lichPoolOwner, other);
                if (commander != null) {
                    borrowed.add(borrowedCommander(game, other, commander, "Lich", hiddenOwners, borrowed.size()));
                }
            }
        }
        return borrowed;
    }

    private static Item borrowedCommander(
            Game game, Player owner, Leader commander, String source, Predicate<Player> hiddenOwners, int index) {
        State state = commander.isLocked() ? State.LOCKED : State.READY;
        if (hiddenOwners.test(owner)) {
            return Item.of(
                    Kind.BORROWED_COMMANDER,
                    HIDDEN_COMMANDER_ID + index,
                    Msg.of("fow.area.hiddenCommander").build(game),
                    state);
        }
        String name = Mapper.getLocalizedText()
                        .field(ModelType.LEADER, commander.getId(), "name", commander.getName(game), Lang.of(game))
                + " (" + source + ")";
        return Item.of(Kind.BORROWED_COMMANDER, commander.getId(), name, state);
    }

    private static int leaderRank(Leader leader) {
        String type = leader.getType() == null ? "" : leader.getType();
        return switch (type) {
            case Constants.AGENT -> 0;
            case Constants.ENVOY -> 1;
            case Constants.COMMANDER -> 2;
            case Constants.HERO -> 3;
            default -> 4;
        };
    }

    private static State leaderState(Leader leader) {
        if (leader.isLocked()) return State.LOCKED;
        if (leader.isExhausted()) return State.EXHAUSTED;
        if (leader.isActive()) return State.ACTIVE;
        return State.READY;
    }

    private static List<Item> cards(Game game, Player player, Predicate<Player> hiddenOwners) {
        List<Item> relics = new ArrayList<>();
        for (String relicId : player.getRelics()) {
            RelicModel model = Mapper.getRelic(relicId);
            String name = model == null ? relicId : model.getName();
            State state = player.getExhaustedRelics().contains(relicId) ? State.EXHAUSTED : State.READY;
            relics.add(Item.of(Kind.RELIC, relicId, name, state));
        }
        relics.sort(BY_NAME);
        List<Item> promissories = new ArrayList<>();
        int hiddenNotes = 0;
        for (String noteId : player.getPromissoryNotesInPlayArea()) {
            PromissoryNoteModel model = Mapper.getPromissoryNote(noteId);
            if (hidesFaction(game, noteId, model, hiddenOwners)) {
                promissories.add(Item.of(
                        Kind.PROMISSORY,
                        HIDDEN_NOTE_ID + hiddenNotes++,
                        Msg.of("fow.area.hiddenNote").build(game),
                        State.READY));
                continue;
            }
            if (isAlliance(noteId)) {
                promissories.add(allianceItem(game, noteId, model));
                continue;
            }
            String name = model == null ? noteId : model.getName();
            promissories.add(Item.of(Kind.PROMISSORY, noteId, name, State.READY));
        }
        promissories.sort(BY_NAME);
        List<Item> cards = new ArrayList<>(relics);
        cards.addAll(promissories);
        cards.addAll(ownNotes(game, player));
        return cards;
    }

    private static boolean hidesFaction(
            Game game, String noteId, @Nullable PromissoryNoteModel model, Predicate<Player> hiddenOwners) {
        Player owner = game.getPNOwner(noteId);
        if (owner == null || !hiddenOwners.test(owner)) {
            return false;
        }
        return isAlliance(noteId) || (model != null && model.getFaction().isPresent());
    }

    public static boolean isAlliance(String noteId) {
        return noteId.endsWith("_an");
    }

    private static Item allianceItem(Game game, String noteId, @Nullable PromissoryNoteModel model) {
        String noteName = model == null ? noteId : model.localizedName(Lang.of(game));
        Player owner = game.getPNOwner(noteId);
        Optional<Leader> commander = owner == null ? Optional.empty() : owner.getLeader(Constants.COMMANDER);
        String name = commander
                .flatMap(Leader::getLeaderModel)
                .map(leader -> noteName + ": " + leader.localizedName(Lang.of(game)))
                .orElse(noteName);
        State state = commander.map(Leader::isLocked).orElse(false) ? State.LOCKED : State.READY;
        return Item.of(Kind.PROMISSORY, noteId, name, state);
    }

    private static List<Item> ownNotes(Game game, Player player) {
        List<Item> notes = new ArrayList<>();
        for (String noteId : player.getPromissoryNotesOwned()) {
            PromissoryNoteModel model = Mapper.getPromissoryNote(noteId);
            if (model == null) continue;
            boolean shown =
                    game.isShowOwnedPNsInPlayerArea() || model.getFaction().isPresent() || model.getPlayImmediately();
            if (shown) {
                notes.add(Item.of(Kind.OWN_PROMISSORY, noteId, model.localizedName(Lang.of(game)), State.READY));
            }
        }
        notes.sort(BY_NAME);
        return notes;
    }

    private static FleetStats fleet(Player player, String type) {
        return new FleetStats(
                player.getTotalResourceValueOfUnits(type),
                player.getTotalHPValueOfUnits(type),
                player.getTotalCombatValueOfUnits(type));
    }

    private static List<Item> units(Game game, Player player) {
        var unitsOnBoard = PlayerAreaSupplies.unitsOnBoard(game);
        List<ReinforcementStock> stocks = new ArrayList<>();
        for (String unitId : Mapper.getUnitIDList()) {
            ReinforcementStock stock = ReinforcementStock.of(game, player, unitId, unitsOnBoard);
            if (stock != null && stock.model() != null) {
                stocks.add(stock);
            }
        }
        stocks.sort(Comparator.comparingInt(stock -> stock.model().getUnitType() == null
                ? Integer.MAX_VALUE
                : stock.model().getUnitType().ordinal()));
        return stocks.stream()
                .map(stock -> new Item(
                        Kind.UNIT,
                        stock.model().getAlias(),
                        stock.model().getName(),
                        State.READY,
                        stock.remaining(),
                        0,
                        0))
                .toList();
    }

    private static List<Item> abilities(Player player) {
        List<Item> abilities = new ArrayList<>();
        for (String abilityId : player.getAbilities()) {
            AbilityModel model = Mapper.getAbility(abilityId);
            String name = model == null ? abilityId : model.getName();
            State state = player.getExhaustedAbilities().contains(abilityId) ? State.EXHAUSTED : State.READY;
            abilities.add(Item.of(Kind.ABILITY, abilityId, name, state));
        }
        abilities.sort(BY_NAME);
        return abilities;
    }
}
