package ti4.helpers;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.channel.unions.DefaultGuildChannelUnion;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.managers.channel.concrete.TextChannelManager;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import org.jetbrains.annotations.NotNull;
import ti4.ResourceHelper;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.EmergencyAppropriationsLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.PriorityRequisitionLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.SharedResourcesLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.WildlifePreservationLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.explore.theodisi.LostLegciesExploreHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.axis.AxisPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoHarvestHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.KaltrimTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirRootCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur.ValdyrjurAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.KeeperCarapaceHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.MycoharmoniesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.WarEconomiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.YinMonasteryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.morpha.HydromorphicCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.myrr.MyrrBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesThroneHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumLeaderHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.planet.TheodisiLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsTEButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.buttons.ids.PlaceUnitButtonIds;
import ti4.discord.utility.DiscordChannelUtility;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.omega_phase.PriorityTrackHelper;
import ti4.helpers.thirtyk.ThirtyKExploreHooks;
import ti4.helpers.thundersedge.TeHelperUnits;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.FracturePositions;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.ActionCardModel;
import ti4.model.AgendaModel;
import ti4.model.ColorModel;
import ti4.model.LeaderModel;
import ti4.model.MapTemplateModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.PublicObjectiveModel;
import ti4.model.SecretObjectiveModel;
import ti4.model.StrategyCardModel;
import ti4.model.StrategyCardSetModel;
import ti4.model.TechSpecialtyModel.TechSpecialty;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.emoji.ApplicationEmojiService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.GMService;
import ti4.service.game.MonumentsService;
import ti4.service.game.SetOrderService;
import ti4.service.leader.agent.modules.ArgentAgent;
import ti4.service.leader.agent.modules.homebrew.bluereverie.AtokeraAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.MyrrAgent;
import ti4.service.leader.agent.modules.homebrew.wftv.VyserixAgent;
import ti4.service.leader.genome.homebrew.tknova.BrutalGenome;
import ti4.service.leader.genome.homebrew.tknova.RavenousGenome;
import ti4.service.leader.genome.homebrew.tknova.ScornfulGenome;
import ti4.service.map.TokenPlanetService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.megagame.MegagameImperialQueue;
import ti4.service.milty.MiltyDraftManager;
import ti4.service.milty.MiltyDraftTile;
import ti4.service.objectives.CustomObjective;
import ti4.service.objectives.ScorePublicObjectiveService;
import ti4.service.strategycard.ImperialDrawQueue;
import ti4.service.strategycard.PlayStrategyCardService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.RemoveUnitService;

public final class Helper {
    private static final String DESPERADOS_PRODUCTION = "desperadosProduction_";

    public static int getCurrentHour() {
        long currentTime = System.currentTimeMillis();
        currentTime /= 1000;
        currentTime %= (60 * 60 * 24);
        currentTime /= (60 * 60);
        return (int) currentTime;
    }

    public static List<String> unplayedACs(Game game) {
        List<String> acs = new ArrayList<>(game.getActionCards());
        for (Player p : game.getRealPlayers()) acs.addAll(p.getActionCards().keySet());
        Collections.sort(acs);
        return acs;
    }

    public static Player getPlayerFromUnlockedBreakthrough(Game game, String breakthrough) {
        if (breakthrough != null) {
            for (Player p : game.getRealPlayers()) {
                if (p.hasUnlockedBreakthrough(breakthrough)) return p;
            }
        }
        return null;
    }

    public static boolean doesAllianceMemberOwnPlanet(Game game, String planet, Player p1) {
        for (Player player : game.getRealPlayers()) {
            if (player.getPlanets().contains(planet) && p1.getAllianceMembers().contains(player.getFaction())) {
                return true;
            }
        }
        return false;
    }

    public static Player getPlayerFromAbility(Game game, String ability) {
        Player player = null;
        if (ability != null) {
            for (Player player_ : game.getPlayers().values()) {
                if (player_.isRealPlayer() && player_.hasAbility(ability)) {
                    player = player_;
                    break;
                }
            }
        }
        return player;
    }

    public static List<Player> getPlayersFromTech(Game game, String tech) {
        if (tech == null || Mapper.getTech(tech) == null) return Collections.emptyList();
        List<Player> players = new ArrayList<>();
        for (Player player : game.getPlayers().values()) {
            if (player.isRealPlayer() && player.hasTech(tech)) {
                players.add(player);
            }
        }
        return players;
    }

    public static List<Player> getPlayersFromReadyTech(Game game, String tech) {
        if (tech == null || Mapper.getTech(tech) == null) return Collections.emptyList();
        List<Player> players = new ArrayList<>();
        for (Player player : game.getPlayers().values()) {
            if (player.isRealPlayer() && player.hasTechReady(tech)) {
                players.add(player);
            }
        }
        return players;
    }

    // TODO: (Jazz): This method *should* include base game + pok tiles (+ DS tiles if and only if DS mode is set)
    //     - Once the bot is using milty draft settings, we can make this accurately pull in tiles
    //     - from every source available to the active game
    public static List<MiltyDraftTile> getUnusedTiles(Game game) {
        MiltyDraftManager draftManager = game.getMiltyDraftManager();
        draftManager.init(game);

        Set<String> purgedTileIds = new HashSet<>();
        String storedPurgedTiles = game.getStoredValue(Constants.PURGED_MAP_TILES);
        if (!storedPurgedTiles.isBlank()) {
            Collections.addAll(purgedTileIds, storedPurgedTiles.split(","));
        }

        List<MiltyDraftTile> allTiles = new ArrayList<>(draftManager.getAll())
                .stream()
                        .filter(tile -> game.getTile(tile.getTile().getTileID()) == null)
                        .filter(tile -> !purgedTileIds.contains(tile.getTile().getTileID()))
                        .toList();
        return new ArrayList<>(allTiles);
    }

