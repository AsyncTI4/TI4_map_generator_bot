package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.collections4.CollectionUtils;
import ti4.contest.replay.core.CombatReplayTrackedEvent;
import ti4.contest.replay.service.CombatReplayService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.ActionCardPingButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.AuditBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.DubiousOccultistBRActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.EntanglementBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.EntenteBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.EscapeClauseActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.FrameShiftBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.FreedomFightersDsActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.InnovativeOfficerBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.PartisansBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.PirateHordeBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.ProFormaSessionBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.RepurposeBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.StasisTeamsBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.StolenFilesBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.UnconventionalDiplomacyBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.WarGamesBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.secretsonly.CovertExchangeActionCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.morpha.MorphaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionUnitHandler;
import ti4.discord.interactions.buttons.handlers.planet.ArtificialGodsLegendaryHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.ids.SabotageButtonIds;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardResolvePrompts.Target;
import ti4.helpers.thirtyk.ThirtyKActionCards;
import ti4.helpers.thundersedge.TeHelperActionCards;
import ti4.helpers.twilight_kart.TkHelperActionCards;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.ActionCardModel;
import ti4.model.GenericCardModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.Source.ComponentSource;
import ti4.model.TemporaryCombatModifierModel;
import ti4.model.UnitModel;
import ti4.model.metadata.AutoPingMetadataManager;
import ti4.service.actioncard.CorruptionTimingService;
import ti4.service.actioncard.OracleDrawService;
import ti4.service.actioncard.SabotageService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.breakthrough.DeepgloomService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.modules.homebrew.CymiaeAgent;
import ti4.service.leader.agent.modules.homebrew.wftv.ArvaxiAgent;
import ti4.service.megagame.MegagameActionCardRules;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.objectives.CustomObjective;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;
import ti4.service.unit.AddUnitService;
import ti4.spring.context.SpringContext;
import ti4.spring.service.gameevent.GameEventDraft;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.GameSubEvent;
import ti4.spring.service.gameevent.TurnActionLog;

@UtilityClass
public class ActionCardHelper {

    private static final Set<String> WAR_MACHINE_IDS = Set.of(
            "war_machine1",
            "war_machine2",
            "war_machine3",
            "war_machine4",
            "war_machine_ds",
            "war_machine1_acd2",
            "war_machine2_acd2",
            "war_machine3_acd2",
            "war_machine4_acd2");
    private static final Set<String> MORALE_BOOST_IDS = Set.of("mb1", "mb2", "mb3", "mb4", "morale_boost_ds");
    private static final Set<String> WILD_MORALE_BOOST_IDS =
            Set.of("mb1", "mb2", "mb3", "mb4", "mbll", "morale_boost_ds");
    private static final Set<String> SHIELDS_HOLDING_IDS = Set.of("sh1", "sh2", "sh3", "sh4", "shields_holding_ds");

    public enum ACStatus {
        ralnelbt,
        morphabt,
        garbozia,
        purged
    }

    /**
     * Whether action cards that were discarded rather than played must be hidden from {@code viewer}.
     * Only ever true in Fog of War games with the option turned on, and never for a GM.
     * The option is checked before the viewer, because {@link Player#isGM()} is a guild role lookup.
     */
    public static boolean hidesUnplayedDiscards(Game game, Player viewer) {
        if (!game.isFowMode() || !game.getFowOption(FOWOption.HIDE_AC_DISCARD)) return false;
        return viewer == null || !viewer.isGM();
    }

    /** Whether {@code viewer} is allowed to see, and interact with, a given card in the discard pile. */
    public static boolean isDiscardVisible(Game game, Player viewer, String acId) {
        return isDiscardVisible(game, hidesUnplayedDiscards(game, viewer), acId);
    }

    /**
     * @param hideUnplayed the result of {@link #hidesUnplayedDiscards}, hoisted out of the loop by callers that
     *                     check a whole pile so the GM role lookup only happens once.
     */
    public static boolean isDiscardVisible(Game game, boolean hideUnplayed, String acId) {
        return !hideUnplayed || game.getPlayedActionCards().contains(acId);
    }

    public static void sendAmendmentReminder(Player player) {
        if (!player.getPlayableActionCards().contains("amendment")) {
            return;
        }
        List<Button> amendmentButtons = new ArrayList<>();
        amendmentButtons.add(Buttons.green(
                player.factionButtonChecker() + "resolveAmendmentStep1", "Resolve Amendment", CardEmojis.ActionCard));
        amendmentButtons.add(Buttons.declineDeleteButtons(Lang.of(player)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged()
                        + ", a reminder that _Amendment_ is played at the end of the status phase."
                        + " Once status homework is done, use the buttons to start the process.",
                amendmentButtons);
    }

    public static void sendActionCardInfo(Game game, Player player) {
        // AC INFO
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, getActionCardInfo(game, player, Lang.of(player)));
        Map<String, Integer> actionCards = player.getActionCards();
        if (actionCards != null && !actionCards.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    Msg.of("ac.hand.playPrompt"),
                    Lang.of(player),
                    game,
                    getPlayActionCardButtons(game, player));
        }

