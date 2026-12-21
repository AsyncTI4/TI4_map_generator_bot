package ti4.helpers;

import java.awt.image.BufferedImage;
import java.time.Month;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.CustomEmoji;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.modals.ModalMapping;
import net.dv8tion.jda.api.modals.Modal;
import net.dv8tion.jda.api.utils.FileUpload;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronSalvageRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixTomeHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper.ACStatus;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thirtyk.ThirtyKActionCardHooks;
import ti4.helpers.thirtyk.ThirtyKRelicHooks;
import ti4.helpers.thirtyk.ThirtyKTransactions;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.card.TransactionGenerator;
import ti4.image.io.ImageUploads;
import ti4.logging.BotLogger;
import ti4.message.MentionGuard;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.TechnologyModel;
import ti4.service.actioncard.LieInWaitService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.SourceEmojis;
import ti4.service.fow.AnonymousCommsService;
import ti4.service.fow.FowCommunicationThreadService;
import ti4.service.info.CardsInfoService;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;
import ti4.service.info.LeaderInfoService;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.info.TechInfoService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.megagame.MegagameTradeOverviewService;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.relic.SendRelicService;
import ti4.service.transaction.BrokerRoutes;
import ti4.service.transaction.BrokeredTransactionService;
import ti4.service.transaction.HubrisAllianceRule;
import ti4.service.transaction.SendPromissoryService;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;

@UtilityClass
public class TransactionHelper {

    private static final List<String> shadyOrganizations = List.of(
            "the Trade Adjustment Bureau",
            "the Revenue Rebalancing Division",
            "the Asset Discovery Group",
            "the Interstellar Tariff Commission",
            "the Bureau of \"Fair\" Exchange",
            "the Celestial Tax Authority",
            "Hostile Acquisitions United",
            "Liquidation Services",
            "Yoink Industries",
            "Mentax LLC",
            "Loot & Scoot LLC",
            "Third-Party Logistics (Uninvited)",
            "an Unscheduled Audit Team",
            "Cargo Inspection Services",
            "the Department of Spontaneous Fees",
            "Transaction Integrity Consultants",
            "Surprise Donation Coordinators",
            "Finders Keepers Ltd.",
            "a Totally Legitimate Business",
            "the Bureau of Unsolicited Redistribution",
            "the Internal Robbery Service",
            "Audits Without Borders",
            "Robinhood and Crew",
            "Alternative Investment Strategies LLC",
            "the Peg Leg Medical Care Society",
            "Eye Patch Distribution Services",
            "P.I.L.L.A.G.E (Proximity Induced Liquidity Loss & Asset Garnishment Entity)",
            "Deviants Within Borders",
            "the Suffi An Fan Club",
            "the Fifth Moon Fund",
            "Dane's Torment Engine LLC");

    private static final int BLIND_AMOUNT_BUTTONS = 10;
    private static final int BLIND_CARD_BUTTONS = 7;
    private static final int BLIND_FRAGMENT_BUTTONS = 3;
    private static final int BLIND_SECRET_BUTTONS = 3;
    private static final String BLACK_MARKET_MARKER = "_BMD_";

    record Shortfall(Player sender, Msg description) {}

    private static String text(Msg msg, SupportedLanguage lang, Game game) {
        return msg.build(lang);
    }

    private static Msg withPlayer(Msg msg, Player player, PlayerForm form) {
        return msg.with("player", Arg.player(player, form));
    }

    private static Msg withRaw(Msg msg, String name, String value) {
        return msg.with(name, Arg.raw(value));
    }

    public static boolean useNewTransactionModel(Game game) {
        return game.isFowMode() ? game.getFowOption(FOWOption.NEW_TRANSACTIONS) : game.isNewTransactionMethod();
    }

    public static void activateEntanglement(Game game, Player player) {
        game.setStoredValue(entanglementKey(player), "active");
    }

    public static boolean isEntanglementActive(Game game, Player p1, Player p2) {
        return "active".equals(game.getStoredValue(entanglementKey(p1)))
                || "active".equals(game.getStoredValue(entanglementKey(p2)));
    }

    private static void clearEntanglement(Game game, Player p1, Player p2) {
        game.removeStoredValue(entanglementKey(p1));
        game.removeStoredValue(entanglementKey(p2));
    }

    private static String entanglementKey(Player player) {
        return "entanglement_" + player.getFaction();
    }

    private static List<Leader> getEntanglementLeaders(Player player) {
        return player.getLeaders().stream()
                .filter(leader ->
                        Constants.AGENT.equals(leader.getType()) || Constants.COMMANDER.equals(leader.getType()))
                .toList();
    }

    private static List<Leader> getEntanglementLeaders(Player player, String type) {
        return getEntanglementLeaders(player).stream()
                .filter(leader -> type.equals(leader.getType()))
                .toList();
    }

    private static List<String> getEntanglementTechs(Player player) {
        return player.getTechs().stream()
                .filter(tech -> Mapper.getTech(tech) != null)
                .filter(tech -> Mapper.getTech(tech).isFactionTech())
                .filter(tech -> !Mapper.getTech(tech).isUnitUpgrade())
                .toList();
    }

    private static boolean canSeeSheet(Game game, Player target, Player viewer) {
        return !game.isFowMode() || FoWHelper.canSeeStatsOfPlayer(game, target, viewer);
    }

    private static int fragmentPickerLimit(Player p1, String trait, boolean canSeeSheet) {
        return canSeeSheet ? ButtonHelperExplore.getNormalFragmentCount(p1, trait) : BLIND_FRAGMENT_BUTTONS;
    }

    static int secretRequestPickerLimit(Player holder, boolean canSeeSheet) {
        return canSeeSheet ? holder.getSecretsUnscored().size() : BLIND_SECRET_BUTTONS;
    }

    private static boolean isHiddenFrom(Game game, Player player, Player viewer) {
        return viewer != null && game.isFowMode() && !FoWHelper.canSeeStatsOfPlayer(game, player, viewer);
    }

    private static String identityFor(Game game, Player player, Player viewer, SupportedLanguage lang) {
        if (isHiddenFrom(game, player, viewer)) {
            return text(Msg.of("transaction.offer.someone"), lang, game);
        }
        return player.getRepresentation(false, false, true);
    }

    private static boolean canTradeActionCards(Player p1, Player p2, boolean blackMarket) {
        return blackMarket || hasActionCardTrading(p1) || hasActionCardTrading(p2);
    }

    private static boolean hasActionCardTrading(Player player) {
        return player.hasAbility("arbiters") || player.hasTech("tf-guildships");
    }

    private static boolean canTradeSecrets(Player p1, Player p2, boolean blackMarket) {
        return blackMarket
                || p1.hasUnlockedBreakthrough("zooidbt")
                || p2.hasUnlockedBreakthrough("zooidbt")
                || p1.hasUnlockedBreakthrough("xinbt")
                || p2.hasUnlockedBreakthrough("xinbt");
    }

    static List<Shortfall> findUncoverableItems(Player offerer, Player accepter, boolean blackMarket) {
        List<String> items = offerer.getTransactionItemsWithPlayer(accepter);
        List<Shortfall> shortfalls = new ArrayList<>();
        for (Player sender : List.of(offerer, accepter)) {
            Player receiver = sender == offerer ? accepter : offerer;
            List<String> sent = items.stream()
                    .filter(item -> item.startsWith(
                            "sending" + sender.getFaction() + "_receiving" + receiver.getFaction() + "_"))
                    .toList();
            shortfalls.addAll(findSenderShortfalls(sender, receiver, sent, blackMarket));
        }
        return shortfalls;
    }

    private static List<Shortfall> findSenderShortfalls(
            Player sender, Player receiver, List<String> items, boolean blackMarket) {
        List<Shortfall> shortfalls = new ArrayList<>();
        int tgDemand = 0;
        int commDemand = 0;
        Map<String, Integer> fragmentDemand = new LinkedHashMap<>();
        int genericAcDemand = 0;
        int genericSoDemand = 0;
        int genericPnDemand = 0;
        boolean tradesActionCards = false;
        boolean tradesSecrets = false;
        for (String item : items) {
            String[] parts = item.split("_", 4);
            if (parts.length < 4) continue;
            String thing = parts[2];
            String detail = parts[3];
            switch (thing) {
                case "TGs" -> tgDemand += Integer.parseInt(detail);
                case "Comms" -> commDemand += Integer.parseInt(detail);
                case "Frags" -> {
                    if (detail.startsWith("supermassive")) {
                        if (!sender.getFragments().contains(detail)) {
                            shortfalls.add(new Shortfall(sender, Msg.of("transaction.shortfall.supermassiveFragment")));
                        }
                    } else {
                        fragmentDemand.merge(
                                fragmentTrait(detail.substring(0, 3)),
                                Integer.parseInt(detail.substring(3)),
                                Integer::sum);
                    }
                }
                case "ACs" -> {
                    tradesActionCards = true;
                    if (detail.startsWith("generic")) {
                        genericAcDemand += Integer.parseInt(detail.substring("generic".length()));
                    } else if (!sender.getActionCards().containsValue(Integer.parseInt(detail))) {
                        shortfalls.add(new Shortfall(sender, Msg.of("transaction.shortfall.actionCard")));
                    }
                }
                case "Hydromorphic" -> {
                    if (!detail.startsWith("generic")
                            && !sender.getHydromorphicCards().containsValue(Integer.parseInt(detail))) {
                        shortfalls.add(new Shortfall(sender, Msg.of("transaction.shortfall.hydromorphicCard")));
                    }
                }
                case "SOs" -> {
                    tradesSecrets = true;
                    if (detail.startsWith("generic")) {
                        genericSoDemand += Integer.parseInt(detail.substring("generic".length()));
                    } else if (!sender.getSecretsUnscored().containsKey(detail)) {
                        shortfalls.add(new Shortfall(sender, Msg.of("transaction.shortfall.secretObjective")));
                    }
                }
                case "PNs" -> {
                    if (detail.startsWith("generic")) {
                        genericPnDemand += Integer.parseInt(detail.substring("generic".length()));
                    } else if (!holdsPromissoryNote(sender, detail)) {
                        shortfalls.add(new Shortfall(sender, Msg.of("transaction.shortfall.promissoryNote")));
                    } else if (HubrisAllianceRule.refuses(receiver, promissoryNoteId(sender, detail))) {
                        shortfalls.add(new Shortfall(receiver, Msg.of("transaction.shortfall.hubrisAlliance")));
                    }
                }
                case "EntanglementAgent", "EntanglementCommander" -> {
                    if (!getEntanglementLeaders(sender).stream()
                            .anyMatch(leader -> leader.getId().equals(detail))) {
                        shortfalls.add(new Shortfall(sender, Msg.of("transaction.shortfall.leader")));
                    }
                }
                case "EntanglementTechnology" -> {
                    if (!getEntanglementTechs(sender).contains(detail)) {
                        shortfalls.add(new Shortfall(sender, Msg.of("transaction.shortfall.factionTechnology")));
                    }
                }
                default -> {}
            }
        }
        int tg = sender.getTg();
        int comms = sender.getCommodities();
        if (tgDemand + Math.max(0, commDemand - comms) > tg) {
            shortfalls.add(new Shortfall(
                    sender,
                    Msg.of("transaction.shortfall.tradeGoods")
                            .with("tgDemand", String.valueOf(tgDemand))
                            .with("commDemand", String.valueOf(commDemand))
                            .with("tg", String.valueOf(tg))
                            .with("comms", String.valueOf(comms))));
        }
        for (Map.Entry<String, Integer> demand : fragmentDemand.entrySet()) {
            addCountShortfall(
                    shortfalls,
                    sender,
                    demand.getValue(),
                    ButtonHelperExplore.getNormalFragmentCount(sender, demand.getKey()),
                    withRaw(Msg.of("transaction.shortfall.fragments"), "trait", demand.getKey()));
        }
        addCountShortfall(
                shortfalls, sender, genericAcDemand, sender.getAcCount(), Msg.of("transaction.shortfall.actionCards"));
        addCountShortfall(
                shortfalls,
                sender,
                genericSoDemand,
                sender.getSecretsUnscored().size(),
                Msg.of("transaction.shortfall.secretObjectives"));
        addCountShortfall(
                shortfalls,
                sender,
                genericPnDemand,
                sender.getPnCount(),
                Msg.of("transaction.shortfall.promissoryNotes"));
        if (tradesActionCards && !canTradeActionCards(sender, receiver, blackMarket)) {
            shortfalls.add(new Shortfall(sender, Msg.of("transaction.shortfall.cannotTradeActionCards")));
        }
        if (tradesSecrets && !canTradeSecrets(sender, receiver, blackMarket)) {
            shortfalls.add(new Shortfall(sender, Msg.of("transaction.shortfall.cannotTradeSecrets")));
        }
        return shortfalls;
    }

    private static void addCountShortfall(
            List<Shortfall> shortfalls, Player sender, int demand, int held, Msg description) {
        if (demand > held) {
            shortfalls.add(new Shortfall(
                    sender, description.with("demand", String.valueOf(demand)).with("held", String.valueOf(held))));
        }
    }

    private static String promissoryNoteId(Player sender, String detail) {
        try {
            int number = Integer.parseInt(detail);
            return sender.getPromissoryNotes().entrySet().stream()
                    .filter(note -> note.getValue() == number)
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse("");
        } catch (NumberFormatException e) {
            return detail.replace("fin9", "_");
        }
    }

    private static boolean holdsPromissoryNote(Player sender, String detail) {
        try {
            return sender.getPromissoryNotes().containsValue(Integer.parseInt(detail));
        } catch (NumberFormatException e) {
            return sender.getPromissoryNotes().containsKey(detail.replace("fin9", "_"));
        }
    }

    private static String fragmentTrait(String fragmentType) {
        return switch (fragmentType.toUpperCase()) {
            case "CRF" -> Constants.CULTURAL;
            case "HRF" -> Constants.HAZARDOUS;
            case "IRF" -> Constants.INDUSTRIAL;
            default -> Constants.FRONTIER;
        };
    }

    public static void acceptTransactionOffer(Player p1, Player p2, Game game, ButtonInteractionEvent event) {
        List<String> transactionItems = p1.getTransactionItemsWithPlayer(p2);
        GameEventService.commit(
                game,
                GameEventType.TRANSACTION,
                p1,
                Map.of("from", p1.getFaction(), "to", p2.getFaction(), "items", transactionItems));
        MegagameTradeOverviewService.recordTrade(game, p1, p2);
        ThirtyKRelicHooks.onTransactionAccepted(game, p1, p2);
        ThirtyKActionCardHooks.onTransactionAccepted(game, p1, p2);
        List<Player> players = new ArrayList<>();
        players.add(p1);
        players.add(p2);
        boolean debtOnly = true;
        MessageChannel channel = p1.getCorrectChannel();
        if ("pbd1000".equalsIgnoreCase(game.getName())) {
            channel = game.getTableTalkChannel();
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    withRaw(
                            withRaw(
                                    Msg.of("transaction.accept.transacted"),
                                    "first",
                                    p1.getRepresentation(false, false)),
                            "second",
                            p2.getRepresentation(false, false)),
                    Lang.of(game),
                    game);
        }

        if (game.isFowMode()) {
            announceFogRatification(game, p1, p2);
        } else {
            SupportedLanguage channelLang =
                    channel == game.getTableTalkChannel() ? Lang.of(game) : Lang.forCorrectChannel(p1);
            MessageHelper.sendMessageToChannel(channel, ratifiedSummary(p1, p2, game, channelLang));
        }
        Msg p1SummaryBeforeTransfer = acceptedSummary(p1, p1, p2, game);
        Msg p2SummaryBeforeTransfer = acceptedSummary(p2, p1, p2, game);
        boolean secretRefresh = false;
        for (Player sender : players) {
            Player receiver = p2;
            if (sender == p2) {
                receiver = p1;
            }
            for (String item : transactionItems) {
                if (item.contains("sending" + sender.getFaction())
                        && item.contains("receiving" + receiver.getFaction())) {
                    String thingToTransact = item.split("_")[2];
                    String furtherDetail = item.replace(
                            item.split("_")[0] + "_" + item.split("_")[1] + "_" + item.split("_")[2] + "_", "");
                    int amountToTransact = 1;
                    boolean isGeneralized =
                            List.of("PNs", "ACs", "SOs", "Hydromorphic").contains(thingToTransact)
                                    && furtherDetail.contains("generic");
                    if (isGeneralized) {
                        amountToTransact = Integer.parseInt("" + furtherDetail.charAt(furtherDetail.length() - 1));
                        furtherDetail = furtherDetail.substring(0, furtherDetail.length() - 1);
                    }
                    String spoofedButtonID =
                            "send_" + thingToTransact + "_" + receiver.getFaction() + "_" + furtherDetail;
                    if (!thingToTransact.toLowerCase().contains("debt")) {
                        debtOnly = false;
                    }
                    switch (thingToTransact) {
                        case "ACs" -> {
                            switch (furtherDetail) {
                                case "generic" -> {
                                    for (int x = 0; x < amountToTransact; x++) {
                                        String buttonID = "transact_ACs_" + receiver.getFaction();
                                        resolveSpecificTransButtonsOld(game, sender, buttonID, event);
                                    }
                                }
                                default -> resolveSpecificTransButtonPress(game, sender, spoofedButtonID, event, false);
                            }
                        }
                        case "Hydromorphic" -> {
                            if ("generic".equals(furtherDetail)) {
                                resolveSpecificTransButtonsOld(
                                        game, sender, "transact_Hydromorphic_" + receiver.getFaction(), event);
                            } else {
                                resolveSpecificTransButtonPress(game, sender, spoofedButtonID, event, false);
                            }
                        }
                        case "PNs" -> {
                            switch (furtherDetail) {
                                case "generic" -> {
                                    List<Button> stuffToTransButtons =
                                            ButtonHelper.getAgreedPNSendButtons(game, receiver, sender);
                                    MessageHelper.sendMessageToChannelWithButtons(
                                            sender.getCardsInfoThread(),
                                            withPlayer(
                                                    Msg.of("transaction.accept.choosePromissoryNote"),
                                                    sender,
                                                    PlayerForm.UNFOGGED),
                                            Lang.of(sender),
                                            game,
                                            stuffToTransButtons);
                                }
                                default -> resolveSpecificTransButtonPress(game, sender, spoofedButtonID, event, false);
                            }
                        }
                        case "SOs" -> {
                            switch (furtherDetail) {
                                case "generic" -> {
                                    for (int x = 0; x < amountToTransact; x++) {
                                        String buttonID = "transact_SOs_" + receiver.getFaction();
                                        resolveSpecificTransButtonsOld(game, sender, buttonID, event);
                                    }
                                }
                                default -> {
                                    secretRefresh = true;
                                    resolveSpecificTransButtonPress(game, sender, spoofedButtonID, event, false);
                                }
                            }
                        }
                        case "Planets" ->
                            ButtonHelperFactionSpecific.resolveHacanMechTradeStepOne(
                                    sender, game, event, "send_" + furtherDetail + "_" + receiver.getFaction());
                        case "AlliancePlanets" -> {
                            String exhausted = "exhausted";
                            if (!furtherDetail.contains(exhausted)) {
                                exhausted = "refreshed";
                            }
                            furtherDetail = furtherDetail.replace(exhausted, "");

                            ButtonHelper.resolveAllianceMemberPlanetTrade(
                                    sender,
                                    game,
                                    event,
                                    "send_" + furtherDetail + "_" + receiver.getFaction() + "_" + exhausted);
                        }
                        case "Technology" -> {
                            receiver.addTech(furtherDetail);

                            ButtonHelperCommanders.resolveNekroCommanderCheck(receiver, furtherDetail, game);
                            CommanderUnlockCheckService.checkPlayer(receiver, "nekro");
                            CommanderUnlockCheckService.checkAllPlayersInGame(game, "netrunners");
                        }
                        case "EntanglementAgent", "EntanglementCommander" ->
                            transferEntanglementLeader(sender, receiver, furtherDetail, game);
                        case "EntanglementTechnology" ->
                            transferEntanglementTechnology(sender, receiver, furtherDetail, game);
                        case "MonumentUnits" ->
                            MonumentsButtonHandler.resolveHacanMonumentUnitTrade(
                                    event, game, sender, receiver, furtherDetail);
                        case "dmz" ->
                            ButtonHelper.resolveDMZTrade(
                                    sender, game, event, "send_" + furtherDetail + "_" + receiver.getFaction());
                        default -> resolveSpecificTransButtonPress(game, sender, spoofedButtonID, event, false);
                    }
                }
            }
        }
        if (secretRefresh) {
            SecretObjectiveInfoService.sendSecretObjectiveInfo(game, p1, event);
            SecretObjectiveInfoService.sendSecretObjectiveInfo(game, p2, event);
        }

