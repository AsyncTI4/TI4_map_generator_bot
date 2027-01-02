package ti4.game;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.Setter;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.section.Section;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.components.thumbnail.Thumbnail;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.emoji.CustomEmoji;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.entities.emoji.UnicodeEmoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.exceptions.MissingAccessException;
import net.dv8tion.jda.api.requests.restaction.ThreadChannelAction;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.TheodisiOutpostActionCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoHarvestHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaHeroHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.AsynchronousLeviesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.ImperialHeritageHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.RelayContingenciesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kryxos.KryxosMutationHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous.PonthousAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.routing.ComponentIdEnvelope;
import ti4.discord.utility.DiscordChannelUtility;
import ti4.discord.utility.DiscordErrorUtility;
import ti4.draft.DraftBag;
import ti4.draft.DraftItem;
import ti4.game.helper.StoredValueHelper;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperActionCards;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.ButtonHelperTwilightsFall;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.PlayerNeighbourGraph;
import ti4.helpers.RandomHelper;
import ti4.helpers.StringHelper;
import ti4.helpers.TIGLHelper.TIGLRank;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thirtyk.ThirtyKRelicHooks;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.GameMessage;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.AbilityModel;
import ti4.model.ActionCardModel;
import ti4.model.BreakthroughModel;
import ti4.model.ColorModel;
import ti4.model.EmbeddableModel;
import ti4.model.FactionModel;
import ti4.model.GenericCardModel;
import ti4.model.LeaderModel;
import ti4.model.LegacyComponents;
import ti4.model.MapPositionMapper;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.PlanetTypeModel.PlanetType;
import ti4.model.PromissoryNoteModel;
import ti4.model.PublicObjectiveModel;
import ti4.model.SecretObjectiveModel;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.model.TemporaryCombatModifierModel;
import ti4.model.UnitModel;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.agenda.MonumentsAgendaService;
import ti4.service.breakthrough.DeepgloomService;
import ti4.service.breakthrough.RohdhnaBreakthroughService;
import ti4.service.breakthrough.ValefarZService;
import ti4.service.emoji.ApplicationEmojiService;
import ti4.service.emoji.ColorEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.fow.FOWPlusService;
import ti4.service.fow.GMService;
import ti4.service.fow.LoreService;
import ti4.service.franken.FrankenUnitService;
import ti4.service.game.GameThreadNames;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.modules.homebrew.theodisi.RevenantAgent;
import ti4.service.map.FractureService;
import ti4.service.megagame.MegagameFactionRoles;
import ti4.service.strategycard.PlayStrategyCardService;
import ti4.service.strategycard.StrategyCardCompletionService;
import ti4.service.turn.EndTurnService;
import ti4.service.turn.StartTurnService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.UnitModelValueInjectionService;
import ti4.service.user.AFKService;
import ti4.settings.users.FogViewSettings;
import ti4.settings.users.OverviewPlayerArea;
import ti4.settings.users.PlayerAreaLayout;
import ti4.settings.users.PlayerAreaStyle;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;

public class Player extends PlayerProperties implements StoredValueHelper {

    private static final int EMBED_FIELD_VALUE_LIMIT = 1024;
    private static final int DEFAULT_COMMAND_TOKEN_LIMIT = 16;

    @Getter
    private final Game game;

    @Setter
    @Getter
    private DraftBag draftHand = new DraftBag();

    @Setter
    @Getter
    private DraftBag currentDraftBag = new DraftBag();

    private final DraftBag draftItemQueue = new DraftBag();

    @Getter
    private List<Leader> leaders = new ArrayList<>();

    @Getter
    private final List<TemporaryCombatModifierModel> newTempCombatModifiers = new ArrayList<>();

    @Getter
    private List<TemporaryCombatModifierModel> tempCombatModifiers = new ArrayList<>();

    // TIGL
    private @Getter @Setter TIGLRank playerTIGLRankAtGameStart;

    @Getter
    private final Tile nomboxTile = new Tile("nombox", "nombox");

    @Getter
    private final Map<String, Integer> actionCards = new LinkedHashMap<>();

    @Getter
    private final Map<String, Integer> events = new LinkedHashMap<>();

    @Getter
    private final Map<String, Integer> trapCards = new LinkedHashMap<>();

    @Getter
    private final Map<String, Integer> secrets = new LinkedHashMap<>();

    // Map of (SecretObjectiveModel ID, Random Number ID)
    @Getter
    private final Map<String, Integer> secretsScored = new LinkedHashMap<>();

    @Getter
    private final Map<String, Integer> unitCaps = new HashMap<>();

    @Getter
    private final Map<String, String> trapCardsPlanets = new LinkedHashMap<>();

    private final Map<String, String> fowSeenTiles = new HashMap<>();
    private final Map<String, String> fowCustomLabels = new HashMap<>();

    @Setter
    @Getter
    private Map<String, Integer> promissoryNotes = new LinkedHashMap<>();

    private @Getter Map<String, Integer> currentProducedUnits = new HashMap<>();
    // <pool: <color: count>>
    private final Map<String, Map<String, Integer>> debtTokens = new LinkedHashMap<>();

    public Player(String userID, String userName, Game game) {
        setUserID(userID);
        setUserName(userName);
        setStatsTrackedUserID(userID);
        setStatsTrackedUserName(userName);
        this.game = game;
    }

    public String getDecalName() {
        return Mapper.getDecalName(getDecalSet());
    }

    public String getDecalFile(String unitType) {
        if (getDecalSet() == null) return null;
        // TODO: Eventually remove if we stop setting values to string literal null, which is not good...
        if ("null".equals(getDecalSet())) {
            setDecalSet(null);
            return null;
        }
        return String.format(
                "%s_%s%s",
                getDecalSet(), unitType, Mapper.getColor(getColorID()).blackWhiteFileSuffix());
    }

    public boolean hasSpaceStation() {
        for (String planet : getPlanets()) {
            if (!game.getPlanetsInfo().containsKey(planet)) {
                MessageHelper.sendMessageToChannel(
                        getCorrectChannel(),
                        Msg.of("common.player.unknownPlanet")
                                .with("player", getRepresentationNoPing())
                                .with("planet", planet)
                                .build(game));
            } else {
                if (game.getPlanetsInfo().get(planet).isSpaceStation(game)) {
                    return true;
                }
            }
        }
        return false;
    }

    public int getSingularities() {
        int amount = 0;
        if (hasTech("tf-singularityx")) {
            amount++;
        }
        if (hasTech("tf-singularityy")) {
            amount++;
        }
        if (hasTech("tf-singularityz")) {
            amount++;
        }

        return amount;
    }

    public List<String> getSingularityTechs() {
        List<String> singularities = new ArrayList<>();
        String[] techIDs =
                game.getStoredValue(getFaction() + "singularityTechs").split("_");
        for (String tech : techIDs) {
            if (!tech.isEmpty() && Mapper.getTech(tech) != null) {
                singularities.add(tech);
            }
        }

        return singularities;
    }

    public boolean removeSingularityTech(String tech) {
        boolean singularity = false;
        if (getSingularityTechs().contains(tech)) {
            singularity = true;
            String oldVal = game.getStoredValue(getFaction() + "singularityTechs");
            if (oldVal.contains(tech + "_")) {
                oldVal = oldVal.replace(tech + "_", "");
            } else {
                oldVal = oldVal.replace(tech, "");
            }
            game.setStoredValue(getFaction() + "singularityTechs", oldVal);
        }
        return singularity;
    }

    public void addSingularityTech(String tech) {
        if (!getSingularityTechs().contains(tech)) {
            String prev = game.getStoredValue(getFaction() + "singularityTechs");
            if (!prev.isEmpty()) {
                prev += "_";
            }
            game.setStoredValue(getFaction() + "singularityTechs", prev + tech);
        }
    }

    public boolean hasUnplayedSCs() {
        boolean hadAnyUnplayedSCs = false;
        for (Integer SC : getSCs()) {
            if (!game.getPlayedSCs().contains(SC)) {
                hadAnyUnplayedSCs = true;
            }
        }
        return hadAnyUnplayedSCs;
    }

    public List<String> getOceans() {
        List<String> oceans = new ArrayList<>();
        for (String planet : getPlanets()) {
            if (planet.contains("ocean")) {
                oceans.add(planet);
            }
        }

        return oceans;
    }

    public UnitHolder getNombox() {
        return nomboxTile.getSpaceUnitHolder();
    }

    public void resetProducedUnits() {
        currentProducedUnits = new HashMap<>();
    }

    public void resetSpentThings() {
        getSpentThingsThisWindow().clear();
    }

    public void addSpentThing(String thing) {
        getSpentThingsThisWindow().add(thing);
    }

    public void removeSpentThing(String thing) {
        getSpentThingsThisWindow().remove(thing);
    }

    public int getInitiative() {
        if (hasTheZeroToken()) return 0;
        if (hasAbility("patience")) return 9;
        return getLowestSC();
    }

    public static Comparator<Player> comparingInitiative() {
        return Comparator.comparingInt(Player::getInitiative);
    }

    public boolean is(Player p2) {
        if (p2 == null) return false;
        return getUserID().equals(p2.getUserID());
    }

    public UnitModel getUnitByType(UnitType unitType) {
        return getActiveUnits().stream()
                .map(Mapper::getUnit)
                .filter(Objects::nonNull)
                .filter(unit -> unitType == unit.getUnitType())
                .map(this::injectPlayerUnitValues)
                .findFirst()
                .orElse(null);
    }

    private Set<String> getActiveUnits() {
        Set<String> activeUnits = new HashSet<>(getUnitsOwned());
        if (hasActiveBreakthrough("naazbt")) {
            activeUnits.removeIf(unit -> "mf".equals(getUnitByID(unit).getAsyncId()));
            activeUnits.add("naaz_voltron");
            if (!getUnitsOwned().contains("naaz_voltron")) {
                addOwnedUnitByID("naaz_voltron");
            }
        }
        return activeUnits;
    }

    public int getSpentTgsThisWindow() {
        for (String thing : getSpentThingsThisWindow()) {
            if (thing.contains("tg_")) {
                return Integer.parseInt(thing.split("_")[1]);
            }
        }
        return 0;
    }

    public List<String> getTransactionItemsWithPlayer(Player player) {
        List<String> transactionItemsWithPlayer = new ArrayList<>();
        List<Player> players = new ArrayList<>();
        players.add(this);
        players.add(player);
        for (Player sender : players) {
            Player receiver = player;
            if (sender == player) {
                receiver = this;
            }
            for (String item : getTransactionItems()) {
                if (item.contains("sending" + sender.getFaction())
                        && item.contains("receiving" + receiver.getFaction())) {
                    transactionItemsWithPlayer.add(item);
                }
            }
        }
        return transactionItemsWithPlayer;
    }

    // TODO: loose match - "ing"+faction hits sending and receiving, and faction ids that end another id.
    public void clearTransactionItemsWithPlayer(Player player) {
        List<String> newTransactionItems = new ArrayList<>();
        for (String item : getTransactionItems()) {
            if (!item.contains("ing" + player.getFaction())) {
                newTransactionItems.add(item);
            }
        }
        game.setStoredValue(player.getFaction() + "NothingMessage", "");
        game.setStoredValue(getFaction() + "NothingMessage", "");
        setTransactionItems(newTransactionItems);
    }

    public void addTransactionItem(String thing) {
        getTransactionItems().add(thing);
    }

    public void addBreakthrough(String bt) {
        addBreakthrough(bt, true);
    }

    public void addBreakthrough(String bt, boolean resolveOnGain) {
        getBreakthroughIDs().add(bt);
        getBreakthroughUnlocked().put(bt, false);
        getBreakthroughExhausted().put(bt, false);
        getBreakthroughActive().put(bt, false);
        getBreakthroughTGs().put(bt, 0);
        if (resolveOnGain && "vanguardbt".equals(bt)) VanguardBreakthroughHandler.onGain(game, this);
    }

    public void removeBreakthrough(String bt) {
        getBreakthroughIDs().remove(bt);
        getBreakthroughUnlocked().remove(bt);
        getBreakthroughExhausted().remove(bt);
        getBreakthroughActive().remove(bt);
        getBreakthroughTGs().remove(bt);
    }

    public void applyBreakthroughUnitUpgrades() {
        for (BreakthroughModel breakthrough : getBreakthroughModels()) {
            if (!isBreakthroughUnlocked(breakthrough.getAlias())) continue;
            Optional<UnitModel> flipSide = breakthrough.getLinkedUnitUpgrade();
            Optional<String> flipTechName = breakthrough.getFlipTechName();
            if (flipSide.isPresent() && flipTechName.isPresent()) {
                coverNamedUpgradeWith(flipTechName.get(), flipSide.get());
            }
        }
    }

    private void coverNamedUpgradeWith(String upgradeTechName, UnitModel flipSide) {
        List<String> namedUpgradeTechs = getTechs().stream()
                .filter(techID -> isNamedUpgradeOrFactionVersion(techID, upgradeTechName))
                .toList();
        if (namedUpgradeTechs.isEmpty()) {
            return;
        }
        namedUpgradeTechs.stream()
                .map(Mapper::getUnitModelByTechUpgrade)
                .filter(Objects::nonNull)
                .forEach(coveredUnit -> removeOwnedUnitByID(coveredUnit.getId()));
        addOwnedUnitByID(flipSide.getId());
    }

    private static boolean isNamedUpgradeOrFactionVersion(String techID, String upgradeTechName) {
        TechnologyModel tech = Mapper.getTech(techID);
        if (tech == null) {
            return false;
        }
        if (upgradeTechName.equalsIgnoreCase(tech.getName())) {
            return true;
        }
        return tech.getBaseUpgrade()
                .map(Mapper::getTech)
                .filter(baseUpgrade -> upgradeTechName.equalsIgnoreCase(baseUpgrade.getName()))
                .isPresent();
    }

    public boolean changeBreakthrough(String btOld, String btNew) {
        if (!hasBreakthrough(btOld)) return false;

        getBreakthroughIDs().add(btNew);
        getBreakthroughUnlocked().put(btNew, isBreakthroughUnlocked(btOld));
        getBreakthroughExhausted().put(btNew, isBreakthroughExhausted(btOld));
        getBreakthroughActive().put(btNew, isBreakthroughActive(btOld));
        getBreakthroughTGs().put(btNew, getBreakthroughTGs(btOld));
        removeBreakthrough(btOld);
        if (isBreakthroughUnlocked(btNew)) {
            applyBreakthroughUnitUpgrades();
        }
        return true;
    }

    public String getBreakthroughID() {
        if (getBreakthroughIDs().size() != 1) return null;
        return getBreakthroughIDs().getFirst();
    }

    public boolean isBreakthroughUnlocked(String bt) {
        return hasBreakthrough(bt) && getBreakthroughUnlocked().getOrDefault(bt, false);
    }

    public void setBreakthroughUnlocked(String bt, boolean unl) {
        getBreakthroughUnlocked().put(bt, unl);
        if (unl) {
            applyBreakthroughUnitUpgrades();
        }
    }

    public boolean isBreakthroughExhausted(String bt) {
        return hasBreakthrough(bt) && getBreakthroughExhausted().getOrDefault(bt, false);
    }

    public void setBreakthroughExhausted(String bt, boolean exh) {
        if (hasBreakthrough(bt)) {
            getBreakthroughExhausted().put(bt, exh);
        }
    }

    public boolean isBreakthroughActive(String bt) {
        return hasBreakthrough(bt) && getBreakthroughActive().getOrDefault(bt, false);
    }

    public void setBreakthroughActive(String bt, boolean active) {
        getBreakthroughActive().put(bt, active);
    }

    public int getBreakthroughTGs(String bt) {
        return getBreakthroughTGs().getOrDefault(bt, 0);
    }

    public void setBreakthroughTGs(String bt, int amt) {
        getBreakthroughTGs().put(bt, amt);
    }

    public boolean hasBreakthrough(String bt) {
        return getBreakthroughIDs().contains(bt);
    }

    public boolean hasUnlockedBreakthrough(String bt) {
        return hasBreakthrough(bt) && isBreakthroughUnlocked(bt);
    }

    public boolean hasReadyBreakthrough(String bt) {
        return hasUnlockedBreakthrough(bt) && !isBreakthroughExhausted(bt);
    }

    public boolean hasActiveBreakthrough(String bt) {
        return hasUnlockedBreakthrough(bt) && isBreakthroughActive(bt);
    }

    @Nullable
    public BreakthroughModel getBreakthroughModel() {
        if (getBreakthroughID() == null || getBreakthroughID().isEmpty()) return null;
        return Mapper.getBreakthrough(getBreakthroughID());
    }

    public List<BreakthroughModel> getBreakthroughModels() {
        return getBreakthroughIDs().stream()
                .map(Mapper::getBreakthrough)
                .filter(Objects::nonNull)
                .toList();
    }

    @Nullable
    public BreakthroughModel getBreakthroughModel(String bt) {
        if (bt == null || !hasBreakthrough(bt)) return null;
        return Mapper.getBreakthrough(bt);
    }

