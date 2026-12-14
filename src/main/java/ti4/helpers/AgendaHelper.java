package ti4.helpers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.StringTokenizer;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import org.apache.commons.lang3.math.NumberUtils;
import org.jetbrains.annotations.NotNull;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.acd2.PublicOutrageAcd2ButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.acd2.SettlementsAcd2ButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.ExplorationRiderLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.TransitRiderLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.agenda.VoiceOfArvidHandler;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.TheodisiAgendaResolver;
import ti4.discord.interactions.buttons.handlers.explore.theodisi.LostLegciesExploreHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.KaltrimUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.brynfolk.BrynfolkPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirRootCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.xan.XanAbilityHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.WftvMonumentsHandler;
import ti4.discord.interactions.buttons.ids.ConstructionPlacementIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thirtyk.ThirtyKActionCardHooks;
import ti4.helpers.thirtyk.ThirtyKExploreHooks;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.image.card.BannerGenerator;
import ti4.json.JsonMapperManager;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.SecretObjectiveModel;
import ti4.model.UnitModel;
import ti4.model.metadata.AutoPingMetadataManager;
import ti4.service.abilities.MahactTokenService;
import ti4.service.actioncard.LieInWaitService;
import ti4.service.agenda.AgendaRevealNotesService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.emoji.SourceEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.fow.FowCommunicationThreadService;
import ti4.service.fow.GMService;
import ti4.service.fow.RiftSetModeService;
import ti4.service.game.MonumentsService;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.modules.homebrew.bluereverie.AtokeraAgent;
import ti4.service.objectives.CustomObjective;
import ti4.service.objectives.fog.FogSecretHooks;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.testbed.TestBedService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.DestroyUnitService;
import tools.jackson.core.type.TypeReference;

@UtilityClass
public final class AgendaHelper {
    private static final String AGENDA_START_VOTE_COUNTS = "agendaStartVoteCounts";
    private static final Set<String> EMERGENCY_SESSION_IDS =
            Set.of("absol_emergency1", "absol_emergency2", "absol_emergency3", "absol_emergency4");
    private static final Set<String> COVERT_LEGISLATION_IDS =
            Set.of("covert", "absol_covert", "baldrick_covert_legislation");