        ButtonHelperFactionSpecific.checkViabilityTradeConvoys(game, p1, p2);

        // Send Summary to Player's CardsInfo threads
        MessageHelper.sendMessageToChannel(p1.getCardsInfoThread(), p1SummaryBeforeTransfer, Lang.of(p1), game);
        MessageHelper.sendMessageToChannel(p2.getCardsInfoThread(), p2SummaryBeforeTransfer, Lang.of(p2), game);

        p1.clearTransactionItemsWithPlayer(p2);
        clearEntanglement(game, p1, p2);
        if (!debtOnly) {
            LieInWaitService.check(p1, p2, game);
            if (!hasOptedOutOfOwnTransactionPillage(game, p1) && !hasOptedOutOfOwnTransactionPillage(game, p2)) {
                ButtonHelperAbilities.pillageCheck(p1, game);
                ButtonHelperAbilities.pillageCheck(p2, game);
            }
            CommanderUnlockCheckService.checkPlayer(p1, "hacan");
            CommanderUnlockCheckService.checkPlayer(p2, "hacan");
        }
    }

    private static Msg acceptedSummary(Player recipient, Player p1, Player p2, Game game) {
        return withRaw(
                withPlayer(Msg.of("transaction.accept.privateSummary"), recipient, PlayerForm.UNFOGGED),
                "offer",
                buildTransactionOffer(p1, p2, game, false, null, Lang.of(recipient)));
    }

    private static String ratifiedSummary(Player p1, Player p2, Game game, SupportedLanguage lang) {
        return text(
                withRaw(
                        Msg.of("transaction.accept.ratified"),
                        "offer",
                        buildTransactionOffer(p1, p2, game, true, null, lang)),
                lang,
                game);
    }

    static boolean hasOptedOutOfOwnTransactionPillage(Game game, Player player) {
        return player.hasAbility("pillage")
                && !game.isTwilightsFallMode()
                && !game.getStoredValue("willPillageOwnTransactions" + player.getFaction())
                        .isEmpty();
    }

    private static boolean transferEntanglementLeader(Player sender, Player receiver, String leaderID, Game game) {
        Leader leader = sender.getLeaders().stream()
                .filter(candidate -> candidate.getId().equals(leaderID))
                .filter(candidate ->
                        Constants.AGENT.equals(candidate.getType()) || Constants.COMMANDER.equals(candidate.getType()))
                .findFirst()
                .orElse(null);
        if (leader == null || receiver.hasLeader(leaderID)) return false;
        sender.removeLeader(leader);
        receiver.addLeader(leader);
        LeaderInfoService.sendLeadersInfo(game, sender);
        LeaderInfoService.sendLeadersInfo(game, receiver);
        return true;
    }

    private static boolean transferEntanglementTechnology(Player sender, Player receiver, String techID, Game game) {
        TechnologyModel tech = Mapper.getTech(techID);
        if (tech == null
                || !sender.hasTech(techID)
                || receiver.hasTech(techID)
                || !tech.isFactionTech()
                || tech.isUnitUpgrade()) return false;
        sender.removeTech(techID);
        receiver.addTech(techID);
        ButtonHelperCommanders.resolveNekroCommanderCheck(receiver, techID, game);
        CommanderUnlockCheckService.checkPlayer(receiver, "nekro");
        CommanderUnlockCheckService.checkAllPlayersInGame(game, "netrunners");
        TechInfoService.sendTechInfo(sender);
        TechInfoService.sendTechInfo(receiver);
        return true;
    }

    private static void announceFogRatification(Game game, Player p1, Player p2) {
        if (AnonymousCommsService.isActive(game)) {
            announceInAnonymousConversation(game, p1, p2, ratifiedSummary(p1, p2, game, Lang.forCorrectChannel(p1)));
            announceInAnonymousConversation(game, p2, p1, ratifiedSummary(p1, p2, game, Lang.forCorrectChannel(p2)));
            notifyObserversOfRatifiedTransaction(game, p1, p2);
            return;
        }
        FowCommunicationThreadService.findOpenCommThread(game, p1, p2)
                .ifPresentOrElse(
                        thread -> MessageHelper.sendMessageToChannel(
                                thread, ratifiedSummary(p1, p2, game, Lang.of(game))),
                        () -> {
                            MessageHelper.sendMessageToChannel(
                                    p1.getCorrectChannel(), ratifiedSummary(p1, p2, game, Lang.forCorrectChannel(p1)));
                            MessageHelper.sendMessageToChannel(
                                    p2.getCorrectChannel(), ratifiedSummary(p1, p2, game, Lang.forCorrectChannel(p2)));
                        });
        notifyObserversOfRatifiedTransaction(game, p1, p2);
    }

    private static void announceInAnonymousConversation(Game game, Player owner, Player partner, String text) {
        if (!AnonymousCommsService.postToConversation(game, owner, partner, text)) {
            MessageHelper.sendMessageToChannel(owner.getCorrectChannel(), text);
        }
    }

    private static void notifyObserversOfRatifiedTransaction(Game game, Player p1, Player p2) {
        for (Player viewer : game.getRealPlayers()) {
            if (viewer == p1 || viewer == p2 || "null".equals(viewer.getColor())) continue;
            if (isHiddenFrom(game, p1, viewer) && isHiddenFrom(game, p2, viewer)) continue;
            MessageHelper.sendPrivateMessageToPlayer(
                    viewer,
                    game,
                    withRaw(
                            Msg.of("transaction.accept.ratified"),
                            "offer",
                            buildTransactionOffer(p1, p2, game, true, viewer, Lang.of(viewer))));
        }
    }

    static String buildObserverSummary(Player p1, Player p2, Game game, Player viewer) {
        return buildTransactionOffer(p1, p2, game, true, viewer, Lang.of(viewer));
    }

    private static String buildTransactionOffer(
            Player p1, Player p2, Game game, boolean hidePrivateCardText, SupportedLanguage lang) {
        return buildTransactionOffer(p1, p2, game, hidePrivateCardText, null, lang);
    }

    private static String describeHiddenContribution(
            List<String> transactionItems, Player player, Game game, SupportedLanguage lang) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String item : transactionItems) {
            if (!item.startsWith("sending" + player.getFaction() + "_")) continue;
            String[] parts = item.split("_", 4);
            if (parts.length < 4) continue;
            counts.merge(hiddenCategoryKey(parts[2]), hiddenCategoryAmount(parts[2], parts[3]), Integer::sum);
        }
        if (counts.isEmpty()) {
            return "> - " + text(Msg.of("transaction.offer.hidden.nothing"), lang, game) + "\n";
        }
        List<String> parts = new ArrayList<>();
        counts.forEach((key, amount) ->
                parts.add(text(Msg.of(key).with("amount", String.valueOf(amount)), lang, game)));
        return "> - " + String.join(", ", parts) + "\n";
    }

    private static String hiddenCategoryKey(String thingToTransact) {
        return switch (thingToTransact) {
            case "TGs" -> "transaction.offer.hidden.tradeGoods";
            case "Comms" -> "transaction.offer.hidden.commodities";
            case "SendDebt", "ClearDebt" -> "transaction.offer.hidden.debtTokens";
            case "ACs" -> "transaction.offer.hidden.actionCards";
            case "Hydromorphic" -> "transaction.offer.hidden.hydromorphicCards";
            case "PNs" -> "transaction.offer.hidden.promissoryNotes";
            case "SOs" -> "transaction.offer.hidden.secretObjectives";
            case "Frags" -> "transaction.offer.hidden.relicFragments";
            case "Planets", "AlliancePlanets", "dmz" -> "transaction.offer.hidden.planets";
            case "Technology" -> "transaction.offer.hidden.technologies";
            case "Relics", "shipOrders", "starCharts" -> "transaction.offer.hidden.relics";
            case "MonumentUnits" -> "transaction.offer.hidden.units";
            case "details" -> "transaction.offer.hidden.dealTerms";
            default -> "transaction.offer.hidden.otherItems";
        };
    }

    private static int hiddenCategoryAmount(String thingToTransact, String detail) {
        try {
            return switch (thingToTransact) {
                case "TGs", "Comms", "SendDebt", "ClearDebt" -> Integer.parseInt(detail);
                case "Frags" -> detail.startsWith("supermassive") ? 1 : Integer.parseInt(detail.substring(3));
                case "ACs", "SOs", "PNs", "Hydromorphic" ->
                    detail.startsWith("generic") ? Integer.parseInt(detail.substring("generic".length())) : 1;
                default -> 1;
            };
        } catch (NumberFormatException | IndexOutOfBoundsException e) {
            return 1;
        }
    }

    private static String buildTransactionOffer(
            Player p1, Player p2, Game game, boolean hidePrivateCardText, Player viewer, SupportedLanguage lang) {
        List<String> transactionItems = p1.getTransactionItemsWithPlayer(p2);
        StringBuilder trans = new StringBuilder();
        List<Player> players = new ArrayList<>();
        players.add(p1);
        players.add(p2);
        for (Player player : players) {
            if (!trans.isEmpty()) {
                trans.append('\n');
            }
            trans.append("> ")
                    .append(text(
                            withRaw(
                                    Msg.of("transaction.offer.gives"),
                                    "identity",
                                    identityFor(game, player, viewer, lang)),
                            lang,
                            game))
                    .append("\n");
            if (isHiddenFrom(game, player, viewer)) {
                trans.append(describeHiddenContribution(transactionItems, player, game, lang));
                continue;
            }
            boolean sendingNothing = true;
            for (String item : transactionItems) {
                if (!item.contains("sending" + player.getFaction())) {
                    continue;
                }
                sendingNothing = false;
                String description = describeItem(game, player, item, hidePrivateCardText, viewer, lang);
                if (description != null) {
                    trans.append("> - ").append(description).append('\n');
                }
            }
            if (sendingNothing) {
                String nothing = game.getStoredValue(player.getFaction() + "NothingMessage");
                if (nothing.isEmpty()) {
                    nothing = getNothingMessage();
                    game.setStoredValue(player.getFaction() + "NothingMessage", nothing);
                }
                trans.append("> - ").append(emptyOfferText(nothing, lang)).append('\n');
            }
        }

        return trans.toString();
    }

    public static List<String> describePublicContribution(Game game, List<String> transactionItems, Player sender) {
        List<String> lines = new ArrayList<>();
        for (String item : transactionItems) {
            if (!item.contains("sending" + sender.getFaction())) continue;
            String description = describeItem(game, sender, item, true, null, Lang.of(game));
            if (description != null) {
                lines.add(description);
            }
        }
        return lines;
    }

    private static String describeItem(
            Game game, Player player, String item, boolean hidePrivateCardText, Player viewer, SupportedLanguage lang) {
        StringBuilder trans = new StringBuilder();
        String thingToTransact = item.split("_")[2];
        String furtherDetail =
                item.replace(item.split("_")[0] + "_" + item.split("_")[1] + "_" + item.split("_")[2] + "_", "");
        int amountToTransact = 1;
        boolean isGeneralized = List.of("PNs", "ACs", "SOs", "Hydromorphic").contains(thingToTransact)
                && furtherDetail.contains("generic");
        boolean isSupermassiveFragment =
                "frags".equalsIgnoreCase(thingToTransact) && furtherDetail.startsWith("supermassive");
        if (("frags".equalsIgnoreCase(thingToTransact) && !isSupermassiveFragment) || isGeneralized) {
            amountToTransact = Integer.parseInt("" + furtherDetail.charAt(furtherDetail.length() - 1));
            furtherDetail = furtherDetail.substring(0, furtherDetail.length() - 1);
        }
        switch (thingToTransact) {
            case "TGs" -> {
                amountToTransact = Integer.parseInt(furtherDetail);
                if (amountToTransact > 4) {
                    trans.append(amountToTransact).append(MiscEmojis.tg);
                } else {
                    trans.append(MiscEmojis.tg(amountToTransact));
                }
            }
            case "Comms" -> {
                amountToTransact = Integer.parseInt(furtherDetail);
                if (amountToTransact > 4) {
                    trans.append(amountToTransact).append(MiscEmojis.comm);
                } else {
                    trans.append(MiscEmojis.comm(amountToTransact));
                }
            }
            case "SendDebt" -> {
                amountToTransact = Integer.parseInt(furtherDetail);
                trans.append(text(Msg.of("transaction.item.sendDebt").with("count", amountToTransact), lang, game));
            }
            case "ClearDebt" -> {
                amountToTransact = Integer.parseInt(furtherDetail);
                trans.append(text(Msg.of("transaction.item.clearDebt").with("count", amountToTransact), lang, game));
            }
            case "shipOrders" ->
                trans.append(Mapper.getRelic(furtherDetail).getName()).append(FactionEmojis.axis);
            case "starCharts" ->
                trans.append(Mapper.getRelic(furtherDetail).getName()).append(SourceEmojis.DiscordantStars);
            case "ACs" -> {
                switch (furtherDetail) {
                    case "generic" ->
                        trans.append(toBeSpecified(
                                amountToTransact, CardEmojis.getACEmoji(game).toString(), lang, game));
                    default -> {
                        int acNum = Integer.parseInt(furtherDetail);
                        String acID = null;
                        if (!player.getActionCards().containsValue(acNum)) {
                            acID = game.getDiscardActionCards().entrySet().stream()
                                    .filter(entry -> entry.getValue().equals(acNum))
                                    .filter(entry -> game.getDiscardACStatus().get(entry.getKey()) == ACStatus.morphabt)
                                    .map(Map.Entry::getKey)
                                    .findFirst()
                                    .orElse(null);
                            if (acID == null) {
                                return null;
                            }
                        }
                        if (acID == null) {
                            for (Map.Entry<String, Integer> ac :
                                    player.getActionCards().entrySet()) {
                                if (ac.getValue().equals(acNum)) {
                                    acID = ac.getKey();
                                }
                            }
                        }
                        trans.append(CardEmojis.getACEmoji(game));
                        if (!hidePrivateCardText) {
                            trans.append(" _")
                                    .append(Mapper.getActionCard(acID).getName())
                                    .append("_");
                        }
                    }
                }
            }
            case "Hydromorphic" -> {
                if ("generic".equals(furtherDetail)) {
                    trans.append(Msg.of("transaction.extra.specify").build(lang));
                } else if (!hidePrivateCardText) {
                    int cardNumber = Integer.parseInt(furtherDetail);
                    String cardId = player.getHydromorphicCards().entrySet().stream()
                            .filter(entry -> entry.getValue().equals(cardNumber))
                            .map(Map.Entry::getKey)
                            .findFirst()
                            .orElse(null);
                    trans.append(
                            cardId == null
                                    ? Msg.of("transaction.extra.hydro").build(lang)
                                    : Mapper.getHydromorphicCard(cardId).getName());
                } else {
                    trans.append(Msg.of("transaction.extra.hydro").build(lang));
                }
            }
            case "PNs" -> {
                switch (furtherDetail) {
                    case "generic" -> {
                        if (!hidePrivateCardText) {
                            trans.append(toBeSpecified(amountToTransact, CardEmojis.PN.toString(), lang, game));
                        } else {
                            trans.append(CardEmojis.PN);
                        }
                    }
                    default -> {
                        String id = null;
                        int pnIndex;
                        try {
                            pnIndex = Integer.parseInt(furtherDetail);
                            for (Map.Entry<String, Integer> pn :
                                    player.getPromissoryNotes().entrySet()) {
                                if (pn.getValue().equals(pnIndex)) {
                                    id = pn.getKey();
                                }
                            }
                        } catch (NumberFormatException e) {
                            id = furtherDetail.replace("fin9", "_");
                        }
                        trans.append(CardEmojis.PN);
                        if (!hidePrivateCardText) {
                            if (Mapper.getPromissoryNote(id) != null) {
                                trans.append(' ')
                                        .append(StringUtils.capitalize(Mapper.getPromissoryNote(id)
                                                .getColor()
                                                .orElse("")))
                                        .append(" _")
                                        .append(Mapper.getPromissoryNote(id).getName())
                                        .append("_");
                            } else {
                                trans.append(' ')
                                        .append(text(
                                                withRaw(
                                                        Msg.of("transaction.item.unknownPromissoryNote"),
                                                        "id",
                                                        String.valueOf(id)),
                                                lang,
                                                game));
                            }
                        }
                    }
                }
            }
            case "SOs" -> {
                switch (furtherDetail) {
                    case "generic" ->
                        trans.append(
                                toBeSpecified(amountToTransact, CardEmojis.SecretObjective.toString(), lang, game));
                    default -> {
                        String soID = furtherDetail;
                        if (!player.getSecretsUnscored().containsKey(soID)) return null;
                        trans.append(CardEmojis.SecretObjective);
                        if (!hidePrivateCardText)
                            trans.append(" _")
                                    .append(Mapper.getSecretObjective(soID).getName())
                                    .append("_");
                    }
                }
            }
            case "Frags" -> {
                if (isSupermassiveFragment) {
                    var fragment = Mapper.getExplore(furtherDetail);
                    trans.append(ExploreEmojis.getFragEmoji(fragment.getType()));
                    if (!hidePrivateCardText) {
                        trans.append(" _").append(fragment.getName()).append("_");
                    }
                } else {
                    trans.repeat(ExploreEmojis.getFragEmoji(furtherDetail).toString(), amountToTransact);
                }
            }
            case "Technology" -> trans.append(Mapper.getTech(furtherDetail).getRepresentation(false));
            case "EntanglementAgent", "EntanglementCommander" ->
                trans.append(Mapper.getLeader(furtherDetail).getName());
            case "EntanglementTechnology" ->
                trans.append(Mapper.getTech(furtherDetail).getRepresentation(false));
            case "MonumentUnits" -> {
                String[] unitDetails = furtherDetail.split("\\|", 4);
                Tile tile = unitDetails.length == 4 ? game.getTileByPosition(unitDetails[0]) : null;
                UnitKey unitKey = tile == null
                        ? null
                        : tile.getSpaceUnitHolder().getUnitKeysForPlayer(player).stream()
                                .filter(key -> key.asyncID().equals(unitDetails[1]))
                                .findFirst()
                                .orElse(null);
                if (unitKey == null) {
                    trans.append(Msg.of("transaction.extra.unit").build(lang));
                } else {
                    trans.append(unitKey.unitEmoji())
                            .append(' ')
                            .append(unitKey.humanReadableName())
                            .append(" " + Msg.of("transaction.extra.in").build(lang) + " ")
                            .append(tile.getRepresentationForButtons(game, player));
                }
            }
            case "Planets", "AlliancePlanets", "dmz" ->
                trans.append(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(furtherDetail, game));
            case "Relics" ->
                trans.append(Mapper.getRelic(furtherDetail).getName()).append(ExploreEmojis.Relic);
            case "action" ->
                trans.append(text(withRaw(Msg.of("transaction.item.action"), "action", furtherDetail), lang, game));
            case "details" -> {
                if (viewer != null || (hidePrivateCardText && game.isLimitedWhispersMode())) {
                    trans.append(text(Msg.of("transaction.item.redacted"), lang, game));
                } else {
                    trans.append(MentionGuard.withoutAnyMentions(furtherDetail.replace("fin777", " ")));
                }
            }
            default -> trans.append(text(withRaw(Msg.of("transaction.item.unknown"), "item", item), lang, game));
        }
        return trans.toString();
    }

    private static String toBeSpecified(int amount, String emoji, SupportedLanguage lang, Game game) {
        return text(
                withRaw(Msg.of("transaction.item.toBeSpecified"), "emoji", emoji)
                        .with("count", String.valueOf(amount)),
                lang,
                game);
    }

    private static final List<String> nothingMessages = Arrays.asList(
            "Nothing",
            "Nothing",
            "Nothing",
            "Nothing",
            "Nothing",
            "Nothing But Respect And Good Will",
            "Some Pocket Lint",
            "Sunshine And Rainbows",
            "A Sense Of Pride And Accomplishment",
            "A Crisp High Five",
            "A Well Written Thank-You Note",
            "Heartfelt Thanks",
            "The Best Vibes",
            "A Blessing",
            "Good Karma",
            "A Mewling Kitten",
            "A Lost Virtual Puppy",
            "A Fortune Cookie",
            "A Firm Handshake",
            "A Friendly Wave",
            "Well Wishes",
            "A Home-Cooked Meal",
            "$1000 In Monopoly Money",
            "Forgiveness For Past Mistakes",
            "A Lucky Rock",
            "A Warm Cup Of Tea",
            "A Poorly Drawn But Deeply Meaningful Picture",
            "An Unexpected Hug",
            "A Magic Trick",
            "A Pair Of Comfy Socks",
            "A Whiff Of Fresh Cookies",
            "A Charming Smile",
            "A Promise To Call Later",
            "A Supportive Cheer",
            "A Playful Joke",
            "A Chance To See A Beautiful Sunset",
            "A Treasure Map",
            "A Song",
            "A Book Recommendation",
            "A Cozy Blanket",
            "A Cheery Greeting",
            "A Bucket Of Joy",
            "A Gentle Reminder",
            "A Heartwarming Story",
            "A Whisper Of Kindness",
            "An Expired Gift Certificate",
            "A Free Trial CD For AOL",
            "Compost For Your Garden",
            "A Tupperware Party Invitation",
            "A Picture Of A Sandwich",
            "Thoughtful Advice About Your Current Situation",
            "Zip; Zilch; Nada",
            String.format(
                    "Approximately %,d Unique Snow Globes",
                    5 * ThreadLocalRandom.current().nextInt(200, 2000)
                            + ThreadLocalRandom.current().nextInt(1, 5)),
            "Forgiveness For Future Mistakes (Terms And Conditions Apply)",
            "A Token Labelled \"Traid Gud\"",
            "A Hill Of Beans",
            "This Small Portrait Of Benjamin Franklin, Done In Oil Paints",
            "Favourable Timing On Bureaucracy",
            "A Comfortable Sinecure, When I'm Galactic Emperor",
            "This Box Of One Dozen Starving, Crazed Weasels",
            "A jpeg Depicting A Cartoon Monkey",
            "A Somewhat Rare Beanie Baby",
            "Some Good News About Our Lord And Saviour, Harrugh Gefhara",
            "No Spoilers For That TV Show You're Watching",
            "Payment In Exposure",
            "A VHS Recording Of An Episode Of _Bill Nye The Science Guy_",
            "A Short But Comprehensive Lecture On Medieval Siege Weaponry",
            "An _E.T. the Extra-Terrestrial_ Cartridge For The Atari 2600",
            "A Nice Solid Thumbs Up",
            "A Handful Of Dog Treats",
            "One (1) Peppercorn",
            "Poutine",
            "The Deputy Speakership",
            "Half A Slice Of Pizza, With Or Without Pineapple",
            "The Wi-Fi Password",
            "A Second-Hand Toothbrush",
            "A Lamp That Might Contain A Genie, But Probably Doesn't",
            "An Acoustic Rendition Of _Wonderwall_",
            "As Many Spiders As You Desire",
            "Fruit Salad (yummy, yummy)",
            "One Chocolate Chip Muffin Amongst Eleven Raisin Muffins",
            "Invoking The A̴̰̽̑ͅn̶͙͝ĉ̸̤̜̽i̶̯̯͋ě̶͓̜͑n̶̤̩̉t̸̯̎͊͜ ̷́ͅP̶̘̀a̸̧̔̅c̶̣̋̔t̷̺̪͛͋",
            "Some Perfunctory Laughter At Your Next Attempt At A Joke",
            "The Front Half Of Our Pantomime Horse",
            "~~False~~ Reassurances",
            "A Big Mouth Billy Bass",
            "More Cowbell",
            "Some Subpar Macaroni Art",
            "A Chocolate Teapot",
            "Some Week-Old Sushi",
            "My Second Finest Bottle Of Wine Drink™",
            "A Riddle, Wrapped In A Mystery, Inside An Enigma, Coated In Chocolate",
            "A Brand-New Luxury Car, Missing Only Fuel, Tires And Car",
            "Either \"Peace\" Or \"Peas\"; The Ambassador Failed To Elaborate",
            "A Year's Supply Of Brussels Sprouts",
            "A Nintendo Power Glove; ***Now You're Playing With Power***",
            "A Wooden Spoon",
            "An Ingot Of Pyrite",
            "A White Elephant",
            "Ennui",
            "A Smurf TV Tray",
            "A Creepy Doll",
            "A Ziploc Bag Of Ranch Dressing",
            "Nothing. And Furthermore, Carthage Must Be Destroyed!",
            "All The Goulash",
            "Waldo's Location",
            "A Billet Of Ea-nāṣir's Finest Copper",
            "All The Silver In Fort Knox",
            "A Controlling Share Of The Bereg Jet Ski Company",
            "A Handful Of Specially Marked Cereal Boxtops",
            "An Aperture Science Thing We Don't Know What It Does",
            "Nothing, Because I'm A Cheapskate",
            "A Brick, Delivery Speed TBD",
            "An Inanimate Carbon Rod",
            "A Set Of Left-Handed Sarween Tools",
            "A Bridge That's For Sale",
            "In return for this small, helpful deed // A limerick is what I shall cede // It won't cost me a dime // If I trade you this rhyme // For that thing that I want, yes indeed!",
            "The Chameleon's Dish",
            "The Sound Of One Hand Clapping",
            "An Unpaired Sock",
            "\"101 Ways To Make Toast\"",
            "A Chess Set With 31 Missing Pieces",
            "Your Horoscope Reading",
            "Just Deserts",
            "Surprise And Delight",
            "`//Could somebody get ChatGPT to generate a few more messages - Dev`",
            "Some Free Candy, From My Windowless Van",
            "A Phial Of Dihydrogen Monoxide",
            "A Gizmo, A Doohickey, Or Perhaps Even A Whatchamacallit",
            "Nothing (Don't Spend It All At Once)",
            "Industrial Quantities Of Glitter",
            "Potent Potables",
            "A Succulent Chinese Meal?",
            "The Cheap Plastic Imitation Of The Amulet Of Yendor",
            "A Millstone",
            "Behind Door #" + ThreadLocalRandom.current().nextInt(1, 4) + ": A Goat!",
            "A Runcible Spoon",
            "_Nullam Rem Natam_",
            "A Jubba Cloak",
            "The Pretence That Your Secrets Are Unscorable",
            "Double Nothing",
            "A First-Born Child",
            "The Opportunity To Be Your Own Boss",
            "Artisanal, Hand-Crafted Nothing",
            "Reticulating Splines",
            "ADDITIONAL PYLONS",
            "A State-of-the-Art Turbo Encabulator",
            "Help! I'm Trapped In A Transaction Factory!",
            "Emotional Support For The Throne",
            "My Frayed Agreement",
            "A Rock-Shaped Rock",
            "Not Attacking You Through The Samekh Wormhole",
            "A Thneed",
            "Smashing That Like Button",
            "A Sickle Of Leather",
            "A Fish's Bicycle",
            "One Red Paperclip",
            "ACME Bird Seed",
            "Your Choice Of Mountain Dew Or Crab Juice",
            // generates a Sidereal Confluence trade offer in the form of
            // "Two Food/Life Support Cubes And One Biotechnology Cube"
            String.format(String.format(
                    String.format(
                            "%s And %s",
                            switch (Math.min(
                                    ThreadLocalRandom.current().nextInt(5),
                                    ThreadLocalRandom.current().nextInt(5))) {
                                case 0 -> "One %s Cube";
                                case 1 -> "Two %s Cubes";
                                case 2 -> "Three %s Cubes";
                                case 3 -> "Four %s Cubes";
                                default -> "Five %s Cubes";
                            },
                            switch (Math.min(
                                    ThreadLocalRandom.current().nextInt(5),
                                    ThreadLocalRandom.current().nextInt(5))) {
                                case 0 -> "One %s Cube";
                                case 1 -> "Two %s Cubes";
                                case 2 -> "Three %s Cubes";
                                case 3 -> "Four %s Cubes";
                                default -> "Five %s Cubes";
                            }),
                    switch (ThreadLocalRandom.current().nextInt(3)) {
                        case 0 -> "Food/Life Support";
                        case 1 -> "Culture";
                        default -> "Industry";
                    },
                    switch (ThreadLocalRandom.current().nextInt(3)) {
                        case 0 -> "Information";
                        case 1 -> "Biotechnology";
                        default -> "Power/Electrical";
                    })),
            "The Golden Skull of Rauhl",
            "This Defective Postage Stamp, Which Has The Aeroplane Printed Upside-Down",
            "A Flanian Pobble Bead",
            "A Red Herring",
            "∅", // empty set
            switch (ThreadLocalRandom.current().nextInt(0, 30)) {
                case 0 -> "Asgjë (As They Would Say In Albania)";
                case 1 -> "Нищо (As They Would Say In Bulgaria)";
                case 2 -> "Ništa (As They Would Say In Croatia)";
                case 3 -> "Intet (As They Would Say In Denmark)";
                case 4 -> "Niets (As They Would Say In The Netherlands)";
                case 5 -> "Mitte Midagi (As They Would Say In Estonia)";
                case 6 -> "Rien (As They Would Say In France)";
                case 7 -> "არაფერი (As They Would Say In Georgia)";
                case 8 -> "Nichts (As They Would Say In Germany)";
                case 9 -> "Τίποτα (As They Would Say In Greece)";
                case 10 -> "ʻAʻOhe Mea (As They Would Say In Hawaii)";
                case 11 -> "कुछ नहीं (As They Would Say In India)";
                case 12 -> "Ekkert (As They Would Say In Iceland)";
                case 13 -> "Niente (As They Would Say In Italy)";
                case 14 -> "아무것도 아님 (As They Would Say In Korea)";
                case 15 -> "Nekas (As They Would Say In Latvia)";
                case 16 -> "Nieko (As They Would Say In Lithuania)";
                case 17 -> "Näischt (As They Would Say In Luxembourg)";
                case 18 -> "Ништо (As They Would Say In Macedonia)";
                case 19 -> "Kaore He Mea (As They Would Say In New Zealand)";
                case 20 -> "Юу Ч Биш (As They Would Say In Mongolia)";
                case 21 -> "केही छैन (As They Would Say In Nepal)";
                case 22 -> "Ikke Noe (As They Would Say In Norway)";
                case 23 -> "Chan Eil Dad (As They Would Say In Scotland)";
                case 24 -> "Ништа (As They Would Say In Serbia)";
                case 25 -> "Hakuna Kitu (As They Would Say In Tanzania)";
                case 26 -> "Ingenting (As They Would Say In Sweden)";
                case 27 -> "Нічого (As They Would Say In Ukraine)";
                case 28 -> "Không Có Gì (As They Would Say In Vietnam)";
                default -> "Dim Byd (As They Would Say In Wales)";
            },
            "An Air Freshener To Hang On Your Dreadnought's Rear View Mirror",
            "A Participation Trophy",
            "Second-Hand Nothing",
            "A Promissory Vibe",
            "[Nothing](<https://youtu.be/dQw4w9WgXcQ>)",
            "||Surprise Nothing||",
            "A Witty Pop Culture Reference",
            "Hwat's This‽ A Transaction Proposal Woefully Underpopulated By Bees‽ My Briefcase Full Of Bees Ought To Put A Stop To That!");

    public static String emptyOfferText(String stored, SupportedLanguage lang) {
        if (lang.isEnglish()) return stored.isEmpty() ? "Nothing" : stored;
        return Msg.of("transaction.offer.hidden.nothing").build(lang);
    }

    public static String getNothingMessage() {
        if (RandomHelper.isOneInX(1_000_000)) {
            return "The joy of sharing a one in a million empty transaction offer message";
        }

        int result = RandomHelper.current().nextInt(0, nothingMessages.size());
        try {
            return nothingMessages.get(result);
        } catch (Exception e) {
            return "Nothing";
        }
    }

    public static void transaction(Player player, Game game) {
        transaction(null, player, game, "");
    }

    @ButtonHandler("transaction_BMD")
    @ButtonHandler(value = "transaction", save = false)
    private static void transaction(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        if (buttonID.endsWith("_BMD")) {
            player.setStoredValue("bmd", "y");
            ButtonHelper.deleteMessage(event);
        }

        List<Button> buttons = getPlayersToTransact(game, player);
        SupportedLanguage lang = Lang.of(player);
        if (hiddenAgendaBlocksTransactions(game)) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    withPlayer(Msg.of("transaction.start.hiddenAgenda"), player, PlayerForm.REPRESENTATION),
                    lang,
                    game);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                withPlayer(Msg.of("transaction.start.choosePlayer"), player, PlayerForm.REPRESENTATION),
                lang,
                game,
                buttons);
    }

    public static boolean hiddenAgendaBlocksTransactions(Game game) {
        return game.isHiddenAgendaMode()
                && game.getPhaseOfGame().toLowerCase().contains("agenda")
                && game.getStoredValue("executiveOrder").isEmpty();
    }

    @ButtonHandler(value = "newTransact_", save = false)
    public static void resolveSpecificTransButtonsNew(
            Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        List<Button> stuffToTransButtons = new ArrayList<>();
        buttonID = buttonID.replace("newTransact_", "");
        String thingToTrans = buttonID.substring(0, buttonID.indexOf('_'));
        String senderFaction = buttonID.split("_")[1];
        String receiverFaction = buttonID.split("_")[2];
        Player p1 = game.getPlayerFromColorOrFaction(senderFaction);
        Player p2 = game.getPlayerFromColorOrFaction(receiverFaction);
        if (p1 == null || p2 == null) return;

        boolean requesting = (p1 != player);
        Player opposing = p2;
        if (player == p2) {
            opposing = p1;
        }
        SupportedLanguage lang = Lang.of(player);
        String message = currentOffer(Msg.of("transaction.offer.current"), player, opposing, game, lang) + "\n";
        String requestOrOffer = "offer";
        if (requesting) {
            requestOrOffer = "request";
        }
        boolean seeP1 = canSeeSheet(game, p1, player);
        boolean seeOpposing = canSeeSheet(game, opposing, player);
        String blindNotice = " " + text(Msg.of("transaction.new.blindNotice"), lang, game);
        String blindLegalityNotice = "\n" + text(Msg.of("transaction.new.blindLegality"), lang, game);
        switch (thingToTrans) {
            case "MonumentUnits" -> {
                message += " " + Msg.of("transaction.extra.freeport").build(lang);
                stuffToTransButtons.addAll(MonumentsButtonHandler.getHacanMonumentUnitTradeButtons(game, p1, p2));
            }
            case "TGs" -> {
                message += " " + text(Msg.of("transaction.new.tradeGoods").with("mode", requestOrOffer), lang, game);
                int limit = seeP1 ? Math.min(p1.getTg(), 20) : BLIND_AMOUNT_BUTTONS;
                if (!seeP1) message += blindNotice;
                for (int x = 1; x <= limit; x++) {
                    Button transact = Buttons.green(
                            "offerToTransact_TGs_" + p1.getColor() + "_" + p2.getColor() + "_" + x, String.valueOf(x));
                    stuffToTransButtons.add(transact);
                }
            }
            case "Comms" -> {
                message += " " + text(Msg.of("transaction.new.commodities").with("mode", requestOrOffer), lang, game);
                int limit = seeP1 ? p1.getCommodities() : BLIND_AMOUNT_BUTTONS;
                if (!seeP1) message += blindNotice;
                for (int x = 1; x <= limit; x++) {
                    Button transact = Buttons.green(
                            "offerToTransact_Comms_" + p1.getColor() + "_" + p2.getColor() + "_" + x,
                            String.valueOf(x));
                    stuffToTransButtons.add(transact);
                }
            }
            case "ClearDebt" -> {
                message += " " + text(Msg.of("transaction.new.clearDebt").with("mode", requestOrOffer), lang, game);
                for (int x = 1; x < p1.getDebtTokenCount(p2.getColor()) + 1; x++) {
                    Button transact = Buttons.green(
                            "offerToTransact_ClearDebt_" + p1.getColor() + "_" + p2.getColor() + "_" + x,
                            String.valueOf(x));
                    stuffToTransButtons.add(transact);
                }
            }
            case "SendDebt" -> {
                message += " " + text(Msg.of("transaction.new.sendDebt").with("mode", requestOrOffer), lang, game);
                for (int x = 1; x < 6; x++) {
                    Button transact = Buttons.green(
                            "offerToTransact_SendDebt_" + p1.getColor() + "_" + p2.getColor() + "_" + x,
                            String.valueOf(x));
                    stuffToTransButtons.add(transact);
                }
            }
            case "shipOrders" -> {
                message += " " + text(Msg.of("transaction.extra.choose.axis").with("mode", requestOrOffer), lang, game);
                for (String shipOrder : ButtonHelper.getPlayersShipOrders(p1)) {
                    Button transact = Buttons.green(
                            "offerToTransact_shipOrders_" + p1.getColor() + "_" + p2.getColor() + "_" + shipOrder,
                            Mapper.getRelic(shipOrder).getName());
                    stuffToTransButtons.add(transact);
                }
            }
            case "starCharts" -> {
                message +=
                        " " + text(Msg.of("transaction.extra.choose.chart").with("mode", requestOrOffer), lang, game);
                for (String starChart : ButtonHelper.getPlayersStarCharts(p1)) {
                    Button transact = Buttons.green(
                            "offerToTransact_starCharts_" + p1.getColor() + "_" + p2.getColor() + "_" + starChart,
                            Mapper.getRelic(starChart).getName());
                    stuffToTransButtons.add(transact);
                }
            }
            case "Planets" -> {
                message += " " + text(Msg.of("transaction.new.planet").with("mode", requestOrOffer), lang, game);
                for (String planet : p1.getPlanetsAllianceMode()) {
                    if (planet.contains("custodia")
                            || planet.contains("ghoti")
                            || ButtonHelper.getUnitHolderFromPlanetName(planet, game) == null) {
                        continue;
                    }
                    UnitHolder unitHolder = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
                    if (unitHolder != null && unitHolder.getUnitCount(UnitType.Mech, p1.getColor()) > 0) {
                        stuffToTransButtons.add(Buttons.gray(
                                "offerToTransact_Planets_" + p1.getColor() + "_" + p2.getColor() + "_" + planet,
                                Helper.getPlanetRepresentation(planet, game)));
                    }
                }
            }
            case "Technology" -> {
                message += " " + text(Msg.of("transaction.new.technology").with("mode", requestOrOffer), lang, game);
                for (String tech : p1.getTechs()) {
                    if (resolveAgeOfCommerceTechCheck(p1, p2, tech, game)) {
                        stuffToTransButtons.add(Buttons.gray(
                                "offerToTransact_Technology_" + p1.getColor() + "_" + p2.getColor() + "_" + tech,
                                Mapper.getTech(tech).getName()));
                    }
                }
            }
            case "EntanglementAgent", "EntanglementCommander" -> {
                String leaderType = "EntanglementAgent".equals(thingToTrans) ? Constants.AGENT : Constants.COMMANDER;
                message += " "
                        + text(
                                Msg.of("transaction.extra.choose.leader")
                                        .with("mode", requestOrOffer)
                                        .with("type", leaderType),
                                lang,
                                game);
                for (Leader leader : getEntanglementLeaders(p1, leaderType)) {
                    stuffToTransButtons.add(Buttons.gray(
                            "offerToTransact_" + thingToTrans + "_" + p1.getColor() + "_" + p2.getColor() + "_"
                                    + leader.getId(),
                            leader.getName()));
                }
            }
            case "EntanglementTechnology" -> {
                message += " " + text(Msg.of("transaction.extra.choose.tech").with("mode", requestOrOffer), lang, game);
                for (String tech : getEntanglementTechs(p1)) {
                    stuffToTransButtons.add(Buttons.gray(
                            "offerToTransact_EntanglementTechnology_" + p1.getColor() + "_" + p2.getColor() + "_"
                                    + tech,
                            Mapper.getTech(tech).getName()));
                }
            }
            case "AlliancePlanets" -> {
                message += " " + text(Msg.of("transaction.new.planet").with("mode", requestOrOffer), lang, game);
                for (String planet : p1.getPlanets()) {
                    if (planet.contains("custodia") || planet.contains("ghoti")) {
                        continue;
                    }
                    UnitHolder unitHolder = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
                    if (unitHolder != null && unitHolder.getUnitColorsOnHolder().contains(p2.getColorID())) {
                        String refreshed = "refreshed";
                        if (p1.getExhaustedPlanets().contains(planet)) {
                            refreshed = "exhausted";
                        }
                        stuffToTransButtons.add(Buttons.gray(
                                "offerToTransact_AlliancePlanets_" + p1.getColor() + "_" + p2.getColor() + "_" + planet
                                        + refreshed,
                                Helper.getPlanetRepresentation(planet, game)));
                    }
                }
            }
            case "ACs" -> {
                if (!seeOpposing) message += blindLegalityNotice;
                if (requesting) {
                    message += text(
                            withRaw(
                                    Msg.of("transaction.new.actionCards.request"),
                                    "player",
                                    player.getRepresentation(false, false)),
                            lang,
                            game);
                    int limit = seeP1
                            ? Math.min(BLIND_CARD_BUTTONS, p1.getAcCount() + getMetamorphicActionCardCount(game, p1))
                            : BLIND_CARD_BUTTONS;
                    for (int x = 1; x < limit + 1; x++) {
                        Button transact = Buttons.green(
                                "offerToTransact_ACs_" + p1.getColor() + "_" + p2.getColor() + "_generic" + x,
                                Msg.of("transaction.new.actionCards.count.button")
                                        .with("count", String.valueOf(x)),
                                lang);
                        stuffToTransButtons.add(transact);
                    }
                } else {
                    message += text(
                            withRaw(
                                            Msg.of("transaction.new.actionCards.offer"),
                                            "player",
                                            player.getRepresentation(false, false))
                                    .with("mode", requestOrOffer),
                            lang,
                            game);
                    for (String acShortHand : p1.getActionCards().keySet()) {
                        Button transact = Buttons.green(
                                "offerToTransact_ACs_" + p1.getColor() + "_" + p2.getColor() + "_"
                                        + p1.getActionCards().get(acShortHand),
                                Mapper.getActionCard(acShortHand).getName());
                        stuffToTransButtons.add(transact);
                    }
                    if (p1.hasUnlockedBreakthrough("morphabt")) {
                        for (Map.Entry<String, Integer> actionCard :
                                game.getDiscardActionCards().entrySet()) {
                            if (game.getDiscardACStatus().get(actionCard.getKey()) != ACStatus.morphabt) continue;
                            stuffToTransButtons.add(Buttons.green(
                                    "offerToTransact_ACs_" + p1.getColor() + "_" + p2.getColor() + "_"
                                            + actionCard.getValue(),
                                    Mapper.getActionCard(actionCard.getKey()).getName()));
                        }
                    }
                }
            }
            case "Hydromorphic" -> {
                message += player.getRepresentation(false, false) + " "
                        + text(Msg.of("transaction.extra.choose.hydro").with("mode", requestOrOffer), lang, game);
                if (requesting && !seeP1) {
                    stuffToTransButtons.add(Buttons.green(
                            "offerToTransact_Hydromorphic_" + p1.getColor() + "_" + p2.getColor() + "_generic1",
                            Msg.of("transaction.extra.hydro.button"),
                            lang));
                } else {
                    for (Map.Entry<String, Integer> card :
                            p1.getHydromorphicCards().entrySet()) {
                        stuffToTransButtons.add(Buttons.green(
                                "offerToTransact_Hydromorphic_" + p1.getColor() + "_" + p2.getColor() + "_"
                                        + card.getValue(),
                                Mapper.getHydromorphicCard(card.getKey()).getName()));
                    }
                }
            }
            case "PNs" -> {
                if (requesting) {
                    message += text(
                            withRaw(
                                            Msg.of("transaction.new.promissoryNotes.request"),
                                            "player",
                                            player.getRepresentation(false, false))
                                    .with("visible", seeP1 ? "yes" : "no"),
                            lang,
                            game);
                    boolean hubris = player.hasAbility("hubris");
                    if (hubris) {
                        message += "\n"
                                + text(
                                        Msg.of("transaction.new.promissoryNotes.hubrisRequest")
                                                .with("source", game.isFrankenGame() ? "ability" : "faction"),
                                        lang,
                                        game);
                    }
                    for (String pnShortHand : seeP1 ? p1.getPromissoryNotesOwned() : List.<String>of()) {
                        if (ButtonHelper.anyoneHaveInPlayArea(game, pnShortHand)) {
                            continue;
                        }
                        if (hubris && pnShortHand.endsWith("_an")) {
                            continue;
                        }
                        PromissoryNoteModel promissoryNote = Mapper.getPromissoryNote(pnShortHand);
                        Player owner = game.getPNOwner(pnShortHand);
                        if (p1.getPromissoryNotes().containsKey(pnShortHand)) {
                            stuffToTransButtons.add(Buttons.green(
                                            "offerToTransact_PNs_" + p1.getColor() + "_" + p2.getColor() + "_"
                                                    + p1.getPromissoryNotes().get(pnShortHand),
                                            promissoryNote.getName())
                                    .withEmoji(Emoji.fromFormatted(owner.fogSafeEmoji())));
                        } else {
                            stuffToTransButtons.add(Buttons.green(
                                            "offerToTransact_PNs_" + p1.getColor() + "_" + p2.getColor() + "_"
                                                    + pnShortHand.replace("_", "fin9"),
                                            promissoryNote.getName())
                                    .withEmoji(Emoji.fromFormatted(owner.fogSafeEmoji())));
                        }
                    }
                    Button transact = Button.primary(
                            "offerToTransact_PNs_" + p1.getColor() + "_" + p2.getColor() + "_" + "generic1",
                            text(Msg.of("transaction.new.promissoryNotes.tbd.button"), lang, game));

                    stuffToTransButtons.add(transact);
                } else {
                    boolean hubris = !game.isFowMode() && p2.hasAbility("hubris");
                    if (hubris) {
                        message += "\n"
                                + text(
                                        Msg.of("transaction.new.promissoryNotes.hubrisSend")
                                                .with("source", game.isFrankenGame() ? "ability" : "faction"),
                                        lang,
                                        game);
                    }
                    message += text(
                            withPlayer(Msg.of("transaction.new.promissoryNotes.offer"), p1, PlayerForm.UNFOGGED_NO_PING)
                                    .with("mode", requestOrOffer),
                            lang,
                            game);
                    for (String pnShortHand : p1.getPromissoryNotes().keySet()) {
                        if (p1.getPromissoryNotesInPlayArea().contains(pnShortHand)
                                || HubrisAllianceRule.hidesFromSender(game, p2, pnShortHand)) {
                            continue;
                        }
                        PromissoryNoteModel promissoryNote = Mapper.getPromissoryNote(pnShortHand);
                        Player owner = game.getPNOwner(pnShortHand);
                        if (owner != null) {
                            Button transact = Buttons.green(
                                            "offerToTransact_PNs_" + p1.getColor() + "_" + p2.getColor() + "_"
                                                    + p1.getPromissoryNotes().get(pnShortHand),
                                            promissoryNote.getName())
                                    .withEmoji(Emoji.fromFormatted(owner.fogSafeEmoji()));
                            stuffToTransButtons.add(transact);
                        } else {
                            MessageHelper.sendMessageToChannel(
                                    player.getCorrectChannel(),
                                    withRaw(
                                            withRaw(
                                                    withPlayer(
                                                            Msg.of("transaction.new.promissoryNotes.nullOwner"),
                                                            player,
                                                            PlayerForm.REPRESENTATION),
                                                    "number",
                                                    String.valueOf(p1.getPromissoryNotes()
                                                            .get(pnShortHand))),
                                            "id",
                                            pnShortHand),
                                    Lang.forCorrectChannel(player),
                                    game);
                        }
                    }
                }
                message += "\n " + text(Msg.of("transaction.promissoryNotes.onePerTransaction"), lang, game);
                if (game.isNoSwapMode()) {
                    message += "\n### "
                            + text(Msg.of("transaction.promissoryNotes.noSwap").with("period", "yes"), lang, game);
                }
            }
            case "SOs" -> {
                if (!seeOpposing) message += blindLegalityNotice;
                if (requesting) {
                    message += text(
                            withRaw(
                                    Msg.of("transaction.new.secretObjectives.request"),
                                    "player",
                                    player.getRepresentation(false, false)),
                            lang,
                            game);

                    int limit = secretRequestPickerLimit(p1, seeP1);
                    String prefix = "offerToTransact_SOs_" + p1.getColor() + "_" + p2.getColor() + "_generic";
                    for (int x = 1; x < limit + 1; x++) {
                        stuffToTransButtons.add(Buttons.green(
                                prefix + x,
                                Msg.of("transaction.new.secretObjectives.count.button")
                                        .with("count", String.valueOf(x)),
                                lang,
                                CardEmojis.SecretObjective));
                    }
                } else {
                    message += text(
                            withRaw(
                                            Msg.of("transaction.new.secretObjectives.offer"),
                                            "player",
                                            player.getRepresentation(false, false))
                                    .with("mode", requestOrOffer),
                            lang,
                            game);
                    String prefix = "offerToTransact_SOs_" + p1.getColor() + "_" + p2.getColor() + "_";
                    for (String soID : p1.getSecretsUnscored().keySet()) {
                        String name = Mapper.getSecretObjective(soID).getName();
                        stuffToTransButtons.add(Buttons.green(prefix + soID, name, CardEmojis.SecretObjective));
                    }
                }
            }
            case "Frags" -> {
                message += " " + text(Msg.of("transaction.new.fragments").with("mode", requestOrOffer), lang, game);
                if (!seeP1) message += blindNotice;
                String prefix = "offerToTransact_Frags_" + p1.getColor() + "_" + p2.getColor();
                for (int x = 1; x <= fragmentPickerLimit(p1, Constants.CULTURAL, seeP1); x++) {
                    stuffToTransButtons.add(Buttons.blue(
                            prefix + "_CRF" + x,
                            Msg.of("transaction.new.fragments.cultural.button").with("count", String.valueOf(x)),
                            lang,
                            ExploreEmojis.CFrag));
                }
                for (int x = 1; x <= fragmentPickerLimit(p1, Constants.INDUSTRIAL, seeP1); x++) {
                    stuffToTransButtons.add(Buttons.green(
                            prefix + "_IRF" + x,
                            Msg.of("transaction.new.fragments.industrial.button")
                                    .with("count", String.valueOf(x)),
                            lang,
                            ExploreEmojis.IFrag));
                }
                for (int x = 1; x <= fragmentPickerLimit(p1, Constants.HAZARDOUS, seeP1); x++) {
                    stuffToTransButtons.add(Buttons.red(
                            prefix + "_HRF" + x,
                            Msg.of("transaction.new.fragments.hazardous.button").with("count", String.valueOf(x)),
                            lang,
                            ExploreEmojis.HFrag));
                }
                for (int x = 1; x <= fragmentPickerLimit(p1, Constants.FRONTIER, seeP1); x++) {
                    stuffToTransButtons.add(Buttons.gray(
                            prefix + "_URF" + x,
                            Msg.of("transaction.new.fragments.unknown.button").with("count", String.valueOf(x)),
                            lang,
                            ExploreEmojis.UFrag));
                }
                if (seeP1) {
                    stuffToTransButtons.addAll(getSupermassiveFragmentTransactionButtons(p1, prefix + "_"));
                }
            }
            case "Relics" -> {
                message += " " + text(Msg.of("transaction.new.relics").with("mode", requestOrOffer), lang, game);
                String prefix = "offerToTransact_Relics_" + p1.getColor() + "_" + p2.getColor();

                boolean blackmarket =
                        List.of(p1.getFaction(), p2.getFaction()).contains(game.getStoredValue("blackmarketdealing"));
                blackmarket |= p1.hasStoredValue("bmd") || p2.hasStoredValue("bmd");
                blackmarket |= MonumentsPoKButtonHandler.canTradeRelicsWithNaazMonument(game, p1, p2);
                Set<String> tradableRelics = new HashSet<>(p1.getTradableRelics());
                if (blackmarket) {
                    tradableRelics.addAll(p1.getActualRelics());
                }
                for (String relic : tradableRelics) {
                    String name = Mapper.getRelic(relic).getName();
                    stuffToTransButtons.add(Buttons.gray(prefix + "_" + relic, name, ExploreEmojis.Relic));
                }
            }
            case "Details" -> {
                String other = p1.getColor();
                if (player == p1) {
                    other = p2.getColor();
                }
                event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
                String modalId = "finishDealDetails_" + other;
                String fieldID = "details";
                TextInput summary = TextInput.create(fieldID, TextInputStyle.PARAGRAPH)
                        .setPlaceholder(text(Msg.of("transaction.details.placeholder"), lang, game))
                        .setValue(text(Msg.of("transaction.details.valueOffer"), lang, game))
                        .build();

                Modal modal = Modal.create(modalId, text(Msg.of("transaction.details.title"), lang, game))
                        .addComponents(Label.of(text(Msg.of("transaction.details.label"), lang, game), summary))
                        .build();

                event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
                return;
            }
            case "DetailsInvert" -> {
                String other = p2.getColor();
                if (player == p2) {
                    other = p1.getColor();
                }
                event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
                String modalId = "finishDealDetailsInvert_" + other;
                String fieldID = "details";
                TextInput summary = TextInput.create(fieldID, TextInputStyle.PARAGRAPH)
                        .setPlaceholder(text(Msg.of("transaction.details.placeholder"), lang, game))
                        .setValue(text(Msg.of("transaction.details.valueRequest"), lang, game))
                        .build();
                Modal modal = Modal.create(modalId, text(Msg.of("transaction.details.title"), lang, game))
                        .addComponents(Label.of(text(Msg.of("transaction.details.label"), lang, game), summary))
                        .build();
                event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
                return;
            }
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, stuffToTransButtons);
    }

    // TODO: unused - nothing calls this and no handler routes "transactionModelFinish_".
    // Left for future reference.
    private static String clickPrompt(
            Msg header, Player player, Player opposing, Player target, boolean offering, boolean more, Game game) {
        SupportedLanguage lang = Lang.of(player);
        Msg click = withRaw(Msg.of("transaction.offer.click"), "player", target.getRepresentation(false, false))
                .with("direction", offering ? "offer" : "request")
                .with("more", more ? "yes" : "no");
        return currentOffer(header, player, opposing, game, lang) + text(click, lang, game);
    }

    private static String currentOffer(Msg header, Player player, Player opposing, Game game, SupportedLanguage lang) {
        return text(withRaw(header, "offer", buildTransactionOffer(player, opposing, game, false, lang)), lang, game);
    }

    private static Modal buildTransactionModel(Player p1, Player p2) {
        Modal.Builder modal = Modal.create("transactionModelFinish_" + p1.getFaction(), "Traction");
        List<Player> players = new ArrayList<>();
        players.add(p1);
        players.add(p2);

        for (Player player : players) {
            Player otherPlayer = p1;
            if (player == otherPlayer) {
                otherPlayer = p2;
            }
            if (player.getTg() > 0) {
                StringSelectMenu.Builder tgs = StringSelectMenu.create("TGs" + player.getFaction());
                for (int tg = 1; tg < player.getTg() + 1; tg++) {
                    tgs.addOption("" + tg, "" + tg);
                }
                modal.addComponents(
                        Label.of("Trade Goods From " + player.getFactionModel().getFactionName(), tgs.build()));
            }
            if (player.getCommodities() > 0) {
                StringSelectMenu.Builder comms = StringSelectMenu.create("Comms" + player.getFaction());
                for (int comm = 1; comm < player.getCommodities() + 1; comm++) {
                    comms.addOption("" + comm, "" + comm);
                }
                modal.addComponents(
                        Label.of("Commodities From " + player.getFactionModel().getFactionName(), comms.build()));
            }
        }

        return modal.build();
    }

    private static boolean resolveAgeOfCommerceTechCheck(Player owner, Player receiver, String tech, Game game) {
        if (!Mapper.getTech(AliasHandler.resolveTech(tech))
                .getFaction()
                .orElse("")
                .isEmpty()) {
            return false;
        }
        if (receiver.getTechs().contains(tech)) {
            return false;
        }
        return !receiver.getNotResearchedFactionTechs().contains(tech);
    }

    @ModalHandler("finishDealDetails_")
    public static void finishDealDetails(ModalInteractionEvent event, Game game, Player player, String modalID) {
        ModalMapping mapping = event.getValue("details");
        String thoughts = MentionGuard.withoutAnyMentions(mapping.getAsString());
        Player opposing = game.getPlayerFromColorOrFaction(modalID.split("_")[1]);
        if (opposing == null) return;
        rescindSentOffer(game, player, opposing);
        player.addTransactionItem("sending" + player.getFaction() + "_receiving" + opposing.getFaction() + "_details_"
                + thoughts.replace("_", "").replace(",", "").replace("\n", "").replace(" ", "fin777"));
        String message = clickPrompt(
                Msg.of("transaction.offer.currentLowercase"), player, opposing, opposing, true, false, game);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), message, getStuffToTransButtonsNew(game, player, player, opposing));
    }

    @ModalHandler("finishTrackRecord_")
    public static void finishTrackRecord(ModalInteractionEvent event, String modalID) {
        ModalMapping mapping = event.getValue("record");
        String thoughts = mapping.getAsString();
        String userId = modalID.split("_")[1];
        var userSettings = UserSettingsManager.get(userId);
        userSettings.setTrackRecord(thoughts.replace("\n", ""));
        UserSettingsManager.save(userSettings);
        String confirmation = text(Msg.of("transaction.trackRecord.saved"), Lang.of(event, null), null);
        if (event.getMessage() == null) {
            MessageHelper.sendMessageToChannel(event.getChannel(), confirmation);
            return;
        }
        event.getHook().sendMessage(confirmation).setEphemeral(true).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler("finishDealDetailsInvert_")
    public static void finishDealDetailsInvert(ModalInteractionEvent event, Game game, Player player, String modalID) {
        ModalMapping mapping = event.getValue("details");
        String thoughts = MentionGuard.withoutAnyMentions(mapping.getAsString());
        Player opposing = game.getPlayerFromColorOrFaction(modalID.split("_")[1]);
        if (opposing == null) return;
        rescindSentOffer(game, player, opposing);
        player.addTransactionItem("sending" + opposing.getFaction() + "_receiving" + player.getFaction() + "_details_"
                + thoughts.replace("_", "").replace(",", "").replace("\n", "").replace(" ", "fin777"));
        String message = clickPrompt(
                Msg.of("transaction.offer.currentLowercase"), player, opposing, opposing, false, false, game);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), message, getStuffToTransButtonsNew(game, player, opposing, player));
    }

    @ButtonHandler("offerToTransact_")
    public static void resolveOfferToTransact(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String item = buttonID.split("_")[1];
        String sender = buttonID.split("_")[2];
        String receiver = buttonID.split("_")[3];
        String extraDetail =
                buttonID.replace(buttonID.split("_")[0] + "_" + item + "_" + sender + "_" + receiver + "_", "");
        Player p1 = game.getPlayerFromColorOrFaction(sender);
        Player p2 = game.getPlayerFromColorOrFaction(receiver);
        if (p1 == null || p2 == null) return;
        if (("EntanglementAgent".equals(item)
                        || "EntanglementCommander".equals(item)
                        || "EntanglementTechnology".equals(item))
                && !isEntanglementActive(game, p1, p2)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("transaction.extra.expired").build(game));
            return;
        }
        rescindSentOffer(game, player, player == p2 ? p1 : p2);
        if ("washComms".equalsIgnoreCase(item)) {
            int oldP1Comms = p1.getCommodities();
            int newP1Comms = 0;
            int totalWashPowerP1 = p1.getCommodities() + p1.getTg();
            int totalWashPowerP2 = p2.getCommodities() + p2.getTg();
            if (oldP1Comms > totalWashPowerP2) {
                newP1Comms = oldP1Comms - totalWashPowerP2;
            }
            int commsOfP1Washed = oldP1Comms - newP1Comms;
            int oldP2Comms = p2.getCommodities();
            int newP2Comms = 0;
            if (oldP2Comms > totalWashPowerP1) {
                newP2Comms = oldP2Comms - totalWashPowerP1;
            }
            int commsOfP2Washed = oldP2Comms - newP2Comms;
            int tgP1Sent = commsOfP2Washed - commsOfP1Washed;
            int tgP2Sent = commsOfP1Washed - commsOfP2Washed;
            if (commsOfP1Washed > 0) {
                player.addTransactionItem(
                        "sending" + p1.getFaction() + "_receiving" + p2.getFaction() + "_Comms_" + commsOfP1Washed);
            }
            if (commsOfP2Washed > 0) {
                player.addTransactionItem(
                        "sending" + p2.getFaction() + "_receiving" + p1.getFaction() + "_Comms_" + commsOfP2Washed);
            }
            if (tgP1Sent > 0) {
                player.addTransactionItem(
                        "sending" + p1.getFaction() + "_receiving" + p2.getFaction() + "_TGs_" + tgP1Sent);
            }
            if (tgP2Sent > 0) {
                player.addTransactionItem(
                        "sending" + p2.getFaction() + "_receiving" + p1.getFaction() + "_TGs_" + tgP2Sent);
            }
        } else {
            String itemS =
                    "sending" + p1.getFaction() + "_receiving" + p2.getFaction() + "_" + item + "_" + extraDetail;
            if (!player.getTransactionItems().contains(itemS)
                    || (!itemS.contains("dmz") && !"MonumentUnits".equals(item))) {
                player.addTransactionItem(itemS);
            }
        }
        var userSettings = UserSettingsManager.get(player.getUserID());

        if (("tgs".equalsIgnoreCase(item) || "Comms".equalsIgnoreCase(item))
                && p2.getDebtTokenCount(p1.getColor()) > 0
                && userSettings.isPrefersAutoDebtClearance()
                && !p2.hasAbility("data_recovery")) {
            int amount = Math.min(p2.getDebtTokenCount(p1.getColor()), Integer.parseInt(extraDetail));
            String clear = "sending" + p2.getFaction() + "_receiving" + p1.getFaction() + "_ClearDebt_" + amount;
            if (!player.getTransactionItems().contains(clear)) {
                player.addTransactionItem(clear);
            }
        }
        Player opposing = p2;
        if (player == p2) {
            opposing = p1;
        }
        String message = clickPrompt(Msg.of("transaction.offer.current"), player, opposing, p1, false, true, game);
        if (p1 == player) {
            message = clickPrompt(Msg.of("transaction.offer.current"), player, opposing, p2, true, true, game);
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), message, getStuffToTransButtonsNew(game, player, p1, p2));
    }

    @ButtonHandler(value = "getNewTransaction_", save = false)
    public static void getNewTransaction(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String sender = buttonID.split("_")[1];
        String receiver = buttonID.split("_")[2];
        Player p1 = game.getPlayerFromColorOrFaction(sender);
        Player p2 = game.getPlayerFromColorOrFaction(receiver);
        if (p1 == null || p2 == null) return;
        Player opposing = p2;
        if (player == p2) {
            opposing = p1;
        }
        String message =
                clickPrompt(Msg.of("transaction.offer.currentLowercase"), player, opposing, p1, false, false, game);
        if (p1 == player) {
            message = clickPrompt(Msg.of("transaction.offer.current"), player, opposing, p2, true, false, game);
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), message, getStuffToTransButtonsNew(game, player, p1, p2));
    }

    private static boolean sendMemeInsteadOfText(ButtonInteractionEvent event, Game game) {
        if (game.getName().startsWith("test")) return true;
        if (event.getTimeCreated().getMonth() == Month.APRIL
                && event.getTimeCreated().getDayOfMonth() == 1) return true;
        if ("pbd100two".equals(game.getName())) return RandomHelper.isOneInX(5);
        return RandomHelper.isOneInX(1000);
    }

    @ButtonHandler("sendOffer_")
    public static void sendOffer(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) return;
        if (BrokeredTransactionService.needsBroker(game, player, p2)) {
            BrokeredTransactionService.offerBrokerChoice(game, player, p2);
            ButtonHelper.deleteMessage(event);
            return;
        }
        deliverOffer(game, player, p2, event);
        checkTransactionLegality(game, p2, player);
    }

    public static void deliverOffer(Game game, Player player, Player p2, ButtonInteractionEvent event) {
        rescindSentOffer(game, player, p2);
        MessageHelper.sendMessageToCorrectChannel(
                player,
                withPlayer(Msg.of("transaction.send.sent"), player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("target", Arg.player(p2, PlayerForm.REPRESENTATION_NO_PING)));
        PillageNotice pillageNotice = buildPillageNotice(game, player, p2);
        TextChannel tableTalkChannel = game.getTableTalkChannel();
        if (tableTalkChannel != null && !game.isFowMode()) {
            String publicOfferText = buildTradeOfferText(player, p2, game, true, pillageNotice, Lang.of(game));
            boolean sentMeme = false;
            if (sendMemeInsteadOfText(event, game)) {
                BufferedImage tradeOfferMeme = TransactionGenerator.drawTradeOfferMeme(game, player, p2);
                if (tradeOfferMeme != null) {
                    FileUpload upload = ImageUploads.createFileUpload(tradeOfferMeme, "trade_offer");
                    upload.setDescription(publicOfferText);
                    MessageHelper.sendFileUploadToChannel(tableTalkChannel, upload);
                    sentMeme = true;
                }
            }
            if (!sentMeme) {
                Msg offerMessage = withPlayer(
                                Msg.of("transaction.send.public"), player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("target", Arg.player(p2, PlayerForm.REPRESENTATION_NO_PING))
                        .with("offer", Arg.raw(publicOfferText));
                MessageHelper.sendMessageToChannel(tableTalkChannel, offerMessage, Lang.of(game), game);
            }
        }

        String bmdSuffix = "";
        if (player.hasStoredValue("bmd")) {
            bmdSuffix = BLACK_MARKET_MARKER + player.getColor();
            player.removeStoredValue("bmd");
        } else if (p2.hasStoredValue("bmd")) {
            bmdSuffix = BLACK_MARKET_MARKER + p2.getColor();
            p2.removeStoredValue("bmd");
        }
        for (Player bmdPlayer : List.of(player, p2)) {
            if (game.getStoredValue("blackmarketdealing").equals(bmdPlayer.getFaction())) {
                bmdSuffix = BLACK_MARKET_MARKER + bmdPlayer.getColor();
                game.removeStoredValue("blackmarketdealing");
                break;
            }
        }

        String offerSuffix = "_" + openOffer(game, player, p2, bmdSuffix) + bmdSuffix;
        SupportedLanguage senderLang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red(
                "rescindOffer_" + p2.getColor() + offerSuffix, Msg.of("transaction.send.rescind.button"), senderLang));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                withPlayer(Msg.of("transaction.send.yours"), player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("target", Arg.player(p2, PlayerForm.REPRESENTATION_NO_PING))
                        .with(
                                "offer",
                                Arg.raw(buildTradeOfferText(player, p2, game, false, pillageNotice, senderLang))),
                senderLang,
                game,
                buttons);

        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);

        SupportedLanguage receiverLang = Lang.of(p2);
        buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                "acceptOffer_" + player.getColor() + offerSuffix,
                Msg.of("transaction.send.accept.button"),
                receiverLang));
        buttons.add(Buttons.red(
                "rejectOffer_" + player.getColor() + offerSuffix,
                Msg.of("transaction.send.reject.button"),
                receiverLang));
        buttons.add(Buttons.red(
                "resetOffer_" + player.getColor() + offerSuffix,
                Msg.of("transaction.send.counter.button"),
                receiverLang));
        String p2OfferMsg = receivedOffer(game, player, p2, pillageNotice, receiverLang);
        if (game.isFowMode()) {
            MessageHelper.splitAndSentWithAction(
                    p2OfferMsg,
                    p2.getCardsInfoThread(),
                    buttons,
                    message -> postFogOfferPointer(game, player, p2, pillageNotice, message.getJumpUrl()));
        } else {
            MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), p2OfferMsg, buttons);
        }
    }

    public static String publicOfferText(Player p1, Player p2, Game game, SupportedLanguage lang) {
        return buildTradeOfferText(p1, p2, game, true, null, lang);
    }

    private static String receivedOffer(
            Game game, Player p1, Player p2, PillageNotice pillageNotice, SupportedLanguage lang) {
        return text(
                withPlayer(Msg.of("transaction.send.received"), p2, PlayerForm.REPRESENTATION)
                        .with("sender", Arg.player(p1, PlayerForm.REPRESENTATION_NO_PING))
                        .with("offer", Arg.raw(buildTradeOfferText(p1, p2, game, false, pillageNotice, lang))),
                lang,
                game);
    }

    private static String fogOfferPointer(
            Game game, Player p1, Player p2, PillageNotice pillageNotice, String jumpUrl, SupportedLanguage lang) {
        return receivedOffer(game, p1, p2, pillageNotice, lang) + "\n"
                + text(withRaw(Msg.of("transaction.send.fogPointer"), "url", jumpUrl), lang, game);
    }

    private static void postFogOfferPointer(
            Game game, Player p1, Player p2, PillageNotice pillageNotice, String jumpUrl) {
        if (AnonymousCommsService.isActive(game)) {
            AnonymousCommsService.postToConversationLater(
                    game, p2, p1, fogOfferPointer(game, p1, p2, pillageNotice, jumpUrl, Lang.forCorrectChannel(p2)));
            return;
        }
        FowCommunicationThreadService.findOpenCommThread(game, p1, p2)
                .ifPresentOrElse(
                        thread -> MessageHelper.sendMessageToChannel(
                                thread, fogOfferPointer(game, p1, p2, pillageNotice, jumpUrl, Lang.of(game))),
                        () -> MessageHelper.sendMessageToChannel(
                                p2.getPrivateChannel(),
                                fogOfferPointer(game, p1, p2, pillageNotice, jumpUrl, Lang.forCorrectChannel(p2))));
    }

    private static String buildTradeOfferText(
            Player p1,
            Player p2,
            Game game,
            boolean hidePrivateCardText,
            PillageNotice pillageNotice,
            SupportedLanguage lang) {
        String offerText = buildTransactionOffer(p1, p2, game, hidePrivateCardText, lang);
        if (pillageNotice == null) {
            return offerText;
        }
        return offerText + "\n" + renderPillageNotice(pillageNotice, lang, game);
    }

    private record PillageNotice(String organization, Map<String, List<String>> pillagersToPillaged) {}

    private static String renderPillageNotice(PillageNotice pillageNotice, SupportedLanguage lang, Game game) {
        StringBuilder notice = new StringBuilder(text(
                withRaw(
                        Msg.of("transaction.pillage.header"),
                        "organization",
                        lang.isEnglish()
                                ? pillageNotice.organization()
                                : text(Msg.of("transaction.extra.pillageSource"), lang, game)),
                lang,
                game));
        for (Map.Entry<String, List<String>> pillagerToPillaged :
                pillageNotice.pillagersToPillaged().entrySet()) {
            List<String> pillaged = pillagerToPillaged.getValue();
            Msg line = withRaw(Msg.of("transaction.pillage.line"), "tg", MiscEmojis.tg.toString())
                    .with("first", Arg.raw(pillaged.getFirst()))
                    .with(
                            "second",
                            Arg.raw(
                                    pillaged.size() > 1
                                            ? String.join(
                                                    " " + text(Msg.of("transaction.extra.and"), lang, game) + " ",
                                                    pillaged.subList(1, pillaged.size()))
                                            : ""))
                    .with("hasSecond", pillaged.size() > 1 ? "yes" : "no")
                    .with("pillager", Arg.raw(pillagerToPillaged.getKey()));
            notice.append("\n").append(text(line, lang, game));
        }
        return notice.toString();
    }

    private static PillageNotice buildPillageNotice(Game game, Player p1, Player p2) {
        if (game.isFowMode()) return null;

        int p1TgAfter = p1.getTg();
        int p2TgAfter = p2.getTg();
        boolean debtOnlyTransaction = true;
        // compute TGs after transaction is complete
        for (String item : p1.getTransactionItemsWithPlayer(p2)) {
            String[] parts = item.split("_");
            if (parts.length < 4) continue;
            String type = parts[2];
            if (!"SendDebt".equals(type) && !"ClearDebt".equals(type)) {
                debtOnlyTransaction = false;
            }
            String detail = item.replace(parts[0] + "_" + parts[1] + "_" + type + "_", "");
            try {
                if ("TGs".equals(type)) {
                    int amount = Integer.parseInt(detail);
                    if (item.contains("sending" + p1.getFaction())) {
                        p1TgAfter -= amount;
                        p2TgAfter += amount;
                    } else {
                        p2TgAfter -= amount;
                        p1TgAfter += amount;
                    }
                } else if ("Comms".equals(type)) {
                    int amount = Integer.parseInt(detail);
                    if (item.contains("sending" + p1.getFaction())) {
                        if (!p1.isPlayerMemberOfAlliance(p2)) p2TgAfter += amount;
                    } else {
                        if (!p2.isPlayerMemberOfAlliance(p1)) p1TgAfter += amount;
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
        if (debtOnlyTransaction) return null;

        Map<String, List<String>> pillagersToPillaged = new LinkedHashMap<>();
        getPillagers(game, p1, p1TgAfter, pillagersToPillaged);
        getPillagers(game, p2, p2TgAfter, pillagersToPillaged);

        if (pillagersToPillaged.isEmpty()) return null;

        return new PillageNotice(getRandomPillageSource(), pillagersToPillaged);
    }

    private static void getPillagers(
            Game game, Player player, int playerTradeGoodCount, Map<String, List<String>> pillagersToPillaged) {
        if (!ButtonHelperAbilities.canBePillaged(player, game, playerTradeGoodCount)) {
            return;
        }
        String playerRepresentation = player.getRepresentation(false, false, true);
        for (Player neighbor : game.getRealPlayers()) {
            if (neighbor == player
                    || !neighbor.hasAbility("pillage")
                    || !neighbor.getAbilityNeighbours().contains(player)) {
                continue;
            }
            String neighborRepresentation = neighbor.getRepresentation(false, false, true);
            pillagersToPillaged
                    .computeIfAbsent(neighborRepresentation, _ -> new ArrayList<>())
                    .add(playerRepresentation);
        }
    }

    private static String getRandomPillageSource() {
        int randomIndex = RandomHelper.current().nextInt(0, shadyOrganizations.size());
        return shadyOrganizations.get(randomIndex);
    }

    @ButtonHandler("transact_")
    static void resolveSpecificTransButtonsOld(Game game, Player p1, String buttonID, ButtonInteractionEvent event) {
        String factionChecker = "FFCC_" + p1.getFaction() + "_";

        List<Button> stuffToTransButtons = new ArrayList<>();
        buttonID = buttonID.replace("transact_", "");
        String thingToTrans = buttonID.substring(0, buttonID.indexOf('_'));
        String factionToTrans = buttonID.substring(buttonID.indexOf('_') + 1);
        Player p2 = game.getPlayerFromColorOrFaction(factionToTrans);
        if (p2 == null) {
            return;
        }
        SupportedLanguage lang = Lang.of(p1);

        switch (thingToTrans) {
            case "TGs" -> {
                String message = text(Msg.of("transaction.old.tradeGoods"), lang, game);
                for (int x = 1; x < p1.getTg() + 1 && x < 21; x++) {
                    Button transact = Buttons.green(
                            factionChecker + "send_TGs_" + FoWHelper.factionOrColorForButtonId(p2) + "_" + x,
                            String.valueOf(x));
                    stuffToTransButtons.add(transact);
                }
                MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, stuffToTransButtons);
            }
            case "Comms" -> {
                String message = text(Msg.of("transaction.old.commodities"), lang, game);
                for (int x = 1; x < p1.getCommodities() + 1; x++) {
                    Button transact = Buttons.green(
                            factionChecker + "send_Comms_" + FoWHelper.factionOrColorForButtonId(p2) + "_" + x,
                            String.valueOf(x));
                    stuffToTransButtons.add(transact);
                }
                MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, stuffToTransButtons);
            }
            case "ClearDebt" -> {
                String message = text(Msg.of("transaction.old.clearDebt"), lang, game);
                for (int x = 1; x < p1.getDebtTokenCount(p2.getColor()) + 1; x++) {
                    Button transact = Buttons.green(
                            factionChecker + "send_ClearDebt_" + FoWHelper.factionOrColorForButtonId(p2) + "_" + x,
                            String.valueOf(x));
                    stuffToTransButtons.add(transact);
                }
                MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, stuffToTransButtons);
            }
            case "SendDebt" -> {
                String message = text(Msg.of("transaction.old.sendDebt"), lang, game);
                for (int x = 1; x < 6; x++) {
                    Button transact = Buttons.green(
                            factionChecker + "send_SendDebt_" + FoWHelper.factionOrColorForButtonId(p2) + "_" + x,
                            String.valueOf(x));
                    stuffToTransButtons.add(transact);
                }
                MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, stuffToTransButtons);
            }
            case "shipOrders" -> {
                String message = Msg.of("transaction.extra.axis").build(lang);
                for (String shipOrder : ButtonHelper.getPlayersShipOrders(p1)) {
                    Button transact = Buttons.green(
                            factionChecker + "send_shipOrders_" + FoWHelper.factionOrColorForButtonId(p2) + "_"
                                    + shipOrder,
                            Mapper.getRelic(shipOrder).getName());
                    stuffToTransButtons.add(transact);
                }
                MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, stuffToTransButtons);
            }
            case "starCharts" -> {
                String message = Msg.of("transaction.extra.chart").build(lang);
                for (String starChart : ButtonHelper.getPlayersStarCharts(p1)) {
                    Button transact = Buttons.green(
                            factionChecker + "send_starCharts_" + FoWHelper.factionOrColorForButtonId(p2) + "_"
                                    + starChart,
                            Mapper.getRelic(starChart).getName());
                    stuffToTransButtons.add(transact);
                }
                MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, stuffToTransButtons);
            }
            case "Planets" -> {
                String message = text(Msg.of("transaction.old.planet").with("period", "yes"), lang, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getChannel(),
                        message,
                        ButtonHelperFactionSpecific.getTradePlanetsWithHacanMechButtons(p1, p2, game));
            }
            case "AlliancePlanets" -> {
                String message = text(Msg.of("transaction.old.planet").with("period", "no"), lang, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getChannel(),
                        message,
                        ButtonHelper.getTradePlanetsWithAlliancePartnerButtons(p1, p2, game));
            }
            case "ACs" -> {
                String message = text(
                        withPlayer(Msg.of("transaction.old.actionCards"), p1, PlayerForm.REPRESENTATION), lang, game);
                for (String acShortHand : p1.getActionCards().keySet()) {
                    Button transact = Buttons.green(
                            factionChecker + "send_ACs_" + FoWHelper.factionOrColorForButtonId(p2) + "_"
                                    + p1.getActionCards().get(acShortHand),
                            Mapper.getActionCard(acShortHand).getName());
                    stuffToTransButtons.add(transact);
                }
                if (p1.hasUnlockedBreakthrough("morphabt")) {
                    for (Map.Entry<String, Integer> actionCard :
                            game.getDiscardActionCards().entrySet()) {
                        if (game.getDiscardACStatus().get(actionCard.getKey()) != ACStatus.morphabt) continue;
                        stuffToTransButtons.add(Buttons.green(
                                factionChecker + "send_ACs_" + FoWHelper.factionOrColorForButtonId(p2) + "_"
                                        + actionCard.getValue(),
                                Mapper.getActionCard(actionCard.getKey()).getName()));
                    }
                }
                MessageHelper.sendMessageToChannelWithButtons(p1.getCardsInfoThread(), message, stuffToTransButtons);
            }
            case "Hydromorphic" -> {
                String message = p1.getRepresentationUnfogged()
                        + Msg.of("transaction.extra.sendHydro").build(lang);
                for (Map.Entry<String, Integer> card : p1.getHydromorphicCards().entrySet()) {
                    stuffToTransButtons.add(Buttons.green(
                            factionChecker + "send_Hydromorphic_" + FoWHelper.factionOrColorForButtonId(p2) + "_"
                                    + card.getValue(),
                            Mapper.getHydromorphicCard(card.getKey()).getName()));
                }
                MessageHelper.sendMessageToChannelWithButtons(p1.getCardsInfoThread(), message, stuffToTransButtons);
            }
            case "PNs" -> {
                PromissoryNoteHelper.sendPromissoryNoteInfo(game, p1, false);
                String message = text(
                        withPlayer(Msg.of("transaction.old.promissoryNotes"), p1, PlayerForm.UNFOGGED), lang, game);

                for (String pnShortHand : p1.getPromissoryNotes().keySet()) {
                    // TODO: normal games hide any note ending in "an" from a Hubris holder, not only "_an" Alliances.
                    if (p1.getPromissoryNotesInPlayArea().contains(pnShortHand)
                            || (!game.isFowMode() && p2.hasAbility("hubris") && pnShortHand.endsWith("an"))) {
                        continue;
                    }
                    PromissoryNoteModel promissoryNote = Mapper.getPromissoryNote(pnShortHand);
                    Player owner = game.getPNOwner(pnShortHand);
                    if (owner == null) {
                        continue;
                    }
                    Button transact;
                    Integer intID = p1.getPromissoryNotes().get(pnShortHand);
                    if (game.isFowMode()) {
                        transact = Buttons.green(
                                factionChecker + "send_PNs_" + FoWHelper.factionOrColorForButtonId(p2) + "_" + intID,
                                PromissoryNoteHelper.ownerColorPrefix(owner, pnShortHand) + promissoryNote.getName());
                    } else {
                        transact = Buttons.green(
                                factionChecker + "send_PNs_" + FoWHelper.factionOrColorForButtonId(p2) + "_" + intID,
                                promissoryNote.getName(),
                                owner.getFactionEmoji());
                    }
                    stuffToTransButtons.add(transact);
                }
                MessageHelper.sendMessageToChannelWithButtons(p1.getCardsInfoThread(), message, stuffToTransButtons);
                MessageHelper.sendMessageToPlayerCardsInfoThread(
                        p1, Msg.of("transaction.promissoryNotes.onePerTransaction"));
                if (game.isNoSwapMode()) {
                    MessageHelper.sendMessageToChannel(
                            p1.getCardsInfoThread(),
                            "### "
                                    + text(
                                            Msg.of("transaction.promissoryNotes.noSwap")
                                                    .with("period", "no"),
                                            lang,
                                            game));
                }
            }
            case "SOs" -> {
                String message = text(
                        withPlayer(Msg.of("transaction.old.secretObjectives"), p1, PlayerForm.REPRESENTATION),
                        lang,
                        game);

                String prefix = factionChecker + "send_SOs_" + FoWHelper.factionOrColorForButtonId(p2) + "_";
                for (Map.Entry<String, Integer> secret : p1.getSecretsUnscored().entrySet()) {
                    String name = Mapper.getSecretObjective(secret.getKey()).getName();
                    stuffToTransButtons.add(
                            Buttons.green(prefix + secret.getValue(), name, CardEmojis.SecretObjective));
                }
                MessageHelper.sendMessageToChannelWithButtons(p1.getCardsInfoThread(), message, stuffToTransButtons);
            }
            case "Technology" -> {
                String message = text(Msg.of("transaction.old.technology"), lang, game);
                for (String tech : p1.getTechs()) {
                    if (resolveAgeOfCommerceTechCheck(p1, p2, tech, game)) {
                        Button transact = Buttons.gray(
                                factionChecker + "send_Technology_" + FoWHelper.factionOrColorForButtonId(p2) + "_"
                                        + tech,
                                Mapper.getTech(tech).getName());
                        stuffToTransButtons.add(transact);
                    }
                }
                MessageHelper.sendMessageToChannelWithButtons(p1.getCardsInfoThread(), message, stuffToTransButtons);
            }
            case "EntanglementAgent", "EntanglementCommander" -> {
                String leaderType = "EntanglementAgent".equals(thingToTrans) ? Constants.AGENT : Constants.COMMANDER;
                String message = Msg.of("transaction.extra.sendLeader")
                        .with("type", leaderType)
                        .build(lang);
                for (Leader leader : getEntanglementLeaders(p1, leaderType)) {
                    stuffToTransButtons.add(Buttons.gray(
                            factionChecker + "send_" + thingToTrans + "_" + FoWHelper.factionOrColorForButtonId(p2)
                                    + "_" + leader.getId(),
                            leader.getName()));
                }
                MessageHelper.sendMessageToChannelWithButtons(p1.getCardsInfoThread(), message, stuffToTransButtons);
            }
            case "EntanglementTechnology" -> {
                String message = Msg.of("transaction.extra.sendTech").build(lang);
                for (String tech : getEntanglementTechs(p1)) {
                    stuffToTransButtons.add(Buttons.gray(
                            factionChecker + "send_EntanglementTechnology_" + FoWHelper.factionOrColorForButtonId(p2)
                                    + "_" + tech,
                            Mapper.getTech(tech).getName()));
                }
                MessageHelper.sendMessageToChannelWithButtons(p1.getCardsInfoThread(), message, stuffToTransButtons);
            }
            case "Frags" -> {
                String message = text(Msg.of("transaction.old.fragments"), lang, game);

                int culturalFragments = ButtonHelperExplore.getNormalFragmentCount(p1, Constants.CULTURAL);
                int industrialFragments = ButtonHelperExplore.getNormalFragmentCount(p1, Constants.INDUSTRIAL);
                int hazardousFragments = ButtonHelperExplore.getNormalFragmentCount(p1, Constants.HAZARDOUS);
                int frontierFragments = ButtonHelperExplore.getNormalFragmentCount(p1, Constants.FRONTIER);
                if (culturalFragments > 0) {
                    for (int x = 1; x < culturalFragments + 1; x++) {
                        Button transact = Buttons.blue(
                                factionChecker + "send_Frags_" + FoWHelper.factionOrColorForButtonId(p2) + "_CRF" + x,
                                Msg.of("transaction.old.fragments.cultural.button")
                                        .with("count", String.valueOf(x)),
                                lang);
                        stuffToTransButtons.add(transact);
                    }
                }
                if (industrialFragments > 0) {
                    for (int x = 1; x < industrialFragments + 1; x++) {
                        Button transact = Buttons.green(
                                factionChecker + "send_Frags_" + FoWHelper.factionOrColorForButtonId(p2) + "_IRF" + x,
                                Msg.of("transaction.old.fragments.industrial.button")
                                        .with("count", String.valueOf(x)),
                                lang);
                        stuffToTransButtons.add(transact);
                    }
                }
                if (hazardousFragments > 0) {
                    for (int x = 1; x < hazardousFragments + 1; x++) {
                        Button transact = Buttons.red(
                                factionChecker + "send_Frags_" + FoWHelper.factionOrColorForButtonId(p2) + "_HRF" + x,
                                Msg.of("transaction.old.fragments.hazardous.button")
                                        .with("count", String.valueOf(x)),
                                lang);
                        stuffToTransButtons.add(transact);
                    }
                }

                if (frontierFragments > 0) {
                    for (int x = 1; x < frontierFragments + 1; x++) {
                        Button transact = Buttons.gray(
                                factionChecker + "send_Frags_" + FoWHelper.factionOrColorForButtonId(p2) + "_URF" + x,
                                Msg.of("transaction.old.fragments.frontier.button")
                                        .with("count", String.valueOf(x)),
                                lang);
                        stuffToTransButtons.add(transact);
                    }
                }
                List<Button> supermassiveButtons = getSupermassiveFragmentTransactionButtons(
                        p1, factionChecker + "send_Frags_" + FoWHelper.factionOrColorForButtonId(p2) + "_");
                stuffToTransButtons.addAll(supermassiveButtons);
                MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, stuffToTransButtons);
            }
            case "Relics" -> {
                String message = text(Msg.of("transaction.old.relics"), lang, game);
                String prefix = "send_Relics_" + FoWHelper.factionOrColorForButtonId(p2) + "_";
                Set<String> relics = new HashSet<>(p1.getActualRelics());
                relics.addAll(p1.getTradableRelics());
                for (String relic : relics) {
                    String name = Mapper.getRelic(relic).getName();
                    stuffToTransButtons.add(Buttons.gray(prefix + relic, name, ExploreEmojis.Relic));
                }
                MessageHelper.sendMessageToChannelWithButtons(p1.getCardsInfoThread(), message, stuffToTransButtons);
            }
        }
    }

    private static void resolveSpecificTransButtonPress(
            Game game, Player p1, String buttonID, ButtonInteractionEvent event, boolean oldWay) {
        String factionChecker = "FFCC_" + p1.getFaction() + "_";
        buttonID = buttonID.replace("send_", "");
        List<Button> goAgainButtons = new ArrayList<>();

        String thingToTrans = buttonID.substring(0, buttonID.indexOf('_'));
        buttonID = buttonID.replace(thingToTrans + "_", "");
        String factionToTrans = buttonID.substring(0, buttonID.indexOf('_'));
        String amountToTrans = buttonID.substring(buttonID.indexOf('_') + 1);
        Player p2 = game.getPlayerFromColorOrFaction(factionToTrans);
        if (p2 == null) return;
        if (("EntanglementAgent".equals(thingToTrans)
                        || "EntanglementCommander".equals(thingToTrans)
                        || "EntanglementTechnology".equals(thingToTrans))
                && !isEntanglementActive(game, p1, p2)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("transaction.extra.expired").build(game));
            return;
        }

        Function<SupportedLanguage, String> message2 = _ -> "";
        switch (thingToTrans) {
            case "TGs" -> {
                int tgAmount = Integer.parseInt(amountToTrans);
                tgAmount = Math.min(p1.getTg(), tgAmount);
                p1.setTg(p1.getTg() - tgAmount);
                p2.setTg(p2.getTg() + tgAmount);
                List<Msg> lines = new ArrayList<>();
                lines.add(
                        sentLine(Msg.of("transaction.sent.tradeGoods"), p1, p2).with("count", tgAmount));
                if (p2.getDebtTokenCount(p1.getColor()) > 0 && !p2.hasAbility("data_recovery") && oldWay) {
                    int amount = Math.min(tgAmount, p2.getDebtTokenCount(p1.getColor()));
                    p2.clearDebt(p1, amount);
                    lines.add(sentLine(Msg.of("transaction.sent.debtCleared"), p2, p1)
                            .with("count", amount));
                }
                message2 = lines(lines, game);
            }
            case "Comms" -> {
                int tgAmount = Integer.parseInt(amountToTrans);
                tgAmount = Math.min(p1.getCommodities(), tgAmount);
                p1.setCommodities(p1.getCommodities() - tgAmount);
                if (!p1.isPlayerMemberOfAlliance(p2)) {
                    int targetTG = p2.getTg();
                    targetTG += tgAmount;
                    p2.setTg(targetTG);
                } else {
                    int targetTG = p2.getCommodities();
                    targetTG += tgAmount;
                    p2.setCommodities(targetTG);
                }
                if (Integer.parseInt(amountToTrans) > tgAmount
                        && p1.getTg() + 1 > Integer.parseInt(amountToTrans) - tgAmount) {
                    p1.setTg(p1.getTg() - (Integer.parseInt(amountToTrans) - tgAmount));
                    p2.setTg(p2.getTg() + (Integer.parseInt(amountToTrans) - tgAmount));
                    MessageHelper.sendMessageToCorrectChannel(
                            p1,
                            sentLine(Msg.of("transaction.sent.tradeGoodsInsteadOfCommodities"), p1, p2)
                                    .with("count", Integer.parseInt(amountToTrans) - tgAmount));
                }
                ButtonHelperFactionSpecific.resolveDarkPactCheck(game, p1, p2, tgAmount);
                List<Msg> lines = new ArrayList<>();
                lines.add(
                        sentLine(Msg.of("transaction.sent.commodities"), p1, p2).with("count", tgAmount));
                if (p2.getDebtTokenCount(p1.getColor()) > 0 && !p2.hasAbility("data_recovery") && oldWay) {
                    int amount = Math.min(tgAmount, p2.getDebtTokenCount(p1.getColor()));
                    p2.clearDebt(p1, amount);
                    lines.add(sentLine(Msg.of("transaction.sent.debtCleared"), p2, p1)
                            .with("count", amount));
                }
                message2 = lines(lines, game);
            }
            case "WashComms" -> {
                int oldP1Tg = p1.getTg();
                int oldP2tg = p2.getTg();
                int oldP1Comms = p1.getCommodities();
                int newP1Comms = 0;
                int totalWashPowerP1 = p1.getCommodities() + p1.getTg();
                int totalWashPowerP2 = p2.getCommodities() + p2.getTg();
                if (oldP1Comms > totalWashPowerP2) {
                    newP1Comms = oldP1Comms - totalWashPowerP2;
                }
                int oldP2Comms = p2.getCommodities();
                int newP2Comms = 0;
                if (oldP2Comms > totalWashPowerP1) {
                    newP2Comms = oldP2Comms - totalWashPowerP1;
                }
                p1.setCommodities(newP1Comms);
                p2.setCommodities(newP2Comms);
                p1.setTg(p1.getTg() + (oldP1Comms - newP1Comms));
                p2.setTg(p2.getTg() + (oldP2Comms - newP2Comms));
                ButtonHelperFactionSpecific.resolveDarkPactCheck(game, p1, p2, oldP1Comms);
                ButtonHelperFactionSpecific.resolveDarkPactCheck(game, p2, p1, oldP2Comms);
                message2 = lines(
                        List.of(
                                washLine(p1, p2, oldP1Comms - newP1Comms, oldP1Tg),
                                washLine(p2, p1, oldP2Comms - newP2Comms, oldP2tg)),
                        game);
            }
            case "shipOrders", "starCharts" -> {
                message2 = lines(
                        List.of(sentLine(Msg.of("transaction.extra.sent"), p1, p2)
                                .with(
                                        "item",
                                        Arg.raw(Mapper.getRelic(amountToTrans).getName()))),
                        game);
                if (!p1.hasRelic(amountToTrans)) {
                    if (amountToTrans.contains("duplicate") && p1.hasRelic(amountToTrans.replace("duplicate", ""))) {
                        amountToTrans = amountToTrans.replace("duplicate", "");
                    } else {
                        if (!amountToTrans.contains("duplicate") && p1.hasRelic(amountToTrans + "duplicate")) {
                            amountToTrans += "duplicate";
                        }
                    }
                }
                p1.removeRelic(amountToTrans);
                p2.addRelic(amountToTrans);
                if (IronSalvageRelicHandler.isSalvageRelic(amountToTrans)) {
                    IronSalvageRelicHandler.onSalvageGained(p2);
                }
            }
            case "SendDebt" -> {
                message2 = lines(
                        List.of(sentLine(Msg.of("transaction.sent.sendDebt"), p1, p2)
                                .with("count", Integer.parseInt(amountToTrans))),
                        game);
                p2.addDebtTokens(p1.getColor(), Integer.parseInt(amountToTrans));
                CommanderUnlockCheckService.checkPlayer(p2, "vaden");
            }
            case "ClearDebt" -> {
                message2 = lines(
                        List.of(sentLine(Msg.of("transaction.sent.clearDebt"), p1, p2)
                                .with("count", Integer.parseInt(amountToTrans))),
                        game);
                p1.removeDebtTokens(p2.getColor(), Integer.parseInt(amountToTrans));
            }
            case "ACs" -> {
                message2 = lines(
                        List.of(withRaw(
                                sentLine(Msg.of("transaction.sent.actionCard"), p1, p2), "number", amountToTrans)),
                        game);
                int acNum = Integer.parseInt(amountToTrans);
                String acID = null;
                boolean fromMetamorphic = p1.hasUnlockedBreakthrough("morphabt")
                        && game.getDiscardActionCards().entrySet().stream()
                                .anyMatch(actionCard -> actionCard.getValue().equals(acNum)
                                        && game.getDiscardACStatus().get(actionCard.getKey()) == ACStatus.morphabt);
                if (!p1.getActionCards().containsValue(acNum) && !fromMetamorphic) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(), Msg.of("transaction.sent.actionCardMissing"), Lang.of(p1), game);
                    return;
                }
                for (Map.Entry<String, Integer> ac : p1.getActionCards().entrySet()) {
                    if (ac.getValue().equals(acNum)) {
                        acID = ac.getKey();
                    }
                }
                if (fromMetamorphic) {
                    if (!game.pickActionCard(p2.getUserID(), acNum)) {
                        MessageHelper.sendMessageToChannel(
                                event.getMessageChannel(),
                                Msg.of("transaction.sent.actionCardMissing"),
                                Lang.of(p1),
                                game);
                        return;
                    }
                } else {
                    p1.removeActionCard(acNum);
                    p2.setActionCard(acID);
                    KnownCardsService.recordCardPassed(
                            p1, p2, KnownCardType.ACTION_CARD, KnownCardsService.actionCardName(acID));
                }
                ButtonHelper.checkACLimit(game, p2);
                ActionCardHelper.sendActionCardInfo(game, p2);
                ActionCardHelper.sendActionCardInfo(game, p1);

                boolean blackMarket =
                        List.of(p1.getFaction(), p2.getFaction()).contains(game.getStoredValue("blackmarketdealing"));
                blackMarket |= p1.hasStoredValue("bmd") || p2.hasStoredValue("bmd");
                if (!p1.hasAbility("arbiters") && !p2.hasAbility("arbiters") && !blackMarket) {
                    if (game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                p1.getPrivateChannel(), message2.apply(Lang.forCorrectChannel(p1)));
                        MessageHelper.sendMessageToChannel(
                                p2.getPrivateChannel(), message2.apply(Lang.forCorrectChannel(p2)));
                    } else {
                        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message2.apply(Lang.of(game)));
                    }
                    return;
                }
            }
            case "Hydromorphic" -> {
                if (!p1.hasAbility("fluid_transfer")) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Msg.of("transaction.extra.transfer").build(game));
                    return;
                }
                int cardNumber = Integer.parseInt(amountToTrans);
                String cardId = p1.removeHydromorphicCard(cardNumber);
                if (cardId == null) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Msg.of("transaction.extra.missing").build(game));
                    return;
                }
                p2.setHydromorphicCard(cardId);
                message2 = lines(List.of(sentLine(Msg.of("transaction.extra.sentHydro"), p1, p2)), game);
                ActionCardHelper.sendActionCardInfo(game, p1);
                ActionCardHelper.sendActionCardInfo(game, p2);
            }
            case "PNs" -> {
                String id = null;
                int pnIndex;
                try {
                    pnIndex = Integer.parseInt(amountToTrans);
                } catch (NumberFormatException e) {
                    MessageHelper.sendMessageToCorrectChannel(
                            p1,
                            withPlayer(Msg.of("transaction.sent.promissoryNoteFailed"), p1, PlayerForm.REPRESENTATION));
                    return;
                }
                for (Map.Entry<String, Integer> pn : p1.getPromissoryNotes().entrySet()) {
                    if (pn.getValue().equals(pnIndex)) {
                        id = pn.getKey();
                        break;
                    }
                }
                if (id == null) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Msg.of("transaction.sent.promissoryNoteMissing"),
                            Lang.of(p1),
                            game);
                    return;
                }

                SendPromissoryService.sendPromissoryToPlayer(event, game, p1, p2, id);
                CardsInfoService.sendVariousAdditionalButtons(game, p1);
                CardsInfoService.sendVariousAdditionalButtons(game, p2);
            }
            case "SOs" -> {
                String soID = null;
                int soNum = 0;
                if (StringUtils.isNumeric(amountToTrans)) {
                    soNum = Integer.parseInt(amountToTrans);
                    for (Map.Entry<String, Integer> so : p1.getSecretsUnscored().entrySet()) {
                        if (so.getValue().equals(soNum)) {
                            soID = so.getKey();
                        }
                    }
                } else {
                    soID = amountToTrans;
                    for (Map.Entry<String, Integer> so : p1.getSecretsUnscored().entrySet()) {
                        if (so.getKey().equals(soID)) {
                            soNum = so.getValue();
                        }
                    }
                }

                if (!p1.getSecretsUnscored().containsValue(soNum) || soID == null) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Msg.of("transaction.sent.secretObjectiveMissing"),
                            Lang.of(p1),
                            game);
                    return;
                }

                p1.removeSecret(soNum);
                p2.setSecret(soID);
                KnownCardsService.recordCardPassed(
                        p1, p2, KnownCardType.SECRET_OBJECTIVE, KnownCardsService.secretObjectiveName(soID));

                if (oldWay) {
                    SecretObjectiveInfoService.sendSecretObjectiveInfo(game, p1, event);
                    SecretObjectiveInfoService.sendSecretObjectiveInfo(game, p2, event);
                }

                Msg msg = sentLine(Msg.of("transaction.sent.secretObjective"), p1, p2)
                        .with("spoiler", RandomHelper.isOneInX(20) ? "yes" : "no");
                MessageHelper.sendMessageToCorrectChannel(p1, msg);
                if (game.isFowMode()) MessageHelper.sendMessageToCorrectChannel(p2, msg);
            }
            case "Frags" -> {
                if (amountToTrans.startsWith("supermassive")) {
                    if (!p1.getFragments().contains(amountToTrans) || Mapper.getExplore(amountToTrans) == null) {
                        MessageHelper.sendMessageToChannel(
                                event.getMessageChannel(),
                                Msg.of("transaction.sent.supermassiveMissing"),
                                Lang.of(p1),
                                game);
                        return;
                    }
                    p1.removeFragment(amountToTrans);
                    p2.addFragment(amountToTrans);
                    Msg fragmentSent = sentLine(Msg.of("transaction.sent.supermassive"), p1, p2)
                            .with(
                                    "emoji",
                                    Arg.raw(String.valueOf(ExploreEmojis.getFragEmoji(
                                            Mapper.getExplore(amountToTrans).getType()))))
                            .with(
                                    "fragment",
                                    Arg.raw(Mapper.getExplore(amountToTrans).getName()));
                    message2 = lines(List.of(fragmentSent), game);
                } else {
                    String fragType = amountToTrans.substring(0, 3).toUpperCase();
                    int fragNum = Integer.parseInt(amountToTrans.charAt(3) + "");
                    String trait = switch (fragType) {
                        case "CRF" -> "cultural";
                        case "HRF" -> "hazardous";
                        case "IRF" -> "industrial";
                        case "URF" -> "frontier";
                        default -> "";
                    };
                    RelicHelper.sendFrags(event, p1, p2, trait, fragNum, game, false);
                    message2 = _ -> "";
                }
            }
            case "Technology" -> {
                p2.addTech(amountToTrans);
                CommanderUnlockCheckService.checkAllPlayersInGame(game, "netrunners");
                MessageHelper.sendMessageToCorrectChannel(
                        p2,
                        withPlayer(Msg.of("transaction.sent.technologyReceived"), p2, PlayerForm.REPRESENTATION)
                                .with("technology", Arg.raw(String.valueOf(Mapper.getTech(amountToTrans)))));
            }
            case "EntanglementAgent", "EntanglementCommander" -> {
                if (!transferEntanglementLeader(p1, p2, amountToTrans, game)) return;
                message2 = lines(
                        List.of(sentLine(Msg.of("transaction.extra.sent"), p1, p2)
                                .with(
                                        "item",
                                        Arg.raw(Mapper.getLeader(amountToTrans).getName()))),
                        game);
            }
            case "EntanglementTechnology" -> {
                if (!transferEntanglementTechnology(p1, p2, amountToTrans, game)) return;
                message2 = lines(
                        List.of(sentLine(Msg.of("transaction.extra.sent"), p1, p2)
                                .with(
                                        "item",
                                        Arg.raw(Mapper.getTech(amountToTrans).getName()))),
                        game);
            }
            case "Relics" ->
                SendRelicService.handleSendRelic(
                        event,
                        game,
                        p1,
                        p2,
                        amountToTrans,
                        !MonumentsPoKButtonHandler.canTradeRelicsWithNaazMonument(game, p1, p2));
        }
        SupportedLanguage p1Lang = Lang.of(p1);
        Button button = Buttons.gray(
                factionChecker + "transactWith_" + p2.getColor(), Msg.of("transaction.button.sendElse"), p1Lang);
        Button done = Buttons.gray("finishTransaction_" + p2.getColor(), Msg.of("transaction.button.done"), p1Lang);

        goAgainButtons.add(button);
        goAgainButtons.add(
                Buttons.green("demandSomething_" + p2.getColor(), Msg.of("transaction.button.expectReturn"), p1Lang));
        goAgainButtons.add(done);
        String englishMessage = message2.apply(SupportedLanguage.EN);
        if (game.isFowMode()) {
            if (oldWay && !englishMessage.isEmpty()) {
                MessageHelper.sendMessageToChannel(p1.getCardsInfoThread(), message2.apply(p1Lang));
                SupportedLanguage p2Lang = Lang.forCorrectChannel(p2);
                MessageHelper.sendMessageToChannel(
                        p2.getPrivateChannel(),
                        text(
                                withRaw(Msg.of("transaction.sent.fogPrefix"), "text", message2.apply(p2Lang)),
                                p2Lang,
                                game));
                tellFogObserversAboutLegacySend(game, event, p1, p2, thingToTrans);
            }
        } else {
            TextChannel channel = game.getMainGameChannel();
            if ("pbd1000".equalsIgnoreCase(game.getName())) {
                channel = game.getTableTalkChannel();
            }
            if (oldWay
                    || (englishMessage.toLowerCase().contains("alliance")
                            || englishMessage.toLowerCase().contains("support"))) {
                MessageHelper.sendMessageToChannel(channel, message2.apply(Lang.of(game)));
            }
        }
        if (oldWay) {
            MessageHelper.sendMessageToChannelWithButtons(
                    p1.getCardsInfoThread(),
                    withPlayer(Msg.of("transaction.sent.complete"), p1, PlayerForm.REPRESENTATION),
                    p1Lang,
                    game,
                    goAgainButtons);
        }
    }

    private static final Map<String, String> LEGACY_SEND_CATEGORIES_FOR_FOG_OBSERVERS = Map.ofEntries(
            Map.entry("TGs", "transaction.fow.object.tradeGoods"),
            Map.entry("Comms", "transaction.fow.object.commodities"),
            Map.entry("ClearDebt", "transaction.fow.object.debt"),
            Map.entry("SendDebt", "transaction.fow.object.debt"),
            Map.entry("ACs", "transaction.fow.object.actionCard"),
            Map.entry("SOs", "transaction.fow.object.secretObjective"),
            Map.entry("Technology", "transaction.fow.object.technology"),
            Map.entry("Relics", "transaction.fow.object.relic"),
            Map.entry("shipOrders", "transaction.fow.object.axisOrder"),
            Map.entry("starCharts", "transaction.fow.object.starChart"),
            Map.entry("EntanglementAgent", "transaction.fow.object.agent"),
            Map.entry("EntanglementCommander", "transaction.fow.object.commander"),
            Map.entry("EntanglementTechnology", "transaction.fow.object.factionTechnology"));

    private static final String HYDROMORPHIC_SEND = "Hydromorphic";

    private static void tellFogObserversAboutLegacySend(
            Game game, ButtonInteractionEvent event, Player sender, Player receiver, String thingSent) {
        if (HYDROMORPHIC_SEND.equals(thingSent)) {
            FoWHelper.pingPlayersTransaction(game, sender, receiver, Msg.of("transaction.extra.fogHydro"));
            return;
        }
        String categoryKey = LEGACY_SEND_CATEGORIES_FOR_FOG_OBSERVERS.get(thingSent);
        if (categoryKey == null) {
            return;
        }
        FoWHelper.pingPlayersTransaction(game, sender, receiver, Msg.of(categoryKey));
    }

    private static Msg sentLine(Msg msg, Player sender, Player receiver) {
        return withPlayer(msg, sender, PlayerForm.REPRESENTATION)
                .with("target", Arg.player(receiver, PlayerForm.REPRESENTATION));
    }

    private static Msg washLine(Player washer, Player partner, int washed, int tradeGoodsBefore) {
        return withPlayer(Msg.of("transaction.sent.wash"), washer, PlayerForm.REPRESENTATION)
                .with("count", washed)
                .with("partner", Arg.player(partner, PlayerForm.FACTION_EMOJI_OR_COLOR))
                .with("self", Arg.player(washer, PlayerForm.FACTION_EMOJI_OR_COLOR))
                .with("before", String.valueOf(tradeGoodsBefore))
                .with("after", String.valueOf(washer.getTg()));
    }

    private static Function<SupportedLanguage, String> lines(List<Msg> lines, Game game) {
        return lang -> String.join(
                "\n", lines.stream().map(line -> text(line, lang, game)).toList());
    }

    public static boolean canTheseTwoTransact(Game game, Player player, Player player2) {
        if (IsPlayerElectedService.isPlayerElected(game, player2, "tf-censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "tf-censure")) {
            return false;
        }
        return player == player2
                || !"action".equalsIgnoreCase(game.getPhaseOfGame())
                || (player.hasSpaceStation() && player2.hasSpaceStation())
                || game.isAgeOfCommerceMode()
                || player.hasAbility("guild_ships")
                || player.getPromissoryNotesInPlayArea().contains("convoys")
                || player2.getPromissoryNotesInPlayArea().contains("convoys")
                || player2.hasAbility("guild_ships")
                || player.getPromissoryNotesInPlayArea().contains("sigma_trade_convoys")
                || player2.getPromissoryNotesInPlayArea().contains("sigma_trade_convoys")
                || player.getPromissoryNotesInPlayArea().contains("viability_trade_convoys")
                || player2.getPromissoryNotesInPlayArea().contains("viability_trade_convoys")
                || XyrixTomeHandler.mayTransactWithNonNeighbor(game, player)
                || XyrixTomeHandler.mayTransactWithNonNeighbor(game, player2)
                || player2.getNeighbouringPlayers(false).contains(player)
                || player.getNeighbouringPlayers(false).contains(player2)
                || ThirtyKTransactions.mayTransact(game, player, player2);
    }

    public static void checkTransactionLegality(Game game, Player player, Player player2) {
        if (!game.isFowMode() && !canTheseTwoTransact(game, player, player2)) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(player, notNeighborsReminder(game, player, player2));
        }
        if ("action".equalsIgnoreCase(game.getPhaseOfGame())) return;
        if (player.hasAbility("policy_the_people_control")) sendPolicyReminder(game, player);
        if (!player2.hasAbility("policy_the_people_control")) return;
        if (game.isFowMode()) {
            sendPolicyReminder(game, player2);
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    withPlayer(Msg.of("transaction.extra.policyOther"), player, PlayerForm.UNFOGGED)
                            .with("target", Arg.raw(player2.getRepresentation(false, false)))
                            .with("icon", FactionEmojis.olradin.toString()),
                    game);
        }
    }

    static Msg notNeighborsReminder(Game game, Player player, Player player2) {
        return notNeighborsReminder(player, player2, BrokerRoutes.shortest(game, player, player2));
    }

    static Msg notNeighborsReminder(Player player, Player player2, List<List<Player>> routes) {
        String key;
        if (routes.isEmpty()) {
            key = "transaction.legality.notNeighbors";
        } else if (routes.getFirst().size() == 1) {
            key = "transaction.legality.notNeighborsWithBrokers";
        } else {
            key = "transaction.legality.notNeighborsWithRoutes";
        }
        return withPlayer(Msg.of(key), player, PlayerForm.UNFOGGED)
                .with("target", Arg.raw(player2.getRepresentation(false, false)))
                .with(
                        "brokers",
                        Arg.raw(routes.stream().map(BrokerRoutes::describe).collect(Collectors.joining(", "))))
                .with(
                        "routes",
                        Arg.raw(BrokerRoutes.describeRoutes(
                                routes.stream().limit(3).toList())));
    }

    private static void sendPolicyReminder(Game game, Player player) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                withPlayer(Msg.of("transaction.extra.policySelf"), player, PlayerForm.UNFOGGED)
                        .with("icon", FactionEmojis.olradin.toString()),
                game);
    }

    private static List<Button> getPlayersToTransact(Game game, Player p) {
        List<Button> playerButtons = new ArrayList<>();
        String factionChecker = "FFCC_" + p.getFaction() + "_";
        for (Player player : game.getPlayers().values()) {
            if (player.isRealPlayer()) {
                if (player.getFaction().equalsIgnoreCase(p.getFaction())) {
                    continue;
                }
                String faction = player.getFaction();
                if (Mapper.isValidFaction(faction)) {
                    Button button;
                    if (!game.isFowMode()) {
                        String label = player.getUserName();
                        if (p.isNeighboursWith(player)) {
                            button = Buttons.green(factionChecker + "transactWith_" + faction, label);
                        } else if (canTheseTwoTransact(game, p, player)) {
                            button = Buttons.blue(factionChecker + "transactWith_" + faction, label);
                        } else {
                            button = Buttons.gray(factionChecker + "transactWith_" + faction, label);
                        }

                        Emoji factionEmoji = buttonSafeEmoji(player.getFactionEmoji());
                        if (factionEmoji != null) {
                            button = button.withEmoji(factionEmoji);
                        }
                    } else {
                        button = Buttons.gray(factionChecker + "transactWith_" + player.getColor(), player.getColor());
                    }
                    playerButtons.add(button);
                }
            }
        }
        return playerButtons;
    }

    private static Emoji buttonSafeEmoji(String formatted) {
        if (formatted == null || formatted.isBlank()) return null;
        try {
            Emoji emoji = Emoji.fromFormatted(formatted);
            boolean isCustom = emoji instanceof CustomEmoji;
            boolean isRealUnicode = emoji.getName().codePoints().anyMatch(codepoint -> codepoint > 0x7F);
            return isCustom || isRealUnicode ? emoji : null;
        } catch (Exception e) {
            return null;
        }
    }

    static List<Button> getStuffToTransButtonsNew(Game game, Player player, Player p1, Player p2) {
        SupportedLanguage lang = Lang.of(player);
        boolean blackMarket =
                List.of(p1.getFaction(), p2.getFaction()).contains(game.getStoredValue("blackmarketdealing"));
        blackMarket |= p1.hasStoredValue("bmd") || p2.hasStoredValue("bmd");
        blackMarket &= !game.isTwilightsFallMode();

        boolean graft = p1.hasStoredValue("bmd") || p2.hasStoredValue("bmd");
        graft &= game.isTwilightsFallMode();

        boolean seeP1 = canSeeSheet(game, p1, player);
        boolean seeP2 = canSeeSheet(game, p2, player);
        boolean otherPartyHidden = !seeP1 || !seeP2;

        List<Button> stuffToTransButtons = new ArrayList<>();
        if (!seeP1 || p1.getTg() > 0) {
            stuffToTransButtons.add(Buttons.green(
                    "newTransact_TGs_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.button.tradeGoods"),
                    lang));
        }
        if (p1.getDebtTokenCount(p2.getColor()) > 0) {
            stuffToTransButtons.add(Buttons.blue(
                    "newTransact_ClearDebt_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.button.clearDebt"),
                    lang));
        }
        stuffToTransButtons.add(Buttons.red(
                "newTransact_SendDebt_" + p1.getColor() + "_" + p2.getColor(),
                Msg.of("transaction.button.sendDebt"),
                lang));
        if (!seeP1 || (p1.getCommodities() > 0 && !p1.hasAbility("military_industrial_complex"))) {
            stuffToTransButtons.add(Buttons.green(
                    "newTransact_Comms_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.button.commodities"),
                    lang));
        }

        if (p1 == player
                && seeP2
                && (p1.getCommodities() > 0 || p2.getCommodities() > 0)
                && !p1.hasAbility("military_industrial_complex")
                && !p1.getAllianceMembers().contains(p2.getFaction())) {
            stuffToTransButtons.add(Buttons.gray(
                    "offerToTransact_washComms_" + player.getColor() + "_" + p2.getColor() + "_0",
                    Msg.of("transaction.button.washComms"),
                    lang));
        }
        if (seeP1 && !ButtonHelper.getPlayersShipOrders(p1).isEmpty()) {
            stuffToTransButtons.add(Buttons.gray(
                    "newTransact_shipOrders_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.extra.axis.button"),
                    lang));
        }
        if (seeP1 && ButtonHelper.getNumberOfStarCharts(p1) > 0) {
            stuffToTransButtons.add(Buttons.gray(
                    "newTransact_starCharts_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.extra.charts.button"),
                    lang));
        }
        boolean canTradeACs = otherPartyHidden
                || canTradeActionCards(p1, p2, blackMarket)
                || p1.hasUnlockedBreakthrough("morphabt")
                || p2.hasUnlockedBreakthrough("morphabt");
        if (canTradeACs && (!seeP1 || p1.getAcCount() + getMetamorphicActionCardCount(game, p1) > 0)) {
            stuffToTransButtons.add(Buttons.green(
                    "newTransact_ACs_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.button.actionCards"),
                    lang));
        }
        if (seeP1
                && p1.hasAbility("fluid_transfer")
                && !p1.getHydromorphicCards().isEmpty()) {
            stuffToTransButtons.add(Buttons.green(
                    "newTransact_Hydromorphic_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.extra.cards.button"),
                    lang));
        }
        if (!seeP1 || p1.getPnCount() > 0) {
            stuffToTransButtons.add(Buttons.green(
                    "newTransact_PNs_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.button.promissoryNotes"),
                    lang));
        }
        boolean canTradeSOs = otherPartyHidden || canTradeSecrets(p1, p2, blackMarket);
        if (canTradeSOs && (!seeP1 || !p1.getSecretsUnscored().isEmpty())) {
            stuffToTransButtons.add(Buttons.gray(
                    "newTransact_SOs_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.button.secretObjectives"),
                    lang));
        }
        if (!seeP1 || !p1.getFragments().isEmpty()) {
            stuffToTransButtons.add(Buttons.green(
                    "newTransact_Frags_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.button.fragments"),
                    lang));
        }
        if (seeP1
                && (((blackMarket || graft || MonumentsPoKButtonHandler.canTradeRelicsWithNaazMonument(game, p1, p2))
                                && !p1.getActualRelics().isEmpty())
                        || !p1.getTradableRelics().isEmpty())) {
            stuffToTransButtons.add(Buttons.gray(
                    "newTransact_Relics_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.button.relics"),
                    lang));
        }
        if (p1 == player) {
            stuffToTransButtons.add(Buttons.blue(
                    "newTransact_Details_" + p1.getColor() + "_" + p2.getColor() + "_~MDL",
                    Msg.of("transaction.button.specifyDeal"),
                    lang));
        }
        if (p2 == player) {
            stuffToTransButtons.add(Buttons.blue(
                    "newTransact_DetailsInvert_" + p1.getColor() + "_" + p2.getColor() + "_~MDL",
                    Msg.of("transaction.button.specifyDeal"),
                    lang));
        }
        if (seeP1
                && !ButtonHelperFactionSpecific.getTradePlanetsWithHacanMechButtons(p1, p2, game)
                        .isEmpty()) {
            stuffToTransButtons.add(Buttons.green(
                    "newTransact_Planets_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.button.planets"),
                    lang,
                    FactionEmojis.Hacan));
        }
        if (seeP1 && MonumentsButtonHandler.canTradeUnitsWithHacanMonument(game, p1)) {
            stuffToTransButtons.add(Buttons.green(
                    "newTransact_MonumentUnits_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.extra.units.button"),
                    lang));
        }
        if (seeP1 && game.isAgeOfCommerceMode()) {
            stuffToTransButtons.add(Buttons.green(
                    "newTransact_Technology_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.button.technology"),
                    lang));
        }
        if (seeP1 && isEntanglementActive(game, p1, p2)) {
            if (!getEntanglementLeaders(p1, Constants.AGENT).isEmpty()) {
                stuffToTransButtons.add(Buttons.gray(
                        "newTransact_EntanglementAgent_" + p1.getColor() + "_" + p2.getColor(),
                        Msg.of("transaction.extra.agents.button"),
                        lang));
            }
            if (!getEntanglementLeaders(p1, Constants.COMMANDER).isEmpty()) {
                stuffToTransButtons.add(Buttons.gray(
                        "newTransact_EntanglementCommander_" + p1.getColor() + "_" + p2.getColor(),
                        Msg.of("transaction.extra.commanders.button"),
                        lang));
            }
            if (!getEntanglementTechs(p1).isEmpty()) {
                stuffToTransButtons.add(Buttons.gray(
                        "newTransact_EntanglementTechnology_" + p1.getColor() + "_" + p2.getColor(),
                        Msg.of("transaction.extra.faction.button"),
                        lang));
            }
        }
        if (!ButtonHelper.getTradePlanetsWithAlliancePartnerButtons(p1, p2, game)
                .isEmpty()) {
            stuffToTransButtons.add(Buttons.green(
                    "newTransact_AlliancePlanets_" + p1.getColor() + "_" + p2.getColor(),
                    Msg.of("transaction.button.alliancePlanets"),
                    lang,
                    p2.fogSafeEmoji()));
        }
        if (seeP1
                && (game.getPhaseOfGame().toLowerCase().contains("agenda")
                        || game.getPhaseOfGame().toLowerCase().contains("strategy"))
                && !"no".equalsIgnoreCase(ButtonHelper.playerHasDMZPlanet(p1, game))) {
            Button transact = Buttons.gray(
                    "offerToTransact_dmz_" + p1.getColor() + "_" + p2.getColor() + "_"
                            + ButtonHelper.playerHasDMZPlanet(p1, game),
                    Msg.of("transaction.button.dmz")
                            .with(
                                    "planet",
                                    Arg.raw(Mapper.getPlanet(ButtonHelper.playerHasDMZPlanet(p1, game))
                                            .getName())),
                    lang);
            stuffToTransButtons.add(transact);
        }

        if (player == p1) {
            if (!getReturnPNsInPlayAreaButtons(game, p1, p2).isEmpty()) {
                stuffToTransButtons.add(Buttons.gray(
                        "startReturnPNInPlayArea_" + p2.getColor(),
                        Msg.of("transaction.button.returnPlayAreaNote"),
                        lang));
            }
            stuffToTransButtons.add(
                    Buttons.gray("resetOffer_" + p2.getColor(), Msg.of("transaction.button.resetOffer"), lang));
            stuffToTransButtons.add(Buttons.red(
                    "getNewTransaction_" + p2.getColor() + "_" + p1.getColor(),
                    Msg.of("transaction.button.askForStuff"),
                    lang));
            stuffToTransButtons.add(
                    Buttons.gray("sendOffer_" + p2.getColor(), Msg.of("transaction.button.sendOffer"), lang));
        } else {
            stuffToTransButtons.add(
                    Buttons.gray("resetOffer_" + p1.getColor(), Msg.of("transaction.button.resetOffer"), lang));
            stuffToTransButtons.add(Buttons.red(
                    "getNewTransaction_" + p2.getColor() + "_" + p1.getColor(),
                    Msg.of("transaction.button.offerMore"),
                    lang));
            stuffToTransButtons.add(
                    Buttons.gray("sendOffer_" + p1.getColor(), Msg.of("transaction.button.sendOffer"), lang));
        }
        stuffToTransButtons.add(Buttons.red(
                "endTransaction_" + p1.getColor() + "_" + p2.getColor(),
                Msg.of("transaction.button.deleteTransaction"),
                lang));

        return stuffToTransButtons;
    }

    private static int getMetamorphicActionCardCount(Game game, Player player) {
        if (!player.hasUnlockedBreakthrough("morphabt")) return 0;
        return (int) game.getDiscardACStatus().values().stream()
                .filter(status -> status == ACStatus.morphabt)
                .count();
    }

    @ButtonHandler("send_")
    public static void send(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        resolveSpecificTransButtonPress(game, player, buttonID, event, true);
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getReturnPNsInPlayAreaButtons(Game game, Player p1, Player p2) {
        SupportedLanguage lang = Lang.of(p1);
        List<Button> buttons = new ArrayList<>();
        for (String pn : p1.getPromissoryNotesInPlayArea()) {
            if (p2 == game.getPNOwner(pn) && Mapper.getPromissoryNote(pn) != null) {
                buttons.add(Buttons.gray(
                        "returnPNInPlayArea_" + pn,
                        withRaw(
                                Msg.of("transaction.button.returnNote"),
                                "note",
                                Mapper.getPromissoryNote(pn).getName()),
                        lang));
            }
        }

        return buttons;
    }

    private static List<Button> getSupermassiveFragmentTransactionButtons(Player player, String buttonPrefix) {
        return player.getFragments().stream()
                .filter(fragmentId -> fragmentId.startsWith("supermassive"))
                .map(Mapper::getExplore)
                .filter(Objects::nonNull)
                .map(fragment -> switch (fragment.getType().toLowerCase()) {
                    case "cultural" ->
                        Buttons.blue(buttonPrefix + fragment.getAlias(), fragment.getName(), ExploreEmojis.CFrag);
                    case "industrial" ->
                        Buttons.green(buttonPrefix + fragment.getAlias(), fragment.getName(), ExploreEmojis.IFrag);
                    case "hazardous" ->
                        Buttons.red(buttonPrefix + fragment.getAlias(), fragment.getName(), ExploreEmojis.HFrag);
                    default ->
                        Buttons.gray(buttonPrefix + fragment.getAlias(), fragment.getName(), ExploreEmojis.UFrag);
                })
                .toList();
    }

    @ButtonHandler("startReturnPNInPlayArea_")
    public static void startReturnPNInPlayArea(ButtonInteractionEvent event, Player p1, String buttonID, Game game) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        List<Button> buttons = getReturnPNsInPlayAreaButtons(game, p1, p2);
        MessageHelper.sendMessageToChannelWithButtons(
                p1.getCardsInfoThread(), Msg.of("transaction.returnNote.warning"), Lang.of(p1), game, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("returnPNInPlayArea_")
    public static void returnPNInPlayArea(ButtonInteractionEvent event, Player p1, String buttonID, Game game) {
        String id = buttonID.replace("returnPNInPlayArea_", "");

        Player p2 = game.getPNOwner(id);
        if (p2 != null) {
            p1.removePromissoryNote(id);
            p2.setPromissoryNote(id);
            PromissoryNoteHelper.sendPromissoryNoteInfo(game, p1, false);
            PromissoryNoteHelper.sendPromissoryNoteInfo(game, p2, false);
            Msg message2 = withPlayer(Msg.of("transaction.returnNote.returned"), p1, PlayerForm.REPRESENTATION)
                    .with("note", Arg.raw(Mapper.getPromissoryNote(id).getName()))
                    .with("owner", Arg.player(p2, PlayerForm.REPRESENTATION));
            MessageHelper.sendMessageToCorrectChannel(p2, message2);
            if (game.isFowMode()) {
                MessageHelper.sendMessageToCorrectChannel(p1, message2);
            }
        }
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getStuffToTransButtonsOld(Game game, Player p1, Player p2, SupportedLanguage lang) {
        String factionChecker = "FFCC_" + p1.getFaction() + "_";
        List<Button> stuffToTransButtons = new ArrayList<>();
        if (p1.getTg() > 0) {
            stuffToTransButtons.add(Buttons.green(
                    factionChecker + "transact_TGs_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.button.tradeGoods"),
                    lang));
        }
        if (p1.getDebtTokenCount(p2.getColor()) > 0) {
            stuffToTransButtons.add(Buttons.blue(
                    factionChecker + "transact_ClearDebt_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.button.clearDebt"),
                    lang));
        }
        stuffToTransButtons.add(Buttons.red(
                factionChecker + "transact_SendDebt_" + FoWHelper.factionOrColorForButtonId(p2),
                Msg.of("transaction.button.sendDebt"),
                lang));
        if (p1.getCommodities() > 0 && !p1.hasAbility("military_industrial_complex")) {
            stuffToTransButtons.add(Buttons.green(
                    factionChecker + "transact_Comms_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.button.comms"),
                    lang));
        }

        if (!game.isFowMode()
                && (p1.getCommodities() > 0 || p2.getCommodities() > 0)
                && !p1.hasAbility("military_industrial_complex")
                && !p1.getAllianceMembers().contains(p2.getFaction())) {
            stuffToTransButtons.add(Buttons.gray(
                    factionChecker + "send_WashComms_" + FoWHelper.factionOrColorForButtonId(p2) + "_0",
                    Msg.of("transaction.button.washComms"),
                    lang));
        }
        if (!ButtonHelper.getPlayersShipOrders(p1).isEmpty()) {
            stuffToTransButtons.add(Buttons.gray(
                    factionChecker + "transact_shipOrders_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.extra.axis.button"),
                    lang));
        }
        if (ButtonHelper.getNumberOfStarCharts(p1) > 0) {
            stuffToTransButtons.add(Buttons.gray(
                    factionChecker + "transact_starCharts_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.extra.charts.button"),
                    lang));
        }
        if ((p1.hasAbility("arbiters")
                        || (!game.isFowMode() && p2.hasAbility("arbiters"))
                        || p1.hasTech("tf-guildships")
                        || (!game.isFowMode() && p2.hasTech("tf-guildships"))
                        || p1.hasUnlockedBreakthrough("morphabt")
                        || (!game.isFowMode() && p2.hasUnlockedBreakthrough("morphabt")))
                && p1.getAcCount() + getMetamorphicActionCardCount(game, p1) > 0) {
            stuffToTransButtons.add(Buttons.green(
                    factionChecker + "transact_ACs_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.button.actionCards"),
                    lang));
        }
        if (p1.hasAbility("fluid_transfer") && !p1.getHydromorphicCards().isEmpty()) {
            stuffToTransButtons.add(Buttons.green(
                    factionChecker + "transact_Hydromorphic_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.extra.cards.button"),
                    lang));
        }
        if (p1.getPnCount() > 0) {
            stuffToTransButtons.add(Buttons.green(
                    factionChecker + "transact_PNs_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.button.promissoryNotes"),
                    lang));
        }
        if (!p1.getFragments().isEmpty()) {
            stuffToTransButtons.add(Buttons.green(
                    factionChecker + "transact_Frags_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.button.fragments"),
                    lang));
        }
        if (!ButtonHelperFactionSpecific.getTradePlanetsWithHacanMechButtons(p1, p2, game)
                .isEmpty()) {
            stuffToTransButtons.add(Buttons.green(
                    factionChecker + "transact_Planets_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.button.planets"),
                    lang,
                    FactionEmojis.Hacan));
        }
        if (game.isAgeOfCommerceMode()) {
            stuffToTransButtons.add(Buttons.green(
                    factionChecker + "transact_Technology_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.button.technology"),
                    lang));
        }
        if (isEntanglementActive(game, p1, p2)) {
            if (!getEntanglementLeaders(p1, Constants.AGENT).isEmpty()) {
                stuffToTransButtons.add(Buttons.gray(
                        factionChecker + "transact_EntanglementAgent_" + FoWHelper.factionOrColorForButtonId(p2),
                        Msg.of("transaction.extra.agents.button"),
                        lang));
            }
            if (!getEntanglementLeaders(p1, Constants.COMMANDER).isEmpty()) {
                stuffToTransButtons.add(Buttons.gray(
                        factionChecker + "transact_EntanglementCommander_" + FoWHelper.factionOrColorForButtonId(p2),
                        Msg.of("transaction.extra.commanders.button"),
                        lang));
            }
            if (!getEntanglementTechs(p1).isEmpty()) {
                stuffToTransButtons.add(Buttons.gray(
                        factionChecker + "transact_EntanglementTechnology_" + FoWHelper.factionOrColorForButtonId(p2),
                        Msg.of("transaction.extra.faction.button"),
                        lang));
            }
        }
        if (!ButtonHelper.getTradePlanetsWithAlliancePartnerButtons(p1, p2, game)
                .isEmpty()) {
            stuffToTransButtons.add(Buttons.green(
                    factionChecker + "transact_AlliancePlanets_" + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.button.alliancePlanets"),
                    lang,
                    p2.fogSafeEmoji()));
        }
        if (game.getPhaseOfGame().toLowerCase().contains("agenda")
                && !"no".equalsIgnoreCase(ButtonHelper.playerHasDMZPlanet(p1, game))) {
            Button transact = Buttons.gray(
                    factionChecker + "resolveDMZTrade_" + ButtonHelper.playerHasDMZPlanet(p1, game) + "_"
                            + FoWHelper.factionOrColorForButtonId(p2),
                    Msg.of("transaction.button.dmz")
                            .with(
                                    "planet",
                                    Arg.raw(Mapper.getPlanet(ButtonHelper.playerHasDMZPlanet(p1, game))
                                            .getName())),
                    lang);
            stuffToTransButtons.add(transact);
        }
        return stuffToTransButtons;
    }

    private static void restoreBlackMarketStatus(Game game, String buttonID) {
        if (buttonID.contains("_BMD_")) {
            String prevBlackMarketFaction = buttonID.substring(buttonID.indexOf("_BMD_") + 5);
            Player bmdPlayer = game.getPlayerFromColorOrFaction(prevBlackMarketFaction);
            if (bmdPlayer != null) {
                MessageHelper.sendMessageToChannel(
                        bmdPlayer.getCardsInfoThread(), Msg.of("transaction.extra.blackMarket"), game);
                bmdPlayer.setStoredValue("bmd", "y");
            }
        }
    }

    private static int openOffer(Game game, Player offerer, Player receiver, String bmdSuffix) {
        int offerNumber = advanceOfferNumber(game, offerer, receiver);
        game.setStoredValue(pendingOfferKey(offerer, receiver), offerNumber + bmdSuffix);
        return offerNumber;
    }

    public static void closeOffer(Game game, Player offerer, Player receiver) {
        advanceOfferNumber(game, offerer, receiver);
        game.removeStoredValue(pendingOfferKey(offerer, receiver));
        BrokeredTransactionService.drop(game, offerer, receiver);
    }

    private static int advanceOfferNumber(Game game, Player offerer, Player receiver) {
        String key = offerNumberKey(offerer, receiver);
        String current = game.getStoredValue(key);
        int next = current.isEmpty() ? 1 : Integer.parseInt(current) + 1;
        game.setStoredValue(key, String.valueOf(next));
        return next;
    }

    private static void rescindSentOffer(Game game, Player offerer, Player receiver) {
        if (game.getStoredValue(offerNumberKey(offerer, receiver)).isEmpty()) return;
        boolean wasSent =
                !game.getStoredValue(pendingOfferKey(offerer, receiver)).isEmpty();
        withdrawOffer(game, offerer, receiver);
        if (wasSent) notifyOfferRescinded(offerer, receiver);
    }

    public static void withdrawOffer(Game game, Player offerer, Player receiver) {
        String pendingOffer = game.getStoredValue(pendingOfferKey(offerer, receiver));
        closeOffer(game, offerer, receiver);
        restoreBlackMarketStatus(game, pendingOffer);
    }

    private static void notifyOfferRescinded(Player offerer, Player receiver) {
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                receiver,
                withPlayer(Msg.of("transaction.rescind.received"), receiver, PlayerForm.REPRESENTATION)
                        .with("sender", Arg.raw(offerer.getRepresentation(false, false))));
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                offerer,
                withPlayer(Msg.of("transaction.rescind.sent"), offerer, PlayerForm.REPRESENTATION)
                        .with("target", Arg.raw(receiver.getRepresentation(false, false))));
    }

    private static boolean isClosedOffer(Game game, Player offerer, Player receiver, String buttonID) {
        return hasOfferNumber(buttonID)
                && !buttonID.split("_")[2].equals(game.getStoredValue(offerNumberKey(offerer, receiver)));
    }

    private static boolean hasOfferNumber(String buttonID) {
        String[] parts = buttonID.split("_");
        return parts.length > 2 && StringUtils.isNumeric(parts[2]);
    }

    private static String offerNumberKey(Player offerer, Player receiver) {
        return "offerFrom" + offerer.getFaction() + "To" + receiver.getFaction();
    }

    private static String pendingOfferKey(Player offerer, Player receiver) {
        return "pendingOfferFrom" + offerer.getFaction() + "To" + receiver.getFaction();
    }

    @ButtonHandler("rescindOffer_")
    public static void rescindOffer(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) return;
        if (!isClosedOffer(game, player, p2, buttonID)) {
            restoreBlackMarketStatus(game, buttonID);
            closeOffer(game, player, p2);
            notifyOfferRescinded(player, p2);
            player.clearTransactionItemsWithPlayer(p2);
            clearEntanglement(game, player, p2);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("rejectOffer_")
    public static void rejectOffer(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        Player p1 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p1 == null) return;
        if (!isClosedOffer(game, p1, player, buttonID)) {
            restoreBlackMarketStatus(game, buttonID);
            closeOffer(game, p1, player);
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    p1,
                    withPlayer(Msg.of("transaction.reject.notice"), p1, PlayerForm.REPRESENTATION)
                            .with("target", Arg.raw(player.getRepresentation(false, false))));
            clearEntanglement(game, p1, player);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("endTransaction_")
    public static void endTransaction(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.split("_");
        Player p1 = parts.length == 3 ? game.getPlayerFromColorOrFaction(parts[1]) : null;
        Player p2 = parts.length == 3 ? game.getPlayerFromColorOrFaction(parts[2]) : null;
        if (p1 == null || p2 == null || (player != p1 && player != p2)) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        Player opposing = player == p1 ? p2 : p1;
        rescindSentOffer(game, player, opposing);
        player.clearTransactionItemsWithPlayer(opposing);
        clearEntanglement(game, p1, p2);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("acceptOffer_")
    public static void acceptOffer(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Player p1 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p1 == null) return;

        if (isClosedOffer(game, p1, player, buttonID)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Msg.of("transaction.accept.oldOffer"), Lang.of(player), game);
            return;
        }
        if (BrokeredTransactionService.holdForBrokers(game, p1, player)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (game.isFowMode()) {
            boolean blackMarket = buttonID.contains(BLACK_MARKET_MARKER) && !game.isTwilightsFallMode();
            List<Shortfall> shortfalls = findUncoverableItems(p1, player, blackMarket);
            if (!shortfalls.isEmpty()) {
                refuseUncoverableOffer(game, p1, player, shortfalls);
                return;
            }
        }
        closeOffer(game, p1, player);
        acceptTransactionOffer(p1, player, game, event);
        ButtonHelper.deleteMessage(event);
    }

    private static void refuseUncoverableOffer(Game game, Player offerer, Player accepter, List<Shortfall> shortfalls) {
        SupportedLanguage accepterLang = Lang.of(accepter);
        List<String> accepterShort = describeShortfallsOf(accepter, shortfalls, accepterLang, game);
        boolean offererShort = shortfalls.stream().anyMatch(shortfall -> shortfall.sender() == offerer);
        Msg accepterMessage = withPlayer(Msg.of("transaction.refuse.accepter"), accepter, PlayerForm.UNFOGGED)
                .with("offerer", Arg.player(offerer, PlayerForm.REPRESENTATION_NO_PING))
                .with("cannotCover", accepterShort.isEmpty() ? "no" : "yes")
                .with("items", Arg.raw(String.join("\n- ", accepterShort)))
                .with("theirSide", offererShort ? "yes" : "no");
        MessageHelper.sendMessageToPlayerCardsInfoThread(accepter, accepterMessage);
        if (offererShort) {
            SupportedLanguage offererLang = Lang.of(offerer);
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    offerer,
                    withPlayer(Msg.of("transaction.refuse.offerer"), offerer, PlayerForm.UNFOGGED)
                            .with("accepter", Arg.player(accepter, PlayerForm.REPRESENTATION_NO_PING))
                            .with(
                                    "items",
                                    Arg.raw(String.join(
                                            "\n- ", describeShortfallsOf(offerer, shortfalls, offererLang, game)))));
        }
    }

    private static List<String> describeShortfallsOf(
            Player sender, List<Shortfall> shortfalls, SupportedLanguage lang, Game game) {
        return shortfalls.stream()
                .filter(shortfall -> shortfall.sender() == sender)
                .map(shortfall -> text(shortfall.description(), lang, game))
                .toList();
    }

    @ButtonHandler("finishTransaction_")
    public static void finishTransaction(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String player2Color = buttonID.split("_")[1];
        Player player2 = game.getPlayerFromColorOrFaction(player2Color);
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAbilities.pillageCheck(player2, game);
        CommanderUnlockCheckService.checkPlayer(player, "hacan");
        CommanderUnlockCheckService.checkPlayer(player2, "hacan");
        ButtonHelperFactionSpecific.checkViabilityTradeConvoys(game, player, player2);
        LieInWaitService.check(player, player2, game);
        if (player2 != null) clearEntanglement(game, player, player2);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("demandSomething_")
    public static void demandSomething(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String player2Color = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(player2Color);
        if (p2 != null) {
            SupportedLanguage lang = Lang.forCorrectChannel(p2);
            List<Button> buttons = getStuffToTransButtonsOld(game, p2, player, lang);
            Msg message = withPlayer(Msg.of("transaction.demand.notice"), p2, PlayerForm.UNFOGGED)
                    .with("sender", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING));
            MessageHelper.sendMessageToChannelWithButtons(p2.getCorrectChannel(), message, lang, game, buttons);
            ButtonHelper.deleteMessage(event);
        }
    }

    @ButtonHandler("transactWith_")
    @ButtonHandler("resetOffer_")
    public static void transactWith(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String faction = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        if (p2 != null) {
            if (!isClosedOffer(game, p2, player, buttonID)) {
                restoreBlackMarketStatus(game, buttonID);
                if (hasOfferNumber(buttonID)) {
                    closeOffer(game, p2, player);
                }
            }
            startTransaction(game, player, p2, event.getMessageChannel(), buttonID.startsWith("transactWith_"));
            ButtonHelper.deleteMessage(event);
        }
    }

    public static void startTransaction(
            Game game, Player player, Player p2, MessageChannel channel, boolean showTransactables) {
        rescindSentOffer(game, player, p2);
        player.clearTransactionItemsWithPlayer(p2);
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = getStuffToTransButtonsOld(game, player, p2, lang);
        if (useNewTransactionModel(game)) {
            buttons = getStuffToTransButtonsNew(game, player, player, p2);
            if (player.getUserSettings().isShowTransactables() && showTransactables) {
                BufferedImage image = TransactionGenerator.drawTransactableStuffImage(player, p2, player);
                FileUpload upload = ImageUploads.createFileUpload(image, "transactable_items");
                MessageHelper.sendFileUploadToChannel(channel, upload);
            }
        }
        Msg message = withPlayer(Msg.of("transaction.start.chooseWhat"), player, PlayerForm.UNFOGGED_NO_PING)
                .with("target", Arg.raw(p2.getRepresentation(false, false)));
        MessageHelper.sendMessageToChannelWithButtons(channel, message, lang, game, buttons);
        checkTransactionLegality(game, player, p2);
    }
}