        if (game.isWildWildGalaxyMode()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), Msg.of("cardsinfo.hand.wild").build(game));
        }

        sendTrapCardInfo(player);
        sendPlotCardInfo(game, player);
        sendGarboziaInfo(game, player);
        sendMetamorphicInfo(game, player);
        HydromorphicHelper.sendHydromorphicInfo(game, player);
    }

    private static void sendGarboziaInfo(Game game, Player player) {
        if (player.hasPlanet("garbozia")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(), getGarboziaInfo(game), getPurgeGarboziaActionCardButtons(game));
        }
    }

    private static void sendMetamorphicInfo(Game game, Player player) {
        if (!player.hasUnlockedBreakthrough("morphabt")) {
            return;
        }
        Map<String, Integer> actionCards = game.getDiscardActionCards();
        List<Entry<String, Integer>> metamorphicCards = actionCards.entrySet().stream()
                .filter(entry -> game.getDiscardACStatus().get(entry.getKey()) == ACStatus.morphabt)
                .toList();
        if (metamorphicCards.isEmpty()) {
            return;
        }
        StringBuilder message = new StringBuilder("### ")
                .append(FactionEmojis.morpha)
                .append(" " + Msg.of("cardsinfo.hand.metamorphic").build(game));
        for (Entry<String, Integer> entry : metamorphicCards) {
            ActionCardModel actionCard = Mapper.getActionCard(entry.getKey());
            message.append(CardEmojis.getACEmoji(game))
                    .append(" _")
                    .append(actionCard.getName())
                    .append("_ `(")
                    .append(Helper.leftpad("" + entry.getValue(), 3))
                    .append(")`\n> ")
                    .append(actionCard.getRepresentationJustText(game))
                    .append('\n');
        }
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, message.toString());
    }

    private static String getGarboziaInfo(Game game) {
        StringBuilder sb = new StringBuilder();
        // ACTION CARDS
        sb.append("### ")
                .append(MiscEmojis.LegendaryPlanet)
                .append(" " + Msg.of("cardsinfo.hand.salvage").build(game))
                .append('\n');

        Map<String, Integer> actionCards = game.getDiscardActionCards();
        if (actionCards == null || actionCards.isEmpty()) {
            sb.append(Msg.of("cardsinfo.hand.none").build(game));
            return sb.toString();
        }

        int index = 1;
        for (Entry<String, Integer> ac : actionCards.entrySet()) {
            ACStatus status = game.getDiscardACStatus().getOrDefault(ac.getKey(), null);
            if (status != ACStatus.garbozia) continue;

            Integer value = ac.getValue();
            ActionCardModel actionCard = Mapper.getActionCard(ac.getKey());
            sb.append('`')
                    .append(index)
                    .append(".")
                    .append(Helper.leftpad("(" + value, 4))
                    .append(")`")
                    .append(actionCard.getRepresentation(game));
            index++;
        }
        return sb.toString();
    }

    public static Map<String, Integer> getGarboziaActionCards(Game game) {
        Map<String, Integer> cards = new HashMap<>();
        game.getDiscardACStatus().forEach((acAlias, status) -> {
            if (status == ActionCardHelper.ACStatus.garbozia) {
                cards.put(acAlias, game.getDiscardActionCards().get(acAlias));
            }
        });
        return cards;
    }

    private static final Map<String, List<String>> PRE_ASSIGNMENT_KEYS = Map.ofEntries(
            Map.entry("coup", List.of("Coup")),
            Map.entry("extremeduress", List.of("ExtremeDuress")),
            Map.entry("crisis", List.of("Crisis Target")),
            Map.entry("tf-stasis", List.of("Stasis Target")),
            Map.entry("disgrace", List.of("Public Disgrace", "Public Disgrace Only")),
            Map.entry("summit", List.of("Summit")),
            Map.entry("bounty_contracts", List.of("BountyContracts")),
            Map.entry("tf-reverse", List.of("Reverse Splice")),
            Map.entry("tf-manipulate", List.of("Manipulate Splice")),
            Map.entry("investments", List.of("Investments")),
            Map.entry("revolution", List.of("PreRevolution")),
            Map.entry("deflection", List.of("Deflection")),
            Map.entry("tf-tartarus", List.of("Tartarus")),
            Map.entry("tk-compose", List.of("Compose")),
            Map.entry("puppetsonastring", List.of("Puppets On A String")),
            Map.entry("relitigate", List.of("Relitigate")),
            Map.entry("escape_clause", List.of("escapeClausePreset")));

    public static void clearActionCardPresets(Game game, Set<String> acAliases) {
        for (String alias : acAliases) {
            for (String key : PRE_ASSIGNMENT_KEYS.getOrDefault(alias, List.of())) {
                game.removeStoredValue(key);
            }
        }
    }

    private static List<Button> getPurgeGarboziaActionCardButtons(Game game) {
        List<Button> buttons = new ArrayList<>();
        for (Entry<String, Integer> card : getGarboziaActionCards(game).entrySet()) {
            String key = card.getKey();
            Integer ident = card.getValue();
            ACStatus status = game.getDiscardACStatus().get(key);
            if (status == ACStatus.garbozia) {
                String id = Constants.AC_PLAY_FROM_HAND + ident;
                String label = Mapper.getActionCard(card.getKey()).getName();
                buttons.add(Buttons.red(id, label, CardEmojis.getACEmoji(game)));
            }
        }
        return buttons;
    }

    private static void sendTrapCardInfo(Player player) {
        if (player.hasAbility("cunning") || player.hasAbility("subterfuge")) { // Lih-zo trap abilities
            MessageHelper.sendMessageToPlayerCardsInfoThread(player, getTrapCardInfo(player));
        }
        if (player.hasAbility("classified_developments")) {
            String[] superWeapons = {
                "superweaponavailyn", "superweaponcaled", "superweaponglatison", "superweapongrom", "superweaponmors"
            };

            StringBuilder sb = new StringBuilder();
            sb.append(Msg.of("cardsinfo.hand.weapons").build(player));

            for (String id : superWeapons) {
                sb.append(Mapper.getRelic(id).getSimpleRepresentation());

                var location =
                        ButtonHelperAbilities.getLocationOfSuperweapon(player.getGame(), id.replace("superweapon", ""));
                if (location != null) {
                    sb.append(Msg.of("cardsinfo.hand.location").build(player) + " ")
                            .append(location.getRepresentationForButtons(Lang.of(player)));
                }
                if (MonumentsBRButtonHandler.hasArmageddonProjectSuperweapon(player.getGame(), player, id)) {
                    sb.append(Msg.of("cardsinfo.hand.copied").build(player));
                }
                sb.append('\n');
            }

            MessageHelper.sendMessageToPlayerCardsInfoThread(player, sb.toString());
        }
    }

    private static String getTrapCardInfo(Player player) {
        StringBuilder sb = new StringBuilder();
        sb.append('\n');
        sb.append(Msg.of("cardsinfo.hand.traps").build(player)).append('\n');
        int index = 1;
        Map<String, Integer> trapCards = player.getTrapCards();
        Map<String, String> trapCardsPlanets = player.getTrapCardsPlanets();
        if (trapCards != null) {
            if (trapCards.isEmpty()) {
                sb.append(Msg.of("cardsinfo.hand.none").build(player));
            } else {
                for (Map.Entry<String, Integer> trapCard : trapCards.entrySet()) {
                    Integer value = trapCard.getValue();
                    sb.append(index)
                            .append(". ")
                            .append(Helper.leftpad("(" + value, 4))
                            .append(")`");
                    index++;
                    sb.append(getTrapCardRepresentation(trapCard.getKey(), trapCardsPlanets));
                }
            }
        }
        return sb.toString();
    }

    private static String getTrapCardRepresentation(String trapID, Map<String, String> trapCardsPlanets) {
        StringBuilder sb = new StringBuilder();
        GenericCardModel trap = Mapper.getTrap(trapID);
        String planet = trapCardsPlanets.get(trapID);

        sb.append(trap.getRepresentation());
        if (planet != null) {
            Map<String, String> planetRepresentations = Mapper.getPlanetRepresentations();
            String representation = planetRepresentations.get(planet);
            if (representation == null) {
                representation = planet;
            }
            sb.append("\n> Planet: ").append(representation);
        }
        sb.append('\n');
        return sb.toString();
    }

    public static void sendPlotCardInfo(Game game, Player player) {
        if (player.hasAbility("plotsplots")
                || player.hasAbility("bladesorchestra")
                || player.hasAbility("puppetsoftheblade")) { // firmament/obsidian plot abilities
            List<Button> buttons = getPlotCardButtons(player);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(), getPlotCardInfo(game, player), buttons);
        }
    }

    private static List<Button> getPlotCardButtons(Player player) {
        boolean hasManageAbility = player.hasAbility("plotsplots");
        if (player.hasLeader("firmamenthero")) hasManageAbility = true;
        if (!hasManageAbility && player.getPlotCards().isEmpty()) return new ArrayList<>();

        List<Button> buttons = new ArrayList<>();
        Set<Entry<String, Integer>> plotCards = player.getPlotCards().entrySet();
        plotCards.stream()
                .map(plot -> Map.entry(plot.getValue(), Mapper.getPlot(plot.getKey())))
                .sorted(Comparator.comparingInt(Entry::getKey))
                .forEachOrdered(plotEntry -> {
                    GenericCardModel plot = plotEntry.getValue();
                    String buttonID = "addFactionTokenToPlot_" + plot.getAlias();
                    String buttonText = plot.localizedName(Lang.of(player));
                    buttons.add(Buttons.green(buttonID, buttonText));
                });
        plotCards.stream()
                .map(plot -> Map.entry(plot.getValue(), Mapper.getPlot(plot.getKey())))
                .sorted(Comparator.comparingInt(Entry::getKey))
                .forEachOrdered(plotEntry -> {
                    GenericCardModel plot = plotEntry.getValue();
                    String buttonID = "removeFactionTokenFromPlot_" + plot.getAlias();
                    Msg buttonText = Msg.of("ac.plot.removeFrom.button")
                            .with("plot", Arg.model(ModelType.GENERIC_CARD, plot.getAlias()));
                    List<String> factions = player.getPuppetedFactionsForPlot(plot.getAlias());
                    if (factions != null && !factions.isEmpty()) {
                        buttons.add(Buttons.red(buttonID, buttonText, Lang.of(player)));
                    }
                });
        if (player.hasAbility("plotsplots")) {
            buttons.add(Buttons.blue(
                    "scoreOtherPlayersSecrets", Msg.of("ac.plot.scoreOthersSecrets.button"), Lang.of(player)));
        }
        return buttons;
    }

    public static List<Button> getFactionButtonsForPlot(Game game, Player player, String plotID, String prefix) {
        List<Button> buttons = new ArrayList<>();
        List<String> factions = player.getPuppetedFactionsForPlot(plotID);
        game.getRealPlayers().forEach(p -> {
            boolean valid = factions == null || !factions.contains(p.getFaction());
            if (prefix.startsWith("remove")) valid = factions != null && factions.contains(p.getFaction());
            if (valid) {
                String id = prefix + plotID + "_" + p.getFaction();
                buttons.add(Buttons.green(id, "", p.getFactionEmojiOrColor()));
            }
        });
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        return buttons;
    }

    private static String getPlotCardInfo(Game game, Player player) {
        StringBuilder sb = new StringBuilder(Msg.of("cardsinfo.hand.plots").build(game));
        player.getPlotCards().entrySet().stream()
                .map(plot -> Map.entry(plot.getValue(), Mapper.getPlot(plot.getKey())))
                .sorted(Comparator.comparingInt(Entry::getKey))
                .forEachOrdered(plotEntry -> {
                    GenericCardModel plot = plotEntry.getValue();
                    Integer value = plotEntry.getKey();
                    List<String> factions = player.getPuppetedFactionsForPlot(plot.getAlias());
                    sb.append('`').append(Helper.leftpad("(" + value, 3)).append(")`");
                    sb.append(getPlotCardRepresentation(game, plot, factions));
                });
        return sb.toString();
    }

    private static String getPlotCardRepresentation(Game game, GenericCardModel plot, List<String> factions) {
        StringBuilder sb = new StringBuilder(plot.getRepresentation(Lang.of(game))).append('\n');
        if (factions != null) {
            List<String> factionEmojis = factions.stream()
                    .map(game::getPlayerFromColorOrFaction)
                    .filter(Objects::nonNull)
                    .map(Player::fogSafeEmoji)
                    .toList();
            sb.append("> ").append(String.join(", ", factionEmojis)).append('\n');
        }
        return sb.toString();
    }

    public static String getActionCardInfo(Game game, Player player) {
        return getActionCardInfo(game, player, Lang.of(player));
    }

    private static String getActionCardInfo(Game game, Player player, SupportedLanguage language) {
        StringBuilder sb = new StringBuilder();

        // ACTION CARDS
        sb.append(Msg.of("cardsinfo.hand.cards").build(language))
                .append(player.getAcCount())
                .append('/')
                .append(ButtonHelper.getACLimit(game, player))
                .append("):")
                .append('\n');
        int index = 1;

        Map<String, Integer> actionCards = player.getActionCards();
        if (actionCards == null || actionCards.isEmpty()) {
            sb.append(Msg.of("cardsinfo.hand.none").build(language));
            return sb.toString();
        }

        for (Map.Entry<String, Integer> ac : actionCards.entrySet()) {
            ActionCardModel actionCard = Mapper.getActionCard(ac.getKey());
            sb.append(index).append("\\. ");
            index++;

            if (actionCard == null) {
                sb.append(Msg.of("cardsinfo.hand.missing").build(language));
            } else {
                sb.append(CardEmojis.getACEmoji(game))
                        .append(actionCard.isWild(game) ? CardEmojis.Event : "")
                        .append(" _")
                        .append(actionCard.localizedName(language))
                        .append("_ `(")
                        .append(Helper.leftpad("" + ac.getValue(), 3))
                        .append(")`\n> ")
                        .append(actionCard.getRepresentationJustText(game, language))
                        .append('\n');
                if (actionCard.getNotes() != null) {
                    // isTwilightKart is Deprecated. remove entire if-statement once isTwilightKart is removed
                    if (game != null && game.isTwilightKart() && "tf-starflare".equalsIgnoreCase(actionCard.getID())) {
                        continue;
                    }
                    sb.append("> -# [").append(actionCard.getNotes()).append("]\n");
                }
            }
        }
        return sb.toString();
    }

    private static List<Button> getPlayActionCardButtons(Game game, Player player) {
        List<Button> acButtons = new ArrayList<>();
        Map<String, Integer> actionCards = player.getActionCards();

        if (actionCards != null
                && !actionCards.isEmpty()
                && !player.hasAbility("hydromorphic")
                && !IsPlayerElectedService.isPlayerElected(game, player, "censure")
                && !IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            SupportedLanguage language = Lang.of(player);
            for (Map.Entry<String, Integer> ac : actionCards.entrySet()) {
                Integer value = ac.getValue();
                String key = ac.getKey();
                String acName = Mapper.getActionCard(key).localizedName(language);
                acButtons.add(Buttons.red(
                        Constants.AC_PLAY_FROM_HAND + value,
                        handCardButton(value, acName),
                        language,
                        CardEmojis.getACEmoji(game)));
            }
        }
        if (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            acButtons.add(
                    Buttons.blue("getDiscardButtonsACs", Msg.of("ac.hand.discardCensured.button"), Lang.of(player)));
        } else {
            acButtons.add(Buttons.blue("getDiscardButtonsACs", Msg.of("ac.hand.discard.button"), Lang.of(player)));
        }
        if (actionCards != null
                && !actionCards.isEmpty()
                && !IsPlayerElectedService.isPlayerElected(game, player, "censure")
                && hasPrePlayCards(player)) {
            acButtons.add(
                    Buttons.gray("checkForAllACAssignments", Msg.of("ac.hand.preAssign.button"), Lang.of(player)));
        }

        return acButtons;
    }

    private static boolean hasPrePlayCards(Player player) {
        List<String> prePlayable = List.of(
                "coup",
                "crisis",
                "tf-stasis",
                "extremeduress",
                "disgrace",
                "investments",
                "tf-reverse",
                "puppetsonastring",
                "tf-manipulate",
                "revolution",
                "deflection",
                "summit",
                "bounty_contracts",
                "escape_clause",
                "tk-compose",
                "relitigate");
        List<String> actionCards = new ArrayList<>(player.getActionCards().keySet());
        if (player.hasPlanet("garbozia")) {
            actionCards.addAll(getGarboziaActionCards(player.getGame()).keySet());
        }
        return CollectionUtils.containsAny(prePlayable, actionCards);
    }

    private static List<Button> getGarboziaComponentActionCards(Player player) {
        List<Button> acButtons = new ArrayList<>();
        Map<String, Integer> garboziaCards = getGarboziaActionCards(player.getGame());
        if (player.hasPlanet("garbozia") && !garboziaCards.isEmpty()) {
            for (Entry<String, Integer> ac : garboziaCards.entrySet()) {
                Integer value = ac.getValue();
                String key = ac.getKey();
                String acName = Mapper.getActionCard(key).getName();
                ActionCardModel actionCard = Mapper.getActionCard(key);
                if (actionCard.isActionWindow()) {
                    acButtons.add(Buttons.red(
                            Constants.AC_PLAY_FROM_HAND + value,
                            handCardButton(value, acName),
                            Lang.forCorrectChannel(player),
                            MiscEmojis.LegendaryPlanet));
                }
            }
        }
        return acButtons;
    }

    private static boolean isPlayedAsComponentAction(Game game, Player player, ActionCardModel actionCard) {
        return actionCard.isActionWindow()
                && "action".equalsIgnoreCase(game.getPhaseOfGame())
                && player.isActivePlayer();
    }

    public static List<Button> getActionPlayActionCardButtons(Player player) {
        List<Button> acButtons = new ArrayList<>();
        if (IsPlayerElectedService.isPlayerElected(player.getGame(), player, "censure")
                || IsPlayerElectedService.isPlayerElected(player.getGame(), player, "absol_censure")) {
            return acButtons;
        }
        Map<String, Integer> actionCards = player.getActionCards();
        if (actionCards != null && !actionCards.isEmpty()) {
            for (Map.Entry<String, Integer> ac : actionCards.entrySet()) {
                Integer value = ac.getValue();
                String key = ac.getKey();
                String acName = Mapper.getActionCard(key).getName();
                ActionCardModel actionCard = Mapper.getActionCard(key);
                if (actionCard.isActionWindow()) {
                    acButtons.add(Buttons.red(
                            Constants.AC_PLAY_FROM_HAND + value,
                            handCardButton(value, acName),
                            Lang.forCorrectChannel(player),
                            CardEmojis.getACEmoji(player)));
                }
            }
        }
        acButtons.addAll(getGarboziaComponentActionCards(player));
        return acButtons;
    }

    private static List<Button> getGarboziaCombatActionCards(Player player) {
        List<Button> acButtons = new ArrayList<>();
        Map<String, Integer> garboziaCards = getGarboziaActionCards(player.getGame());
        if (player.hasPlanet("garbozia") && !garboziaCards.isEmpty()) {
            for (Entry<String, Integer> ac : garboziaCards.entrySet()) {
                Integer value = ac.getValue();
                String key = ac.getKey();
                String ac_name = Mapper.getActionCard(key).getName();
                ActionCardModel actionCard = Mapper.getActionCard(key);
                String actionCardWindow = actionCard.getWindow();
                if (isCombatWindow(actionCardWindow)) {
                    acButtons.add(Buttons.red(
                            Constants.AC_PLAY_FROM_HAND + value,
                            handCardButton(value, ac_name),
                            Lang.forCorrectChannel(player),
                            MiscEmojis.LegendaryPlanet));
                }
            }
        }
        return acButtons;
    }

    public static boolean isCombatWindow(String window) {
        return window.contains("combat")
                || window.contains("roll")
                || window.contains("hit")
                || window.toLowerCase().contains("sustain damage")
                || window.contains("commits");
    }

    public static List<Button> getCombatActionCardButtons(Player player) {
        List<Button> acButtons = new ArrayList<>();
        Map<String, Integer> actionCards = player.getActionCards();
        if (actionCards != null && !actionCards.isEmpty()) {
            for (Map.Entry<String, Integer> ac : actionCards.entrySet()) {
                Integer value = ac.getValue();
                String key = ac.getKey();
                String acName = Mapper.getActionCard(key).getName();
                ActionCardModel actionCard = Mapper.getActionCard(key);
                String actionCardWindow = actionCard.getWindow();
                if (isCombatWindow(actionCardWindow)) {
                    acButtons.add(Buttons.red(
                            Constants.AC_PLAY_FROM_HAND + value,
                            handCardButton(value, acName),
                            Lang.forCorrectChannel(player),
                            CardEmojis.getACEmoji(player)));
                }
            }
        }
        acButtons.addAll(getGarboziaCombatActionCards(player));
        return acButtons;
    }

    public static void sendACDiscardButtons(Player player) {
        List<Button> buttons = getDiscardActionCardButtons(player, false);
        Msg msg = withPlayer(Msg.of("ac.discard.discardOne"), player, PlayerForm.UNFOGGED);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), msg, Lang.of(player), player.getGame(), buttons);
    }

    private static void sendSchemingDiscardButtons(Player player) {
        List<Button> buttons = getDiscardActionCardButtons(player, false);
        Msg msg = withPlayer(Msg.of("ac.discard.scheming"), player, PlayerForm.UNFOGGED);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), msg, Lang.of(player), player.getGame(), buttons);
    }

    public static void sendDiscardAndDrawActionCardButtons(Player player) {
        List<Button> buttons = getDiscardActionCardButtonsWithSuffix(player, "redraw");
        Msg msg = withPlayer(Msg.of("ac.discard.discardAndRedraw"), player, PlayerForm.UNFOGGED);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), msg, Lang.of(player), player.getGame(), buttons);
    }

    public static List<Button> getDiscardActionCardButtons(Player player, boolean doingAction) {
        return getDiscardActionCardButtonsWithSuffix(player, doingAction ? "stall" : "");
    }

    public static List<Button> getDiscardActionCardButtonsWithSuffix(Player player, String suffix) {
        List<Button> acButtons = new ArrayList<>();
        Map<String, Integer> actionCards = player.getActionCards();

        if (actionCards != null && !actionCards.isEmpty()) {
            for (Map.Entry<String, Integer> ac : actionCards.entrySet()) {
                Integer value = ac.getValue();
                String key = ac.getKey();
                String acName = Mapper.getActionCard(key).getName();
                acButtons.add(Buttons.blue(
                        "ac_discard_from_hand_" + value + suffix,
                        handCardButton(value, acName),
                        Lang.of(player),
                        CardEmojis.getACEmoji(player)));
            }
        }
        return acButtons;
    }

    public static List<Button> getToBeStolenActionCardButtons(Player player) {
        List<Button> acButtons = new ArrayList<>();
        if (XinTechHandler.hasAstromanticCloakSteel(player)) {
            return acButtons;
        }
        Map<String, Integer> actionCards = player.getActionCards();
        if (actionCards != null && !actionCards.isEmpty()) {
            for (Map.Entry<String, Integer> ac : actionCards.entrySet()) {
                Integer value = ac.getValue();
                String key = ac.getKey();
                String acName = Mapper.getActionCard(key).getName();
                acButtons.add(Buttons.red(
                        "takeAC_" + value + "_" + player.getFaction(), acName, CardEmojis.getACEmoji(player)));
            }
        }
        return acButtons;
    }

    @ButtonHandler(value = "refreshACInfo", save = false)
    public static void sendActionCardInfo(Game game, Player player, GenericInteractionCreateEvent event) {
        String headerText = player.getRepresentation() + CommandHelper.getHeaderText(event);
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, headerText);
        sendActionCardInfo(game, player);
    }

    public static void discardAC(GenericInteractionCreateEvent event, Game game, Player player, int acNumericalID) {
        String acID = null;
        for (Map.Entry<String, Integer> ac : player.getActionCards().entrySet()) {
            if (ac.getValue().equals(acNumericalID)) {
                acID = ac.getKey();
            }
        }

        if (acID == null || !game.discardActionCard(player.getUserID(), acNumericalID)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("ac.errors.noSuchIdRetryWithId").with("id", String.valueOf(acNumericalID)),
                    Lang.forCorrectChannel(player),
                    game);
            return;
        }
        Msg message = withPlayer(Msg.of("ac.discard.discarded"), player, PlayerForm.REPRESENTATION_NO_PING)
                .with("card", Arg.raw(Mapper.getActionCard(acID).getName()))
                .with("representation", Arg.raw(Mapper.getActionCard(acID).getRepresentation(game)));
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message, Lang.forCorrectChannel(player), game);
        sendActionCardInfo(game, player);
    }

    public void discardRandomAC(GenericInteractionCreateEvent event, Game game, Player player, int count) {
        if (count < 1) {
            return;
        }
        int discardedCount = 0;
        StringBuilder message = new StringBuilder(text(
                        withPlayer(Msg.of("ac.discard.discardedRandom"), player, PlayerForm.REPRESENTATION_NO_PING)
                                .with("count", Arg.count(count)),
                        Lang.forCorrectChannel(player),
                        game))
                .append('\n');
        while (count > 0 && !player.getActionCards().isEmpty()) {
            Map<String, Integer> actionCards_ = player.getActionCards();
            List<String> cards_ = new ArrayList<>(actionCards_.keySet());
            Collections.shuffle(cards_, RandomHelper.current());
            String acID = cards_.getFirst();
            boolean removed = game.discardActionCard(player.getUserID(), actionCards_.get(acID));
            if (!removed) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("ac.errors.noSuchCardWithId").with("id", Arg.raw(acID)),
                        Lang.forCorrectChannel(player),
                        game);
                return;
            }
            message.append(Mapper.getActionCard(acID).getRepresentation(game));
            discardedCount++;
            count--;
        }
        MorphaUnitHandler.recordCytoplasmicTransportDiscards(game, player, discardedCount);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message.toString());
        sendActionCardInfo(game, player);
    }

    public static void drawActionCards(Player player, int count) {
        drawActionCards(player.getGame(), player, count, true, true, false);
    }

    public static void drawActionCardsNoAutonetic(Player player, int count) {
        drawActionCards(player.getGame(), player, count, true, false, false);
    }

    public static void drawActionCardsNoAbilities(Player player, int count) {
        drawActionCards(player.getGame(), player, count, false, false, false);
    }

    public static void drawActionCardsSilent(Player player, int count) {
        drawActionCards(player.getGame(), player, count, true, true, true);
    }

    private static void drawActionCards(
            Game game, Player player, int count, boolean scheming, boolean autonetic, boolean silent) {
        if (count > 10) {
            MessageHelper.sendMessageToCorrectChannel(player, Msg.of("ac.draw.tooMany"));
            return;
        }
        if (autonetic && player.hasAbility("autonetic_memory")) {
            ButtonHelperAbilities.autoneticMemoryStep1(player, count);
            return;
        }

        boolean schemingApplied = scheming && player.hasAbility("scheming");
        if (schemingApplied) {
            count++;
        }
        if (OracleDrawService.shouldSplitDraw(player, count)) {
            OracleDrawService.drawOneAtATime(game, player, count, schemingApplied, silent);
            return;
        }
        game.drawActionCard(player.getUserID(), count);
        finishActionCardDraw(game, player, count, schemingApplied, silent);
    }

    public static void finishActionCardDraw(
            Game game, Player player, int count, boolean schemingApplied, boolean silent) {
        sendActionCardInfo(game, player);
        ButtonHelper.checkACLimit(game, player);
        if (schemingApplied) {
            DeepgloomService.spendOneDebt(game, player, "scheming");
            sendSchemingDiscardButtons(player);
        }
        CommanderUnlockCheckService.checkPlayer(player, "yssaril");
        BloomAbilityHandler.offerNeurotropicActive(game, player);

        if (!silent) {
            Msg message = withPlayer(Msg.of("ac.draw.drew"), player, PlayerForm.REPRESENTATION)
                    .with("count", Arg.count(count))
                    .with("scheming", schemingApplied ? "yes" : "no");
            MessageHelper.sendMessageToCorrectChannel(player, message);
        }
    }

    private static boolean isDeadlyPlotOutsideAgendaPhase(Game game, String acID) {
        return "deadly_plot".equals(acID) && AgendaHelper.isAgendaResolvingOutsideAgendaPhase(game);
    }

    public static String resolveActionCard(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            String acID,
            int acIndex,
            MessageChannel channel) {
        return resolveActionCard(event, game, player, acID, acIndex, channel, false);
    }

    public static String resolveActionCard(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            String acID,
            int acIndex,
            MessageChannel channel,
            boolean purgeFromDiscard) {
        if (player.hasAbility("hydromorphic")) {
            return "You cannot use Action Card effects while you have Hydromorphic.";
        }
        if (XyrixLeadersHandler.preventsOpponentActionCards(game, player)) {
            return "You cannot play action cards during the active player's turn due to _Intillectual Immunity_.";
        }
        MessageChannel mainGameChannel = game.getMainGameChannel() == null ? channel : game.getMainGameChannel();
        ActionCardModel actionCard = Mapper.getActionCard(acID);
        String actionCardTitle = actionCard.getName();
        String actionCardWindow = actionCard.getWindow();
        boolean twinned = (acIndex == -99);
        String megagameRefusal = MegagameActionCardRules.presetOnlyRefusal(event, game, acID, actionCardTitle);
        if (megagameRefusal != null) {
            return megagameRefusal;
        }

        String activePlayerID = game.getActivePlayerID();
        if (player.isPassed() && activePlayerID != null) {
            Player activePlayer = game.getPlayer(activePlayerID);
            if (activePlayer != null
                    && activePlayer != player
                    && (activePlayer.hasTech("tp") || activePlayer.hasTech("tf-crafty"))) {
                return text(Msg.of("ac.errors.passedTransparasteel"), Lang.forCorrectChannel(player), game);
            }
        }

        if ("blackmarketdealing".equals(acID)
                && game.getPhaseOfGame().toLowerCase().contains("agenda")
                && game.isHiddenAgendaMode()
                && game.getStoredValue("executiveOrder").isEmpty()) {
            return text(Msg.of("ac.errors.hiddenAgendaTransactions"), Lang.forCorrectChannel(player), game);
        }

        if (isDeadlyPlotOutsideAgendaPhase(game, acID)) {
            return text(Msg.of("ac.errors.deadlyPlotOutsideAgendaPhase"), Lang.forCorrectChannel(player), game);
        }

        if (actionCard.isActionWindow() && game.getPlayer(activePlayerID) != player && !game.isTwilightsFallMode()) {
            return text(Msg.of("ac.errors.notActivePlayer"), Lang.forCorrectChannel(player), game);
        }
        if (CorruptionTimingService.isBlocked(game, player, acID)) {
            return CorruptionTimingService.blockedMessage(player);
        }
        if (ButtonHelper.isPlayerOverLimit(game, player)) {
            return text(
                    withPlayer(Msg.of("ac.errors.overLimit"), player, PlayerForm.UNFOGGED),
                    Lang.forCorrectChannel(player),
                    game);
        }
        if (game.isStellarAtomicsMode()
                && "agenda".equalsIgnoreCase(actionCard.getPhase())
                && game.isRevealed(CustomObjective.STELLAR_ATOMICS)) {
            if (!game.isScoredBy(CustomObjective.STELLAR_ATOMICS, player.getUserID())) {
                return text(
                        withPlayer(Msg.of("ac.errors.stellarAtomicsTokenRemoved"), player, PlayerForm.UNFOGGED),
                        Lang.forCorrectChannel(player),
                        game);
            }
        }
        // // Async leniency: reveal-window agenda cards may still be played anywhere before outcome resolution.
        // if (actionCard.getPlayTiming().isDuringAgendaReveal() && !AgendaHelper.isPreResolutionAgendaPhase(game)) {
        //     return "This action card can only be played during the agenda phase before outcome resolution.";
        // }

        CryypterHelper.checkForAssigningYssarilEnvoy(event, game, player, acID);
        if (game.isWildWildGalaxyMode() && isAnyMoraleBoost(actionCard)) {
            game.setStoredValue("wildMB" + player.getFaction(), "yes");
        }

        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                game.getStoredValue("currentActionSummary" + player.getFaction()) + " Played the _" + actionCardTitle
                        + "_ action card.");

        boolean fromGarbozia = false;
        if (!twinned) {
            if (purgeFromDiscard
                    || player.hasPlanet("garbozia")
                            && game.getDiscardACStatus().getOrDefault(acID, null) == ACStatus.garbozia) {
                game.getDiscardACStatus().put(acID, ACStatus.purged);
                game.getPlayedActionCards().add(acID);
                if (!purgeFromDiscard && !game.isFowMode()) {
                    fromGarbozia = true;
                }
            } else if (player.hasAbility("cybernetic_madness")) {
                game.purgedActionCard(player.getUserID(), acIndex, true);
                OblivionUnitHandler.doOblivionMechCheck(game, player);
            } else {
                game.discardActionCard(player.getUserID(), acIndex, true);
            }
        }
        recordTrackedActionCardPlay(game, player, actionCardTitle);
        if (!twinned && actionCard.hasWindowStartingWithAction() && player.isActivePlayer()) {
            ArtificialGodsLegendaryHandler.offerTerminus(game, player, acID, actionCardTitle);
        }
        if (isPlayedAsComponentAction(game, player, actionCard)) {
            TurnActionLog.recordComponent(game, "actionCard");
        }
        if (!GameEventDraft.stage(
                game, new GameSubEvent.ActionCardPlayed(player.getFaction(), acID, actionCardTitle))) {
            GameEventService.commit(
                    game,
                    GameEventType.CARD_PLAY_ACTION_CARD,
                    player,
                    Map.of("cardId", acID, "cardName", actionCardTitle));
        }
        ActionCardTargets.recordOnPlay(game, player, actionCard);

        boolean hasUnyieldingWill = player.hasTech("baarvag");
        boolean actionCardIsCancelable = isActionCardCancelable(actionCard) && !twinned && !hasUnyieldingWill;

        String pingGame = actionCardIsCancelable ? game.getPing() + ", " : "";
        String message = fromGarbozia
                ? pingGame + FoWHelper.actorOrAnon(game, player, "someone") + " purged the action card _"
                        + actionCardTitle + "_ using _Dok 'N Pic's Salvage Yard_."
                : text(
                        withCard(Msg.of("ac.play.played"), actionCardTitle)
                                .with("ping", actionCardIsCancelable ? "yes" : "no")
                                .with("gamePing", Arg.raw(game.getPing()))
                                .with("player", Arg.player(player)),
                        Lang.of(game),
                        game);
        if (hasUnyieldingWill && isActionCardCancelable(actionCard) && !twinned) {
            message += " This card cannot be canceled due to _Unyielding Will_.";
        }

        List<Button> buttons = new ArrayList<>();

        boolean actionCardIsSabotageOrShatter = isSabotageOrShatter(acID);
        boolean actionCardIsImmediateCancellation = actionCardIsSabotageOrShatter;
        if (actionCardIsCancelable && !actionCardIsImmediateCancellation) {
            Button sabotageButton = Buttons.red(
                    SabotageButtonIds.format("ac", acID, player.getFaction()),
                    Msg.of("ac.sabotage.cancelWithSabotage.button"),
                    Lang.of(game),
                    MiscEmojis.Sabotage);
            buttons.add(sabotageButton);
        }
        MonumentsButtonHandler.gainKVDTradeGoods(game, player, actionCardTitle);

        if (actionCardIsCancelable) {
            BeansMonumentHandler.offerNetrunnersMonumentCancellation(game, player, acID, actionCardTitle);
            for (Player empy : game.getRealPlayers()) {
                if (!empy.hasUnit("empyrean_mech")
                        || !ButtonHelperFactionSpecific.isNextToEmpyMechs(game, player, empy)
                        || ButtonHelper.isLawInPlay(game, "articles_war")) {
                    continue;
                }
                Button empyButton = Buttons.gray(
                        SabotageButtonIds.format("empy", acID, player.getFaction()),
                        withCard(Msg.of("ac.sabotage.cancelWithWatcher.button"), actionCardTitle),
                        Lang.of(empy),
                        UnitEmojis.mech);
                List<Button> empyButtons = new ArrayList<>();
                empyButtons.add(empyButton);
                Button refuse = Buttons.deleteButtons(Lang.of(game));
                empyButtons.add(refuse);
                MessageHelper.sendMessageToChannelWithButtons(
                        empy.getCardsInfoThread(),
                        withCard(
                                withPlayer(Msg.of("ac.sabotage.watcherOffer"), empy, PlayerForm.UNFOGGED),
                                actionCardTitle),
                        Lang.of(empy),
                        game,
                        empyButtons);
            }
            Player tfTriune = Helper.getPlayerFromUnit(game, "tf-triune");
            if (tfTriune != null && ButtonHelperFactionSpecific.isNextToTriunes(game, player, tfTriune)) {
                Button tfButton = Buttons.gray(
                        SabotageButtonIds.format("tf", acID, player.getFaction()),
                        withCard(Msg.of("ac.sabotage.cancelWithTriunes.button"), actionCardTitle),
                        Lang.of(tfTriune),
                        UnitEmojis.fighter);
                List<Button> tfButtons = new ArrayList<>();
                tfButtons.add(tfButton);
                Button refuse = Buttons.deleteButtons(Lang.of(game));
                tfButtons.add(refuse);
                MessageHelper.sendMessageToChannelWithButtons(
                        tfTriune.getCardsInfoThread(),
                        withCard(
                                withPlayer(Msg.of("ac.sabotage.triuneOffer"), tfTriune, PlayerForm.UNFOGGED),
                                actionCardTitle),
                        Lang.of(tfTriune),
                        game,
                        tfButtons);
            }
            String instinctTrainingID = "it";
            for (Player player2 : game.getPlayers().values()) {
                if (!player.equals(player2)
                        && player2.hasTechReady(instinctTrainingID)
                        && player2.getStrategicCC() > 0) {
                    List<Button> xxchaButtons = new ArrayList<>();
                    xxchaButtons.add(Buttons.gray(
                            SabotageButtonIds.format("xxcha", acID, player.getFaction()),
                            withCard(Msg.of("ac.sabotage.cancelWithInstinctTraining.button"), actionCardTitle),
                            Lang.of(player2),
                            FactionEmojis.Xxcha));
                    xxchaButtons.add(Buttons.deleteButtons(Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player2.getCardsInfoThread(),
                            withCard(
                                    withPlayer(
                                            Msg.of("ac.sabotage.instinctTrainingOffer"), player2, PlayerForm.UNFOGGED),
                                    actionCardTitle),
                            Lang.of(player2),
                            game,
                            xxchaButtons);
                }
            }
        }
        Consumer<Message> pingPrompt = game.isFowMode()
                ? sentMessage ->
                        ActionCardPingButtonHandler.sendPingPrompt(player, sentMessage.getId(), actionCardTitle)
                : null;

        MessageEmbed acEmbed = actionCard.getRepresentationEmbed(false, true, game, Lang.of(game));
        if (!game.isFowMode() && event instanceof ButtonInteractionEvent bEvent) {
            if (bEvent.getChannel().getName().toLowerCase().contains("-vs-")) {
                MessageHelper.sendMessageToChannelWithEmbed(bEvent.getChannel(), message, acEmbed);
            }
        }
        SpringContext.getBean(CombatReplayService.class)
                .mirrorActionCardPlayed(
                        game,
                        player,
                        actionCard.getAlias(),
                        player.getCorrectChannel().getName(),
                        getCombatReplayTrackedEvent(actionCard));

        if (actionCardIsImmediateCancellation) {
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                    mainGameChannel, message, Collections.singletonList(acEmbed), null, pingPrompt);
            if (actionCardIsSabotageOrShatter && game.isWildWildGalaxyMode()) {
                Button codex1 = Buttons.green("codexCardPick_1", Msg.of("common.game.firstCard.button"), Lang.of(game));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        text(
                                withPlayer(
                                        Msg.of("ac.sabotage.wildWildGalaxyPickUp"), player, PlayerForm.REPRESENTATION),
                                Lang.forCorrectChannel(player),
                                game),
                        List.of(codex1));
            }
        } else {
            String buttonLabel =
                    text(withCard(Msg.of("ac.resolve.button"), actionCardTitle), Lang.forCorrectChannel(player), game);
            String automationID = actionCard.getAutomationID();

            if (!actionCardIsCancelable) {
                MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                        mainGameChannel, message, Collections.singletonList(acEmbed), null, pingPrompt);
            } else {
                if (SabotageService.isSaboAllowed(game, player)) {
                    String cancelName = game.isTwilightsFallMode() ? "shatter" : "sabotage";
                    buttons.add(Buttons.blue(
                            "no_sabotage",
                            Msg.of("ac.sabotage.no.button").with("cancel", cancelName),
                            Lang.of(game),
                            MiscEmojis.NoSabo));
                    buttons.add(Buttons.gray(
                            player.factionButtonChecker() + "moveAlongAfterAllHaveReactedToAC_" + acID,
                            Msg.of("ac.sabotage.pauseTimer.button").with("cancel", cancelName),
                            Lang.of(game)));
                    MessageHelper.sendSaboableActionCardMessage(
                            mainGameChannel,
                            message,
                            game,
                            player,
                            Collections.singletonList(acEmbed),
                            buttons,
                            pingPrompt,
                            acID);
                } else {
                    MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                            mainGameChannel, message, Collections.singletonList(acEmbed), null, pingPrompt);
                    StringBuilder noSabosMessage =
                            new StringBuilder("> " + SabotageService.noSaboReason(game, player, Lang.of(game)));
                    if (!game.isFowMode()) {
                        boolean instinctTraining = false, watcher = false, triune = false;
                        for (Player p : game.getRealPlayers()) {
                            if (p == player) continue;
                            if (!instinctTraining && p.hasTechReady("it")) {
                                noSabosMessage
                                        .append("\n> ")
                                        .append(text(
                                                Msg.of("ac.sabotage.mayHaveInstinctTraining"), Lang.of(game), game));
                                instinctTraining = true;
                            }
                            if (!watcher && p.hasUnit("empyrean_mech")) {
                                noSabosMessage
                                        .append("\n> ")
                                        .append(text(Msg.of("ac.sabotage.mayHaveWatcher"), Lang.of(game), game));
                                watcher = true;
                            }
                            if (!triune && p.hasUnit("tf-triune")) {
                                noSabosMessage
                                        .append("\n> ")
                                        .append(text(Msg.of("ac.sabotage.mayHaveTriunes"), Lang.of(game), game));
                                triune = true;
                            }
                        }
                    }
                    MessageHelper.sendMessageToChannel(mainGameChannel, noSabosMessage.toString());
                }
            }

            MessageChannel channel2 = player.getCorrectChannel();
            ActionCardResolvePrompts prompts =
                    new ActionCardResolvePrompts(player, game, actionCardTitle, actionCardIsCancelable);
            if ("investments".equals(automationID)) {
                serveManipulateInvestmentButtons(game, player);
            }
            if ("deflection".equals(automationID) || "tf-tartarus".equals(automationID)) {
                List<Button> scButtons = new ArrayList<>();
                for (int sc : game.getSCList()) {
                    TI4Emoji scEmoji = CardEmojis.getSCBackFromInteger(sc);
                    Button button;
                    if (scEmoji != CardEmojis.SCBackBlank) {
                        button = Buttons.gray(
                                player.factionButtonChecker() + "deflectSC_" + sc, Helper.getSCName(sc, game), scEmoji);
                    } else {
                        button = Buttons.gray(
                                player.factionButtonChecker() + "deflectSC_" + sc,
                                prompts.strategyCardLabel(sc, Helper.getSCName(sc, game)));
                    }
                    scButtons.add(button);
                }
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.withPlayerText(Msg.of("ac.target.chooseStrategyCard")), scButtons);
            }

            if ("arch_expedition".equals(automationID)) {
                List<Button> scButtons = ButtonHelperActionCards.getArcExpButtons(game, player);
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.withPlayerText(Msg.of("ac.target.archaeologicalExpedition")), scButtons);
            }

            if ("planetary_rigs".equals(automationID)) {
                List<Button> acbuttons = ButtonHelperHeroes.getAttachmentSearchButtons(game, player);
                String msg = player.getRepresentation()
                        + ", after checking for Sabos, first declare what planet you mean to put an attachment on, then hit the button to resolve.";
                if (acbuttons.isEmpty()) {
                    msg = player.getRepresentation()
                            + ", there were no attachments found in the applicable exploration decks.";
                }
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, acbuttons);
            }
            String cancelReminder = actionCardIsCancelable ? "after checking for Sabos, " : "";
            // The body (everything after "<rep>, ") is kept separate so the main-channel sender can
            // omit the representation entirely under fog instead of stripping it back out afterwards.
            String introBody = cancelReminder + "please use buttons to resolve _" + actionCardTitle + "_.";
            String introMsg = player.getRepresentation() + ", " + introBody;
            String targetMsg =
                    " A reminder that you should declare which %s you are targeting now, before other players choose whether they will Sabo.";

            if ("escape_clause".equals(automationID)) {
                EscapeClauseActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("audit".equals(automationID)) {
                AuditBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("dubious_occultist".equals(automationID)) {
                DubiousOccultistBRActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("entanglement".equals(automationID)) {
                EntanglementBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("entente".equals(automationID)) {
                EntenteBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("frame_shift".equals(automationID)) {
                FrameShiftBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("innovative_officer".equals(automationID)) {
                InnovativeOfficerBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("partisans".equals(automationID)) {
                PartisansBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("pirate_horde".equals(automationID)) {
                PirateHordeBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("pro_forma_session".equals(automationID)) {
                ProFormaSessionBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("repurpose".equals(automationID)) {
                RepurposeBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("stolen_files".equals(automationID)) {
                StolenFilesBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if (CovertExchangeActionCardHandler.AUTOMATION_ID.equals(automationID)) {
                CovertExchangeActionCardHandler.offerResolution(player, introMsg);
            }
            if ("unconventional_diplomacy".equals(automationID)) {
                UnconventionalDiplomacyBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("stasis_teams".equals(automationID)) {
                StasisTeamsBrActionCardHandler.offerResolution(game, player, introMsg);
            }
            if ("war_games".equals(automationID)) {
                WarGamesBrActionCardHandler.offerResolution(game, player, introMsg);
            }

            List<Button> codedButtons = new ArrayList<>();
            if ("plagiarize".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "getPlagiarizeButtons", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.declare(Target.TECHNOLOGY), codedButtons);
            }

            if ("mining_initiative".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "miningInitiative", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLANET), codedButtons);
            }

            if ("revolution".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "willRevolution", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("professional_archeologists".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveProfessionalArcheologists", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            // if ("special_session".equals(automationID)) {
            //     codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveVeto", buttonLabel));
            //     MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            // }

            if ("war_machine".equals(automationID)) {
                player.addSpentThing("warmachine");
            }

            if ("economic_initiative".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "economicInitiative", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("confounding".equals(automationID)) {
                codedButtons.add(Buttons.green("autoresolve_manual", prompts.resolveLabel()));
                sendResolveMsgToMainChannel(prompts.introBody(), codedButtons, player, game);
            }

            if ("confusing".equals(automationID)) {
                codedButtons.add(Buttons.green("autoresolve_manual", prompts.resolveLabel()));
                sendResolveMsgToMainChannel(prompts.declareInBody(Target.PLAYER), codedButtons, player, game);
            }

            if ("reveal_prototype".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveResearch", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.researching(), codedButtons);
            }

            if ("side_project".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "sideProject", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2,
                        introMsg + " A reminder that since you are researching,"
                                + " you need not declare what technology you will get until after other players have chosen whether they will Sabo.",
                        codedButtons);
            }

            if ("brutal_occupation".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "brutalOccupation", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "planet"), codedButtons);
            }

            if ("stolen_prototype".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveResearch", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "destroyed unit"), codedButtons);
            }

            if ("skilled_retreat".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "retreat_" + game.getActiveSystem() + "_skilled",
                        prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.retreat(), codedButtons);
            }

            if ("reparations".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveReparationsStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLANETS), codedButtons);
            }

            if ("distinguished".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveDistinguished", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("uprising".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveUprisingStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLANET), codedButtons);
            }

            if ("tomb_raiders".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveTombRaiders", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("plunder".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolvePlunder", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("counterfeit".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveCounterfeit", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("hijack".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "hijackResolve", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("artifact_hunters".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveArtifactHunters", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("artifact_research".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveArtifactResearch", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("bounty".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveBounty", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "destroyed unit"), codedButtons);
            }

            if ("heist".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveHeist", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("mysterious_brokers".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveMysteriousBrokers", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("survey".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveSurvey", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("prisoners_of_war".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolvePrisonersOfWar", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("mobilization".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveMobilization", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("alliance_rider".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "allianceRiderRandomAlly", "Random Ally"));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("project_rider".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveProjectRider", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("innovation".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "innovation", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("liberation".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveLiberation", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "planet"), codedButtons);
            }

            if ("reconstruction".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveReconstruction", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "planet in the active system"), codedButtons);
            }

            if ("ubiquity".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "ubiquity", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("syndicate".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveSyndicate", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("lost_treatise".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveLostTreatise", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("opportunists".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveOpportunists", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("arbitration".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveArbitration", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("jamming".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveSignalJammingStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.declare(Target.SYSTEM_AND_PLAYER), codedButtons);
            }

            if ("spy".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveSpyStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLAYER), codedButtons);
            }

            if ("stability".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolvePSStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("plague".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolvePlagueStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLANET), codedButtons);
            }

            if ("experimental".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveEBSStep1_" + game.getActiveSystem(),
                        prompts.resolveLabel()));
                boolean glsReady = player.hasTechReady("gls");
                if (glsReady) {
                    codedButtons.add(Buttons.gray(
                            "exhaustTech_gls",
                            prompts.text(Msg.of("ac.resolve.gls.button")),
                            TechEmojis.CyberneticTech));
                }
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.experimental(glsReady), codedButtons);
            }

            if ("blitz".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveBlitz_" + game.getActiveSystem(),
                        prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("shrapnel_turrets".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveShrapnelTurrets_" + game.getActiveSystem(),
                        buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "ships"), codedButtons);
            }

            if ("micrometeoroid_storm".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveMicrometeoroidStormStep1", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "system"), codedButtons);
            }

            if ("upgrade".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveUpgrade_" + game.getActiveSystem(),
                        prompts.resolveLabel()));
                if (game.getActiveSystem().isEmpty()) {
                    MessageHelper.sendMessageToChannel(channel2, prompts.text(Msg.of("ac.target.noActiveSystem")));
                } else {
                    MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
                }
            }

            if ("infiltrate".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveInfiltrateStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.infiltrate(), codedButtons);
            }

            if ("emergency_repairs".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveEmergencyRepairs_" + game.getActiveSystem(),
                        prompts.resolveLabel()));
                if (game.getActiveSystem().isEmpty()) {
                    MessageHelper.sendMessageToChannel(channel2, prompts.text(Msg.of("ac.target.noActiveSystem")));
                } else {
                    MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
                }
            }

            if ("cripple".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveCrippleDefensesStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLANET), codedButtons);
            }

            if ("impersonation".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveImpersonation", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("abs".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveABSStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLAYER), codedButtons);
            }

            if ("salvage".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveSalvageStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("insub".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveInsubStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLAYER), codedButtons);
            }
            if ("parley".equals(automationID) || "tf-pax".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveParleyStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.declareWithPlayer(Target.PLANET_IF_MULTIPLE), codedButtons);
            }

            if ("f_deployment".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveFrontline", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLANET), codedButtons);
            }

            if ("unexpected".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveUnexpected", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.SYSTEM), codedButtons);
            }

            if ("unexpected_strategy".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveUnexpectedStrategy", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "system"), codedButtons);
            }

            if ("data_archive".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveDataArchive", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "planets"), codedButtons);
            }

            if ("oracle".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveOracle", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("intrigue".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveIntrigue", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("ancient_trade_routes".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveAncientTradeRoutes", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "players"), codedButtons);
            }

            if ("armistice".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveArmistice", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "player"), codedButtons);
            }

            if ("decisive_victory".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveDecisiveVictory", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("flank_speed".equals(automationID)) {
                game.setStoredValue("flankspeedBoost", "1");
            }

            if ("refabrication".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveSisterShip", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "destroyed ship"), codedButtons);
            }

            if ("boarding_party".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveBoardingParty", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "destroyed ship"), codedButtons);
            }

            if ("contingency".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveContingency", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("reinforcements".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveReinforcements", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("overtime".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveOvertime", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("chain_reaction".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveChainReaction", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("hostile_world".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveHostileWorld", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("flawless_strategy".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveFlawlessStrategy", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("arms_deal".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveArmsDeal", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "player"), codedButtons);
            }

            if ("betrayal".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveBetrayal", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "player"), codedButtons);
            }

            if ("espionage".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveEspionage", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "player"), codedButtons);
            }

            if ("rehashed_debates".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveRehashedDebates", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("defectors".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveDefectors", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "player"), codedButtons);
            }

            if ("defense_installation".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveDefenseInstallation", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "planet"), codedButtons);
            }

            if ("cache".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveCache", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "planet"), codedButtons);
            }

            if ("misallocated_funding".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveMisallocatedFunding", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("strategic_focus".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveStrategicFocus", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("derelict_station".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveDerelictStation", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("overthrow".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveOverthrow", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("sacrifice".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveSacrifice", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("brokered_alliance".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveBrokeredAlliance", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("fractured_reality".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveFracturedReality", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("scorched_earth".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveScorchedEarth", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "planet"), codedButtons);
            }

            if ("propaganda_te".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolvePropagandaTe", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("truce".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveTruce", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("settlers".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveSettlers", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("settlements".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveSettlements", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("privateers".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolvePrivateers", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("abduction".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveAbduction", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("pivot".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolvePivot", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("mass_transference".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveMassTransference", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("joint_research".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveJointResearch", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("ixthian_gift".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveIxthianGift", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("amendment".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "amendmentPickObjective", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("liquidation".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveLiquidation", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("public_outrage".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolvePublicOutrage", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("public_support".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolvePublicSupport", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("reengineer".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveReengineer", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("field_test".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveFieldTest", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("retrofit".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveRetrofit", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("stasis_haul".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveStasisHaul", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("freedom_fighters".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveFreedomFighters", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("freedom_fighters_ds".equals(automationID)) {
                Button resolveButton = FreedomFightersDsActionCardHandler.getResolveButton(game, player);
                if (resolveButton != null) {
                    codedButtons.add(resolveButton);
                    codedButtons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
                }
            }

            if ("black_market_intel".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveBlackMarketIntel", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("hidden_initiatives".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveHiddenInitiatives", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("refugees".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveRefugees", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("concord".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveConcord", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("black_market_raid".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveBlackMarketRaid", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("simulacrum".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveSimulacrum", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("harness".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveHarness", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("war_effort".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveWarEffort", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.SYSTEM), codedButtons);
            }

            if ("free_trade_network".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveFreeTrade", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("preparation".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolvePreparation", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("summit".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveSummit", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("classified_weapons".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveClassifiedWeapons", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "unit"), codedButtons);
            }

            if ("scuttle".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "startToScuttleAUnit_0", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.SHIPS), codedButtons);
            }

            if ("lucky".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "startToLuckyShotAUnit_0", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.SHIP), codedButtons);
            }

            if ("refit".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveRefitTroops", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.INFANTRY), codedButtons);
            }

            if ("seize".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveSeizeArtifactStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLAYER), codedButtons);
            }

            if ("diplo_pressure".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveDiplomaticPressureStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.text(Msg.of("ac.target.diplomaticPressure")), codedButtons);
            }

            if ("renegotiation".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveDiplomaticPressureStep1", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "player"), codedButtons);
            }

            if ("decoy".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveDecoyOperationStep1_" + game.getActiveSystem(),
                        prompts.resolveLabel()));
                if (game.getActiveSystem().isEmpty()) {
                    MessageHelper.sendMessageToChannel(channel2, prompts.text(Msg.of("ac.target.noActiveSystem")));
                } else {
                    MessageHelper.sendMessageToChannelWithButtons(
                            channel2, prompts.declare(Target.GROUND_FORCES), codedButtons);
                }
            }

            if ("meltdown".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveReactorMeltdownStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.declare(Target.SPACE_DOCK), codedButtons);
            }

            if ("unstable".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveUnstableStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLANET), codedButtons);
            }

            if ("ghost_ship".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveGhostShipStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.SYSTEM), codedButtons);
            }

            if ("covert_operation".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveCovertOperation", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("corruption".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveCorruption", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("seized_research".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveSeizedResearch", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "planet"), codedButtons);
            }

            if ("stranded_ship".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "strandedShipStep1", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "system"), codedButtons);
            }

            if ("tactical".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveTacticalBombardmentStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.SYSTEM), codedButtons);
            }

            if ("probe".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveProbeStep1", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.SYSTEM), codedButtons);
            }

            if ("rally".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveRally", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("industrial_initiative".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "industrialInitiative", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("repeal".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "getRepealLawButtons", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.LAW), codedButtons);
            }

            if ("divert_funding".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "getDivertFundingButtons", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.declare(Target.RETURNED_TECHNOLOGY), codedButtons);
            }

            if ("emergency_meeting".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveEmergencyMeeting", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("f_researched".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "focusedResearch", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.researching(), codedButtons);
            }

            if ("fsb".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "forwardSupplyBase", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.declare(Target.PLAYER), codedButtons);
            }

            if ("tf-rise".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "riseOfAMessiah",
                        prompts.text(Msg.of("ac.resolve.infantryEveryPlanet.button"))));
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "fighterConscription",
                        prompts.text(Msg.of("ac.resolve.fighterEveryShip.button"))));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-manipulate".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveManipulateTF",
                        prompts.text(Msg.of("ac.resolve.manipulate.button"))));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-mutate1".equals(automationID) || "tf-mutate2".equals(automationID)) {
                codedButtons.add(Buttons.red(
                        "discardSpliceCard_ability", prompts.text(Msg.of("ac.resolve.discardAbility.button"))));
                codedButtons.add(Buttons.drawOneAbility(Lang.of(game)));
                codedButtons.add(Buttons.doneDeleteButtons(Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-evolve".equals(automationID)) {
                codedButtons.add(Buttons.drawOneUnitUpgrade(Lang.of(game)));
                codedButtons.add(Buttons.green(
                        "drawSingularNewSpliceCard_genome", prompts.text(Msg.of("ac.resolve.drawGenome.button"))));
                codedButtons.add(Buttons.drawOneAbility(Lang.of(game)));
                codedButtons.add(Buttons.doneDeleteButtons(Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-helix".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "startSplice_7_all",
                        prompts.text(Msg.of("ac.resolve.spliceAbility.button"))));
                codedButtons.add(Buttons.gray(
                        player.factionButtonChecker() + "startSplice_2_all",
                        prompts.text(Msg.of("ac.resolve.spliceGenome.button"))));
                codedButtons.add(Buttons.blue(
                        player.factionButtonChecker() + "startSplice_6_all",
                        prompts.text(Msg.of("ac.resolve.spliceUnitUpgrade.button"))));
                codedButtons.add(Buttons.doneDeleteButtons(Lang.of(game)));
                for (Player p : game.getRealPlayers()) {
                    ButtonHelperActionCards.checkForPlayingSpliceCards(game, p);
                }

                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("tf-reverse".equals(automationID)) {
                codedButtons.add(Buttons.green("resolveReverseTF", prompts.resolveByAnyoneLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("tf-engineer".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveEngineer", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("tf-locust".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveLocust", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-create".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveCreate", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-unravel".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveUnravel", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-manifest".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveManifest", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-scarab".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveScarab", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-irradiate".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveIrradiate", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-ignis".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveIgnis", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-atomize".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveAtomize", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-flux".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveUnexpected",
                        prompts.text(Msg.of("ac.resolve.liftToken.button"))));
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveSignalJammingStep1",
                        prompts.text(Msg.of("ac.resolve.placeToken.button"))));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-starflare".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveStarFlare", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-converge".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveConverge", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("tf-lash".equals(automationID)) {
                MessageHelper.sendMessageToChannel(channel2, prompts.lash());
            }

            if ("tf-magnificence".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveMagnificence", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("tf-genophage".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveGenophage", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-coerce".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveCoerce", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-transpose1".equals(automationID) || "tf-transpose2".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveTranspose", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-reflect".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "convertComms_1_stay",
                        prompts.text(Msg.of("ac.resolve.convertCommodity.button")),
                        MiscEmojis.Wash));
                codedButtons.add(Buttons.blue(
                        player.factionButtonChecker() + "gainComms_1_stay",
                        prompts.text(Msg.of("ac.resolve.gainCommodity.button")),
                        MiscEmojis.comm));
                codedButtons.add(Buttons.doneDeleteButtons(Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-thieve".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveThieve", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("tf-elevate".equals(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "drawParadigmAC",
                        prompts.text(Msg.of("ac.resolve.drawParadigm.button"))));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("messiah".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "riseOfAMessiah", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("fire_team".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveFireTeam", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("courageous".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "courageousStarter", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("disable".equals(automationID) || "disable2".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveDisable", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }
            if ("veto".equals(automationID)) {
                codedButtons.add(Buttons.blue(
                        player.factionButtonChecker() + "resolveVeto",
                        prompts.text(Msg.of("ac.resolve.revealAgenda.button"))));
                sendResolveMsgToMainChannel(prompts.introBody(), codedButtons, player, game);
            }

            if ("f_conscription".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "fighterConscription", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if ("bribery".equals(automationID)) {
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.withPlayerText(Msg.of("ac.target.declareBribery")), codedButtons);
            }

            if ("investments".equals(automationID)) {
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.withPlayerText(Msg.of("ac.target.declareInvestments")), codedButtons);
            }

            if ("psionic_hammer".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "psionicHammerStep1", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, introMsg + String.format(targetMsg, "player"), codedButtons);
            }

            if ("silence_space".equals(automationID)) {
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.declareWithPlayer(Target.SYSTEM), codedButtons);
            }

            if ("direct_hit".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveDirectHit", prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.declareWithPlayer(Target.SHIP_IF_MULTIPLE), codedButtons);
            }

            if ("courageous".equals(automationID)) {
                MessageHelper.sendMessageToChannel(channel2, prompts.declareWithPlayer(Target.SHIP_IF_MULTIPLE));
            }

            if ("ghost_squad".equals(automationID)) {
                MessageHelper.sendMessageToChannelWithButtons(
                        channel2, prompts.declareWithPlayer(Target.GROUND_FORCES), codedButtons);
            }

            if (game.isMonumentsMode()
                    && List.of("monuments_festival", "monuments_rebel_bombing", "monuments_renovation")
                            .contains(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveMonumentsActionCard_" + automationID, buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            // Lost Legacies AC's
            if ("unchart_space".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveUnchartedSpaceAC", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("ancient_maps".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveAncientMapsAC", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("dark_energy_spike".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveDarkEnergySpike", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("overlooked_findings".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveOverlookedFindings", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("mass_hypnosis".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveMassHypnosis", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("mirror_shielding".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveMirrorShielding", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("raised_morale".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveRaisedMorale", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("relitigate".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveRelitigate", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("extension_refit".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveExtensionRefit", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("tactical_retreat".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveTacticalRetreat", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if (List.of("initiative_outpost", "exploration_outpost", "assembly_outpost", "market_outpost")
                    .contains(automationID)) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "resolveTheodisiOutpost_" + automationID, buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("rigged_explosives".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveRiggedExplosives", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("dedicated_study".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveDedicatedStudy", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("borrowed_time".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveBorrowedTime", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("political_marriage".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolvePoliticalMarriage", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("combat_initiative".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveCombatInitiative", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("precision_targeting".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolvePrecisionTargeting", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("orbital_evacuation".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveOrbitalEvacuation", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("administrative_exemption".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveAdministrativeExemption", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("emergency_appropriations".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveEmergencyAppropriations", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("wildlife_preservation".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveWildlifePreservation", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("retrofitting".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveRetrofitting", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("senate_gridlock".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveSenateGridlock", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("archaeologist_coop".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveArchaeologistCoop", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("collaborative_research".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveCollaborativeResearch", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("shared_resources".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveSharedResources", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("forward_assembly".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveForwardAssembly", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("priority_requisition".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolvePriorityRequisition", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("ecological_survey".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveEcologicalSurvey", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("enlistment".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveEnlistment", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("deconstructed_militia".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolveDeconstructedMilitia", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }
            if ("prototype_deployment".equals(automationID)) {
                codedButtons.add(
                        Buttons.green(player.factionButtonChecker() + "resolvePrototypeDeployment", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            if ("realignment".equals(automationID)) {
                codedButtons.add(Buttons.green(player.factionButtonChecker() + "willRevolution", buttonLabel));
                MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
            }

            TeHelperActionCards.resolveTeActionCard(actionCard, player, prompts);
            TkHelperActionCards.resolveTkActionCard(actionCard, player, introMsg);
            ThirtyKActionCards.resolveActionCard(actionCard, player, introMsg);

            TemporaryCombatModifierModel combatModAC = CombatTempModHelper.getPossibleTempModifier(
                    Constants.AC, actionCard.getAlias(), player.getNumberOfTurns());
            if (combatModAC != null) {
                codedButtons.add(Buttons.green(
                        player.factionButtonChecker() + "applytempcombatmod__" + Constants.AC + "__"
                                + actionCard.getAlias(),
                        prompts.resolveLabel()));
                MessageHelper.sendMessageToChannelWithButtons(channel2, prompts.intro(), codedButtons);
            }

            if (actionCardWindow.contains("After an agenda is revealed")
                    || actionCardWindow.contains("After the first agenda of this agenda phase is revealed")) {
                AutoPingMetadataManager.delayPing(game.getName());

                String factionChecker = player.factionButtonChecker();
                if (actionCard.getText().toLowerCase().contains("predict aloud")) {
                    String riderName = actionCard.getSource() == ComponentSource.theodisi
                                    && "exploration_rider".equals(actionCard.getAutomationID())
                            ? "Exploration Rider (LL)"
                            : actionCardTitle;
                    List<Button> riderButtons = AgendaRiderHelper.getAgendaButtons(riderName, game, factionChecker);
                    MessageHelper.sendMessageToChannelWithFactionReact(
                            mainGameChannel,
                            text(
                                    withPlayer(Msg.of("ac.play.predictOutcome"), player, PlayerForm.REPRESENTATION)
                                            .with("fog", game.isFowMode() ? "yes" : "no"),
                                    Lang.of(game),
                                    game),
                            game,
                            player,
                            riderButtons);
                    for (Player p2 : game.getRealPlayers()) {
                        if (!game.getStoredValue("preVoting" + p2.getFaction()).isEmpty()) {
                            AgendaWhensAftersHelper.erasePreVoteDueToAfterPlay(p2, game);
                        }
                    }
                }
                if ("hack".equals(automationID)) {
                    game.setHasHackElectionBeenPlayed(true);
                    game.setStoredValue("hackElectionFaction", player.getFaction());
                    Button resetHack =
                            Buttons.red("hack_election", Msg.of("ac.play.hackElection.reset.button"), Lang.of(game));
                    List<Button> hackButtons = List.of(resetHack);
                    MessageHelper.sendMessageToChannelWithFactionReact(
                            mainGameChannel,
                            text(Msg.of("ac.play.hackElection.votesLast"), Lang.of(game), game),
                            game,
                            player,
                            hackButtons);
                }
                if ("insider".equals(automationID)) {
                    codedButtons.add(
                            Buttons.green(player.factionButtonChecker() + "resolveInsiderInformation", buttonLabel));
                    MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
                }
                if ("smuggler_routes".equals(automationID)) {
                    codedButtons.add(Buttons.green(
                            player.factionButtonChecker() + "moveShipToAdjacentSystemStep1", buttonLabel));
                    MessageHelper.sendMessageToChannelWithButtons(channel2, introMsg, codedButtons);
                }
                if ("assassin".equals(automationID)) {
                    codedButtons.add(Buttons.green(player.factionButtonChecker() + "resolveAssRepsStep1", buttonLabel));
                    MessageHelper.sendMessageToChannelWithButtons(
                            channel2, introMsg + String.format(targetMsg, "player"), codedButtons);
                    for (Player p2 : game.getRealPlayers()) {
                        if (!game.getStoredValue("preVoting" + p2.getFaction()).isEmpty()) {
                            AgendaWhensAftersHelper.erasePreVoteDueToAfterPlay(p2, game);
                        }
                    }
                }
            }
            if (actionCardWindow.contains("When an agenda is revealed") && !actionCardTitle.contains("Veto")) {
                AutoPingMetadataManager.delayPing(game.getName());
            }

            if (actionCard.isActionWindow() && game.getPlayer(activePlayerID) == player) {
                game.setJustPlayedComponentAC(true);
                List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
                TurnMessages.sendEndTurnPrompt(
                        channel2, player, TurnMessages.endTurnPromptAnotherAction(), systemButtons);
                if (player.getLeaderIDs().contains("kelerescommander")
                        && !player.hasLeaderUnlocked("kelerescommander")) {
                    String message2 = text(
                            withPlayer(Msg.of("ac.play.keleresCommanderOffer"), player, PlayerForm.UNFOGGED),
                            Lang.forCorrectChannel(player),
                            game);
                    List<Button> buttons2 = new ArrayList<>();
                    buttons2.add(Buttons.green(
                            "pay1tgforKeleres",
                            Msg.of("ac.play.keleresCommander.button"),
                            Lang.forCorrectChannel(player),
                            LeaderEmojis.KeleresCommander));
                    buttons2.add(Buttons.declineDeleteButtons(Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(channel2, message2, buttons2);
                }
                serveReverseEngineerButtons(game, player, List.of(acID));
                serveTwinningButtons(game, player, List.of(acID));
            } else {
                if (player.hasAbility("matters_of_state")) {
                    String message2 = player.getRepresentationUnfogged()
                            + " if the AC is not sabod, please gain or flip 1 balance token.";
                    List<Button> buttons2 = ButtonHelper.getBalanceButtons(player);
                    MessageHelper.sendMessageToChannelWithButtons(channel2, message2, buttons2);
                }
            }
            ArvaxiAgent.postAgentOfferButtons(game, player, acID);
        }

        // Fog of war ping
        if (game.isFowMode()) {
            String fowMessage = text(
                    withCard(withPlayer(Msg.of("ac.play.fogPing"), player, PlayerForm.REPRESENTATION), actionCardTitle)
                            .with("emoji", Arg.raw(String.valueOf(CardEmojis.getACEmoji(game)))),
                    Lang.of(game),
                    game);
            FoWHelper.pingAllPlayersWithFullStats(game, event, player, fowMessage);
            MessageHelper.sendPrivateMessageToPlayer(
                    player,
                    game,
                    withCard(Msg.of("ac.play.fogPlayedPrivate"), actionCardTitle)
                            .with("emoji", Arg.raw(String.valueOf(CardEmojis.getACEmoji(game)))));
        }
        if (player.hasUnexhaustedLeader("cymiaeagent") && player.getStrategicCC() > 0) {
            Button cymiaeButton = CymiaeAgent.button(player);
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged()
                            + ", you may use " + (player.hasUnexhaustedLeader("yssarilagent") ? "Clever Clever " : "")
                            + "Skhot Unit X-12, the Cymiae"
                            + (player.hasUnexhaustedLeader("yssarilagent") ? "/Yssaril" : "")
                            + " agent, to draw action card.",
                    cymiaeButton);
        }

        sendActionCardInfo(game, player);
        return null;
    }

    public static boolean isSabotageOrShatter(String acID) {
        return acID.contains("sabo") || acID.contains("shatter");
    }

    public static boolean canPlayActionCards(Player player) {
        if (player.isNpc() || player.isDummy()) return false;

        return !player.getPlayableActionCards().isEmpty();
    }

    public static boolean isAnyMoraleBoost(ActionCardModel actionCard) {
        return WILD_MORALE_BOOST_IDS.contains(actionCard.getAlias());
    }

    private static boolean isActionCardCancelable(ActionCardModel actionCard) {
        return actionCard.isCancelable();
    }

    public static boolean cannotBeSabotaged(ActionCardModel actionCard) {
        return isSabotageOrShatter(actionCard.getAlias()) || !isActionCardCancelable(actionCard);
    }

    public static void serveManipulateInvestmentButtons(Game game, Player player) {
        List<Button> scButtons = new ArrayList<>();
        for (int sc : game.getSCList()) {
            if (!MegagameGroupService.allowsCardInStrategyPhase(game, player, sc)) continue;
            Button button;
            TI4Emoji scEmoji = CardEmojis.getSCBackFromInteger(sc);

            String id = player.factionButtonChecker() + "increaseTGonSC_" + sc;
            if (scEmoji != CardEmojis.SCBackBlank) {
                button = Buttons.gray(id, Helper.getSCName(sc, game), scEmoji);
            } else {
                button = Buttons.gray(
                        id,
                        Msg.of("ac.play.numberedStrategyCard.button")
                                .with("number", Arg.raw(String.valueOf(sc)))
                                .with("name", Arg.raw(Helper.getSCName(sc, game))),
                        Lang.forCorrectChannel(player));
            }
            scButtons.add(button);
        }
        scButtons.add(Buttons.red(
                "deleteButtons", Msg.of("ac.manipulateInvestments.done.button"), Lang.forCorrectChannel(player)));

        MessageHelper.sendMessageToCorrectChannelWithButtons(
                player,
                withPlayer(Msg.of("ac.manipulateInvestments.prompt"), player, PlayerForm.REPRESENTATION),
                scButtons);
    }

    public static void serveReverseEngineerButtons(Game game, Player discardingPlayer, List<String> actionCards) {
        for (Player player : game.getRealPlayers()) {
            if (player == discardingPlayer) continue;

            String reverseEngineerID = "reverse_engineer";
            if (!player.getPlayableActionCards().contains(reverseEngineerID)) continue;

            String singleCardName = "";
            List<String> notInDiscard = new ArrayList<>();
            List<Button> reverseButtons = new ArrayList<>();

            Integer reverseEngineerValue = player.getActionCards().get(reverseEngineerID);
            if (reverseEngineerValue == null) {
                reverseEngineerValue = game.getDiscardActionCards().get(reverseEngineerID);
            }
            String reversePrefix = Constants.AC_PLAY_FROM_HAND + reverseEngineerValue + "_reverse_";

            Map<String, String> cardIdsByName = new HashMap<>();
            for (String acID : actionCards) {
                ActionCardModel model = Mapper.getActionCard(acID);
                if (!model.hasWindowStartingWithAction()) {
                    continue;
                }
                ACStatus discardStatus = game.getDiscardACStatus().get(acID);
                if (discardStatus != null) {
                    notInDiscard.add(acID);
                    continue;
                }
                cardIdsByName.putIfAbsent(model.getName(), acID);
            }
            for (Map.Entry<String, String> card : cardIdsByName.entrySet()) {
                String name = card.getKey();
                String id = reversePrefix + card.getValue();
                reverseButtons.add(Buttons.green(
                        id,
                        withCard(Msg.of("ac.reverseEngineer.button"), name),
                        Lang.of(player),
                        CardEmojis.getACEmoji(game)));
                if (actionCards.size() == 1) singleCardName = name;
            }

            if (!reverseButtons.isEmpty()) {
                reverseButtons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                Msg msg = withCard(
                                withPlayer(Msg.of("ac.reverseEngineer.offer"), player, PlayerForm.UNFOGGED),
                                singleCardName)
                        .with("many", actionCards.size() > 1 ? "yes" : "no");
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(), msg, Lang.of(player), game, reverseButtons);
            }
            if (!notInDiscard.isEmpty()) {
                MessageHelper.sendMessageToPlayerCardsInfoThread(
                        player,
                        Msg.of("ac.reverseEngineer.notInDiscard")
                                .with("cards", Arg.raw(String.join(", ", notInDiscard))));
            }
        }
    }

    private static void serveTwinningButtons(Game game, Player discardingPlayer, List<String> actionCards) {
        for (Player player : game.getRealPlayers()) {
            if (player == discardingPlayer) continue;

            String twinningId = "tf-twinning";
            if (!player.getPlayableActionCards().contains(twinningId)) continue;

            List<Button> twinningButtons = new ArrayList<>();

            Integer twinningValue = player.getActionCards().get(twinningId);
            if (twinningValue == null) {
                twinningValue = game.getDiscardActionCards().get(twinningId);
            }
            String twinningPrefix = Constants.AC_PLAY_FROM_HAND + twinningValue + "_twinning_";

            String lastCardName = null;
            for (String acID : actionCards) {
                ActionCardModel model = Mapper.getActionCard(acID);
                if (!model.hasWindowStartingWithAction()) {
                    continue;
                }

                String id = twinningPrefix + acID;
                lastCardName = model.getName();
                twinningButtons.add(Buttons.green(
                        id,
                        withCard(Msg.of("ac.twinning.button"), model.localizedName(Lang.of(game))),
                        Lang.of(player),
                        CardEmojis.getACEmoji(game)));
            }

            if (!twinningButtons.isEmpty()) {
                Msg msg = withCard(
                                withPlayer(Msg.of("ac.twinning.offer"), player, PlayerForm.UNFOGGED),
                                String.valueOf(lastCardName))
                        .with("many", twinningButtons.size() > 1 ? "yes" : "no");
                twinningButtons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(), msg, Lang.of(player), game, twinningButtons);
            }
        }
    }

    /**
     * Post a resolve prompt to the public main game channel. {@code body} is the message with the
     * acting player's representation NOT included; under fog the representation is omitted entirely
     * (body capitalized), otherwise it is prepended. Building the body without the identity — rather
     * than stripping it out after the fact — means the fog branch cannot leak the actor's identity.
     */
    private static void sendResolveMsgToMainChannel(String body, List<Button> buttons, Player player, Game game) {
        String message = game.isFowMode()
                ? org.apache.commons.lang3.StringUtils.capitalize(body)
                : player.getRepresentation() + ", " + body;
        MessageHelper.sendMessageToChannelWithButtons(game.getMainGameChannel(), message, buttons);
    }

    public static String playAC(
            GenericInteractionCreateEvent event, Game game, Player player, String value, MessageChannel channel) {
        if (player.hasAbility("hydromorphic")) {
            return "You cannot use Action Card effects while you have Hydromorphic.";
        }
        String acID = null;
        int acIndex = -1;
        try {
            acIndex = Integer.parseInt(value);
            for (Map.Entry<String, Integer> ac : player.getActionCards().entrySet()) {
                if (ac.getValue().equals(acIndex)) {
                    acID = ac.getKey();
                }
            }
            if (acID == null) {
                acID = getGarboziaACIdentByNumber(game, player, acIndex);
            }
        } catch (Exception e) {
            boolean foundSimilarName = false;
            String cardName = "";
            if ((acID = getGarboziaACIdentByAlias(game, player, value)) != null) {
                acIndex = game.getDiscardActionCards().get(acID);
            } else {
                for (Map.Entry<String, Integer> ac : player.getActionCards().entrySet()) {
                    String actionCardName = Mapper.getActionCard(ac.getKey()).getName();
                    if (actionCardName != null) {
                        actionCardName = actionCardName.toLowerCase();
                        if (actionCardName.contains(value) || ac.getKey().equalsIgnoreCase(value)) {
                            if (foundSimilarName && !cardName.equals(actionCardName)) {
                                return text(Msg.of("ac.errors.ambiguousName"), Lang.forCorrectChannel(player), game);
                            }
                            acID = ac.getKey();
                            acIndex = ac.getValue();
                            foundSimilarName = true;
                            cardName = actionCardName;
                        }
                    }
                }
            }
        }
        if (acID == null) {
            return text(Msg.of("ac.errors.noSuchIdRetry"), Lang.forCorrectChannel(player), game);
        }
        return resolveActionCard(event, game, player, acID, acIndex, channel);
    }

    static void recordTrackedActionCardPlay(Game game, Player player, String actionCardName) {
        game.getGameStats().recordAcPlay(actionCardName, player);
    }

    private static String getGarboziaACIdentByAlias(Game game, Player player, String key) {
        if (player.hasPlanet("garbozia")) {
            for (Entry<String, ACStatus> entry : game.getDiscardACStatus().entrySet()) {
                if (entry.getValue() != ACStatus.garbozia) continue;
                if (entry.getKey().equals(key)) {
                    return entry.getKey();
                }
            }
        }
        return null;
    }

    private static String getGarboziaACIdentByNumber(Game game, Player player, int key) {
        if (player.hasPlanet("garbozia")) {
            for (Entry<String, ACStatus> entry : game.getDiscardACStatus().entrySet()) {
                if (entry.getValue() != ACStatus.garbozia) continue;
                if (game.getDiscardActionCards().get(entry.getKey()).equals(key)) return entry.getKey();
            }
        }
        return null;
    }

    public static void sendActionCard(
            GenericInteractionCreateEvent event, Game game, Player player, Player p2, String acID) {
        Integer handIndex = player.getActionCards().get(acID);
        ButtonHelper.checkACLimit(game, p2);
        if (acID == null || handIndex == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("ac.errors.notInHand"), Lang.forCorrectChannel(player), game);
            return;
        }

        player.removeActionCard(handIndex);
        p2.setActionCard(acID);
        KnownCardsService.recordCardPassed(
                player, p2, KnownCardType.ACTION_CARD, KnownCardsService.actionCardName(acID));
        ButtonHelper.checkACLimit(game, p2);
        sendActionCardInfo(game, player);
        sendActionCardInfo(game, p2);
    }

    public void sendRandomACPart2(GenericInteractionCreateEvent event, Game game, Player player, Player player2) {
        Map<String, Integer> actionCardsMap = player.getActionCards();
        List<String> actionCards = new ArrayList<>(actionCardsMap.keySet());
        if (actionCards.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("ac.errors.noCardsInHand"), Lang.forCorrectChannel(player), game);
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    player2,
                    withPlayer(Msg.of("ac.steal.giverHadNone"), player2, PlayerForm.REPRESENTATION)
                            .with("giver", Arg.player(player, PlayerForm.FACTION_EMOJI_OR_COLOR)));
            return;
        }
        Collections.shuffle(actionCards, RandomHelper.current());
        String acID = actionCards.getFirst();
        // FoW specific pinging
        if (game.isFowMode()) {
            FoWHelper.pingPlayersTransaction(
                    game,
                    player,
                    player2,
                    Msg.of("transaction.fow.object.actionCardWithEmoji")
                            .with("emoji", Arg.raw(String.valueOf(CardEmojis.getACEmoji(game)))));
        }
        player.removeActionCard(actionCardsMap.get(acID));
        player2.setActionCard(acID);
        KnownCardsService.recordCardPassed(
                player, player2, KnownCardType.ACTION_CARD, KnownCardsService.actionCardName(acID));
        sendActionCardInfo(game, player2);
        ButtonHelper.checkACLimit(game, player2);
        sendActionCardInfo(game, player);
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player,
                withCard(
                        withPlayer(Msg.of("ac.steal.lost"), player, PlayerForm.REPRESENTATION),
                        Mapper.getActionCard(acID).getName()));
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player2,
                withCard(
                        withPlayer(Msg.of("ac.steal.gained"), player2, PlayerForm.REPRESENTATION),
                        Mapper.getActionCard(acID).getName()));
    }

    public static void showAll(Player player, Player player2, Game game) {
        if (XinTechHandler.hasAstromanticCloakSteel(player) && player != player2) {
            MessageHelper.sendMessageToChannel(
                    player2.getCorrectChannel(),
                    player2.getRepresentation()
                            + ", you cannot look at " + player.getRepresentationNoPing() + "'s"
                            + " Action Cards because they have _Astromantic Cloak (Steel)!");
            return;
        }
        KnownCardsService.recordHandShown(player2, player, KnownCardType.ACTION_CARD);
        SupportedLanguage ownerLanguage = Lang.of(player);
        SupportedLanguage viewerLanguage = Lang.of(player2);
        StringBuilder sb = new StringBuilder();
        StringBuilder sa = new StringBuilder();
        sa.append(text(
                        Msg.of("ac.show.shownTo")
                                .with("fog", game.isFowMode() ? "yes" : "no")
                                .with("viewer", Arg.raw(player2.getUserName())),
                        ownerLanguage,
                        game))
                .append('\n');
        sb.append(text(
                        Msg.of("ac.show.shownToYou")
                                .with("game", Arg.raw(game.getName()))
                                .with("owner", Arg.raw(game.isFowMode() ? player.getColor() : player.getUserName())),
                        viewerLanguage,
                        game))
                .append('\n');
        List<String> actionCards = new ArrayList<>(player.getActionCards().keySet());
        Collections.shuffle(actionCards, RandomHelper.current());
        int index = 1;
        for (String id : actionCards) {
            ActionCardModel card = Mapper.getActionCard(id);
            sa.append(index)
                    .append("\\. ")
                    .append(card.getRepresentation(game, ownerLanguage))
                    .append('\n');
            sb.append(index)
                    .append("\\. ")
                    .append(card.getRepresentation(game, viewerLanguage))
                    .append('\n');
            index++;
        }
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, sa.toString());
        MessageHelper.sendMessageToPlayerCardsInfoThread(player2, sb.toString());
    }

    public static String actionCardListCondensedNoIds(List<String> discards, String title) {
        StringBuilder sb = new StringBuilder();
        if (title != null) sb.append("__").append(title).append("__:");
        Map<String, List<String>> cardsByName = discards.stream()
                .collect(Collectors.groupingBy(ac -> Mapper.getActionCard(ac).getName()));
        int index = 1;

        List<Map.Entry<String, List<String>>> displayOrder = new ArrayList<>(cardsByName.entrySet());
        displayOrder.sort(Map.Entry.comparingByKey());
        for (Map.Entry<String, List<String>> acEntryList : displayOrder) {
            sb.append('\n').append(index).append("\\. ");
            index++;
            sb.repeat(
                    Objects.requireNonNull(CardEmojis.ActionCard.toString()),
                    acEntryList.getValue().size());
            sb.append(" _").append(acEntryList.getKey()).append("_");
        }
        return sb.toString();
    }

    public static void pickACardFromDiscardStep1(Game game, Player player) {
        pickACardFromDiscardStep1(
                game,
                player,
                "pickFromDiscard_",
                text(
                        withPlayer(Msg.of("ac.discardPile.retrievePrompt"), player, PlayerForm.UNFOGGED),
                        Lang.of(player),
                        game));
    }

    private static void pickACardFromDiscardStep1(Game game, Player player, String buttonPrefix, String message) {
        pickACardFromDiscardStep1(game, player, buttonPrefix, message, player.getCardsInfoThread());
    }

    public static void pickACardFromDiscardStep1(
            Game game, Player player, String buttonPrefix, String message, MessageChannel channel) {
        List<Button> buttons = new ArrayList<>();
        boolean hideUnplayed = hidesUnplayedDiscards(game, player);
        for (String acStringID : game.getDiscardActionCards().keySet()) {
            if (!isDiscardActionCardPickable(game, hideUnplayed, acStringID)) {
                continue;
            }
            buttons.add(Buttons.green(
                    buttonPrefix + acStringID, Mapper.getActionCard(acStringID).localizedName(Lang.of(game))));
        }
        buttons.add(Buttons.deleteButtons(Lang.of(game)));
        Msg deleteThese = Msg.of("common.deleteTheseButtons.button");
        if (buttons.size() > 25) {
            buttons.add(25, Buttons.red("deleteButtons_", deleteThese, Lang.of(player)));
        }
        if (buttons.size() > 50) {
            buttons.add(50, Buttons.red("deleteButtons_2", deleteThese, Lang.of(player)));
        }
        if (buttons.size() > 75) {
            buttons.add(75, Buttons.red("deleteButtons_3", deleteThese, Lang.of(player)));
        }
        MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
    }

    public static void pickACardFromDiscardStep2(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteMessage(event);
        String acID = buttonID.replace("pickFromDiscard_", "");
        if (!isDiscardActionCardPickable(game, hidesUnplayedDiscards(game, player), acID)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Msg.of("ac.errors.noSuchIdRetry"), Lang.forCorrectChannel(player), game);
            return;
        }
        boolean picked = game.pickActionCard(
                player.getUserID(), game.getDiscardActionCards().get(acID));
        if (!picked) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Msg.of("ac.errors.noSuchIdRetry"), Lang.forCorrectChannel(player), game);
            return;
        }
        MessageHelper.sendMessageToCorrectChannel(
                player,
                withCard(
                        withPlayer(Msg.of("ac.discardPile.retrieved"), player, PlayerForm.UNFOGGED),
                        Mapper.getActionCard(acID).getName()));

        sendActionCardInfo(game, player, event);
        if (player.hasAbility("autonetic_memory")) {
            String message = player.getRepresentationUnfogged()
                    + ", please discard 1 action card due to your **Cybernetic Madness** ability.";
            if (game.isTwilightsFallMode()) {
                message +=
                        " If you picked this ability before it was edited to have the discard text, my advice is to ignore these buttons and just play it as you picked it.";
            }

            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(), message, getDiscardActionCardButtons(player, false));
        }
        ButtonHelper.checkACLimit(game, player);
    }

    public static void getActionCardFromDiscard(
            GenericInteractionCreateEvent event, Game game, Player player, int acIndex) {
        String acId = getDiscardedAcID(game, acIndex);

        if (acId == null || !isDiscardVisible(game, player, acId)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("ac.errors.noSuchIdRetry"), Lang.forCorrectChannel(player), game);
            return;
        }
        boolean picked = game.pickActionCard(player.getUserID(), acIndex);
        if (!picked) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("ac.errors.noSuchIdRetry"), Lang.forCorrectChannel(player), game);
            return;
        }
        Msg pickedMessage = Msg.of("ac.discardPile.picked")
                .with("game", Arg.raw(game.getName()))
                .with("user", Arg.raw(player.getUserName()))
                .with("representation", Arg.raw(Mapper.getActionCard(acId).getRepresentation(game)));
        String pickedText = text(pickedMessage, Lang.forCorrectChannel(player), game) + "\n";
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), pickedText);

        sendActionCardInfo(game, player);
    }

    public static String getDiscardedAcID(Game game, int acIndex) {
        return game.getDiscardActionCards().entrySet().stream()
                .filter(e -> e.getValue().equals(acIndex))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
    }

    private static boolean isDiscardActionCardPickable(Game game, boolean hideUnplayed, String acId) {
        ACStatus status = game.getDiscardACStatus().get(acId);
        return status == null && isDiscardVisible(game, hideUnplayed, acId);
    }

    @ButtonHandler("riseOfAMessiah")
    public static void riseOfAMessiah(ButtonInteractionEvent event, Player player, Game game) {
        doRise(player, event, game);
        ButtonHelper.deleteMessage(event);
    }

    public static void doRise(Player player, GenericInteractionCreateEvent event, Game game) {
        List<String> planets = player.getPlanetsAllianceMode();
        StringBuilder planetList = new StringBuilder();
        int count = 0;
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder unitHolder : tile.getPlanetUnitHolders()) {
                if (planets.contains(unitHolder.getName())) {
                    Set<String> tokenList = unitHolder.getTokenList();
                    boolean ignorePlanet = false;
                    for (String token : tokenList) {
                        if (token.contains("dmz")
                                || token.contains(Constants.WORLD_DESTROYED)
                                || token.contains("arcane_shield")) {
                            ignorePlanet = true;
                            break;
                        }
                    }
                    if (ignorePlanet) {
                        continue;
                    }
                    AddUnitService.addUnits(event, tile, game, player.getColor(), "inf " + unitHolder.getName());
                    PlanetModel planetModel = Mapper.getPlanet(unitHolder.getName());
                    if (planetModel != null) {
                        planetList
                                .append("\n> ")
                                .append(Helper.getPlanetRepresentationPlusEmoji(unitHolder.getName(), Lang.of(game)));
                        count++;
                    }
                }
            }
        }
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        String message;
        if (count == 0) {
            message = text(
                    withPlayer(Msg.of("ac.riseOfAMessiah.noPlanets"), player, PlayerForm.REPRESENTATION_NO_PING),
                    lang,
                    game);
        } else {
            if (count > 5) {
                planetList
                        .append("\n> ")
                        .append(text(
                                Msg.of("ac.riseOfAMessiah.total").with("count", Arg.raw(String.valueOf(count))),
                                lang,
                                game));
            }
            message = text(
                    withPlayer(Msg.of("ac.riseOfAMessiah.added"), player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("infantry", Arg.raw(String.valueOf(UnitEmojis.infantry)))
                            .with("planets", Arg.raw(planetList.toString())),
                    lang,
                    game);
        }
        CommanderUnlockCheckService.checkPlayer(player, "obsidian", "arborec");
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
    }

    @ButtonHandler("fighterConscription")
    public static void fighterConscription(ButtonInteractionEvent event, Player player, Game game) {
        doFfCon(event, player, game);
        ButtonHelper.deleteMessage(event);
    }

    public static void doFfCon(GenericInteractionCreateEvent event, Player player, Game game) {
        String colorID = Mapper.getColorID(player.getColor());

        List<Tile> tilesAffected = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            boolean hasSD = false;
            boolean hasCap = false;
            boolean blockaded = false;
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                // player has a space dock in the system
                int numSd = unitHolder.getUnitCount(Units.UnitType.Spacedock, colorID);
                numSd += unitHolder.getUnitCount(Units.UnitType.PlenaryOrbital, colorID);
                if (numSd > 0) {
                    hasSD = true;
                }

                // Check if space area contains capacity units or another player's units
                if ("space".equals(unitHolder.getName())) {
                    Map<Units.UnitKey, Integer> units = unitHolder.getUnits();
                    for (Map.Entry<Units.UnitKey, Integer> unit : units.entrySet()) {
                        Units.UnitKey unitKey = unit.getKey();

                        Integer quantity = unit.getValue();

                        if (player.unitBelongsToPlayer(unitKey) && quantity != null && quantity > 0) {
                            UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                            if (unitModel == null) continue;
                            if (unitModel.getCapacityValue() > 0) {
                                hasCap = true;
                            }
                        } else if (quantity != null && quantity > 0) {
                            blockaded = true;
                            break;
                        }
                    }
                }

                if (blockaded || hasCap) {
                    break;
                }
            }
            if (game.isTwilightsFallMode()) {
                if (FoWHelper.playerHasActualShipsInSystem(player, tile) || (!blockaded && hasSD)) {
                    AddUnitService.addUnits(event, tile, game, player.getColor(), "ff");
                    tilesAffected.add(tile);
                }
            } else {
                if (!blockaded && (hasCap || hasSD)) {
                    AddUnitService.addUnits(event, tile, game, player.getColor(), "ff");
                    tilesAffected.add(tile);
                }
            }
        }

        String msg = text(
                Msg.of("ac.fighterConscription.added")
                        .with("count", Arg.count(tilesAffected.size()))
                        .with("any", tilesAffected.isEmpty() ? "no" : "yes"),
                Lang.forCorrectChannel(player),
                game);
        if (!tilesAffected.isEmpty()) {
            ButtonHelper.checkFleetInEveryTile(player, game);
        }
        boolean first = true;
        StringBuilder msgBuilder = new StringBuilder(msg);
        for (Tile tile : tilesAffected) {
            if (first) {
                msgBuilder.append("\n> **").append(tile.getPosition()).append("**");
                first = false;
            } else {
                msgBuilder.append(", **").append(tile.getPosition()).append("**");
            }
        }
        msg = msgBuilder.toString();
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
    }

    private static Msg handCardButton(int value, String cardName) {
        return withCard(Msg.of("ac.hand.card.button"), cardName).with("value", Arg.raw(String.valueOf(value)));
    }

    private static Msg withPlayer(Msg msg, Player player, PlayerForm form) {
        return msg.with("player", Arg.player(player, form));
    }

    private static Msg withCard(Msg msg, String cardName) {
        return msg.with("card", Arg.raw(cardName));
    }

    private static String text(Msg msg, SupportedLanguage lang, Game game) {
        return msg.build(lang);
    }

    static boolean playerHasWarMachine(Player player) {
        return player.getPlayableActionCards().stream().anyMatch(WAR_MACHINE_IDS::contains);
    }

    private CombatReplayTrackedEvent getCombatReplayTrackedEvent(ActionCardModel actionCard) {
        if (actionCard == null || actionCard.getAlias() == null) return CombatReplayTrackedEvent.NONE;
        String alias = actionCard.getAlias();
        String automationId = actionCard.getAutomationID();
        if (MORALE_BOOST_IDS.contains(alias)) return CombatReplayTrackedEvent.MORALE_BOOST;
        if (SHIELDS_HOLDING_IDS.contains(alias)) return CombatReplayTrackedEvent.SHIELDS_HOLDING;
        if ("direct_hit".equalsIgnoreCase(automationId)) return CombatReplayTrackedEvent.DIRECT_HIT;
        if ("f_prototype".equalsIgnoreCase(automationId)) return CombatReplayTrackedEvent.FIGHTER_PROTOTYPE;
        if (alias.startsWith("rout")) {
            return CombatReplayTrackedEvent.ROUT;
        }
        return CombatReplayTrackedEvent.NONE;
    }
}