    public Set<TechnologyType> getSynergies() {
        Set<TechnologyType> synergies = EnumSet.noneOf(TechnologyType.class);
        for (String bt : getBreakthroughIDs()) {
            if (isBreakthroughUnlocked(bt)) {
                synergies.addAll(getBreakthroughModel(bt).getSynergy());
            }
        }
        if (hasRelic("quantumcore")) {
            synergies.addAll(List.of(
                    TechnologyType.BIOTIC,
                    TechnologyType.WARFARE,
                    TechnologyType.PROPULSION,
                    TechnologyType.CYBERNETIC));
        }
        if (hasUnlockedBreakthrough("stonebornbtunleashed")) {
            synergies.addAll(List.of(
                    TechnologyType.BIOTIC,
                    TechnologyType.WARFARE,
                    TechnologyType.PROPULSION,
                    TechnologyType.CYBERNETIC));
        }
        return Collections.unmodifiableSet(synergies);
    }

    public int getSpentInfantryThisWindow() {
        for (String thing : getSpentThingsThisWindow()) {
            if (thing.contains("infantry_")) {
                return Integer.parseInt(thing.split("_")[1]);
            }
        }
        return 0;
    }

    public void increaseTgsSpentThisWindow(int amount) {
        int oldTgSpent = getSpentTgsThisWindow();
        int newTgSpent = oldTgSpent + amount;
        if (oldTgSpent != 0) {
            removeSpentThing("tg_" + oldTgSpent);
        }
        addSpentThing("tg_" + newTgSpent);
    }

    public void increaseInfantrySpentThisWindow(int amount) {
        int oldTgSpent = getSpentInfantryThisWindow();
        int newTgSpent = oldTgSpent + amount;
        if (oldTgSpent != 0) {
            removeSpentThing("infantry_" + oldTgSpent);
        }
        addSpentThing("infantry_" + newTgSpent);
    }

    public int getSpentThingCount(String prefix) {
        for (String thing : getSpentThingsThisWindow()) {
            if (thing.startsWith(prefix + "_")) {
                return Integer.parseInt(thing.split("_")[1]);
            }
        }
        return 0;
    }

    public void increaseSpentThingCount(String prefix, int amount) {
        int old = getSpentThingCount(prefix);
        int newCount = old + amount;
        if (old != 0) {
            removeSpentThing(prefix + "_" + old);
        }
        addSpentThing(prefix + "_" + newCount);
    }

    public void setProducedUnit(String unit, int count) {
        currentProducedUnits.put(unit, count);
    }

    private int getProducedUnit(String unit) {
        if (currentProducedUnits.get(unit) == null) {
            return 0;
        } else {
            return currentProducedUnits.get(unit);
        }
    }

    public void produceUnit(String unit) {
        int amount = getProducedUnit(unit) + 1;
        currentProducedUnits.put(unit, amount);
    }

    public void addMahactCC(String cc) {
        if (!getMahactCC().contains(cc)) {
            getMahactCC().add(cc);
        }
    }

    public void removeMahactCC(String cc) {
        getMahactCC().remove(cc);
    }

    @Nullable
    public Role getRoleForCommunity() {
        try {
            return JdaService.jda.getRoleById(getRoleIDForCommunity());
        } catch (Exception _) {
        }
        return null;
    }

    @Nullable
    public TextChannel getPrivateChannel() {
        try {
            return JdaService.jda.getTextChannelById(getPrivateChannelID());
        } catch (Exception e) {
            return null;
        }
    }

    public String getFactionCheckerPrefix() {
        return factionButtonChecker();
    }

    public String factionButtonChecker() {
        if (isNpc() || isDummy()) {
            return dummyPlayerSpoof();
        }
        return ComponentIdEnvelope.ownedBy(getFaction());
    }

    public String dummyPlayerSpoof() {
        return ComponentIdEnvelope.spoofedAs(getFaction());
    }

    /** AKA: Has Infantry Revival Ability */
    public boolean hasInf2Tech() { // "dszeliinf"
        return getTechs().contains("cl2")
                || getTechs().contains("so2")
                || getTechs().contains("inf2")
                || getTechs().contains("tf-specops")
                || hasUnit("tf-yinclone")
                || getTechs().contains("lw2")
                || getTechs().contains("batyriinf")
                || getTechs().contains("dscymiinf")
                || getTechs().contains("absol_inf2")
                || getTechs().contains("dsqhetinf")
                || getTechs().contains("dszeliinf")
                || getUnitsOwned().contains("pharadn_infantry")
                || getUnitsOwned().contains("pharadn_infantry2");
    }

    public boolean hasWarsunTech() {
        return getUnitByBaseType("warsun") != null;
    }

    public boolean hasFF2Tech() {
        UnitModel ff = getUnitByType(UnitType.Fighter);
        return ff.getIsUpgrade() || ownsUnit("florzen_fighter") || ownsUnit("crystellum_fighter3");
    }