    public static void giveMeBackMyAgendaButtons(Game game) {
        List<Button> proceedButtons = new ArrayList<>();
        Msg msg = Msg.of("agenda.reveal.helpButtons");
        proceedButtons.add(Buttons.red("proceedToVoting", Msg.of("common.skipWaiting.button"), Lang.of(game)));
        proceedButtons.add(Buttons.transaction(Lang.of(game)));
        proceedButtons.add(Buttons.eraseMyVote(Lang.of(game)));
        proceedButtons.add(Buttons.eraseMyRiders(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(game.getMainGameChannel(), msg, game, proceedButtons);
    }

    public static void resolveQueueSavingFirst(Game game, String saveReason) {
        QueuedSecretDraws draws = resolveQueue(game);
        if (draws.hasDraws()) {
            GameManager.save(game, saveReason);
        }
        draws.announce();
    }

    public static QueuedSecretDraws resolveQueue(Game game) {
        QueuedSecretDraws draws = new QueuedSecretDraws(game);
        if (MegagameGroupService.isActive(game) && !game.getPhaseOfGame().contains("agenda")) {
            for (Player groupImperialHolder : MegagameImperialQueue.imperialHolders(game)) {
                resolveQueueFrom(game, groupImperialHolder, draws);
            }
            return draws;
        }
        Player imperialHolder = getPlayerWithThisSC(game, 8);
        if (game.getPhaseOfGame().contains("agenda")) {
            imperialHolder = game.getPlayer(game.getSpeakerUserID());
        }
        resolveQueueFrom(game, imperialHolder, draws);
        return draws;
    }

    private static boolean hasQueuedDrawsAmong(Game game, List<Player> players, String queueKey) {
        String queue = game.getStoredValue(queueKey);
        if (!MegagameGroupService.isActive(game)) {
            return queue.length() > 2;
        }
        return players.stream().anyMatch(p -> queue.contains(p.getFaction() + "*"));
    }

    private static void resolveQueueFrom(Game game, Player imperialHolder, QueuedSecretDraws draws) {
        String key2 = "queueToDrawSOs";
        String key3 = "potentialBlockers";
        if (game.getStoredValue(key2).length() < 2) {
            return;
        }

        List<Player> players = PlayStrategyCardService.getPlayersInFollowOrder(game, imperialHolder);
        for (Player player : players) {
            if (game.getStoredValue(key2).contains(player.getFaction() + "*")) {
                Player playerHoldingUpDraw =
                        ImperialDrawQueue.playerHoldingUp(game, players, player).orElse(null);
                if (playerHoldingUpDraw != null) {
                    draws.addBlocker(playerHoldingUpDraw);
                    break;
                }
                ImperialDrawQueue.recordResponse(game, player);
                game.drawSecretObjective(player.getUserID());
                boolean plausibleDeniability = player.hasAbility("plausible_deniability");
                if (plausibleDeniability) {
                    game.drawSecretObjective(player.getUserID());
                }
                game.setStoredValue(key2, game.getStoredValue(key2).replace(player.getFaction() + "*", ""));
                draws.addDraw(player, plausibleDeniability);
            }
            if (game.getStoredValue(key3).contains(player.getFaction() + "*")
                    && hasQueuedDrawsAmong(game, players, key2)) {
                draws.addBlocker(player);
                break;
            }
        }
    }

    public static boolean canPlayerScorePOs(Game game, Player player) {
        if (player.isNpc() || player.hasAbility("incomprehensible")) {
            return false;
        }
        if (player.hasAbility("nomadic") || player.hasTech("tf-nomadic")) {
            return true;
        }
        if (DeepUnitHandler.isDeepPlayer(player) && !DeepUnitHandler.isOnBoard(game, player)) {
            return false;
        }
        if (player.hasAbility("mobile_command")
                && CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Flagship)
                        .isEmpty()) {
            return false;
        }
        Tile hs = player.getHomeSystemTile();
        if (hs != null) {
            for (Planet planet : hs.getPlanetUnitHolders()) {
                if (planet.isSpaceStation()) {
                    continue;
                }
                if (player.hasAbility("traces_of_ruin") && ThronesAbilityHandler.isThronePlanet(planet.getName())) {
                    continue;
                }
                if (!player.getPlanetsForScoring(false).contains(planet)) {
                    return false;
                }
            }
        } else {
            return false;
        }

        return true;
    }

    public static String getNewStatusScoringRepresentation(Game game) {
        if ("action".equalsIgnoreCase(game.getPhaseOfGame())) {
            return "";
        }
        SupportedLanguage lang = Lang.of(game);
        if (game.getRealPlayers().size() > 10) {
            return Msg.of("status.summary.tooLarge").build(lang);
        }
        StringBuilder rep = new StringBuilder(Msg.of("status.summary.header").build(lang) + "\n");
        var playersInScoringOrder = game.hasFullPriorityTrackMode()
                ? PriorityTrackHelper.getPriorityTrack(game)
                : game.getActionPhaseTurnOrder();
        for (Player player : playersInScoringOrder) {
            if (!game.hasFullPriorityTrackMode()) {
                int sc = player.getLowestSC();
                rep.append(CardEmojis.getSCBackFromInteger(sc))
                        .append(player.getRepresentation(false, false))
                        .append('\n');
            } else {
                rep.append(player.getPriorityPosition())
                        .append(". ")
                        .append(player.getRepresentation(false, false))
                        .append('\n');
            }
            rep.append(getPlayerScoringStatus(game, player, lang));
        }

        return rep.toString();
    }

    public static String getPlayerScoringStatus(Game game, Player player) {
        return getPlayerScoringStatus(game, player, Lang.of(game));
    }

    public static String getPlayerScoringStatus(Game game, Player player, SupportedLanguage lang) {
        String queued = Msg.of("status.summary.queued").build(lang);
        String poMessage = "";
        String soMessage = CardEmojis.SecretObjective + " ";
        String po = game.getStoredValue(player.getFaction() + "round" + game.getRound() + "PO");
        String so = game.getStoredValue(player.getFaction() + "round" + game.getRound() + "SO");
        if (po.isEmpty() || "Queued".equalsIgnoreCase(po) || "None".equalsIgnoreCase(po)) {
            poMessage += CardEmojis.Public1 + " ";
            if (!game.isOmegaPhaseMode()) {
                poMessage += CardEmojis.Public2 + " ";
            }
            if (po.isEmpty()) {
                poMessage += "❓";
            }
            if ("Queued".equalsIgnoreCase(po)) {
                poMessage += queued;
            }
            if ("None".equalsIgnoreCase(po)) {
                poMessage += "🙅";
            }
        } else {
            poMessage = CardEmojis.Public1 + " ✅ ";
            for (String poObj : game.getRevealedPublicObjectives().keySet()) {
                if (Mapper.getPublicObjective(poObj) != null) {
                    if (Mapper.getPublicObjective(poObj).getName().equalsIgnoreCase(po)) {
                        if (Mapper.getPublicObjective(poObj).getPoints() == 2) {
                            poMessage = CardEmojis.Public2 + " ✅ ";
                        }
                    }
                }
            }
            poMessage += po;
        }
        if (so.isEmpty() || "Queued".equalsIgnoreCase(so) || "None".equalsIgnoreCase(so)) {
            if (so.isEmpty()) {
                soMessage += "❓";
            }
            if ("Queued".equalsIgnoreCase(so)) {
                soMessage += queued;
            }
            if ("None".equalsIgnoreCase(so)) {
                soMessage += "🙅";
            }
        } else {
            soMessage += " ✅ " + so;
        }
        return "> " + poMessage + '\n' + "> " + soMessage + '\n';
    }

    public static Optional<Player> firstQueuedPlayerWhoWouldWin(Game game) {
        for (Player player : StatusHelper.getPlayersInScoringOrder(game)) {
            int queuedPoints = queuedPublicObjectivePoints(game, player) + queuedSecretObjectivePoints(game, player);
            if (queuedPoints > 0 && player.getTotalVictoryPoints() + queuedPoints >= game.getVp()) {
                return Optional.of(player);
            }
        }
        return Optional.empty();
    }

    private static int queuedPublicObjectivePoints(Game game, Player player) {
        if (!game.getStoredValue("queueToScorePOs").contains(player.getFaction() + "*")) {
            return 0;
        }
        String queuedIndex = game.getStoredValue(player.getFaction() + "queuedPOScore");
        return game.getRevealedPublicObjectives().entrySet().stream()
                .filter(po -> String.valueOf(po.getValue()).equals(queuedIndex))
                .findFirst()
                .map(po -> publicObjectivePoints(game, po.getKey()))
                .orElse(1);
    }

    private static int publicObjectivePoints(Game game, String objectiveKey) {
        PublicObjectiveModel objective = Mapper.getPublicObjective(objectiveKey);
        if (objective != null && objective.getPoints() != null) {
            return objective.getPoints();
        }
        return game.getCustomPublicVP().getOrDefault(objectiveKey, 1);
    }

    private static int queuedSecretObjectivePoints(Game game, Player player) {
        if (!game.getStoredValue("queueToScoreSOs").contains(player.getFaction() + "*")) {
            return 0;
        }
        try {
            SecretObjectiveModel secret =
                    player.getSecret(Integer.parseInt(game.getStoredValue(player.getFaction() + "queuedSOScore")));
            return secret == null ? 1 : secret.getPoints();
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    public static void resolvePOScoringQueue(Game game, GenericInteractionCreateEvent event) {
        String key2 = "queueToScorePOs";
        String key3 = "potentialScorePOBlockers";
        String key2b = "queueToScoreSOs";
        String key3b = "potentialScoreSOBlockers";
        if ((game.getStoredValue(key2).length() < 2
                        && game.getStoredValue(key2b).length() < 2)
                || game.getHighestScore() + 1 > game.getVp()) {
            return;
        }
        for (Player player : StatusHelper.getPlayersInScoringOrder(game)) {
            if (game.getHighestScore() + 1 > game.getVp()) {
                return;
            }
            if (game.getStoredValue(key2).contains(player.getFaction() + "*")
                    || game.getStoredValue(key2b).contains(player.getFaction() + "*")) {
                if (game.getStoredValue(key2).contains(player.getFaction() + "*")) {
                    int poIndex = Integer.parseInt(game.getStoredValue(player.getFaction() + "queuedPOScore"));
                    ScorePublicObjectiveService.scorePO(event, game, player, poIndex);
                    game.setStoredValue(key2, game.getStoredValue(key2).replace(player.getFaction() + "*", ""));
                    game.setStoredValue(key3, game.getStoredValue(key3).replace(player.getFaction() + "*", ""));
                }
                if (game.getHighestScore() + 1 > game.getVp()) {
                    return;
                }
                if (game.getStoredValue(key2b).contains(player.getFaction() + "*")) {
                    int soIndex = Integer.parseInt(game.getStoredValue(player.getFaction() + "queuedSOScore"));
                    SecretObjectiveHelper.scoreSO(event, game, player, soIndex, player.getCorrectChannel());
                    game.setStoredValue(key2b, game.getStoredValue(key2b).replace(player.getFaction() + "*", ""));
                    if (LunariumLeaderHandler.isHeroActive(player)) {
                        LunariumLeaderHandler.offerDoneScoringSecretsButton(game, player);
                    } else {
                        game.setStoredValue(key3b, game.getStoredValue(key3b).replace(player.getFaction() + "*", ""));
                    }
                }
                if (game.getHighestScore() + 1 > game.getVp()) {
                    return;
                }
            } else {
                if (game.getStoredValue(key3).contains(player.getFaction() + "*")
                        && game.getStoredValue(key2).length() > 2) {
                    Msg message = game.isFowMode()
                            ? Msg.of("status.scoring.queuedWaitingOnSomeone")
                            : queuedScoringWaitingOn(player);
                    MessageHelper.sendMessageToCorrectChannel(player, message);
                    break;
                }
                if (game.getStoredValue(key3b).contains(player.getFaction() + "*")
                        && game.getStoredValue(key2).length() > 2) {
                    MessageHelper.sendMessageToCorrectChannel(player, queuedScoringWaitingOn(player));
                    break;
                }
            }
        }
    }

    private static Msg queuedScoringWaitingOn(Player player) {
        return Msg.of("status.scoring.queuedWaitingOn").withPlayer(player, PlayerForm.UNFOGGED);
    }

    public static Player getPlayerWithThisSC(Game game, int sc) {
        for (Player p2 : game.getRealPlayers()) {
            if (p2.getSCs().contains(sc)) {
                return p2;
            }
        }
        return null;
    }

    public static List<Player> getSpeakerOrFullPriorityOrder(Game game) {
        if (!game.hasFullPriorityTrackMode()) {
            return getSpeakerOrderFromThisPlayer(game.getSpeaker(), game);
        }

        return new ArrayList<>(PriorityTrackHelper.getPriorityTrack(game).stream()
                .filter(Objects::nonNull)
                .toList());
    }

    public static List<Player> getSpeakerOrFullPriorityOrderFromPlayer(Player player, Game game) {
        var players = getSpeakerOrFullPriorityOrder(game);
        if (player != null && players.contains(player)) {
            Collections.rotate(players, -players.indexOf(player));
        }
        return players;
    }

    public static List<Player> getSpeakerOrderFromThisPlayer(Player player, Game game) {
        List<Player> players = new ArrayList<>();
        boolean found = false;
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                found = true;
                players.add(player);
            } else {
                if (found) {
                    players.add(p2);
                }
            }
        }

        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                found = false;
            } else {
                if (found) {
                    players.add(p2);
                }
            }
        }
        return players;
    }

    public static Player getPlayerFromUnlockedLeader(Game game, String leader) {
        Player player = null;
        if (leader != null) {
            for (Player player_ : game.getPlayers().values()) {
                if (player_.isRealPlayer() && player_.hasLeaderUnlocked(leader)) {
                    player = player_;
                    break;
                }
            }
        }
        return player;
    }

    public static Player getPlayerFromLeader(Game game, String leader) {
        Player player = null;
        if (leader != null) {
            for (Player player_ : game.getPlayers().values()) {
                if (player_.isRealPlayer() && player_.hasLeader(leader)) {
                    player = player_;
                    break;
                }
            }
        }
        return player;
    }

    public static Player getPlayerFromUnit(Game game, String unit) {
        Player player = null;
        if (unit != null) {
            for (Player player_ : game.getPlayers().values()) {
                if (player_.isRealPlayer() && player_.getUnitsOwned().contains(unit)) {
                    player = player_;
                    break;
                }
            }
        }
        return player;
    }

    @Nullable
    public static String getGalvanizeTokenPath() {
        String tokenPath = ResourceHelper.getResourceFromFolder("extra/", "marker_galvanize.png");
        if (tokenPath == null) {
            BotLogger.warning("Could not find token: marker_galvanize");
            return null;
        }
        return tokenPath;
    }

    @Nullable
    public static String getGalvanizeTagPath() {
        String tokenPath = ResourceHelper.getResourceFromFolder("extra/", "marker_galvanized.png");
        if (tokenPath == null) {
            BotLogger.warning("Could not find token: marker_galvanized");
            return null;
        }
        return tokenPath;
    }

    @Nullable
    public static String getHallowedTokenPath() {
        String tokenPath = ResourceHelper.getResourceFromFolder("extra/", "marker_hallowed.png");
        if (tokenPath == null) {
            BotLogger.warning("Could not find token: marker_hallowed");
            return null;
        }
        return tokenPath;
    }

    @Nullable
    public static String getDamagePath() {
        String tokenPath = ResourceHelper.getResourceFromFolder("extra/", "marker_damage.png");
        if (tokenPath == null) {
            BotLogger.warning("Could not find token: marker_damage");
            return null;
        }
        return tokenPath;
    }

    public static void addTokenPlanetToTile(Game game, Tile tile, String planetName) {
        Tile existingTile = game.getTileFromPlanet(planetName);
        if (existingTile != null) {
            TokenPlanetService.moveTokenPlanet(game, null, tile, planetName);
        } else {
            TokenPlanetService.addTokenPlanetToTile(game, tile, planetName);
        }
    }

    public static String getDateRepresentation(long dateInfo) {
        Date date = new Date(dateInfo);
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy.MM.dd");
        return simpleDateFormat.format(date);
    }

    public static String getDateRepresentationTIGL(long dateInfo) {
        Date date = new Date(dateInfo);
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("MM.dd.yyyy");
        return simpleDateFormat.format(date);
    }

    public static int getDateDifference(String date1, String date2) {
        if (date1 == null || date1.isEmpty()) {
            return 1000;
        }
        date1 = date1.replace(".", "_");
        date2 = date2.replace(".", "_");
        int year1 = Integer.parseInt(date1.split("_")[0]);
        int year2 = Integer.parseInt(date2.split("_")[0]);
        int month1 = Integer.parseInt(date1.split("_")[1]);
        int month2 = Integer.parseInt(date2.split("_")[1]);
        int day1 = Integer.parseInt(date1.split("_")[2]);
        int day2 = Integer.parseInt(date2.split("_")[2]);
        return (year2 - year1) * 365 + (month2 - month1) * 30 + (day2 - day1);
    }

    @Deprecated
    public static String getSCName(int sc, Game game) {
        if (Optional.ofNullable(game.getScSetID()).isPresent() && !"null".equals(game.getScSetID())) {
            StrategyCardSetModel strategyCards = game.getStrategyCardSet();
            return strategyCards
                    .getStrategyCardModelByInitiative(sc)
                    .map(card -> card.localizedName(Lang.of(game)))
                    .orElseGet(() -> strategyCards.getSCName(sc));
        }
        return "SC#" + sc;
    }

    @NotNull
    public static Emoji getPlayerReactionEmoji(Game game, Player player, Message message) {
        return getPlayerReactionEmoji(game, player, message.getId());
    }

    @NotNull
    public static Emoji getPlayerReactionEmoji(Game game, Player player, String messageId) {
        if (player == null) {
            return Emoji.fromFormatted(ApplicationEmojiService.fallbackEmoji);
        }
        Emoji emojiToUse = Emoji.fromFormatted(player.getFactionEmoji());
        if (game.isFowMode()) {
            int index = 0;
            for (Player player_ : game.getPlayers().values()) {
                if (player_ == player) break;
                index++;
            }
            emojiToUse = Emoji.fromFormatted(
                    TI4Emoji.getRandomizedEmoji(index, messageId).toString());
        }
        return emojiToUse;
    }

    public static String getPlanetRepresentationPlusEmoji(String planet) {
        return getPlanetRepresentationPlusEmoji(planet, SupportedLanguage.EN);
    }

    public static String getPlanetRepresentationPlusEmoji(String planet, SupportedLanguage language) {
        String planetProper = planetNameById(planet, language);
        return PlanetEmojis.getPlanetEmoji(planet) + " " + (Objects.isNull(planetProper) ? planet : planetProper);
    }

    public static String getPlanetName(String planetID) {
        return getPlanetName(planetID, SupportedLanguage.EN);
    }

    public static String getPlanetName(String planetID, SupportedLanguage language) {
        return planetNameById(AliasHandler.resolvePlanet(planetID), language);
    }

    private static String planetNameById(String planetID, SupportedLanguage language) {
        PlanetModel planet = Mapper.getPlanet(planetID);
        return planet == null ? null : planet.localizedNameNullSafe(language);
    }

    public static String getUnitHolderRepresentation(Tile tile, String planetOrSpace, Game game, Player player) {
        if ("space".equals(planetOrSpace)) {
            return tile.getRepresentationForButtons(game, player);
        } else {
            return getPlanetRepresentation(planetOrSpace, game);
        }
    }

    public static String getPlanetRepresentationNoResInf(String planetID, Game game) {
        return getPlanetRepresentationNoResInf(planetID, game, Lang.of(game));
    }

    public static String getPlanetRepresentationNoResInf(String planetID, Game game, SupportedLanguage language) {
        planetID = planetID.toLowerCase().replace(" ", "");
        planetID = planetID.replace("'", "");
        planetID = planetID.replace("-", "");
        Planet unitHolder = game.getPlanetsInfo().get(AliasHandler.resolvePlanet(planetID));
        if (unitHolder == null) {
            return "Unable to find planet unitholder for " + planetID;
        }
        boolean containsDMZ = unitHolder.getTokenList().stream().anyMatch(token -> token.contains("dmz"));
        String rep = getPlanetName(planetID, language);
        return rep + (containsDMZ ? " [DMZ]" : "");
    }

    public static String getPlanetRepresentation(String planetID, Game game) {
        return getPlanetRepresentation(planetID, game, Lang.of(game));
    }

    public static String getPlanetRepresentation(String planetID, Game game, SupportedLanguage language) {
        planetID = planetID.toLowerCase().replace(" ", "");
        planetID = planetID.replace("'", "");
        planetID = planetID.replace("-", "");
        planetID = planetID.replace(".", "");
        Planet unitHolder = game.getPlanetsInfo().get(AliasHandler.resolvePlanet(planetID));
        if (unitHolder == null) {
            return "Unable to find planet unitholder for " + planetID;
        }
        boolean containsDMZ = unitHolder.getTokenList().stream().anyMatch(token -> token.contains("dmz"));
        if (containsDMZ) {
            return Msg.of("common.dmz")
                    .with("planet", getPlanetName(planetID, language))
                    .with("resources", unitHolder.getResources())
                    .with("influence", unitHolder.getInfluence())
                    .build(language);
        }
        return getPlanetName(planetID, language) + " (" + unitHolder.getResources() + "/" + unitHolder.getInfluence()
                + ")";
    }

    public static String getPlanetRepresentationPlusEmojiPlusResourceInfluence(String planetID, Game game) {
        Planet unitHolder = game.getPlanetsInfo().get(AliasHandler.resolvePlanet(planetID));
        if (unitHolder == null) {
            return getPlanetRepresentationPlusEmoji(planetID, Lang.of(game));
        } else {
            StringBuilder techType = new StringBuilder();
            String techEmoji = "";
            if (Mapper.getPlanet(planetID) != null
                    && Mapper.getPlanet(planetID).getTechSpecialties() != null
                    && !Mapper.getPlanet(planetID).getTechSpecialties().isEmpty()) {
                if (Mapper.getPlanet(planetID).getTechSpecialties().size() > 1) {
                    for (TechSpecialty type : Mapper.getPlanet(planetID).getTechSpecialties()) {
                        techType.append(type.toString().toLowerCase());
                    }
                } else {
                    techType = new StringBuilder(Mapper.getPlanet(planetID)
                            .getTechSpecialties()
                            .getFirst()
                            .toString()
                            .toLowerCase());
                }
            } else {
                techType = new StringBuilder(
                        ButtonHelper.getTechSkipAttachments(game, AliasHandler.resolvePlanet(planetID)));
            }
            if (!"".equalsIgnoreCase(techType.toString())) {
                switch (techType.toString()) {
                    case "propulsion" -> techEmoji = TechEmojis.PropulsionTech.toString();
                    case "warfare" -> techEmoji = TechEmojis.WarfareTech.toString();
                    case "cybernetic" -> techEmoji = TechEmojis.CyberneticTech.toString();
                    case "biotic" -> techEmoji = TechEmojis.BioticTech.toString();
                    case "propulsionpropulsion" -> techEmoji = TechEmojis.PropulsionPropulsion.toString();
                    case "warfarewarfare" -> techEmoji = TechEmojis.WarfareWarfare.toString();
                    case "cyberneticcybernetic" -> techEmoji = TechEmojis.CyberneticCybernetic.toString();
                    case "bioticbiotic" -> techEmoji = TechEmojis.BioticBiotic.toString();
                    case "warfarepropulsion", "propulsionwarfare" ->
                        techEmoji = TechEmojis.WarfarePropulsion.toString();
                    case "cyberneticpropulsion", "propulsioncybernetic" ->
                        techEmoji = TechEmojis.CyberneticPropulsion.toString();
                    case "cyberneticwarfare", "warfarecybernetic" ->
                        techEmoji = TechEmojis.CyberneticWarfare.toString();
                    case "bioticwarfare", "warfarebiotic" -> techEmoji = TechEmojis.BioticWarfare.toString();
                    case "bioticcybernetic", "cyberneticbiotic" -> techEmoji = TechEmojis.BioticCybernetic.toString();
                    case "bioticpropulsion", "propulsionbiotic" -> techEmoji = TechEmojis.BioticPropulsion.toString();
                }
            }
            return getPlanetRepresentationPlusEmoji(planetID, Lang.of(game)) + " "
                    + MiscEmojis.getResourceEmoji(unitHolder.getResources())
                    + MiscEmojis.getInfluenceEmoji(unitHolder.getInfluence()) + techEmoji;
        }
    }

    private static String getPlanetRepresentationPlusEmojiPlusInfluence(String planetID, Game game) {
        Planet unitHolder = game.getPlanetsInfo().get(AliasHandler.resolvePlanet(planetID));
        if (unitHolder == null) {
            return getPlanetRepresentationPlusEmoji(planetID, Lang.of(game));
        } else {
            return getPlanetRepresentationPlusEmoji(planetID, Lang.of(game)) + " "
                    + MiscEmojis.getInfluenceEmoji(unitHolder.getInfluence());
        }
    }

    private static String getPlanetRepresentationPlusEmojiPlusResources(String planetID, Game game) {
        Planet unitHolder = game.getPlanetsInfo().get(AliasHandler.resolvePlanet(planetID));
        if (unitHolder == null) {
            return getPlanetRepresentationPlusEmoji(planetID, Lang.of(game));
        } else {
            StringBuilder techType = new StringBuilder();
            String techEmoji = "";
            if (Mapper.getPlanet(planetID).getTechSpecialties() != null
                    && !Mapper.getPlanet(planetID).getTechSpecialties().isEmpty()) {
                if (Mapper.getPlanet(planetID).getTechSpecialties().size() > 1) {
                    for (TechSpecialty type : Mapper.getPlanet(planetID).getTechSpecialties()) {
                        techType.append(type.toString().toLowerCase());
                    }
                } else {
                    techType = new StringBuilder(Mapper.getPlanet(planetID)
                            .getTechSpecialties()
                            .getFirst()
                            .toString()
                            .toLowerCase());
                }
            } else {
                techType = new StringBuilder(ButtonHelper.getTechSkipAttachments(game, planetID));
            }
            if (!"".equalsIgnoreCase(techType.toString())) {
                switch (techType.toString()) {
                    case "propulsion" -> techEmoji = TechEmojis.PropulsionTech.toString();
                    case "warfare" -> techEmoji = TechEmojis.WarfareTech.toString();
                    case "cybernetic" -> techEmoji = TechEmojis.CyberneticTech.toString();
                    case "biotic" -> techEmoji = TechEmojis.BioticTech.toString();
                    case "propulsionpropulsion" -> techEmoji = TechEmojis.PropulsionPropulsion.toString();
                    case "warfarewarfare" -> techEmoji = TechEmojis.WarfareWarfare.toString();
                    case "cyberneticcybernetic" -> techEmoji = TechEmojis.CyberneticCybernetic.toString();
                    case "bioticbiotic" -> techEmoji = TechEmojis.BioticBiotic.toString();
                    case "warfarepropulsion", "propulsionwarfare" ->
                        techEmoji = TechEmojis.WarfarePropulsion.toString();
                    case "cyberneticpropulsion", "propulsioncybernetic" ->
                        techEmoji = TechEmojis.CyberneticPropulsion.toString();
                    case "cyberneticwarfare", "warfarecybernetic" ->
                        techEmoji = TechEmojis.CyberneticWarfare.toString();
                    case "bioticwarfare", "warfarebiotic" -> techEmoji = TechEmojis.BioticWarfare.toString();
                    case "bioticcybernetic", "cyberneticbiotic" -> techEmoji = TechEmojis.BioticCybernetic.toString();
                    case "bioticpropulsion", "propulsionbiotic" -> techEmoji = TechEmojis.BioticPropulsion.toString();
                }
            }
            return getPlanetRepresentationPlusEmoji(planetID, Lang.of(game)) + " "
                    + MiscEmojis.getResourceEmoji(unitHolder.getResources()) + techEmoji;
        }
    }

    public static List<Button> getPlanetRefreshButtons(Player player, Game game) {
        List<Button> planetButtons = new ArrayList<>();
        List<String> planets = new ArrayList<>(player.getExhaustedPlanets());
        for (String planet : planets) {
            Button button = Buttons.green(
                    player.getFactionCheckerPrefix() + "refresh_" + planet, getPlanetRepresentation(planet, game));
            planetButtons.add(button);
        }
        return planetButtons;
    }

    public static List<Button> getRemainingSCButtons(Game game, Player playerPicker) {
        return getRemainingSCButtons(game, playerPicker, true);
    }

    public static List<Button> getRemainingSCButtons(Game game, Player playerPicker, boolean checkTart) {
        SupportedLanguage language = Lang.of(playerPicker);
        List<Button> scButtons = new ArrayList<>();
        boolean scGroups = MegagameGroupService.isActive(game);

        for (Integer sc : game.getSCList()) {
            if (sc <= 0) continue; // some older games have a 0 in the list of SCs
            if (scGroups && !MegagameGroupService.sameGroup(game, playerPicker, sc)) continue;
            boolean held = false;
            for (Player player : game.getPlayers().values()) {
                if (player == null || player.getFaction() == null) {
                    continue;
                }
                if (player.getSCs() != null && player.getSCs().contains(sc) && !game.isFowMode()) {
                    held = true;
                    break;
                }
            }
            if (held) continue;
            TI4Emoji scEmoji = CardEmojis.getSCBackFromInteger(sc);
            Button button;
            String label = game.getSCName(sc, language);
            label += strategyCardPickNotes(game, sc, language);
            if (game.isTwilightsFallMode() && game.getStoredValue("deflectedSC").equalsIgnoreCase(sc + "")) {
                label += " [" + Msg.of("scs.pick.tartarus.button").build(language) + "]";
                if (checkTart
                        && getRemainingSCButtons(game, playerPicker, false).size() > 1) {
                    continue;
                }
            }
            if (sc == ButtonHelper.getKyroHeroSC(game)) {
                label += " - Kyro Hero Cursed";
            }
            if (!game.getStoredValue("exhaustedSC" + sc).isEmpty()) {
                label += " - " + Msg.of("common.cardState.exhausted").build(language);
            }
            if (scEmoji != CardEmojis.SCBackBlank && !game.isHomebrewSCMode()) {
                button = Buttons.gray("FFCC_" + playerPicker.getFaction() + "_scPick_" + sc, label, scEmoji);
            } else {
                button = Buttons.gray("FFCC_" + playerPicker.getFaction() + "_scPick_" + sc, sc + " " + label, scEmoji);
            }
            scButtons.add(button);
        }
        return scButtons;
    }

    private static String strategyCardPickNotes(Game game, int sc, SupportedLanguage language) {
        if (game.isFowMode()) return "";

        List<String> notes = new ArrayList<>();
        int tradeGoods = game.getScTradeGoods().get(sc);
        if (tradeGoods > 0) {
            notes.add(Msg.of("common.tradeGoods.amount.button")
                    .with("count", tradeGoods)
                    .build(language));
        }
        if (!game.isTwilightsFallMode() && game.getStoredValue("deflectedSC").equals(String.valueOf(sc))) {
            notes.add(Mapper.getActionCard("deflection").localizedName(language));
        }
        return notes.isEmpty() ? "" : " [" + String.join(", ", notes) + "]";
    }

    public static List<Integer> getRemainingSCs(Game game) {
        List<Integer> scButtons = new ArrayList<>();

        for (Integer sc : game.getSCList()) {
            if (sc <= 0) continue; // some older games have a 0 in the list of SCs
            boolean held = false;
            for (Player player : game.getPlayers().values()) {
                if (player == null || player.getFaction() == null) {
                    continue;
                }
                if (player.getSCs() != null && player.getSCs().contains(sc) && !game.isFowMode()) {
                    held = true;
                    break;
                }
            }
            if (held) continue;
            scButtons.add(sc);
        }
        return scButtons;
    }

    public static List<Button> getPlanetExhaustButtons(Player player, Game game) {
        return getPlanetExhaustButtons(player, game, "both");
    }

    public static List<Button> getPlanetExhaustButtons(Player player, Game game, String whatIsItFor) {
        if (game.getStoredValue("resetSpend").isEmpty()) {
            player.resetSpentThings();
            game.setStoredValue("ledSpend" + player.getFaction(), "");
        } else {
            game.setStoredValue("resetSpend", "");
        }
        player.resetOlradinPolicyFlags();
        List<Button> planetButtons = new ArrayList<>();
        List<String> planets = new ArrayList<>(player.getReadiedPlanets());
        // Helper.getPlanetInfluence(planet, game);
        if ("inf".equalsIgnoreCase(whatIsItFor)) {
            boolean countResourcesAsInfluence = WildlifePreservationLLButtonHandler.isActive(game, player);
            planets = planets.stream()
                    .sorted((p1, p2) -> Integer.compare(
                            countResourcesAsInfluence
                                    ? Math.max(getPlanetResources(p2, game), getPlanetInfluence(p2, game))
                                    : getPlanetInfluence(p2, game),
                            countResourcesAsInfluence
                                    ? Math.max(getPlanetResources(p1, game), getPlanetInfluence(p1, game))
                                    : getPlanetInfluence(p1, game)))
                    .collect(Collectors.toList());
        } else {
            boolean countInfluenceAsResources = EmergencyAppropriationsLLButtonHandler.isActive(game, player);
            planets = planets.stream()
                    .sorted((p1, p2) -> Integer.compare(
                            countInfluenceAsResources
                                    ? Math.max(getPlanetResources(p2, game), getPlanetInfluence(p2, game))
                                    : getPlanetResources(p2, game),
                            countInfluenceAsResources
                                    ? Math.max(getPlanetResources(p1, game), getPlanetInfluence(p1, game))
                                    : getPlanetResources(p1, game)))
                    .collect(Collectors.toList());
        }
        for (String planet : planets) {

            if (planet.contains("custodia") || planet.contains("ghoti")) {
                Button button = Buttons.red("spend_" + planet, getPlanetRepresentation(planet, game));
                planetButtons.add(button);
                continue;
            }
            StringBuilder techType = new StringBuilder();
            if (Mapper.getPlanet(planet).getTechSpecialties() != null
                    && !Mapper.getPlanet(planet).getTechSpecialties().isEmpty()) {
                if (Mapper.getPlanet(planet).getTechSpecialties().size() > 1) {
                    for (TechSpecialty type : Mapper.getPlanet(planet).getTechSpecialties()) {
                        techType.append(type.toString().toLowerCase());
                    }
                } else {
                    techType = new StringBuilder(Mapper.getPlanet(planet)
                            .getTechSpecialties()
                            .getFirst()
                            .toString()
                            .toLowerCase());
                }
            } else {
                techType = new StringBuilder(ButtonHelper.getTechSkipAttachments(game, planet));
            }
            if ("none".equalsIgnoreCase(techType.toString()) || "".equalsIgnoreCase(techType.toString())) {
                Button button =
                        Buttons.red("spend_" + planet + "_" + whatIsItFor, getPlanetRepresentation(planet, game));
                planetButtons.add(button);
            } else {
                Button techB =
                        Buttons.red("spend_" + planet + "_" + whatIsItFor, getPlanetRepresentation(planet, game));
                switch (techType.toString()) {
                    case "propulsion" -> techB = techB.withEmoji(TechEmojis.PropulsionTech.asEmoji());
                    case "warfare" -> techB = techB.withEmoji(TechEmojis.WarfareTech.asEmoji());
                    case "cybernetic" -> techB = techB.withEmoji(TechEmojis.CyberneticTech.asEmoji());
                    case "biotic" -> techB = techB.withEmoji(TechEmojis.BioticTech.asEmoji());
                    case "propulsionpropulsion" -> techB = techB.withEmoji(TechEmojis.PropulsionPropulsion.asEmoji());
                    case "warfarewarfare" -> techB = techB.withEmoji(TechEmojis.WarfareWarfare.asEmoji());
                    case "cyberneticcybernetic" -> techB = techB.withEmoji(TechEmojis.CyberneticCybernetic.asEmoji());
                    case "bioticbiotic" -> techB = techB.withEmoji(TechEmojis.BioticBiotic.asEmoji());
                    case "warfarepropulsion", "propulsionwarfare" ->
                        techB = techB.withEmoji(TechEmojis.WarfarePropulsion.asEmoji());
                    case "cyberneticpropulsion", "propulsioncybernetic" ->
                        techB = techB.withEmoji(TechEmojis.CyberneticPropulsion.asEmoji());
                    case "cyberneticwarfare", "warfarecybernetic" ->
                        techB = techB.withEmoji(TechEmojis.CyberneticWarfare.asEmoji());
                    case "bioticwarfare", "warfarebiotic" ->
                        techB = techB.withEmoji(TechEmojis.BioticWarfare.asEmoji());
                    case "bioticcybernetic", "cyberneticbiotic" ->
                        techB = techB.withEmoji(TechEmojis.BioticCybernetic.asEmoji());
                    case "bioticpropulsion", "propulsionbiotic" ->
                        techB = techB.withEmoji(TechEmojis.BioticPropulsion.asEmoji());
                }
                planetButtons.add(techB);
            }
        }
        return planetButtons;
    }

    private static void startProductionUnlessSkipped(Player player, String prefix) {
        if (prefix.toLowerCase(Locale.ROOT).contains("skipbuild")) return;
        player.resetProducedUnits();
    }

    public static List<Button> getPlanetPlaceUnitButtons(Player player, Game game, String unit, String prefix) {
        List<Button> planetButtons = new ArrayList<>();
        UnitModel unitModel = "monument".equalsIgnoreCase(unit) ? player.getUnitByBaseType("monument") : null;
        boolean placingSarcosaMonument = unitModel != null && "sarcosa_monument".equals(unitModel.getId());
        List<String> planets = new ArrayList<>(player.getPlanetsAllianceMode());
        if ("pds".equalsIgnoreCase(unit) && KeeperCarapaceHandler.hasKeeper(player)) {
            for (Player other : game.getRealPlayersExcludingThis(player)) {
                for (String otherPlanet : other.getPlanets()) {
                    Tile otherTile = game.getTileFromPlanet(otherPlanet);
                    if (!planets.contains(otherPlanet)
                            && otherTile != null
                            && (!game.isFowMode() || !otherTile.hasFog(player))) planets.add(otherPlanet);
                }
            }
        }
        if (placingSarcosaMonument) {
            for (Tile tile : game.getTileMap().values()) {
                for (Planet planet : tile.getPlanetUnitHolders()) {
                    if (!planets.contains(planet.getName())) {
                        planets.add(planet.getName());
                    }
                }
            }
        }
        startProductionUnlessSkipped(player, prefix);
        for (String planet : planets) {
            Planet uh = game.getUnitHolderFromPlanet(planet);
            if (uh == null) continue; // custodia, ghoti, etc.

            if (unitModel != null) {
                List<String> planetTypes = new ArrayList<>(uh.getPlanetTypes());
                Tile tile = game.getTileFromPlanet(planet);
                if (tile != null && tile.isSupernova()) {
                    planetTypes.add("SUPERNOVA");
                }
                if (tile != null && tile.equals(player.getHomeSystemTile())) {
                    planetTypes.add("HOME_PLANET");
                }
                if (!uh.getTechSpecialities().isEmpty()) {
                    planetTypes.add("TECH_SPECIALTY");
                }
                uh.getTechSpecialities().forEach(spec -> planetTypes.add(spec.toUpperCase(Locale.ROOT)));
                if (uh.isLegendary()) {
                    planetTypes.add("LEGENDARY");
                }
                if (tile != null && tile.isMecatol(game)) {
                    planetTypes.add("MECATOL_REX");
                }
                if (uh.getPlanetModel() != null
                        && uh.getPlanetModel().getPlanetTypes().stream()
                                .anyMatch(type -> "lightning".equalsIgnoreCase(type.toString()))) {
                    planetTypes.add("LIGHTNING");
                }
                if (!unitModel.canBePlacedOnPlanetTypes(planetTypes)) {
                    continue;
                }
                if ("oblivion_monument".equals(unitModel.getId())
                        && !TheodisiMonumentsHandler.canPlaceTempleOfTheVoid(game, player, tile)) continue;
                if (placingSarcosaMonument
                        && !player.getPlanetsAllianceMode().contains(planet)
                        && !MonumentsBRButtonHandler.canPlaceSarcosaMonument(game, player, tile, uh)) {
                    continue;
                }
            }

            boolean containsDMZ = uh.getTokenList().stream().anyMatch(token -> token.contains("dmz"));

            if (containsDMZ || uh.isSpaceStation(game)) {
                continue;
            }
            if ("spacedock".equalsIgnoreCase(unit)) {
                if (uh.getUnitCount(UnitType.Spacedock, player) > 0) {
                    continue;
                }
            }
            Button button = Buttons.green(
                    player.factionButtonChecker() + prefix + "_" + unit + "_" + planet,
                    ("pds".equalsIgnoreCase(unit) && KeeperCarapaceHandler.isCoexistencePlacement(game, player, planet)
                                    ? "(Permission required) "
                                    : "")
                            + getPlanetRepresentation(planet, game));
            if ("2gf".equalsIgnoreCase(unit) || "3gf".equalsIgnoreCase(unit)) {
                button = button.withEmoji(UnitEmojis.infantry.asEmoji());
            }
            planetButtons.add(button);
        }
        return planetButtons;
    }

    public static List<Button> getHSPlanetPlaceUnitButtons(Player player, Game game, String unit, String prefix) {
        List<Button> planetButtons = new ArrayList<>();
        List<String> planets = new ArrayList<>(player.getPlanetsAllianceMode());
        startProductionUnlessSkipped(player, prefix);
        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID());
        for (String planet : planets) {
            if (planet.contains("ghoti") || planet.contains("custodia")) {
                continue;
            }
            if (game.getTileFromPlanet(planet) != player.getHomeSystemTile()) {
                continue;
            }
            if (game.getUnitHolderFromPlanet(planet) == null
                    || game.getUnitHolderFromPlanet(planet).isSpaceStation(game)) {
                continue;
            }
            String id = player.factionButtonChecker() + prefix + "_" + unit + "_" + planet;
            planetButtons.add(Buttons.red(id, getPlanetRepresentation(planet, game), unitKey.unitEmoji()));
        }
        return planetButtons;
    }

    public static List<Button> getTileWithShipsPlaceUnitButtons(Player player, Game game, String unit, String prefix) {
        List<Button> planetButtons = new ArrayList<>();
        List<Tile> tiles = ButtonHelper.getTilesWithShipsInTheSystem(player, game);
        for (Tile tile : tiles) {
            String id = player.factionButtonChecker() + prefix + "_" + unit + "_" + tile.getPosition();
            planetButtons.add(
                    Buttons.red(id, tile.getRepresentationForButtons(game, player), UnitEmojis.getUnitEmoji(unit)));
        }
        return planetButtons;
    }

    public static List<Button> getTileWithTrapsPlaceUnitButtons(Player player, Game game, String unit, String prefix) {
        List<Button> planetButtons = new ArrayList<>();
        List<Tile> tiles = ButtonHelper.getTilesWithTrapsInTheSystem(game);
        for (Tile tile : tiles) {
            if (!FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
                String id = player.factionButtonChecker() + prefix + "_" + unit + "_" + tile.getPosition();
                planetButtons.add(
                        Buttons.red(id, tile.getRepresentationForButtons(game, player), UnitEmojis.getUnitEmoji(unit)));
            }
        }
        return planetButtons;
    }

    public static List<Button> getTileForCheiranHeroPlaceUnitButtons(
            Player player, Game game, String unit, String prefix) {
        List<Button> planetButtons = new ArrayList<>();
        List<Tile> tiles = ButtonHelper.getTilesForCheiranHero(player, game);
        for (Tile tile : tiles) {
            if (!FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
                String id = player.factionButtonChecker() + prefix + "_" + unit + "_" + tile.getPosition();
                planetButtons.add(
                        Buttons.red(id, tile.getRepresentationForButtons(game, player), UnitEmojis.getUnitEmoji(unit)));
            }
        }
        return planetButtons;
    }

    public static List<Button> getTileWithShipsNTokenPlaceUnitButtons(
            Player player, Game game, String unit, String prefix, @Nullable ButtonInteractionEvent event) {
        List<Button> planetButtons = new ArrayList<>();
        List<Tile> tiles = ButtonHelper.getTilesWithShipsInTheSystem(player, game);
        for (Tile tile : tiles) {
            if (CommandCounterHelper.hasCC(event, player.getColor(), tile)) {
                String id = player.factionButtonChecker() + prefix + "_" + unit + "_" + tile.getPosition();
                planetButtons.add(
                        Buttons.red(id, tile.getRepresentationForButtons(game, player), UnitEmojis.getUnitEmoji(unit)));
            }
        }
        return planetButtons;
    }

    public static String buildSpentThingsMessageForVoting(Player player, Game game, boolean justVoteTotal) {
        List<String> spentThings = player.getSpentThingsThisWindow();
        Set<String> set = new HashSet<>(spentThings);
        SupportedLanguage lang = Lang.of(game);
        StringBuilder msg = new StringBuilder(Msg.of("agenda.spentVotes.header")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                        .build(lang))
                .append('\n');
        int votes = 0;
        int tg = player.getSpentTgsThisWindow();
        for (String thing : set) {
            int count;
            if (!thing.contains("_")) {
                BotLogger.info(
                        new LogOrigin(game),
                        "Caught the following thing in the voting " + thing + " in game " + game.getName());
                continue;
            }
            String secondHalf = thing.split("_")[1];
            String flavor = thing.split("_")[0];
            if ("stabilizationBeacon".equals(flavor)) {
                String[] parts = thing.split("_", 4);
                count = parts.length == 4 && set.contains("planet_" + parts[3]) ? Integer.parseInt(parts[1]) : 0;
                if (game.getLaws().containsKey("absol_government")) count = 0;
                else if (parts.length == 4)
                    count = TheodisiMonumentsHandler.cathedralVotes(game, player, parts[3], count);
                if (count == 0) continue;
            } else if (flavor.contains("planet")) {
                count = AgendaHelper.getSpecificPlanetsVoteWorth(player, game, secondHalf);
            } else {
                count = Integer.parseInt(thing.split("_")[1]);
            }
            if (flavor.contains("tg") && !flavor.contains("dsgh")) {
                if (game.playerHasLeaderUnlockedOrAlliance(player, "hacancommander")) {
                    votes += count * 2;
                } else {
                    votes += count;
                }
            } else {
                votes += count;
            }
            msg.append("> ");
            switch (flavor) {
                case "tg" -> {
                    int tgVotes = game.playerHasLeaderUnlockedOrAlliance(player, "hacancommander") ? tg * 2 : tg;
                    appendVoteLine(
                            msg,
                            Msg.of("agenda.spentVotes.tradeGoods")
                                    .with("count", tg)
                                    .with("votes", tgVotes),
                            lang,
                            game);
                }
                case "infantry" ->
                    appendVoteLine(
                            msg,
                            Msg.of("agenda.spentVotes.infantry").with("count", player.getSpentInfantryThisWindow()),
                            lang,
                            game);
                case "xanships" ->
                    appendVoteLine(
                            msg,
                            Msg.of("agenda.spentVotes.xanShips")
                                    .with("ships", count / 4)
                                    .with("count", count),
                            lang,
                            game);
                case "planet" -> {
                    msg.append(Msg.of("agenda.spentVotes.planet")
                            .with("planet", getPlanetRepresentation(secondHalf, game))
                            .with("count", count)
                            .build(lang));
                    int extra = TheodisiMonumentsHandler.cathedralExtraVotes(game, player, secondHalf, count);
                    if (extra > 0)
                        msg.append(Msg.of("agenda.spentVotes.cathedral")
                                .with("extra", extra)
                                .build(lang));
                    msg.append(".\n");
                }
                case "absolShard" ->
                    appendVoteLine(msg, Msg.of("agenda.spentVotes.absolShard").with("count", count), lang, game);
                case "dsghotg" ->
                    appendVoteLine(msg, Msg.of("agenda.spentVotes.dsghotg").with("count", count), lang, game);
                case "absolsyncretone" ->
                    appendVoteLine(
                            msg, Msg.of("agenda.spentVotes.absolsyncretone").with("count", count), lang, game);
                case "augerscommander" ->
                    appendVoteLine(
                            msg, Msg.of("agenda.spentVotes.augerscommander").with("count", count), lang, game);
                case "zeal" ->
                    appendVoteLine(msg, Msg.of("agenda.spentVotes.zeal").with("count", count), lang, game);
                case "predictive" ->
                    appendVoteLine(msg, Msg.of("agenda.spentVotes.predictive").with("count", count), lang, game);
                case "specialVotes" ->
                    appendVoteLine(msg, Msg.of("agenda.spentVotes.specialVotes").with("count", count), lang, game);
                case "althingBarristers" ->
                    appendVoteLine(
                            msg, Msg.of("agenda.spentVotes.althingBarristers").with("count", count), lang, game);
                case "culturalRoot" ->
                    appendVoteLine(msg, Msg.of("agenda.spentVotes.culturalRoot").with("count", count), lang, game);
                case "stabilizationBeacon" -> {
                    msg.append(Msg.of("agenda.spentVotes.beacon")
                            .with("count", count)
                            .build(lang));
                    String[] parts = thing.split("_", 4);
                    int extra = TheodisiMonumentsHandler.cathedralExtraVotes(game, player, parts[3], count);
                    if (extra > 0)
                        msg.append(Msg.of("agenda.spentVotes.cathedral")
                                .with("extra", extra)
                                .build(lang));
                    msg.append(".\n");
                }
                case "letnevMonument" ->
                    appendVoteLine(
                            msg, Msg.of("agenda.spentVotes.letnevMonument").with("count", count), lang, game);
                case "arvaxiMonument" ->
                    appendVoteLine(
                            msg, Msg.of("agenda.spentVotes.arvaxiMonument").with("count", count), lang, game);
                case "muaatMonument" ->
                    appendVoteLine(
                            msg, Msg.of("agenda.spentVotes.muaatMonument").with("count", count), lang, game);
                case "representative" ->
                    appendVoteLine(msg, Msg.of("agenda.spentVotes.representativeGovernment"), lang, game);
                case "distinguished" ->
                    appendVoteLine(msg, Msg.of("agenda.spentVotes.distinguishedCouncilor"), lang, game);
                case "absolRexControlRepresentative" ->
                    appendVoteLine(msg, Msg.of("agenda.spentVotes.rexControl"), lang, game);
                case "publicSupport" -> appendVoteLine(msg, Msg.of("agenda.spentVotes.publicSupport"), lang, game);
                case "bloodPact" -> appendVoteLine(msg, Msg.of("agenda.spentVotes.bloodPact"), lang, game);
            }
        }
        int atokeraVotes = AtokeraAgent.getVotes(player, game);
        if (atokeraVotes > 0) {
            votes += atokeraVotes;
            if (!justVoteTotal) {
                appendVoteLine(msg, Msg.of("agenda.spentVotes.magruda").with("count", atokeraVotes), lang, game);
            }
        }
        // Dreaming Throne Commander
        if (votes > 0 && game.playerHasLeaderUnlockedOrAlliance(player, "dreamcommander")) {
            int count = DreamLeadersHandler.getDreamCommanderVoteCount(game, player);
            if (count > 0) {
                votes += count;
                if (!justVoteTotal) {
                    appendVoteLine(
                            msg, Msg.of("agenda.spentVotes.dreamingThrone").with("count", count), lang, game);
                }
            }
        }
        String outcome = game.getStoredValue("latestOutcomeVotedFor" + player.getFaction());
        String formattedOutcome = AgendaHelper.getAgendaOutcomeName(game, outcome, true);
        boolean isSecretOutcome = game.getCurrentAgendaInfo().contains("Secret")
                && Mapper.getSecretObjectivesJustNames().containsKey(outcome);
        String outcomeStyle;
        if (isSecretOutcome) {
            outcomeStyle = "secret";
        } else if (game.getCurrentAgendaInfo().contains("Elect Strategy Card")) {
            outcomeStyle = "strategyCard";
        } else {
            outcomeStyle = "plain";
        }
        if (justVoteTotal) {
            return "" + votes;
        }
        msg.append(Msg.of("agenda.spentVotes.total")
                .with("count", votes)
                .with("style", outcomeStyle)
                .with("outcome", formattedOutcome)
                .build(lang));

        return msg.toString();
    }

    private static void appendVoteLine(StringBuilder msg, Msg line, SupportedLanguage lang, Game game) {
        msg.append(line.build(lang)).append('\n');
    }

    public static void refreshPlanetsOnTheRevote(Player player, Game game) {
        List<String> spentThings = player.getSpentThingsThisWindow();
        int tg = player.getSpentTgsThisWindow();
        player.setTg(player.getTg() + tg);
        for (String thing : spentThings) {
            if (thing.startsWith(YinMonasteryHandler.SPENT_PREFIX)) {
                YinMonasteryHandler.resetPayment(game, player, thing);
                continue;
            }
            if (!thing.contains("_")) {
                BotLogger.warning(
                        new LogOrigin(player),
                        "Caught the following thing in the voting " + thing + " in game " + game.getName());
                continue;
            }
            String secondHalf = thing.split("_")[1];
            String flavor = thing.split("_")[0];
            if (flavor.contains("planet") && player.getExhaustedPlanets().contains(secondHalf)) {
                player.refreshPlanet(secondHalf);
            }
        }
        player.resetSpentThings();
    }

    public static boolean doesListContainButtonID(List<Button> buttons, String buttonID) {
        for (Button button : buttons) {
            if (button.getCustomId().equalsIgnoreCase(buttonID)) {
                return true;
            }
        }
        return false;
    }

    public static void refreshPlanetsOnTheRespend(Player player, Game game) {
        List<String> spentThings = new ArrayList<>(player.getSpentThingsThisWindow());
        int tg = player.getSpentTgsThisWindow();
        int kaldurCapturedInfantry = KaltrimTechHandler.getCapturedInfantrySpent(player);

        player.setTg(player.getTg() + tg);
        if (kaldurCapturedInfantry > 0) {
            player.getNombox()
                    .addUnit(Units.getUnitKey(UnitType.Infantry, player.getColorID()), kaldurCapturedInfantry);
            player.getSpentThingsThisWindow().removeIf(thing -> thing.startsWith("kaldurCapturedInfantry_"));
        }
        for (String thing : spentThings) {
            if (thing.startsWith(YinMonasteryHandler.SPENT_PREFIX)) {
                YinMonasteryHandler.resetPayment(game, player, thing);
                player.removeSpentThing(thing);
                continue;
            }
            if (thing.contains("tg_")) {
                player.removeSpentThing(thing);
            }
            if (thing.startsWith("blacktfCapturedInfantry_")) {
                player.removeSpentThing(thing);
            }
            if (thing.contains("_")) {
                continue;
            }

            if (player.getExhaustedPlanets().contains(thing)) {
                player.refreshPlanet(thing);
                player.removeSpentThing(thing);
            }
        }
        game.setStoredValue("resetSpend", "no");
        PriorityRequisitionLLButtonHandler.clear(game, player);
        SharedResourcesLLButtonHandler.clear(game, player);
    }

    public static String paymentPromptWithSpentThings(String prompt, Player player, Game game, String resOrInfOrBoth) {
        if (player.getSpentThingsThisWindow().isEmpty()) {
            return prompt;
        }
        String header = Msg.of("tactical.production.discountsAlreadyApplied").build(Lang.of(player)) + "\n";
        String withSpentThings = prompt + "\n" + buildSpentThingsMessage(player, game, resOrInfOrBoth, header);
        return withSpentThings.length() <= Message.MAX_CONTENT_LENGTH ? withSpentThings : prompt;
    }

    public static String buildSpentThingsMessage(Player player, Game game, String resOrInfOrBoth) {
        String header = Msg.of("common.payment.header")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(Lang.of(game))
                + "\n";
        return buildSpentThingsMessage(player, game, resOrInfOrBoth, header);
    }

    private static String buildSpentThingsMessage(Player player, Game game, String resOrInfOrBoth, String header) {
        String message = buildSpentThingsMessage(player, game, resOrInfOrBoth, header, false);
        if (message.length() <= Message.MAX_CONTENT_LENGTH) {
            return message;
        }
        return buildSpentThingsMessage(player, game, resOrInfOrBoth, header, true);
    }

    private static String buildSpentThingsMessage(
            Player player, Game game, String resOrInfOrBoth, String header, boolean withoutPlanetEmojis) {
        Function<String, String> planetWithResourcesAndInfluence = withoutPlanetEmojis
                ? planet -> getPlanetRepresentation(planet, game)
                : planet -> getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game);
        Function<String, String> planetWithResources = withoutPlanetEmojis
                ? planet -> getPlanetRepresentation(planet, game)
                : planet -> getPlanetRepresentationPlusEmojiPlusResources(planet, game);
        Function<String, String> planetWithInfluence = withoutPlanetEmojis
                ? planet -> getPlanetRepresentation(planet, game)
                : planet -> getPlanetRepresentationPlusEmojiPlusInfluence(planet, game);
        List<String> spentThings = player.getSpentThingsThisWindow();
        SupportedLanguage lang = Lang.of(game);
        StringBuilder msg = new StringBuilder(header);
        int res = 0;
        int inf = 0;
        if (resOrInfOrBoth.contains("tech")) {
            resOrInfOrBoth = resOrInfOrBoth.replace("tech", "");
        }
        boolean countInfluenceAsResources =
                "res".equalsIgnoreCase(resOrInfOrBoth) && EmergencyAppropriationsLLButtonHandler.isActive(game, player);
        boolean countResourcesAsInfluence =
                "inf".equalsIgnoreCase(resOrInfOrBoth) && WildlifePreservationLLButtonHandler.isActive(game, player);
        int regularTradeGoods = player.getSpentTgsThisWindow();
        int hamitsTreasureTradeGoods = BeansRelicHandler.getHamitsTreasureSpent(player);
        int tg = regularTradeGoods + hamitsTreasureTradeGoods;
        int kaldurCapturedInfantry = KaltrimTechHandler.getCapturedInfantrySpent(player);
        boolean xxchaHero = player.hasLeaderUnlocked("xxchahero");
        boolean xxchaBt = player.hasUnlockedBreakthrough("xxchabt");
        int bestRes = 0;
        int keleresAgent = 0;
        List<String> planetsSpent = new ArrayList<>();
        for (String thing : spentThings) {
            boolean found = false;
            if (thing.startsWith(YinMonasteryHandler.SPENT_PREFIX)) {
                String[] parts = thing.substring(YinMonasteryHandler.SPENT_PREFIX.length())
                        .split("_", 2);
                if (parts.length == 2) {
                    int amount = Integer.parseInt(parts[0]);
                    inf += amount;
                    msg.append("> Damaged Yin Monastery on ")
                            .append(getPlanetRepresentation(parts[1], game))
                            .append(" for ")
                            .append(amount)
                            .append(" influence\n");
                }
                found = true;
            }
            if (thing.startsWith("beansResearchGrant_")) {
                int amount = Integer.parseInt(thing.substring("beansResearchGrant_".length()));
                msg.append("> Used _Research Grant_ for ").append(amount).append(" resources\n");
                res += amount;
                found = true;
            }
            switch (thing) {
                case "bepnmigo" -> {
                    msg.append("> Used _Extraction Science_ as a technology specialty\n");
                    found = true;
                }
                case "sarween" -> {
                    appendPaymentLine(
                            msg,
                            Msg.of("common.payment.sarweenTools").with("emoji", TechEmojis.CyberneticTech),
                            lang,
                            game);
                    res += 1;
                    found = true;
                }
                case IxthLegendaryButtonHandler.IMPERIAL_SHIPYARD_SPENT_THING -> {
                    msg.append("> Used _Imperial Shipyard_\n");
                    res += 1;
                    found = true;
                }
                case "sledfactories" -> {
                    appendPaymentLine(
                            msg,
                            Msg.of("common.payment.sledFactories")
                                    .with("ability", Arg.model(ModelType.TECHNOLOGY, "tf-sledfactories"))
                                    .with("emoji", TechEmojis.CyberneticTech),
                            lang,
                            game);
                    res += 2;
                    found = true;
                }
                case "absol_sarween" -> {
                    int sarweenVal = 1 + calculateCostOfProducedUnits(player, game, true) / 10;
                    msg.append("> Used _Sarween Tools_ " + TechEmojis.CyberneticTech + " for ")
                            .append(sarweenVal)
                            .append(" resources\n");
                    res += sarweenVal;
                    found = true;
                }
            }
            if (thing.startsWith("usurpersLease_")) {
                int additionalInfluence = Integer.parseInt(thing.substring("usurpersLease_".length()));
                msg.append("> Used _The Usurper's Lease_ for ")
                        .append(additionalInfluence)
                        .append(" additional influence.\n");
                inf += additionalInfluence;
                found = true;
            }
            if (thing.startsWith("naturesboon_")) {
                String planetName = thing.substring("naturesboon_".length());
                Planet planet = game.getPlanetsInfo().get(AliasHandler.resolvePlanet(planetName));
                if (planet != null) {
                    msg.append("> Used _Nature's Boon_ for ")
                            .append(planetWithResourcesAndInfluence.apply(planetName))
                            .append('\n');
                    if ("inf".equalsIgnoreCase(resOrInfOrBoth)) {
                        inf += planet.getResources();
                    } else if ("both".equalsIgnoreCase(resOrInfOrBoth)) {
                        res += planet.getInfluence();
                        inf += planet.getResources();
                    } else {
                        res += planet.getInfluence();
                    }
                }
                found = true;
            }
            if (thing.startsWith("stabilizationBeacon_")) {
                String[] parts = thing.split("_", 4);
                if (parts.length == 4 && spentThings.contains(parts[3])) {
                    int resources = Integer.parseInt(parts[1]);
                    int influence = Integer.parseInt(parts[2]);
                    if ("inf".equalsIgnoreCase(resOrInfOrBoth)) {
                        inf += resources;
                        msg.append("> Used _Stabilization Beacon_ for ")
                                .append(resources)
                                .append(" additional influence\n");
                    } else if ("both".equalsIgnoreCase(resOrInfOrBoth)) {
                        res += influence;
                        inf += resources;
                        msg.append("> Used _Stabilization Beacon_ for ")
                                .append(influence)
                                .append(" additional resources and ")
                                .append(resources)
                                .append(" additional influence\n");
                    } else {
                        res += influence;
                        msg.append("> Used _Stabilization Beacon_ for ")
                                .append(influence)
                                .append(" additional resources\n");
                    }
                }
                found = true;
            }
            if (thing.startsWith("pseudomorphism_")) {
                String planetName = thing.substring("pseudomorphism_".length());
                Planet planet = game.getPlanetsInfo().get(AliasHandler.resolvePlanet(planetName));
                if (planet != null) {
                    msg.append("> Used **Pseudomorphism** with ")
                            .append(planetWithResourcesAndInfluence.apply(planetName))
                            .append(" for a ")
                            .append(planet.getInfluence())
                            .append(" discount\n");
                    res += planet.getInfluence();
                }
                found = true;
            }
            if (thing.startsWith("blacktfCapturedInfantry_")) {
                found = true;
            }
            if (thing.startsWith("kaldurCapturedInfantry_")) {
                found = true;
            }
            if (!found
                    && !thing.contains("tg_")
                    && !thing.contains("boon")
                    && !thing.contains("warmachine")
                    && !WarEconomiesHandler.PRODUCTION_MARKER.equals(thing)
                    && !MycoharmoniesHandler.DISCOUNT.equals(thing)
                    && !MigoHarvestHandler.YELLOW_HARVEST_DISCOUNT.equals(thing)
                    && !thing.startsWith("broodpod_")
                    && !AxisPromissoryHandler.PRODUCTION_MARKER.equals(thing)
                    && !thing.contains("hydromorphicTidesOfCreation")
                    && !thing.contains("manifest")
                    && !thing.contains("ghostbt")
                    && !thing.contains("liquidation")
                    && !thing.contains("tyrisbt")
                    && !thing.contains("dwsDiscount")
                    && !thing.contains("aida")
                    && !thing.contains("arcanumRunebound")
                    && !thing.contains("hamitstreasure_")
                    && !thing.contains("commander")
                    && !thing.contains("agent")
                    && !thing.contains("Agent")) {
                Planet planet = game.getPlanetsInfo().get(AliasHandler.resolvePlanet(thing));
                msg.append("> ");
                if (planet == null) {
                    if (thing.contains("comm")) {
                        int comms = Integer.parseInt(StringUtils.substringAfter(thing, "_"));
                        keleresAgent += comms;
                        msg.append(Msg.of("common.payment.keleresAgent")
                                        .with("count", comms)
                                        .build(lang))
                                .append('\n');
                    } else {
                        msg.append(thing).append('\n');
                    }
                } else {
                    if (planetsSpent.contains(thing)) {
                        continue;
                    } else {
                        planetsSpent.add(thing);
                    }
                    Planet resourceDonor = SharedResourcesLLButtonHandler.getResourceDonor(game, player, thing);
                    int resourceValue = resourceDonor == null ? planet.getResources() : resourceDonor.getResources();
                    Tile t = game.getTileFromPlanet(planet.getName());
                    if (t != null && !t.isHomeSystem(game)) {
                        if (planet.getResources() > bestRes) {
                            bestRes = planet.getResources();
                        }
                    }
                    int gledgeMech = 0;
                    if (player.hasUnit("gledge_mech") && !xxchaHero && !xxchaBt) {
                        gledgeMech = planet.getUnitCount(UnitType.Mech, player);
                        res += Math.min(gledgeMech, planet.getInfluence());
                    }
                    if ("res".equalsIgnoreCase(resOrInfOrBoth)) {
                        if (xxchaHero) {
                            msg.append(planetWithResourcesAndInfluence.apply(thing))
                                    .append('\n');
                            res += planet.getSumResourcesInfluence();
                        } else if (xxchaBt) {
                            msg.append(planetWithResourcesAndInfluence.apply(thing))
                                    .append('\n');
                            res += planet.getMaxResInf();
                        } else {
                            if (countInfluenceAsResources) {
                                msg.append(Msg.of("common.payment.emergency")
                                                .with("planet", planetWithResourcesAndInfluence.apply(thing))
                                                .build(lang))
                                        .append('\n');
                                resourceValue = planet.getMaxResInf();
                            } else if (Math.min(gledgeMech, planet.getInfluence()) > 0) {
                                msg.append(planetWithResourcesAndInfluence.apply(thing))
                                        .append('\n');
                            } else {
                                msg.append(planetWithResources.apply(thing));
                                if (resourceDonor != null) {
                                    msg.append(Msg.of("common.payment.shared")
                                            .with("count", resourceValue)
                                            .build(lang));
                                }
                                msg.append('\n');
                            }
                            res += resourceValue;
                        }
                    } else if ("inf".equalsIgnoreCase(resOrInfOrBoth)) {
                        if (xxchaHero) {
                            msg.append(planetWithResourcesAndInfluence.apply(thing))
                                    .append('\n');
                            inf += planet.getSumResourcesInfluence();
                        } else if (xxchaBt) {
                            msg.append(planetWithResourcesAndInfluence.apply(thing))
                                    .append('\n');
                            inf += planet.getMaxResInf();
                        } else {
                            if (countResourcesAsInfluence) {
                                msg.append(Msg.of("common.payment.wildlife")
                                                .with("planet", planetWithResourcesAndInfluence.apply(thing))
                                                .build(lang))
                                        .append('\n');
                                inf += planet.getMaxResInf();
                            } else {
                                msg.append(planetWithInfluence.apply(thing)).append('\n');
                                inf += planet.getInfluence();
                            }
                        }
                    } else if ("freelancers".equalsIgnoreCase(resOrInfOrBoth)) {
                        msg.append(planetWithResourcesAndInfluence.apply(thing)).append('\n');
                        if (xxchaHero) {
                            res += planet.getSumResourcesInfluence();
                        } else if (xxchaBt) {
                            res += planet.getMaxResInf();
                        } else {
                            res += planet.getMaxResInf();
                        }
                    } else {
                        msg.append(planetWithResourcesAndInfluence.apply(thing)).append('\n');
                        if (xxchaHero) {
                            inf += planet.getSumResourcesInfluence();
                            res += planet.getSumResourcesInfluence();
                        } else if (xxchaBt) {
                            inf += planet.getMaxResInf();
                            res += planet.getMaxResInf();
                        } else {
                            inf += planet.getInfluence();
                            res += resourceValue;
                        }
                    }
                }
            } else {
                if (thing.contains("dwsDiscount")) {
                    String faction = thing.replace("dwsDiscount_", "");
                    boolean ownDiscount = !game.isFowMode() && "deepwrought".equals(faction);
                    boolean hidden = game.isFowMode() || "someone".equals(faction);
                    appendPaymentLine(
                            msg,
                            Msg.of("common.payment.aello")
                                    .with("source", ownDiscount ? "none" : hidden ? "hidden" : "named")
                                    .with(
                                            "player",
                                            ownDiscount || hidden
                                                    ? Msg.EMPTY
                                                    : Arg.player(
                                                            game.getPlayerFromColorOrFaction(faction),
                                                            Arg.PlayerForm.REPRESENTATION_NO_PING))
                                    .with("emoji", MiscEmojis.Resources_1),
                            lang,
                            game);
                    res += 1;
                }
                if ("boon".equals(thing)) {
                    appendPaymentLine(
                            msg, Msg.of("common.payment.boon").with("emoji", ExploreEmojis.Relic), lang, game);
                    res += 1;
                }
                if (thing.contains("warmachine")) {
                    appendPaymentLine(
                            msg,
                            Msg.of("common.payment.warMachine").with("emoji", CardEmojis.getACEmoji(game)),
                            lang,
                            game);
                    res += 1;
                    if (game.isWildWildGalaxyMode()) {
                        res += 4;
                    }
                }
                if (AxisPromissoryHandler.PRODUCTION_MARKER.equals(thing)) {
                    msg.append("> Used _Industry Secrets_ for a 1-resource discount\n");
                    res += 1;
                }
                if (thing.startsWith("broodpod_")) {
                    int discount = player.getSpentThingCount("broodpod") * 3;
                    msg.append("> Used _Brood Pod_ for a ").append(discount).append(" resource discount\n");
                    res += discount;
                }
                if (MycoharmoniesHandler.DISCOUNT.equals(thing)) {
                    msg.append("> Used _Mycoharmonies_ for a 3-resource discount\n");
                    res += 3;
                }
                if (MigoHarvestHandler.YELLOW_HARVEST_DISCOUNT.equals(thing)) {
                    msg.append("> Used _Biomechanical Splicing_ for a 1-resource discount\n");
                    res += 1;
                }
                if (thing.startsWith("hydromorphicTidesOfCreation_")) {
                    int discount = HydromorphicCardHandler.getTidesOfCreationCostDiscount(player);
                    appendPaymentLine(msg, Msg.of("common.payment.tides").with("count", discount), lang, game);
                }
                if (thing.contains("manifest")) {
                    appendPaymentLine(
                            msg,
                            Msg.of("common.payment.manifest").with("emoji", CardEmojis.getACEmoji(game)),
                            lang,
                            game);
                    res += 3;
                }
                if ("tyrisbt".equals(thing)) {
                    res += 1;
                    appendPaymentLine(msg, Msg.of("common.payment.nonLinear"), lang, game);
                }
                if (thing.contains("ghostbt")) {
                    int wormholes =
                            thing.replace("ghostbt", "").isEmpty() ? 0 : Integer.parseInt(thing.replace("ghostbt", ""));
                    res += wormholes;
                    appendPaymentLine(
                            msg,
                            Msg.of("common.payment.particleSynthesis")
                                    .with("count", wormholes)
                                    .with("emoji", FactionEmojis.Ghost),
                            lang,
                            game);
                }
                if (thing.contains("liquidation")) {
                    int reduce = thing.replace("liquidation", "").isEmpty()
                            ? 0
                            : Integer.parseInt(thing.replace("liquidation", ""));
                    res += reduce * 2;
                    appendPaymentLine(msg, Msg.of("common.payment.liquidation").with("count", reduce * 2), lang, game);
                }
                if (thing.contains("aida")) {
                    Msg aida = Msg.of("common.payment.aiDevelopmentAlgorithm").with("emoji", TechEmojis.WarfareTech);
                    if (thing.contains("_")) {
                        int upgrades = ButtonHelper.getNumberOfUnitUpgrades(player);
                        res += upgrades;
                        aida = aida.with("use", "resources").with("count", upgrades);
                    } else {
                        aida = aida.with("use", "prerequisite").with("count", 0);
                    }
                    msg.append(aida.build(lang)).append('\n');
                }
                if (thing.contains("arcanumRunebound")) {
                    appendPaymentLine(msg, Msg.of("common.payment.sentinel"), lang, game);
                }
                if (thing.contains("commander") || thing.contains("Gledge Agent")) {
                    msg.append("> ").append(thing).append('\n');
                } else if (thing.contains("winnuagent")) {
                    appendPaymentLine(msg, Msg.of("common.payment.winnuAgent"), lang, game);
                    res += 2;
                } else if (thing.contains("lunariumagent")) {
                    appendPaymentLine(msg, Msg.of("common.payment.lunarium"), lang, game);
                    res += 1;
                } else if (thing.contains("Zealots Agent")) {
                    msg.append("> ")
                            .append(thing)
                            .append("(Best resources found were ")
                            .append(bestRes)
                            .append(")\n");
                    inf += bestRes;
                } else if (thing.contains("Agent")) {
                    msg.append("> ").append(thing).append('\n');
                }
            }
        }
        int priorityRequisitionDiscount = PriorityRequisitionLLButtonHandler.getDiscount(game, player);
        if (priorityRequisitionDiscount > 0
                && ("res".equalsIgnoreCase(resOrInfOrBoth) || "both".equalsIgnoreCase(resOrInfOrBoth))) {
            res += priorityRequisitionDiscount;
            appendPaymentLine(
                    msg,
                    Msg.of("common.payment.priorityRequisition").with("count", priorityRequisitionDiscount),
                    lang,
                    game);
        }
        res += tg + keleresAgent + kaldurCapturedInfantry;
        inf += tg + keleresAgent + kaldurCapturedInfantry;
        if (regularTradeGoods > 0) {
            appendPaymentLine(
                    msg,
                    Msg.of("common.payment.tradeGoods")
                            .with("count", regularTradeGoods)
                            .with("emoji", MiscEmojis.getTGorNomadCoinEmoji(game))
                            .with("before", player.getTg() + regularTradeGoods)
                            .with("after", player.getTg()),
                    lang,
                    game);
        }
        if (hamitsTreasureTradeGoods > 0) {
            appendPaymentLine(msg, Msg.of("common.payment.hamit").with("count", hamitsTreasureTradeGoods), lang, game);
        }
        if (kaldurCapturedInfantry > 0) {
            appendPaymentLine(msg, Msg.of("common.payment.kaldur").with("count", kaldurCapturedInfantry), lang, game);
        }
        if (player.hasTech("mc") && regularTradeGoods + keleresAgent + kaldurCapturedInfantry > 0) {
            res += regularTradeGoods + keleresAgent + kaldurCapturedInfantry;
            inf += regularTradeGoods + keleresAgent + kaldurCapturedInfantry;
            appendPaymentLine(msg, Msg.of("common.payment.mirrorComputing"), lang, game);
        }

        if ("res".equalsIgnoreCase(resOrInfOrBoth)) {
            if (player.hasAbility("amalgamation")
                    && !game.getStoredValue("amalgAmount").isEmpty()) {
                double existingDiscount = Double.parseDouble(game.getStoredValue("amalgAmount")) + 0.5;
                int discount = (int) existingDiscount;
                res += discount;
                appendPaymentLine(msg, Msg.of("common.payment.amalgamation").with("count", discount), lang, game);
            }
            int blacktfInfantry = TwilightsFallMonumentsButtonHandler.getBlacktfCapturedInfantrySpent(game, player);
            if (blacktfInfantry > 0) {
                res += blacktfInfantry;
                appendPaymentLine(
                        msg, Msg.of("common.payment.fleshCathedral").with("count", blacktfInfantry), lang, game);
            }
            int tombResonanceDiscount = ChoirTechHandler.getTombResonanceProductionDiscount(game, player);
            if (tombResonanceDiscount > 0) {
                appendPaymentLine(
                        msg,
                        Msg.of("common.payment.lastPassage")
                                .with("count", tombResonanceDiscount)
                                .with("emoji", TechEmojis.CyberneticTech),
                        lang,
                        game);
            }
            String buildCost = game.getStoredValue("producedUnitCostFor" + player.getFaction());
            Integer amount = buildCost.isEmpty() ? null : Integer.parseInt(buildCost);
            msg.append(Msg.of("common.payment.totalResources")
                    .with("count", res)
                    .with("buildCost", amount == null ? "none" : "known")
                    .with("cost", amount == null ? 0 : amount)
                    .build(lang));
            if (amount != null && amount > res) {
                msg.append(".\n")
                        .append(Msg.of("common.payment.notEnoughResources").build(lang));
            }
            msg.append(".");
        } else if ("inf".equalsIgnoreCase(resOrInfOrBoth)) {
            msg.append(
                    Msg.of("common.payment.totalInfluence").with("count", inf).build(lang));
        } else if ("freelancers".equalsIgnoreCase(resOrInfOrBoth)) {
            msg.append(Msg.of("common.payment.freelancers").with("count", res).build(lang));
        } else {
            msg.append(Msg.of("common.payment.totalBoth")
                    .with("count", res)
                    .with("influence", inf)
                    .with("combined", Arg.yesNo(xxchaHero))
                    .build(lang));
            if (xxchaBt && !xxchaHero) {
                msg.append('\n').append(Msg.of("common.payment.archonsGift").build(lang));
            }
        }
        return msg.toString();
    }

    private static void appendPaymentLine(StringBuilder msg, Msg line, SupportedLanguage lang, Game game) {
        msg.append("> ").append(line.build(lang)).append('\n');
    }

    private static void appendFleetAndCapacitySummaries(
            StringBuilder msg, Player player, Game game, List<String> uniquePlaces) {
        uniquePlaces.stream()
                .map(place -> place.split("_")[0])
                .distinct()
                .map(game::getTileByPosition)
                .filter(Objects::nonNull)
                .forEach(tile -> {
                    String summary = ButtonHelper.fleetAndCapacitySummary(player, game, tile);
                    if (!summary.isEmpty()) {
                        msg.append("-# ")
                                .append(tile.getRepresentationForButtons(game, player))
                                .append(": ")
                                .append(summary)
                                .append('\n');
                    }
                });
    }

    public static String buildProducedUnitsMessage(Player player, Game game) {
        Map<String, Integer> producedUnits = player.getCurrentProducedUnits();
        SupportedLanguage lang = Lang.of(player);
        StringBuilder msg = new StringBuilder();
        List<String> uniquePlaces = new ArrayList<>();
        Tile activeSystem = game.getTileByPosition(game.getActiveSystem());
        for (String unit : producedUnits.keySet()) {
            String tilePos = unit.split("_")[1];
            String planetOrSpace = unit.split("_")[2];
            if (!uniquePlaces.contains(tilePos + "_" + planetOrSpace)) {
                uniquePlaces.add(tilePos + "_" + planetOrSpace);
            }
        }
        Tile tile = null;
        for (String uniquePlace : uniquePlaces) {
            String tilePos2 = uniquePlace.split("_")[0];
            String planetOrSpace2 = uniquePlace.split("_")[1];
            tile = game.getTileByPosition(tilePos2);
            StringBuilder localPlace = new StringBuilder();
            localPlace
                    .append(producingPlaceHeader(player, game, tile, planetOrSpace2, msg.isEmpty())
                            .build(lang))
                    .append('\n');
            for (Map.Entry<String, Integer> entry : producedUnits.entrySet()) {
                String unit = entry.getKey();
                String tilePos = unit.split("_")[1];
                String planetOrSpace = unit.split("_")[2];
                String un = unit.split("_")[0];
                UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(un), player.getColor());
                UnitModel removedUnit =
                        player.getUnitsByAsyncID(unitKey.asyncID()).getFirst();
                if (uniquePlace.equalsIgnoreCase(tilePos + "_" + planetOrSpace)) {
                    if (entry.getValue() < 10) {
                        localPlace
                                .append("> ")
                                .repeat(
                                        Objects.requireNonNull(
                                                removedUnit.getUnitEmoji().toString()),
                                        entry.getValue())
                                .append('\n');
                    } else {
                        localPlace
                                .append("> ")
                                .append(entry.getValue())
                                .append("x ")
                                .append(removedUnit.getUnitEmoji())
                                .append('\n');
                    }
                }
            }
            msg.append(localPlace);
        }
        appendFleetAndCapacitySummaries(msg, player, game, uniquePlaces);
        int cost = calculateCostOfProducedUnits(player, game, true);
        int unitCount = calculateCostOfProducedUnits(player, game, false);
        boolean desperadosExemption = player.hasAbility("desperados")
                && !game.getStoredValue(DESPERADOS_PRODUCTION + player.getFaction())
                        .isEmpty()
                && producedUnits.entrySet().stream()
                        .anyMatch(entry -> entry.getValue() > 0
                                && Units.findUnitType(entry.getKey().split("_", 2)[0]) == UnitType.Destroyer);
        int productionCount = unitCount - (desperadosExemption ? 1 : 0);
        if (unitCount <= 1) {
            msg.append(Msg.of("tactical.production.summary.cost")
                    .with("cost", cost)
                    .build(lang));
        } else {
            int solBtLimit = 0;
            if (player.hasUnlockedBreakthrough("solbt")) {
                solBtLimit = player.getSpentThingsThisWindow().stream()
                        .map(str -> str.split("_"))
                        .filter(arr -> "solBtBuild".equalsIgnoreCase(arr[0]))
                        .map(arr -> arr[2])
                        .map(Integer::parseInt)
                        .findAny()
                        .orElse(0);
            }
            if (solBtLimit > 0) {
                msg.append(productionTotal("tactical.production.summary.totalBellumLimit", unitCount, cost)
                        .with("limit", solBtLimit)
                        .build(lang));
                if (solBtLimit < unitCount) {
                    msg.append('\n')
                            .append(Msg.of("tactical.production.summary.overBellumLimit")
                                    .with("limit", solBtLimit)
                                    .build(lang));
                }
            } else if ((tile != null
                            && player.getSpentThingsThisWindow().contains(WarEconomiesHandler.PRODUCTION_MARKER))
                    || (activeSystem != null
                            && ((tile == activeSystem && getProductionValue(player, game, tile, false) > 0)
                                    || XinTechHandler.getVeiledNetworkingStarProductionValue(player, game, tile)
                                            > 0))) {
                if (player.getSpentThingsThisWindow().contains(WarEconomiesHandler.PRODUCTION_MARKER)
                        || (!player.hasUnit("arborec_mech")
                                && !player.hasUnit("arborec_infantry")
                                && !player.hasUnit("tf-lataniwarrior")
                                && !player.hasUnit("deepwrought_mech")
                                && !player.hasUnit("arborec_infantry2")
                                && !player.hasUnit("arvaxi_mech"))) {

                    int productionLimit;
                    productionLimit = Math.max(
                            getProductionValue(player, game, tile, false),
                            XinTechHandler.getVeiledNetworkingStarProductionValue(player, game, tile));
                    boolean warM = player.getSpentThingsThisWindow().contains("warmachine");
                    if (warM) {
                        productionLimit += 4;
                    }
                    if (player.getSpentThingsThisWindow().contains(AxisPromissoryHandler.PRODUCTION_MARKER)) {
                        productionLimit += 4;
                    }
                    if (player.getSpentThingsThisWindow().contains(WarEconomiesHandler.PRODUCTION_MARKER)) {
                        productionLimit += 4;
                    }
                    for (String spent : player.getSpentThingsThisWindow()) {
                        if (spent.startsWith("liquidation")
                                && !spent.replace("liquidation", "").isEmpty()) {
                            productionLimit -= Integer.parseInt(spent.replace("liquidation", ""));
                        }
                    }
                    if (game.playerHasLeaderUnlockedOrAlliance(player, "cabalcommander")) {
                        productionLimit += 2;
                    }
                    msg.append(productionTotal("tactical.production.summary.totalProductionLimit", unitCount, cost)
                            .with("limit", productionLimit)
                            .build(lang));
                    if (productionLimit < productionCount) {
                        msg.append('\n')
                                .append(Msg.of("tactical.production.summary.overProductionLimit")
                                        .with("limit", productionLimit)
                                        .build(lang));
                    }
                }
            } else {
                msg.append(productionTotal("tactical.production.summary.total", unitCount, cost)
                        .build(lang));
            }
        }
        if (desperadosExemption) {
            msg.append('\n')
                    .append(Msg.of("tactical.production.summary.desperados")
                            .with("count", productionCount)
                            .build(lang));
        }
        if (ArcanumBreakthroughHandler.hasPowerWordWishProductionDiscount(game, player)) {
            msg.append("\n-1 from Power Word: Wish");
        }
        if (ThurvialiLeadersHandler.hasThurvialiHeroProductionDiscount(game, player)) {
            msg.append("\n-4 from Synergistic Radiance");
        }
        if (player.hasPlanet("skarnath")
                && player.getExhaustedPlanetsAbilities().contains("skarnath")) {
            int neighborDiscount =
                    ThronesThroneHandler.getSkarnathDiscount(game, player, player.getCurrentProducedUnits());
            if (neighborDiscount > 0) {
                msg.append("\n-").append(neighborDiscount).append(" from Throne of Envy");
            }
        }
        if (game.isMonumentsMode()) {
            Tile myrrMonumentTile = MonumentsService.getMonumentTile(game, player, "myrr_monument");
            if (myrrMonumentTile != null
                    && uniquePlaces.stream()
                            .anyMatch(place -> place.startsWith(myrrMonumentTile.getPosition() + "_"))) {
                msg.append(
                        "\n-# _Assembly Line_: When this unit uses PRODUCTION, it can produce only one unit type, and the combined cost is reduced by the number of units it produces. This effect cannot be automated due to bot limitations.");
            }
            if (MonumentsService.isMonumentOnBoard(game, player, "rohdhna_monument")) {
                Tile monumentTile = MonumentsService.getMonumentTile(game, player, "rohdhna_monument");

                boolean productionIsInMonumentSystem = monumentTile != null
                        && !producedUnits.isEmpty()
                        && producedUnits.keySet().stream().anyMatch(producedUnit -> {
                            String[] parts = producedUnit.split("_", 3);
                            return parts.length == 3
                                    && monumentTile.getPosition().equals(parts[1]);
                        });

                if (productionIsInMonumentSystem) {
                    msg.append("\n-2 from Zha'Ren Foundry");
                }
            }
        }
        return msg.toString();
    }

    private static Msg producingPlaceHeader(
            Player player, Game game, Tile tile, String planetOrSpace, boolean firstPlace) {
        String system = tile.getRepresentationForButtons(game, player);
        boolean inSpace = "space".equalsIgnoreCase(planetOrSpace);
        String key;
        if (firstPlace) {
            key = inSpace ? "tactical.production.summary.firstSpace" : "tactical.production.summary.firstPlanet";
        } else {
            key = inSpace ? "tactical.production.summary.nextSpace" : "tactical.production.summary.nextPlanet";
        }
        Msg header = Msg.of(key)
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("system", system);
        if (inSpace) {
            return header;
        }
        return header.with("planet", getPlanetRepresentation(planetOrSpace, game));
    }

    private static Msg productionTotal(String key, int unitCount, int cost) {
        return Msg.of(key).with("count", unitCount).with("cost", cost);
    }

    public static void resetProducedUnits(Player player, Game game, GenericInteractionCreateEvent event) {
        Map<String, Integer> producedUnits = player.getCurrentProducedUnits();

        for (Map.Entry<String, Integer> entry : producedUnits.entrySet()) {
            String unit = entry.getKey();
            int amount = entry.getValue()
                    - MonumentsDSButtonHandler.getFlorzenStasisFightersInProduction(game, player, unit);
            if (amount < 1) {
                continue;
            }
            String tilePos = unit.split("_")[1];
            String planetOrSpace = unit.split("_")[2];
            if ("space".equalsIgnoreCase(planetOrSpace)) {
                planetOrSpace = "";
            } else {
                planetOrSpace = " " + planetOrSpace;
            }
            Tile tile = game.getTileByPosition(tilePos);
            String un = unit.split("_")[0];
            RemoveUnitService.removeUnits(
                    event, tile, game, player.getColor(), amount + " " + AliasHandler.resolveUnit(un) + planetOrSpace);
        }

        MonumentsDSButtonHandler.resetFlorzenStasisFighters(game, player);
        player.resetProducedUnits();
    }

    public static int getProductionValueOfUnit(Player player, Game game, Tile tile, UnitHolder holder, UnitKey key) {
        if (player == null
                || tile == null
                || holder == null
                || key == null
                || !player.unitBelongsToPlayer(key)
                || holder.getUnitCount(key) < 1) return 0;
        UnitModel unit = player.getPriorityUnitByAsyncID(key.asyncID(), holder);
        if (unit == null
                || (!player.hasTech("resjolr")
                        && ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, holder, unit))) return 0;

        int value = unit.getProductionValue();
        if ("iron_mech".equals(unit.getId()) && holder instanceof Planet planet) {
            value = (planet.getResources() + 1) / 2;
        }
        if (unit.getUnitType() == UnitType.Mech
                && "space".equals(holder.getName())
                && game.playerHasLeaderUnlockedOrAlliance(player, "ironcommander")) value = 1;
        if (unit.getUnitType() == UnitType.Mech
                && !player.hasTech("resjolr")
                && ButtonHelper.isLawInPlay(game, "articles_war")) value = 0;
        if (unit.getUnitType() == UnitType.Monument
                && MonumentsService.isMonumentOnBoard(game, player, "cheiran_monument")
                && tile == MonumentsService.getPlayerMonumentTile(game, player)
                && holder == MonumentsService.getPlayerMonumentPlanet(game, player)) {
            value = tile.getUnitHolders().values().stream()
                    .mapToInt(h -> h.countPlayersUnitsWithModelCondition(player, UnitModel::getIsStructure))
                    .sum();
            for (String position : Adjacency.of(game, player).forEffects().from(tile.getPosition())) {
                Tile adjacent = game.getTileByPosition(position);
                if (adjacent != null)
                    value += adjacent.getUnitHolders().values().stream()
                            .mapToInt(h -> h.countPlayersUnitsWithModelCondition(player, UnitModel::getIsStructure))
                            .sum();
            }
        }
        int flagshipValue = 0;
        if (unit.getUnitType() == UnitType.Flagship && player.ownsUnit("ghoti_flagship")) {
            flagshipValue += player.getFleetCC();
        }
        if (unit.getUnitType() == UnitType.Flagship && player.ownsUnit("myrr_flagship")) {
            flagshipValue += tile.getPlanetUnitHolders().stream()
                    .filter(planet -> player.getPlanets().contains(planet.getName()))
                    .mapToInt(Planet::getResources)
                    .max()
                    .orElse(0);
        }
        if (unit.getUnitType() == UnitType.Spacedock
                && (value == 2
                        || value == 4
                        || player.ownsUnit("mykomentori_spacedock2")
                        || player.ownsUnit("miltymod_spacedock2"))) {
            if (holder instanceof Planet planet) {
                value += player.hasUnit("celdauri_spacedock") || player.hasUnit("celdauri_spacedock2")
                        ? Math.max(planet.getResources(), planet.getInfluence())
                        : planet.getResources();
                if (player.hasUnit("axis_mech")
                        && !ButtonHelper.isLawInPlay(game, "articles_war")
                        && holder.getUnitCount(UnitType.Mech, player) > 0) value = Math.max(5, value);
            } else if (value == 2 || value == 4) {
                value = 0;
            }
            if (IsPlayerElectedService.isPlayerElected(game, player, "absol_minsindus")) value += 4;
        }
        if (value > 0 && player.hasRelic("boon_of_the_cerulean_god")) value++;
        if (value > 0
                && game.isCosmicPhenomenaeMode()
                && Adjacency.of(game, player).forEffects().from(tile.getPosition()).stream()
                        .map(game::getTileByPosition)
                        .anyMatch(adjacent -> adjacent != null && adjacent.isSupernova())) value++;
        if (value > 0 && player.hasAbility("synthesis")) value++;
        if (unit.getUnitType() == UnitType.Cruiser
                && player.hasUnit("atokera_cruiser")
                && player.hasAbility("synthesis")) value++;
        if (value > 0 && player.hasTech("pm_br")) value += 2;
        if (value > 0
                && holder instanceof Planet planet
                && planet.getTokenList().contains("attachment_beansworkforce.png")) {
            value += Math.max(1, planet.getInfluence());
        }
        return value + flagshipValue + XytherisLeadersHandler.getMyrixAgentBonus(game, player, tile, holder, key);
    }

    public static int getProductionValueOfUnitHolder(Player player, Game game, Tile tile, UnitHolder uH) {
        return getProductionValueOfUnitHolder(player, game, tile, uH, false);
    }

    public static int getProductionValueOfUnitHolder(
            Player player, Game game, Tile tile, UnitHolder uH, boolean unitsOnly) {
        int productionValueTotal = 0;
        boolean cosmicSuper = false;
        if (game.isCosmicPhenomenaeMode()) {
            for (String pos : FoWHelper.getAdjacentTiles(game, tile.getPosition(), player, false, true)) {
                Tile adjacentTile = game.getTileByPosition(pos);
                if (adjacentTile != null && adjacentTile.isSupernova()) {
                    cosmicSuper = true;
                    break;
                }
            }
        }
        for (UnitKey unit : uH.getUnits().keySet()) {
            if (unit.getColor().equalsIgnoreCase(player.getColor())) {
                if (unit.unitType() == UnitType.TyrantsLament
                        && player.getUnitsByAsyncID(unit.asyncID()).isEmpty()) {
                    player.addOwnedUnitByID("tyrantslament");
                }
                if (unit.unitType() == UnitType.PlenaryOrbital
                        && player.getUnitsByAsyncID(unit.asyncID()).isEmpty()) {
                    player.addOwnedUnitByID("plenaryorbital");
                }
                if (player.getUnitsByAsyncID(unit.asyncID()).isEmpty()) {
                    continue;
                }
                UnitModel unitModel = player.getPriorityUnitByAsyncID(unit.asyncID(), uH);
                if (!player.hasTech("resjolr")
                        && ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, uH, unitModel)) {
                    continue;
                }
                int productionValue = unitModel.getProductionValue();
                if ("iron_mech".equals(unitModel.getId()) && uH instanceof Planet planet) {
                    productionValue = (planet.getResources() + 1) / 2;
                }
                if (game.playerHasLeaderUnlockedOrAlliance(player, "ironcommander")
                        && unitModel.getUnitType() == UnitType.Mech
                        && "space".equals(uH.getName())) {
                    productionValue = 1;
                }
                if ("monument".equals(unitModel.getAsyncId())) {
                    if (MonumentsService.isMonumentOnBoard(game, player, "cheiran_monument")
                            && tile == MonumentsService.getPlayerMonumentTile(game, player)
                            && uH == MonumentsService.getPlayerMonumentPlanet(game, player)) {
                        int structures = tile.getUnitHolders().values().stream()
                                .mapToInt(holder ->
                                        holder.countPlayersUnitsWithModelCondition(player, UnitModel::getIsStructure))
                                .sum();

                        for (String adjacentPosition :
                                FoWHelper.getAdjacentTilesAndNotThisTile(game, tile.getPosition(), player, false)) {
                            Tile adjacentTile = game.getTileByPosition(adjacentPosition);
                            if (adjacentTile != null) {
                                structures += adjacentTile.getUnitHolders().values().stream()
                                        .mapToInt(holder -> holder.countPlayersUnitsWithModelCondition(
                                                player, UnitModel::getIsStructure))
                                        .sum();
                            }
                        }
                        productionValue = structures;
                    }
                }
                if ("fs".equals(unitModel.getAsyncId()) && player.ownsUnit("ghoti_flagship")) {
                    productionValueTotal += player.getFleetCC();
                }
                if ("fs".equals(unitModel.getAsyncId()) && player.ownsUnit("myrr_flagship")) {
                    productionValueTotal += tile.getPlanetUnitHolders().stream()
                            .filter(planet -> player.getPlanets().contains(planet.getName()))
                            .mapToInt(Planet::getResources)
                            .max()
                            .orElse(0);
                }
                if ("mech".equalsIgnoreCase(unitModel.getBaseType())
                        && !player.hasTech("resjolr")
                        && ButtonHelper.isLawInPlay(game, "articles_war")) {
                    productionValue = 0;
                }
                if ("sd".equals(unitModel.getAsyncId())
                        && (productionValue == 2
                                || productionValue == 4
                                || player.ownsUnit("mykomentori_spacedock2")
                                || player.ownsUnit("miltymod_spacedock2"))) {
                    if (uH instanceof Planet planet) {
                        if (player.hasUnit("celdauri_spacedock") || player.hasUnit("celdauri_spacedock2")) {
                            productionValue = Math.max(planet.getResources(), planet.getInfluence()) + productionValue;
                        } else {
                            productionValue = planet.getResources() + productionValue;
                        }
                        if (player.hasUnit("axis_mech")
                                && !ButtonHelper.isLawInPlay(game, "articles_war")
                                && uH.getUnitCount(UnitType.Mech, player) > 0) {
                            productionValue = Math.max(5, productionValue);
                        }
                    } else {
                        if (productionValue == 2 || productionValue == 4) {
                            productionValue = 0;
                        }
                    }
                    if (IsPlayerElectedService.isPlayerElected(game, player, "absol_minsindus")) {
                        productionValue += 4;
                    }
                }
                if (productionValue > 0 && player.hasRelic("boon_of_the_cerulean_god")) {
                    productionValue++;
                }
                if (productionValue > 0 && cosmicSuper) {
                    productionValue++;
                }
                if (productionValue > 0 && player.hasAbility("synthesis")) {
                    productionValue++;
                }
                if ("cruiser".equalsIgnoreCase(unitModel.getBaseType())
                        && player.hasUnit("atokera_cruiser")
                        && player.hasAbility("synthesis")) {
                    productionValue++;
                }
                if (productionValue > 0 && player.hasTech("pm_br")) {
                    productionValue += 2;
                }
                if (productionValue > 0
                        && uH instanceof Planet planet
                        && planet.getTokenList().contains("attachment_beansworkforce.png")) {
                    productionValue += Math.max(1, planet.getInfluence());
                }
                productionValueTotal += productionValue * uH.getUnits().get(unit);
                productionValueTotal += XytherisLeadersHandler.getMyrixAgentBonus(game, player, tile, uH, unit);
            } else {
                boolean graveholdControlled =
                        SarcosaBreakthroughHandler.canControlNeutralStructure(game, player, uH, unit);
                if (!ThurvialiTechHandler.canUseStructureOnPlanetContainingUnits(game, player, uH, unit)
                        && !graveholdControlled) {
                    continue;
                }
                Player structureOwner = game.getPlayerByColorID(unit.colorID()).orElse(null);
                UnitModel structure = graveholdControlled
                        ? SarcosaBreakthroughHandler.getControlledNeutralStructureModel(game, player, uH, unit)
                        : structureOwner == null ? null : structureOwner.getUnitFromUnitKey(unit);
                if (structure != null) {
                    int productionValue = structure.getProductionValue();
                    if (graveholdControlled && "sd".equals(structure.getAsyncId())) {
                        productionValue = 3;
                    }
                    if ("mech".equalsIgnoreCase(structure.getBaseType())
                            && !player.hasTech("resjolr")
                            && ButtonHelper.isLawInPlay(game, "articles_war")) {
                        productionValue = 0;
                    }
                    if ("sd".equals(structure.getAsyncId())
                            && (productionValue == 2
                                    || productionValue == 4
                                    || player.ownsUnit("mykomentori_spacedock2")
                                    || player.ownsUnit("miltymod_spacedock2"))) {
                        if (uH instanceof Planet planet) {
                            if (player.hasUnit("celdauri_spacedock") || player.hasUnit("celdauri_spacedock2")) {
                                productionValue =
                                        Math.max(planet.getResources(), planet.getInfluence()) + productionValue;
                            } else {
                                productionValue = planet.getResources() + productionValue;
                            }
                            if (player.hasUnit("axis_mech")
                                    && !ButtonHelper.isLawInPlay(game, "articles_war")
                                    && uH.getUnitCount(UnitType.Mech, player) > 0) {
                                productionValue = Math.max(5, productionValue);
                            }
                        } else if (productionValue == 2 || productionValue == 4) {
                            productionValue = 0;
                        }
                        if (IsPlayerElectedService.isPlayerElected(game, player, "absol_minsindus")) {
                            productionValue += 4;
                        }
                    }
                    if (productionValue > 0 && player.hasRelic("boon_of_the_cerulean_god")) {
                        productionValue++;
                    }
                    if (productionValue > 0 && cosmicSuper) {
                        productionValue++;
                    }
                    if (productionValue > 0 && player.hasAbility("synthesis")) {
                        productionValue++;
                    }
                    if (productionValue > 0
                            && uH instanceof Planet planet
                            && planet.getTokenList().contains("attachment_beansworkforce.png")) {
                        productionValue += Math.max(1, planet.getInfluence());
                    }
                    productionValueTotal += productionValue * uH.getUnits().get(unit);
                }
            }
        }
        if (uH instanceof Planet rootPlanet
                && player.hasUnlockedBreakthrough("vaettirbt")
                && player.getPlanets().contains(rootPlanet.getName())
                && VaettirAbilityHandler.hasRootToken(rootPlanet)) {
            productionValueTotal++;
        }

        if (unitsOnly) {
            return productionValueTotal;
        }
        productionValueTotal += ThirtyKExploreHooks.extraPlanetProduction(game, uH, productionValueTotal);
        if (uH instanceof Planet planet) {
            if (TaPromissoryHandler.planetHasAdvancedStructuralEngineering(planet)
                    && player.getPlanets().contains(planet.getName())) {
                productionValueTotal += Math.max(0, planet.getResources());
            }
        }
        String planet = uH.getName();
        int planetUnitVal = 0;
        if ("space".equals(uH.getName())) {
            if (tile.isSupernova()
                    && ((player.hasTech("mr") && (FoWHelper.playerHasUnitsInSystem(player, tile)))
                            || (player.hasTech("tf-mr")
                                    && !FoWHelper.otherPlayersHaveUnitsInSystem(player, tile, game)))) {
                productionValueTotal += 5;
            } else {
                if (player.hasTech("tf-mr")
                        && tile.containsPlayersUnitsWithKeyCondition(
                                player, unit -> unit.unitType() == UnitType.Warsun)) {
                    productionValueTotal += 5;
                }
            }
            if (player.hasUnlockedBreakthrough("ghostbt")
                    && !tile.getWormholes(game).isEmpty()
                    && FoWHelper.playerHasActualShipsInSystem(player, tile)) {
                productionValueTotal += tile.getWormholes(game).size();
            }
            if ((player.hasTech("tf-networkeddeployment") || player.hasTech("nc"))
                    && CommandCounterHelper.hasCC(player, tile)) {
                productionValueTotal++;
            }
            if (player.hasTech("benataudm")
                    && tile.isAnomaly(game, player)
                    && FoWHelper.playerHasUnitsInSystem(player, tile)) {
                productionValueTotal += 2;
            }
        }

        if (!player.getPlanets().contains(uH.getName())) {
            return productionValueTotal;
        }
        if (game.mecatols().contains(planet) && player.hasIIHQ() && player.controlsMecatol(true)) {
            productionValueTotal += 3;
            planetUnitVal = 3;
        }
        for (String token : uH.getTokenList()) {
            if (token.contains("orbital_foundries") && planetUnitVal < 2) {
                productionValueTotal += 2;
                if (player.hasRelic("boon_of_the_cerulean_god")) {
                    productionValueTotal++;
                }
                if (cosmicSuper) {
                    productionValueTotal++;
                }
                if (player.hasAbility("synthesis")) {
                    productionValueTotal++;
                }
                planetUnitVal = 2;
            }

            if (token.contains("factoryleaseh") && uH instanceof Planet p) {
                productionValueTotal += p.getResources();
                if (player.hasRelic("boon_of_the_cerulean_god")) {
                    productionValueTotal++;
                }
                if (player.hasAbility("synthesis")) {
                    productionValueTotal++;
                }
                if (cosmicSuper) {
                    productionValueTotal++;
                }
            }
            if (token.contains("factoryleasec") && uH instanceof Planet p) {
                productionValueTotal += p.getInfluence();
                if (player.hasRelic("boon_of_the_cerulean_god")) {
                    productionValueTotal++;
                }
                if (player.hasAbility("synthesis")) {
                    productionValueTotal++;
                }
                if (cosmicSuper) {
                    productionValueTotal++;
                }
            }
            if (token.contains("factoryleasei")) {
                productionValueTotal += tile.getPlanetUnitHolders().size() + 1;
                if (player.hasRelic("boon_of_the_cerulean_god")) {
                    productionValueTotal++;
                }
                if (player.hasAbility("synthesis")) {
                    productionValueTotal++;
                }
                if (cosmicSuper) {
                    productionValueTotal++;
                }
            }

            if (token.contains("automatons") && planetUnitVal < 3) {
                productionValueTotal -= planetUnitVal;
                planetUnitVal = 3;
                productionValueTotal += 3;
                if (player.hasRelic("boon_of_the_cerulean_god")) {
                    productionValueTotal++;
                }
                if (player.hasAbility("synthesis")) {
                    productionValueTotal++;
                }
                if (cosmicSuper) {
                    productionValueTotal++;
                }
            }
            if (token.contains("availyn")) {
                productionValueTotal += 3;
                if (player.hasRelic("boon_of_the_cerulean_god")) {
                    productionValueTotal++;
                }
                if (player.hasAbility("synthesis")) {
                    productionValueTotal++;
                }
                if (cosmicSuper) {
                    productionValueTotal++;
                }
            }

            if (token.contains("facilitycorefactory")) {
                planetUnitVal += 1;
                productionValueTotal += 1;
                if (player.hasRelic("boon_of_the_cerulean_god")) {
                    productionValueTotal++;
                }
                if (player.hasAbility("synthesis")) {
                    productionValueTotal++;
                }
                if (cosmicSuper) {
                    productionValueTotal++;
                }
            }
            if (token.contains("facilitynavalbase")) {
                planetUnitVal += 3;
                productionValueTotal += 3;
                if (player.hasRelic("boon_of_the_cerulean_god")) {
                    productionValueTotal++;
                }
                if (player.hasAbility("synthesis")) {
                    productionValueTotal++;
                }
                if (cosmicSuper) {
                    productionValueTotal++;
                }
            }
        }
        if (player.hasTech("absol_ah")
                && (uH.getUnitCount(UnitType.Pds, player.getColor()) > 0
                        || uH.getUnitCount(UnitType.Spacedock, player.getColor()) > 0)) {
            int structures = uH.getUnitCount(UnitType.Spacedock, player.getColor())
                    + uH.getUnitCount(UnitType.Pds, player.getColor());
            productionValueTotal += structures;
            planetUnitVal = structures;
            if (player.hasRelic("boon_of_the_cerulean_god")) {
                productionValueTotal++;
            }
            if (cosmicSuper) {
                productionValueTotal++;
            }
        }
        if (player.hasTech("ah")
                && planetUnitVal < 1
                && (uH.getUnitCount(UnitType.Pds, player.getColor()) > 0
                        || uH.getUnitCount(UnitType.Spacedock, player.getColor()) > 0
                        || (uH.getUnitCount(UnitType.Mech, player.getColor()) > 0) && player.hasAbility("byssus"))) {
            productionValueTotal += 1;
            planetUnitVal = 1;
            if (player.hasRelic("boon_of_the_cerulean_god")) {
                productionValueTotal++;
            }
            if (player.hasAbility("synthesis")) {
                productionValueTotal++;
            }
            if (cosmicSuper) {
                productionValueTotal++;
            }
        } else {
            if (player.hasTech("absol_ie")
                    && planetUnitVal < 1
                    && player.getPlanets().contains(uH.getName())) {
                productionValueTotal += 1;
                planetUnitVal = 1;
                if (player.hasRelic("boon_of_the_cerulean_god")) {
                    productionValueTotal++;
                }
                if (cosmicSuper) {
                    productionValueTotal++;
                }
            } else {
                if (player.getPlanets().contains(uH.getName())
                        && player.hasTech("dsbentg")
                        && planetUnitVal < 1
                        && (!uH.getTokenList().isEmpty()
                                || (Mapper.getPlanet(planet).getTechSpecialties() != null
                                        && !Mapper.getPlanet(planet)
                                                .getTechSpecialties()
                                                .isEmpty()))) {
                    productionValueTotal += 1;
                    if (player.hasRelic("boon_of_the_cerulean_god")) {
                        productionValueTotal++;
                    }
                    if (cosmicSuper) {
                        productionValueTotal++;
                    }
                    planetUnitVal = 1;
                }
                if (player.getReadiedPlanets().contains(uH.getName())
                        && player.hasAbility("synthesis")
                        && planetUnitVal < 1) {
                    productionValueTotal += 1;
                    if (player.hasRelic("boon_of_the_cerulean_god")) {
                        productionValueTotal++;
                    }
                    if (cosmicSuper) {
                        productionValueTotal++;
                    }

                    planetUnitVal = 1;
                }
            }
        }
        if (player.getPlanets().contains(uH.getName())
                && player.getLeader("nokarhero").map(Leader::isActive).orElse(false)) {
            productionValueTotal += 3;
            productionValueTotal -= planetUnitVal;
            if (player.hasRelic("boon_of_the_cerulean_god")) {
                productionValueTotal++;
            }
            if (cosmicSuper) {
                productionValueTotal++;
            }
        }
        if (player.getPlanets().contains(uH.getName())
                && uH.getName()
                        .equals(game.getStoredValue(
                                LostLegciesExploreHandler.IMMEDIATE_ASSEMBLY_PRODUCTION + player.getFaction()))) {
            productionValueTotal += 3;
        }
        if (player.hasTech("thvanguardy")
                && tile.getPosition().equals(game.getStoredValue("vanguardReinforce" + player.getFaction()))) {
            productionValueTotal += 3;
        }
        return productionValueTotal;
    }

    public static int getProductionValue(Player player, Game game, Tile tile, boolean singleDock) {
        return getProductionValue(player, game, tile, singleDock, false);
    }

    public static int getProductionValue(Player player, Game game, Tile tile, boolean singleDock, boolean ignoreScar) {
        boolean cosmicSuper = false;
        if (game.isCosmicPhenomenaeMode()) {
            for (String pos : FoWHelper.getAdjacentTiles(game, tile.getPosition(), player, false, true)) {
                Tile adjacentTile = game.getTileByPosition(pos);
                if (adjacentTile != null && adjacentTile.isSupernova()) {
                    cosmicSuper = true;
                    break;
                }
            }
        }
        if (tile.isScar(game)
                && !NatauAbilityHandler.commanderIgnoresAnomaly(game, player, tile, "scar")
                && !player.hasTech("resjolr")
                && !player.hasUnlockedBreakthrough("nivynbt")
                && !player.hasTech("tf-singularitypoint")
                && !XinTechHandler.hasVeiledNetworkingStar(player)
                && !ignoreScar) {
            return 0;
        }
        if (!player.hasTech("resjolr") && TeHelperUnits.affectedByQuietus(game, player, tile)) {
            return 0;
        }
        if (game.isTwilightsFallMode()
                && !player.hasTech("resjolr")
                && !XinTechHandler.hasVeiledNetworkingStar(player)) {
            for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                if (p2.hasTech("tf-smotheringpresence")) {
                    for (String tilePos : Adjacency.of(game, p2).withSelf().into(tile.getPosition())) {
                        Tile t2 = game.getTileByPosition(tilePos);
                        for (UnitHolder uH : t2.getUnitHolders().values()) {
                            if (uH.getUnitCount(UnitType.Pds, p2.getColor()) > 0
                                    || uH.getUnitCount(UnitType.Spacedock, p2.getColor()) > 0) {
                                return 0;
                            }
                        }
                    }
                }
            }
        }
        int productionValueTotal = 0;
        if (!singleDock) {
            for (UnitHolder uH : tile.getUnitHolders().values()) {
                productionValueTotal += getProductionValueOfUnitHolder(player, game, tile, uH);
            }
            productionValueTotal += BeansMonumentHandler.getIronTideProductionBonus(player, tile);
            if (TheodisiLegendaryButtonHandler.hasRemoteFactoryProduction(game, player, tile)) {
                productionValueTotal += 3;
            }
            if (IxthLegendaryButtonHandler.ownsPlanetInTile(player, tile, IxthLegendaryButtonHandler.ALPERT)) {
                productionValueTotal += 2;
            }
            if (tile.getUnitHolders().size() == 1
                    && player.hasTech("dsmorty")
                    && FoWHelper.playerHasShipsInSystem(player, tile)) {
                productionValueTotal += 2;
                if (player.hasRelic("boon_of_the_cerulean_god")) {
                    productionValueTotal++;
                }
                if (cosmicSuper) {
                    productionValueTotal++;
                }
            }
        } else {
            int highestProd = 0;
            for (UnitHolder uH : tile.getUnitHolders().values()) {
                for (UnitKey unit : uH.getUnits().keySet()) {
                    if (unit.getColor().equalsIgnoreCase(player.getColor())) {
                        UnitModel unitModel = player.getPriorityUnitByAsyncID(unit.asyncID(), uH);
                        if (!"sd".equals(unitModel.getAsyncId())) {
                            continue;
                        }
                        if (!player.hasTech("resjolr")
                                && ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, uH, unitModel)) {
                            continue;
                        }
                        int productionValue = unitModel.getProductionValue();
                        if ("mech".equalsIgnoreCase(unitModel.getBaseType())
                                && !player.hasTech("resjolr")
                                && ButtonHelper.isLawInPlay(game, "articles_war")) {
                            productionValue = 0;
                        }
                        if ("sd".equals(unitModel.getAsyncId())
                                && (productionValue == 2
                                        || productionValue == 4
                                        || player.ownsUnit("mykomentori_spacedock2")
                                        || player.ownsUnit("miltymod_spacedock2"))) {
                            if (uH instanceof Planet planet) {
                                if (player.hasUnit("celdauri_spacedock") || player.hasUnit("celdauri_spacedock2")) {
                                    productionValue =
                                            Math.max(planet.getResources(), planet.getInfluence()) + productionValue;
                                } else {
                                    productionValue = planet.getResources() + productionValue;
                                }
                                if (player.hasUnit("axis_mech")
                                        && !ButtonHelper.isLawInPlay(game, "articles_war")
                                        && uH.getUnitCount(UnitType.Mech, player) > 0) {
                                    productionValue = Math.max(5, productionValue);
                                }
                            }
                        }
                        if (productionValue > 0 && player.hasRelic("boon_of_the_cerulean_god")) {
                            productionValue++;
                        }
                        if (cosmicSuper) {
                            productionValue++;
                        }
                        if (productionValue > 0 && player.hasTech("pm_br")) {
                            productionValue += 2;
                        }
                        if (productionValue > highestProd) {
                            highestProd = productionValue;
                        }
                    } else {
                        boolean graveholdControlled =
                                SarcosaBreakthroughHandler.canControlNeutralStructure(game, player, uH, unit);
                        if (!ThurvialiTechHandler.canUseStructureOnPlanetContainingUnits(game, player, uH, unit)
                                && !graveholdControlled) {
                            continue;
                        }
                        Player structureOwner =
                                game.getPlayerByColorID(unit.colorID()).orElse(null);
                        UnitModel structure = graveholdControlled
                                ? SarcosaBreakthroughHandler.getControlledNeutralStructureModel(game, player, uH, unit)
                                : structureOwner == null ? null : structureOwner.getUnitFromUnitKey(unit);
                        if (structure != null) {
                            int productionValue = structure.getProductionValue();
                            if (graveholdControlled && "sd".equals(structure.getAsyncId())) {
                                productionValue = 3;
                            }
                            if ("mech".equalsIgnoreCase(structure.getBaseType())
                                    && ButtonHelper.isLawInPlay(game, "articles_war")) {
                                productionValue = 0;
                            }
                            if ("sd".equals(structure.getAsyncId())
                                    && (productionValue == 2
                                            || productionValue == 4
                                            || player.ownsUnit("mykomentori_spacedock2")
                                            || player.ownsUnit("miltymod_spacedock2"))) {
                                if (uH instanceof Planet planet) {
                                    if (player.hasUnit("celdauri_spacedock") || player.hasUnit("celdauri_spacedock2")) {
                                        productionValue = Math.max(planet.getResources(), planet.getInfluence())
                                                + productionValue;
                                    } else {
                                        productionValue = planet.getResources() + productionValue;
                                    }
                                    if (player.hasUnit("axis_mech")
                                            && !ButtonHelper.isLawInPlay(game, "articles_war")
                                            && uH.getUnitCount(UnitType.Mech, player) > 0) {
                                        productionValue = Math.max(5, productionValue);
                                    }
                                }
                            }
                            if (productionValue > 0 && player.hasRelic("boon_of_the_cerulean_god")) {
                                productionValue++;
                            }
                            if (cosmicSuper) {
                                productionValue++;
                            }
                            if (productionValue > 0 && player.hasTech("pm_br")) {
                                productionValue += 2;
                            }
                            if (productionValue > highestProd) {
                                highestProd = productionValue;
                            }
                        }
                    }
                }
            }
            productionValueTotal = highestProd;
        }
        if (productionValueTotal > 0 && game.playerHasLeaderUnlockedOrAlliance(player, "gledgecommander")) {
            productionValueTotal += ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "sd");
        }
        if (productionValueTotal > 0 && player.hasAbility("policy_the_environment_plunder")) {
            productionValueTotal -= 2;
        }
        if (productionValueTotal > 0) {
            productionValueTotal += HydromorphicCardHandler.getTidesOfCreationProductionBonus(player);
        }
        if (player.hasUnlockedBreakthrough("myrrbt")
                && player.isBreakthroughExhausted("myrrbt")
                && tile.getPosition()
                        .equals(game.getStoredValue(
                                MyrrBreakthroughHandler.REMOTE_WORKFORCE_KEY + player.getFaction()))) {
            productionValueTotal += 2;
        }
        if (ArcanumTechHandler.hasSigilOfTransmutation(game, player, tile)) {
            productionValueTotal += 3;
        }
        boolean hasExactlyOneShipInSystem = tile.getSpaceUnitHolder()
                        .countPlayersUnitsWithModelCondition(
                                player, unit -> unit.getIsShip() && unit.getUnitType() != UnitType.Fighter)
                == 1;
        if (hasExactlyOneShipInSystem && player.hasAbility("rallying_cry")) {
            productionValueTotal += 2;
        }
        productionValueTotal += MyrrAgent.production(game, player, tile);
        productionValueTotal += RevenantLeadersHandler.getRevMyrrProduction(game, player, tile);
        if (player.hasTech("thverydithy")) {
            int numberOfCCInSystem = 0;
            for (Player playerCC : game.getRealPlayers()) {
                if (tile.hasPlayerCC(playerCC)) {
                    numberOfCCInSystem++;
                }
            }
            productionValueTotal += numberOfCCInSystem;
        }
        if (game.isMonumentsMode()
                && MonumentsService.isMonumentOnBoard(game, player, "letnev_monument")
                && tile == MonumentsService.getMonumentTile(game, player, "letnev_monument")) {
            productionValueTotal *= 2;
        }
        if (game.isRefractureMode() && player.getPlanets().contains("demeterii")) {
            productionValueTotal *= 2;
        }
        if (player.hasTech("bedeepy")
                && tile.getPlanetUnitHolders().isEmpty()
                && !FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)
                && FoWHelper.playerHasShipsInSystem(player, tile)) {
            productionValueTotal += 2;
        }
        productionValueTotal += MigoHarvestHandler.getYellowHarvestProductionBonus(game, player, tile);
        productionValueTotal += ValdyrjurAbilityHandler.getLonghouseProductionBonus(game, player, tile);
        return productionValueTotal;
    }

    public static int calculateCostOfProducedUnits(Player player, Game game, boolean wantCost) {
        return calculateCostOfProducedUnits(player, game, wantCost, true);
    }

    public static int calculateCostOfProducedUnits(
            Player player, Game game, boolean wantCost, boolean includeThurvialiHeroDiscount) {
        Map<String, Integer> producedUnits = player.getCurrentProducedUnits();
        int cost = 0;
        int numInf = 0;
        int numFF = 0;
        int totalUnits = 0;
        boolean regulated =
                ButtonHelper.isLawInPlay(game, "conscription") || ButtonHelper.isLawInPlay(game, "absol_conscription");
        for (Map.Entry<String, Integer> entry : producedUnits.entrySet()) {
            String unit = entry.getKey();
            String unit2 = unit.split("_")[0];
            if (unit.contains("gf")) {
                numInf += entry.getValue();
            } else if (unit.contains("ff")) {
                numFF += entry.getValue();
            } else {
                UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit2), player.getColor());
                UnitModel removedUnit =
                        player.getUnitsByAsyncID(unitKey.asyncID()).getFirst();
                if (!"flagship".equalsIgnoreCase(removedUnit.getBaseType())
                        || (!game.playerHasLeaderUnlockedOrAlliance(player, "nomadcommander")
                                && !player.hasTech("tf-quantumdrive"))) {
                    int unitCost = player.hasTech("resarby")
                                    && (removedUnit.getUnitType() == UnitType.Spacedock
                                            || removedUnit.getUnitType() == UnitType.Pds)
                            ? 3
                            : (int) removedUnit.getCost();
                    cost += unitCost * entry.getValue();
                    if (ArvaxiBreakthroughHandler.hasEngineAttached(game)) {
                        cost += ArvaxiBreakthroughHandler.getCostMod(game, player, removedUnit) * entry.getValue();
                    }
                }
                totalUnits += entry.getValue();
                if (player.hasUnit("tf-valefarprime")
                        && (removedUnit.getUnitType() == UnitType.Mech
                                || (game.isMonumentsMode() && "pinktf_monument".equals(removedUnit.getId())))) {
                    cost -= entry.getValue();
                }
            }
        }
        if (player.hasTech("ressarg")) {
            if (numInf > 2) numInf--;
            if (numFF > 2) numFF--;
        }
        if (regulated) {
            cost += numInf + numFF;
        } else {
            if (player.ownsUnit("cymiae_infantry") || player.ownsUnit("cymiae_infantry2")) {
                cost += numInf;
            } else {
                cost += ((numInf + 1) / 2);
            }
            cost += ButtonHelper.isLawInPlay(game, "fleetpoolingenforcement") ? ((numFF + 2) / 3) : ((numFF + 1) / 2);
        }
        totalUnits += numInf + numFF;
        if (wantCost) {
            if (ArcanumBreakthroughHandler.hasPowerWordWishProductionDiscount(game, player)) {
                cost = Math.max(0, cost - 1);
            }
            if (player.hasPlanet("skarnath")
                    && player.getExhaustedPlanetsAbilities().contains("skarnath")) {
                int neighborDiscount = ThronesThroneHandler.getSkarnathDiscount(game, player, producedUnits);
                if (neighborDiscount > 0) {
                    cost = Math.max(0, cost - neighborDiscount);
                }
            }
            cost = Math.max(0, cost - VaettirRootCardHandler.getIndustrialRootProductionDiscount(game, player));
            cost = Math.max(0, cost - ValdyrjurAbilityHandler.getLonghouseProductionDiscount(game, player));
            cost = Math.max(0, cost - ThirtyKExploreHooks.productionDiscount(game, producedUnits));
            if (game.isMonumentsMode()) {
                cost = Math.max(
                        0, cost - BeansMonumentHandler.getIronTideProductionDiscount(game, player, producedUnits));
                if (MonumentsService.isMonumentOnBoard(game, player, "rohdhna_monument")) {
                    Tile monumentTile = MonumentsService.getMonumentTile(game, player, "rohdhna_monument");

                    boolean productionIsInMonumentSystem = monumentTile != null
                            && !producedUnits.isEmpty()
                            && producedUnits.keySet().stream().anyMatch(producedUnit -> {
                                String[] parts = producedUnit.split("_", 3);
                                return parts.length == 3
                                        && monumentTile.getPosition().equals(parts[1]);
                            });

                    if (productionIsInMonumentSystem) {
                        cost = Math.max(0, cost - 2);
                    }
                }
            }
            if (includeThurvialiHeroDiscount
                    && ThurvialiLeadersHandler.hasThurvialiHeroProductionDiscount(game, player)) {
                cost = Math.max(0, cost - 4);
            }
            cost = Math.max(0, cost - HydromorphicCardHandler.getTidesOfCreationCostDiscount(player));
            return cost;
        } else {
            return totalUnits;
        }
    }

    private static List<Button> getPlaceUnitButtonsForSaarCommander(
            Player player, Tile origTile, Game game, String placePrefix) {
        List<Button> unitButtons = new ArrayList<>();

        if (game.playerHasLeaderUnlockedOrAlliance(player, "saarcommander")) {
            for (Tile tile :
                    CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Spacedock)) {
                if (tile.getPosition().equalsIgnoreCase(origTile.getPosition())
                        || FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
                    continue;
                }
                for (UnitHolder uH : tile.getUnitHolders().values()) {
                    if (player.getUnitsOwned().contains("saar_spacedock")
                            || player.getUnitsOwned().contains("saar_spacedock2")
                            || uH.getUnitCount(UnitType.Spacedock, player) > 0) {
                        if (uH instanceof Planet planet) {
                            if (player.getPlanetsAllianceMode().contains(uH.getName())) {
                                String pp = planet.getName();
                                Button inf1Button = Buttons.green(
                                        player.factionButtonChecker() + placePrefix + "_infantry_" + pp,
                                        planetButtonLabel(Msg.of("common.argent.infantry.button"), pp, game),
                                        Lang.of(game),
                                        FactionEmojis.Saar);
                                unitButtons.add(inf1Button);
                            }
                        } else {
                            Button inf1Button = Buttons.green(
                                    player.factionButtonChecker() + placePrefix + "_infantry_space"
                                            + tile.getPosition(),
                                    Msg.of("tactical.production.spaceInf.button")
                                            .with("tile", tile.getPosition())
                                            .build(game),
                                    FactionEmojis.Saar);
                            unitButtons.add(inf1Button);
                        }
                    }
                }
                Button ff1Button = Buttons.green(
                        player.factionButtonChecker() + placePrefix + "_fighter_" + tile.getPosition(),
                        Msg.of("common.produce1FighterIn.button")
                                .with("system", tile.getPosition())
                                .build(game),
                        FactionEmojis.Saar);
                unitButtons.add(ff1Button);
            }
        }

        return unitButtons;
    }

    public static List<Button> getPlaceUnitButtons(
            GenericInteractionCreateEvent event,
            Player player,
            Game game,
            Tile tile,
            String warfareNOtherstuff,
            String placePrefix) {
        String productionContext = warfareNOtherstuff.replace("asn", "");
        boolean usesProduction = MyrrBreakthroughHandler.usedUnitProduction(productionContext)
                || "nokarLocalContracts".equalsIgnoreCase(productionContext)
                || "myrrBt".equalsIgnoreCase(productionContext);
        if (player.hasAbility("desperados") && "place".equalsIgnoreCase(placePrefix) && usesProduction) {
            game.setStoredValue(DESPERADOS_PRODUCTION + player.getFaction(), productionContext);
        } else {
            game.removeStoredValue(DESPERADOS_PRODUCTION + player.getFaction());
        }
        BeansMonumentHandler.clearIronTideProduction(player);
        List<Button> veiledNetworkingButtons = XinTechHandler.getVeiledNetworkingStarProductionButtons(
                game, player, tile, warfareNOtherstuff, placePrefix);
        if (!veiledNetworkingButtons.isEmpty()) {
            BeansMonumentHandler.offerIronTideProduction(game, player, tile);
            if (player.hasTechReady("reshacy")) {
                veiledNetworkingButtons.add(WarEconomiesHandler.button(player));
            }
            return veiledNetworkingButtons;
        }
        List<Button> unitButtons = new ArrayList<>();
        player.resetProducedUnits();
        MigoHarvestHandler.clearYellowHarvestProduction(game, player);
        VaettirRootCardHandler.clearIndustrialRootProduction(game, player);
        game.removeStoredValue("valkyrieLonghouseProduction_" + player.getFaction());
        boolean asn = warfareNOtherstuff.contains("asn");
        warfareNOtherstuff = warfareNOtherstuff.replace("asn", "");
        ArcanumBreakthroughHandler.setPowerWordWishProductionContext(game, player, warfareNOtherstuff);
        int resourcelimit = 100;
        String planetInteg = "";
        if (warfareNOtherstuff.contains("integrated")) {
            planetInteg = warfareNOtherstuff.replace("integrated", "");
            UnitHolder plan = ButtonHelper.getUnitHolderFromPlanetName(planetInteg, game);
            if (plan instanceof Planet planetUh) {
                resourcelimit = planetUh.getResources();
            }
        }
        boolean regulated =
                ButtonHelper.isLawInPlay(game, "conscription") || ButtonHelper.isLawInPlay(game, "absol_conscription");
        Map<String, UnitHolder> unitHolders = tile.getUnitHolders();
        boolean hasRallyingCryProduction = player.hasAbility("rallying_cry")
                && tile.getSpaceUnitHolder()
                                .countPlayersUnitsWithModelCondition(
                                        player, unit -> unit.getIsShip() && unit.getUnitType() != UnitType.Fighter)
                        == 1;
        String tp = tile.getPosition();
        SupportedLanguage lang = Lang.of(player);
        String checker = player.factionButtonChecker();
        if (player.isDummy()) {
            checker = player.dummyPlayerSpoof();
        }
        if (!"solbtbuild".equalsIgnoreCase(warfareNOtherstuff)) {
            if (!"muaatagent".equalsIgnoreCase(warfareNOtherstuff)) {
                if (player.hasWarsunTech()
                        && !player.ownsUnit("titans_warsun")
                        && resourcelimit > 9
                        && !"factorylease".equalsIgnoreCase(warfareNOtherstuff)) {
                    unitButtons.add(produceShipButton(
                            game,
                            player,
                            checker + placePrefix + "_warsun_" + tp,
                            "warsun",
                            Msg.of("tactical.production.produceWarSun.button"),
                            UnitEmojis.warsun,
                            lang));
                }
                if (player.ownsUnit("ghemina_flagship_lady") && resourcelimit > 7) {
                    Button wsButton = Buttons.green(
                            checker + placePrefix + "_lady_" + tp,
                            Msg.of("tactical.production.produceNamed.button")
                                    .with("unit", Arg.model(ModelType.UNIT, "ghemina_flagship_lady")),
                            lang,
                            UnitEmojis.flagship);
                    unitButtons.add(wsButton);
                }
                if (player.ownsUnit("celdauri_celagrom") && resourcelimit > 4) {
                    Button wsButton = Buttons.green(
                            checker + placePrefix + "_celagrom_" + tp,
                            Msg.of("tactical.production.produceNamed.button")
                                    .with("unit", Arg.model(ModelType.UNIT, "celdauri_celagrom")),
                            lang,
                            UnitEmojis.flagship);
                    unitButtons.add(wsButton);
                }
                if (player.ownsUnit("thrones_aurelion") && resourcelimit > 5) {
                    Button wsButton = Buttons.green(
                            checker + placePrefix + "_aurelion_" + tp,
                            Msg.of("tactical.production.produceNamed.button")
                                    .with("unit", Arg.model(ModelType.UNIT, "thrones_aurelion")),
                            lang,
                            UnitEmojis.flagship);
                    unitButtons.add(wsButton);
                }
                UnitModel deep = player.getPriorityUnitByAsyncID("thedeep", null);
                if (deep != null && resourcelimit >= deep.getCost()) {
                    UnitKey deepKey = Units.getUnitKey(UnitType.Deep, player.getColorID());
                    int deepRemaining = ButtonHelperFactionSpecific.remainingUnitsOfType(game, deepKey);
                    String deepLabel = Msg.of("tactical.production.deep.button")
                            .with("unit", deep.localizedName(Lang.of(game)))
                            .with("remaining", deepRemaining)
                            .build(game);
                    Button deepButton =
                            Buttons.green(checker + placePrefix + "_thedeep_" + tp, deepLabel, UnitEmojis.flagship);
                    if (!ButtonHelperFactionSpecific.vortexButtonAvailable(game, deepKey)) {
                        deepButton =
                                Buttons.gray(checker + placePrefix + "_thedeep_" + tp, deepLabel, UnitEmojis.flagship);
                    }
                    unitButtons.add(deepButton);
                }
                if (resourcelimit > 7) {
                    unitButtons.add(produceShipButton(
                            game,
                            player,
                            checker + placePrefix + "_flagship_" + tp,
                            "flagship",
                            Msg.of("tactical.production.produceFlagship.button"),
                            UnitEmojis.flagship,
                            lang));
                }
            }
            if (resourcelimit > 3) {
                unitButtons.add(produceShipButton(
                        game,
                        player,
                        checker + placePrefix + "_dreadnought_" + tp,
                        "dreadnought",
                        Msg.of("tactical.production.produceDreadnought.button"),
                        UnitEmojis.dreadnought,
                        lang));
            }
            if (resourcelimit > 2) {
                unitButtons.add(produceShipButton(
                        game,
                        player,
                        checker + placePrefix + "_carrier_" + tp,
                        "carrier",
                        Msg.of("tactical.production.produceCarrier.button"),
                        UnitEmojis.carrier,
                        lang));
            }
            if (resourcelimit > 1) {
                unitButtons.add(produceShipButton(
                        game,
                        player,
                        checker + placePrefix + "_cruiser_" + tp,
                        "cruiser",
                        Msg.of("tactical.production.produceCruiser.button"),
                        UnitEmojis.cruiser,
                        lang));
            }
            unitButtons.add(produceShipButton(
                    game,
                    player,
                    checker + placePrefix + "_destroyer_" + tp,
                    "destroyer",
                    Msg.of("tactical.production.produceDestroyer.button"),
                    UnitEmojis.destroyer,
                    lang));
        }
        unitButtons.add(Buttons.green(
                player.factionButtonChecker() + placePrefix + "_fighter_" + tp,
                Msg.of("tactical.production.produceOneFighter.button"),
                lang,
                UnitEmojis.fighter));
        if ("place".equalsIgnoreCase(placePrefix)) {
            Button florzenStasisFighterButton =
                    MonumentsDSButtonHandler.getFlorzenStasisFighterButton(game, player, tile);
            if (florzenStasisFighterButton != null) {
                unitButtons.add(florzenStasisFighterButton);
            }
        }
        if (!"arboCommander".equalsIgnoreCase(warfareNOtherstuff)
                && !"freelancers".equalsIgnoreCase(warfareNOtherstuff)
                && !"factorylease".equalsIgnoreCase(warfareNOtherstuff)
                && unitHolders.size() < 4
                && !regulated
                && !"sling".equalsIgnoreCase(warfareNOtherstuff)
                && !"chaosM".equalsIgnoreCase(warfareNOtherstuff)
                && getPlaceUnitButtonsForSaarCommander(player, tile, game, placePrefix)
                        .isEmpty()) {
            Button ff2Button = Buttons.green(
                    player.factionButtonChecker() + placePrefix + "_2ff_" + tp,
                    Msg.of("tactical.production.produceTwoFighters.button"),
                    lang,
                    UnitEmojis.fighter);
            unitButtons.add(ff2Button);
        }
        boolean greenMechd = false;
        if ((player.hasTech("tf-desperados") || player.hasAbility("desperados_br"))
                && !"factorylease".equalsIgnoreCase(warfareNOtherstuff)) {
            unitButtons.add(Buttons.blue(
                    player.factionButtonChecker() + "desperadoDestroyer_" + tile.getPosition(),
                    Msg.of("homebrew.desperados.placeDestroyer.button"),
                    lang,
                    FactionEmojis.nokar));
        }
        if (!"arboCommander".equalsIgnoreCase(warfareNOtherstuff)
                && !"arboHeroBuild".equalsIgnoreCase(warfareNOtherstuff)
                && !"solBtBuild".equalsIgnoreCase(warfareNOtherstuff)
                && !"freelancers".equalsIgnoreCase(warfareNOtherstuff)
                && !"sling".equalsIgnoreCase(warfareNOtherstuff)
                && !"muaatagent".equalsIgnoreCase(warfareNOtherstuff)
                && !warfareNOtherstuff.contains("integrated")
                && !"factorylease".equalsIgnoreCase(warfareNOtherstuff)
                && !"chaosM".equalsIgnoreCase(warfareNOtherstuff)) {

            if (player.hasUnexhaustedLeader("argentagent")) {
                unitButtons.add(ArgentAgent.button(player, tile));
            }
            if (player.hasUnexhaustedLeader("vyserixagent") && VyserixAgent.hasTargets(game, player, tile)) {
                unitButtons.add(VyserixAgent.button(player, tile));
            }
            if (player.hasUnexhaustedLeader("tknovascornfulagent")) {
                unitButtons.add(ScornfulGenome.button(player, tile));
            }
            if (player.hasUnexhaustedLeader("tknovabrutalagent")) {
                unitButtons.add(BrutalGenome.button(player, tile));
            }
            if (player.hasUnexhaustedLeader("tknovaravenousagent")) {
                unitButtons.add(RavenousGenome.button(player, tile));
            }
            if (player.hasTechReady("sar")) {
                unitButtons.add(Buttons.blue(
                        "sarMechStep1_" + tile.getPosition() + "_" + warfareNOtherstuff,
                        Msg.of("tactical.production.selfAssemblyRoutines.button"),
                        lang,
                        TechEmojis.WarfareTech));
            }
            if (player.hasTech("sar_br")) {
                unitButtons.add(Buttons.blue(
                        player.factionButtonChecker() + "sarBR_" + tile.getPosition() + "_" + warfareNOtherstuff,
                        Msg.of("tactical.production.selfAssemblyRoutines.button")
                                .build(game),
                        TechEmojis.WarfareTech));
            }

            if (ActionCardHelper.playerHasWarMachine(player)) {
                ActionCardHelper.sendActionCardInfo(game, player, event);
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        Msg.of("tactical.production.warMachine")
                                .withPlayer(player)
                                .build(player));
            }
            AxisPromissoryHandler.offerDuringProduction(player);
            if (player.hasTechReady("reshacy")) {
                unitButtons.add(WarEconomiesHandler.button(player));
            }
        }
        if (player.ownsUnit("greentf_mech") && !"sling".equalsIgnoreCase(warfareNOtherstuff)) {
            greenMechd = true;
            for (String pp : player.getPlanets()) {
                if (game.getTileFromPlanet(pp) == null) {
                    continue;
                }
                Button mfButton = Buttons.green(
                        player.factionButtonChecker() + placePrefix + "_mech_" + pp,
                        planetButtonLabel(Msg.of("common.argent.mech.button"), pp, game),
                        lang,
                        UnitEmojis.mech);
                if (!ButtonHelperFactionSpecific.vortexButtonAvailable(
                        game, Mapper.getUnitKey(AliasHandler.resolveUnit("mech"), player.getColorID()))) {
                    mfButton = mfButton.withStyle(ButtonStyle.SECONDARY);
                }
                if (resourcelimit > 1) {
                    unitButtons.add(mfButton);
                }
            }
        }
        for (UnitHolder unitHolder : unitHolders.values()) {
            if (unitHolder instanceof Planet planet && !"sling".equalsIgnoreCase(warfareNOtherstuff)) {
                boolean singleDock = ("warfare".equalsIgnoreCase(warfareNOtherstuff)
                                || "construction".equalsIgnoreCase(warfareNOtherstuff))
                        && !asn;

                StrategyCardModel model =
                        game.getStrategyCardModelByName(warfareNOtherstuff).orElse(null);
                if (model != null && model.usesAutomationForSCID("te6warfare")) singleDock = false;
                if (singleDock) {
                    if (unitHolder.getUnitCount(UnitType.Spacedock, player.getColor()) < 1
                            && !player.hasUnit("saar_spacedock")
                            && !player.hasUnit("absol_saar_spacedock")
                            && !player.hasUnit("absol_saar_spacedock2")
                            && !player.hasUnit("saar_spacedock2")
                            && !player.hasUnit("ghoti_flagship")) {
                        continue;
                    }
                }
                if (planet.isSpaceStation()) {
                    continue;
                }
                boolean canProduceParturitionStructure = "place".equalsIgnoreCase(placePrefix)
                        && player.hasAbility("radiant_grafting_parturition")
                        && player.getPlanets().contains(planet.getName())
                        && resourcelimit > 3;
                if (("tacticalAction".equalsIgnoreCase(warfareNOtherstuff)
                                || "warfare".equalsIgnoreCase(warfareNOtherstuff))
                        && getProductionValueOfUnitHolder(player, game, tile, unitHolder) == 0
                        && !IxthLegendaryButtonHandler.producesOnAlpert(player, unitHolder)
                        && getProductionValueOfUnitHolder(
                                        player,
                                        game,
                                        tile,
                                        tile.getUnitHolders().get("space"))
                                == 0
                        && !hasRallyingCryProduction
                        && !canProduceParturitionStructure
                        && !TheodisiLegendaryButtonHandler.hasRemoteFactoryProduction(game, player, tile)) {
                    continue;
                }

                if (warfareNOtherstuff.contains("integrated")
                        && !unitHolder.getName().equalsIgnoreCase(planetInteg)) {
                    continue;
                }
                boolean canProduceOnPlanet = player.getPlanetsAllianceMode().contains(unitHolder.getName())
                        || "genericModifyAllTiles".equals(warfareNOtherstuff)
                        || "genericBuild".equals(warfareNOtherstuff)
                        || game.getPlanetsPlayerIsCoexistingOn(player).contains(unitHolder.getName());
                if (!canProduceOnPlanet && !canProduceParturitionStructure) {
                    continue;
                }

                String pp = planet.getName();
                if ("genericBuild".equalsIgnoreCase(warfareNOtherstuff)) {
                    Button sdButton = Buttons.green(
                            player.factionButtonChecker() + placePrefix + "_sd_" + pp,
                            planetButtonLabel(Msg.of("common.blueReverieTech.place1SpaceDock.button"), pp, game),
                            lang,
                            UnitEmojis.spacedock);
                    unitButtons.add(sdButton);
                    Button pdsButton = Buttons.green(
                            player.factionButtonChecker() + placePrefix + "_pds_" + pp,
                            planetButtonLabel(Msg.of("common.blueReverieTech.place1PdsOn.button"), pp, game),
                            lang,
                            UnitEmojis.pds);
                    unitButtons.add(pdsButton);
                }
                if (canProduceOnPlanet
                        && ("place".equalsIgnoreCase(placePrefix) || placePrefix.startsWith("placeOneNDone_dontskip"))
                        && !"genericBuild".equalsIgnoreCase(warfareNOtherstuff)
                        && player.hasTech("resarby")
                        && resourcelimit >= 3
                        && !canProduceParturitionStructure) {
                    unitButtons.add(Buttons.green(
                            checker + placePrefix + "_sd_" + pp + "~myco",
                            planetButtonLabel(Msg.of("common.blueReverieTech.place1SpaceDock.button"), pp, game),
                            lang,
                            UnitEmojis.spacedock));
                    unitButtons.add(Buttons.green(
                            checker + placePrefix + "_pds_" + pp + "~myco",
                            planetButtonLabel(Msg.of("common.blueReverieTech.place1PdsOn.button"), pp, game),
                            lang,
                            UnitEmojis.pds));
                }
                if (canProduceParturitionStructure) {
                    int spacedockRemaining = ButtonHelperFactionSpecific.remainingUnitsOfType(
                            game, Mapper.getUnitKey(AliasHandler.resolveUnit("spacedock"), player.getColorID()));
                    unitButtons.add(Buttons.green(
                            checker + placePrefix + "_sd_" + pp,
                            Msg.of("tactical.production.spacedockOn.button")
                                    .with("planet", getPlanetRepresentation(pp, game))
                                    .with("remaining", spacedockRemaining)
                                    .build(game),
                            UnitEmojis.spacedock));
                    int pdsRemaining = ButtonHelperFactionSpecific.remainingUnitsOfType(
                            game, Mapper.getUnitKey(AliasHandler.resolveUnit("pds"), player.getColorID()));
                    unitButtons.add(Buttons.green(
                            checker + placePrefix + "_pds_" + pp,
                            Msg.of("tactical.production.pdsOn.button")
                                    .with("planet", getPlanetRepresentation(pp, game))
                                    .with("remaining", pdsRemaining)
                                    .build(game),
                            UnitEmojis.pds));
                }
                if (!canProduceOnPlanet) {
                    continue;
                }
                Button inf1Button = Buttons.green(
                        player.factionButtonChecker() + placePrefix + "_infantry_" + pp,
                        planetButtonLabel(Msg.of("common.argent.infantry.button"), pp, game),
                        lang,
                        UnitEmojis.infantry);
                unitButtons.add(inf1Button);
                if (!"genericBuild".equalsIgnoreCase(warfareNOtherstuff)
                        && !"freelancers".equalsIgnoreCase(warfareNOtherstuff)
                        && !"factorylease".equalsIgnoreCase(warfareNOtherstuff)
                        && !"arboCommander".equalsIgnoreCase(warfareNOtherstuff)
                        && !regulated
                        && unitHolders.size() < 4
                        && !"chaosM".equalsIgnoreCase(warfareNOtherstuff)
                        && getPlaceUnitButtonsForSaarCommander(player, tile, game, placePrefix)
                                .isEmpty()) {
                    Button inf2Button = Buttons.green(
                            player.factionButtonChecker() + placePrefix + "_2gf_" + pp,
                            planetButtonLabel(Msg.of("tactical.production.produceTwoInfantryOn.button"), pp, game),
                            lang,
                            UnitEmojis.infantry);
                    unitButtons.add(inf2Button);
                }

                Button mfButton = Buttons.green(
                        player.factionButtonChecker() + placePrefix + "_mech_" + pp,
                        planetButtonLabel(Msg.of("common.argent.mech.button"), pp, game),
                        lang,
                        UnitEmojis.mech);
                if (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech") > 3) {
                    mfButton = mfButton.withStyle(ButtonStyle.SECONDARY);
                }
                if (resourcelimit > 1 && !greenMechd && !game.isBaseGameMode()) {
                    unitButtons.add(mfButton);
                }

            } else if (ButtonHelper.canIBuildGFInSpace(player, tile, warfareNOtherstuff)
                    && !"sling".equalsIgnoreCase(warfareNOtherstuff)) {
                Button inf1Button = Buttons.green(
                        player.factionButtonChecker() + placePrefix + "_infantry_space" + tile.getPosition(),
                        Msg.of("tactical.production.produceOneInfantryInSpace.button"),
                        lang,
                        UnitEmojis.infantry);
                unitButtons.add(inf1Button);
                if (!"genericBuild".equalsIgnoreCase(warfareNOtherstuff)
                        && !"freelancers".equalsIgnoreCase(warfareNOtherstuff)
                        && !"arboCommander".equalsIgnoreCase(warfareNOtherstuff)
                        && unitHolders.size() < 4
                        && !"chaosM".equalsIgnoreCase(warfareNOtherstuff)
                        && getPlaceUnitButtonsForSaarCommander(player, tile, game, placePrefix)
                                .isEmpty()) {
                    Button inf2Button = Buttons.green(
                            player.factionButtonChecker() + placePrefix + "_2gf_space" + tile.getPosition(),
                            Msg.of("tactical.production.produceTwoInfantryInSpace.button"),
                            lang,
                            UnitEmojis.infantry);
                    unitButtons.add(inf2Button);
                }
                Button mfButton = Buttons.green(
                        player.factionButtonChecker() + placePrefix + "_mech_space" + tile.getPosition(),
                        Msg.of("tactical.production.produceMechInSpace.button"),
                        lang,
                        UnitEmojis.mech);
                unitButtons.add(mfButton);
            }
        }
        if ("genericBuild".equalsIgnoreCase(warfareNOtherstuff)
                && game.isMonumentsMode()
                && player.getUnitByBaseType("monument") != null) {
            unitButtons.addAll(getPlanetPlaceUnitButtons(player, game, "monument", placePrefix).stream()
                    .filter(button -> tile.getPlanetUnitHolders().stream()
                            .anyMatch(planet -> button.getCustomId().endsWith("_" + planet.getName())))
                    .toList());
            unitButtons.addAll(MonumentsPoKButtonHandler.getPanopticonPlacementButtons(game, player).stream()
                    .filter(button -> button.getCustomId().endsWith("placePanopticon_" + tile.getPosition()))
                    .toList());
        }
        if (!"sling".equalsIgnoreCase(warfareNOtherstuff) && !"chaosM".equalsIgnoreCase(warfareNOtherstuff)) {
            unitButtons.addAll(getPlaceUnitButtonsForSaarCommander(player, tile, game, placePrefix));
            if (game.playerHasLeaderUnlockedOrAlliance(player, "crystellumcommander")) {
                unitButtons.addAll(
                        CrystellumLeadersHandler.getCrystellumCommanderFighterButtons(player, tile, game, placePrefix));
            }
        }
        if ("place".equalsIgnoreCase(placePrefix)) {
            unitButtons.add(DoneButtonKind.PRODUCING.red(
                    player.factionButtonChecker(), warfareNOtherstuff + "_" + tile.getPosition(), lang));
            unitButtons.add(Buttons.gray(
                    player.factionButtonChecker() + PlaceUnitButtonIds.RESET_BUILD,
                    Msg.of("tactical.production.resetBuild.button"),
                    lang));
        }
        if (player.hasTech("yso")) {
            if ("sling".equalsIgnoreCase(warfareNOtherstuff)
                    || "freelancers".equalsIgnoreCase(warfareNOtherstuff)
                    || "chaosM".equalsIgnoreCase(warfareNOtherstuff)) {
                List<Button> unitButtons2 = new ArrayList<>();
                unitButtons2.add(yinSpinnerButton(lang));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Msg.of("tactical.production.yinSpinner")
                                .withPlayer(player, PlayerForm.UNFOGGED)
                                .build(lang),
                        unitButtons2);
            } else {
                unitButtons.add(yinSpinnerButton(lang));
            }
        }
        if (player.hasUnit("tk-moyinschosen")) {
            if ("sling".equalsIgnoreCase(warfareNOtherstuff)
                    || "freelancers".equalsIgnoreCase(warfareNOtherstuff)
                    || "chaosM".equalsIgnoreCase(warfareNOtherstuff)) {
                List<Button> unitButtons2 = new ArrayList<>();
                unitButtons2.add(Buttons.gray(
                        "startMoyinsChosen", Msg.of("common.moyinsChosen.button"), Lang.of(game), FactionEmojis.Yin));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Msg.of("common.moyinsChosen.offer")
                                .withPlayer(player, PlayerForm.UNFOGGED)
                                .build(game),
                        unitButtons2);
            } else {
                unitButtons.add(Buttons.gray(
                        "startMoyinsChosen", Msg.of("common.moyinsChosen.button"), Lang.of(game), FactionEmojis.Yin));
            }
        }

        MigoHarvestHandler.addYellowHarvestButton(unitButtons, game, player, tile);
        VaettirRootCardHandler.addIndustrialRootCardButton(unitButtons, game, player, tile);
        ValdyrjurAbilityHandler.addLonghouseProductionButton(unitButtons, game, player, tile);
        BloomBreakthroughHandler.addMycelialBridgesProductionButtons(event, unitButtons, game, player, tile);
        BeansMonumentHandler.offerIronTideProduction(game, player, tile);
        return unitButtons;
    }

    public static void clearDesperadosProductionContext(Game game, Player player, String context) {
        String key = DESPERADOS_PRODUCTION + player.getFaction();
        if (context.equalsIgnoreCase(game.getStoredValue(key))) {
            game.removeStoredValue(key);
        }
    }

    private static Button produceShipButton(
            Game game,
            Player player,
            String buttonId,
            String unitAlias,
            Msg label,
            TI4Emoji emoji,
            SupportedLanguage lang) {
        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unitAlias), player.getColorID());
        Msg labelWithRemaining =
                label.with("remaining", ButtonHelperFactionSpecific.remainingUnitsOfType(game, unitKey));
        if (ButtonHelperFactionSpecific.vortexButtonAvailable(game, unitKey)) {
            return Buttons.green(buttonId, labelWithRemaining, lang, emoji);
        }
        return Buttons.gray(buttonId, labelWithRemaining, lang, emoji);
    }

    private static Msg planetButtonLabel(Msg label, String planet, Game game) {
        return label.with("planet", getPlanetRepresentation(planet, game));
    }

    private static Button yinSpinnerButton(SupportedLanguage lang) {
        return Buttons.gray("startYinSpinner", Msg.of("common.yinSpin2Duders.button"), lang, FactionEmojis.Yin);
    }

    public static boolean isNamedMecatol(String planetID) {
        String englishName = getPlanetName(planetID);
        return englishName != null && englishName.contains("Mecatol");
    }

    public static List<Button> getPlanetSystemDiploButtons(Player player, Game game, boolean ac, Player mahact) {
        List<Button> planetButtons = new ArrayList<>();
        List<String> tilePos = new ArrayList<>();
        List<String> planets = new ArrayList<>(player.getPlanetsAllianceMode());
        String finsFactionCheckerPrefix = player.factionButtonChecker();
        if (mahact == null) {
            for (String planet : planets) {
                if ("ghoti".equalsIgnoreCase(planet) || planet.contains("custodia")) {
                    continue;
                }
                Tile tile = game.getTileFromPlanet(planet);
                if (!isNamedMecatol(planet) || ac) {
                    if (tile != null && !tilePos.contains(tile.getPosition())) {
                        tilePos.add(tile.getPosition());
                        Button button = Buttons.gray(
                                finsFactionCheckerPrefix + "diplo_" + planet + "_" + "diploP",
                                tile.getRepresentationForButtons(Lang.of(game)));
                        planetButtons.add(button);
                    }
                }
            }
        } else {
            for (Tile tile : game.getTileMap().values()) {
                if (FoWHelper.playerHasUnitsInSystem(player, tile) && !tile.isHomeSystem(game)) {
                    Button button = Buttons.gray(
                            finsFactionCheckerPrefix + "diplo_" + tile.getPosition() + "_" + "mahact"
                                    + mahact.getColor(),
                            Msg.of("common.diplomacy.system.button")
                                    .with("system", tile.getRepresentation(Lang.of(game)))
                                    .build(game));
                    planetButtons.add(button);
                }
            }
        }

        return planetButtons;
    }

    public static int getPlanetResources(String planetID, Game game) {
        Planet unitHolder = game.getPlanetsInfo().get(AliasHandler.resolvePlanet(planetID));
        if (unitHolder == null) {
            return 0;
        }
        return unitHolder.getResources();
    }

    public static int getPlanetInfluence(String planetID, Game game) {
        Planet unitHolder = game.getPlanetsInfo().get(AliasHandler.resolvePlanet(planetID));
        if (unitHolder == null) {
            return 0;
        }
        return unitHolder.getInfluence();
    }

    @Deprecated
    public static String getLeaderRepresentation(
            Leader leader, boolean includeTitle, boolean includeAbility, boolean includeUnlockCondition) {
        return getLeaderRepresentation(
                leader, includeTitle, includeAbility, includeUnlockCondition, SupportedLanguage.EN);
    }

    private static String getLeaderRepresentation(
            Leader leader,
            boolean includeTitle,
            boolean includeAbility,
            boolean includeUnlockCondition,
            SupportedLanguage language) {
        String leaderID = leader.getId();

        LeaderModel leaderModel = Mapper.getLeader(leaderID);
        if (leaderModel == null) {
            BotLogger.warning("Invalid `leaderID=" + leaderID + "` caught within `Helper.getLeaderRepresentation`");
            return leader.getId();
        }

        String leaderName = leaderModel.localizedName(language);
        String leaderTitle = leaderModel.localizedTitle(language);
        String heroAbilityName = leaderModel.localizedAbilityName(language);
        Optional<String> translatedAbility = leaderModel.translatedAbilityText(language);
        String leaderAbilityWindow = leaderModel.getAbilityWindow();
        String leaderAbilityText = leaderModel.getAbilityText();
        String leaderUnlockCondition = leaderModel.localizedUnlockCondition(language);

        StringBuilder representation = new StringBuilder();
        representation
                .append(LeaderEmojis.getLeaderEmoji(leader))
                .append(" __**")
                .append(leaderName)
                .append("**");
        if (includeTitle) representation.append(" - ").append(leaderTitle).append("__"); // add title
        if (includeAbility && Constants.HERO.equals(leader.getType()))
            representation.append('\n').append("**").append(heroAbilityName).append("**"); // add hero ability name
        if (includeAbility)
            if (translatedAbility.isPresent()) {
                representation.append('\n').append(translatedAbility.get());
            } else if ("action:".equalsIgnoreCase(leaderAbilityWindow)) {
                representation.append("\n*ACTION:*").append(leaderAbilityText); // add ability
            } else {
                representation
                        .append("\n*")
                        .append(leaderAbilityWindow)
                        .append("*\n")
                        .append(leaderAbilityText); // add ability
            }
        if (includeUnlockCondition) {
            representation
                    .append('\n')
                    .append(Msg.of("leader.card.unlockCondition")
                            .with("condition", String.valueOf(leaderUnlockCondition))
                            .build(language));
        }

        return representation.toString();
    }

    public static String getLeaderRepresentation(
            Player player, String leaderID, boolean includeTitle, boolean includeAbility) {
        return getLeaderRepresentation(player.getLeader(leaderID).orElse(null), includeTitle, includeAbility, false);
    }

    public static String getLeaderRepresentation(Leader leader, boolean includeTitle, boolean includeAbility) {
        return getLeaderRepresentation(leader, includeTitle, includeAbility, false);
    }

    public static String getLeaderShortRepresentation(Leader leader) {
        return getLeaderRepresentation(leader, false, false, false);
    }

    public static String getLeaderMediumRepresentation(Leader leader) {
        return getLeaderRepresentation(leader, true, false, false);
    }

    public static String getLeaderFullRepresentation(Leader leader) {
        return getLeaderRepresentation(leader, true, true, false);
    }

    public static String getLeaderFullRepresentation(Leader leader, SupportedLanguage language) {
        return getLeaderRepresentation(leader, true, true, false, language);
    }

    public static String getLeaderLockedRepresentation(Leader leader, SupportedLanguage language) {
        return getLeaderRepresentation(leader, true, true, true, language);
    }

    public static void isCCCountCorrect(Player player) {
        int ccCount = getCCCount(player.getGame(), player.getColor());
        informUserCCOverLimit(player.getGame(), player.getColor(), ccCount);
    }

    public static void isCCCountCorrect(Game game, String color) {
        int ccCount = getCCCount(game, color);
        informUserCCOverLimit(game, color, ccCount);
    }

    public static int getCCCount(Game game, String color) {
        int ccCount = 0;
        if (color == null) {
            return 0;
        }
        Map<String, Tile> tileMap = game.getTileMap();
        for (Map.Entry<String, Tile> tileEntry : tileMap.entrySet()) {
            Tile tile = tileEntry.getValue();
            boolean hasCC = CommandCounterHelper.hasCC(null, color, tile);
            if (hasCC) {
                ccCount++;
            }
        }
        String factionColor = AliasHandler.resolveColor(color.toLowerCase());
        factionColor = AliasHandler.resolveFaction(factionColor);
        Player player = game.getPlayerFromColorOrFaction(factionColor);
        if (player == null) {
            return 0;
        }
        for (Player player_ : game.getRealPlayers()) {
            if (player == player_) {
                ccCount += player_.getStrategicCC();
                ccCount += player_.getTacticalCC();
                ccCount += player_.getFleetCC();
                ccCount += TwilightsFallMonumentsButtonHandler.getYellowTfMonumentCommandTokenCount(game, player_);
                ccCount += MonumentsTEButtonHandler.getKeleresMonumentCommandTokenCount(game, player_);
                if (player_.hasAbility("multitasking")) {
                    ccCount += LunariumAbilityHandler.getFactionSheetCCs(game, player_);
                }
            } else if (player_.hasAbility("edict") || player_.hasAbility("imperia")) {
                for (String color_ : player_.getMahactCC()) {
                    ColorModel ccColor = Mapper.getColor(color_);
                    if (player.getColor().equalsIgnoreCase(ccColor.getName())) {
                        ccCount++;
                    }
                }
            }
        }
        return ccCount;
    }

    private static void informUserCCOverLimit(Game game, String color, int ccCount) {
        Player player = game.getPlayerFromColorOrFaction(color);
        if (player == null || !game.isCcNPlasticLimit()) {
            return;
        }
        int limit = player.getCommandTokenLimit();
        if (ccCount > limit) {
            Msg msg = Msg.of("tactical.commandTokens.overLimit")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .with("limit", limit)
                    .with("count", ccCount);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "## " + msg.build(Lang.of(player)));
            GMService.logPlayerActivity(game, player, msg.build(SupportedLanguage.EN));
        }
    }

    private static Integer getTotalPlanetSumValue(Game game, Player player, ToIntFunction<Planet> valueFunction) {
        if (player.getFaction() == null || player.getColor() == null || "null".equals(player.getColor())) {
            return null;
        }
        List<String> planets = new ArrayList<>(player.getPlanets());
        Map<String, Planet> planetsInfo = game.getPlanetsInfo();

        if (player.hasLeaderUnlocked("xxchahero")) {
            valueFunction = p -> p.getResources() + p.getInfluence();
        } else if (player.hasUnlockedBreakthrough("xxchabt")) {
            valueFunction = p -> Math.max(p.getResources(), p.getInfluence());
        }

        return planets.stream()
                .map(planetsInfo::get)
                .filter(Objects::nonNull)
                .mapToInt(valueFunction)
                .sum();
    }

    private static Integer getAvailablePlanetSumValue(Game game, Player player, ToIntFunction<Planet> valueFunction) {
        if (player.getFaction() == null || player.getColor() == null || "null".equals(player.getColor())) {
            return null;
        }
        List<String> planets = new ArrayList<>(player.getReadiedPlanets());
        Map<String, Planet> planetsInfo = game.getPlanetsInfo();

        if (player.hasLeaderUnlocked("xxchahero")) {
            valueFunction = p -> p.getResources() + p.getInfluence();
        } else if (player.hasUnlockedBreakthrough("xxchabt")) {
            valueFunction = p -> Math.max(p.getResources(), p.getInfluence());
        }

        return planets.stream()
                .map(planetsInfo::get)
                .filter(Objects::nonNull)
                .mapToInt(valueFunction)
                .sum();
    }

    public static Integer getPlayerResourcesAvailable(Player player, Game game) {
        return getAvailablePlanetSumValue(game, player, Planet::getResources);
    }

    public static Integer getPlayerResourcesTotal(Player player, Game game) {
        return getTotalPlanetSumValue(game, player, Planet::getResources);
    }

    public static Integer getPlayerOptimalResourcesAvailable(Player player, Game game) {
        return getAvailablePlanetSumValue(game, player, Planet::getOptimalResources);
    }

    public static Integer getPlayerOptimalResourcesTotal(Player player, Game game) {
        return getTotalPlanetSumValue(game, player, Planet::getOptimalResources);
    }

    public static Integer getPlayerInfluenceAvailable(Player player, Game game) {
        return getAvailablePlanetSumValue(game, player, Planet::getInfluence);
    }

    public static Integer getPlayerInfluenceTotal(Player player, Game game) {
        return getTotalPlanetSumValue(game, player, Planet::getInfluence);
    }

    public static Integer getPlayerOptimalInfluenceAvailable(Player player, Game game) {
        return getAvailablePlanetSumValue(game, player, Planet::getOptimalInfluence);
    }

    public static Integer getPlayerOptimalInfluenceTotal(Player player, Game game) {
        return getTotalPlanetSumValue(game, player, Planet::getOptimalInfluence);
    }

    public static Integer getPlayerFlexResourcesInfluenceAvailable(Player player, Game game) {
        return getAvailablePlanetSumValue(game, player, Planet::getFlexResourcesOrInfluence);
    }

    public static Integer getPlayerFlexResourcesInfluenceTotal(Player player, Game game) {
        return getTotalPlanetSumValue(game, player, Planet::getFlexResourcesOrInfluence);
    }

    public static Map<String, Integer> getLastEntryInHashMap(Map<String, Integer> linkedHashMap) {
        int count = 1;
        for (Map.Entry<String, Integer> it : linkedHashMap.entrySet()) {
            if (count == linkedHashMap.size()) {
                Map<String, Integer> lastEntry = new HashMap<>();
                lastEntry.put(it.getKey(), it.getValue());
                return lastEntry;
            }
            count++;
        }
        return null;
    }

    /**
     * @param text string to add spaces on the left
     * @param length minimum length of string
     * @return left padded string
     */
    public static String leftpad(String text, int length) {
        if (text.length() > length) {
            return text;
        }
        return String.format("%" + length + "." + length + "s", text);
    }

    /**
     * @param text string to add spaces on the right
     * @param length minimum length of string
     * @return right padded string
     */
    public static String rightpad(String text, int length) {
        return String.format("%-" + length + "." + length + "s", text);
    }

    public static boolean isInteger(String str) {
        if (str == null) {
            return false;
        }
        int length = str.length();
        if (length == 0) {
            return false;
        }
        int i = 0;
        if (str.charAt(0) == '-') {
            if (length == 1) {
                return false;
            }
            i = 1;
        }
        for (; i < length; i++) {
            char c = str.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    public static boolean isBoolean(String value) {
        return "true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value);
    }

    public static void fixGameChannelPermissions(@NotNull Guild guild, @NotNull Game game) {
        if (game.isCommunityMode()) {
            return;
        }
        if (game.isFowMode()) {
            addPlayerPermissionsToPrivateChannels(game);
            return;
        }

        String gameName = game.getName();
        List<Role> roles = guild.getRolesByName(gameName, true);
        Role role = null;
        if (!roles.isEmpty()) {
            if (roles.size() > 1) {
                BotLogger.warning(
                        new LogOrigin(game),
                        "There are " + roles.size() + " roles that match the game name: `" + gameName
                                + "` - please investigate, as this may cause issues.");
                return;
            }
            role = roles.getFirst();
        }

        if (role == null) { // make sure players have access to the game channels
            addMapPlayerPermissionsToGameChannels(guild, game.getName());
            addPlayerPermissionsToPrivateChannels(game);
        } else { // make sure players have the role and the role is set up properly
            addRolePermissionsToGameChannel(guild, game.getTableTalkChannel(), role.getIdLong());
            addRolePermissionsToGameChannel(guild, game.getActionsChannel(), role.getIdLong());
            addGameRoleToMapPlayers(guild, role, game);
        }
    }

    /** Make sure everyone has access to their own private channel and cards info thread */
    private static void addPlayerPermissionsToPrivateChannels(Game game) {
        long permission = Permission.PIN_MESSAGES.getRawValue() | Permission.VIEW_CHANNEL.getRawValue();
        for (Player player : game.getPlayers().values()) {
            TextChannel channel = player.getPrivateChannel();
            if (channel != null) {
                channel.getManager()
                        .putMemberPermissionOverride(player.getMember().getIdLong(), permission, 0)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
    }

    public static void addMapPlayerPermissionsToGameChannels(Guild guild, String gameName) {
        if (!GameManager.isValid(gameName)) {
            return;
        }
        ManagedGame game = GameManager.getManagedGame(gameName);
        var players = game.getPlayerIds();
        TextChannel tableTalkChannel = game.getTableTalkChannel();
        if (tableTalkChannel != null) {
            addPlayerPermissionsToGameChannel(guild, tableTalkChannel, players);
        }
        TextChannel actionsChannel = game.getMainGameChannel();
        if (actionsChannel != null) {
            addPlayerPermissionsToGameChannel(guild, actionsChannel, players);
        }
        List<GuildChannel> channels = guild.getChannels().stream()
                .filter(c -> c.getName().startsWith(gameName))
                .toList();
        for (GuildChannel channel : channels) {
            addPlayerPermissionsToGameChannel(guild, channel, players);
        }
    }

    public static void addBotHelperPermissionsToGameChannels(GenericInteractionCreateEvent event) {
        var guild = event.getGuild();
        if (guild == null) {
            BotLogger.error(new LogOrigin(event), "Guild was null in addBotHelperPermissionsToGameChannels.");
            return;
        }
        // long role = 1093925613288562768L;
        long role = 1166011604488425482L;

        for (ManagedGame game : GameManager.getManagedGames()) {
            if (!game.isHasEnded()) {
                if (game.getGuild() != null && game.getGuild().equals(guild)) {
                    var tableTalkChannel = game.getTableTalkChannel();
                    if (tableTalkChannel != null) {
                        addRolePermissionsToGameChannel(guild, tableTalkChannel, role);
                    }
                    var mainGameChannel = game.getMainGameChannel();
                    if (mainGameChannel != null) {
                        addRolePermissionsToGameChannel(guild, mainGameChannel, role);
                    }
                }
                String gameName = game.getName();
                List<GuildChannel> channels = guild.getChannels().stream()
                        .filter(c -> c.getName().startsWith(gameName))
                        .toList();
                for (GuildChannel channel : channels) {
                    addRolePermissionsToGameChannel(guild, channel, role);
                }
            }
        }
    }

    private static void addPlayerPermissionsToGameChannel(
            Guild guild, GuildChannel channel, Collection<String> playerIds) {
        TextChannel textChannel = guild.getTextChannelById(channel.getId());
        if (textChannel != null) {
            TextChannelManager textChannelManager = textChannel.getManager();
            for (String playerID : playerIds) {
                Member member = guild.getMemberById(playerID);
                if (member == null) continue;
                long allow = Permission.PIN_MESSAGES.getRawValue() | Permission.VIEW_CHANNEL.getRawValue();
                textChannelManager = textChannelManager.putMemberPermissionOverride(member.getIdLong(), allow, 0);
            }
            textChannelManager.queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static void removePlayerPermissionsToGameChannel(Guild guild, GuildChannel channel, String playerID) {
        TextChannel textChannel = guild.getTextChannelById(channel.getId());
        if (textChannel != null) {
            TextChannelManager textChannelManager = textChannel.getManager();
            Member member = guild.getMemberById(playerID);
            long deny = Permission.MESSAGE_MANAGE.getRawValue()
                    | Permission.PIN_MESSAGES.getRawValue()
                    | Permission.VIEW_CHANNEL.getRawValue();
            textChannelManager = textChannelManager.putMemberPermissionOverride(member.getIdLong(), 0, deny);
            textChannelManager.queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private static void addRolePermissionsToGameChannel(Guild guild, GuildChannel channel, long role) {
        TextChannel textChannel = guild.getTextChannelById(channel.getId());
        if (textChannel != null) {
            TextChannelManager textChannelManager = textChannel.getManager();
            long allow = Permission.PIN_MESSAGES.getRawValue() | Permission.VIEW_CHANNEL.getRawValue();
            textChannelManager.putRolePermissionOverride(role, allow, 0);
            textChannelManager.queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private static void addGameRoleToMapPlayers(Guild guild, Role role, Game game) {
        for (var playerId : game.getPlayerIDs()) {
            if (game.getRound() > 1 && !game.getPlayer(playerId).isRealPlayer()) {
                continue;
            }
            Member member = guild.getMemberById(playerId);
            if (member != null && !member.getRoles().contains(role))
                guild.addRoleToMember(member, role).queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static MessageChannel getThreadChannelIfExists(ButtonInteractionEvent event) {
        try {
            String messageID = event.getInteraction().getMessage().getId();
            return DiscordChannelUtility.retrieveThreadChannelById(event.getGuild(), messageID)
                    .complete();
        } catch (Exception ignored) {
            return event.getMessageChannel();
        }
    }

    /**
     * DEPRECATED - Use TechnologyModel.getRepresentation() instead
     */
    @Deprecated
    public static String getTechRepresentation(String techID) {
        TechnologyModel tech = Mapper.getTechs().get(techID);
        return tech.getRepresentation(false);
    }

    /**
     * DEPRECATED - Use TechnologyModel.getRepresentation(true) instead
     */
    @Deprecated
    public static String getTechRepresentationLong(String techID) {
        TechnologyModel tech = Mapper.getTechs().get(techID);
        return tech.getRepresentation(true);
    }

    /**
     * DEPRECATED - Use AgendaModel.getRepresentation() instead
     */
    @Deprecated
    public static String getAgendaRepresentation(@NotNull String agendaID) {
        return getAgendaRepresentation(agendaID, null);
    }

    @Deprecated
    public static String getAgendaRepresentation(@NotNull String agendaID, @Nullable Integer uniqueID) {
        AgendaModel agendaDetails = Mapper.getAgenda(agendaID);
        return agendaDetails.getRepresentation(uniqueID);
    }

    public static Role getEventGuildRole(GenericInteractionCreateEvent event, String roleName) {
        try {
            return event.getGuild().getRolesByName(roleName, true).getFirst();
        } catch (Exception e) {
            return null;
        }
    }

    public static void reverseSpeakerOrder(Game game) {
        Map<String, Player> newPlayerOrder = new LinkedHashMap<>();
        Map<String, Player> players = new LinkedHashMap<>(game.getPlayers());
        List<Player> sortedPlayers1 = game.getRealPlayers();
        List<Player> sortedPlayers = new ArrayList<>();
        for (Player player : sortedPlayers1) {
            sortedPlayers.addFirst(player);
        }
        Map<String, Player> playersBackup = new LinkedHashMap<>(game.getPlayers());
        try {
            for (Player player : sortedPlayers) {
                SetOrderService.setPlayerOrder(newPlayerOrder, players, player);
            }
            if (!players.isEmpty()) {
                newPlayerOrder.putAll(players);
            }
            game.setPlayers(newPlayerOrder);
        } catch (Exception e) {
            game.setPlayers(playersBackup);
        }
    }

    public static void setOrder(Game game) {
        List<Integer> hsLocations = new ArrayList<>();
        LinkedHashMap<Integer, Player> unsortedPlayers = new LinkedHashMap<>();
        boolean different = false;
        for (Player player : game.getRealPlayers()) {
            Tile tile = game.getTile(AliasHandler.resolveTile(player.getFaction()));
            if (tile == null) {
                tile = player.getHomeSystemTile();
            }
            boolean ghostish = player.getPlayerStatsAnchorPosition() != null
                    && game.getTileByPosition(player.getPlayerStatsAnchorPosition()) != null
                    && "17"
                            .equals(game.getTileByPosition(player.getPlayerStatsAnchorPosition())
                                    .getTileID());
            if (((player.getFaction().contains("ghost") || (tile != null && "51".equalsIgnoreCase(tile.getTileID()))))
                    && ghostish) {
                Tile tile17 = game.getTile("17");
                if (tile17 != null) {
                    tile = tile17;
                }
            }
            if (((player.getFaction().contains("crimson")
                    || (tile != null && "118".equalsIgnoreCase(tile.getTileID()))))) {
                Tile tile94 = game.getTile("94");
                if (tile94 != null) {
                    tile = tile94;
                }
            }
            if (tile != null) {
                int parsedLocation = 9999;
                try {
                    parsedLocation = Integer.parseInt(tile.getPosition());
                } catch (Exception ignored) {
                }
                hsLocations.add(parsedLocation);
                unsortedPlayers.put(parsedLocation, player);
            }
        }
        MapTemplateModel template = Mapper.getMapTemplate(game.getMapTemplateID());
        Collections.sort(hsLocations);
        int ringWithHomes = 0;
        for (int location : hsLocations) {
            int ringNum = location / 100;
            if (ringWithHomes == 0) {
                ringWithHomes = ringNum;
            }
            if (ringWithHomes != ringNum) {
                different = true;
            }
            ringWithHomes = ringNum;
        }
        if (different && template != null) {
            hsLocations = template.getSortedHomeSystemLocations();
        }

        StringBuilder msg = new StringBuilder(
                Msg.of("common.speakerOrder.set").with("ping", game.getPing()).build(Lang.of(game)) + "\n");
        if (!different || template != null) {
            List<Player> sortedPlayers = new ArrayList<>();
            for (Integer location : hsLocations) {
                sortedPlayers.add(unsortedPlayers.get(location));
            }

            Map<String, Player> newPlayerOrder = new LinkedHashMap<>();
            Map<String, Player> players = new LinkedHashMap<>(game.getPlayers());
            Map<String, Player> playersBackup = new LinkedHashMap<>(game.getPlayers());
            try {
                for (Player player : sortedPlayers) {
                    SetOrderService.setPlayerOrder(newPlayerOrder, players, player);
                    if (player.isSpeaker()) {
                        msg.append(player.getRepresentationUnfogged())
                                .append(' ')
                                .append(MiscEmojis.SpeakerToken)
                                .append(" \n");
                    } else {
                        msg.append(player.getRepresentationUnfogged()).append(" \n");
                    }
                }
                if (!players.isEmpty()) {
                    newPlayerOrder.putAll(players);
                }
                game.setPlayers(newPlayerOrder);
            } catch (Exception e) {
                game.setPlayers(playersBackup);
            }
        } else {
            msg = new StringBuilder(Msg.of("common.speakerOrder.abnormalMap").build(Lang.of(game)));
        }
        if (!game.isFowMode()) {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msg.toString());

            List<Tile> tiles = new ArrayList<>(game.getTileMap().values());
            for (Tile tile : tiles) {
                if (tile == null) {
                    continue;
                }
                if ("0g".equals(tile.getTileID())
                        || "-1".equals(tile.getTileID())
                        || "0gray".equals(tile.getTileID())) {
                    game.removeTile(tile.getPosition());
                }
            }
        }
    }

    public static void checkEndGameCivilizedSociety(Game game) {
        if (!"statusHomeWork".equalsIgnoreCase(game.getPhaseOfGame())) {
            return;
        }

        if (game.getHighestScore() < game.getVp()) {
            return;
        }

        List<Player> tiedPs = new ArrayList<>();
        int highestScore = game.getHighestScore();
        int highestInf = 0;

        for (Player player : game.getRealPlayers()) {

            if (player.hasRelic("emphidia")) {
                for (String pl : player.getPlanetsAllianceMode()) {
                    Tile tile = game.getTile(AliasHandler.resolveTile(pl));
                    if (tile == null) {
                        continue;
                    }
                    UnitHolder unitHolder = tile.getUnitHolders().get(pl);
                    if (unitHolder != null
                            && unitHolder.getTokenList() != null
                            && unitHolder.getTokenList().contains("attachment_tombofemphidia.png")) {
                        player.removeRelic("emphidia");
                        player.removeExhaustedRelic("emphidia");

                        Integer poIndex = game.addCustomPO(CustomObjective.CROWN_OF_EMPHIDIA, 1);
                        game.scorePublicObjective(player.getUserID(), poIndex);
                        MessageHelper.sendMessageToCorrectChannel(
                                player,
                                Msg.of("explore.relic.crownOfEmphidia.scored").withPlayer(player));
                    }
                }
            }
            if (player.getTotalVictoryPoints() > highestScore) {
                tiedPs = new ArrayList<>();
                highestScore = game.getHighestScore();
                highestInf = 0;
            }
            if (player.getTotalVictoryPoints() == highestScore) {
                tiedPs.add(player);
                if (player.getTg() + getPlayerInfluenceTotal(player, game) > highestInf) {
                    highestInf = player.getTg() + getPlayerInfluenceTotal(player, game);
                }
            }
        }

        for (Player player : tiedPs) {
            if (player.getTg() + getPlayerInfluenceTotal(player, game) == highestInf) {
                List<Button> buttons = new ArrayList<>();
                if (!game.isFowMode()) {
                    buttons.add(Buttons.green("gameEnd", Msg.of("common.endGame.button"), Lang.of(game)));
                    buttons.add(Buttons.blue("rematch", Msg.of("common.rematchMakeNewGameSame.button"), Lang.of(game)));
                } else {
                    buttons.add(
                            Buttons.green("gameEndConfirmation", Msg.of("common.endDeleteGame.button"), Lang.of(game)));
                }
                buttons.add(Buttons.red("deleteButtons", Msg.of("common.mistakeDeleteThese.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        game.getMainGameChannel(), victoryMessage(game, player), game, buttons);
                return;
            }
        }
    }

    public static boolean checkEndGame(Game game, Player player) {
        if (player.getTotalVictoryPoints() >= game.getVp()) {
            if (game.isLiberationC4Mode()) {
                if ("sol".equalsIgnoreCase(player.getFaction()) || "xxcha".equalsIgnoreCase(player.getFaction())) {
                    Player xxcha = game.getPlayerFromColorOrFaction("xxcha");
                    Player sol = game.getPlayerFromColorOrFaction("sol");
                    if (sol != null
                            && xxcha != null
                            && (sol.getTotalVictoryPoints() >= 12 || xxcha.getTotalVictoryPoints() >= 12)
                            && sol.getTotalVictoryPoints() >= 10
                            && xxcha.getTotalVictoryPoints() >= 10) {
                        // good
                    } else {
                        return false;
                    }
                }
            }
            if (game.isCivilizedSocietyMode()) {
                checkEndGameCivilizedSociety(game);
                return false;
            }
            List<Button> buttons = new ArrayList<>();
            if (!game.isFowMode()) {
                buttons.add(Buttons.green("gameEnd", Msg.of("common.endGame.button"), Lang.of(game)));
                buttons.add(Buttons.blue("rematch", Msg.of("common.rematchMakeNewGameSame.button"), Lang.of(game)));
            } else {
                buttons.add(Buttons.green("gameEndConfirmation", Msg.of("common.endDeleteGame.button"), Lang.of(game)));
            }
            buttons.add(Buttons.red("deleteButtons", Msg.of("common.mistakeDeleteThese.button"), Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    game.getMainGameChannel(), victoryMessage(game, player), game, buttons);
            if (game.isFowMode()) {
                GMService.sendMessageToGMChannel(game, "# GAME HAS ENDED", true);
                MessageHelper.sendMessageToChannel(game.getMainGameChannel(), Msg.of("common.gameEnd.fowNote"), game);
                List<Button> titleButton = new ArrayList<>();
                titleButton.add(Buttons.blue(
                        "offerToGiveTitles", Msg.of("common.gameEnd.offerBestowTitle.button"), Lang.of(game)));
                titleButton.add(
                        Buttons.gray("deleteButtons", Msg.of("common.gameEnd.noTitlesGame.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        game.getMainGameChannel(), Msg.of("common.gameEnd.offerTitles"), game, titleButton);
            }
            return true;
        }
        return game.getRealPlayers().size() == 1
                && player.isRealPlayer()
                && game.getRealAndEliminatedPlayers().size() > 1;
    }

    private static Msg victoryMessage(Game game, Player player) {
        return Msg.of("common.appearsThoughWonGamePress")
                .with("ping", game.getPing())
                .with("winner", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING));
    }

    public static boolean mechCheck(String planetName, Game game, Player player) {
        Tile tile = game.getTile(AliasHandler.resolveTile(planetName));
        UnitHolder unitHolder = tile.getUnitHolders().get(planetName);
        return unitHolder.getUnitCount(UnitType.Mech, player.getColor()) > 0;
    }

    /**
     * @return List of Strings
     */
    public static List<String> getListFromCSV(String commaSeparatedString) {
        StringTokenizer tokenizer = new StringTokenizer(FracturePositions.canonical(commaSeparatedString), ",");
        List<String> values = new ArrayList<>();
        while (tokenizer.hasMoreTokens()) {
            values.add(tokenizer.nextToken().trim());
        }
        return values;
    }

    public static void removePoKComponents(Game game, String codex) {
        boolean removeCodex = "y".equalsIgnoreCase(codex);

        // removing Action Cards
        Map<String, ActionCardModel> actionCards = Mapper.getActionCards();
        for (ActionCardModel ac : actionCards.values()) {
            if ("pok".equals(ac.getSource().name())) {
                game.removeACFromGame(ac.getAlias());
            } else if ("codex1".equals(ac.getSource().name()) && removeCodex) {
                game.removeACFromGame(ac.getAlias());
            }
        }

        // removing SOs
        Map<String, SecretObjectiveModel> soList = Mapper.getSecretObjectives();
        for (SecretObjectiveModel so : soList.values()) {
            if ("pok".equals(so.getSource().name())) {
                game.removeSOFromGame(so.getAlias());
            }
        }

        // removing POs
        Map<String, PublicObjectiveModel> poList = Mapper.getPublicObjectives();
        for (PublicObjectiveModel po : poList.values()) {
            if ("pok".equals(po.getSource().name())) {
                if (po.getPoints() == 1) {
                    game.removePublicObjective1(po.getAlias());
                }
                if (po.getPoints() == 2) {
                    game.removePublicObjective2(po.getAlias());
                }
            }
        }
    }

    /**
     * @return Set of Strings (no duplicates)
     */
    public static Set<String> getSetFromCSV(String commaSeparatedString) {
        return new HashSet<>(getListFromCSV(commaSeparatedString));
    }

    // TODO (Jazz): Make one TokenModel to rule them all
    @Deprecated
    public static boolean isFakeAttachment(String attachmentName) {
        attachmentName = AliasHandler.resolveAttachment(attachmentName);
        return Mapper.getSpecialCaseValues("fake_attachments").contains(attachmentName);
    }

    // Function to find the
    // duplicates in a Stream
    public static <T> Set<T> findDuplicateInList(List<T> list) {
        // Set to store the duplicate elements
        Set<T> items = new HashSet<>();

        // Return the set of duplicate elements
        return list.stream()
                // Set.add() returns false if the element was already present in the set.
                // Hence filter such elements
                .filter(n -> !items.add(n))
                // Collect duplicate elements in the set
                .collect(Collectors.toSet());
    }

    public static String getGuildInviteURL(Guild guild, int uses) {
        return getGuildInviteURL(guild, uses, false);
    }

    public static String getGuildInviteURL(Guild guild, int uses, boolean forever) {
        DefaultGuildChannelUnion defaultChannel = guild.getDefaultChannel();
        if (!(defaultChannel instanceof TextChannel tc)) {
            BotLogger.error("Default channel is not available or is not a text channel on " + guild.getName());
        } else {
            return tc.createInvite()
                    .setMaxUses(uses)
                    .setMaxAge((long) (forever ? 0 : 7), TimeUnit.DAYS)
                    .complete()
                    .getUrl();
        }
        return "Whoops invalid url. Have one of the players on the server generate an invite";
    }

    public static double median(Collection<? extends Number> numbers) {
        if (numbers == null || numbers.isEmpty()) {
            throw new IllegalArgumentException("Cannot calculate median because no numbers were provided.");
        }

        double[] sorted =
                numbers.stream().mapToDouble(Number::doubleValue).sorted().toArray();

        int n = sorted.length;
        return n % 2 != 0 ? sorted[n / 2] : (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0;
    }

    public static String getUnitListEmojis(String unitList) {
        List<UnitTypeAndCount> entries = getUnitListEntries(unitList);
        StringBuilder sb = new StringBuilder();
        entries.forEach(utc -> sb.append(utc.emojis()));
        return sb.toString();
    }

    public static String getOrderedUnitListEmojis(String unitList, boolean descending) {
        List<UnitTypeAndCount> entries = getUnitListEntries(unitList);
        Comparator<UnitTypeAndCount> comp = Comparator.comparing(UnitTypeAndCount::unitType);
        if (descending) comp = comp.reversed();
        StringBuilder sb = new StringBuilder();
        entries.stream().sorted(comp).forEach(utc -> sb.append(utc.emojis()));
        return sb.toString();
    }

    private static List<UnitTypeAndCount> getUnitListEntries(String unitList) {
        String[] units = unitList.split(",");
        return Stream.of(units)
                .map(Helper::parseUnitTypeAndCount)
                .filter(Objects::nonNull)
                .toList();
    }

    public static Map<UnitType, Integer> getUnitList(String unitList) {
        Map<UnitType, Integer> unitCounts = new HashMap<>();
        for (UnitTypeAndCount utc : getUnitListEntries(unitList)) {
            unitCounts.merge(utc.unitType(), utc.count(), Integer::sum);
        }
        return unitCounts;
    }

    private record UnitTypeAndCount(UnitType unitType, int count) {
        public String emojis() {
            String emoji = unitType().getUnitTypeEmoji().toString();
            return StringUtils.repeat(emoji, count);
        }
    }

    private static UnitTypeAndCount parseUnitTypeAndCount(String desc) {
        String[] split = desc.trim().split(" ");
        String alias;
        int count;
        if (StringUtils.isNumeric(split[0])) {
            count = Integer.parseInt(split[0]);
            alias = split[1];
        } else {
            count = 1;
            alias = split[0];
        }
        if (alias.isEmpty()) {
            return null;
        }
        UnitType ut = Units.findUnitType(AliasHandler.resolveUnit(alias));
        return new UnitTypeAndCount(ut, count);
    }
}