    private static void pingAboutDebt(Game game) {
        if (game.isHiddenAgendaMode() || !game.getStoredValue("executiveOrder").isEmpty()) {
            return;
        }
        for (Player player : game.getRealPlayers()) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player
                        || (player.getTg() + player.getCommodities()) < 0
                        || p2.hasAbility("data_recovery")
                        || p2.getDebtTokenCount(player.getColor()) < 1) {
                    continue;
                }
                String msg = text(
                        withPlayer(Msg.of("agenda.debt.reminder"), player, PlayerForm.REPRESENTATION)
                                .with("creditor", Arg.player(p2, PlayerForm.REPRESENTATION_NO_PING)),
                        player,
                        game);
                SupportedLanguage lang = lang(player);
                List<Button> buttons = new ArrayList<>();
                if (player.getCommodities() >= 1) {
                    buttons.add(Buttons.green(
                            "sendTGTo_" + p2.getFaction() + "_comm", Msg.of("agenda.debt.sendCommodity.button"), lang));
                }
                if (p2.getDebtTokenCount(player.getColor()) >= 3 && player.getCommodities() >= 3) {
                    buttons.add(Buttons.green(
                            "sendTGTo_" + p2.getFaction() + "_comm3",
                            Msg.of("agenda.debt.sendThreeCommodities.button"),
                            lang));
                }
                if (player.getTg() >= 1) {
                    buttons.add(Buttons.green(
                            "sendTGTo_" + p2.getFaction() + "_tg", Msg.of("agenda.debt.sendTradeGood.button"), lang));
                }
                if (p2.getDebtTokenCount(player.getColor()) >= 3 && player.getTg() >= 3) {
                    buttons.add(Buttons.green(
                            "sendTGTo_" + p2.getFaction() + "_tg3",
                            Msg.of("agenda.debt.sendThreeTradeGoods.button"),
                            lang));
                }
                buttons.add(Buttons.blue(
                        "sendTGTo_" + p2.getFaction() + "_debt_" + player.getFaction(),
                        Msg.of("agenda.debt.eraseOne.button"),
                        lang));
                if (p2.getDebtTokenCount(player.getColor()) >= 3) {
                    buttons.add(Buttons.blue(
                            "sendTGTo_" + p2.getFaction() + "_debt3_" + player.getFaction(),
                            Msg.of("agenda.debt.eraseThree.button"),
                            lang));
                }
                buttons.add(Buttons.DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
            }
        }
    }

    @ButtonHandler("sendTGTo_")
    public static void erase1DebtTo(Game game, String buttonID, ButtonInteractionEvent event, Player presser) {
        String[] parts = buttonID.split("_");
        Player p2 = game.getPlayerFromColorOrFaction(parts[1]);
        Player player = presser;
        if (parts.length > 3 && presser == p2) {
            Player debtor = game.getPlayerFromColorOrFaction(parts[3]);
            if (debtor != null) {
                player = debtor;
            }
        }
        String tgOrDebt = parts[2];
        int amount = tgOrDebt.endsWith("3") ? 3 : 1;
        tgOrDebt = tgOrDebt.replace("3", "");
        p2.clearDebt(player, amount);
        String msg = text(
                Msg.of("agenda.debt.cleared")
                        .with("amount", raw(amount))
                        .with("debtor", Arg.player(player, PlayerForm.REPRESENTATION))
                        .with("creditor", Arg.player(p2, PlayerForm.REPRESENTATION))
                        .with("remaining", raw(p2.getDebtTokenCount(player.getColor()))),
                player,
                game);
        if ("tg".equalsIgnoreCase(tgOrDebt)) {
            player.setTg(player.getTg() - amount);
            p2.setTg(p2.getTg() + amount);
            msg = text(debtPaymentSent("agenda.debt.sentTradeGoods", player, p2, amount), player, game) + "\n" + msg;
            ButtonHelperAbilities.pillageCheck(p2, game);
            ButtonHelperAbilities.pillageCheck(player, game);
        } else if ("comm".equalsIgnoreCase(tgOrDebt)) {
            player.setCommodities(player.getCommodities() - amount);
            p2.setTg(p2.getTg() + amount);
            msg = text(debtPaymentSent("agenda.debt.sentCommodities", player, p2, amount), player, game) + "\n" + msg;
            ButtonHelperAbilities.pillageCheck(p2, game);
            ButtonHelperAbilities.pillageCheck(player, game);
        }
        if ("tg".equalsIgnoreCase(tgOrDebt) || "comm".equalsIgnoreCase(tgOrDebt)) {
            LieInWaitService.check(player, p2, game);
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        if (p2.getDebtTokenCount(player.getColor()) < 1) {
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    static Msg debtPaymentSent(String key, Player sender, Player receiver, int amount) {
        return Msg.of(key)
                .with("sender", Arg.player(sender, PlayerForm.REPRESENTATION_NO_PING))
                .with("count", Arg.count(amount))
                .with("receiver", Arg.player(receiver, PlayerForm.REPRESENTATION_NO_PING));
    }

    static Msg chooseToVoteButton(String name) {
        return Msg.of("agenda.vote.chooseToVote.button").with("name", raw(name));
    }

    public static Msg chooseToAbstainButton(String name, boolean futureSight, boolean titleCase) {
        return Msg.of("agenda.vote.chooseToAbstain.button")
                .with("name", raw(name))
                .with("futureSight", futureSight ? "yes" : "no")
                .with("titleCase", titleCase ? "yes" : "no");
    }

    static Msg forceAbstainButton(boolean titleCase) {
        return Msg.of("agenda.vote.forceAbstain.button").with("titleCase", titleCase ? "yes" : "no");
    }

    private static void exhaustPlanetsForVotingVersion2(
            String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String outcome = buttonID.substring(buttonID.indexOf('_') + 1);
        String formattedOutcome = getAgendaOutcomeName(game, outcome, true);
        String voteMessage = text(
                Msg.of("agenda.vote.choseOutcome")
                        .with("outcome", raw(formattedOutcome))
                        .with("bold", game.getCurrentAgendaInfo().contains("Elect Strategy Card") ? "yes" : "no"),
                player,
                game);
        game.setLatestOutcomeVotedFor(outcome);
        game.setStoredValue("latestOutcomeVotedFor" + player.getFaction(), outcome);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                AgendaSummaryHelper.getSummaryOfVotes(game, true) + "\n\n" + voteMessage,
                getPlanetButtonsVersion2(event, player, game));
        ButtonHelper.deleteMessage(event);
    }

    private static void checkForAssigningGeneticRecombination(Game game) {
        for (Player player : game.getRealPlayers()) {
            game.setStoredValue("Genetic Recombination " + player.getFaction(), "");
            if (player.hasTechReady("gr")) {
                String msg = text(
                        withPlayer(Msg.of("agenda.geneticRecombination.preassign"), player, PlayerForm.REPRESENTATION),
                        player,
                        game);
                List<Button> buttons2 = new ArrayList<>();
                for (Player p2 : game.getRealPlayers()) {
                    if (p2 == player) {
                        continue;
                    }
                    if (!game.isFowMode()) {
                        buttons2.add(Buttons.gray(
                                "resolvePreassignment_Genetic Recombination " + player.getFaction() + "_"
                                        + p2.getFaction(),
                                p2.getFaction()));
                    } else {
                        buttons2.add(Buttons.gray(
                                "resolvePreassignment_Genetic Recombination " + player.getFaction() + "_"
                                        + p2.getFaction(),
                                p2.getColor()));
                    }
                }
                buttons2.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons2);
            }
        }
    }

    public static List<Player> getPlayersWhoNeedToPreVoted(Game game) {
        List<Player> players = new ArrayList<>();
        for (Player player : game.getRealPlayers()) {
            int[] voteInfo = getVoteTotal(player, game);
            if (voteInfo[0] < 1) {
                continue;
            }
            if (!player.hasAbility("zeal") && player.isSpeaker() && game.isOmegaPhaseMode()) {
                continue;
            }
            if (game.isHiddenAgendaMode()
                    && game.getStoredValue("Abstain On Agenda").contains(player.getFaction())) {
                continue;
            }
            if (game.getStoredValue("preVoting" + player.getFaction()).isEmpty()
                    || "0".equalsIgnoreCase(game.getStoredValue("preVoting" + player.getFaction()))) {
                players.add(player);
            }
        }
        return players;
    }

    @ButtonHandler("resolveAgendaVote_")
    private static void resolvingAnAgendaVote(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        resolvingAnAgendaVote(buttonID, event, game, player, AgendaEvents.VOTE);
    }

    private static void resolvingAnAgendaVote(
            String buttonID, ButtonInteractionEvent event, Game game, Player player, String voteSource) {
        boolean resolveTime = false;
        String winner = "";
        String votes = buttonID.substring(buttonID.lastIndexOf('_') + 1);
        MessageChannel channel;

        boolean playerPrevotesIsEmpty =
                game.getStoredValue("preVoting" + player.getFaction()).isEmpty();
        boolean agendaWaitingPhase = "agendaWaiting".equalsIgnoreCase(game.getPhaseOfGame());
        boolean playerIsPrevoting = !playerPrevotesIsEmpty && game.getActivePlayer() != player;
        if (playerIsPrevoting || agendaWaitingPhase) {
            if ("0".equalsIgnoreCase(votes)) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(), text(Msg.of("agenda.preVote.zero"), player, game));
                return;
            }
            ButtonHelper.deleteMessage(event);
            game.setStoredValue("preVoting" + player.getFaction(), votes);
            List<Button> buttonsPV = new ArrayList<>();
            buttonsPV.add(Buttons.red("erasePreVote", Msg.of("agenda.preVote.erase.button"), lang(player)));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(), text(Msg.of("agenda.preVote.stored"), player, game), buttonsPV);
            if (game.isOmegaPhaseMode() || game.isHiddenAgendaMode()) {
                if (player.hasAbility("zeal")) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            text(
                                    Msg.of("agenda.preVote.zeal")
                                            .with(
                                                    "votes",
                                                    raw(Helper.buildSpentThingsMessageForVoting(player, game, false))),
                                    player,
                                    game));
                }
                if ("Yes".equalsIgnoreCase(game.getStoredValue("aftersResolved"))) {
                    if (getPlayersWhoNeedToPreVoted(game).isEmpty()) {
                        startTheVoting(game);
                    } else {
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                text(
                                        Msg.of("agenda.preVote.waiting")
                                                .with(
                                                        "count",
                                                        Arg.count(getPlayersWhoNeedToPreVoted(game)
                                                                .size())),
                                        player,
                                        game));
                    }
                }
            }
            return;
        } else {
            game.setStoredValue("preVoting" + player.getFaction(), "");
        }
        if (!buttonID.contains("outcomeTie*")) {
            if ("0".equalsIgnoreCase(votes)) {
                String pfaction2 = player.getFaction();
                if (pfaction2 != null) {
                    player.resetSpentThings();
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            text(
                                    withPlayer(Msg.of("agenda.vote.abstained"), player, PlayerForm.REPRESENTATION),
                                    player,
                                    game));
                    ButtonHelper.deleteMessage(event);
                }
            } else {
                String identifier;
                winner = game.getStoredValue("latestOutcomeVotedFor" + player.getFaction());
                if (game.isFowMode()) {
                    identifier = player.getColor();
                } else {
                    identifier = player.getFaction();
                }
                Map<String, String> outcomes = game.getCurrentAgendaVotes();
                String existingData = outcomes.getOrDefault(winner, "empty");
                int numV = Integer.parseInt(votes);
                int numVOrig = Integer.parseInt(Helper.buildSpentThingsMessageForVoting(player, game, true));
                if (numV > numVOrig) {
                    player.addSpentThing("specialVotes_" + (numV - numVOrig));
                }
                if ((game.getLaws() == null
                                || (!game.getLaws().containsKey("rep_govt")
                                                && !game.getLaws().containsKey("absol_government")
                                        || !game.getStoredValue("executiveOrder")
                                                .isEmpty()))
                        && (player.ownsPromissoryNote("blood_pact")
                                || player.getPromissoryNotesInPlayArea().contains("blood_pact"))) {
                    for (Player p2 : getWinningVoters(winner, game)) {
                        if (p2 == player) {
                            continue;
                        }
                        if (p2.ownsPromissoryNote("blood_pact")
                                || p2.getPromissoryNotesInPlayArea().contains("blood_pact")) {
                            player.addSpentThing("bloodPact_" + 4);
                            votes = (Integer.parseInt(votes) + 4) + "";
                            break;
                        }
                    }
                }
                if ((game.getLaws() == null
                                || (!game.getLaws().containsKey("rep_govt")
                                        && !game.getLaws().containsKey("absol_government")))
                        && (player.ownsPromissoryNote("sigma_blood_pact")
                                || player.getPromissoryNotesInPlayArea().contains("sigma_blood_pact"))) {
                    List<Player> winnners = new ArrayList<>();
                    for (Entry<String, String> entry : outcomes.entrySet()) {
                        if (entry.getKey().equalsIgnoreCase(winner)) {
                            StringTokenizer vote_info = new StringTokenizer(entry.getValue(), ";");

                            while (vote_info.hasMoreTokens()) {
                                String specificVote = vote_info.nextToken();
                                String faction = specificVote.substring(0, specificVote.indexOf('_'));
                                Player p = game.getPlayerFromColorOrFaction(faction.toLowerCase());
                                if (p != null && !winnners.contains(p)) {
                                    winnners.add(p);
                                }
                            }
                        }
                    }
                    for (Player p2 : winnners) {
                        if (p2 == player) {
                            continue;
                        }
                        if (p2.ownsPromissoryNote("sigma_blood_pact")
                                || p2.getPromissoryNotesInPlayArea().contains("sigma_blood_pact")) {
                            player.addSpentThing("bloodPact_" + 6);
                            votes = (Integer.parseInt(votes) + 6) + "";
                            break;
                        }
                    }
                }
                if ("empty".equalsIgnoreCase(existingData)) {
                    existingData = identifier + "_" + votes;
                } else {
                    existingData += ";" + identifier + "_" + votes;
                }
                game.setCurrentAgendaVote(winner, existingData);
                if (!game.isHiddenAgendaMode()) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(), Helper.buildSpentThingsMessageForVoting(player, game, false));
                }
            }
            AgendaEvents.voteCast(game, player, winner, votes, voteSource);
            AtokeraAgent.clearVotes(player, game);

            if (!game.isFowMode()) {
                Button eraseAndReVote = Buttons.ERASE_MY_VOTE;
                String revoteMsg = text(Msg.of("agenda.vote.revote"), player, game);
                MessageHelper.sendMessageToChannelWithButton(player.getCardsInfoThread(), revoteMsg, eraseAndReVote);
            }
            Player nextInLine = getNextInLine(player, getVotingOrder(game), game);

            int[] voteInfo = getVoteTotal(nextInLine, game);
            boolean willPrevote =
                    !game.getStoredValue("preVoting" + nextInLine.getFaction()).isEmpty()
                            && !"0".equalsIgnoreCase(game.getStoredValue("preVoting" + nextInLine.getFaction()))
                            && voteInfo[0] > 0;
            while ((voteInfo[0] < 1 && !nextInLine.getColor().equalsIgnoreCase(player.getColor()))
                    || game.getStoredValue("Abstain On Agenda").contains(nextInLine.getFaction())
                    || willPrevote) {
                String skippedMessage = text(
                        withPlayer(Msg.of("agenda.vote.skipped.cannotVote"), nextInLine, PlayerForm.UNFOGGED_NO_PING),
                        nextInLine,
                        game);
                String skipSource = skippedVoterSource(game, nextInLine);
                boolean presetAbstention =
                        game.getStoredValue("Abstain On Agenda").contains(nextInLine.getFaction());
                boolean abstentionHeld =
                        presetAbstention && ButtonHelperFactionSpecific.checkForGeneticRecombination(nextInLine, game);
                if (abstentionHeld) skipSource = AgendaEvents.GENETIC_RECOMBINATION;
                if (presetAbstention && !abstentionHeld) {
                    skipSource = AgendaEvents.PRESET_ABSTENTION;
                    CryypterHelper.checkForMentakEnvoy(nextInLine, game);
                    skippedMessage = text(
                            withPlayer(Msg.of("agenda.vote.skipped.presetAbstention"), nextInLine, PlayerForm.UNFOGGED),
                            nextInLine,
                            game);
                    game.setStoredValue(
                            "Abstain On Agenda",
                            game.getStoredValue("Abstain On Agenda").replace(nextInLine.getFaction(), ""));
                    nextInLine.resetSpentThings();
                }
                boolean prevoteHeld =
                        willPrevote && ButtonHelperFactionSpecific.checkForGeneticRecombination(nextInLine, game);
                if (prevoteHeld) skipSource = AgendaEvents.GENETIC_RECOMBINATION;
                if (willPrevote && !prevoteHeld) {
                    skippedMessage = text(
                            withPlayer(Msg.of("agenda.vote.skipped.preVote"), nextInLine, PlayerForm.UNFOGGED),
                            nextInLine,
                            game);
                    votes = game.getStoredValue("preVoting" + nextInLine.getFaction());
                    game.setStoredValue("preVoting" + nextInLine.getFaction(), "");
                    for (String thing : nextInLine.getSpentThingsThisWindow()) {
                        if (thing.contains("tg_") || thing.contains("infantry_")) {
                            continue;
                        }
                        exhaustForVotes(event, nextInLine, game, "exhaustForVotes_" + thing, true);
                    }
                    if (game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                nextInLine.getPrivateChannel(),
                                AgendaSummaryHelper.getSummaryOfVotes(game, true) + "\n ");
                    }
                    CryypterHelper.checkForMentakEnvoy(nextInLine, game);
                    if (!game.isHiddenAgendaMode()) {
                        MessageHelper.sendMessageToChannel(nextInLine.getCorrectChannel(), skippedMessage);
                    }
                    resolvingAnAgendaVote("resolveAgendaVote_" + votes, event, game, nextInLine);
                    return;
                }
                AgendaEvents.voteCast(game, nextInLine, null, "0", skipSource);
                if (game.isFowMode()) {
                    MessageHelper.sendMessageToChannel(
                            nextInLine.getPrivateChannel(), AgendaSummaryHelper.getSummaryOfVotes(game, true) + "\n ");
                    MessageHelper.sendPrivateMessageToPlayer(nextInLine, game, skippedMessage);
                } else {
                    MessageHelper.sendMessageToChannel(nextInLine.getCorrectChannel(), skippedMessage);
                }
                player = nextInLine;
                nextInLine = getNextInLine(nextInLine, getVotingOrder(game), game);

                voteInfo = getVoteTotal(nextInLine, game);
                willPrevote = !game.getStoredValue("preVoting" + nextInLine.getFaction())
                                .isEmpty()
                        && !"0".equalsIgnoreCase(game.getStoredValue("preVoting" + nextInLine.getFaction()))
                        && voteInfo[0] > 0;
            }

            if (!nextInLine.getColor().equalsIgnoreCase(player.getColor())) {
                String upToVote = text(
                        withPlayer(Msg.of("agenda.vote.upToVote"), nextInLine, PlayerForm.UNFOGGED), nextInLine, game);
                String pFaction = nextInLine.getFlexibleDisplayName();
                String factionChecker = "FFCC_" + nextInLine.getFaction() + "_";
                SupportedLanguage nextLang = lang(nextInLine);
                Button Vote = Buttons.blue(factionChecker + "vote", chooseToVoteButton(pFaction), nextLang);
                boolean futureSight = nextInLine.hasAbility("future_sight")
                        && game.getStoredValue("executiveOrder").isEmpty();
                Button Abstain = Buttons.red(
                        factionChecker + "resolveAgendaVote_0",
                        chooseToAbstainButton(pFaction, futureSight, false),
                        nextLang);
                Button forcedAbstain = Buttons.gray(
                        "forceAbstainForPlayer_" + nextInLine.getFaction(), forceAbstainButton(false), nextLang);
                game.updateActivePlayer(nextInLine);
                game.setStoredValue("preVoting" + nextInLine.getFaction(), "");
                List<Button> buttons = List.of(Vote, Abstain, forcedAbstain);
                if (game.isFowMode()) {
                    if (nextInLine.getPrivateChannel() != null) {
                        MessageHelper.sendMessageToChannel(
                                nextInLine.getPrivateChannel(),
                                AgendaSummaryHelper.getSummaryOfVotes(game, true) + "\n ");
                        MessageHelper.sendMessageToChannelWithButtons(
                                nextInLine.getPrivateChannel(),
                                "\n " + upToVote + ownVoteTotalLine(game, nextInLine),
                                buttons);
                        player.getCorrectChannel()
                                .sendMessage(text(Msg.of("agenda.vote.notifiedNext"), player, game))
                                .queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                } else {
                    String message = AgendaSummaryHelper.getSummaryOfVotes(game, true) + "\n \n " + upToVote;
                    MessageHelper.sendMessageToChannelWithButtons(nextInLine.getCorrectChannel(), message, buttons);
                }
                ButtonHelperFactionSpecific.checkForGeneticRecombination(nextInLine, game);
                CryypterHelper.checkForMentakEnvoy(nextInLine, game);
            } else {
                winner = getWinner(game);
                if (!"".equalsIgnoreCase(winner) && !winner.contains("*")) {
                    resolveTime = true;
                } else {
                    Player speaker;
                    if (game.getPlayer(game.getSpeakerUserID()) != null) {
                        speaker = game.getPlayers().get(game.getSpeakerUserID());
                    } else {
                        speaker = game.getRealPlayers().getFirst();
                    }
                    List<Button> tiedWinners = new ArrayList<>();
                    if (!"".equalsIgnoreCase(winner)) {
                        StringTokenizer winnerInfo = new StringTokenizer(winner, "*");
                        while (winnerInfo.hasMoreTokens()) {
                            String tiedWinner = winnerInfo.nextToken();
                            Button button = Buttons.blue(
                                    speaker.factionButtonChecker() + "resolveAgendaVote_outcomeTie* " + tiedWinner,
                                    getAgendaOutcomeName(game, tiedWinner, true));
                            tiedWinners.add(button);
                        }
                    } else {
                        tiedWinners = AgendaRiderHelper.getAgendaButtons(null, game, "resolveAgendaVote_outcomeTie*");
                    }
                    if (!tiedWinners.isEmpty()) {
                        channel = speaker.getCorrectChannel();
                        MessageHelper.sendMessageToChannelWithButtons(
                                channel,
                                text(
                                        withPlayer(Msg.of("agenda.vote.tied"), speaker, PlayerForm.UNFOGGED),
                                        speaker,
                                        game),
                                tiedWinners);
                        game.updateActivePlayer(speaker);
                    }
                }
            }
        } else {
            resolveTime = true;
            winner = buttonID.substring(buttonID.lastIndexOf('*') + 2);
            // getAgendaOutcomeName renders the readable name; the raw id was both ugly and, for a planet
            // outcome in fog, published before resolution.
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(),
                    text(
                            Msg.of("agenda.vote.tieBroken")
                                    .with("outcome", raw(getAgendaOutcomeName(game, winner, true))),
                            game));
            FogSecretHooks.onSpeakerBrokeTie(game);
        }
        if (resolveTime) {
            resolveTime(game, winner);
        }
        if (!"0".equalsIgnoreCase(votes) && event != null) {
            ButtonHelper.deleteMessage(event);
        }
    }

    public static void resolveTime(Game game, String winner) {
        if (winner == null) {
            winner = getWinner(game);
        }
        if (!game.isHiddenAgendaMode()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(), AgendaSummaryHelper.getSummaryOfVotes(game, true) + "\n \n");
        } else {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    AgendaSummaryHelper.getSummaryOfVotes(game, true, false, true) + "\n \n");
            MessageHelper.sendMessageToChannel(
                    game.getSpeaker().getCardsInfoThread(),
                    AgendaSummaryHelper.getSummaryOfVotes(game, true) + "\n \n");
        }
        GMService.logActivity(game, AgendaSummaryHelper.getSummaryOfVotes(game, true, true, false), false);
        game.setPhaseOfGame("agendaEnd");
        game.removeStoredValue(AGENDA_START_VOTE_COUNTS);
        game.setActivePlayerID(null);
        StringBuilder message = new StringBuilder();
        String formattedWinner = getAgendaOutcomeName(game, winner, true);
        if (game.getCurrentAgendaInfo().contains("Elect Strategy Card")) {
            formattedWinner = "**" + formattedWinner + "**";
        }
        message.append(text(
                        Msg.of("agenda.resolve.currentWinner")
                                .with("ping", raw(game.getPing()))
                                .with("outcome", raw(formattedWinner)),
                        game))
                .append("\n");
        if (!game.isAcd2()) {
            handleShenanigans(game, winner);
            message.append(text(Msg.of("agenda.resolve.confirmAfterShenanigans"), game));
        }
        Player filibusterPlayer = game.getRealPlayers().stream()
                .filter(player ->
                        VeylorLeadersHandler.isVeylorAgendaPhase(game) && player.hasReadyBreakthrough("veylorbt"))
                .findFirst()
                .orElse(null);
        Player veiledNetworkingPlayer = XinTechHandler.getVeiledNetworkingSteelPlayer(game, winner);
        if (filibusterPlayer != null) {
            message.append('\n')
                    .append(
                            game.isFowMode()
                                    ? Texts.getBean().render(Msg.of("agenda.extra.before"), Lang.of(game), game)
                                    : filibusterPlayer.getRepresentationNoPing() + " "
                                            + Texts.getBean()
                                                    .render(Msg.of("agenda.extra.filibuster"), Lang.of(game), game));
        }
        if (veiledNetworkingPlayer != null) {
            message.append('\n')
                    .append(
                            game.isFowMode()
                                    ? Texts.getBean().render(Msg.of("agenda.extra.cancel"), Lang.of(game), game)
                                    : veiledNetworkingPlayer.getRepresentationNoPing() + " "
                                            + Texts.getBean()
                                                    .render(Msg.of("agenda.extra.veiled"), Lang.of(game), game));
        }
        if (filibusterPlayer != null && veiledNetworkingPlayer != null) {
            message.append('\n').append(text(Msg.of("agenda.resolve.speakerOrderReminder"), game));
        }
        List<Button> resolutions = getAgendaResolutionButtons(game, winner, true, true);
        MessageHelper.sendMessageToChannelWithButtons(game.getMainGameChannel(), message.toString(), resolutions);
    }

    public static List<Button> getAgendaResolutionButtons(
            Game game, String winner, boolean includeFilibuster, boolean includeVeiledNetworking) {
        List<Button> resolutions = new ArrayList<>();
        Player filibusterPlayer = includeFilibuster
                ? game.getRealPlayers().stream()
                        .filter(player -> VeylorLeadersHandler.isVeylorAgendaPhase(game)
                                && player.hasReadyBreakthrough("veylorbt"))
                        .findFirst()
                        .orElse(null)
                : null;
        Player veiledNetworkingPlayer =
                includeVeiledNetworking ? XinTechHandler.getVeiledNetworkingSteelPlayer(game, winner) : null;
        if (filibusterPlayer != null) {
            resolutions.add(VeylorBreakthroughHandler.offerFilibusterButton(filibusterPlayer, game));
            resolutions.add(VeylorBreakthroughHandler.offerDeclineFilibusterButton(
                    filibusterPlayer, winner, veiledNetworkingPlayer != null));
        }
        if (veiledNetworkingPlayer != null) {
            resolutions.add(XinTechHandler.getVeiledNetworkingSteelButton(veiledNetworkingPlayer, winner));
            resolutions.add(XinTechHandler.getDeclineVeiledNetworkingSteelButton(
                    veiledNetworkingPlayer, winner, filibusterPlayer != null));
        }
        if (resolutions.isEmpty()) {
            SupportedLanguage lang = Lang.of(game);
            resolutions.add(Buttons.blue(
                    "agendaResolution_" + winner, Msg.of("agenda.resolve.withCurrentWinner.button"), lang));
            resolutions.add(Buttons.red("autoresolve_manual", Msg.of("agenda.resolve.manually.button"), lang));
        }
        return resolutions;
    }

    public static boolean isDeadlyPlotPlayable(Game game) {
        return !game.isACInDiscard("Deadly Plot") && !isAgendaResolvingOutsideAgendaPhase(game);
    }

    public static boolean isAgendaResolvingOutsideAgendaPhase(Game game) {
        return !game.getStoredValue("executiveOrder").isEmpty();
    }

    private static void handleShenanigans(Game game, String winner) {
        List<Player> losers = getLosers(winner, game);
        boolean shenanigans = false;
        if (game.islandMode()) return;

        boolean deadlyPlotPlayable = isDeadlyPlotPlayable(game);
        if ((!game.isACInDiscard("Bribery") || deadlyPlotPlayable) && (!losers.isEmpty() || game.isAbsolMode())) {
            SupportedLanguage lang = Lang.of(game);
            StringBuilder message = new StringBuilder(text(Msg.of("agenda.shenanigans.hold"), game)).append("\n");
            Button noDeadly =
                    Buttons.blue("generic_button_id_1", Msg.of("agenda.shenanigans.noDeadlyPlot.button"), lang);
            Button noBribery = Buttons.blue("generic_button_id_2", Msg.of("agenda.shenanigans.noBribery.button"), lang);
            List<Button> deadlyActionRow = deadlyPlotPlayable ? List.of(noBribery, noDeadly) : List.of(noBribery);
            if (!deadlyPlotPlayable) {
                message.append(text(Msg.of("agenda.shenanigans.confirmBribery"), game));
            } else if (!game.isFowMode()) {
                if (!game.isACInDiscard("Deadly Plot")) {
                    message.append(text(
                                    Msg.of("agenda.shenanigans.deadlyPlotPlayers")
                                            .with("count", raw(losers.size()))
                                            .with("acEmoji", raw(CardEmojis.ActionCard)),
                                    game))
                            .append("\n");
                }
                for (Player loser : losers) {
                    message.append("> ")
                            .append(loser.getRepresentationUnfogged())
                            .append('\n');
                }
                message.append(text(Msg.of("agenda.shenanigans.confirmBriberyOrDeadlyPlot"), game));
            } else {
                message.append(text(
                                Msg.of("agenda.shenanigans.deadlyPlotPlayersFog")
                                        .with("count", Arg.count(losers.size())),
                                game))
                        .append("\n");
                MessageHelper.privatelyPingPlayerList(
                        losers, game, text(Msg.of("agenda.shenanigans.confirmDeadlyPlot"), game));
            }
            MessageHelper.sendMessageToChannelWithPersistentReacts(
                    game.getMainGameChannel(),
                    message.toString(),
                    game,
                    deadlyActionRow,
                    GameMessageType.AGENDA_DEADLY_PLOT);
            shenanigans = true;
        } else {
            String message = text(
                    Msg.of(
                            (game.isACInDiscard("Bribery") && game.isACInDiscard("Deadly Plot"))
                                    ? "agenda.shenanigans.briberyAndDeadlyPlotDiscarded"
                                    : "agenda.shenanigans.noBriberyOrDeadlyPlot"),
                    game);
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message);
        }

        // Confounding & Confusing Legal Text
        if (game.getCurrentAgendaInfo().contains("Elect Player")) {
            if (!game.isACInDiscard("Confounding") || !game.isACInDiscard("Confusing")) {
                SupportedLanguage lang = Lang.of(game);
                String message = text(Msg.of("agenda.shenanigans.confirmNoLegalTexts"), game);
                Button noConfounding = Buttons.blue(
                        "generic_button_id_3", Msg.of("agenda.shenanigans.refuseConfounding.button"), lang);
                Button noConfusing =
                        Buttons.blue("genericReact4", Msg.of("agenda.shenanigans.refuseConfusing.button"), lang);
                List<Button> buttons = List.of(noConfounding, noConfusing);
                MessageHelper.sendMessageToChannelWithPersistentReacts(
                        game.getMainGameChannel(),
                        message,
                        game,
                        buttons,
                        GameMessageType.AGENDA_CONFOUNDING_CONFUSING_LEGAL_TEXT);
                shenanigans = true;
            } else {
                String message = text(Msg.of("agenda.shenanigans.legalTextsDiscarded"), game) + "\n"
                        + text(Msg.of("agenda.shenanigans.none"), game);
                MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message);
            }
        }

        if (!shenanigans) {
            String message = text(Msg.of("agenda.shenanigans.none"), game);
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message);
        }
    }

    private static List<Button> getVoteButtonsVersion2(int minVote, int voteTotal, SupportedLanguage lang) {
        List<Button> voteButtons = new ArrayList<>();
        if (minVote < 0) {
            minVote = 0;
        }
        for (int x = minVote; x < voteTotal + 1; x++) {
            Button button = Buttons.gray("resolveAgendaVote_" + x, String.valueOf(x));
            voteButtons.add(button);
        }
        Button button = Buttons.red("distinguished_" + voteTotal, Msg.of("agenda.vote.increaseVotes.button"), lang);
        voteButtons.add(button);
        return voteButtons;
    }

    public static void startTheVoting(Game game) {
        game.setPhaseOfGame("agendaVoting");
        if (!game.getStoredValue("CommFormPreset").isEmpty()) {
            autoResolve(
                    null,
                    game.getPlayerFromColorOrFaction(game.getStoredValue("CommFormPreset")),
                    "autoresolve_manualcommittee",
                    game);
            game.removeStoredValue("CommFormPreset");
            return;
        }
        if (game.getCurrentAgendaInfo() != null) {
            Player nextInLine = null;
            try {
                nextInLine = getNextInLine(null, getVotingOrder(game), game);
            } catch (Exception e) {
                BotLogger.error(new LogOrigin(game), "Could not find next in line", e);
            }
            if (nextInLine == null) {
                BotLogger.warning(new LogOrigin(game), "`startTheVoting` is **null**");
                return;
            }
            int[] voteInfo = getVoteTotal(nextInLine, game);
            int counter = 0;
            boolean willPrevote =
                    !game.getStoredValue("preVoting" + nextInLine.getFaction()).isEmpty()
                            && !"0".equalsIgnoreCase(game.getStoredValue("preVoting" + nextInLine.getFaction()));
            while ((voteInfo[0] < 1
                            || game.getStoredValue("Abstain On Agenda").contains(nextInLine.getFaction())
                            || willPrevote)
                    && counter < game.getRealPlayers().size()) {
                String skippedMessage = text(
                        withPlayer(
                                Msg.of("agenda.vote.skipped.botThinksCannotVote"),
                                nextInLine,
                                PlayerForm.UNFOGGED_NO_PING),
                        nextInLine,
                        game);
                String skipSource = skippedVoterSource(game, nextInLine);
                boolean presetAbstention =
                        game.getStoredValue("Abstain On Agenda").contains(nextInLine.getFaction());
                boolean abstentionHeld =
                        presetAbstention && ButtonHelperFactionSpecific.checkForGeneticRecombination(nextInLine, game);
                if (abstentionHeld) skipSource = AgendaEvents.GENETIC_RECOMBINATION;
                if (presetAbstention && !abstentionHeld) {
                    skipSource = AgendaEvents.PRESET_ABSTENTION;
                    skippedMessage = text(
                            withPlayer(Msg.of("agenda.vote.skipped.presetAbstention"), nextInLine, PlayerForm.UNFOGGED),
                            nextInLine,
                            game);
                    game.setStoredValue(
                            "Abstain On Agenda",
                            game.getStoredValue("Abstain On Agenda").replace(nextInLine.getFaction(), ""));
                    nextInLine.resetSpentThings();
                }
                boolean prevoteHeld =
                        willPrevote && ButtonHelperFactionSpecific.checkForGeneticRecombination(nextInLine, game);
                if (prevoteHeld) skipSource = AgendaEvents.GENETIC_RECOMBINATION;
                if (willPrevote && !prevoteHeld) {
                    skippedMessage = text(
                            withPlayer(Msg.of("agenda.vote.skipped.preVote"), nextInLine, PlayerForm.UNFOGGED),
                            nextInLine,
                            game);
                    String votes = game.getStoredValue("preVoting" + nextInLine.getFaction());
                    game.setStoredValue("preVoting" + nextInLine.getFaction(), "");
                    for (String thing : nextInLine.getSpentThingsThisWindow()) {
                        if (thing.contains("tg_") || thing.contains("infantry_")) {
                            continue;
                        }
                        exhaustForVotes(null, nextInLine, game, "exhaustForVotes_" + thing, true);
                    }
                    MessageHelper.sendMessageToChannel(nextInLine.getCorrectChannel(), skippedMessage);
                    resolvingAnAgendaVote("resolveAgendaVote_" + votes, null, game, nextInLine);
                    return;
                }
                AgendaEvents.voteCast(game, nextInLine, null, "0", skipSource);
                if (game.isFowMode()) {
                    MessageHelper.sendPrivateMessageToPlayer(nextInLine, game, skippedMessage);
                } else {
                    MessageHelper.sendMessageToChannel(nextInLine.getCorrectChannel(), skippedMessage);
                }
                nextInLine = getNextInLine(nextInLine, getVotingOrder(game), game);
                voteInfo = getVoteTotal(nextInLine, game);
                willPrevote = !game.getStoredValue("preVoting" + nextInLine.getFaction())
                                .isEmpty()
                        && !"0".equalsIgnoreCase(game.getStoredValue("preVoting" + nextInLine.getFaction()));
                counter += 1;
            }

            String message = AgendaSummaryHelper.getSummaryOfVotes(game, true) + "\n"
                    + text(
                            withPlayer(Msg.of("agenda.vote.upToVote"), nextInLine, PlayerForm.UNFOGGED),
                            nextInLine,
                            game);
            String pFaction = StringUtils.capitalize(nextInLine.getFaction());
            String factionChecker = "FFCC_" + nextInLine.getFaction() + "_";
            SupportedLanguage nextLang = lang(nextInLine);
            Button vote = Buttons.blue(factionChecker + "vote", chooseToVoteButton(pFaction), nextLang);
            boolean futureSight = nextInLine.hasAbility("future_sight")
                    && game.getStoredValue("executiveOrder").isEmpty();
            Button abstain = Buttons.red(
                    factionChecker + "resolveAgendaVote_0",
                    chooseToAbstainButton(pFaction, futureSight, true),
                    nextLang);
            Button forcedAbstain = Buttons.gray(
                    "forceAbstainForPlayer_" + nextInLine.getFaction(), forceAbstainButton(true), nextLang);
            try {
                game.updateActivePlayer(nextInLine);
                game.setStoredValue("preVoting" + nextInLine.getFaction(), "");
            } catch (Exception e) {
                BotLogger.error(new LogOrigin(game), "Could not update active player", e);
            }
            List<Button> buttons = List.of(vote, abstain, forcedAbstain);
            if (game.isFowMode()) {
                if (nextInLine.getPrivateChannel() != null) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            nextInLine.getPrivateChannel(), message + ownVoteTotalLine(game, nextInLine), buttons);
                    game.getMainGameChannel()
                            .sendMessage(text(Msg.of("agenda.vote.votingStarted"), game))
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                }
            } else {
                MessageHelper.sendMessageToChannelWithButtons(nextInLine.getCorrectChannel(), message, buttons);
            }
            ButtonHelperFactionSpecific.checkForGeneticRecombination(nextInLine, game);
            CryypterHelper.checkForMentakEnvoy(nextInLine, game);
        } else {
            game.getMainGameChannel()
                    .sendMessage(text(Msg.of("agenda.vote.noVotingInfo"), game))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static List<Player> getWinningRiders(String winner, Game game, GenericInteractionCreateEvent event) {
        List<Player> winningRs = new ArrayList<>();
        Map<String, String> outcomes = game.getCurrentAgendaVotes();

        for (Entry<String, String> entry : outcomes.entrySet()) {
            String outcome = entry.getKey();
            StringTokenizer vote_info2 = new StringTokenizer(entry.getValue(), ";");
            while (vote_info2.hasMoreTokens()) {
                String specificVote = vote_info2.nextToken();
                String faction = specificVote.substring(0, specificVote.indexOf('_'));
                Player keleres = game.getPlayerFromColorOrFaction(faction.toLowerCase());
                if (keleres != null && specificVote.contains("Keleres Xxcha Hero")) {
                    int size = getLosingVoters(outcome, game).size()
                            + getAbstainingVoters(winner, game).size();
                    String message = text(
                                    withPlayer(
                                                    Msg.of("agenda.rider.keleresXxchaHero"),
                                                    keleres,
                                                    PlayerForm.REPRESENTATION)
                                            .with("count", raw(size)),
                                    keleres,
                                    game)
                            + " ";
                    MessageHelper.sendMessageToChannel(keleres.getCorrectChannel(), message);
                    if (size > 0) {
                        keleres.setTg(keleres.getTg() + size);
                        String msg2 = text(
                                Msg.of("agenda.rider.gainedTradeGoods")
                                        .with("count", Arg.count(size))
                                        .with("before", raw(keleres.getTg() - size))
                                        .with("after", raw(keleres.getTg())),
                                keleres,
                                game);
                        ButtonHelperAgents.resolveArtunoCheck(keleres, size);
                        MessageHelper.sendMessageToChannel(keleres.getCorrectChannel(), msg2);
                        List<Button> buttons = ButtonHelper.getGainCCButtons(keleres);
                        String msg3 = text(
                                withPlayer(Msg.of("agenda.rider.gainCommandTokens"), keleres, PlayerForm.UNFOGGED)
                                        .with("tokens", raw(keleres.getCCRepresentation())),
                                keleres,
                                game);
                        game.setStoredValue("originalCCsFor" + keleres.getFaction(), keleres.getCCRepresentation());
                        MessageHelper.sendMessageToChannelWithButtons(keleres.getCorrectChannel(), msg3, buttons);
                        for (int x = 0; x < size; x++) {
                            ButtonHelperAbilities.pillageCheck(keleres, game);
                        }
                    }
                }
            }
            if (outcome.equalsIgnoreCase(winner)) {
                StringTokenizer vote_info = new StringTokenizer(entry.getValue(), ";");
                while (vote_info.hasMoreTokens()) {
                    String specificVote = vote_info.nextToken();
                    String faction = specificVote.substring(0, specificVote.indexOf('_'));
                    Player winningR = game.getPlayerFromColorOrFaction(faction.toLowerCase());

                    if (winningR != null && specificVote.contains("Sanction")) {
                        List<Player> loseFleetPlayers = getWinningVoters(winner, game);
                        for (Player p2 : loseFleetPlayers) {
                            MahactTokenService.removeFleetCC(
                                    game,
                                    p2,
                                    Texts.getBean().render(Msg.of("agenda.extra.sanction"), Lang.of(game), game));
                        }
                    }

                    if (winningR != null && specificVote.contains("Corporate Lobbying")) {
                        List<Player> loseFleetPlayers = getWinningVoters(winner, game);
                        for (Player p2 : loseFleetPlayers) {
                            p2.setTg(p2.getTg() + 2);
                            ButtonHelperAgents.resolveArtunoCheck(p2, 2);
                            ButtonHelperAbilities.pillageCheck(p2, game);
                            MessageHelper.sendMessageToChannel(
                                    p2.getCorrectChannel(),
                                    p2.getRepresentation() + " "
                                            + Texts.getBean()
                                                    .render(Msg.of("agenda.extra.lobby"), Lang.of(game), game));
                            ButtonHelper.checkFleetInEveryTile(p2, game);
                        }
                    }

                    if (winningR != null && specificVote.contains("Public Outrage")) {
                        PublicOutrageAcd2ButtonHandler.resolveWinningPublicOutrage(game, winningR, winner);
                    }

                    if (winningR != null && specificVote.contains("Settlements")) {
                        SettlementsAcd2ButtonHandler.resolveWinningSettlements(game, winningR, winner);
                    }

                    if (winningR != null && winningR.hasTech("thveylorg") && specificVote.contains("Inner Sanctum")) {
                        for (Player voter : getWinningVoters(winner, game)) {
                            ActionCardHelper.drawActionCards(voter, 1);
                        }
                        MessageHelper.sendMessageToChannel(
                                game.getMainGameChannel(),
                                FoWHelper.actorOrAnon(game, winningR, "Someone")
                                        + " "
                                        + Texts.getBean().render(Msg.of("agenda.extra.sanctum"), Lang.of(game), game)
                                        + " "
                                        + Texts.getBean().render(Msg.of("agenda.extra.draw"), Lang.of(game), game));
                    }

                    if (winningR != null
                            && winningR.hasTech("thveylory")
                            && specificVote.contains("Kleptocratic Politics")) {
                        MessageHelper.sendMessageToChannelWithButtons(
                                winningR.getCorrectChannel(),
                                winningR.getRepresentation()
                                        + Texts.getBean().render(Msg.of("agenda.extra.klepto"), Lang.of(game), game),
                                ButtonHelperHeroes.getSecondaryButtons(game));
                    }

                    if (winningR != null
                            && (specificVote.contains("Rider")
                                    || (winningR.hasAbility("future_sight")
                                            && game.getStoredValue("executiveOrder")
                                                    .isEmpty())
                                    || winningR.hasTech("dsatokcr")
                                    || winningR.hasUnit("kaltrim_mech")
                                    || specificVote.contains("Radiance")
                                    || specificVote.contains("Tarrock Ability"))) {

                        MessageChannel channel = winningR.getCorrectChannel();
                        String identity = winningR.getRepresentationUnfogged();
                        if (specificVote.contains("Galactic Threat Rider")) {
                            List<Player> voters = getWinningVoters(winner, game);
                            List<String> potentialTech = new ArrayList<>();
                            for (Player techGiver : voters) {
                                potentialTech = ButtonHelperAbilities.getPossibleTechForNekroToGainFromPlayer(
                                        winningR, techGiver, potentialTech, game);
                            }
                            List<Button> nekroBs = ButtonHelperAbilities.getButtonsForPossibleTechForNekro(
                                    winningR, potentialTech, game);
                            for (Player techGiver : voters) {
                                if (winningR.hasUnlockedBreakthrough("nekrobt")
                                        && !game.playerHasLeaderUnlockedOrAlliance(techGiver, "bastioncommander")) {
                                    if (!game.getStoredValue("valefarZ").contains(techGiver.getFaction())) {
                                        String vfzID =
                                                winningR.factionButtonChecker() + "valefarZ_" + techGiver.getFaction();
                                        nekroBs.add(Buttons.blue(
                                                vfzID,
                                                Msg.of("agenda.rider.galacticThreat.copyFlagship.button"),
                                                lang(winningR),
                                                techGiver.getFactionEmoji()));
                                    }
                                }
                            }
                            MessageHelper.sendMessageToChannelWithButtons(
                                    channel,
                                    text(
                                            withPlayer(
                                                    Msg.of("agenda.rider.galacticThreat.resolve"),
                                                    winningR,
                                                    PlayerForm.UNFOGGED),
                                            winningR,
                                            game),
                                    nekroBs);
                        }

                        if (specificVote.contains("Technology Rider") && !winningR.hasAbility("propagation")) {

                            MessageHelper.sendMessageToChannelWithButtons(
                                    channel,
                                    text(
                                            withPlayer(
                                                    Msg.of("agenda.rider.technology.resolve"),
                                                    winningR,
                                                    PlayerForm.UNFOGGED),
                                            winningR,
                                            game),
                                    List.of(Buttons.GET_A_TECH));
                        }
                        if (specificVote.contains("Schematics Rider")) {

                            MessageHelper.sendMessageToChannelWithButtons(
                                    channel,
                                    identity
                                            + Texts.getBean()
                                                    .render(Msg.of("agenda.extra.schematics"), Lang.of(game), game),
                                    List.of(Buttons.GET_A_TECH));
                        }
                        if (specificVote.contains("Leadership Rider")) {
                            List<Button> buttons = ButtonHelper.getGainCCButtons(winningR);
                            String message = text(
                                    withPlayer(
                                                    Msg.of("agenda.rider.currentCommandTokens"),
                                                    winningR,
                                                    PlayerForm.UNFOGGED)
                                            .with("tokens", raw(winningR.getCCRepresentation())),
                                    winningR,
                                    game);
                            game.setStoredValue(
                                    "originalCCsFor" + winningR.getFaction(), winningR.getCCRepresentation());
                            MessageHelper.sendMessageToChannel(
                                    channel,
                                    text(
                                            withPlayer(
                                                    Msg.of("agenda.rider.leadership.resolve"),
                                                    winningR,
                                                    PlayerForm.UNFOGGED),
                                            winningR,
                                            game));
                            MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
                        }
                        if (specificVote.contains("Technology Rider") && winningR.hasAbility("propagation")) {
                            List<Button> buttons = ButtonHelper.getGainCCButtons(winningR);
                            String message = text(
                                    withPlayer(
                                                    Msg.of("agenda.rider.technology.propagation"),
                                                    winningR,
                                                    PlayerForm.REPRESENTATION)
                                            .with("tokens", raw(winningR.getCCRepresentation())),
                                    winningR,
                                    game);
                            game.setStoredValue(
                                    "originalCCsFor" + winningR.getFaction(), winningR.getCCRepresentation());
                            MessageHelper.sendMessageToChannel(
                                    channel,
                                    text(
                                            withPlayer(
                                                    Msg.of("agenda.rider.technology.propagationResolve"),
                                                    winningR,
                                                    PlayerForm.UNFOGGED),
                                            winningR,
                                            game));
                            MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
                        }
                        if (specificVote.contains("Keleres Rider")) {
                            String keleresMessage = text(
                                    withPlayer(Msg.of("agenda.rider.keleres.won"), winningR, PlayerForm.UNFOGGED)
                                            .with("scheming", winningR.hasAbility("scheming") ? "yes" : "no")
                                            .with("tg", raw(winningR.gainTG(2))),
                                    winningR,
                                    game);
                            MessageHelper.sendMessageToChannel(channel, keleresMessage);
                            ActionCardHelper.drawActionCardsSilent(winningR, 1);
                            ButtonHelperAbilities.pillageCheck(winningR, game);
                            ButtonHelperAgents.resolveArtunoCheck(winningR, 2);
                        }
                        if (specificVote.contains("Politics Rider")) {
                            String message = text(
                                    withPlayer(Msg.of("agenda.rider.politics.won"), winningR, PlayerForm.UNFOGGED)
                                            .with("scheming", winningR.hasAbility("scheming") ? "yes" : "no")
                                            .with("speakerToken", raw(MiscEmojis.SpeakerToken)),
                                    winningR,
                                    game);
                            game.setSpeakerUserID(winningR.getUserID());
                            game.setStoredValue("oldSpeakerExecutiveOrder", game.getSpeakerUserID());
                            MessageHelper.sendMessageToChannel(channel, message);
                            ActionCardHelper.drawActionCardsSilent(winningR, 3);
                        }
                        if (specificVote.contains("Diplomacy Rider")) {
                            String message = text(
                                    withPlayer(Msg.of("agenda.rider.diplomacy.resolve"), winningR, PlayerForm.UNFOGGED),
                                    winningR,
                                    game);
                            List<Button> buttons = Helper.getPlanetSystemDiploButtons(winningR, game, true, null);
                            MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
                        }
                        if (specificVote.contains("Construction Rider")) {
                            String message = text(
                                    withPlayer(
                                            Msg.of("agenda.rider.construction.resolve"), winningR, PlayerForm.UNFOGGED),
                                    winningR,
                                    game);
                            List<Button> buttons = ConstructionPlacementIds.forConstructionPrompt(
                                    Helper.getPlanetPlaceUnitButtons(winningR, game, "sd", "place"));
                            MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
                        }
                        if (specificVote.contains("Warfare Rider")) {
                            String message = text(
                                    withPlayer(Msg.of("agenda.rider.warfare.resolve"), winningR, PlayerForm.UNFOGGED),
                                    winningR,
                                    game);
                            List<Button> buttons = Helper.getTileWithShipsPlaceUnitButtons(
                                    winningR, game, "dreadnought", "placeOneNDone_skipbuild");
                            MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
                        }
                        if (specificVote.contains("Armament Rider")) {
                            String message = identity
                                    + Texts.getBean().render(Msg.of("agenda.extra.armament"), Lang.of(game), game);

                            List<Tile> tiles = CheckUnitContainmentService.getTilesContainingPlayersUnits(
                                    game, winningR, UnitType.Spacedock);
                            List<Button> buttons = new ArrayList<>();
                            for (Tile tile : tiles) {
                                Button starTile = Buttons.green(
                                        "umbatTile_" + tile.getPosition(),
                                        tile.getRepresentationForButtons(game, winningR));
                                buttons.add(starTile);
                            }
                            MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
                        }
                        if (specificVote.contains("Production Rider")) {
                            String message = identity
                                    + Texts.getBean().render(Msg.of("agenda.extra.production"), Lang.of(game), game);

                            List<Tile> tiles = CheckUnitContainmentService.getTilesContainingPlayersUnits(
                                    game, winningR, UnitType.Spacedock);
                            List<Button> buttons = new ArrayList<>();
                            for (Tile tile : tiles) {
                                Button starTile = Buttons.green(
                                        "umbatTile_" + tile.getPosition(),
                                        tile.getRepresentationForButtons(game, winningR));
                                buttons.add(starTile);
                            }
                            MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
                        }
                        if (specificVote.contains("Defense Rider")) {
                            String message = identity
                                    + Texts.getBean().render(Msg.of("agenda.extra.defense"), Lang.of(game), game);
                            List<Button> buttons = List.of(Buttons.green(
                                    winningR.factionButtonChecker() + "resolveDefenseRider",
                                    Msg.of("agenda.extra.defense.button"),
                                    Lang.of(game)));
                            MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
                        }

                        if (specificVote.contains("Project Rider")) {
                            List<Button> buttons = List.of(Buttons.green(
                                    winningR.factionButtonChecker() + "resolveProjectRiderReward",
                                    Msg.of("agenda.extra.project.button"),
                                    Lang.of(game)));
                            MessageHelper.sendMessageToChannelWithButtons(
                                    channel,
                                    identity
                                            + Texts.getBean()
                                                    .render(Msg.of("agenda.extra.project"), Lang.of(game), game),
                                    buttons);
                        }

                        if (specificVote.contains("Classified Rider")) {
                            List<Button> buttons = List.of(Buttons.green(
                                    winningR.factionButtonChecker() + "resolveClassifiedRider",
                                    Msg.of("agenda.extra.classified.button"),
                                    Lang.of(game)));
                            MessageHelper.sendMessageToChannelWithButtons(
                                    channel,
                                    identity
                                            + Texts.getBean()
                                                    .render(Msg.of("agenda.extra.classified"), Lang.of(game), game),
                                    buttons);
                        }

                        if (specificVote.contains("Trade Rider")) {
                            MessageHelper.sendMessageToChannel(
                                    channel,
                                    text(
                                            withPlayer(Msg.of("agenda.rider.trade.won"), winningR, PlayerForm.UNFOGGED)
                                                    .with("tg", raw(winningR.gainTG(5))),
                                            winningR,
                                            game));
                            ButtonHelperAbilities.pillageCheck(winningR, game);
                            ButtonHelperAgents.resolveArtunoCheck(winningR, 5);
                        }
                        if (specificVote.contains("Frontier Rider")) {
                            ButtonHelperStats.replenishComms(event, game, winningR, true);
                            String message = identity
                                    + Texts.getBean().render(Msg.of("agenda.extra.frontier"), Lang.of(game), game)
                                    + " " + Texts.getBean().render(Msg.of("agenda.extra.explore"), Lang.of(game), game);
                            // Emptiness must be judged on the raw list: the display list always carries a
                            // Blind Target button in fog.
                            if (!ButtonHelperActionCards.hasFrontierTokenTargets(game, winningR)) {
                                MessageHelper.sendMessageToChannel(
                                        channel,
                                        message + " "
                                                + Texts.getBean()
                                                        .render(
                                                                Msg.of("agenda.extra.noFrontier"),
                                                                Lang.of(game),
                                                                game));
                            } else {
                                MessageHelper.sendMessageToChannelWithButtons(
                                        channel,
                                        message + " "
                                                + Texts.getBean()
                                                        .render(Msg.of("agenda.extra.system"), Lang.of(game), game),
                                        ButtonHelperActionCards.getFrontierTokenButtons(game, winningR));
                            }
                        }
                        if (specificVote.contains("Relic Rider")) {
                            MessageHelper.sendMessageToChannel(
                                    channel,
                                    identity + " "
                                            + Texts.getBean()
                                                    .render(Msg.of("agenda.extra.relic"), Lang.of(game), game));
                            RelicHelper.drawRelicAndNotify(winningR, event, game);
                        }
                        if (specificVote.contains("Exploration Rider (LL)")) {
                            String message = identity
                                    + Texts.getBean().render(Msg.of("agenda.extra.explorationLL"), Lang.of(game), game);
                            MessageHelper.sendMessageToChannel(channel, message);
                            ExplorationRiderLLButtonHandler.offerReward(game, winningR);
                        } else if (specificVote.contains("Exploration Rider")) {
                            String message = identity
                                    + Texts.getBean().render(Msg.of("agenda.extra.exploration"), Lang.of(game), game);
                            MessageHelper.sendMessageToChannel(channel, message);
                            ButtonHelperActionCards.sendExplorationRiderButtons(winningR, game, 3, Set.of());
                        }
                        if (specificVote.contains("Transit Rider")) {
                            TransitRiderLLButtonHandler.offerReward(game, winningR);
                        }
                        if (specificVote.contains("Radiance")) {
                            List<Tile> tiles = CheckUnitContainmentService.getTilesContainingPlayersUnits(
                                    game, winningR, UnitType.Mech);
                            ButtonHelperFactionSpecific.resolveEdynAgendaStuffStep1(winningR, game, tiles);
                        }
                        if (specificVote.contains("Antiquities Rider")) {
                            RelicHelper.drawRelicAndNotify(winningR, event, game);
                        }
                        if (specificVote.contains("Atokera Commander")) {
                            if (!getWinningVoters(winner, game).contains(winningR)
                                    && !getLosingVoters(winner, game).contains(winningR)) {
                                List<Button> buttons = ButtonHelper.getGainCCButtons(winningR);
                                String message = identity
                                        + Texts.getBean().render(Msg.of("agenda.extra.tokens"), Lang.of(game), game)
                                        + " "
                                        + winningR.getCCRepresentation()
                                        + Texts.getBean()
                                                .render(Msg.of("agenda.extra.gainTokens"), Lang.of(game), game);
                                game.setStoredValue(
                                        "originalCCsFor" + winningR.getFaction(), winningR.getCCRepresentation());
                                MessageHelper.sendMessageToChannel(
                                        channel,
                                        identity
                                                + Texts.getBean()
                                                        .render(Msg.of("agenda.extra.ordagka"), Lang.of(game), game));
                                MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
                            }
                        }
                        if (specificVote.contains("Tarrock Ability")) {
                            String message = winningR.getFactionEmoji() + " "
                                    + Texts.getBean().render(Msg.of("agenda.extra.drawSecret"), Lang.of(game), game);
                            game.drawSecretObjective(winningR.getUserID());
                            if (winningR.hasAbility("plausible_deniability")) {
                                game.drawSecretObjective(winningR.getUserID());
                                message += " "
                                        + Texts.getBean().render(Msg.of("agenda.extra.second"), Lang.of(game), game);
                            }
                            if (winningR.hasAbility("multitasking")) {
                                LunariumAbilityHandler.offerFactionSheetCCButtons(game, winningR);
                            }
                            if (winningR.hasUnlockedBreakthrough("lunariumbt")) {
                                LunariumBreakthroughHandler.offerDarkSideExploitationButtons(game, winningR);
                            }
                            SecretObjectiveInfoService.sendSecretObjectiveInfo(game, winningR);
                            MessageHelper.sendMessageToChannel(winningR.getCorrectChannel(), message);
                        }
                        if (specificVote.contains("Kyro Rider")) {
                            String message = winningR.getRepresentationUnfogged()
                                    + Texts.getBean().render(Msg.of("agenda.extra.kyro"), Lang.of(game), game);
                            List<Button> buttons = new ArrayList<>(
                                    Helper.getPlanetPlaceUnitButtons(winningR, game, "3gf", "placeOneNDone_skipbuild"));
                            MessageHelper.sendMessageToChannelWithButtons(
                                    winningR.getCorrectChannel(), message, buttons);
                        }
                        if (specificVote.contains("Edyn Rider")) {
                            List<Tile> tiles = new ArrayList<>();
                            for (Tile tile : game.getTileMap().values()) {
                                if (FoWHelper.playerHasUnitsInSystem(winningR, tile)) {
                                    tiles.add(tile);
                                }
                            }
                            ButtonHelperFactionSpecific.resolveEdynAgendaStuffStep1(winningR, game, tiles);
                        }
                        if (specificVote.contains(CustomObjective.IMPERIAL_RIDER.legacyName())) {
                            String msg = text(
                                            withPlayer(
                                                    Msg.of("agenda.rider.imperial.won"), winningR, PlayerForm.UNFOGGED),
                                            winningR,
                                            game)
                                    + "\n";
                            int poIndex;
                            poIndex = game.addCustomPO(CustomObjective.IMPERIAL_RIDER, 1);
                            msg += text(Msg.of("agenda.rider.imperial.added"), winningR, game) + "\n";
                            game.scorePublicObjective(winningR.getUserID(), poIndex);
                            msg += text(
                                            withPlayer(
                                                    Msg.of("agenda.rider.imperial.scored"),
                                                    winningR,
                                                    PlayerForm.REPRESENTATION),
                                            winningR,
                                            game)
                                    + "\n";
                            MessageHelper.sendMessageToChannel(channel, msg);
                            Helper.checkEndGame(game, winningR);
                        }
                        if (!winningRs.contains(winningR)) {
                            winningRs.add(winningR);
                        }
                    }
                }
                CryypterHelper.handleWinningRiders(game, winner);
            }
        }
        for (Player player : game.getRealPlayers()) {
            boolean predictedWinner = Arrays.stream(game.getCurrentAgendaVotes()
                            .getOrDefault(winner, "")
                            .split(";"))
                    .anyMatch(vote -> {
                        int separator = vote.indexOf('_');
                        if (separator < 1 || NumberUtils.isDigits(vote.substring(separator + 1))) {
                            return false;
                        }
                        return player == game.getPlayerFromColorOrFaction(vote.substring(0, separator));
                    });
            if (getWinningVoters(winner, game).contains(player) || predictedWinner) {
                MonumentsButtonHandler.offerJolNarMonumentInfantry(game, player);
                MonumentsButtonHandler.offerQanojShieldArray(game, player);
                MonumentsBRButtonHandler.offerDeepmantle(game, player);
            }
        }
        return winningRs;
    }

    private static List<Player> getRiders(Game game) {
        List<Player> riders = new ArrayList<>();

        Map<String, String> outcomes = game.getCurrentAgendaVotes();

        for (String s : outcomes.values()) {
            StringTokenizer vote_info = new StringTokenizer(s, ";");

            while (vote_info.hasMoreTokens()) {
                String specificVote = vote_info.nextToken();
                String faction = specificVote.substring(0, specificVote.indexOf('_'));
                String vote = specificVote.substring(specificVote.indexOf('_') + 1);
                if (vote.contains("Rider") || vote.contains("Sanction")) {
                    Player rider = game.getPlayerFromColorOrFaction(faction.toLowerCase());
                    if (rider != null) {
                        riders.add(rider);
                    }
                }
            }
        }
        return riders;
    }

    public static List<Player> getLosers(String winner, Game game) {
        List<Player> losers = new ArrayList<>();
        Map<String, String> outcomes = game.getCurrentAgendaVotes();

        for (Entry<String, String> entry : outcomes.entrySet()) {
            if (!entry.getKey().equalsIgnoreCase(winner)) {
                StringTokenizer vote_info = new StringTokenizer(entry.getValue(), ";");
                while (vote_info.hasMoreTokens()) {
                    String specificVote = vote_info.nextToken();
                    String faction = specificVote.substring(0, specificVote.indexOf('_'));
                    Player loser = game.getPlayerFromColorOrFaction(faction.toLowerCase());
                    if (loser != null && !losers.contains(loser)) {
                        losers.add(loser);
                    }
                }
            }
        }
        return losers;
    }

    public static List<Player> getWinningVoters(String winner, Game game) {
        List<Player> losers = new ArrayList<>();
        Map<String, String> outcomes = game.getCurrentAgendaVotes();

        for (Entry<String, String> entry : outcomes.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(winner)) {
                StringTokenizer voteInfo = new StringTokenizer(entry.getValue(), ";");

                while (voteInfo.hasMoreTokens()) {
                    String specificVote = voteInfo.nextToken();
                    String faction = specificVote.substring(0, specificVote.indexOf('_'));
                    Player loser = game.getPlayerFromColorOrFaction(faction.toLowerCase());
                    if (loser != null
                            && !specificVote.contains("Rider")
                            && !specificVote.contains("Sanction")
                            && !specificVote.contains("Ability")) {
                        if (!losers.contains(loser)) {
                            losers.add(loser);
                        }
                    }
                }
            }
        }
        return losers;
    }

    public static List<Player> getLosingVoters(String winner, Game game) {
        List<Player> losers = new ArrayList<>();
        Map<String, String> outcomes = game.getCurrentAgendaVotes();

        for (Entry<String, String> entry : outcomes.entrySet()) {
            if (!entry.getKey().equalsIgnoreCase(winner)) {
                StringTokenizer vote_info = new StringTokenizer(entry.getValue(), ";");

                while (vote_info.hasMoreTokens()) {
                    String specificVote = vote_info.nextToken();
                    String faction = specificVote.substring(0, specificVote.indexOf('_'));
                    Player loser = game.getPlayerFromColorOrFaction(faction.toLowerCase());
                    if (loser != null) {
                        if (!losers.contains(loser)
                                && !specificVote.contains("Rider")
                                && !specificVote.contains("Sanction")
                                && !specificVote.contains("Radiance")
                                && !specificVote.contains("Unity")
                                && !specificVote.contains("Hero")
                                && !specificVote.contains("Ability")) {
                            losers.add(loser);
                        }
                    }
                }
            }
        }
        return losers;
    }

    public static List<Player> getPlayersWhoCastLosingVotes(String winner, Game game) {
        return game.getCurrentAgendaVotes().entrySet().stream()
                .filter(entry -> !entry.getKey().equalsIgnoreCase(winner))
                .flatMap(entry -> Arrays.stream(entry.getValue().split(";")))
                .map(vote -> vote.split("_", 2))
                .filter(vote -> vote.length == 2 && StringUtils.isNumeric(vote[1]))
                .filter(vote -> !vote[1].matches("0+"))
                .map(vote -> game.getPlayerFromColorOrFaction(vote[0]))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private static List<Player> getAbstainingVoters(String winner, Game game) {
        List<Player> abstainers = new ArrayList<>();
        List<Player> losers = getLosingVoters(winner, game);
        List<Player> winners = getWinningVoters(winner, game);
        for (Player player : game.getRealPlayers()) {
            int[] voteInfo = getVoteTotal(player, game);
            if (!losers.contains(player) && !winners.contains(player) && voteInfo[0] > 0) {
                abstainers.add(player);
            }
        }

        return abstainers;
    }

    public static void atokeraCommanderUnlockCheck(Game game) {
        Map<String, String> outcomes = game.getCurrentAgendaVotes();
        Player highestVoter = null;
        int highestVote = 0;

        for (String s : outcomes.values()) {
            StringTokenizer vote_info = new StringTokenizer(s, ";");

            while (vote_info.hasMoreTokens()) {
                String specificVote = vote_info.nextToken();
                String faction = specificVote.substring(0, specificVote.indexOf('_'));
                Player voter = game.getPlayerFromColorOrFaction(faction.toLowerCase());
                if (voter != null) {
                    if (!specificVote.contains("Rider")
                            && !specificVote.contains("Sanction")
                            && !specificVote.contains("Radiance")
                            && !specificVote.contains("Unity")
                            && !specificVote.contains("Ability")) {
                        String voteS = specificVote.split("_")[1];
                        if (NumberUtils.isDigits(voteS)) {
                            int vote = Integer.parseInt(voteS);

                            if (vote == highestVote) {
                                highestVoter = null;
                            } else {
                                if (vote > highestVote) {
                                    vote = highestVote;
                                    highestVoter = voter;
                                }
                            }
                        }
                    }
                }
            }
        }
        if (highestVoter != null) {
            CommanderUnlockCheckService.checkPlayer(highestVoter, "atokera", "xan");
        }
    }

    public static List<Player> getPlayersWithMostPoints(Game game) {
        List<Player> losers = new ArrayList<>();
        int most = 0;
        for (Player p : game.getRealPlayers()) {
            if (p.getTotalVictoryPoints() > most) {
                most = p.getTotalVictoryPoints();
            }
        }
        for (Player p : Helper.getSpeakerOrFullPriorityOrder(game)) {
            if (p.getTotalVictoryPoints() == most) {
                losers.add(p);
            }
        }
        return losers;
    }

    public static List<Player> getPlayersWithLeastPoints(Game game) {
        List<Player> losers = new ArrayList<>();
        int least = 20;
        for (Player p : game.getRealPlayers()) {
            if (p.getTotalVictoryPoints() < least) {
                least = p.getTotalVictoryPoints();
            }
        }
        for (Player p : game.getRealPlayers()) {
            if (p.getTotalVictoryPoints() == least) {
                losers.add(p);
            }
        }
        return losers;
    }

    private static String ownVoteTotalLine(Game game, Player player) {
        if (!FoWHelper.isFogQol01(game)) return "";
        return "\n"
                + text(
                        Msg.of("agenda.vote.votesAvailable").with("votes", raw(getVoteTotal(player, game)[0])),
                        player,
                        game);
    }

    public static int[] getVoteTotal(Player player, Game game) {
        int hasXxchaAlliance = game.playerHasLeaderUnlockedOrAlliance(player, "xxchacommander") ? 1 : 0;
        int hasXxchaHero = player.hasLeaderUnlocked("xxchahero") ? 1 : 0;
        int voteCount = isRepresentativeGovernmentInEffect(game) ? 1 : getTotalVoteCount(game, player);
        if (cannotVoteReason(game, player) != null) {
            voteCount = 0;
        }
        return new int[] {voteCount, hasXxchaHero, hasXxchaAlliance};
    }

    static String cannotVoteReason(Game game, Player player) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "xxchacommander")) {
            if ("nekro".equals(player.getFaction())) return "galactic threat";
            if (getRiders(game).contains(player)) return "rider";
            if (game.getStoredValue("AssassinatedReps").contains(player.getFaction())) {
                return "assassinate representative";
            }
            if (game.getStoredValue("PublicExecution").contains(player.getFaction())
                    && game.getStoredValue("executiveOrder").isEmpty()) {
                return "public execution";
            }
            if (missedStellarAtomics(game, player)) return "stellar atomics";
        }
        if (!isRepresentativeGovernmentInEffect(game)
                && getVoteCountFromPlanets(game, player) == 0
                && !player.getExhaustedAbilities().contains("cultural_root_card")) {
            return "no planet votes";
        }
        return null;
    }

    private static boolean missedStellarAtomics(Game game, Player player) {
        return game.isStellarAtomicsMode()
                && game.isRevealed(CustomObjective.STELLAR_ATOMICS)
                && !game.isScoredBy(CustomObjective.STELLAR_ATOMICS, player.getUserID());
    }

    private static String skippedVoterSource(Game game, Player player) {
        return StringUtils.defaultIfEmpty(cannotVoteReason(game, player), AgendaEvents.NO_VOTES);
    }

    public static List<Player> getVotingOrder(Game game) {
        List<Player> orderList = Helper.getSpeakerOrFullPriorityOrder(game);
        String speakerName = game.getSpeakerUserID();
        Optional<Player> optSpeaker = orderList.stream()
                .filter(player -> player.getUserID().equals(speakerName))
                .findFirst();

        if (optSpeaker.isPresent()) {
            int rotationDistance = orderList.size() - orderList.indexOf(optSpeaker.get()) - 1;
            Collections.rotate(orderList, rotationDistance);
        }
        if (game.isReverseSpeakerOrder()) {
            Collections.reverse(orderList);
            if (optSpeaker.isPresent()) {
                int rotationDistance = orderList.size() - orderList.indexOf(optSpeaker.get()) - 1;
                Collections.rotate(orderList, rotationDistance);
            }
        }
        if (game.isHasHackElectionBeenPlayed()
                && game.getStoredValue("hackElectionFaction").isEmpty()) {
            Collections.reverse(orderList);
            if (optSpeaker.isPresent()) {
                int rotationDistance = orderList.size() - orderList.indexOf(optSpeaker.get()) - 1;
                Collections.rotate(orderList, rotationDistance);
            }
        }

        // Check if Argent Flight is in the game - if it is, put it at the front of the
        // vote list.
        Optional<Player> argentPlayer = orderList.stream()
                .filter(player -> player.getFaction() != null && player.hasAbility("zeal"))
                .findFirst();
        if (argentPlayer.isPresent() && game.getStoredValue("executiveOrder").isEmpty()) {
            orderList.remove(argentPlayer.orElse(null));
            orderList.addFirst(argentPlayer.get());
        }
        String conspiratorsFaction = game.getStoredValue("conspiratorsFaction");
        if (!conspiratorsFaction.isEmpty()) {
            Player rhodun = game.getPlayerFromColorOrFaction(conspiratorsFaction);
            Optional<Player> speaker = orderList.stream()
                    .filter(player -> player.getFaction() != null
                            && game.getSpeakerUserID().equals(player.getUserID()))
                    .findFirst();
            if (speaker.isPresent() && rhodun != null) {
                orderList.remove(rhodun);
                orderList.add(orderList.indexOf(speaker.get()) + 1, rhodun);
            }
        }
        if (game.isHasHackElectionBeenPlayed()
                && !game.getStoredValue("hackElectionFaction").isEmpty()) {
            Player hacker = game.getPlayerFromColorOrFaction(game.getStoredValue("hackElectionFaction"));
            orderList.remove(hacker);
            orderList.add(hacker);
        }

        // Check if Player has Edyn Mandate faction tech - if it is, put it at the end of the vote list.
        Optional<Player> edynPlayer = orderList.stream()
                .filter(player -> player.getFaction() != null && player.hasTech("dsedyny"))
                .findFirst();
        if (edynPlayer.isPresent()) {
            orderList.remove(edynPlayer.orElse(null));
            orderList.add(edynPlayer.get());
        }

        Player blueReverieExecutiveOrderPlayer =
                game.getPlayerFromColorOrFaction(game.getStoredValue("executiveOrderBr"));
        if (blueReverieExecutiveOrderPlayer != null) {
            orderList.remove(blueReverieExecutiveOrderPlayer);
            orderList.addFirst(blueReverieExecutiveOrderPlayer);
        }

        return orderList;
    }

    private static Player getNextInLine(Player player1, List<Player> votingOrder, Game game) {
        boolean foundPlayer = false;
        if (player1 == null) {
            for (int x = 0; x < 6; x++) {
                if (x < votingOrder.size()) {
                    Player player = votingOrder.get(x);
                    if (player == null) {
                        BotLogger.warning(
                                new LogOrigin(game), "`getNextInLine` Hit a null player in game " + game.getName());
                        return null;
                    }

                    if (player.isRealPlayer()) {
                        return player;
                    } else {
                        BotLogger.warning(
                                new LogOrigin(game),
                                "`getNextInLine` Hit a notRealPlayer player in game " + game.getName() + " on player "
                                        + player.getUserName());
                    }
                }
            }
            return null;
        }
        for (Player player2 : votingOrder) {
            if (player2 == null || player2.isDummy()) {
                continue;
            }
            if (foundPlayer && player2.isRealPlayer()) {
                return player2;
            }
            if (player1.getColor().equalsIgnoreCase(player2.getColor())) {
                foundPlayer = true;
            }
        }

        return player1;
    }

    private static void checkForPoliticalSecret(Game game) {
        for (Player player : game.getRealPlayers()) {
            if (!player.getPromissoryNotes().containsKey(player.getColor() + "_ps")
                    && player.getPromissoryNotesOwned().contains(player.getColor() + "_ps")) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        text(
                                withPlayer(Msg.of("agenda.politicalSecret.notHeld"), player, PlayerForm.REPRESENTATION),
                                player,
                                game));
            }
            if (game.getCurrentAgendaInfo().contains("Player")
                    && IsPlayerElectedService.isPlayerElected(game, player, "committee")) {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "presetCommitteeFormation", Msg.of("agenda.committee.preset.button"), lang(player)));
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        text(
                                withPlayer(Msg.of("agenda.committee.offer"), player, PlayerForm.REPRESENTATION),
                                player,
                                game),
                        buttons);
            }
        }
    }

    @ButtonHandler("presetCommitteeFormation")
    public static void presetCommitteeFormation(ButtonInteractionEvent event, Player player, Game game) {
        ButtonHelper.deleteMessage(event);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red("removeCommitteeFormation", Msg.of("agenda.committee.remove.button"), lang(player)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                text(withPlayer(Msg.of("agenda.committee.preset"), player, PlayerForm.REPRESENTATION), player, game),
                buttons);
        game.setStoredValue("CommFormPreset", player.getFaction());
    }

    @ButtonHandler("removeCommitteeFormation")
    public static void removeCommitteeFormation(ButtonInteractionEvent event, Player player, Game game) {
        ButtonHelper.deleteMessage(event);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green("presetCommitteeFormation", Msg.of("agenda.committee.preset.button"), lang(player)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                text(withPlayer(Msg.of("agenda.committee.removed"), player, PlayerForm.REPRESENTATION), player, game),
                buttons);
        game.removeStoredValue("CommFormPreset");
    }

    @ButtonHandler("exhaustForVotes_")
    public static void exhaustForVotes(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        exhaustForVotes(event, player, game, buttonID, false);
    }

    private static void exhaustForVotes(
            ButtonInteractionEvent event, Player player, Game game, String buttonID, boolean finalRes) {
        String thing = buttonID.replace("exhaustForVotes_", "");

        boolean prevoting =
                !game.getStoredValue("preVoting" + player.getFaction()).isEmpty();
        if (!thing.contains("hacan")
                && !thing.contains("kyro")
                && !thing.contains("allPlanets")
                && !thing.contains("xanTransform")) {
            if (!finalRes) {
                player.addSpentThing(thing);
                if (thing.startsWith("planet_")) {
                    MonumentsButtonHandler.offerGloryFurnace(game, player, thing.substring("planet_".length()));
                }
            }
            if (thing.contains("planet_") && !prevoting) {
                String planet = thing.replace("planet_", "");
                player.exhaustPlanet(planet);
                ThirtyKExploreHooks.onPlanetExhausted(event, game, player, planet);
                VaettirRootCardHandler.offerCulturalRootCard(event, game, player, planet);
                UnitHolder uH = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
                if (uH != null) {
                    if (uH.getTokenList().contains("attachment_arcane_citadel.png")) {
                        Tile tile = game.getTileFromPlanet(planet);
                        String msg = player.getRepresentation() + " added 1 infantry to " + planet
                                + " due to the _Arcane Citadel_.";
                        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 infantry " + planet);
                        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                    }
                    if (uH.getTokenList().contains("attachment_polymorphism.png")
                            && FoWHelper.playerHasShipsInSystem(player, game.getTileFromPlanet(planet))) {
                        LostLegciesExploreHandler.offerPolymorphism(event, game, player, planet);
                    }
                }
            }
            if (thing.contains("dsghotg") && !prevoting) {
                player.exhaustTech("dsghotg");
            }

            if (thing.contains("predictive")) {
                game.setStoredValue("riskedPredictive", game.getStoredValue("riskedPredictive") + player.getFaction());
            }
            if (!finalRes) {
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            }
        } else {
            if (thing.contains("hacan")) {
                if (!prevoting) {
                    player.setTg(player.getTg() - 1);
                }
                if (!finalRes) {
                    player.increaseTgsSpentThisWindow(1);
                }
                if (player.getTg() < 1) {
                    ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
                }
            }
            if (thing.contains("kyro")) {
                player.increaseInfantrySpentThisWindow(1);
                if (!prevoting) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            player.getRepresentation() + " "
                                    + Texts.getBean().render(Msg.of("agenda.extra.infantry"), Lang.of(game), game),
                            ButtonHelperModifyUnits.getRemoveThisTypeOfUnitButton(player, game, "infantry"));
                }
            }
            if (thing.contains("xanTransform")) {
                List<Button> transformButtons = XanAbilityHandler.getTransformationProtocolButtons(player, game);
                if (!prevoting && !transformButtons.isEmpty()) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            player.getRepresentation() + " "
                                    + Texts.getBean().render(Msg.of("agenda.extra.damage"), Lang.of(game), game),
                            transformButtons);
                }
            }
            if (thing.contains("allPlanets")) {
                List<String> unexhaustedPs = new ArrayList<>(player.getReadiedPlanets());
                for (String planet : unexhaustedPs) {
                    if (getSpecificPlanetsVoteWorth(player, game, planet) > 0) {
                        if (!finalRes) {
                            player.addSpentThing("planet_" + planet);
                            MonumentsButtonHandler.offerGloryFurnace(game, player, planet);
                        }
                        if (!prevoting) {
                            player.exhaustPlanet(planet);
                            ThirtyKExploreHooks.onPlanetExhausted(event, game, player, planet);
                        }
                    }
                    if (!prevoting) {
                        UnitHolder uH = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
                        if (uH != null) {
                            if (uH.getTokenList().contains("attachment_arcane_citadel.png")) {
                                Tile tile = game.getTileFromPlanet(planet);
                                String msg = player.getRepresentation() + " added 1 infantry to " + planet
                                        + " due to the _Arcane Citadel_.";
                                AddUnitService.addUnits(event, tile, game, player.getColor(), "1 infantry " + planet);
                                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                            }
                            if (uH.getTokenList().contains("attachment_polymorphism.png")
                                    && FoWHelper.playerHasShipsInSystem(player, game.getTileFromPlanet(planet))) {
                                LostLegciesExploreHandler.offerPolymorphism(event, game, player, planet);
                            }
                        }
                    }
                }
                if (!finalRes) {
                    ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
                }
            }
        }
        if (!finalRes) {
            if (!prevoting
                    && game.isMonumentsMode()
                    && MonumentsService.isMonumentOnBoard(game, player, "letnev_monument")
                    && player.getSpentThingsThisWindow().stream()
                            .noneMatch(spent -> spent.startsWith("letnevMonument_"))) {
                Tile tile = MonumentsService.getMonumentTile(game, player, "letnev_monument");
                Planet monumentPlanet = tile == null
                        ? null
                        : tile.getPlanetUnitHolders().stream()
                                .filter(planet ->
                                        planet.getUnitCount(Units.getUnitKey(UnitType.Monument, player.getColor())) > 0)
                                .findFirst()
                                .orElse(null);
                if (monumentPlanet != null
                        && player.getSpentThingsThisWindow().contains("planet_" + monumentPlanet.getName())
                        && (thing.equals("planet_" + monumentPlanet.getName()) || thing.contains("allPlanets"))) {
                    int extraVotes = tile.getSpaceUnitHolder()
                            .countPlayersUnitsWithModelCondition(player, UnitModel::isNonFighterShip);
                    if (extraVotes > 0) {
                        player.addSpentThing("letnevMonument_" + extraVotes);
                    }
                }
            }
            String editedMessage = Helper.buildSpentThingsMessageForVoting(player, game, false);
            editedMessage = AgendaSummaryHelper.getSummaryOfVotes(game, true) + "\n\n" + editedMessage;
            event.getMessage().editMessage(editedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static int getSpecificPlanetsVoteWorth(Player player, Game game, String planet) {
        int voteAmount = 0;
        Planet p = game.getPlanetsInfo().get(planet);
        if (p == null) return 0;

        int[] voteInfo = getVoteTotal(player, game);

        voteAmount += p.getInfluence();
        if (player.hasAbility("lithoids")) {
            voteAmount = p.getResources();
        }
        if (player.hasAbility("biophobic")) {
            voteAmount = 1;
        }

        boolean executive = player.getFaction().equals(game.getStoredValue("executiveOrder"))
                && game.getStoredValue("executiveOrderBr").isEmpty()
                && game.getStoredValue("proFormaSession").isEmpty();
        if (player.hasUnlockedBreakthrough("xxchabt") || executive) {
            voteAmount = Math.max(p.getResources(), p.getInfluence());
        }

        if (voteInfo[1] != 0) {
            voteAmount += p.getResources();
        }
        if (voteInfo[2] != 0) {
            voteAmount += 1;
        }

        if (player.hasAbility("policy_the_people_control")) {
            if (p.getPlanetTypes().contains(Constants.CULTURAL)) {
                voteAmount += 2;
            }
        }
        for (String attachment : p.getTokenList()) {
            if (attachment.contains("council_preserve")) {
                voteAmount += 5;
            }
            if (attachment.contains("vox_sentinels")) {
                voteAmount += 2;
            }
        }
        if (MonumentsService.hasMonument(game, player, "veylor_monument")) {
            voteAmount = TheodisiMonumentsHandler.cathedralVotes(game, player, planet, voteAmount);
        }
        if (game.getLaws().containsKey("absol_government")) {
            voteAmount = 1;
            if ("mr".equalsIgnoreCase(planet) || "mrte".equalsIgnoreCase(planet)) {
                voteAmount++;
            }
        }
        return voteAmount;
    }

    private static List<Button> getPlanetButtonsVersion2(
            GenericInteractionCreateEvent event, Player player, Game game) {
        player.resetSpentThings();
        List<Button> planetButtons = new ArrayList<>();
        SupportedLanguage lang = lang(player);
        List<String> planets = new ArrayList<>(player.getReadiedPlanets());
        int totalPlanetVotes = 0;
        for (String planet : planets) {
            int voteAmount = getSpecificPlanetsVoteWorth(player, game, planet);
            String planetNameProper = planet;
            PlanetModel planetModel = Mapper.getPlanet(planet);
            if (planetModel.getName() != null) {
                planetNameProper = planetModel.getName();
            } else {
                BotLogger.warning(
                        new LogOrigin(event),
                        "TEMP BOTLOG: A bad PlanetModel was found for planet: " + planet
                                + " - using the planet id instead of the model name");
            }
            if (voteAmount != 0) {
                Button button = Buttons.gray(
                        "exhaustForVotes_planet_" + planet,
                        Msg.of("agenda.vote.planet.button")
                                .with("planet", raw(planetNameProper))
                                .with("votes", raw(voteAmount)),
                        lang,
                        PlanetEmojis.getPlanetEmoji(planet));
                planetButtons.add(button);
            }
            totalPlanetVotes += voteAmount;
        }
        if (!game.getLaws().containsKey("absol_government")) {
            if (player.hasAbility("zeal")
                    || (game.isOrdinianC1Mode() && player == ButtonHelper.getPlayerWhoControlsCoatl(game))) {
                int numPlayers = 0;
                for (Player player_ : game.getPlayers().values()) {
                    if (player_.isRealPlayer()) numPlayers++;
                }
                planetButtons.add(Buttons.blue(
                        "exhaustForVotes_zeal_" + numPlayers,
                        Msg.of("agenda.vote.argentZeal.button").with("votes", raw(numPlayers)),
                        lang,
                        FactionEmojis.Argent));
            }

            if (player.hasTechReady("pi") || player.hasTechReady("absol_pi")) {
                planetButtons.add(Buttons.blue(
                        "exhaustForVotes_predictive_3",
                        Msg.of("agenda.vote.predictiveIntelligence.button"),
                        lang,
                        TechEmojis.CyberneticTech));
            }

            if (game.playerHasLeaderUnlockedOrAlliance(player, "hacancommander")) {
                planetButtons.add(Buttons.gray(
                        "exhaustForVotes_hacanCommanderTg",
                        Msg.of("agenda.vote.hacanCommander.button"),
                        lang,
                        FactionEmojis.Hacan));
            }
            if (player.isSpeaker()
                    && !game.getStoredValue("executiveOrder").isEmpty()
                    && game.getStoredValue("executiveOrderBr").isEmpty()
                    && game.getStoredValue("proFormaSession").isEmpty()) {
                planetButtons.add(Buttons.gray(
                        "exhaustForVotes_hacanCommanderTg",
                        Msg.of("agenda.vote.executiveOrderTradeGoods.button"),
                        lang,
                        FactionEmojis.Keleres));
            }

            if (game.playerHasLeaderUnlockedOrAlliance(player, "kyrocommander")) {
                planetButtons.add(Buttons.gray(
                        "exhaustForVotes_kyrocommanderInf",
                        Msg.of("agenda.extra.kill.button"),
                        Lang.of(game),
                        FactionEmojis.kyro));
            }

            if (game.playerHasLeaderUnlockedOrAlliance(player, "augerscommander")) {
                int count = player.getTechs().size() / 2;
                planetButtons.add(Buttons.gray(
                        "exhaustForVotes_augerscommander_" + count,
                        Msg.of("agenda.extra.ilyxum.button").with("count", count),
                        Lang.of(game),
                        FactionEmojis.augers));
            }

            if (CollectionUtils.containsAny(
                    player.getRelics(),
                    List.of("absol_shardofthethrone1", "absol_shardofthethrone2", "absol_shardofthethrone3"))) {
                int count = (int) player.getRelics().stream()
                        .filter(s -> s.contains("absol_shardofthethrone"))
                        .count();
                int shardVotes = 2 * count; // +2 votes per Absol shard
                Button button = Buttons.gray(
                        "exhaustForVotes_absolShard_" + shardVotes,
                        Msg.of("agenda.extra.shard.button").with("count", shardVotes),
                        Lang.of(game),
                        SourceEmojis.Absol);
                planetButtons.add(button);
            }
            // Absol's Syncretone - +1 vote for each neighbour
            if (player.hasRelicReady("absol_syncretone")) {
                int count = game.getRealPlayers().size();
                Button button = Buttons.gray(
                        "exhaustForVotes_absolsyncretone_" + count,
                        Msg.of("agenda.extra.syncretone.button").with("count", count),
                        Lang.of(game),
                        SourceEmojis.Absol);
                planetButtons.add(button);
            }

            // Ghoti Wayfarer Tech
            if (player.hasTechReady("dsghotg")) {
                int fleetCC = player.getFleetCC();
                planetButtons.add(Buttons.gray(
                        "exhaustForVotes_dsghotg_" + fleetCC,
                        Msg.of("agenda.extra.ghoti.button").with("count", fleetCC),
                        Lang.of(game),
                        FactionEmojis.ghoti));
            }

            if (player.hasAbility("transformation_protocol")) {
                Button xanTransformButton = XanAbilityHandler.getTransformationProtocolTriggerButton(player, game);
                if (xanTransformButton != null) {
                    planetButtons.add(xanTransformButton);
                }
            }
            planetButtons.addAll(WftvMonumentsHandler.getRostrumOfDuesVoteButtons(game, player));
        }
        planetButtons.addAll(BrynfolkPromissoryHandler.getAgendaVotingButtons(player, game));
        planetButtons.add(Buttons.gray(
                "exhaustForVotes_allPlanets_" + totalPlanetVotes,
                Msg.of("agenda.vote.exhaustAllPlanets.button").with("votes", raw(totalPlanetVotes)),
                lang));
        planetButtons.add(Buttons.red(
                player.factionButtonChecker() + "proceedToFinalizingVote",
                Msg.of("agenda.vote.doneExhausting.button"),
                lang));
        planetButtons.add(Buttons.gray(
                player.factionButtonChecker() + "resetMyVote", Msg.of("agenda.vote.resetMyVote.button"), lang));
        return planetButtons;
    }

    public static void undoThingsSpentOnThisVote(Game game, Player player) {
        List<String> spentThings = player.getSpentThingsThisWindow();
        if (spentThings.stream().anyMatch(thing -> thing.startsWith("predictive_"))) {
            game.setStoredValue(
                    "riskedPredictive", game.getStoredValue("riskedPredictive").replace(player.getFaction(), ""));
        }
        boolean prevoting =
                !game.getStoredValue("preVoting" + player.getFaction()).isEmpty();
        if (prevoting) {
            player.resetSpentThings();
            return;
        }
        if (spentThings.stream().anyMatch(thing -> thing.startsWith("dsghotg_"))) {
            player.refreshTech("dsghotg");
        }
        Helper.refreshPlanetsOnTheRevote(player, game);
    }

    @ButtonHandler("refreshAgenda")
    public static void refreshAgenda(Game game, ButtonInteractionEvent event) {
        String agendaDetails = game.getCurrentAgendaInfo();
        String agendaID = "CL";
        if (StringUtils.countMatches(agendaDetails, "_") > 2) {
            if (StringUtils.countMatches(agendaDetails, "_") > 3) {
                agendaID =
                        StringUtils.substringAfter(agendaDetails, agendaDetails.split("_")[2] + "_");
            } else {
                agendaID = agendaDetails.split("_")[3];
            }
        }
        AgendaModel agendaModel = Mapper.getAgenda(agendaID);
        if (agendaModel == null) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(), text(Msg.of("agenda.refresh.notFound"), game));
            return;
        }
        MessageEmbed agendaEmbed = agendaModel.getRepresentationEmbed(Lang.of(game));

        String revealMessage = text(Msg.of("agenda.refresh.refreshed"), game);
        MessageHelper.sendMessageToChannelWithEmbed(game.getMainGameChannel(), revealMessage, agendaEmbed);
        List<Button> proceedButtons = new ArrayList<>();
        String msg = text(Msg.of("agenda.reveal.variousButtons"), game);

        if (!game.isFowMode()) {
            listVoteCount(game, game.getMainGameChannel());
        }

        SupportedLanguage lang = Lang.of(game);
        proceedButtons.add(Buttons.red("proceedToVoting", Msg.of("agenda.reveal.skipWaiting.button"), lang));
        proceedButtons.add(Buttons.transaction(lang));
        if (!game.isHiddenAgendaMode()) proceedButtons.add(Buttons.ERASE_MY_VOTE);
        proceedButtons.add(Buttons.ERASE_MY_RIDERS);
        proceedButtons.add(Buttons.gray("refreshAgenda", Msg.of("agenda.reveal.refresh.button"), lang));
        proceedButtons.add(Buttons.blue("pingNonresponders", Msg.of("agenda.reveal.pingNonResponders.button"), lang));

        MessageHelper.sendMessageToChannelWithButtons(game.getMainGameChannel(), msg, proceedButtons);
        if (!game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(), AgendaSummaryHelper.getSummaryOfVotes(game, true));
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("proceedToFinalizingVote")
    private static void proceedToFinalizingVote(Game game, Player player, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        String votes = Helper.buildSpentThingsMessageForVoting(player, game, true);
        boolean prevoting =
                !game.getStoredValue("preVoting" + player.getFaction()).isEmpty();
        String msg = Helper.buildSpentThingsMessageForVoting(player, game, false) + "\n\n"
                + text(
                        withPlayer(Msg.of("agenda.vote.finalizing"), player, PlayerForm.REPRESENTATION)
                                .with("prevoting", prevoting ? "yes" : "no")
                                .with("votes", raw(votes))
                                .with("single", "1".equals(votes) ? "yes" : "no"),
                        player,
                        game);
        if (player.getPromissoryNotesInPlayArea().contains("blood_pact")) {
            msg += " " + text(Msg.of("agenda.vote.bloodPactAdded"), player, game);
        }
        if (prevoting) {
            game.setStoredValue("preVoting" + player.getFaction(), votes);
        }
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "resolveAgendaVote_" + votes,
                Msg.of("agenda.vote.confirm.button")
                        .with("votes", raw(votes))
                        .with("single", "1".equals(votes) ? "yes" : "no"),
                lang(player)));
        buttons.add(Buttons.blue(
                player.factionButtonChecker() + "distinguished_" + votes,
                Msg.of("agenda.vote.modify.button"),
                lang(player)));
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
    }

    public static void resolveAbsolAgainstChecksNBalances(Game game) {
        StringBuilder message = new StringBuilder();
        // Integer poIndex = game.addCustomPO("Points Scored Prior to Absol Checks and
        // Balances Wipe", 1);
        // message.append("Custom PO 'Points Scored Prior to Absol Checks and Balances
        // Wipe' has been
        // added and people have scored it. \n");

        // game.scorePublicObjective(playerWL.getUserID(), poIndex);
        for (Player player : game.getRealPlayers()) {
            int currentPoints = player.getPublicVictoryPoints(false) + player.getSecretVictoryPoints();

            Integer poIndex = game.addCustomPO(
                    game.isFowMode()
                            ? ""
                            : StringUtils.capitalize(player.getColor()) + " VP Scored Prior to Agenda Wipe",
                    currentPoints);
            message.append("Custom public objective")
                    .append(
                            game.isFowMode()
                                    ? ""
                                    : " \""
                                            + StringUtils.capitalize(player.getColor()
                                                    + " VP Scored Prior to Agenda Wipe\" has been added and scored by that color, worth "
                                                    + currentPoints + " victory points"));
            message.append(".\n");
            game.scorePublicObjective(player.getUserID(), poIndex);
            Map<String, List<String>> playerScoredPublics = game.getScoredPublicObjectives();
            for (Entry<String, List<String>> scoredPublic : playerScoredPublics.entrySet()) {
                if (Mapper.getPublicObjectivesStage1().containsKey(scoredPublic.getKey())
                        || Mapper.getPublicObjectivesStage2().containsKey(scoredPublic.getKey())) {
                    if (scoredPublic.getValue().contains(player.getUserID())) {
                        game.unscorePublicObjective(player.getUserID(), scoredPublic.getKey());
                    }
                }
            }
            List<Integer> scoredSOs = new ArrayList<>(player.getSecretsScored().values());
            for (int soID : scoredSOs) {
                game.unscoreAndShuffleSecretObjective(player.getUserID(), soID);
            }
        }
        message.append(
                "All secret objectives have been returned to the deck and all public objectives scoring have been cleared. \n");

        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message.toString());
    }

    private static void eraseVotesOfFaction(Game game, String faction) {
        if (game.getCurrentAgendaVotes().isEmpty()) {
            return;
        }
        Map<String, String> outcomes = new HashMap<>(game.getCurrentAgendaVotes());
        String voteSumm;

        for (Entry<String, String> entry : outcomes.entrySet()) {
            String outcome = entry.getKey();
            voteSumm = "";
            StringTokenizer vote_info = new StringTokenizer(entry.getValue(), ";");

            StringBuilder voteSummBuilder = new StringBuilder(voteSumm);
            while (vote_info.hasMoreTokens()) {
                String specificVote = vote_info.nextToken();
                String faction2 = specificVote.substring(0, specificVote.indexOf('_'));
                String vote = specificVote.substring(specificVote.indexOf('_') + 1);
                if (vote.contains("Rider")
                        || vote.contains("Sanction")
                        || vote.contains("Radiance")
                        || vote.contains("Unity Algorithm")
                        || vote.contains("Tarrock")
                        || vote.contains("Hero")) {
                    voteSummBuilder.append(";").append(specificVote);
                } else if (!faction2.equals(faction)) {
                    voteSummBuilder.append(";").append(specificVote);
                }
            }
            voteSumm = voteSummBuilder.toString();
            if ("".equalsIgnoreCase(voteSumm)) {
                game.removeOutcomeAgendaVote(outcome);
            } else {
                game.setCurrentAgendaVote(outcome, voteSumm);
            }
        }
    }

    private static String getWinner(Game game) {
        StringBuilder winner = new StringBuilder();
        Map<String, String> outcomes = game.getCurrentAgendaVotes();
        int currentHighest = -1;
        for (Entry<String, String> entry : outcomes.entrySet()) {
            String outcome = entry.getKey();
            int totalVotes = 0;
            StringTokenizer vote_info = new StringTokenizer(entry.getValue(), ";");
            while (vote_info.hasMoreTokens()) {
                String specificVote = vote_info.nextToken();
                String vote = specificVote.split("_")[1];
                if (NumberUtils.isDigits(vote)) {
                    totalVotes += Integer.parseInt(vote);
                }
            }
            int votes = totalVotes;
            if (votes >= currentHighest && votes != 0) {
                if (votes == currentHighest) {
                    winner.append("*").append(outcome);
                } else {
                    currentHighest = votes;
                    winner = new StringBuilder(outcome);
                }
            }
        }
        return winner.toString();
    }

    /**
     * Renders an outcome key for display. For a planet outcome this is the static planet name from the model,
     * with no live resources/influence and no [DMZ] marker - which is why it is the safe way to name an
     * elected planet in a channel that not every reader can see the planet in.
     */
    public static String getAgendaOutcomeName(Game game, String outcome, boolean capitalize) {
        String agendaDetails = game.getCurrentAgendaInfo();
        if (StringUtils.countMatches(agendaDetails, "_") > 1) {
            agendaDetails = agendaDetails.split("_")[1];
        }
        if (StringUtils.containsIgnoreCase(agendaDetails, "Secret")) {
            return Mapper.getSecretObjectivesJustNames().getOrDefault(outcome, outcome);
        }
        if (StringUtils.containsIgnoreCase(agendaDetails, "Elect Law")) {
            String lawTitle = Mapper.getAgendaTitleNoCap(outcome);
            if (StringUtils.isNotBlank(lawTitle)) {
                return lawTitle;
            }
        }
        if (StringUtils.containsIgnoreCase(agendaDetails, "unit upgrade") && Mapper.getTech(outcome) != null) {
            String techName = Mapper.getTech(outcome).getName();
            if (StringUtils.isNotBlank(techName)) {
                return techName;
            }
        }
        if (StringUtils.containsIgnoreCase(agendaDetails, "Elect Strategy Card") && NumberUtils.isDigits(outcome)) {
            return Helper.getSCName(Integer.parseInt(outcome), game);
        }
        if (StringUtils.containsIgnoreCase(agendaDetails, "Planet")) {
            PlanetModel planetModel = Mapper.getPlanet(outcome);
            if (planetModel != null && StringUtils.isNotBlank(planetModel.getName())) {
                return planetModel.getName();
            }
        }
        return capitalize ? StringUtils.capitalize(outcome) : outcome;
    }

    @ButtonHandler("ministerOfWar")
    public static void resolveMinisterOfWar(Game game, Player player, ButtonInteractionEvent event) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        boolean success = game.removeLaw(game.getLaws().get("minister_war"));
        if (success) {
            String msg = text(Msg.of("agenda.ministerOfWar.discarded"), player, game);
            MessageHelper.sendMessageToChannel(event.getChannel(), msg);
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        "## " + game.getPing() + " " + text(Msg.of("agenda.ministerOfWar.discarded"), game));
            }
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), text(Msg.of("agenda.errors.lawNotFound"), player, game));
        }
        List<Button> buttons = ButtonHelper.getButtonsToRemoveYourCC(player, game, event, "ministerOfWar");
        MessageChannel channel = player.getCorrectChannel();
        MessageHelper.sendMessageToChannelWithButtons(
                channel, text(Msg.of("agenda.ministerOfWar.chooseSystem"), player, game), buttons);
    }

    private static String getPlayerVoteText(Game game, Player player) {
        int voteCount = getVoteCountFromPlanets(game, player);
        Map<String, Integer> additionalVotes = getAdditionalVotesFromOtherSources(game, player);
        String additionalVotesText = getAdditionalVotesFromOtherSourcesText(additionalVotes, game);

        if (game.isFowMode()) {
            return " " + text(Msg.of("agenda.voteCount.fog"), game);
        } else if (player.hasAbility("galactic_threat")
                && !game.playerHasLeaderUnlockedOrAlliance(player, "xxchacommander")) {
            return " " + text(Msg.of("agenda.voteCount.galacticThreat"), game);
        }
        boolean cannotVoteExplained = game.isStellarAtomicsMode()
                && !game.playerHasLeaderUnlockedOrAlliance(player, "xxchacommander")
                && (!game.hasScoredEntry(CustomObjective.STELLAR_ATOMICS)
                        || (game.isRevealed(CustomObjective.STELLAR_ATOMICS)
                                && !game.isScoredBy(CustomObjective.STELLAR_ATOMICS, player.getUserID())));
        String voteText;
        if (game.getLaws().containsKey("absol_government")) {
            voteText = text(Msg.of("agenda.voteCount.representativeGovernment").with("count", raw(voteCount)), game);
        } else if (game.getLaws().containsKey("rep_govt")
                && game.getStoredValue("executiveOrder").isEmpty()) {
            voteText = text(Msg.of("agenda.voteCount.representativeGovernment").with("count", raw(1)), game);
        } else if (cannotVoteExplained) {
            voteText = text(Msg.of("agenda.voteCount.stellarAtomics"), game)
                    + voteCountSuffix(additionalVotes, additionalVotesText, game);
        } else {
            voteText = text(
                            Msg.of("agenda.voteCount.count")
                                    .with("emoji", raw(voteCountEmoji(player)))
                                    .with("count", raw(voteCount)),
                            game)
                    + voteCountSuffix(additionalVotes, additionalVotesText, game);
        }
        if (!cannotVoteExplained && cannotVote(game, player)) {
            return " " + text(Msg.of("agenda.voteCount.cannotVote").with("text", raw(voteText.trim())), game);
        }
        return " " + voteText;
    }

    private static String voteCountEmoji(Player player) {
        if (player.hasLeaderUnlocked("xxchahero")) {
            return String.valueOf(MiscEmojis.ResInf);
        } else if (player.hasAbility("lithoids")) {
            return String.valueOf(MiscEmojis.resources);
        } else if (player.hasAbility("biophobic")) {
            return String.valueOf(PlanetEmojis.SemLore);
        }
        return String.valueOf(MiscEmojis.influence);
    }

    private static String voteCountSuffix(Map<String, Integer> additionalVotes, String additionalVotesText, Game game) {
        if (additionalVotesText.isEmpty()) {
            return "**";
        }
        int additionalVoteCount =
                additionalVotes.values().stream().mapToInt(Integer::intValue).sum();
        if (additionalVoteCount > 0) {
            return text(
                    Msg.of("agenda.voteCount.additional")
                            .with("count", raw(additionalVoteCount))
                            .with("sources", raw(additionalVotesText)),
                    game);
        }
        return "**  " + additionalVotesText;
    }

    private static boolean cannotVote(Game game, Player player) {
        return getVoteTotal(player, game)[0] < 1 && getTotalVoteCount(game, player) > 0;
    }

    private static int getTotalVoteCount(Game game, Player player) {
        return getVoteCountFromPlanets(game, player)
                + getAdditionalVotesFromOtherSources(game, player).values().stream()
                        .mapToInt(Integer::intValue)
                        .sum();
    }

    private static int getVoteCountFromPlanets(Game game, Player player) {
        List<String> planets = new ArrayList<>(player.getReadiedPlanets());
        Map<String, Planet> planetsInfo = game.getPlanetsInfo();
        int baseResourceCount = planets.stream()
                .map(planetsInfo::get)
                .filter(Objects::nonNull)
                .mapToInt(Planet::getResources)
                .sum();
        int baseInfluenceCount = planets.stream()
                .map(planetsInfo::get)
                .filter(Objects::nonNull)
                .mapToInt(Planet::getInfluence)
                .sum();
        int voteCount = baseInfluenceCount; // default

        // NEKRO unless XXCHA ALLIANCE
        if (player.hasAbility("galactic_threat") && !game.playerHasLeaderUnlockedOrAlliance(player, "xxchacommander")) {
            return 0;
        }
        if (player.isNpc()) {
            return 0;
        }

        if (game.isStellarAtomicsMode()
                && !game.playerHasLeaderUnlockedOrAlliance(player, "xxchacommander")
                && game.isRevealed(CustomObjective.STELLAR_ATOMICS)
                && !game.isScoredBy(CustomObjective.STELLAR_ATOMICS, player.getUserID())) {
            return 0;
        }

        // KHRASK
        if (player.hasAbility("lithoids")) { // Vote with planet resources, not influence
            voteCount = baseResourceCount;
        }

        // ZELIAN PURIFIER BIOPHOBIC ABILITY - 1 planet = 1 vote
        if (player.hasAbility("biophobic")) {
            voteCount = planets.size();
        }

        // XXCHA
        if (player.hasLeaderUnlocked("xxchahero")) {
            voteCount = baseResourceCount + baseInfluenceCount;
        }

        boolean executive = player.getFaction().equalsIgnoreCase(game.getStoredValue("executiveOrder"))
                && game.getStoredValue("proFormaSession").isEmpty();
        if (player.hasUnlockedBreakthrough("xxchabt") || executive) {
            voteCount = planets.stream()
                    .map(planetsInfo::get)
                    .filter(Objects::nonNull)
                    .mapToInt(Planet::getHigherofInfluenceOrResource)
                    .sum();
        }

        if (executive) {
            voteCount += player.getTg();
        }

        // Xxcha Alliance - +1 vote for each planet
        if (game.playerHasLeaderUnlockedOrAlliance(player, "xxchacommander")) {
            int readyPlanetCount = planets.size();
            voteCount += readyPlanetCount;
        }

        // Olradin "Control" - +2 votes per cultural planet
        if (player.hasAbility("policy_the_people_control")) {
            List<String> cultPlanets = new ArrayList<>();
            for (String cplanet : planets) {
                Planet p = game.getPlanetsInfo().get(cplanet);
                if (p == null) continue;
                if (p.getPlanetTypes().contains(Constants.CULTURAL)) {
                    cultPlanets.add(cplanet);
                }
            }
            voteCount += (cultPlanets.size() * 2);
        }
        UnitHolder p;
        for (String cplanet : planets) {
            p = ButtonHelper.getUnitHolderFromPlanetName(cplanet, game);
            if (p == null) continue;
            for (String attachment : p.getTokenList()) {
                if (attachment.contains("council_preserve")) {
                    voteCount += 5;
                }
                if (attachment.contains("vox_sentinels")) {
                    voteCount += 2;
                }
            }
        }

        if (game.getLaws().containsKey("absol_government")) {
            voteCount = planets.size();
            if (planets.contains("mr") || planets.contains("mrte")) {
                voteCount++;
            }
        }
        return voteCount;
    }

    private static String getAdditionalVotesFromOtherSourcesText(Map<String, Integer> additionalVotes, Game game) {
        StringBuilder sb = new StringBuilder();
        for (Entry<String, Integer> entry : additionalVotes.entrySet()) {
            if (entry.getValue() > 0) {
                sb.append(text(
                        Msg.of("agenda.voteCount.source")
                                .with("votes", raw(entry.getValue()))
                                .with("source", raw(entry.getKey())),
                        game));
            } else {
                sb.append("(").append(entry.getKey()).append(")");
            }
        }
        return sb.toString();
    }

    /**
     * @return (K, V) -> K = additionalVotes / V = text explanation of votes
     */
    private static Map<String, Integer> getAdditionalVotesFromOtherSources(Game game, Player player) {
        Map<String, Integer> additionalVotesAndSources = new LinkedHashMap<>();

        int atokeraVotes = AtokeraAgent.getVotes(player, game);
        if (atokeraVotes > 0) {
            additionalVotesAndSources.put(FactionEmojis.atokera + " _Magruda, the Atokera Agent_", atokeraVotes);
        }

        if (player.getExhaustedAbilities().contains("cultural_root_card")) {
            int culturalRootVotes = VaettirRootCardHandler.getControlledRootTokenCount(game, player, "cultural") * 2;
            if (culturalRootVotes > 0) {
                additionalVotesAndSources.put(FactionEmojis.vaettir + " _Cultural Root Card_", culturalRootVotes);
            }
        }

        if (getVoteCountFromPlanets(game, player) == 0) {
            return additionalVotesAndSources;
        }
        // Argent Zeal
        if (player.hasAbility("zeal")
                || (game.isOrdinianC1Mode() && player == ButtonHelper.getPlayerWhoControlsCoatl(game))) {
            long playerCount = game.getPlayers().values().stream()
                    .filter(Player::isRealPlayer)
                    .count();
            additionalVotesAndSources.put(FactionEmojis.Argent + "Zeal", Math.toIntExact(playerCount));
        }

        // Blood Pact
        if (player.getPromissoryNotesInPlayArea().contains("blood_pact")) {
            additionalVotesAndSources.put(FactionEmojis.Empyrean + " " + CardEmojis.PN + "Blood Pact", 4);
        }
        if (player.getPromissoryNotesInPlayArea().contains("sigma_blood_pact")) {
            additionalVotesAndSources.put(FactionEmojis.Empyrean + " " + CardEmojis.PN + "Blood Pact", 6);
        }

        // Predictive Intelligence
        if (player.hasTechReady("pi") || player.hasTechReady("absol_pi")) {
            additionalVotesAndSources.put(TechEmojis.CyberneticTech + "_Predictive Intelligence_", 3);
        }

        // Xxcha Alliance
        if (player.hasLeaderUnlocked("xxchacommander")) {
            additionalVotesAndSources.put(
                    text(Msg.of("agenda.voteCount.xxchaCommander").with("emoji", raw(FactionEmojis.Xxcha)), game), 0);
        } else if (game.playerHasLeaderUnlockedOrAlliance(player, "xxchacommander")) {
            additionalVotesAndSources.put(
                    text(Msg.of("agenda.voteCount.xxchaAlliance").with("emoji", raw(FactionEmojis.Xxcha)), game), 0);
        }

        // Hacan Alliance
        if (game.playerHasLeaderUnlockedOrAlliance(player, "hacancommander")) {
            additionalVotesAndSources.put(
                    text(
                            Msg.of("agenda.voteCount.allianceNotCalculated").with("emoji", raw(FactionEmojis.Hacan)),
                            game),
                    0);
        }
        // Kyro Alliance
        if (game.playerHasLeaderUnlockedOrAlliance(player, "kyrocommander")) {
            additionalVotesAndSources.put(
                    FactionEmojis.kyro + " "
                            + Texts.getBean().render(Msg.of("agenda.extra.alliance"), Lang.of(game), game),
                    0);
        }

        // Absol Shard of the Throne
        int shardCount = (int) player.getRelics().stream()
                .filter(s -> s.contains("absol_shardofthethrone"))
                .count();
        if (shardCount > 0) { // +2 votes per Absol shard
            int shardVotes = 2 * shardCount;
            additionalVotesAndSources.put(
                    "(" + shardCount + "x)" + ExploreEmojis.Relic + "Shard of the Throne" + SourceEmojis.Absol,
                    shardVotes);
        }

        // Absol's Syncretone - +1 vote for each neighbour
        if (player.hasRelicReady("absol_syncretone")) {
            int count = game.getRealPlayers().size();
            additionalVotesAndSources.put(ExploreEmojis.Relic + "Syncretone", count);
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "augerscommander")) {
            int count = player.getTechs().size() / 2;
            additionalVotesAndSources.put(
                    FactionEmojis.augers + Texts.getBean().render(Msg.of("agenda.extra.ilyxum"), Lang.of(game), game),
                    count);
        }

        // Dreaming Throne Commander
        if (game.playerHasLeaderUnlockedOrAlliance(player, "dreamcommander")) {
            int count = DreamLeadersHandler.getDreamCommanderVoteCount(game, player);
            additionalVotesAndSources.put(
                    FactionEmojis.dream + Texts.getBean().render(Msg.of("agenda.extra.throne"), Lang.of(game), game),
                    count);
        }

        // Ghoti Wayfarer Tech
        if (player.hasTechReady("dsghotg")) {
            int fleetCC = player.getFleetCC();
            additionalVotesAndSources.put(
                    TechEmojis.BioticTech + " "
                            + Texts.getBean().render(Msg.of("agenda.extra.ghoti"), Lang.of(game), game),
                    fleetCC);
        }

        // Viability Patch Xxcha PN
        String viabilityFavor = game.getStoredValue("viabilityFavorXxcha");
        if (!viabilityFavor.isEmpty() && viabilityFavor.equals(player.getFaction())) {
            additionalVotesAndSources.put(FactionEmojis.Xxcha + " _Political Favor_", 5);
        }

        return additionalVotesAndSources;
    }

    @ButtonHandler("distinguishedReverse_")
    public static void distinguishedReverse(ButtonInteractionEvent event, String buttonID, Player player, Game game) {
        String voteMessage = text(Msg.of("agenda.vote.chooseTotal"), player, game);
        String vote = buttonID.substring(buttonID.indexOf('_') + 1);
        int votes = Integer.parseInt(vote);
        List<Button> voteActionRow = getVoteButtonsVersion2(votes - 5, votes, lang(player));
        voteActionRow.add(Buttons.gray(
                "distinguishedReverse_" + (votes - 5), Msg.of("agenda.vote.decreaseVotes.button"), lang(player)));
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), voteMessage, voteActionRow);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("distinguished_")
    public static void distinguished(ButtonInteractionEvent event, String buttonID, Player player, Game game) {
        String voteMessage = text(Msg.of("agenda.vote.chooseTotal"), player, game);
        String vote = buttonID.substring(buttonID.indexOf('_') + 1);
        int votes = Integer.parseInt(vote);
        List<Button> voteActionRow = getVoteButtonsVersion2(votes, votes + 5, lang(player));
        voteActionRow.add(Buttons.gray(
                "distinguishedReverse_" + votes, Msg.of("agenda.vote.decreaseVotes.button"), lang(player)));
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), voteMessage, voteActionRow);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveWithNoEffect")
    public static void resolveWithNoEffect(ButtonInteractionEvent event, Game game) {
        String voteMessage = text(Msg.of("agenda.resolve.noEffect"), game);
        String agendaCount = game.getStoredValue("agendaCount");
        int aCount;
        if (agendaCount.isEmpty()) {
            aCount = 1;
        } else {
            aCount = Integer.parseInt(agendaCount) + 1;
        }
        for (Player player : game.getRealPlayers()) {
            if (player.hasTech("thveylory")) {
                player.refreshTech("thveylory");

                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " "
                                + Texts.getBean().render(Msg.of("agenda.extra.readied"), Lang.of(game), game));
            }
        }
        List<Button> resActionRow = new ArrayList<>();
        boolean heroActive = VeylorLeadersHandler.isVeylorAgendaPhase(game)
                && game.getRealPlayers().stream().anyMatch(player -> player.hasLeaderUnlocked("veylorhero"));
        boolean veylorBtExtraAgenda = "yes".equals(game.getStoredValue("veylorBtExtraAgenda"));
        int agendaLimit = 2 + (heroActive ? 1 : 0) + (veylorBtExtraAgenda ? 1 : 0);
        boolean canRevealNextAgenda = aCount <= agendaLimit || game.isAbsolMode();
        boolean waitingForTightScheduling =
                canRevealNextAgenda && VeylorAbilitiesHandler.offerTightSchedulingRevealChoice(game, false);
        if (waitingForTightScheduling) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    game.getPing()
                            + (game.isFowMode()
                                    ? Texts.getBean().render(Msg.of("agenda.extra.noEffect"), Lang.of(game), game)
                                    : Texts.getBean()
                                            .render(Msg.of("agenda.extra.noEffectWait"), Lang.of(game), game)));
            ButtonHelper.deleteMessage(event);
            return;
        }
        SupportedLanguage lang = Lang.of(game);
        if (canRevealNextAgenda) {
            resActionRow.add(Buttons.blue(
                    "flip_agenda", Msg.of("agenda.resolve.flipAgenda.button").with("number", raw(aCount)), lang));
        }
        if (!game.isOmegaPhaseMode()) {
            Button proceedToStrategyPhase =
                    Buttons.green("proceed_to_strategy", Msg.of("agenda.resolve.proceedToStrategyPhase.button"), lang);
            resActionRow.add(proceedToStrategyPhase);
        } else {
            Button proceedToScoring =
                    Buttons.green("proceed_to_scoring", Msg.of("agenda.resolve.proceedToScoring.button"), lang);
            resActionRow.add(proceedToScoring);
        }
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), voteMessage, resActionRow);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("outcome_")
    public static void outcome(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        if (game.getLaws() != null
                && (game.getLaws().containsKey("rep_govt")
                        && game.getStoredValue("executiveOrder").isEmpty())) {
            player.resetSpentThings();
            player.addSpentThing("representative_1");
            String outcome = buttonID.substring(buttonID.indexOf('_') + 1);
            String formattedOutcome = getAgendaOutcomeName(game, outcome, true);
            String voteMessage = text(
                    Msg.of("agenda.vote.choseOutcomeOnly")
                            .with("outcome", raw(formattedOutcome))
                            .with("bold", game.getCurrentAgendaInfo().contains("Elect Strategy Card") ? "yes" : "no"),
                    player,
                    game);
            game.setStoredValue("latestOutcomeVotedFor" + player.getFaction(), outcome);
            game.setLatestOutcomeVotedFor(outcome);
            MessageHelper.sendMessageToChannel(event.getChannel(), voteMessage);
            proceedToFinalizingVote(game, player, event);
        } else {
            exhaustPlanetsForVotingVersion2(buttonID, event, game, player);
        }
    }

    @ButtonHandler("autoresolve_")
    static void autoResolve(@Nullable ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String result = buttonID.substring(buttonID.indexOf('_') + 1);
        if (result.contains("manual")) {
            if (game.getCurrentAgendaInfo().split("_").length < 2) {
                event.reply(text(Msg.of("agenda.resolve.windowClosed"), player, game))
                        .setEphemeral(true)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
                return;
            }

            if (result.contains("committee")) {
                if (game.isACInDiscard("Confounding") && game.isACInDiscard("Confusing")) {
                    MessageHelper.sendMessageToChannel(
                            game.getActionsChannel(),
                            text(
                                    withPlayer(
                                            Msg.of("agenda.committee.discardedLegalTextsGone"),
                                            player,
                                            PlayerForm.FACTION_EMOJI_OR_COLOR),
                                    game));
                } else {
                    MessageHelper.sendMessageToChannel(
                            game.getActionsChannel(),
                            text(
                                    withPlayer(
                                            Msg.of("agenda.committee.discardedLegalTextsPlayable"),
                                            player,
                                            PlayerForm.FACTION_EMOJI_OR_COLOR),
                                    game));
                    game.removeLaw(game.getLaws().get("committee"));
                    SupportedLanguage lang = Lang.of(game);
                    String message = text(Msg.of("agenda.shenanigans.confirmNoLegalTexts"), game);
                    Button noLegalText = Buttons.blue(
                            "generic_button_id_3", Msg.of("agenda.shenanigans.refuseLegalTexts.button"), lang);
                    String inDiscard = "";
                    if (game.isACInDiscard("Confounding")) {
                        message = text(Msg.of("agenda.shenanigans.confirmNoConfusing"), game);
                        noLegalText = Buttons.blue(
                                "generic_button_id_3", Msg.of("agenda.shenanigans.refuseConfusing.button"), lang);
                        inDiscard = "Confounding";
                    } else if (game.isACInDiscard("Confusing")) {
                        message = text(Msg.of("agenda.shenanigans.confirmNoConfounding"), game);
                        noLegalText = Buttons.blue(
                                "generic_button_id_3", Msg.of("agenda.shenanigans.refuseConfounding.button"), lang);
                        inDiscard = "Confusing";
                    }
                    List<Button> buttons = List.of(noLegalText);
                    MessageHelper.sendMessageToChannelWithPersistentReacts(
                            game.getMainGameChannel(),
                            message,
                            game,
                            buttons,
                            GameMessageType.AGENDA_CONFOUNDING_CONFUSING_LEGAL_TEXT);
                    if (!inDiscard.isEmpty()) {
                        MessageHelper.sendMessageToChannel(
                                game.getMainGameChannel(),
                                text(
                                        Msg.of("agenda.shenanigans.legalTextInDiscard")
                                                .with("card", inDiscard),
                                        game));
                    }
                }
            }
            String resMessage3 = text(Msg.of("agenda.resolve.chooseWinner"), game);
            List<Button> deadlyActionRow3 = AgendaRiderHelper.getAgendaButtons(null, game, "agendaResolution");
            deadlyActionRow3.add(
                    Buttons.red("resolveWithNoEffect", Msg.of("agenda.resolve.noResult.button"), Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(game.getActionsChannel(), resMessage3, deadlyActionRow3);
        }
        if (event != null) {
            ButtonHelper.deleteMessage(event);
        }
    }

    public static void drawAgenda(int count, boolean fromBottom, Game game, @NotNull Player player) {
        drawAgenda(count, fromBottom, game, player, false);
    }

    public static void drawAgenda(int count, Game game, @NotNull Player player) {
        drawAgenda(count, false, game, player, false);
    }

    public static void drawAgenda(int count, boolean fromBottom, Game game, @NotNull Player player, boolean discard) {
        if (game == null) return;
        SupportedLanguage language = Lang.of(player);
        String sb = Texts.getBean()
                .render(
                        withPlayer(Msg.of("agenda.draw.drawn"), player, PlayerForm.UNFOGGED)
                                .with("count", Arg.count(count)),
                        language,
                        game);

        MessageHelper.sendMessageToPlayerCardsInfoThread(player, sb);
        for (int i = 0; i < count; i++) {
            Map.Entry<String, Integer> entry = fromBottom ? game.drawBottomAgenda() : game.drawAgenda();
            if (entry != null) {
                AgendaModel agenda = Mapper.getAgenda(entry.getKey());
                List<MessageEmbed> agendaEmbed = Collections.singletonList(agenda.getRepresentationEmbed(language));

                List<Button> buttons = agendaButtons(agenda, entry.getValue(), discard, language);
                MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                        player.getCardsInfoThread(), null, agendaEmbed, buttons);
            }
        }
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player, text(Msg.of("agenda.draw.topOrderNote"), player, game));
    }

    private static void drawSpecificAgenda(String agendaID, Game game, @NotNull Player player) {
        if (game == null) return;
        SupportedLanguage language = Lang.of(player);
        String sb = Texts.getBean()
                .render(
                        withPlayer(Msg.of("agenda.draw.drawn"), player, PlayerForm.UNFOGGED)
                                .with("count", Arg.count(1)),
                        language,
                        game);

        MessageHelper.sendMessageToPlayerCardsInfoThread(player, sb);

        Map.Entry<String, Integer> entry = game.drawSpecificAgenda(agendaID);
        if (entry != null) {
            AgendaModel agenda = Mapper.getAgenda(entry.getKey());
            List<MessageEmbed> agendaEmbed = Collections.singletonList(agenda.getRepresentationEmbed(language));

            List<Button> buttons = agendaButtons(agenda, entry.getValue(), false, language);
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                    player.getCardsInfoThread(), null, agendaEmbed, buttons);
        }
    }

    private static List<Button> agendaButtons(AgendaModel agenda, Integer id, boolean discard, SupportedLanguage lang) {
        List<Button> buttons = new ArrayList<>();
        Button topButton = Buttons.green(
                        "topAgenda_" + id,
                        Msg.of("agenda.draw.putOnTop.button").with("agenda", raw(agenda.getName())),
                        lang)
                .withEmoji(Emoji.fromUnicode("🔼"));
        Button bottomButton = Buttons.red(
                        "bottomAgenda_" + id,
                        Msg.of("agenda.draw.putOnBottom.button").with("agenda", raw(agenda.getName())),
                        lang)
                .withEmoji(Emoji.fromUnicode("🔽"));
        Button discardButton = Buttons.red(
                        "discardAgenda_" + id,
                        Msg.of("agenda.draw.discard.button").with("agenda", raw(agenda.getName())),
                        lang)
                .withEmoji(Emoji.fromUnicode("🗑️"));

        buttons.add(topButton);
        if (!discard) {
            buttons.add(bottomButton);
        } else {
            buttons.add(discardButton);
        }
        return buttons;
    }

    public static void revealAgenda(
            GenericInteractionCreateEvent event, boolean revealFromBottom, Game game, MessageChannel channel) {
        if (game.getMainGameChannel() != null) {
            channel = game.getMainGameChannel();
        }
        if (!game.getStoredValue("lastAgendaReactTime").isEmpty()
                && (System.currentTimeMillis() - Long.parseLong(game.getStoredValue("lastAgendaReactTime")))
                        < 10 * 60 * 10) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), text(Msg.of("agenda.reveal.tooRecent"), game));
            return;
        }

        String agendaCount = game.getStoredValue("agendaCount");
        int aCount;
        if (agendaCount.isEmpty()) {
            aCount = 1;
        } else {
            aCount = Integer.parseInt(agendaCount) + 1;
        }
        if (aCount > 1 && VeylorAbilitiesHandler.offerTightSchedulingRevealChoice(game, revealFromBottom)) {
            MessageHelper.sendMessageToChannel(
                    channel,
                    game.getPing()
                            + (game.isFowMode()
                                    ? Texts.getBean().render(Msg.of("agenda.extra.wait"), Lang.of(game), game)
                                    : Texts.getBean().render(Msg.of("agenda.extra.waitVeylor"), Lang.of(game), game)));
            return;
        }
        game.setStoredValue("agendaCount", aCount + "");
        if (aCount == 1) {
            IxthLegendaryButtonHandler.offerWidmoreBack(game);
        }
        if (aCount == 1 && game.isShowBanners() && !game.isOmegaPhaseMode()) {
            BannerGenerator.drawPhaseBanner("agenda", game.getRound(), game.getActionsChannel());
        }

        CryypterHelper.checkEnvoyUnlocks(game);

        game.setStoredValue("AssassinatedReps", "");
        game.setStoredValue("riskedPredictive", "");
        game.setStoredValue("conspiratorsFaction", "");
        game.setStoredValue("resolvedAgendaId", "");
        game.setStoredValue("resolvedAgendaOutcome", "");
        String agendaID = game.revealAgenda(revealFromBottom);
        boolean action = false;
        if (!"action".equalsIgnoreCase(game.getPhaseOfGame())) {
            game.setPhaseOfGame("agendawaiting");
            if (aCount == 1) {
                GMService.logActivity(
                        game,
                        Texts.getBean()
                                .render(Msg.of("agenda.extra.log").with("round", game.getRound()), Lang.of(game), game),
                        true);
                FowCommunicationThreadService.checkAllCommThreads(game);
            }
        } else {
            action = true;
        }

        AgendaModel agendaModel = Mapper.getAgenda(agendaID);
        String agendaTarget = agendaModel.getTarget();
        String agendaType = agendaModel.getType();
        String agendaName = agendaModel.getName();
        boolean cov = false;

        if (isEmergencySession(agendaID)) {
            MessageHelper.sendMessageToChannel(
                    channel,
                    game.getPing() + " "
                            + Texts.getBean().render(Msg.of("agenda.extra.emergency"), Lang.of(game), game));
            AgendaEvents.discardedOnReveal(
                    game, agendaID, aCount, revealFromBottom, action, AgendaEvents.EMERGENCY_SESSION);
            aCount -= 1;
            game.setStoredValue("agendaCount", aCount + "");
            revealAgenda(event, revealFromBottom, game, channel);
            return;
        }
        snapshotAgendaStartVoteCounts(game);
        if (isElectLawWithoutLaws(game, agendaID, agendaTarget)) {
            MessageHelper.sendMessageToChannel(
                    channel,
                    text(
                            Msg.of("agenda.reveal.electLawNoLaws")
                                    .with("ping", raw(game.getPing()))
                                    .with("agenda", raw(agendaName)),
                            game));
            AgendaEvents.discardedOnReveal(game, agendaID, aCount, revealFromBottom, action, AgendaEvents.NO_LAWS);
            aCount -= 1;
            game.setStoredValue("agendaCount", aCount + "");
            revealAgenda(event, revealFromBottom, game, channel);
            return;
        }
        if (isElectSecretWithoutScoredSecrets(game, agendaTarget)) {
            MessageHelper.sendMessageToChannel(
                    channel,
                    text(
                            Msg.of("agenda.reveal.electSecretNoneScored")
                                    .with("ping", raw(game.getPing()))
                                    .with("agenda", raw(agendaName)),
                            game));
            AgendaEvents.discardedOnReveal(
                    game, agendaID, aCount, revealFromBottom, action, AgendaEvents.NO_SCORED_SECRETS);
            aCount -= 1;
            game.setStoredValue("agendaCount", aCount + "");
            revealAgenda(event, revealFromBottom, game, channel);
            return;
        }
        if (agendaName != null && !isCovertLegislation(agendaID)) {
            game.setCurrentAgendaInfo(agendaInfoFor(game, agendaID));
        } else {
            boolean notEmergency = false;
            String agendaName2 = agendaName;
            String agendaId2 = agendaID;
            while (!notEmergency) {
                if (isEmergencySession(agendaId2)) {
                    String emergencySession = game.revealAgenda(revealFromBottom);
                    AgendaEvents.discardedOnReveal(
                            game, emergencySession, aCount, revealFromBottom, action, AgendaEvents.EMERGENCY_SESSION);
                    MessageHelper.sendMessageToChannel(
                            channel,
                            game.getPing() + " "
                                    + Texts.getBean().render(Msg.of("agenda.extra.covert"), Lang.of(game), game));
                }
                String id2 = game.getNextAgenda(revealFromBottom);
                AgendaModel agendaDetails2 = Mapper.getAgenda(id2);
                agendaTarget = agendaDetails2.getTarget();
                agendaType = agendaDetails2.getType();
                agendaName2 = agendaDetails2.getName();
                agendaId2 = id2;
                notEmergency = !isEmergencySession(agendaId2);
                game.setCurrentAgendaInfo(agendaType + "_" + agendaTarget + "_CL_covert");
                if (isElectLawWithoutLaws(game, id2, agendaTarget)) {
                    notEmergency = false;
                    game.revealAgenda(revealFromBottom);
                    MessageHelper.sendMessageToChannel(
                            channel,
                            text(
                                    Msg.of("agenda.reveal.covertElectLawNoLaws")
                                            .with("ping", raw(game.getPing()))
                                            .with("agenda", raw(agendaName2)),
                                    game));
                    AgendaEvents.discardedOnReveal(
                            game, agendaID, aCount, revealFromBottom, action, AgendaEvents.HIDDEN_NO_LAWS);
                    aCount -= 1;
                    game.setStoredValue("agendaCount", aCount + "");
                    revealAgenda(event, revealFromBottom, game, channel);
                    return;
                }
                if (isElectSecretWithoutScoredSecrets(game, agendaTarget)) {
                    MessageHelper.sendMessageToChannel(
                            channel,
                            text(
                                    Msg.of("agenda.reveal.covertElectSecretNoneScored")
                                            .with("ping", raw(game.getPing()))
                                            .with("agenda", raw(agendaName2)),
                                    game));
                    notEmergency = false;
                    game.revealAgenda(revealFromBottom);
                    AgendaEvents.discardedOnReveal(
                            game, agendaID, aCount, revealFromBottom, action, AgendaEvents.HIDDEN_NO_SCORED_SECRETS);
                    aCount -= 1;
                    game.setStoredValue("agendaCount", aCount + "");
                    revealAgenda(event, revealFromBottom, game, channel);
                    return;
                }

                if (notEmergency) {
                    cov = true;

                    Player speaker = null;
                    if (game.getPlayer(game.getSpeakerUserID()) != null) {
                        speaker = game.getPlayers().get(game.getSpeakerUserID());
                    }
                    if (speaker != null) {
                        String sb = text(
                                withPlayer(Msg.of("agenda.reveal.covertHidden"), speaker, PlayerForm.UNFOGGED),
                                speaker,
                                game);
                        List<MessageEmbed> embeds =
                                List.of(Mapper.getAgenda(id2).getRepresentationEmbed(Lang.of(speaker)));
                        MessageHelper.sendMessageEmbedsToCardsInfoThread(speaker, sb, embeds);
                        if (revealFromBottom) {
                            id2 = game.revealAgenda(true);
                            game.putAgendaBackIntoDeckOnTop(id2);
                        }
                        game.drawAgenda();
                    }
                }
            }
        }
        game.setStoredValue("Pass On Shenanigans", "");
        game.setStoredValue("Abstain On Agenda", "");
        game.resetCurrentAgendaVotes();
        ThirtyKActionCardHooks.onAgendaVotesReset(game);
        game.setHasHackElectionBeenPlayed(false);
        game.removeStoredValue("hackElectionFaction");
        game.removeStoredValue("viabilityFavorXxcha");
        game.setPlayersWhoHitPersistentNoAfter("");
        game.setPlayersWhoHitPersistentNoWhen("");
        game.setLatestOutcomeVotedFor("");
        for (Player p2 : game.getRealPlayers()) {
            game.setStoredValue("latestOutcomeVotedFor" + p2.getFaction(), "");
            game.setStoredValue("preVoting" + p2.getFaction(), "");
        }
        GameMessageManager.remove(game.getName(), GameMessageType.AGENDA_WHEN);
        GameMessageManager.remove(game.getName(), GameMessageType.AGENDA_AFTER);

        if (!action) {
            BannerGenerator.drawAgendaBanner(aCount, game);
        }
        MessageEmbed agendaEmbed = agendaModel.getRepresentationEmbed(Lang.of(game));
        String revealMessage = text(Msg.of("agenda.reveal.revealed").with("ping", raw(game.getPing())), game);
        MessageHelper.sendMessageToChannelWithEmbed(channel, revealMessage, agendaEmbed);
        String revealNotes = AgendaRevealNotesService.buildNotes(game, agendaID);
        if (!revealNotes.isEmpty()) MessageHelper.sendMessageToChannel(channel, revealNotes);
        AgendaEvents.revealed(game, agendaID, aCount, revealFromBottom, action);
        if (TheodisiAgendaResolver.onAgendaRevealed(game, event, agendaID)) {
            revealAgenda(event, revealFromBottom, game, channel);
            return;
        }
        KaltrimUnitHandler.offerJewelOfTheRose(game, agendaID);
        WftvMonumentsHandler.clearRostrumOfDuesVotes(game);
        if (!action && aCount == 1) {
            VeylorAbilitiesHandler.offerTightScheduling(game);
        }

        AutoPingMetadataManager.setupAutoPing(game.getName());

        game.setStoredValue("lastAgendaReactTime", "" + System.currentTimeMillis());

        List<Button> proceedButtons = new ArrayList<>();
        String msg;

        if (action) {
            msg = Texts.getBean().render(Msg.of("agenda.extra.midir"), Lang.of(game), game);
            proceedButtons.add(Buttons.red("autoresolve_manual", Msg.of("agenda.extra.skip.button"), Lang.of(game)));
        } else {
            listVoteCount(game, channel);
            SupportedLanguage lang = Lang.of(game);
            msg = text(Msg.of("agenda.reveal.helpButtons"), game);
            proceedButtons.add(Buttons.red("proceedToVoting", Msg.of("agenda.reveal.skipWaiting.button"), lang));
            proceedButtons.add(Buttons.transaction(lang));
            if (!game.isHiddenAgendaMode()) proceedButtons.add(Buttons.ERASE_MY_VOTE);
            proceedButtons.add(Buttons.ERASE_MY_RIDERS);
            proceedButtons.add(Buttons.gray("refreshAgenda", Msg.of("agenda.reveal.refresh.button"), lang));
            proceedButtons.add(
                    Buttons.blue("pingNonresponders", Msg.of("agenda.reveal.pingNonResponders.button"), lang));
        }
        MessageHelper.sendMessageToChannelWithButtons(channel, msg, proceedButtons);
        AgendaWhensAftersHelper.eraseAgendaQueues(event, game);
        if (!action) {
            AgendaWhensAftersHelper.offerEveryonePrepassOnShenanigans(game);
            AgendaWhensAftersHelper.offerEveryoneWhensQueue(game);
            checkForAssigningGeneticRecombination(game);
            CryypterHelper.checkForAssigningMentakEnvoy(game);
            checkForPoliticalSecret(game);
        }
        if (cov) {
            agendaTarget = CryypterHelper.handleCovert(agendaTarget);
            MessageHelper.sendMessageToChannel(
                    channel,
                    text(
                            Msg.of("agenda.reveal.covertTarget")
                                    .with("ping", raw(game.getPing()))
                                    .with("target", raw(agendaTarget)),
                            game));
        }

        if (!action && aCount == 1) {
            pingAboutDebt(game);
            ButtonHelperFactionSpecific.offerKaltrimAmbassadors(game);
            String politicsHolder = "round" + game.getRound() + "PoliticsHolder";
            String key = "round" + game.getRound() + "AgendaPlacement";
            if (!game.getStoredValue(key).isEmpty() && !game.isFowMode()) {
                String message;
                message = text(
                        Msg.of("agenda.reveal.politicsOrder")
                                .with("holder", raw(game.getStoredValue(politicsHolder)))
                                .with(
                                        "known",
                                        game.getStoredValue(politicsHolder).isEmpty() ? "no" : "yes")
                                .with("order", raw(game.getStoredValue(key).replace("_", ", "))),
                        game);
                MessageHelper.sendMessageToChannel(channel, message);
            }
            if ("evenfall_sc".equalsIgnoreCase(game.getScSetID())) {
                for (Player player : game.getRealPlayers()) {
                    if (player.getPlanets().contains("mr")
                            || player.getPlanets().contains("mrte")) {
                        game.setSpeaker(player);
                        MessageHelper.sendMessageToChannel(
                                channel,
                                "## " + player.getRepresentation() + " "
                                        + Texts.getBean().render(Msg.of("agenda.extra.speaker"), Lang.of(game), game));
                    }
                }
            }
        }
        if (!action) {
            for (Player player : game.getRealPlayers()) {
                if (player.hasLeader("veylorcommander") && !player.hasLeaderUnlocked("veylorcommander")) {
                    MessageHelper.sendMessageToChannelWithButton(
                            player.getCardsInfoThread(),
                            player.getRepresentationUnfogged()
                                    + Texts.getBean().render(Msg.of("agenda.extra.veylor"), Lang.of(game), game),
                            VeylorLeadersHandler.offerVeylorCommanderUnlock(player));
                }
            }
        }
        for (Player player : game.getRealPlayers()) {
            if (!action
                    && game.playerHasLeaderUnlockedOrAlliance(player, "florzencommander")
                    && !ButtonHelperCommanders.resolveFlorzenCommander(player, game)
                            .isEmpty()
                    && aCount == 2) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged() + " "
                                + Texts.getBean().render(Msg.of("agenda.extra.florzen"), Lang.of(game), game),
                        ButtonHelperCommanders.resolveFlorzenCommander(player, game));
            }
        }
        if (!game.isFowMode() && !action) {
            game.setStoredValue(
                    "startTimeOfRound" + game.getRound() + "Agenda" + aCount, System.currentTimeMillis() + "");
            ButtonHelper.updateMap(
                    game,
                    event,
                    Msg.of("agenda.extra.start").with("number", aCount).with("name", agendaName));
        }
        if (game.getCurrentAgendaInfo().contains("Secret")) {
            StringBuilder summary =
                    new StringBuilder(text(Msg.of("agenda.reveal.scoredSecretsHeader"), game)).append("\n");
            for (Player p2 : game.getRealPlayers()) {
                for (String soID : p2.getSecretsScored().keySet()) {
                    SecretObjectiveModel so = Mapper.getSecretObjective(soID);
                    if (so != null) {
                        summary.append("- ");
                        if (!game.isFowMode()) summary.append(p2.getFactionEmoji());
                        summary.append(CardEmojis.SecretObjective)
                                .append("__**")
                                .append(so.getName())
                                .append("**__: ")
                                .append(so.getText())
                                .append('\n');
                    }
                }
            }
            MessageHelper.sendMessageToChannel(channel, summary.toString());
        }
        if (!cov
                && game.getCurrentAgendaInfo().startsWith("Law")
                && game.getLaws().size() == 2) {
            MessageHelper.sendMessageToChannel(channel, text(Msg.of("agenda.reveal.thirdLawReminder"), game));
        }
        RevenantLeadersHandler.offerRevVeylorCommanderPlanets(game);
        if (game.getLaws().size() > 2 && game.getStoredValue("executiveOrder").isEmpty()) {
            for (Player p : game.getRealPlayers()) {
                if (p.getSecretsUnscored().containsKey("dp")) {
                    MessageHelper.sendMessageToChannel(
                            p.getCardsInfoThread(),
                            text(
                                    withPlayer(Msg.of("agenda.reveal.dictatePolicyReminder"), p, PlayerForm.UNFOGGED),
                                    p,
                                    game));
                }
            }
        }
    }

    public static void listVoteCount(SlashCommandInteractionEvent event, Game game) {
        listVoteCount(game, event.getChannel());
    }

    public static void listVoteCount(Game game, MessageChannel channel) {
        MessageHelper.sendMessageToChannel(channel, getVoteCountMessage(game));
    }

    /** Post the vote count to the main game channel unless the game is in fog mode. */
    public static void listVoteCountIfUnfogged(Game game) {
        if (!game.isFowMode()) {
            listVoteCount(game, game.getMainGameChannel());
        }
    }

    static String getVoteCountMessage(Game game) {
        List<Player> orderList = getVotingOrder(game);
        int votes = 0;
        for (Player player : orderList) {
            if (!cannotVote(game, player)) {
                votes += getTotalVoteCount(game, player);
            }
        }
        boolean hideTotalVotes =
                game.getFowOption(FOWOption.HIDE_TOTAL_VOTES) || isRepresentativeGovernmentInEffect(game);
        boolean hideVoteOrder = game.getFowOption(FOWOption.HIDE_VOTE_ORDER);
        StringBuilder sb = new StringBuilder(text(Msg.of("agenda.voteCount.header"), game));
        if (!hideTotalVotes)
            sb.append("\n").append(text(Msg.of("agenda.voteCount.total").with("votes", raw(votes)), game));
        int itemNo = 1;
        // ensure correct numbering if message is broken into multiple chunks - haven't tested the threshold
        String format = orderList.size() > 12 ? "\n`%d.` " : "\n%d. ";
        for (Player player : orderList) {
            sb.append(String.format(format, itemNo));
            sb.append(hideVoteOrder ? "???" : player.getRepresentation(false, false));
            if (player.getUserID().equals(game.getSpeakerUserID())) sb.append(MiscEmojis.SpeakerToken);
            sb.append(getPlayerVoteText(game, player));
            itemNo++;
        }
        return sb.toString();
    }

    private static Map<String, Integer> getVoteCountByColor(Game game) {
        Map<String, Integer> voteCounts = new LinkedHashMap<>();
        for (Player player : getVotingOrder(game)) {
            if (player.getColor() != null && !player.getColor().isBlank()) {
                voteCounts.put(player.getColor(), getVoteTotal(player, game)[0]);
            }
        }
        return voteCounts;
    }

    private static void snapshotAgendaStartVoteCounts(Game game) {
        try {
            game.setStoredValue(
                    AGENDA_START_VOTE_COUNTS, JsonMapperManager.basic().writeValueAsString(getVoteCountByColor(game)));
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(game), "Could not snapshot agenda start vote counts", e);
        }
    }

    public static Map<String, Integer> getAgendaStartVoteCounts(Game game) {
        String value = game.getStoredValue(AGENDA_START_VOTE_COUNTS);
        if (value == null || value.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            return JsonMapperManager.basic().readValue(value, new TypeReference<LinkedHashMap<String, Integer>>() {});
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(game), "Could not read agenda start vote counts", e);
            return new LinkedHashMap<>();
        }
    }

    public static String getCurrentAgendaId(Game game) {
        String currentAgendaInfo = game.getCurrentAgendaInfo();
        if (currentAgendaInfo == null || currentAgendaInfo.isBlank()) {
            return null;
        }

        // Format: type_target_uniqueID_agendaID; the agenda ID itself may contain underscores.
        String[] parts = currentAgendaInfo.split("_", 4);
        if (parts.length < 4) {
            return null;
        }
        return Mapper.isValidAgenda(parts[3]) ? parts[3] : null;
    }

    private static boolean isRepresentativeGovernmentInEffect(Game game) {
        return game.getLaws() != null
                && game.getLaws().containsKey("rep_govt")
                && game.getStoredValue("executiveOrder").isEmpty();
    }

    public static void putTop(int agendaID, Game game) {
        boolean success = game.putAgendaTop(agendaID);
        if (game.isFowMode()) {
            return;
        }
        if (!success) {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(), text(Msg.of("agenda.errors.agendaNotFound"), game));
            return;
        }
        announceAgendaPlacement(game, text(Msg.of("agenda.placement.top"), game));
    }

    // The strat-thread fallback posts to the actions channel when no Politics thread exists (e.g. agenda-phase
    // cards like Intrigue), which would duplicate the announcement, so only echo to the thread when it exists.
    private static void announceAgendaPlacement(Game game, String message) {
        MessageHelper.sendMessageToChannel(game.getActionsChannel(), message);
        ThreadChannel politicsThread =
                ButtonHelper.getRightStratThread(game, ButtonHelper.getStratName("politics", game));
        if (politicsThread != null) {
            MessageHelper.sendMessageToChannel(politicsThread, message);
        }
    }

    public static void putBottom(int agendaID, Game game) {
        boolean success = game.putAgendaBottom(agendaID);
        if (game.isFowMode()) {
            return;
        }
        if (!success) {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(), text(Msg.of("agenda.errors.agendaNotFound"), game));
            return;
        }
        announceAgendaPlacement(game, text(Msg.of("agenda.placement.bottom"), game));
    }

    public static void putBottom(String agendaID, Game game) {
        boolean success = game.putAgendaBottom(agendaID);
        if (game.isFowMode()) {
            return;
        }
        if (!success) {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(), text(Msg.of("agenda.errors.agendaNotFound"), game));
        }
    }

    public static void showDiscards(Game game, GenericInteractionCreateEvent event) {
        Player actingPlayer = TestBedService.resolveActingPlayer(
                game, event, game.getPlayer(event.getUser().getId()));
        String viewerId = actingPlayer == null ? event.getUser().getId() : actingPlayer.getUserID();
        if (!RiftSetModeService.deckInfoAvailable(game, viewerId, event.getMessageChannel())) {
            return;
        }
        SupportedLanguage language = Lang.of(game);
        StringBuilder sb2 = new StringBuilder();
        String sb = Texts.getBean().render(Msg.of("agenda.discards.header"), language, game);
        Map<String, Integer> discardAgendas = game.getDiscardAgendas();
        List<MessageEmbed> agendaEmbeds = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : discardAgendas.entrySet()) {
            AgendaModel agenda = Mapper.getAgenda(entry.getKey());
            if (agenda == null) {
                BotLogger.error("showDiscards: unknown agenda id '" + entry.getKey() + "' in game " + game.getName());
                continue;
            }
            agendaEmbeds.add(agenda.getRepresentationEmbed(language));
            sb2.append(agenda.localizedName(language))
                    .append(" (ID: ")
                    .append(entry.getValue())
                    .append(")\n");
        }
        MessageHelper.sendMessageToChannelWithEmbeds(event.getMessageChannel(), sb, agendaEmbeds);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), sb2.toString());
    }

    public static void doResearch(GenericInteractionCreateEvent event, Game game) {
        List<Player> players = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.doesTileHaveWHs(game, tile.getPosition())) {
                for (Player p2 : game.getRealPlayers()) {
                    if (FoWHelper.playerHasShipsInSystem(p2, tile) && !players.contains(p2)) {
                        players.add(p2);
                    }
                }
            }
            if (FoWHelper.doesTileHaveAlphaOrBeta(game, tile.getPosition())) {
                UnitHolder uH = tile.getUnitHolders().get(Constants.SPACE);
                for (UnitKey key : uH.getUnitKeys()) {
                    game.getPlayerByUnitKey(key).ifPresent(p -> {
                        if (p.getUnitFromUnitKey(key).getIsShip()) {
                            int amt = uH.getUnitCount(key);
                            DestroyUnitService.destroyUnit(event, tile, game, key, amt, uH, false);
                        }
                    });
                }
            }
        }
        for (Player p2 : game.getRealPlayers()) {
            ButtonHelper.checkFleetInEveryTile(p2, game);
        }
        MessageHelper.sendMessageToChannelWithButtons(
                game.getMainGameChannel(),
                text(Msg.of("agenda.wormholeResearch.shipsRemoved"), game) + " \n"
                        + text(Msg.of("agenda.wormholeResearch.getTechnology"), game),
                List.of(Buttons.GET_A_TECH));
        Player nekro = Helper.getPlayerFromAbility(game, "propagation");
        if (game.isFowMode()) {
            for (Player p2 : players) {
                MessageHelper.sendMessageToChannel(
                        p2.getPrivateChannel(),
                        text(
                                Msg.of("agenda.wormholeResearch.mayResearch")
                                        .with("players", raw(p2.getRepresentation())),
                                p2,
                                game));
            }
        } else {
            StringBuilder researchers = new StringBuilder();
            for (Player p2 : players) {
                researchers.insert(0, p2.getRepresentation());
            }
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    text(Msg.of("agenda.wormholeResearch.mayResearch").with("players", raw(researchers)), game));
        }
        if (nekro != null && players.contains(nekro)) {
            Player player = nekro;
            List<Button> buttons = ButtonHelper.getGainCCButtons(player);
            String message2 = text(
                    withPlayer(Msg.of("agenda.rider.technology.propagation"), player, PlayerForm.REPRESENTATION)
                            .with("tokens", raw(player.getCCRepresentation())),
                    player,
                    game);
            MessageHelper.sendMessageToChannelWithButtons(nekro.getCorrectChannel(), message2, buttons);
            game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        }
    }

    public static void doSwords(Player player, GenericInteractionCreateEvent event, Game game) {
        List<String> planets = player.getPlanets();
        String ident = player.getFactionEmoji();
        StringBuilder message = new StringBuilder();
        int oldTg = player.getTg();
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                if (planets.contains(unitHolder.getName())) {
                    int numInf = unitHolder.getUnitCount(UnitType.Infantry, player);
                    UnitKey infKey = Units.getUnitKey(UnitType.Infantry, player.getColorID());
                    if (numInf > 0) {
                        int numTG = (numInf + 1) / 2;
                        int cTG = player.getTg();
                        int fTG = cTG + numTG;
                        player.setTg(fTG);
                        message.append(text(
                                        Msg.of("agenda.plowshares.converted")
                                                .with("player", raw(ident))
                                                .with("count", raw(numTG))
                                                .with(
                                                        "planet",
                                                        raw(Helper.getPlanetRepresentation(unitHolder.getName(), game)))
                                                .with("before", raw(cTG))
                                                .with("after", raw(fTG)),
                                        player,
                                        game))
                                .append(" \n");
                        DestroyUnitService.destroyUnit(event, tile, game, infKey, numTG, unitHolder, false);
                    }
                }
            }
        }

        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message.toString());
        ButtonHelperAgents.resolveArtunoCheck(player, player.getTg() - oldTg);
        ButtonHelperAbilities.pillageCheck(player, game);
    }

    public static void sendTopAgendaToCardsInfoSkipCovert(Game game, Player player) {
        sendTopAgendaToCardsInfoSkipCovert(game, player, 1);
    }

    public static void sendTopAgendaToCardsInfoSkipCovert(Game game, Player player, int count) {
        SupportedLanguage language = Lang.of(player);
        int covert = 0;
        for (int x = 0; x < count; x++) {
            StringBuilder sb = new StringBuilder();
            if (x == 0) {
                sb.append(text(Msg.of("agenda.look.topHeader"), player, game));
            } else {
                sb.append(text(Msg.of("agenda.look.locationHeader").with("location", raw(x + 1)), player, game));
            }
            String agendaID = game.lookAtTopAgenda(x + covert);
            MessageEmbed embed = null;
            if (game.getSentAgendas().get(agendaID) != null) {
                if (game.getCurrentAgendaInfo().contains("_CL_")
                        && game.getPhaseOfGame().startsWith("agenda")) {
                    sb.append(text(Msg.of("agenda.look.covertInSpeakersHand"), player, game));
                    sb.append(" ")
                            .append(text(Msg.of("agenda.look.showingNext"), player, game))
                            .append("\n");
                    agendaID = game.lookAtTopAgenda(x + 1);
                    covert = 1;

                    if (game.getSentAgendas().get(agendaID) != null) {
                        embed = AgendaModel.agendaIsInSomeonesHandEmbed(language);
                    } else if (agendaID != null) {
                        embed = Mapper.getAgenda(agendaID).getRepresentationEmbed(language);
                    }
                } else {
                    sb.append(text(Msg.of("agenda.look.inSomebodysHand"), player, game));
                }
            } else if (agendaID != null) {
                embed = Mapper.getAgenda(agendaID).getRepresentationEmbed(language);
            } else {
                sb.append(text(Msg.of("agenda.look.notFound"), player, game));
            }
            if (embed != null) {
                MessageHelper.sendMessageToChannelWithEmbed(player.getCardsInfoThread(), sb.toString(), embed);
            } else {
                MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), sb.toString());
            }
        }
    }

    @ButtonHandler("topAgenda_")
    public static void topAgenda(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        String agendaNumID = buttonID.substring(buttonID.indexOf('_') + 1);
        putTop(Integer.parseInt(agendaNumID), game);

        String key = "round" + game.getRound() + "AgendaPlacement";
        if (game.getStoredValue(key).isEmpty()) {
            game.setStoredValue(key, "top");
        } else {
            if (game.getStoredValue(key).contains("_")) {
                game.setStoredValue(key, game.getStoredValue(key).split("_")[1]);
            }
            game.setStoredValue(key, game.getStoredValue(key) + "_top");
        }

        recordPoliticsPlayer(game, player);

        AgendaModel agenda = Mapper.getAgenda(game.lookAtTopAgenda(0));
        Button reassign = reassignAgendaButton(agenda, player);
        MessageHelper.sendMessageToChannelWithButton(
                event.getChannel(),
                text(Msg.of("agenda.placement.putOnTop").with("agenda", raw(agenda.getName())), player, game),
                reassign);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("retrieveAgenda_")
    public static void retrieveAgenda(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String agendaID = buttonID.substring(buttonID.indexOf('_') + 1);
        drawSpecificAgenda(agendaID, game, player);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("discardAgenda_")
    public static void discardAgenda(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String agendaNumID = buttonID.substring(buttonID.indexOf('_') + 1);
        String agendaID = game.revealAgenda(false);
        AgendaModel agendaDetails = Mapper.getAgenda(agendaID);
        String agendaName = agendaDetails.getName();
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmojiOrColor() + "discarded " + agendaName + " using "
                        + (player.hasUnexhaustedLeader("yssarilagent") ? "Clever Clever " : "")
                        + "Allant, the Edyn" + (player.hasUnexhaustedLeader("yssarilagent") ? "/Yssaril" : "")
                        + " agent.");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("bottomAgenda_")
    public static void bottomAgenda(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        String agendaNumID = buttonID.substring(buttonID.indexOf('_') + 1);
        putBottom(Integer.parseInt(agendaNumID), game);
        AgendaModel agenda = Mapper.getAgenda(game.lookAtBottomAgenda(0));
        Button reassign = reassignAgendaButton(agenda, player);
        MessageHelper.sendMessageToChannelWithButton(
                event.getChannel(),
                text(Msg.of("agenda.placement.putOnBottom").with("agenda", raw(agenda.getName())), player, game),
                reassign);
        String key = "round" + game.getRound() + "AgendaPlacement";
        if (game.getStoredValue(key).isEmpty()) {
            game.setStoredValue(key, "bottom");
        } else {
            if (game.getStoredValue(key).contains("_")) {
                game.setStoredValue(key, game.getStoredValue(key).split("_")[1]);
            }
            game.setStoredValue(key, game.getStoredValue(key) + "_bottom");
        }

        recordPoliticsPlayer(game, player);
        ButtonHelper.deleteMessage(event);
    }

    private static Button reassignAgendaButton(AgendaModel agenda, Player player) {
        return Buttons.gray(
                "retrieveAgenda_" + agenda.getAlias(),
                Msg.of("agenda.placement.reassign.button").with("agenda", raw(agenda.getName())),
                lang(player));
    }

    private static void recordPoliticsPlayer(Game game, Player player) {
        String politicsHolder = "round" + game.getRound() + "PoliticsHolder";
        if (game.getStoredValue(politicsHolder).isEmpty()) {
            game.setStoredValue(politicsHolder, player.getRepresentation(false, false));
        }
    }

    @ButtonHandler("proceedToVoting")
    public static void proceedToVoting(ButtonInteractionEvent event, Game game, Player player) {
        String msg;
        if (player != null) {
            msg = text(
                            withPlayer(Msg.of("agenda.vote.skippedToVotingBy"), player, PlayerForm.REPRESENTATION),
                            player,
                            game)
                    + " ";
        } else {
            msg = text(Msg.of("agenda.vote.skippedToVoting"), game) + " ";
        }
        MessageHelper.sendMessageToChannel(event.getChannel(), msg);
        try {
            startTheVoting(game);
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(event, game), "Could not start the voting", e);
        }
    }

    @ButtonHandler("resolveVeto")
    public static void resolveVeto(ButtonInteractionEvent event, Game game, Player player) {
        discardRevealedAgenda(event, game, player, AgendaEvents.VETO);
    }

    public static void discardRevealedAgenda(ButtonInteractionEvent event, Game game, Player player, String reason) {
        AgendaEvents.discarded(game, player, getCurrentAgendaId(game), reason);
        String agendaCount = game.getStoredValue("agendaCount");
        int aCount;
        if (agendaCount.isEmpty()) {
            aCount = 0;
        } else {
            aCount = Integer.parseInt(agendaCount) - 1;
        }
        game.setStoredValue("agendaCount", aCount + "");
        String agendaid = game.getCurrentAgendaInfo().split("_")[2];
        if ("CL".equalsIgnoreCase(agendaid)) {
            String id2 = game.revealAgenda(false);
            AgendaModel agendaDetails = Mapper.getAgenda(id2);
            String agendaName = agendaDetails.getName();
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    text(Msg.of("agenda.reveal.hiddenAgendaWas").with("agenda", raw(agendaName)), game));
        }
        flipAgenda(event, game);
    }

    public static boolean isEmergencySession(String agendaID) {
        return EMERGENCY_SESSION_IDS.contains(agendaID);
    }

    public static boolean isCovertLegislation(String agendaID) {
        return COVERT_LEGISLATION_IDS.contains(agendaID);
    }

    public static boolean isElectLawWithoutLaws(Game game, String agendaID, String agendaTarget) {
        boolean electsLaw =
                agendaTarget.toLowerCase().contains("elect law") || "constitution".equalsIgnoreCase(agendaID);
        return electsLaw && game.getLaws().isEmpty();
    }

    public static boolean isElectSecretWithoutScoredSecrets(Game game, String agendaTarget) {
        return agendaTarget.toLowerCase().contains("secret objective") && game.getScoredSecrets() < 1;
    }

    public static String agendaInfoFor(Game game, String agendaID) {
        AgendaModel agenda = Mapper.getAgenda(agendaID);
        return agenda.getType() + "_" + agenda.getTarget() + "_"
                + game.getDiscardAgendas().get(agendaID) + "_" + agendaID;
    }

    @ButtonHandler("flip_agenda")
    private static void flipAgenda(ButtonInteractionEvent event, Game game) {
        if (VoiceOfArvidHandler.holdsFirstFlip(game, event)) return;

        if ("agendas_br".equalsIgnoreCase(game.getAgendaDeckID())) {
            String mandateID = game.getMandates().getFirst();
            AgendaModel agenda = Mapper.getAgenda(mandateID);
            MessageHelper.sendMessageToChannelWithEmbed(
                    game.getSpeaker().getCardsInfoThread(),
                    game.getSpeaker().getRepresentation() + " "
                            + Texts.getBean().render(Msg.of("agenda.extra.mandate"), Lang.of(game), game),
                    agenda.getRepresentationEmbed(Lang.of(game.getSpeaker())));
        } else {
            revealAgenda(event, false, game, event.getChannel());
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("hack_election")
    public static void hackElection(ButtonInteractionEvent event, Game game) {
        game.setHasHackElectionBeenPlayed(false);
        game.removeStoredValue("hackElectionFaction");
        MessageHelper.sendMessageToChannel(event.getChannel(), text(Msg.of("agenda.hackElection.reset"), game));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("refreshVotes_")
    public static void refreshVotes(GenericInteractionCreateEvent event, Game game, Player player, String buttonID) {
        String votes = buttonID.replace("refreshVotes_", "");
        List<Button> voteActionRow = Helper.getPlanetRefreshButtons(player, game);
        Button concludeRefreshing = Buttons.red(
                player.factionButtonChecker() + "votes_" + votes,
                Msg.of("agenda.vote.doneReadying.button"),
                lang(player));
        voteActionRow.add(concludeRefreshing);
        String voteMessage2 = text(Msg.of("agenda.vote.readyPlanets"), player, game);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), voteMessage2, voteActionRow);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("forceAbstainForPlayer_")
    public static void forceAbstainForPlayer(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        String faction = buttonID.replace("forceAbstainForPlayer_", "");
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                text(
                        Msg.of("agenda.vote.forcefullyAbstained")
                                .with("fog", game.isFowMode() ? "yes" : "no")
                                .with("target", raw(game.isFowMode() ? "" : p2.getRepresentation()))
                                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING)),
                        game));
        resolvingAnAgendaVote("resolveAgendaVote_0", event, game, p2, AgendaEvents.FORCED_ABSTENTION);
    }

    @ButtonHandler("eraseMyVote")
    public static void eraseMyVote(Player player, Game game) {
        if ("agendaWaiting".equalsIgnoreCase(game.getPhaseOfGame())) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), text(Msg.of("agenda.vote.cannotEraseYet"), player, game));
            return;
        }
        String pfaction = player.getFaction();
        if (game.isFowMode()) {
            pfaction = player.getColor();
        }
        Helper.refreshPlanetsOnTheRevote(player, game);
        eraseVotesOfFaction(game, pfaction);
        game.setStoredValue("preVoting" + player.getFaction(), "");
        String eraseMsg = text(withPlayer(Msg.of("agenda.vote.erased"), player, PlayerForm.FACTION_EMOJI), player, game)
                + "\n\n" + AgendaSummaryHelper.getSummaryOfVotes(game, true);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), eraseMsg);
        SupportedLanguage lang = lang(player);
        Button vote = Buttons.blue(
                player.factionButtonChecker() + "vote", chooseToVoteButton(player.getFlexibleDisplayName()), lang);
        Button abstain = Buttons.red(
                player.factionButtonChecker() + "resolveAgendaVote_0",
                chooseToAbstainButton(player.getFlexibleDisplayName(), false, true),
                lang);
        Button forcedAbstain =
                Buttons.gray("forceAbstainForPlayer_" + player.getFaction(), forceAbstainButton(true), lang);

        String buttonMsg = text(Msg.of("agenda.vote.voteAgain"), player, game);
        List<Button> buttons = Arrays.asList(vote, abstain, forcedAbstain);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), buttonMsg, buttons);
    }

    public static void ministerOfIndustryCheck(
            Player player, Game game, Tile tile, GenericInteractionCreateEvent event) {

        if (tile.isScar(game)) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    text(
                            withPlayer(Msg.of("agenda.entropicScar.spaceDock"), player, PlayerForm.UNFOGGED),
                            player,
                            game));
        }
        if (IsPlayerElectedService.isPlayerElected(game, player, "minister_industry") && !tile.isScar(game)) {
            String msg = text(
                    withPlayer(Msg.of("agenda.ministerOfIndustry.build"), player, PlayerForm.UNFOGGED)
                            .with("tile", raw(tile.getRepresentationForButtons(game, player)))
                            .with("production", raw(Helper.getProductionValue(player, game, tile, false))),
                    player,
                    game);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    msg,
                    Helper.getPlaceUnitButtons(event, player, game, tile, "ministerBuild", "place"));
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    text(
                            withPlayer(
                                    Msg.of("agenda.ministerOfIndustry.opportunity"),
                                    player,
                                    PlayerForm.REPRESENTATION_NO_PING),
                            player,
                            game));
        }
        if (player.hasAbility("quantum_fabrication") && !tile.isScar(game)) {
            XanAbilityHandler.offerQuantumFabrication(player, game, event, tile);
        }
    }

    private static Msg withPlayer(Msg msg, Player player, PlayerForm form) {
        return msg.with("player", Arg.player(player, form));
    }

    private static SupportedLanguage lang(Player player) {
        return Lang.forCorrectChannel(player);
    }

    private static String text(Msg msg, Player player, Game game) {
        return Texts.getBean().render(msg, lang(player), game);
    }

    private static String text(Msg msg, Game game) {
        return Texts.getBean().render(msg, Lang.of(game), game);
    }

    private static Arg.Value raw(Object value) {
        return Arg.raw(String.valueOf(value));
    }
}