    public boolean hasUpgradedUnit(String baseUpgradeID) {
        for (String tech : getTechs()) {
            TechnologyModel model = Mapper.getTech(tech);
            if (tech.equalsIgnoreCase(baseUpgradeID)
                    || model.getBaseUpgrade().orElse("Bah").equalsIgnoreCase(baseUpgradeID)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Searches for the Player's CardsInfo ThreadChannel, or will create a new one if an existing ThreadChannel cannot be retrieved.
     * @return ThreadChannel for the player's cards info
     */
    @Nullable
    public ThreadChannel getCardsInfoThread() {
        return getCardsInfoThread(true);
    }

    @Nullable
    public ThreadChannel getExistingCardsInfoThread() {
        return getCardsInfoThread(false);
    }

    @Nullable
    private ThreadChannel getCardsInfoThread(boolean createIfMissing) {
        if (isNpc() || isDummy()) return null;

        TextChannel parentChannel = getCardsInfoThreadParentChannel();
        if (parentChannel == null) return null;

        String threadName = getCardsInfoThreadName();
        ThreadChannel foundThread = findCardsInfoThreadByIdOrName(parentChannel, threadName);

        if (foundThread != null) {
            setCardsInfoThreadID(foundThread.getId());
            return foundThread;
        }

        return createIfMissing ? createAndGreetCardsInfoThread(parentChannel, threadName) : null;
    }

    @Nullable
    public ThreadChannel createCardsInfoThread() {
        if (isNpc() || isDummy()) return null;

        TextChannel parentChannel = getCardsInfoThreadParentChannel();
        if (parentChannel == null) return null;

        return createCardsInfoThread(parentChannel, getCardsInfoThreadName());
    }

    public void sendCardsInfoThreadGreeting(ThreadChannel thread) {
        MessageHelper.sendMessageToChannel(
                thread, Msg.of("setup.player.private").with("ping", getPing()), game);
    }

    @Nullable
    private TextChannel getCardsInfoThreadParentChannel() {
        TextChannel parentChannel = getCorrectChannel();
        if (parentChannel == null && !game.isHasEnded()) {
            BotLogger.warning(
                    new LogOrigin(this),
                    "`Player.getCardsInfoThreadParentChannel`: parent channel is null for game: " + game.getName());
        }
        return parentChannel;
    }

    private String getCardsInfoThreadName() {
        String userName = getUserName().replace("/", "");
        return GameThreadNames.cardsInfo(game, userName);
    }

    @Nullable
    private ThreadChannel findCardsInfoThreadByIdOrName(TextChannel parentChannel, String name) {
        Long id = getCardsInfoThreadIdLong();
        if (id != null) {
            ThreadChannel thread = retrieveCardsInfoThreadById(parentChannel, id);
            if (thread != null) return thread;
        }
        return DiscordChannelUtility.retrieveFirstThreadChannelByNameIgnoringCase(parentChannel, name)
                .complete();
    }

    private Long getCardsInfoThreadIdLong() {
        String idStr = getCardsInfoThreadID();
        if (StringUtils.isBlank(idStr) || "null".equals(idStr)) return null;
        try {
            return Long.valueOf(idStr);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Nullable
    private static ThreadChannel retrieveCardsInfoThreadById(TextChannel parentChannel, Long id) {
        try {
            return DiscordChannelUtility.retrieveThreadChannelById(parentChannel.getGuild(), id)
                    .complete();
        } catch (Exception e) {
            if (DiscordErrorUtility.isUnknownChannelError(e)) {
                return null;
            }
            BotLogger.error("**CardsInfoThreadError**", e);
            return null;
            // throw e;
        }
    }

    private ThreadChannel createAndGreetCardsInfoThread(TextChannel parentChannel, String threadName) {
        ThreadChannel thread = createCardsInfoThread(parentChannel, threadName);
        sendCardsInfoThreadGreeting(thread);
        return thread;
    }

    private ThreadChannel createCardsInfoThread(TextChannel parentChannel, String threadName) {
        boolean isPrivate = !game.isFowMode();
        ThreadChannelAction action = parentChannel
                .createThreadChannel(threadName, isPrivate)
                .setAutoArchiveDuration(ThreadChannel.AutoArchiveDuration.TIME_1_WEEK);

        if (isPrivate) action = action.setInvitable(false);

        ThreadChannel thread = action.complete();
        setCardsInfoThreadID(thread.getId());
        return thread;
    }

    public String getCardsInfoThreadJumpLink() {
        try {
            ThreadChannel threadChannel = getCardsInfoThread(false);
            if (threadChannel == null) return null;
            return threadChannel.getJumpUrl();
        } catch (RuntimeException e) {
            BotLogger.warning(
                    new LogOrigin(this),
                    "`Player.getCardsInfoThreadJumpLink`: Could not retrieve #cards-info jump link for game: "
                            + game.getName(),
                    e);
            return null;
        }
    }

    private void logCardsInfoThreadLookupFailure(String message, Exception error, boolean createIfMissing) {
        if (!createIfMissing && error instanceof MissingAccessException) {
            return;
        }
        if (createIfMissing) {
            BotLogger.error(new LogOrigin(this), message, error);
            return;
        }
        if (!game.isHasEnded()) {
            BotLogger.warning(new LogOrigin(this), message, error);
        }
    }

    /**
     * @param abilityID The ID of the ability - does not check if valid
     */
    public void addAbility(String abilityID) {
        getAbilities().add(abilityID);
    }

    public void removeAbility(String abilityID) {
        getAbilities().remove(abilityID);
    }

    public void addMutation(String mutationID) {
        getMutations().add(mutationID);
    }

    public void removeMutation(String mutationID) {
        getMutations().remove(mutationID);
    }

    public boolean hasMutation(String mutationID) {
        return getMutations().contains(mutationID);
    }

    public boolean hasAbility(String ability) {
        if (getAbilities().contains(ability)) return true;

        if ("researchteam".equalsIgnoreCase(ability) && getTechs().contains("tf-pacifist")) {
            return true;
        }
        if ("cloaked_fleets".equalsIgnoreCase(ability) && getTechs().contains("tf-shroudoflith")) {
            return true;
        }
        if (hasTwilightsFallTechFor(ability)) {
            return true;
        }

        return DeepgloomService.playerHasAccessToAbility(this, ability);
    }

    private boolean hasTwilightsFallTechFor(String ability) {
        List<String> techs = getTechs();
        for (String tech : techs) {
            if (tech.startsWith("tf-")) return techs.contains("tf-" + ability.replace("_", ""));
        }
        return false;
    }

    public boolean addExhaustedAbility(String ability) {
        return getExhaustedAbilities().add(ability);
    }

    public boolean removeExhaustedAbility(String ability) {
        return getExhaustedAbilities().remove(ability);
    }

    public void clearExhaustedAbilities() {
        getExhaustedAbilities().clear();
    }

    public int getUnitCap(String unit) {
        if (unitCaps.get(unit) == null) {
            if ("monument".equals(unit)) return 1;
            if (MapPositionMapper.getReinforcementsPosition(unit) == null) return -1;
            return MapPositionMapper.getReinforcementsPosition(unit).getPositionCount(unit);
            // return 0;
        }
        return unitCaps.get(unit);
    }

    public int getCommandTokenLimit() {
        int limit = DEFAULT_COMMAND_TOKEN_LIMIT;
        String globalOverride = game.getStoredValue("ccLimit");
        if (!globalOverride.isBlank()) {
            limit = Integer.parseInt(globalOverride.trim());
        }
        String colorOverride = game.getStoredValue("ccLimit" + getColor());
        if (!colorOverride.isBlank()) {
            limit = Integer.parseInt(colorOverride.trim());
        }
        if (hasRelic("endurance_steroids")) {
            limit += 2;
        }
        return limit;
    }

    public void setUnitCap(String unit, int cap) {
        unitCaps.put(unit, cap);
    }

    @NotNull
    public List<String> getPlayableActionCards() {
        if (hasAbility("hydromorphic")
                || IsPlayerElectedService.isPlayerElected(game, this, "censure")
                || IsPlayerElectedService.isPlayerElected(game, this, "absol_censure")) {
            return Collections.emptyList();
        }
        List<String> cards = new ArrayList<>(actionCards.keySet());
        cards.addAll(getGarboziableActionCards());
        return cards;
    }

    public Optional<String> findPlayableActionCard(String automationID) {
        return getPlayableActionCards().stream()
                .filter(alias -> {
                    ActionCardModel card = Mapper.getActionCard(alias);
                    return card != null && automationID.equals(card.getAutomationID());
                })
                .findFirst();
    }

    @NotNull
    public List<String> getGarboziableActionCards() {
        if (!hasPlanet("garbozia")) {
            return Collections.emptyList();
        }
        return game.getDiscardACStatus().entrySet().stream()
                .filter(entry -> entry.getValue() == ActionCardHelper.ACStatus.garbozia)
                .map(Entry::getKey)
                .toList();
    }

    public Map<String, Integer> getPlotCardsRaw() {
        return super.getPlotCards();
    }

    public Map<String, Integer> getHydromorphicCardsRaw() {
        return super.getHydromorphicCards();
    }

    public Map<String, Integer> getTomeCardsRaw() {
        return super.getTomeCards();
    }

    public Map<String, Integer> getTomeCards() {
        return MapUtils.unmodifiableMap(new LinkedHashMap<>(getTomeCardsRaw()));
    }

    public void setTomeCard(String id, Integer identifier) {
        getTomeCardsRaw().put(id, identifier);
    }

    public String removeTomeCard(Integer identifier) {
        String id = getTomeCardsRaw().entrySet().stream()
                .filter(entry -> entry.getValue().equals(identifier))
                .map(Entry::getKey)
                .findFirst()
                .orElse(null);
        if (id != null) {
            getTomeCardsRaw().remove(id);
        }
        return id;
    }

    @Override
    public Map<String, Integer> getHydromorphicCards() {
        return MapUtils.unmodifiableMap(new LinkedHashMap<>(getHydromorphicCardsRaw()));
    }

    public void setHydromorphicCard(String id) {
        if (Mapper.getHydromorphicCard(id) == null || getHydromorphicCardsRaw().containsKey(id)) {
            return;
        }
        Collection<Integer> values = getHydromorphicCardsRaw().values();
        int identifier = RandomHelper.current().nextInt(1000);
        while (values.contains(identifier)) {
            identifier = RandomHelper.current().nextInt(1000);
        }
        getHydromorphicCardsRaw().put(id, identifier);
    }

    public void setHydromorphicCard(String id, Integer identifier) {
        getHydromorphicCardsRaw().put(id, identifier);
    }

    @Nullable
    public String removeHydromorphicCard(Integer identifier) {
        String id = getHydromorphicCardsRaw().entrySet().stream()
                .filter(entry -> entry.getValue().equals(identifier))
                .map(Entry::getKey)
                .findFirst()
                .orElse(null);
        if (id != null) {
            getHydromorphicCardsRaw().remove(id);
        }
        return id;
    }

    @Override
    public Map<String, Integer> getPlotCards() {
        return MapUtils.unmodifiableMap(new LinkedHashMap<>(getPlotCardsRaw()));
    }

    public Map<String, List<String>> getPlotCardsFactionsRaw() {
        return super.getPlotCardsFactions();
    }

    @Override
    public Map<String, List<String>> getPlotCardsFactions() {
        Map<String, List<String>> plots = new LinkedHashMap<>();
        for (String plot : getPlotCardsRaw().keySet()) {
            List<String> puppets = getPlotCardsFactionsRaw().get(plot);
            if (puppets == null) puppets = List.of();
            plots.put(plot, puppets);
        }
        return MapUtils.unmodifiableMap(plots);
    }

    public void setPlotCard(String id, Integer identifier) {
        getPlotCardsRaw().put(id, identifier);
    }

    public void setPlotCard(String id) {
        if (getPlotCardsRaw().containsKey(id)) return;

        Collection<Integer> values = getPlotCardsRaw().values();
        int identifier = RandomHelper.current().nextInt(100);
        while (values.contains(identifier)) {
            identifier = RandomHelper.current().nextInt(100);
        }
        getPlotCardsRaw().put(id, identifier);
    }

    public void setPlotCardFaction(String id, String faction) {
        if (!getPlotCardsFactionsRaw().containsKey(id))
            getPlotCardsFactionsRaw().put(id, new ArrayList<>());
        getPlotCardsFactionsRaw().get(id).add(faction);
    }

    public void removePlotCardFaction(String id) {
        getPlotCardsFactionsRaw().remove(id);
    }

    public boolean isOtherPlayerPuppeted(Player p2) {
        for (List<String> puppets : getPlotCardsFactions().values()) {
            if (puppets == null) {
                return false;
            }
            if (puppets.contains(p2.getFaction())) {
                return true;
            }
        }
        return false;
    }

    public List<String> getPuppetedFactionsForPlot(String plot) {
        List<String> puppets = getPlotCardsFactions().get(plot);
        return puppets == null ? List.of() : puppets;
    }

    public boolean hasTheZeroToken() {

        if (game.getStoredValue("TFTelepathicHolder").equalsIgnoreCase(getFaction())) {
            return true;
        }
        if (hasAbility("telepathic")) {
            if (game.isTwilightsFallMode()
                    && !game.getStoredValue("shouldntChangeTurnOrder").isEmpty()) {
                return false;
            }
            for (Player p : game.getPlayers().values())
                if (p.getPromissoryNotesInPlayArea().contains(Constants.NAALU_PN)) return false;
            return true;
        } else if (getPromissoryNotesInPlayArea().contains(Constants.NAALU_PN)) {
            return true;
        } else return game.getStoredValue("naaluPNUser").equalsIgnoreCase(getFaction());
    }

    public Set<String> getSpecialUnitsOwned() {
        return getUnitsOwned().stream()
                .filter(u -> Mapper.getUnit(u).getFaction().isPresent())
                .collect(Collectors.toSet());
    }

    public boolean hasAnyUnit(String... unitIDs) {
        for (String unitID : unitIDs) {
            if (hasUnit(unitID)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasUnit(String unitID) {
        if (unitID.contains("flagship") && hasUnlockedBreakthrough("nekrobt")) {
            return ValefarZService.hasFlagshipAbility(game, this, unitID);
        }
        return ownsUnit(unitID);
    }

    public boolean ownsUnit(String unitID) {
        if (getUnitsOwned().contains(unitID)) {
            return true;
        }
        UnitModel unit = Mapper.getUnit(unitID);
        return unit != null
                && unit.getUnitType() == UnitType.Mech
                && ThurvialiUnitHandler.hasCopiedMechAbility(game, this, unitID);
    }

    public boolean removeOwnedUnitByID(String unitID) {
        return getUnitsOwned().remove(unitID);
    }

    public boolean addOwnedUnitByID(String unitID) {
        return getUnitsOwned().add(unitID);
    }

    /**
     * Returns whether the player owns a unit containing the given substring.
     *
     * @param unitIDSubstring The substring to
     * @return true if player owns a unit containing the given substring; false otherwise
     */
    public boolean ownsUnitSubstring(String unitIDSubstring) {
        return getUnitModels().stream().anyMatch(unit -> unit.getId().contains(unitIDSubstring));
    }

    public List<UnitModel> getUnitModels() {
        var units = getUnitsOwned().stream()
                .map(Mapper::getUnit)
                .filter(Objects::nonNull)
                .toList();
        if (FrankenUnitService.isDuplicateUnitCombiningEnabled(this)) {
            units = new ArrayList<>(units.stream()
                    .collect(Collectors.toMap(
                            UnitModel::getAsyncId,
                            Function.identity(),
                            (first, second) -> getUnitModelPriority(first, null) >= getUnitModelPriority(second, null)
                                    ? first
                                    : second,
                            LinkedHashMap::new))
                    .values());
        }
        return units.stream().map(this::injectPlayerUnitValues).toList();
    }

    public UnitModel getUnitByBaseType(String unitType) {
        return getUnitsOwned().stream()
                .map(Mapper::getUnit)
                .filter(Objects::nonNull)
                .filter(unit -> unitType.equalsIgnoreCase(unit.getBaseType()))
                .map(this::injectPlayerUnitValues)
                .findFirst()
                .orElse(null);
    }

    public List<UnitModel> getUnitsByAsyncID(String asyncID) {
        var units = getUnitsOwned().stream()
                .map(Mapper::getUnit)
                .filter(Objects::nonNull)
                .filter(unit -> asyncID.equalsIgnoreCase(unit.getAsyncId()))
                .toList();
        if (FrankenUnitService.isDuplicateUnitCombiningEnabled(this) && !units.isEmpty()) {
            units = new ArrayList<>(units);
            units.sort((first, second) -> getUnitModelPriority(second, null) - getUnitModelPriority(first, null));
            return List.of(injectPlayerUnitValues(units.getFirst()));
        }
        return units.stream().map(this::injectPlayerUnitValues).toList();
    }

    private UnitModel injectPlayerUnitValues(UnitModel unit) {
        return UnitModelValueInjectionService.injectPlayerUnitValues(this, unit);
    }

    public UnitModel getPriorityUnitByAsyncID(String asyncID, UnitHolder unitHolder) {
        if (!FrankenUnitService.isDuplicateUnitCombiningEnabled(this)) {
            List<UnitModel> allUnits = new ArrayList<>(getUnitsByAsyncID(asyncID));
            if (allUnits.isEmpty()) {
                return null;
            }
            if (allUnits.size() == 1) {
                return allUnits.getFirst();
            }
            allUnits.sort((d1, d2) -> getUnitModelPriority(d2, unitHolder) - getUnitModelPriority(d1, unitHolder));
            return allUnits.getFirst();
        }
        List<UnitModel> allUnits = getUnitsOwned().stream()
                .map(Mapper::getUnit)
                .filter(Objects::nonNull)
                .filter(unit -> asyncID.equalsIgnoreCase(unit.getAsyncId()))
                .collect(Collectors.toCollection(ArrayList::new));

        if (allUnits.isEmpty()) {
            return null;
        }
        if (allUnits.size() == 1) {
            return injectPlayerUnitValues(allUnits.getFirst());
        }
        allUnits.sort((d1, d2) -> getUnitModelPriority(d2, unitHolder) - getUnitModelPriority(d1, unitHolder));

        return injectPlayerUnitValues(allUnits.getFirst());
    }

    private static Integer getUnitModelPriority(UnitModel unit, UnitHolder unitHolder) {
        int score = 0;

        if ("naaz_voltron".equals(unit.getAlias())) score += 99; // ALWAYS use voltron, if available

        if (unit.getAlias().contains("3")) {
            score += 99;
        }

        if ("tf-swa".equals(unit.getAlias())) {
            score += 99;
        }
        if (unit.getFaction().isPresent() && unit.getIsUpgrade()) {
            score += 4;
        }
        if (unit.getFaction().isPresent()) {
            score += 3;
        }
        if (unit.getIsUpgrade()) {
            score += 2;
        }
        if (unitHolder != null
                && ((Constants.SPACE.equals(unitHolder.getName()) && unit.getIsShip())
                        || (!Constants.SPACE.equals(unitHolder.getName()) && !unit.getIsShip()))) {
            score++;
        }
        if (unit.getSource().isTwilightFallish()
                && unit.getIsUpgrade()
                && (unit.getUnitType() == UnitType.Flagship || unit.getUnitType() == UnitType.Mech)) {
            score = 0;
        }

        return score;
    }

    public static UnitModel getUnitByID(String unitID) {
        return Mapper.getUnit(unitID);
    }

    public String checkUnitsOwned() {
        for (int count : getUnitsOwnedByBaseType().values()) {
            if (count > 1) {
                String message = "> Warning - Player: " + getUserName()
                        + " has more than one of the same unit type.\n> Unit Counts: `" + getUnitsOwnedByBaseType()
                        + "`\n> Units Owned: `"
                        + getUnitsOwned() + "`";
                if (!game.isFrankenGame()) {
                    BotLogger.warning(new LogOrigin(this), message);
                }
                return message;
            }
        }
        return null;
    }

    private Map<String, Integer> getUnitsOwnedByBaseType() {
        Map<String, Integer> unitCount = new HashMap<>();
        for (String unitID : getUnitsOwned()) {
            UnitModel unitModel = Mapper.getUnit(unitID);
            unitCount.merge(unitModel.getBaseType(), 1, (oldValue, newValue) -> oldValue + 1);
        }
        return unitCount;
    }

    public void setActionCard(String id) {
        Set<Integer> values = getReservedActionCardIdentifiers();
        int identifier = RandomHelper.current().nextInt(1000);
        while (values.contains(identifier)) {
            identifier = RandomHelper.current().nextInt(1000);
        }
        actionCards.put(id, identifier);
        if ("tf-stasis".equals(id)) {
            ButtonHelperActionCards.checkForAssigningStasis(game, this);
        }
        if ("crisis".equals(id)) {
            ButtonHelperActionCards.checkForAssigningCrisis(game, this);
        }
        if ("extremeduress".equals(id)) {
            ButtonHelperActionCards.checkForAssigningExtremeDuress(game, this);
        }
    }

    public void setEvent(String id) {
        Collection<Integer> values = events.values();
        int identifier = RandomHelper.current().nextInt(1000);
        while (values.contains(identifier)) {
            identifier = RandomHelper.current().nextInt(1000);
        }
        events.put(id, identifier);
    }

    public void setTrapCard(String id) {
        Collection<Integer> values = trapCards.values();
        int identifier = RandomHelper.current().nextInt(1000);
        while (values.contains(identifier)) {
            identifier = RandomHelper.current().nextInt(1000);
        }
        trapCards.put(id, identifier);
    }

    public void setTrapCardPlanet(String id, String planet) {
        trapCardsPlanets.put(id, planet);
    }

    public void removeTrapCardPlanet(String id) {
        trapCardsPlanets.remove(id);
    }

    private Set<String> getSpecialPromissoryNotesOwned() {
        return getPromissoryNotesOwned().stream()
                .filter(pn -> Mapper.getPromissoryNotes().get(pn).isNotWellKnown())
                .collect(Collectors.toSet());
    }

    public boolean ownsPromissoryNote(String promissoryNoteID) {
        return getPromissoryNotesOwned().contains(promissoryNoteID);
    }

    public boolean removeOwnedPromissoryNoteByID(String promissoryNoteID) {
        return getPromissoryNotesOwned().remove(promissoryNoteID);
    }

    public boolean addOwnedPromissoryNoteByID(String promissoryNoteID) {
        return getPromissoryNotesOwned().add(promissoryNoteID);
    }

    public boolean hasPlayablePromissoryInHand(String pn) {
        if ("malevolency".equals(pn)) return promissoryNotes.containsKey(pn);
        return promissoryNotes.containsKey(pn) && !getPromissoryNotesOwned().contains(pn);
    }

    public void setPromissoryNote(String id) {
        Collection<Integer> values = promissoryNotes.values();
        int identifier = RandomHelper.current().nextInt(values.size() < 80 ? 100 : 1000);
        while (values.contains(identifier)) {
            identifier = RandomHelper.current().nextInt(values.size() < 80 ? 100 : 1000);
        }
        promissoryNotes.put(id, identifier);
    }

    public void clearPromissoryNotes() {
        promissoryNotes.clear();
    }

    public void addPromissoryNoteToPlayArea(String id) {
        if (!getPromissoryNotesInPlayArea().contains(id)) {
            getPromissoryNotesInPlayArea().add(id);
        }
    }

    public void removePromissoryNoteFromPlayArea(String id) {
        getPromissoryNotesInPlayArea().remove(id);
    }

    public void setActionCard(String id, Integer identifier) {
        Set<Integer> values = getReservedActionCardIdentifiers();
        int identifier2 = identifier;
        while (values.contains(identifier2)) {
            identifier2 = RandomHelper.current().nextInt(1000);
        }
        actionCards.put(id, identifier2);
    }

    private Set<Integer> getReservedActionCardIdentifiers() {
        Set<Integer> values = new HashSet<>(actionCards.values());
        Map<String, Integer> discardCards = game.getDiscardActionCards();
        game.getDiscardACStatus().entrySet().stream()
                .filter(entry -> entry.getValue() == ActionCardHelper.ACStatus.garbozia
                        || entry.getValue() == ActionCardHelper.ACStatus.morphabt)
                .map(Map.Entry::getKey)
                .map(discardCards::get)
                .forEach(values::add);
        return values;
    }

    public void setEvent(String id, Integer identifier) {
        events.put(id, identifier);
    }

    public void removeEvent(String eventID) {
        events.remove(eventID);
    }

    public void setTrapCard(String id, Integer identifier) {
        trapCards.put(id, identifier);
    }

    public void setPromissoryNote(String id, Integer identifier) {
        promissoryNotes.put(id, identifier);
    }

    public void removeActionCard(Integer identifier) {
        String idToRemove = "";
        for (Map.Entry<String, Integer> so : actionCards.entrySet()) {
            if (so.getValue().equals(identifier)) {
                idToRemove = so.getKey();
                break;
            }
        }
        if (actionCards.remove(idToRemove) != null) {
            KnownCardsService.recordCardLeftHand(this, KnownCardType.ACTION_CARD);
        }
    }

    public void removePromissoryNote(Integer identifier) {
        String idToRemove = "";
        for (Map.Entry<String, Integer> so : promissoryNotes.entrySet()) {
            if (so.getValue().equals(identifier)) {
                idToRemove = so.getKey();
                break;
            }
        }
        promissoryNotes.remove(idToRemove);
    }

    public void removePromissoryNote(String id) {
        promissoryNotes.remove(id);
        removePromissoryNoteFromPlayArea(id);
    }

    public int getMaxSOCount() {
        int maxSOCount = hasAbility("multitasking")
                ? LunariumAbilityHandler.getFactionSheetCCs(game, this)
                : game.getMaxSOCountPerPlayer();
        int bonus = 0;
        if (game.isErwansGambitMode() && "mentak".equalsIgnoreCase(getFaction())) bonus = game.getRound() + 1;
        if (hasRelic("obsidian")) bonus++;
        if (hasRelic("absol_obsidian")) bonus++;
        if (hasAbility("information_brokers")) bonus++;
        if (hasAbility("incomprehensible")) bonus += 11;
        return maxSOCount + Math.max(bonus, getBonusScoredSecrets());
    }

    public int getSecretsCountedTowardLimit() {
        int inHand = getSecretsUnscored().size();
        return game.isSecretsOnlyMode() ? inHand : inHand + secretsScored.size();
    }

    public void setSecret(String id) {
        id = id.replace("extra1", "");
        id = id.replace("extra2", "");
        Collection<Integer> values = secrets.values();
        int identifier = RandomHelper.current().nextInt(1000);
        while (values.contains(identifier)) {
            identifier = RandomHelper.current().nextInt(1000);
        }
        secrets.put(id, identifier);
    }

    public void setSecret(String id, Integer identifier) {
        id = id.replace("extra1", "");
        id = id.replace("extra2", "");
        secrets.put(id, identifier);
    }

    public void removeSecret(Integer identifier) {
        String idToRemove = "";
        for (Map.Entry<String, Integer> so : secrets.entrySet()) {
            if (so.getValue().equals(identifier)) {
                idToRemove = so.getKey();
                break;
            }
        }
        if (secrets.remove(idToRemove) != null) {
            KnownCardsService.recordCardLeftHand(this, KnownCardType.SECRET_OBJECTIVE);
        }
    }

    public SecretObjectiveModel getSecret(Integer identifier) {
        String idToRemove = "";
        for (Map.Entry<String, Integer> so : secrets.entrySet()) {
            if (so.getValue().equals(identifier)) {
                idToRemove = so.getKey();
                break;
            }
        }
        idToRemove = idToRemove.replace("extra1", "");
        idToRemove = idToRemove.replace("extra2", "");
        return Mapper.getSecretObjective(idToRemove);
    }

    @NotNull
    public Map<String, Integer> getSecretsUnscored() {
        Map<String, Integer> secretsUnscored = new HashMap<>();
        for (Map.Entry<String, Integer> secret : secrets.entrySet()) {
            String id = secret.getKey();
            id = id.replace("extra1", "");
            id = id.replace("extra2", "");
            if (!secretsScored.containsKey(id)) {
                secretsUnscored.put(id, secret.getValue());
            }
        }
        return secretsUnscored;
    }

    public void setSecretScored(String id) {
        Collection<Integer> values = secretsScored.values();
        List<Integer> allIDs = game.getPlayers().values().stream()
                .flatMap(player -> player.secretsScored.values().stream())
                .toList();
        int identifier = RandomHelper.current().nextInt(1000);
        while (values.contains(identifier) || allIDs.contains(identifier)) {
            identifier = RandomHelper.current().nextInt(1000);
        }
        id = id.replace("extra1", "");
        id = id.replace("extra2", "");
        secretsScored.put(id, identifier);
    }

    public void setSecretScored(String id, Integer identifier) {
        id = id.replace("extra1", "");
        id = id.replace("extra2", "");
        secretsScored.put(id, identifier);
    }

    public void removeSecretScored(Integer identifier) {
        String idToRemove = "";
        for (Map.Entry<String, Integer> so : secretsScored.entrySet()) {
            if (so.getValue().equals(identifier)) {
                idToRemove = so.getKey();
                break;
            }
        }
        secretsScored.remove(idToRemove);
    }

    public boolean enoughFragsForRelic() {
        updateFragments();
        int haz = getHrf();
        int ind = getIrf();
        int cult = getCrf();
        int frontier = getUrf();
        boolean blackMarket = hasAbility("fabrication") || promissoryNotes.containsKey("bmf");
        boolean exploration = game.isAgeOfExplorationMode();

        int targetToHit = 3;
        if (exploration || blackMarket) targetToHit = 2;

        int mostSingleType = frontier + Math.max(Math.max(haz, ind), cult);
        if (exploration && blackMarket) mostSingleType = haz + ind + cult + frontier;

        return mostSingleType >= targetToHit;
    }

    public int getNumberOfBluePrints() {
        int count = 0;
        if (hasAbility("ancient_blueprints")) {
            if (isHasFoundCulFrag()) count++;
            if (isHasFoundHazFrag()) count++;
            if (isHasFoundIndFrag()) count++;
            if (isHasFoundUnkFrag()) count++;
        }
        return count;
    }

    @Override
    public void setFragments(List<String> fragmentList) {
        super.setFragments(fragmentList);
        updateFragments();
    }

    public void addFragment(String fragmentID) {
        getFragments().add(fragmentID);
        updateFragments();
    }

    public void removeFragment(String fragmentID) {
        getFragments().remove(fragmentID);
        updateFragments();
    }

    private void updateFragments() {
        setCrf(0);
        setIrf(0);
        setHrf(0);
        setUrf(0);
        for (String cardID : getFragments()) {
            String color = Mapper.getExplore(cardID).getType().toLowerCase();
            int firstTime = 0;
            switch (color) {
                case Constants.CULTURAL -> {
                    setCrf(getCrf() + 1);
                    if (!isHasFoundCulFrag()) {
                        setHasFoundCulFrag(true);
                        firstTime++;
                    }
                }
                case Constants.INDUSTRIAL -> {
                    setIrf(getIrf() + 1);
                    if (!isHasFoundIndFrag()) {
                        setHasFoundIndFrag(true);
                        firstTime++;
                    }
                }
                case Constants.HAZARDOUS -> {
                    setHrf(getHrf() + 1);
                    if (!isHasFoundHazFrag()) {
                        setHasFoundHazFrag(true);
                        firstTime++;
                    }
                }
                case Constants.FRONTIER -> {
                    setUrf(getUrf() + 1);
                    if (!isHasFoundUnkFrag()) {
                        setHasFoundUnkFrag(true);
                        firstTime++;
                    }
                }
            }
            if (firstTime > 0) {
                CommanderUnlockCheckService.checkPlayer(this, "bentor");
                if (hasUnit("bentor_mech")) {
                    int mechsRemain = 4 - ButtonHelper.getNumberOfUnitsOnTheBoard(game, this, "mech", true);
                    List<Button> buttons = new ArrayList<>(
                            Helper.getPlanetPlaceUnitButtons(this, game, "mech", "placeOneNDone_skipbuild"));
                    String message = getRepresentation()
                            + " due to your mech deploy ability, you may now place a mech on a planet you control.";
                    for (int i = 0; i < firstTime && i < mechsRemain; i++) {
                        MessageHelper.sendMessageToChannelWithButtons(getCorrectChannel(), message, buttons);
                    }
                }
            }
        }
    }

    @Override
    public int getCommoditiesTotal() {
        if (getCommoditiesBase() == 0) {
            if (getFaction().contains("franken")) {
                if (getCommoditiesTotal(true) - getCommoditiesBonus() > 0) {
                    setCommoditiesBase(getCommoditiesTotal(true) - getCommoditiesBonus());
                }
            } else {
                FactionModel setupInfo = getFactionSetupInfo();
                if (setupInfo != null) {
                    setCommoditiesBase(setupInfo.getCommodities());
                } else {
                    setCommoditiesBase(0);
                }
            }
        }

        int commodityValue = getCommoditiesBase();
        if (hasAbility("harmony") && getStarbalanceCounter() != getSteelbalanceCounter()) {
            return commodityValue = 2 + getCommoditiesBonus();
        }

        return commodityValue + getCommoditiesBonus();
    }

    public int getCommoditiesBonus() {
        int bonus = 0;
        if (getAbilities().contains("policy_the_economy_exploit")) {
            bonus += 2 - getCommoditiesBase();
        }
        if (ButtonHelper.isLawInPlay(game, "absol_equality")) {
            bonus = 3 - getCommoditiesBase();
        }
        if (MonumentsAgendaService.hasMinisterOfCultureBonus(game, this)) {
            bonus += 2;
        }
        if (game.playerHasLeaderUnlockedOrAlliance(this, "bentorcommander")) {
            bonus++;
        }
        if (hasTech("tf-corporateimperialism")) {
            bonus += 4;
        }
        if (ButtonHelper.isLawInPlay(game, "privateequity")) {
            try {
                bonus += Integer.parseInt(game.getStoredValue("theodisiPrivateEquity"));
            } catch (NumberFormatException ignored) {
            }
        }

        if (hasAbility("necrophage")) {
            bonus += ButtonHelper.getNumberOfUnitsOnTheBoard(
                    game, Mapper.getUnitKey(AliasHandler.resolveUnit("spacedock"), getColor()));
        }
        if (getRelics().contains("dynamiscore") || getRelics().contains("absol_dynamiscore")) {
            bonus += 2;
        }
        for (String planet : getPlanets()) {
            bonus += IxthLegendaryButtonHandler.getCommoditiesModifier(planet);
            if (Mapper.getPlanet(planet) != null
                    && (Mapper.getPlanet(planet).isSpaceStation()
                            || (game.getUnitHolderFromPlanet(planet) != null
                                    && game.getUnitHolderFromPlanet(planet).isSpaceStation(game)))) {
                bonus++;
            }
        }
        if (hasTech("thkairng")) {
            Set<String> controlledTraits = new HashSet<>();
            for (String planetName : getPlanets()) {
                Planet planet = game.getUnitHolderFromPlanet(planetName);
                if (planet == null) {
                    continue;
                }

                for (String trait : planet.getPlanetTypes()) {
                    if (!planet.isHomePlanet(game)
                            && (Constants.CULTURAL.equals(trait)
                                    || Constants.HAZARDOUS.equals(trait)
                                    || Constants.INDUSTRIAL.equals(trait))) {
                        controlledTraits.add(trait);
                    }
                }
            }
            bonus += controlledTraits.size();
        }
        if (game.isFacilitiesMode()) {
            for (String planet : getPlanets()) {
                UnitHolder unitHolder = game.getUnitHolderFromPlanet(planet);
                if (unitHolder != null) {
                    for (String token : unitHolder.getTokenList()) {
                        if (token.contains("facility")) {
                            if (token.contains("logistics")) {
                                bonus++;
                            }
                        }
                    }
                }
            }
        }
        if (MonumentsDSButtonHandler.hasVaylerianMonumentCommodityBonus(game, this)) {
            bonus++;
        }
        if (hasAbility("rhizomatic_dormant")) {
            bonus++;
        }
        if (hasAbility("rhizomatic_active")) {
            bonus += 2;
        }
        bonus += ThirtyKRelicHooks.commodityBonus(game, this);

        return bonus;
    }

    public int getCommoditiesTotal(boolean old) {
        return commoditiesTotal;
    }

    public void addRelic(String relicID) {
        if (!getRelics().contains(relicID) || Constants.ENIGMATIC_DEVICE.equals(relicID)) {
            getRelics().add(relicID);
        }
    }

    public void removeRelic(String relicID) {
        if ("thetriad".equals(relicID)) {
            removePlanet("triad");
        }
        getRelics().remove(relicID);
    }

    public void addExhaustedRelic(String relicID) {
        if (getRelics().contains(relicID)) {
            getExhaustedRelics().add(relicID);
        }
    }

    public void removeExhaustedRelic(String relicID) {
        getExhaustedRelics().remove(relicID);
    }

    public Member getMember() {
        Game game = this.game;
        if (game == null) return null;
        Guild guild = game.getGuild();
        if (guild == null) return null;
        return guild.getMemberById(getUserID());
    }

    public User getUser() {
        return getUser(getUserID());
    }

    private static User getUser(String userId) {
        // TODO: This is to handle JDA being null during tests. We should think of a cleaner solution.
        return JdaService.jda == null ? null : JdaService.jda.getUserById(userId);
    }

    @Override
    public String getStatsTrackedUserName() {
        User statsTrackedUser = getUser(getStatsTrackedUserID());
        if (statsTrackedUser != null) {
            setStatsTrackedUserName(statsTrackedUser.getName());
        }
        return super.getStatsTrackedUserName();
    }

    @Override
    public String getUserName() {
        User userById = getUser();
        if (userById == null) return super.getUserName();

        Member member = getMember();
        if (member == null) {
            member = JdaService.guildPrimary.getMemberById(getUserID());
        }

        if (member != null) {
            setUserName(member.getEffectiveName());
        } else {
            setUserName(userById.getName());
        }

        return super.getUserName();
    }

    public FactionModel getFactionModel() {
        return Mapper.getFaction(getFaction());
    }

    public void setFaction(Game game, String faction) {
        setFaction(faction);
        initLeaders();
        initAbilities(game);
    }

    /**
     * @return [FactionEmoji][PlayerPing][ColorEmoji][ColorName] or for Fog of War: [ColorEmoji][ColorName]
     */
    public String getRepresentation() {
        return getRepresentation(false, true);
    }

    /**
     * @return [FactionEmoji][PlayerPing][ColorEmoji][ColorName] even in Fog of War (will reveal faction/name)
     */
    public String getRepresentationUnfogged() {
        return getRepresentation(true, true);
    }

    /**
     * @return [FactionEmoji][PlayerName][ColorEmoji][ColorName] or for Fog of War: [ColorEmoji][ColorName] - won't ping player
     */
    public String getRepresentationNoPing() {
        return getRepresentation(false, false);
    }

    /**
     * @return [FactionEmoji][PlayerName][ColorEmoji][ColorName] even in Fog of War (will reveal faction/name) - won't ping player
     */
    public String getRepresentationUnfoggedNoPing() {
        return getRepresentation(true, false);
    }

    public String getRepresentation(boolean overrideFow, boolean ping) {
        return getRepresentation(overrideFow, ping, false);
    }

    public String getRepresentation(boolean overrideFow, boolean ping, boolean noColor) {
        return getRepresentation(overrideFow, ping, noColor, false);
    }

    public String getRepresentation(boolean overrideFow, boolean ping, boolean noColor, boolean noFactionIcon) {
        Game game = this.game;
        boolean privateGame = FoWHelper.isPrivateGame(game);
        if (privateGame && !overrideFow) {
            return getColorEmojiWithName();
        }

        if (game != null && game.isCommunityMode()) {
            Role roleForCommunity = getRoleForCommunity();
            if (roleForCommunity == null && ping) {
                roleForCommunity = MegagameFactionRoles.roleOf(game, this);
            }
            if (roleForCommunity == null && !getTeamMateIDs().isEmpty()) {
                StringBuilder sb = new StringBuilder((noFactionIcon ? "" : getFactionEmoji()));
                for (String userID : getTeamMateIDs()) {
                    User userById = JdaService.jda.getUserById(userID);
                    if (userById == null) {
                        continue;
                    }
                    if (ping) {
                        sb.append(' ').append(userById.getAsMention());
                    }
                }
                if (getColor() != null && !"null".equals(getColor()) && !noColor) {
                    sb.append(' ').append(getColorEmojiWithName());
                }
                return sb.toString();
            } else if (roleForCommunity != null) {
                if (ping) {
                    return (noFactionIcon ? "" : getFactionEmoji() + " ") + roleForCommunity.getAsMention() + " "
                            + getColorEmojiWithName();
                } else {
                    return (noFactionIcon ? "" : getFactionEmoji() + " ") + roleForCommunity.getName() + " "
                            + getColorEmojiWithName();
                }
            } else {
                return (noFactionIcon ? "" : getFactionEmoji() + " ") + getColorEmojiWithName();
            }
        }

        // DEFAULT REPRESENTATION
        StringBuilder sb = new StringBuilder(getFactionEmoji());
        if (noFactionIcon) {
            sb = new StringBuilder();
        }
        if (isBotPlayer()) {
            sb.append("Bot Player");
        } else {
            if (ping) {
                sb.append(getPing());
            } else {
                sb.append(getUserName());
            }
        }
        if (getColor() != null && !"null".equals(getColor()) && !noColor) {
            sb.append(' ').append(getColorEmojiWithName());
        }
        return sb.toString();
    }

    public String getPing() {
        User userById = getUser();
        if (userById == null) return "";

        StringBuilder sb = new StringBuilder(userById.getAsMention());
        switch (getUserID()) {
            case Constants.bortId -> sb.append(" ").append(MiscEmojis.BortWindow);
            case Constants.tspId -> sb.append(" ").append(MiscEmojis.SpoonAbides);
            case Constants.jazzId -> sb.append(" ").append(MiscEmojis.Scout);
            case Constants.andcatId -> sb.append(" ").append(MiscEmojis.BongoMahact);
        }
        return sb.toString();
    }

    @NotNull
    public String getFactionEmoji() {
        String emoji = normalizeCustomFactionEmoji();
        if (emoji == null && getFactionModel() != null) {
            emoji = getFactionModel().getFactionEmoji();
        }
        return emoji != null
                ? emoji
                : FactionEmojis.getFactionIcon(getFaction()).toString();
    }

    public void normalizeFactionEmoji() {
        normalizeCustomFactionEmoji();
    }

    @Nullable
    private String normalizeCustomFactionEmoji() {
        String emoji = super.getFactionEmoji();
        if (StringUtils.isBlank(emoji) || "null".equals(emoji)) {
            return null;
        }

        Emoji parsedEmoji = Emoji.fromFormatted(emoji);
        if (parsedEmoji instanceof CustomEmoji customEmoji) {
            TI4Emoji replacement = TI4Emoji.findEmojiFromJustName(customEmoji.getName());
            if (replacement != null) {
                emoji = replacement.emojiString();
                setFactionEmoji(emoji);
                return emoji;
            }
            if (isInaccessibleCustomEmoji(customEmoji)) {
                setFactionEmoji(null);
                notifyCustomFactionEmojiWasReset(customEmoji);
                return null;
            }
            return emoji;
        }

        if (parsedEmoji instanceof UnicodeEmoji && emoji.codePoints().anyMatch(codepoint -> codepoint > 0x7F)) {
            return emoji;
        }

        setFactionEmoji(null);
        return null;
    }

    private static boolean isInaccessibleCustomEmoji(CustomEmoji emoji) {
        if (JdaService.testingMode || JdaService.jda == null) return false;
        return !ApplicationEmojiService.isValidAppEmoji(emoji) && JdaService.jda.getEmojiById(emoji.getId()) == null;
    }

    private void notifyCustomFactionEmojiWasReset(CustomEmoji oldEmoji) {
        if (game == null) return;
        MessageHelper.sendMessageToChannel(
                getCorrectChannel(),
                getRepresentationUnfogged() + " your custom faction icon `:" + oldEmoji.getName()
                        + ":` is from a server the bot no longer has access to, so it has been reset to the default."
                        + " You may pick a new one with `/franken set_faction_icon`.");
    }

    public String fogSafeEmoji() {
        if (game != null && game.isFowMode())
            return ColorEmojis.getColorEmoji(getColor()).toString();
        return getFactionEmoji();
    }

    public String getFactionEmojiOrColor() {
        if (game.isFowMode() || FoWHelper.isPrivateGame(game)) {
            return getColorEmojiWithName();
        }
        return getFactionEmoji();
    }

    public String getFactionNameOrColor() {
        if (game.isFowMode() || FoWHelper.isPrivateGame(game)) {
            return StringUtils.capitalize(getLocalizedColorName());
        }
        return Mapper.getFaction(getFaction()).getFactionName();
    }

    public String getColorIfCanSeeStats(Player viewingPlayer) {
        if (game.isFowMode() && !FoWHelper.canSeeStatsOfPlayer(game, this, viewingPlayer)) {
            return "???";
        }
        return getLocalizedColorName();
    }

    public String getFactionEmojiRaw() {
        return super.getFactionEmoji();
    }

    public boolean hasCustomFactionEmoji() {
        String factionEmoji = getFactionEmoji();
        return StringUtils.isNotBlank(factionEmoji)
                && !"null".equals(factionEmoji)
                && isFactionEmojiDifferentFromWhatIsOnModel();
    }

    private boolean isFactionEmojiDifferentFromWhatIsOnModel() {
        FactionModel factionModel = getFactionModel();
        return factionModel != null && !getFactionEmoji().equalsIgnoreCase(factionModel.getFactionEmoji());
    }

    private void initAbilities(Game game) {
        Set<String> abilities = new HashSet<>();
        for (String ability : getFactionStartingAbilities()) {
            AbilityModel model = Mapper.getAbilityOrReplacement(ability, game);
            if (model != null) {
                abilities.add(model.getAlias());
            }
        }
        setAbilities(abilities);

        if (hasAbility("cunning")) {
            List<GenericCardModel> allTraps = new ArrayList<>(Mapper.getTraps().values());
            allTraps.forEach(trap -> setTrapCard(trap.getAlias()));
        }
        if (hasAbility("puppetsoftheblade") && !game.isFrankenGame()) {
            List<GenericCardModel> allPlots = new ArrayList<>(Mapper.getPlots().values())
                    .stream()
                            .filter(p -> !p.getAlias().startsWith("mutated"))
                            .filter(p -> p.getHomebrewReplacesID().isEmpty())
                            .toList();
            allPlots.forEach(plot -> setPlotCard(plot.getAlias()));
        }
    }

    public FactionModel getFactionSetupInfo() {
        if (getFaction() == null || "null".equals(getFaction()) || "keleres".equals(getFaction())) return null;
        FactionModel factionSetupInfo = Mapper.getFaction(getFaction());
        if (factionSetupInfo == null) {
            BotLogger.warning(new LogOrigin(this), "Could not get faction setup info for: " + getFaction());
            return null;
        }
        return factionSetupInfo;
    }

    private List<String> getFactionStartingAbilities() {
        FactionModel factionSetupInfo = getFactionSetupInfo();
        if (factionSetupInfo == null) return new ArrayList<>();
        return new ArrayList<>(factionSetupInfo.getAbilities());
    }

    private List<String> getFactionStartingLeaders() {
        FactionModel factionSetupInfo = getFactionSetupInfo();
        if (factionSetupInfo == null) return new ArrayList<>();
        return new ArrayList<>(factionSetupInfo.getLeaders());
    }

    public List<Leader> getLeadersIncludingPurged() {
        List<Leader> originalLeaders = new ArrayList<>();
        List<String> heldLeaderIDs = getLeaderIDs();
        for (String leaderID : getFactionStartingLeaders()) {
            if (LegacyComponents.isReworkedComponent(leaderID, heldLeaderIDs)) continue;
            originalLeaders.add(new Leader(leaderID));
        }
        for (String leaderID : getLeaderIDs()) {
            if (originalLeaders.stream().noneMatch(l -> l.getId().equals(leaderID))) {
                originalLeaders.add(new Leader(leaderID));
            }
        }
        return originalLeaders;
    }

    public void initLeaders() {
        leaders.clear();
        if (game != null && game.isBaseGameMode()) return;
        for (String leaderID : getFactionStartingLeaders()) {
            Leader leader = new Leader(leaderID);
            leaders.add(leader);
        }
    }

    public void initLeadersForFaction(String faction) {
        leaders.clear();
        FactionModel factionSetupInfo = Mapper.getFaction(faction);
        if (game != null && game.isBaseGameMode()) return;
        for (String leaderID : factionSetupInfo.getLeaders()) {
            Leader leader = new Leader(leaderID);
            leaders.add(leader);
        }
    }

    @Nullable
    public Leader unsafeGetLeader(String leaderIdOrType) {
        return getLeader(leaderIdOrType).orElse(null);
    }

    public Optional<Leader> getLeader(String leaderIdOrType) {
        Optional<Leader> leader = getLeaderByID(leaderIdOrType);
        if (leader.isEmpty()) {
            leader = getLeaderByType(leaderIdOrType);
        }
        return leader;
    }

    public boolean isAFK() {
        return AFKService.userIsAFK(getUserID());
    }

    /**
     * Gets a readied leader with the specified ID.
     * If none is found, gets a suitable alternative instead.
     * If no suitable alternative is found either, returns an empty Optional
     * (For example, a suitable alternative could be a yssaril agent
     * or an exhausted leader with the specified ID.)
     * @param leaderId ID (Alias) of the leader to search for
     * @return The found leader with that ID (or suitable alternative)
     */
    public Optional<Leader> getLeaderByIdPreferReadied(String leaderId) {
        Leader exhaustedFallbackLeader = null;
        for (Leader leader : leaders) {
            if (leader.getId().equalsIgnoreCase(leaderId)) {
                if (!leader.isExhausted()) {
                    return Optional.of(leader);
                }
                if (exhaustedFallbackLeader == null) {
                    exhaustedFallbackLeader = leader;
                }
            }
        }

        if (leaderId.contains("keleresagent")
                && game.getStoredValue("keleresAgentTarget").equalsIgnoreCase(getFaction())) {
            // Return Dummy agent so that the Optional has some readied agent
            return Optional.of(new Leader("keleresagent", "agent"));
        }
        if (leaderId.contains("agent")) {
            Optional<Leader> externalAgent = getExternalAgent(leaderId);
            if (externalAgent.isPresent()) {
                Leader leader = externalAgent.get();
                if (!leader.isExhausted()) {
                    return Optional.of(leader);
                }
                if (exhaustedFallbackLeader == null) {
                    exhaustedFallbackLeader = leader;
                }
            }
        }

        return Optional.ofNullable(exhaustedFallbackLeader);
    }

    // public boolean hasUnexhaustedLeader(String leaderId) {
    //     return getLeaderByIdPreferReadied(leaderId)
    //             .filter(Predicate.not(Leader::isExhausted))
    //             .isPresent();
    // }

    public boolean hasUnexhaustedLeader(String leaderId) {
        if (hasLeader(leaderId)) {
            return !getLeaderByID(leaderId).map(Leader::isExhausted).orElse(true);
        } else {
            if (leaderId.contains("keleresagent")
                    && game.getStoredValue("keleresAgentTarget").equalsIgnoreCase(getFaction())) {
                return true;
            }
            return getExternalAgent(leaderId)
                    .map(leader -> !leader.isExhausted())
                    .orElse(false);
        }
    }

    public Optional<Leader> getLeaderByType(String leaderType) {
        for (Leader leader : leaders) {
            if (leader.getType().equals(leaderType)) {
                return Optional.of(leader);
            }
        }
        return Optional.empty();
    }

    public Optional<Leader> getLeaderByID(String leaderID) {
        Optional<Leader> leader = getDirectLeaderByID(leaderID);
        return leader.isPresent() ? leader : getExternalAgent(leaderID);
    }

    public List<String> getLeaderIDs() {
        return leaders.stream().map(Leader::getId).toList();
    }

    /**
     * @param leaderID
     * @return whether a player has access to this leader, typically by way of
     *         Yssaril Agent
     */
    public boolean hasExternalAccessToLeader(String leaderID) {
        if (!hasLeader(leaderID) && leaderID.contains("agent") && hasLeader("yssarilagent")) {
            return game.isLeaderInGame(leaderID);
        }
        return !hasLeader(leaderID)
                && leaderID.contains("agent")
                && hasLeader("yssarilagent_br")
                && game.getRealPlayersExcludingThis(this).stream()
                        .anyMatch(player -> player.hasLeader(leaderID)
                                && player.getDirectLeaderByID(leaderID)
                                        .map(Leader::isExhausted)
                                        .orElse(false));
    }

    private Optional<Leader> getDirectLeaderByID(String leaderID) {
        return leaders.stream()
                .filter(leader -> leader.getId().equalsIgnoreCase(leaderID))
                .findFirst();
    }

    private Optional<Leader> getExternalAgent(String leaderID) {
        if (!leaderID.contains("agent") || !hasExternalAccessToLeader(leaderID)) {
            return Optional.empty();
        }
        Optional<Leader> yssarilAgent = getDirectLeaderByID("yssarilagent");
        return yssarilAgent.isPresent() ? yssarilAgent : getDirectLeaderByID("yssarilagent_br");
    }

    public boolean hasLeader(String leaderID) {
        return getLeaderIDs().contains(leaderID);
    }

    public boolean hasLeaderUnlocked(String leaderID) {
        return hasLeader(leaderID) && !getLeader(leaderID).map(Leader::isLocked).orElse(true);
    }

    public void setLeaders(List<Leader> leaders) {
        leaders.sort(Leader.sortByType());
        this.leaders = leaders;
    }

    public boolean removeLeader(String leaderID) {
        Leader leaderToPurge = null;
        for (Leader leader : leaders) {
            if (leader.getId().equals(leaderID)) {
                leaderToPurge = leader;
                break;
            }
        }
        if (leaderToPurge == null) {
            return false;
        }
        return leaders.remove(leaderToPurge);
    }

    public boolean removeLeader(Leader leader) {
        return leaders.remove(leader);
    }

    public void addLeader(String leaderID) {
        if (leaderID != null && !getLeaderIDs().contains(leaderID) && !leaderID.isEmpty()) {
            Leader leader = new Leader(leaderID);
            leaders.add(leader);
        }
    }

    public void addLeader(Leader leader) {
        if (!getLeaderIDs().contains(leader.getId())) {
            leaders.add(leader);
        }
    }

    @Override
    public String getColor() {
        String color = super.getColor();
        return (color != null && !"null".equals(color)) ? Mapper.getColorName(color) : "null";
    }

    @Override
    public void setColor(String color) {
        super.setColor(Mapper.getColorName(color));
    }

    public String getColorID() {
        String color = getColor();
        return (color != null && !"null".equals(color)) ? Mapper.getColorID(color) : "null";
    }

    public String getColorDisplayName() {
        ColorModel color = Mapper.getColor(getColor());
        return color == null ? "null" : color.localizedDisplayName(Lang.of(this));
    }

    public String getLocalizedColorName() {
        ColorModel color = Mapper.getColor(getColor());
        return color == null ? getColor() : color.localizedName(Lang.of(this));
    }

    public String getColorEmojiWithName() {
        return ColorEmojis.getColorEmojiWithName(getColor(), Lang.of(this));
    }

    public void addAllianceMember(String color) {
        if (!"null".equals(color)) {
            setAllianceMembers(getAllianceMembers() + color);
        }
    }

    public void removeAllianceMember(String color) {
        if (!"null".equals(color)) {
            setAllianceMembers(getAllianceMembers().replace(color, ""));
        }
    }

    public void initPNs() {
        if (game != null
                && getColor() != null
                && getFaction() != null
                && Mapper.isValidColor(getColor())
                && Mapper.isValidFaction(getFaction())) {
            promissoryNotes.clear();
            List<String> promissoryNotes = Mapper.getColorPromissoryNoteIDs(
                    game, getColor()); // TODO: switch this to an explicit game.getPNSet() DeckModel
            for (String promissoryNote : promissoryNotes) {
                if (promissoryNote.endsWith("_an") && hasAbility("hubris")) {
                    continue;
                }
                if ("blood_pact".equalsIgnoreCase(promissoryNote) && !hasAbility("dark_whispers")) {
                    continue;
                }
                if (promissoryNote.endsWith("_sftt") && hasAbility("enlightenment")) {
                    continue;
                }
                setPromissoryNote(promissoryNote);
            }
        }
    }

    public String getCCRepresentation() {
        return getTacticalCC() + "/" + getFleetCC() + "/" + getStrategicCC();
    }

    @Override
    public void setTacticalCC(int tacticalCC) {
        if (tacticalCC >= 0) super.setTacticalCC(SanityLimits.cap(tacticalCC, SanityLimits.COMMAND_TOKENS_PER_POOL));
    }

    @Override
    public void setFleetCC(int fleetCC) {
        if (fleetCC >= 0) super.setFleetCC(SanityLimits.cap(fleetCC, SanityLimits.COMMAND_TOKENS_PER_POOL));
    }

    @Override
    public void setStasisInfantry(int stasisInfantry) {
        super.setStasisInfantry(SanityLimits.cap(stasisInfantry, SanityLimits.STASIS_UNITS));
    }

    @Override
    public void setStasisFighters(int stasisFighters) {
        super.setStasisFighters(SanityLimits.cap(stasisFighters, SanityLimits.STASIS_UNITS));
    }

    public String gainFleetCC(int amt) {
        int i = getFleetCC();
        amt = Math.clamp(amt, -1 * i, 16 - i);
        setFleetCC(i + amt);
        return String.format("(%d->%d)", i, getFleetCC());
    }

    public int getEffectiveFleetCC() {
        return getFleetCC()
                + ((hasAbility("edict") || hasAbility("edict_y"))
                        ? getMahactCC().size()
                        : 0);
    }

    @Override
    public void setStrategicCC(int strategicCC) {
        if (strategicCC >= 0) super.setStrategicCC(SanityLimits.cap(strategicCC, SanityLimits.COMMAND_TOKENS_PER_POOL));
    }

    public double getExpectedHits() {
        return getExpectedHitsTimes10() / 10.0;
    }

    public int getPublicVictoryPoints(boolean countCustoms) {
        Game game = this.game;
        Map<String, List<String>> scoredPOs = game.getScoredPublicObjectives();
        int vpCount = 0;
        for (Entry<String, List<String>> scoredPOEntry : scoredPOs.entrySet()) {
            if (scoredPOEntry.getValue().contains(getUserID())) {
                String poID = scoredPOEntry.getKey();
                try {
                    PublicObjectiveModel po = Mapper.getPublicObjective(poID);
                    if (po != null) { // IS A PO
                        vpCount += po.getPoints();
                    } else { // IS A CUSTOM PO
                        if (countCustoms) {
                            int frequency = Collections.frequency(scoredPOEntry.getValue(), getUserID());
                            int poValue = game.getCustomPublicVP().getOrDefault(poID, 0);
                            vpCount += poValue * frequency;
                        }
                    }
                } catch (Exception e) {
                    BotLogger.error(
                            "`Player.getPublicVictoryPoints   map=" + game.getName() + "  player=" + getUserName()
                                    + "` - error finding value of `PO_ID=" + poID,
                            e);
                }
            }
        }

        return vpCount;
    }

    public int getSecretVictoryPoints() {
        Map<String, Integer> scoredSecrets = secretsScored;
        for (String id : game.getSoToPoList()) {
            scoredSecrets.remove(id);
        }
        return scoredSecrets.size();
    }

    public int getSupportForTheThroneVictoryPoints() {
        List<String> promissoryNotesInPlayArea = getPromissoryNotesInPlayArea();
        int vpCount = 0;
        for (String id : promissoryNotesInPlayArea) {
            if (givesSupportForTheThroneVictoryPoint(id)) {
                vpCount++;
            }
        }
        return vpCount;
    }

    public boolean givesSupportForTheThroneVictoryPoint(String promissoryNoteId) {
        if (promissoryNoteId == null || !promissoryNoteId.endsWith("_sftt")) {
            return false;
        }
        return !promissoryNoteId.endsWith("_br_sftt") || getPromissoryNotes().containsKey(getColor() + "_br_sftt");
    }

    public int getTotalVictoryPoints() {
        return getPublicVictoryPoints(true) + getSecretVictoryPoints() + getSupportForTheThroneVictoryPoints();
    }

    @Override
    public void setTg(int tg) {
        super.setTg(SanityLimits.cap(tg, SanityLimits.TRADE_GOODS));
    }

    public String gainTG(int count) {
        int before = getTg();
        setTg(SanityLimits.cappedSum(before, count, SanityLimits.TRADE_GOODS));
        return "(" + before + " -> " + getTg() + ")";
    }

    public String gainTG(int count, boolean checkForPillage) {
        String message = gainTG(count);
        if (checkForPillage) {
            ButtonHelperAbilities.pillageCheck(this, game);
        }
        return message;
    }

    public void addFollowedSC(Integer sc) {
        getFollowedSCs().add(sc);
    }

    public void addFollowedSC(Integer sc, GenericInteractionCreateEvent event) {
        addFollowedSC(sc, event, true);
    }

    public void addFollowedSC(Integer sc, GenericInteractionCreateEvent event, boolean editSCFollow) {
        Game game = this.game;

        getFollowedSCs().add(sc);
        if (game != null) {
            if (editSCFollow) {
                BloomAbilityHandler.offerSporefall(game, this, sc);
                ThurvialiAbilityHandler.offerCelestialEnvoys(game, this, sc);
                XyrixBreakthroughHandler.resolveSecondaryOfAnotherPlayersStrategyCard(game, this, sc);
            }
        }
        if (editSCFollow) {
            game.setStoredValue(
                    "followedSC" + sc + "_" + game.getRound(),
                    game.getStoredValue("followedSC" + sc + "_" + game.getRound()) + "_" + getFaction());
            GameMessage gameMessage = GameMessageManager.getOne(
                            game.getName(), GameMessageType.STRATEGY_FOLLOW, game.getRound() + "_" + sc)
                    .orElse(null);
            if (gameMessage != null) {
                ThreadChannel chan = ButtonHelper.getStratThreadForSc(game, sc);
                if (chan != null) {
                    String followSummary = PlayStrategyCardService.getSCFollowSummary(game, sc, true);
                    chan.retrieveMessageById(gameMessage.messageId())
                            .queue(mainMessage ->
                                    mainMessage.editMessage(followSummary).queue());
                }
            }
        }
        if (game != null) {
            StrategyCardCompletionService.completeIfEveryoneFollowed(game, sc);
        }
        if (game != null && game.getActivePlayer() != null) {

            if (game.isTwilightsFallMode() && (sc == 2 || sc == 6 || sc == 7)) {
                Player holder = null;
                for (Player p2 : game.getRealPlayers()) {
                    if (!p2.hasFollowedSC(sc)) {
                        return;
                    }
                    if (p2.getSCs().contains(sc)) {
                        holder = p2;
                    }
                }
                MessageHelper.sendMessageToChannel(
                        holder.getCorrectChannel(),
                        Msg.of("common.twilightsFall.splice.allReacted")
                                .withPlayer(holder)
                                .with("card", Helper.getSCName(sc, game))
                                .build(game));
                if (holder.isNpc()) {
                    ButtonHelperTwilightsFall.startSplice(game, holder, "startSplice_" + sc, null);
                }
            }
            if (game.getStoredValue("endTurnWhenSCFinished")
                    .equalsIgnoreCase(sc + game.getActivePlayer().getFaction())) {
                for (Player p2 : game.getRealPlayers()) {
                    if (!p2.hasFollowedSC(sc)) {
                        return;
                    }
                }
                game.setStoredValue("endTurnWhenSCFinished", "");
                Player p2 = game.getActivePlayer();
                EndTurnService.endTurnAndUpdateMap(event, game, p2);
            }
            if (game.getStoredValue("fleetLogWhenSCFinished")
                    .equalsIgnoreCase(sc + game.getActivePlayer().getFaction())) {
                for (Player p2 : game.getRealPlayers()) {
                    if (!p2.hasFollowedSC(sc)) {
                        return;
                    }
                }
                game.setStoredValue("fleetLogWhenSCFinished", "");
                Player p2 = game.getActivePlayer();
                String message = Msg.of("faction.visionariaSelect.endOrAct")
                        .withPlayer(p2)
                        .build(game);
                List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(p2, game, true, event);
                MessageHelper.sendMessageToChannelWithButtons(p2.getCorrectChannel(), message, systemButtons);
            }
        }
    }

    public void removeFollowedSC(Integer sc) {
        getFollowedSCs().remove(sc);
    }

    public boolean hasFollowedSC(int sc) {
        return getFollowedSCs().contains(sc);
    }

    public void clearFollowedSCs() {
        getFollowedSCs().clear();
    }

    public int getAcCount() {
        return actionCards.size();
    }

    public int getPnCount() {
        return (promissoryNotes.size() - getPromissoryNotesInPlayArea().size());
    }

    public int getSo() {
        return secrets.size();
    }

    public int getSoScored() {
        return secretsScored.size();
    }

    public void addSC(int sc) {
        getSCs().add(sc);
    }

    public void removeSC(int sc) {
        getSCs().remove(sc);
    }

    public void clearSCs() {
        getSCs().clear();
    }

    public int getLowestSC() {
        try {

            int min = 100;
            Game game = this.game;
            for (int SC : getSCs()) {
                if (SC == ButtonHelper.getKyroHeroSC(game)) {
                    min = Math.min(game.getSCList().size() + 1, min);
                } else {
                    min = Math.min(SC, min);
                }
            }
            return min;
        } catch (NoSuchElementException e) {
            return 100;
        }
    }

    @Override
    public void setCommodities(int comms) {
        int num = Math.clamp(comms, 0, getCommoditiesTotal());
        if (hasAbility("necrophage") && (getCommoditiesBonus() == 0 || getCommoditiesBase() == 0)) {
            num = Math.clamp(comms, 0, getCommoditiesBase() + 10);
        }
        if (game.isAgeOfCommerceMode() && comms > 0) {
            num = comms;
        }
        if (getCommoditiesBase() + getCommoditiesBonus() == 0) num = comms;
        super.setCommodities(SanityLimits.cap(num, SanityLimits.COMMODITIES));
    }

    public void gainCommodities(int commodities) {
        setCommodities(getCommodities() + commodities);
    }

    public String getCommoditiesRepresentation() {
        return getCommodities() + "/" + (getCommoditiesBase() + getCommoditiesBonus());
    }

    @Override
    public List<String> getTeamMateIDs() {
        if (!super.getTeamMateIDs().contains(getUserID())) {
            super.getTeamMateIDs().addFirst(getUserID()); // a few things depend on the "primary" user being here
        }
        return super.getTeamMateIDs();
    }

    @Override
    public void setTeamMateIDs(List<String> teammateIDs) {
        Set<String> nonDuplicates = new HashSet<>(teammateIDs);
        super.getTeamMateIDs().clear();
        super.getTeamMateIDs().addAll(nonDuplicates);
    }

    public void addTeamMateID(String userID) {
        getTeamMateIDs().add(userID);
    }

    public void removeTeamMateID(String userID) {
        getTeamMateIDs().remove(userID);
    }

    public List<String> getNotResearchedFactionTechs() {
        return getFactionTechs().stream()
                .filter(tech -> !hasTech(tech))
                .filter(tech -> !getPurgedTechs().contains(tech))
                .toList();
    }

    public DraftBag getDraftQueue() {
        return draftItemQueue;
    }

    public boolean hasIIHQ() {
        return hasTech("iihq") || hasUnlockedBreakthrough("keleresbt");
    }

    public boolean hasTech(String techID) {
        if (techID == null) return false;
        if ("det".equals(techID) || "amd".equals(techID)) {
            if (getTechs().contains("absol_" + techID)) {
                return true;
            }
        }
        if ("scc".equalsIgnoreCase(techID) && getTechs().contains("tf-ahl")) {
            return true;
        }
        if ("ah".equalsIgnoreCase(techID) && getTechs().contains("tf-ahl")) {
            return true;
        }
        if (getTechs().contains("tf-" + techID)) {
            return true;
        }
        return getTechs().contains(techID);
    }

    public boolean hasTechReady(String techID) {
        return hasTech(techID)
                && !getExhaustedTechs().contains(techID)
                && !getExhaustedTechs().contains("tf-" + techID);
    }

    public boolean controlsMecatol(boolean includeAlliance) {
        if (game.isOrdinianC1Mode()) {
            Player p2 = ButtonHelper.getPlayerWhoControlsCoatl(game);
            return p2 != null && p2.getFaction().equalsIgnoreCase(getFaction());
        }
        if (includeAlliance) return CollectionUtils.containsAny(getPlanetsAllianceMode(), game.mecatols());
        return CollectionUtils.containsAny(getPlanets(), game.mecatols());
    }

    public boolean isPlayerMemberOfAlliance(Player player2) {
        return getAllianceMembers().contains(player2.getFaction());
    }

    public List<String> getPlanetsAllianceMode() {
        List<String> newPlanets = new ArrayList<>(getPlanets());
        if (!"".equalsIgnoreCase(getAllianceMembers())) {
            for (Player player2 : game.getRealPlayers()) {
                if (getAllianceMembers().contains(player2.getFaction())) {
                    newPlanets.addAll(player2.getPlanets());
                }
            }
        }
        return newPlanets;
    }

    public int getNumberOfRealPlanetsAllianceMode() {
        return (int) getPlanetsAllianceMode().stream()
                .map(planet -> game.getPlanetsInfo().get(planet))
                .filter(Objects::nonNull)
                .filter(planet -> !planet.getPlanetModel().getPlanetTypes().contains(PlanetType.FAKE))
                .filter(planet -> !planet.isSpaceStation(game))
                .count();
    }

    public Set<Planet> getPlanetsForScoring(boolean secret) {
        Game game = this.game;

        // All planets the player owns count for scoring, except oceans. Oceans are fake
        Set<Planet> playerPlanets = getPlanets().stream()
                .map(planet -> game.getPlanetsInfo().get(planet))
                .filter(Objects::nonNull)
                .filter(p -> !p.getPlanetModel().getPlanetTypes().contains(PlanetType.FAKE))
                .filter(p -> !p.isSpaceStation(game))
                .collect(Collectors.toSet());

        // Current coexisting framework is really very dumb
        Set<Planet> coexistingPlanets = game.getPlanetsInfo().values().stream()
                .filter(planet -> (planet.hasGroundForces(this) || planet.hasStructures(this))
                        && !getPlanetsAllianceMode().contains(planet.getName()))
                .collect(Collectors.toSet());
        playerPlanets.addAll(coexistingPlanets);

        // firmament commander allows you to use planets in systems that contain your ships for scoring SECRET
        // OBJECTIVES
        if (secret
                && (game.playerHasLeaderUnlockedOrAlliance(this, "firmamentcommander")
                        || hasTech("tf-theburningeye"))) {
            Set<Planet> planetsUnderShips = game.getPlanetsInfo().values().stream()
                    .filter(planet -> {
                        Tile t = game.getTileFromPlanet(planet.getName());
                        return t != null
                                && t.containsPlayersUnitsWithModelCondition(this, UnitModel::getIsShip)
                                && !planet.isSpaceStation(game);
                    })
                    .collect(Collectors.toSet());
            playerPlanets.addAll(planetsUnderShips);
        }
        return playerPlanets;
    }

    public List<String> getUniquePlanets() {
        List<String> uniquePlanets = new ArrayList<>();
        for (String planet : getPlanets()) {
            if (!uniquePlanets.contains(planet)) {
                uniquePlanets.add(planet);
            }
        }

        return uniquePlanets;
    }

    public void loadDraftHand(List<String> saveString) {
        DraftBag newBag = new DraftBag();
        for (String item : saveString) {
            newBag.Contents.add(DraftItem.generateFromAlias(item));
        }
        draftHand = newBag;
    }

    public void loadCurrentDraftBag(List<String> saveString) {
        DraftBag newBag = new DraftBag();
        for (String item : saveString) {
            newBag.Contents.add(DraftItem.generateFromAlias(item));
        }
        currentDraftBag = newBag;
    }

    public void loadItemsToDraft(List<String> saveString) {
        List<DraftItem> items = new ArrayList<>();
        for (String item : saveString) {
            items.add(DraftItem.generateFromAlias(item));
        }
        draftItemQueue.Contents = items;
    }

    public void queueDraftItem(DraftItem item) {
        draftItemQueue.Contents.add(item);
    }

    public void resetDraftQueue() {
        draftItemQueue.Contents.clear();
    }

    public List<String> getReadiedPlanets() {
        List<String> planets = new ArrayList<>(getPlanets());
        planets.removeAll(getExhaustedPlanets());
        return planets;
    }

    public boolean hasRelic(String relicID) {
        return getRelics().contains(relicID);
    }

    public boolean hasRelicReady(String relicID) {
        return hasRelic(relicID) && !getExhaustedRelics().contains(relicID);
    }

    public Set<String> getTradableRelics() {
        Set<String> tradableRelics = Set.of(
                "thesilverflame",
                "silverflame",
                "economicboon",
                "naturesboon",
                "diplomaticboon",
                "cosmicboon",
                "mutagenhazardous",
                "mutagenindustrial",
                "mutagencultural",
                "mutagenfrontier",
                "culturalartifact",
                "hazardousartifact",
                "industrialartifact",
                "unknownartifact",
                "salvage_war_sun",
                "salvage_flagship",
                "salvage_dreadnought",
                "salvage_carrier",
                "salvage_cruiser",
                "salvage_destroyer",
                "ancientexcavators30k",
                "dauntingweaponsschematics30k",
                "enhancedmobilitycore30k");
        return getRelics().stream()
                .filter(Mapper::isValidRelic)
                .filter(tradableRelics::contains)
                .collect(Collectors.toSet());
    }

    public Set<String> getActualRelics() {
        return getRelics().stream()
                .filter(Mapper::isValidRelic)
                .filter(r -> !Mapper.getRelic(r).isFakeRelic())
                .collect(Collectors.toSet());
    }

    public Set<String> getFakeRelics() {
        return getRelics().stream()
                .filter(Mapper::isValidRelic)
                .filter(r -> Mapper.getRelic(r).isFakeRelic())
                .collect(Collectors.toSet());
    }

    public void clearExhaustedTechs() {
        boolean readyRelay = getExhaustedTechs().contains("ressaay");
        getExhaustedTechs().clear();
        if (readyRelay) RelayContingenciesHandler.offerPlacement(game, this);
    }

    public void clearExhaustedPlanets(boolean cleanAbilities) {
        List<String> readied = new ArrayList<>(getExhaustedPlanets());
        getExhaustedPlanets().clear();
        readied.forEach(planet -> RohdhnaBreakthroughService.setStationDamage(game, this, planet, false));
        readied.forEach(planet -> IxthLegendaryButtonHandler.onPlanetReadied(game, this, planet));
        if (cleanAbilities) {
            getExhaustedPlanetsAbilities().clear();
        }
    }

    public void clearExhaustedRelics() {
        getExhaustedRelics().clear();
    }

    public void addFactionTech(String techID) {
        if (getFactionTechs().contains(techID)) return;
        getFactionTechs().add(techID);
    }

    public boolean removeFactionTech(String techID) {
        return getFactionTechs().remove(techID);
    }

    public void addTech(String techID) {
        if (getTechs().contains(techID)) {
            KryxosMutationHandler.offerMutation(this, techID);
            return;
        }
        if (Mapper.getTech(techID) == null) {
            return;
        }
        getTechs().add(techID);
        doAdditionalThingsWhenAddingTech(techID);
        KryxosMutationHandler.offerMutation(this, techID);
    }

    public void gainCustodiaVigilia() {
        addPlanet("custodiavigilia");
        exhaustPlanet("custodiavigilia", false);

        if (getPlanets().contains(Constants.MR)) {
            Planet mecatolRex = game.getPlanetsInfo().get(Constants.MR);
            if (mecatolRex != null) {
                PlanetModel custodiaVigilia = Mapper.getPlanet("custodiavigilia");
                mecatolRex.setSpaceCannonDieCount(custodiaVigilia.getSpaceCannonDieCount());
                mecatolRex.setSpaceCannonHitsOn(custodiaVigilia.getSpaceCannonHitsOn());
            }
        }
    }

    private void removeCustodiaVigilia() {
        removePlanet("custodiavigilia");
        if (getPlanets().contains(Constants.MR)) {
            Planet mecatolRex = game.getPlanetsInfo().get(Constants.MR);
            if (mecatolRex != null) {
                mecatolRex.setSpaceCannonDieCount(0);
                mecatolRex.setSpaceCannonHitsOn(0);
            }
        }
    }

    private void doAdditionalThingsWhenAddingTech(String techID) {
        // Set ATS Armaments to 0 when adding tech (if it was removed we reset it)
        if ("dslaner".equalsIgnoreCase(techID) || "tf-dslaner".equalsIgnoreCase(techID)) {
            setAtsCount(0);
        }

        if ("tf-policies".equalsIgnoreCase(techID)) {
            addAbility("policy_the_people_connect");
            addAbility("policy_the_environment_preserve");
            addAbility("policy_the_economy_empower");
            MessageHelper.sendMessageToChannel(
                    getCorrectChannel(),
                    getRepresentationUnfogged()
                            + ", the bot has automatically set all of your Policies to the positive side, but you can flip any of them now with these buttons.");
            ButtonHelperHeroes.offerOlradinHeroFlips(this);
            ButtonHelperHeroes.offerOlradinHeroFlips(this);
            ButtonHelperHeroes.offerOlradinHeroFlips(this);
        }
        if ("tf-cunning".equalsIgnoreCase(techID)) {
            Map<String, GenericCardModel> traps = Mapper.getTraps();
            for (Map.Entry<String, GenericCardModel> entry : traps.entrySet()) {
                String key = entry.getKey();
                if (key.endsWith(Constants.LIZHO)) {
                    setTrapCard(key);
                }
            }
        }

        if ("tf-telepathic".equalsIgnoreCase(techID)) {
            game.setStoredValue("shouldntChangeTurnOrder", "true");
        }

        // Add Custodia Vigilia when researching IIHQ
        if ("iihq".equalsIgnoreCase(techID)) {
            gainCustodiaVigilia();
        }

        if ("planesplitter-firm".equalsIgnoreCase(techID) || "tf-planesplitter".equalsIgnoreCase(techID)) {
            FractureService.enterPlayOrExplain(null, game, this, null);
        }

        if ("thveylorg".equalsIgnoreCase(techID)) {
            addPlanet("innersanctum");
            refreshPlanet("innersanctum");
        }

        if ("tharcanumpmy".equalsIgnoreCase(techID)) {
            addPlanet("fabricatestation");
            refreshPlanet("fabricatestation");
        }

        // Update Owned Units when Researching a Unit Upgrade
        TechnologyModel techModel = Mapper.getTech(techID);
        if (techID == null) return;

        if (techModel.isUnitUpgrade()) {
            UnitModel unitModel = Mapper.getUnitModelByTechUpgrade(techID);
            if (unitModel != null && !FrankenUnitService.researchMatchingUnitUpgrades(this, techID)) {
                // Remove all non-faction-upgrade matching units
                String asyncId = unitModel.getAsyncId();
                List<UnitModel> unitsToRemove = getUnitsByAsyncID(asyncId).stream()
                        .filter(unit -> unit.getFaction().isEmpty()
                                || unit.getUpgradesFromUnitId().isEmpty())
                        .toList();
                for (UnitModel u : unitsToRemove) {
                    removeOwnedUnitByID(u.getId());
                }

                addOwnedUnitByID(unitModel.getId());
            }
        }
        if (techModel.isUnitUpgrade()) {
            applyBreakthroughUnitUpgrades();
        }
        if (hasUnlockedBreakthrough("arcanumbt") || hasUnlockedBreakthrough("arcanumbtback")) {
            ArcanumBreakthroughHandler.handlePowerWordWishTechGain(this, techID);
        }
    }

    // Provided because people make mistakes, also nekro exists, also weird homebrew exists
    private void doAdditionalThingsWhenRemovingTech(String techID) {
        // Remove Custodia Vigilia when un-researching IIHQ
        if (techID != null && techID.toLowerCase().contains("iihq")) {
            removeCustodiaVigilia();
        }

        // Remove inner sanctum
        if (techID != null && techID.toLowerCase().contains("thveylorg")) {
            removePlanet("innersanctum");
        }
        if (techID != null && techID.toLowerCase().contains("tharcanumpmy")) {
            removePlanet("fabricatestation");
        }

        // Update Owned Units when Researching a Unit Upgrade
        TechnologyModel techModel = Mapper.getTech(techID);
        if (techID == null || techModel == null) return;

        if (techModel.isUnitUpgrade()) {
            UnitModel unitModel = Mapper.getUnitModelByTechUpgrade(techID);
            List<TechnologyModel> relevantTechs = getTechs().stream()
                    .map(Mapper::getTech)
                    .filter(tech -> tech.getBaseUpgrade().orElse("").equals(unitModel.getBaseType()))
                    .toList();

            removeOwnedUnitByID(unitModel.getId());

            // Find another unit model to replace this lost model
            String replacementUnit = unitModel.getBaseType(); // default
            if ("warsun".equals(unitModel.getAlias())) replacementUnit = "nowarsun";
            if (relevantTechs.isEmpty() && unitModel.getBaseType() != null) {
                // No other relevant unit upgrades
                FactionModel factionSetup = getFactionSetupInfo();
                replacementUnit = factionSetup.getUnits().stream()
                        .map(Mapper::getUnit)
                        .map(UnitModel::getId)
                        .filter(id -> id.contains(unitModel.getBaseType()))
                        .findFirst()
                        .orElse(replacementUnit);
            } else if (!relevantTechs.isEmpty()) {
                // Ignore the case where there's multiple faction techs and also
                replacementUnit = relevantTechs.stream()
                        .min(TechnologyModel::sortFactionTechsFirst)
                        .map(TechnologyModel::getAlias)
                        .map(Mapper::getUnitModelByTechUpgrade)
                        .map(UnitModel::getId)
                        .orElse(replacementUnit);
            }
            addOwnedUnitByID(replacementUnit);
        }
    }

    public void exhaustTech(String tech) {
        if (!getTechs().contains(tech) || getExhaustedTechs().contains(tech)) return;

        getExhaustedTechs().add(tech);

        TheodisiMonumentsHandler.readyMagiciansRest(game, this, tech);
        AsynchronousLeviesHandler.offer(game, this);

        if (game != null && hasUnexhaustedLeader("revenantagent")) {
            RevenantAgent.offerAfterExhaustingTech(this, tech);
        }
        if (hasUnlockedBreakthrough("kolumebt")) {
            gainCommodities(1);
            MessageHelper.sendMessageToChannel(
                    getCorrectChannel(), getRepresentationNoPing() + " gained 1 commodity due to Kolume breakthrough.");
        }
    }

    public void refreshTech(String tech) {
        boolean wasExhausted = getExhaustedTechs().contains(tech);
        getExhaustedTechs().removeAll(Collections.singleton(tech));
        if (wasExhausted && "ressaay".equals(tech)) RelayContingenciesHandler.offerPlacement(game, this);
    }

    public void removeTech(String tech) {
        getExhaustedTechs().remove(tech);
        if (getTechs().remove(tech)) {
            doAdditionalThingsWhenRemovingTech(tech);
        }
    }

    public void purgeTech(String tech) {
        if (getTechs().contains(tech)) {
            removeTech(tech);
        }
        getPurgedTechs().add(tech);
    }

    public void unpurgeTech(String tech) {
        getPurgedTechs().remove(tech);
    }

    public void addPlanet(String planet) {
        if (!getPlanets().contains(planet)) {
            getPlanets().add(planet);
            Tile tile = game.getTileFromPlanet(planet);
            if (tile != null
                    && !game.getStoredValue("combatRoundTracker" + getFaction() + tile.getPosition() + planet)
                            .isEmpty()) {
                LoreService.showPlanetLore(this, game, planet, LoreService.TRIGGER.GROUND_BATTLE);
                for (Player other : game.getRealPlayers()) {
                    if (other == this) continue;
                    if (!game.getStoredValue("combatRoundTracker" + other.getFaction() + tile.getPosition() + planet)
                            .isEmpty()) {
                        LoreService.showPlanetLore(other, game, planet, LoreService.TRIGGER.GROUND_BATTLE);
                    }
                }
            }
            LoreService.showPlanetLore(this, game, planet, LoreService.TRIGGER.CONTROLLED);
        }
    }

    public void exhaustPlanet(String planet) {
        exhaustPlanet(planet, true);
    }

    public void exhaustPlanet(String planet, boolean offerSynapticGrafting) {
        if (getPlanets().contains(planet) && !getExhaustedPlanets().contains(planet)) {
            getExhaustedPlanets().add(planet);
            RohdhnaBreakthroughService.setStationDamage(game, this, planet, true);
            TheodisiMonumentsHandler.recordStabilizationBeacon(game, this, planet, offerSynapticGrafting);
            TheodisiOutpostActionCardHandler.offerOutpostEffects(game, this, planet);
            TaBreakthroughHandler.offerSafeHavensInfantry(game, this, planet);
            TheodisiMonumentsHandler.offerNewColony(game, this, planet, offerSynapticGrafting);
            TheodisiMonumentsHandler.offerFlagella(game, this, planet, offerSynapticGrafting);
            TheodisiMonumentsHandler.offerMotherOfBeasts(game, this, planet, offerSynapticGrafting);
            ThirtyKRelicHooks.onPlanetExhausted(game, this, planet);
            if ("mobilemountain".equals(planet)) {
                StonebornUnitHandler.damageMobileMountain(game, this);
            }
            IxthLegendaryButtonHandler.onPlanetExhausted(game, this, planet);
            if (getPlanets().contains(planet) && hasTech("bemigog") && hasTechReady("bemigog")) {
                MigoTechHandler.offerSynapticFeedbackLoop(this, game, planet);
            }
            Planet planetM = this.game.getPlanetsInfo().get(planet);
            if (getPlanets().contains(planet)
                    && hasAbility("harvest_green")
                    && !getExhaustedAbilities().contains("harvest_green")
                    && offerSynapticGrafting
                    && !"setup".equalsIgnoreCase(game.getPhaseOfGame())
                    && !"playersetup".equalsIgnoreCase(game.getPhaseOfGame())
                    && planetM != null
                    && !planetM.getTechSpecialities().isEmpty()) {
                MigoHarvestHandler.offerGreenHarvest(this);
            }
        }
        Game game = this.game;
        if (ButtonHelper.getUnitHolderFromPlanetName(planet, game) != null
                && game.isAbsolMode()
                && ButtonHelper.getUnitHolderFromPlanetName(planet, game)
                        .getTokenList()
                        .contains("attachment_nanoforge.png")
                && !getExhaustedPlanetsAbilities().contains(planet)) {
            List<Button> buttons = new ArrayList<>();
            SupportedLanguage lang = Lang.of(game);
            String nanoForge = Mapper.getRelic("nanoforge").localizedName(lang);
            buttons.add(Buttons.green(
                    "planetAbilityExhaust_" + planet,
                    Msg.of("common.player.nanoForge.button").with("relic", nanoForge),
                    lang));
            buttons.add(Buttons.declineDeleteButtons(lang));
            MessageHelper.sendMessageToChannelWithButtons(
                    getCorrectChannel(),
                    Msg.of("common.player.nanoForge.offer")
                            .with("player", getRepresentation())
                            .with("relic", nanoForge)
                            .build(lang),
                    buttons);
        }
        if ("ponthous".equalsIgnoreCase(planet)
                && !getExhaustedPlanetsAbilities().contains(planet)) {
            MessageHelper.sendMessageToChannelWithButtons(
                    getCorrectChannel(),
                    getRepresentation() + ", you may exhaust _Fractured Souls_ to ready Ponthous.",
                    PonthousAbilityHandler.getFracturedSoulsButtons(this));
        }
    }

    public void exhaustPlanetAbility(String planet) {
        if (getPlanets().contains(planet) && !getExhaustedPlanetsAbilities().contains(planet)) {
            getExhaustedPlanetsAbilities().add(planet);
            ImperialHeritageHandler.offer(this, planet);
        }
    }

    public void refreshPlanet(String planet) {
        if (getExhaustedPlanets().removeIf(planet::equals)) {
            RohdhnaBreakthroughService.setStationDamage(game, this, planet, false);
            IxthLegendaryButtonHandler.onPlanetReadied(game, this, planet);
            if ("mobilemountain".equals(planet)) {
                StonebornUnitHandler.repairMobileMountain(game, this);
            }
        }
    }

    public void refreshPlanetAbility(String planet) {
        boolean isRemoved = getExhaustedPlanetsAbilities().remove(planet);
        if (isRemoved) refreshPlanetAbility(planet);
    }

    public void removePlanet(String planet) {
        getPlanets().remove(planet);
        refreshPlanet(planet);
        refreshPlanetAbility(planet);
    }

    public void flipSearchWarrant() {
        setSearchWarrant(!isSearchWarrant());
    }

    public void updateFogTile(@NotNull Tile tile, String label) {
        fowSeenTiles.put(tile.getPosition(), tile.getTileID());
        if (label == null) {
            fowCustomLabels.remove(tile.getPosition());
        } else {
            fowCustomLabels.put(tile.getPosition(), label);
        }
    }

    public void addFogTile(String tileID, String position, String label) {
        fowSeenTiles.put(position, tileID);
        if (label != null && !".".equals(label) && !label.isEmpty()) {
            fowCustomLabels.put(position, label);
        }
    }

    public void removeFogTile(String position) {
        fowSeenTiles.remove(position);
        fowCustomLabels.remove(position);
    }

    public Tile buildFogTile(String position, Player player) {

        String tileID = fowSeenTiles.get(position);
        if (tileID == null) tileID = "0b";

        String label = fowCustomLabels.get(position);
        if (label == null) label = "";

        if (FOWPlusService.hideFogTile(tileID, label, game)) {
            return null;
        }

        return new Tile(tileID, position, player, true, label);
    }

    public Map<String, String> getFogTiles() {
        return fowSeenTiles;
    }

    public Map<String, String> getFogLabels() {
        return fowCustomLabels;
    }

    public boolean isRealPlayer() {
        return !(isDummy() || getFaction() == null || getColor() == null || "null".equals(getColor()));
    }

    public boolean isNeutral() {
        return "neutral".equals(getFaction());
    }

    public boolean isSpectator() {
        return !isRealPlayer() && !isDummy() && !isNpc();
    }

    public String getFogFilter() {
        return FogViewSettings.of(getUserID()).filter();
    }

    public void setFogFilter(String filter) {
        FogViewSettings.change(getUserID(), prefs -> prefs.withFilter(filter));
    }

    public boolean isFogGhostHexes() {
        return FogViewSettings.of(getUserID()).ghostHexes();
    }

    public void setFogGhostHexes(boolean ghostHexes) {
        FogViewSettings.change(getUserID(), prefs -> prefs.withGhostHexes(ghostHexes));
    }

    public boolean isFogOverviewBoxes() {
        return FogViewSettings.of(getUserID()).boxes();
    }

    public void setFogOverviewBoxes(boolean boxes) {
        FogViewSettings.change(getUserID(), prefs -> prefs.withBoxes(boxes));
    }

    public int getFogOverviewReach() {
        return FogViewSettings.of(getUserID()).reach();
    }

    public void setFogOverviewReach(int reach) {
        FogViewSettings.change(getUserID(), prefs -> prefs.withReach(reach));
    }

    public boolean isFogOverviewCodes() {
        return FogViewSettings.of(getUserID()).codes();
    }

    public void setFogOverviewCodes(boolean codes) {
        FogViewSettings.change(getUserID(), prefs -> prefs.withCodes(codes));
    }

    public PlayerAreaStyle getFogPlayerAreaStyle() {
        return FogViewSettings.of(getUserID()).areaStyle();
    }

    public void setFogPlayerAreaStyle(PlayerAreaStyle style) {
        FogViewSettings.change(getUserID(), prefs -> prefs.withAreaStyle(style));
    }

    public OverviewPlayerArea getFogOverviewPlayerArea() {
        return FogViewSettings.of(getUserID()).overviewArea();
    }

    public void setFogOverviewPlayerArea(OverviewPlayerArea choice) {
        FogViewSettings.change(getUserID(), prefs -> prefs.withOverviewArea(choice));
    }

    public PlayerAreaLayout getFogPlayerAreaLayout() {
        return FogViewSettings.of(getUserID()).areaLayout();
    }

    public void setFogPlayerAreaLayout(PlayerAreaLayout layout) {
        FogViewSettings.change(getUserID(), prefs -> prefs.withAreaLayout(layout));
    }

    public void updateTurnStats(long turnTime) {
        setNumberOfTurns(getNumberOfTurns() + 1);
        setTotalTurnTime(getTotalTurnTime() + turnTime);
    }

    public void updateTurnStatsWithAverage(long turnTime) {
        long averageTime = Math.min(turnTime, getTotalTurnTime() / (getNumberOfTurns() + 1));
        setNumberOfTurns(getNumberOfTurns() + 1);
        setTotalTurnTime(getTotalTurnTime() + averageTime);
    }

    @Override
    public String getAutoCompleteRepresentation() {
        return getAutoCompleteRepresentation(false);
    }

    private String getAutoCompleteRepresentation(boolean reset) {
        if (reset || super.getAutoCompleteRepresentation() == null) {
            String faction = getFaction();
            if (faction == null || "null".equals(faction)) {
                faction = "No Faction";
            } else {
                faction = getFactionModel().getFactionName();
            }

            String color = getColor();
            if (color == null || "null".equals(color)) color = "No Color";

            String userName = getUserName();
            if (userName == null || userName.isBlank()) {
                userName = "No User";
            }

            String representation = color + " / " + faction + " / " + userName;
            setAutoCompleteRepresentation(representation);
            return super.getAutoCompleteRepresentation();
        }
        return super.getAutoCompleteRepresentation();
    }

    public Map<String, Map<String, Integer>> getAllDebtTokens() {
        return debtTokens;
    }

    public Map<String, Integer> getDebtTokens() {
        return getDebtTokens(Constants.DEBT_DEFAULT_POOL);
    }

    public Map<String, Integer> getDebtTokens(String pool) {
        Map<String, Integer> tokens = debtTokens.get(pool.toLowerCase());
        if (tokens == null) {
            return new LinkedHashMap<>();
        }
        return tokens;
    }

    public void setDebtTokens(Map<String, Integer> debtTokens) {
        setDebtTokens(debtTokens, Constants.DEBT_DEFAULT_POOL);
    }

    public void setDebtTokens(Map<String, Integer> debtTokens, String pool) {
        Map<String, Integer> capped = new LinkedHashMap<>();
        debtTokens.forEach((color, count) ->
                capped.put(color, count == null ? null : SanityLimits.cap(count, SanityLimits.DEBT_TOKENS_PER_COLOR)));
        this.debtTokens.put(pool.toLowerCase(), capped);
    }

    public void addDebtTokens(String tokenColor, int count) {
        addDebtTokens(tokenColor, count, Constants.DEBT_DEFAULT_POOL);
    }

    public void addDebtTokens(String tokenColor, int count, String pool) {
        pool = pool.toLowerCase();
        if (!debtTokens.containsKey(pool)) {
            debtTokens.put(pool, new LinkedHashMap<>());
        }

        int current = debtTokens.get(pool).getOrDefault(tokenColor, 0);
        debtTokens
                .get(pool)
                .put(tokenColor, SanityLimits.cappedSum(current, count, SanityLimits.DEBT_TOKENS_PER_COLOR));
    }

    public void removeDebtTokens(String tokenColor, int count) {
        removeDebtTokens(tokenColor, count, Constants.DEBT_DEFAULT_POOL);
    }

    public void removeDebtTokens(String tokenColor, int count, String pool) {
        pool = pool.toLowerCase();
        if (!debtTokens.containsKey(pool)) {
            return;
        }
        if (debtTokens.get(pool).containsKey(tokenColor)) {
            debtTokens.get(pool).put(tokenColor, Math.max(debtTokens.get(pool).get(tokenColor) - count, 0));
        }
    }

    public void clearAllDebtTokens(String tokenColor) {
        clearAllDebtTokens(tokenColor, Constants.DEBT_DEFAULT_POOL);
    }

    public void clearAllDebtTokens(String tokenColor, String pool) {
        pool = pool.toLowerCase();
        if (!debtTokens.containsKey(pool)) {
            return;
        }
        debtTokens.get(pool).remove(tokenColor);
        if (debtTokens.get(pool).isEmpty()) {
            debtTokens.remove(pool);
        }
    }

    public int getDebtTokenCount(String tokenColor) {
        return getDebtTokenCount(tokenColor, Constants.DEBT_DEFAULT_POOL);
    }

    public int getDebtTokenCount(String tokenColor, String pool) {
        pool = pool.toLowerCase();
        if (!debtTokens.containsKey(pool)) {
            return 0;
        }
        return debtTokens.get(pool).getOrDefault(tokenColor, 0);
    }

    public boolean hasOlradinPolicies() {
        return (hasAbility("policies"))
                || (hasAbility("policy_the_people_connect"))
                || (hasAbility("policy_the_environment_preserve"))
                || (hasAbility("policy_the_economy_empower"))
                || (hasAbility("policy_the_people_control"))
                || (hasAbility("policy_the_environment_plunder"))
                || (hasAbility("policy_the_economy_exploit"));
    }

    public void resetOlradinPolicyFlags() {
        setHasUsedEconomyEmpowerAbility(false);
        setHasUsedEconomyExploitAbility(false);
        setHasUsedEnvironmentPreserveAbility(false);
        setHasUsedEnvironmentPlunderAbility(false);
        setHasUsedPeopleConnectAbility(false);
    }

    public boolean hasPlanet(String planetID) {
        return getPlanets().contains(planetID);
    }

    public boolean hasPlanetReady(String planetID) {
        return hasPlanet(planetID) && !getExhaustedPlanets().contains(planetID);
    }

    public boolean hasCustodiaVigilia() {
        return getPlanets().contains("custodiavigilia");
    }

    public boolean hasMechInSystem(Tile tile) {
        Map<String, UnitHolder> unitHolders = tile.getUnitHolders();
        for (UnitHolder unitHolder : unitHolders.values()) {
            if (unitHolder.getUnitCount(UnitType.Mech, getColorID()) > 0) {
                return true;
            }
        }
        return false;
    }

    public Set<Player> getNeighbouringPlayers(boolean checkEquiv) {
        PlayerNeighbourGraph graph = new PlayerNeighbourGraph(game);
        if (checkEquiv) return graph.neighboursOf(this);
        return new LinkedHashSet<>(graph.directNeighboursOf(this));
    }

    public Set<Player> getAbilityNeighbours() {
        return getNeighbouringPlayers(!game.usesOneWayAdjacency());
    }

    public boolean isNeighboursWith(Player player) {
        return getNeighbouringPlayers(true).contains(player);
    }

    public int getNeighbourCount() {
        return getNeighbouringPlayers(true).size();
    }

    public UnitModel getUnitFromUnitKey(UnitKey unit) {
        if (isSarcosaNeutralControl() && unit != null) {
            Player neutral = game.getPlayerFromColorOrFaction("neutral");
            if (neutral != null && neutral.unitBelongsToPlayer(unit)) {
                return neutral.getUnitFromAsyncID(unit.asyncID());
            }
        }
        return getUnitFromAsyncID(unit.asyncID());
    }

    public UnitModel getUnitFromAsyncID(String asyncID) {
        if (isSarcosaNeutralControl()) {
            Player neutral = game.getPlayerFromColorOrFaction("neutral");
            if (neutral != null) {
                return neutral.getUnitFromAsyncID(asyncID);
            }
        }
        // TODO: Maybe this sort can be better, idk
        return getUnitsByAsyncID(asyncID).stream()
                .min(UnitModel::sortFactionUnitsFirst)
                .orElse(null);
    }

    public boolean unitBelongsToPlayer(UnitKey unit) {
        if (unit == null) {
            return false;
        }
        if (isSarcosaNeutralControl()) {
            Player neutral = game.getPlayerFromColorOrFaction("neutral");
            return neutral != null && neutral.unitBelongsToPlayer(unit);
        }
        return getColor().equals(AliasHandler.resolveColor(unit.colorID()));
    }

    private boolean isSarcosaNeutralControl() {
        return SarcosaHeroHandler.isControllingNeutralUnits(game, this);
    }

    public boolean removeTempMod(TemporaryCombatModifierModel tempMod) {
        return tempCombatModifiers.remove(tempMod);
    }

    public void setTempCombatModifiers(List<TemporaryCombatModifierModel> tempMods) {
        tempCombatModifiers = new ArrayList<>(tempMods);
    }

    public void clearNewTempCombatModifiers() {
        newTempCombatModifiers.clear();
    }

    public void addNewTempCombatMod(TemporaryCombatModifierModel newTempMod) {
        newTempCombatModifiers.add(newTempMod);
    }

    public void addTempCombatMod(TemporaryCombatModifierModel mod) {
        tempCombatModifiers.add(mod);
    }

    public float getTotalResourceValueOfUnits(String type) {
        float count = 0;
        for (Tile tile : game.getTileMap().values()) {
            count += ButtonHelper.checkValuesOfUnits(this, tile, type);
        }
        return count;
    }

    public int getTotalHPValueOfUnits(String type) {
        int count = 0;
        for (Tile tile : game.getTileMap().values()) {
            count += ButtonHelper.checkHPOfUnits(this, tile, type);
        }
        return count;
    }

    public float getTotalCombatValueOfUnits(String type) {
        float count = 0;
        for (Tile tile : game.getTileMap().values()) {
            count += ButtonHelper.checkCombatValuesOfUnits(this, tile, type);
        }
        return Math.round(count * 10) / 10.0f;
    }

    public float getTotalUnitAbilityValueOfUnits() {
        float count = 0;
        for (Tile tile : game.getTileMap().values()) {
            count += ButtonHelper.checkUnitAbilityValuesOfUnits(this, game, tile);
        }
        return Math.round(count * 10) / 10.0f;
    }

    public UserSettings getUserSettings() {
        return UserSettingsManager.get(getUserID());
    }

    public boolean isSpeaker() {
        return game.getSpeakerUserID().equals(getUserID());
    }

    public boolean isTyrant() {
        return game.getTyrantUserID().equals(getUserID());
    }

    /**
     * @return In Fog of War the player's private channel (the GM room if it is missing); otherwise the main game
     *     channel
     */
    public TextChannel getCorrectChannel() {
        TextChannel privateChannel = getPrivateChannel();
        if (game.isFowMode()) {
            if (privateChannel != null) {
                return privateChannel;
            }
            return GMService.channelForFogPlayerWithoutPrivateChannel(game, this);
        }
        return game.getMainGameChannel();
    }

    public String bannerName() {
        String name = Mapper.getFaction(getFaction()).getFactionName().toUpperCase();
        if (name.contains("KELERES")) {
            return "THE COUNCIL KELERES";
        }
        if (name.contains("FRANKEN")
                && getDisplayName() != null
                && !getDisplayName().isEmpty()
                && !"null".equalsIgnoreCase(getDisplayName())) {
            return getDisplayName().toUpperCase();
        }
        return name;
    }

    public String getFogSafeDisplayName() {
        if (game.isFowMode() || FoWHelper.isPrivateGame(game)) return getFactionNameOrColor();
        return getFlexibleDisplayName();
    }

    public String getFlexibleDisplayName() {
        String name = getFaction();
        if (getDisplayName() != null && !getDisplayName().isEmpty() && !"null".equals(getDisplayName())) {
            name = getDisplayName();
        }
        return StringUtils.capitalize(name);
    }

    public MessageEmbed getRepresentationEmbed() {
        EmbedBuilder eb = new EmbedBuilder();
        FactionModel faction = getFactionModel();

        // TITLE
        eb.setTitle(getContainerTitle());

        if (faction == null) {
            applyEmbedDefaults(eb);
            return eb.build();
        }

        // FIELDS
        // Abilities
        StringBuilder sb = new StringBuilder();
        for (String id : getAbilities()) {
            AbilityModel model = Mapper.getAbility(id);
            sb.append(model.getNameRepresentation()).append('\n');
        }
        if (!sb.isEmpty()) {
            addFieldSafely(eb, "__Abilities__", sb.toString(), true);
        }

        // Faction Tech
        sb = new StringBuilder();
        for (String id : getFactionTechs()) {
            TechnologyModel model = Mapper.getTech(id);
            sb.append(model.getNameRepresentation()).append('\n');
        }
        if (!sb.isEmpty()) {
            addFieldSafely(eb, "__Faction Technologies__", sb.toString(), true);
        }

        // Techs
        sb = new StringBuilder();
        for (String id : getTechs()) {
            TechnologyModel model = Mapper.getTech(id);
            sb.append(model.getNameRepresentation()).append('\n');
        }
        if (!sb.isEmpty()) {
            addFieldSafely(eb, "__Technologies__", sb.toString(), true);
        }

        // Special Units
        sb = new StringBuilder();
        for (String id : getSpecialUnitsOwned()) {
            UnitModel model = Mapper.getUnit(id);
            sb.append(model.getNameRepresentation()).append('\n');
        }
        if (!sb.isEmpty()) {
            addFieldSafely(eb, "__Units__", sb.toString(), true);
        }

        // Promissory Notes
        sb = new StringBuilder();
        for (String id : getSpecialPromissoryNotesOwned()) {
            PromissoryNoteModel model = Mapper.getPromissoryNote(id);
            sb.append(model.getNameRepresentation()).append('\n');
        }
        if (!sb.isEmpty()) {
            addFieldSafely(eb, "__Promissory Notes__", sb.toString(), true);
        }

        // Leaders
        sb = new StringBuilder();
        for (String id : getLeaderIDs()) {
            LeaderModel model = Mapper.getLeader(id);
            sb.append(model.getNameRepresentation()).append('\n');
        }
        if (!sb.isEmpty()) {
            addFieldSafely(eb, "__Leaders__", sb.toString(), false);
        }

        // Add avatar, color and footer
        applyEmbedDefaults(eb);
        return eb.build();
    }

    private static void addFieldSafely(EmbedBuilder eb, String name, String value, boolean inline) {
        if (value.length() > EMBED_FIELD_VALUE_LIMIT) {
            value = value.substring(0, EMBED_FIELD_VALUE_LIMIT - 3) + "...";
        }
        eb.addField(name, value, inline);
    }

    private Color getPrimaryColorOrWhite() {
        ColorModel colorModel = Mapper.getColor(getColor());
        return colorModel == null ? Color.WHITE : colorModel.getPrimaryColor();
    }

    private void applyEmbedDefaults(EmbedBuilder eb) {
        eb.setAuthor(getUserName(), null, getUser().getEffectiveAvatarUrl());
        eb.setFooter("");
        eb.setColor(getPrimaryColorOrWhite());
    }

    private String getContainerTitle() {
        FactionModel model = getFactionModel();

        String displayName = StringUtils.abbreviate(getDisplayName(), Message.MAX_CONTENT_LENGTH);
        String faction = model == null ? "No Faction" : model.getFactionNameWithSourceEmoji();
        String name = !"null".equals(displayName) ? displayName + " " + faction : faction;

        String emoji = getFactionEmoji();
        String color = getColorEmojiWithName();
        int commoditiesTotal = getCommoditiesTotal();
        String commods = commoditiesTotal + " Commodities " + MiscEmojis.comm(commoditiesTotal);

        return String.format("%s %s\n%s\n%s", emoji, name, color, commods);
    }

    public Container getRepresentationContainer() {
        List<ContainerChildComponent> components = new ArrayList<>();
        Color accent = getPrimaryColorOrWhite();

        // TITLE SECTION
        String title = getContainerTitle();
        User user = getUser();
        if (user == null) {
            components.add(TextDisplay.of(title));
        } else {
            components.add(Section.of(Thumbnail.fromUrl(user.getEffectiveAvatarUrl()), TextDisplay.of(title)));
        }

        if (getFactionModel() == null) {
            return Container.of(components).withAccentColor(accent);
        }

        // FIELDS
        List<String> abilities = getModelNames(getAbilities(), Mapper::getAbility);
        components.add(getComponentsTextDisplay("__Abilities__", abilities));

        List<String> factionTechs = getModelNames(getFactionTechs(), Mapper::getTech);
        components.add(getComponentsTextDisplay("__Faction Technologies__", factionTechs));

        List<String> techs = getModelNames(getTechs(), Mapper::getTech);
        components.add(getComponentsTextDisplay("__Technologies__", techs));

        List<String> specialUnits = getModelNames(getSpecialUnitsOwned(), Mapper::getUnit);
        components.add(getComponentsTextDisplay("__Units__", specialUnits));

        List<String> proms = getModelNames(getSpecialPromissoryNotesOwned(), Mapper::getPromissoryNote);
        components.add(getComponentsTextDisplay("__Promissory Notes__", proms));

        List<String> leaders = getModelNames(getLeaderIDs(), Mapper::getLeader);
        components.add(getComponentsTextDisplay("__Leaders__", leaders));

        List<String> breakthroughs = getModelNames(getBreakthroughIDs(), Mapper::getBreakthrough);
        components.add(getComponentsTextDisplay("__Breakthroughs__", breakthroughs));

        List<String> plots = getModelNames(getPlotCards().keySet(), Mapper::getPlot);
        if (!plots.isEmpty()) {
            components.add(getComponentsTextDisplay("__Plot Cards__", plots));
        }

        return Container.of(components).withAccentColor(accent);
    }

    private static List<String> getModelNames(Collection<String> ids, Function<String, EmbeddableModel> mapper) {
        return ids.stream()
                .map(mapper)
                .map(EmbeddableModel::getNameRepresentation)
                .toList();
    }

    private static TextDisplay getComponentsTextDisplay(String title, List<String> descrs) {
        if (descrs.isEmpty()) {
            return TextDisplay.of(title + "\n> -none-");
        } else {
            StringBuilder descr = new StringBuilder(title);
            for (String x : descrs) descr.append("\n> ").append(x);
            return TextDisplay.of(descr.toString());
        }
    }

    @JsonIgnore
    public Tile getHomeSystemTile() {
        Game game = this.game;
        if (getFaction() == null) {
            return null;
        }
        if (game.getStoredValue("silverFlamed").contains(getFaction())) {
            return null;
        }
        if (DeepUnitHandler.isDeepPlayer(this)) {
            return DeepUnitHandler.getUnitTile(game, this);
        }
        if (getHomeSystemPosition() != null) {
            Tile frankenHs = game.getTileByPosition(getHomeSystemPosition());
            if (frankenHs != null) {
                return frankenHs;
            }
        }

        if (hasAbility("mobile_command")) {
            if (CheckUnitContainmentService.getTilesContainingPlayersUnits(game, this, UnitType.Flagship)
                    .isEmpty()) {
                return null;
            }
            return CheckUnitContainmentService.getTilesContainingPlayersUnits(game, this, UnitType.Flagship)
                    .getFirst();
        }
        if (!getFaction().contains("franken")) {
            Tile factionHome = game.getTile(AliasHandler.resolveTile(getFaction()));
            if (factionHome != null) return factionHome;
        }
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getPosition().equalsIgnoreCase(getPlayerStatsAnchorPosition()) && tile.isHomeSystem()) {
                return tile;
            }
            if (getPlanets().contains("creuss") && tile.getUnitHolders().get("creuss") != null) {
                return tile;
            }
            if (tile.getUnitHolders().get("ahkcreuss") != null && getAbilities().contains("sorrow")) {
                return tile;
            }
        }
        return ButtonHelper.getTileOfPlanetWithNoTrait(this, game);
    }

    public List<Integer> getUnfollowedSCs() {
        List<Integer> unfollowedSCs = new ArrayList<>();
        for (int sc : game.getPlayedSCsInOrder(this)) {
            if (!hasFollowedSC(sc)) {
                unfollowedSCs.add(sc);
            }
        }
        return unfollowedSCs;
    }

    public List<Integer> getExhaustedSCs() {
        List<Integer> exhaustedSCs = new ArrayList<>();
        for (int sc : getSCs()) {
            if (game.getPlayedSCs().contains(sc)) {
                exhaustedSCs.add(sc);
            }
        }
        return exhaustedSCs;
    }

    @JsonIgnore
    public boolean isElected(String law) {
        return IsPlayerElectedService.isPlayerElected(game, this, law);
    }

    @JsonIgnore
    public void setStoredValue(String key, String val) {
        if (StringUtils.isBlank(val)) {
            removeStoredValue(key);
            return;
        }
        String safeKey = StringHelper.escape(key);
        getStoredValueMap().put(safeKey, StringHelper.escape(val));
    }

    @JsonIgnore
    public String removeStoredValue(String key) {
        String safeKey = StringHelper.escape(key);
        return StringHelper.unescape(getStoredValueMap().remove(safeKey));
    }

    @JsonIgnore
    public String getStoredValue(String key) {
        String safeKey = StringHelper.escape(key);
        return StringHelper.unescape(getStoredValueMap().getOrDefault(safeKey, ""));
    }

    @JsonIgnore
    public boolean hasStoredValue(String key) {
        String safeKey = StringHelper.escape(key);
        return getStoredValueMap().containsKey(safeKey);
    }

    @JsonIgnore
    public void addToStoredList(String key, String... vals) {
        String safeKey = StringHelper.escape(key);
        List<String> vs = getStoredList(key);
        Collections.addAll(vs, vals);
        putStoredList(safeKey, vs);
    }

    public void removeFromStoredList(String key, String... vals) {
        String safeKey = StringHelper.escape(key);
        List<String> vs = getStoredList(key);
        for (String v : vals) vs.remove(v);
        putStoredList(safeKey, vs);
    }

    private void putStoredList(String safeKey, List<String> values) {
        String ls = String.join("|", values.stream().map(StringHelper::escape).toList());
        if (ls.isEmpty()) {
            getStoredValueMap().remove(safeKey);
            return;
        }
        getStoredValueMap().put(safeKey, ls);
    }

    @JsonIgnore
    public List<String> getStoredList(String key) {
        String safeKey = StringHelper.escape(key);
        String listVal = getStoredValueMap().get(safeKey);

        List<String> values = new ArrayList<>();
        if (listVal == null) return values;
        for (String val : listVal.split("\\|")) {
            values.add(StringHelper.unescape(val));
        }
        return values;
    }

    public void checkCommanderUnlock(String factionToCheck) {
        CommanderUnlockCheckService.checkPlayer(this, factionToCheck);
    }

    public List<Player> getOtherRealPlayers() {
        return game.getRealPlayers().stream().filter(p -> !p.equals(this)).toList();
    }

    public boolean isActivePlayer() {
        return equals(game.getActivePlayer());
    }

    public void clearDebt(Player player, int count) {
        clearDebt(player, count, Constants.DEBT_DEFAULT_POOL);
    }

    public void clearDebt(Player player, int count, String pool) {
        String clearedPlayerColor = player.getColor();
        removeDebtTokens(clearedPlayerColor, count, pool);
    }

    public boolean isGM() {
        return game.getPlayersWithGMRole().contains(this);
    }

    public boolean hasPriorityPosition() {
        return getPriorityPosition() != -1 && getPriorityPosition() != 0;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Player that)) return false;
        return Objects.equals(getUserID(), that.getUserID());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getUserID());
    }
}
