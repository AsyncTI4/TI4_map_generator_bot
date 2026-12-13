package ti4.discord.interactions.buttons.handlers.agenda;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.RelitigateLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.AbolishmentAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.AbsolAbolishmentAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.AbsolArtifactAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.AbsolChecksAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.AbsolConstitutionAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.AbsolMeasuresAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.AbsolSeedsAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.AgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.ArmsReductionAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.ArticlesOfWarAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.ArtifactAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.ChecksAndBalancesFlagAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.ClandestineAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.ConstitutionAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.ConventionsAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.CrisisAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.DefenseActAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.DisarmamentAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.EconomicEqualityAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.ElectSecretAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.ExecutionDirectiveAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.GrantReallocationAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.IncentiveAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.MinisterAntiquitiesAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.MiscountMessageAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.MonumentsAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.MutinyAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.NexusAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.PlowsharesAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.PoliticalCensureAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.RearmamentAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.RedistributionAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.RegulationsAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.RepresentativeGovernmentAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.RevolutionFlagAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.SanctionsAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.SchematicsAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.SeedEmpireAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.SharedResearchAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.StandardizationAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.TheodisiAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.TravelBanAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.UnconventionalAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.VoiceOfTheCouncilLawAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.WarrantAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.WormholeReconAgendaResolver;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.WormholeResearchAgendaResolver;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorLeadersHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.helpers.AgendaHistory;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.helpers.thirtyk.ThirtyKActionCardHooks;
import ti4.helpers.thirtyk.ThirtyKSecretHooks;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.Mapper;
import ti4.service.fow.RiftSetModeService;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.objectives.fog.FogSecretHooks;
import ti4.service.turn.StartTurnService;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;

@UtilityClass
public class AgendaResolveButtonHandler {
    private static final Map<String, AgendaResolver> AGENDA_HANDLERS = new LinkedHashMap<>();

    static {
        AGENDA_HANDLERS.put("absol_checks", new AbsolChecksAgendaResolver());
        AGENDA_HANDLERS.put("absol_constitution", new AbsolConstitutionAgendaResolver());
        AGENDA_HANDLERS.put("absol_artifact", new AbsolArtifactAgendaResolver());
        AGENDA_HANDLERS.put("absol_measures", new AbsolMeasuresAgendaResolver());
        AGENDA_HANDLERS.put("absol_seeds", new AbsolSeedsAgendaResolver());
        AGENDA_HANDLERS.put("absol_censure", new PoliticalCensureAgendaResolver("absol_censure"));
        AGENDA_HANDLERS.put("absol_abolishment", new AbsolAbolishmentAgendaResolver());
        AGENDA_HANDLERS.put("absol_miscount", new MiscountMessageAgendaResolver("absol_miscount"));
        AGENDA_HANDLERS.put("little_omega_artifact", new ArtifactAgendaResolver("little_omega_artifact"));
        AGENDA_HANDLERS.put("voice_of_the_council", new VoiceOfTheCouncilLawAgendaResolver());

        AGENDA_HANDLERS.put("abolishment", new AbolishmentAgendaResolver());
        AGENDA_HANDLERS.put("arms_reduction", new ArmsReductionAgendaResolver());
        AGENDA_HANDLERS.put("articles_war", new ArticlesOfWarAgendaResolver());
        AGENDA_HANDLERS.put("artifact", new ArtifactAgendaResolver("artifact"));
        AGENDA_HANDLERS.put("censure", new PoliticalCensureAgendaResolver("censure"));
        AGENDA_HANDLERS.put("checks", new ChecksAndBalancesFlagAgendaResolver());
        AGENDA_HANDLERS.put("cladenstine", new ClandestineAgendaResolver());
        AGENDA_HANDLERS.put("conventions", new ConventionsAgendaResolver());
        AGENDA_HANDLERS.put("constitution", new ConstitutionAgendaResolver());
        AGENDA_HANDLERS.put("crisis", new CrisisAgendaResolver());
        AGENDA_HANDLERS.put("defense_act", new DefenseActAgendaResolver());
        AGENDA_HANDLERS.put("disarmament", new DisarmamentAgendaResolver());
        AGENDA_HANDLERS.put("economic_equality", new EconomicEqualityAgendaResolver());
        AGENDA_HANDLERS.put("execution", new ExecutionDirectiveAgendaResolver());
        AGENDA_HANDLERS.put("grant_reallocation", new GrantReallocationAgendaResolver());
        AGENDA_HANDLERS.put("incentive", new IncentiveAgendaResolver());
        AGENDA_HANDLERS.put("minister_antiquities", new MinisterAntiquitiesAgendaResolver());
        AGENDA_HANDLERS.put("miscount", new MiscountMessageAgendaResolver("miscount"));
        AGENDA_HANDLERS.put("mutiny", new MutinyAgendaResolver());
        AGENDA_HANDLERS.put("nexus", new NexusAgendaResolver());
        AGENDA_HANDLERS.put("plowshares", new PlowsharesAgendaResolver());
        AGENDA_HANDLERS.put("rearmament", new RearmamentAgendaResolver());
        AGENDA_HANDLERS.put("redistribution", new RedistributionAgendaResolver());
        AGENDA_HANDLERS.put("regulations", new RegulationsAgendaResolver());
        AGENDA_HANDLERS.put("rep_govt", new RepresentativeGovernmentAgendaResolver());
        AGENDA_HANDLERS.put("revolution", new RevolutionFlagAgendaResolver());
        AGENDA_HANDLERS.put("sanctions", new SanctionsAgendaResolver());
        AGENDA_HANDLERS.put("schematics", new SchematicsAgendaResolver());
        AGENDA_HANDLERS.put("secret", new ElectSecretAgendaResolver());
        AGENDA_HANDLERS.put("seed_empire", new SeedEmpireAgendaResolver());
        AGENDA_HANDLERS.put("shared_research", new SharedResearchAgendaResolver());
        AGENDA_HANDLERS.put("standardization", new StandardizationAgendaResolver());
        AGENDA_HANDLERS.put("travel_ban", new TravelBanAgendaResolver());
        AGENDA_HANDLERS.put("unconventional", new UnconventionalAgendaResolver());
        AGENDA_HANDLERS.put("warrant", new WarrantAgendaResolver());
        AGENDA_HANDLERS.put("wormhole_recon", new WormholeReconAgendaResolver());
        AGENDA_HANDLERS.put("wormhole_research", new WormholeResearchAgendaResolver());

        AGENDA_HANDLERS.put("districtredraw", new TheodisiAgendaResolver("districtredraw"));
        AGENDA_HANDLERS.put("reappropriation", new TheodisiAgendaResolver("reappropriation"));
        AGENDA_HANDLERS.put("peacesummit", new TheodisiAgendaResolver("peacesummit"));
        AGENDA_HANDLERS.put("pirateuprising", new TheodisiAgendaResolver("pirateuprising"));
        AGENDA_HANDLERS.put("culturalredistribution", new TheodisiAgendaResolver("culturalredistribution"));
        AGENDA_HANDLERS.put("ministercontrol", new TheodisiAgendaResolver("ministercontrol"));
        AGENDA_HANDLERS.put("ministerrelations", new TheodisiAgendaResolver("ministerrelations"));
        AGENDA_HANDLERS.put("ministerthrone", new TheodisiAgendaResolver("ministerthrone"));
        AGENDA_HANDLERS.put("ministerfools", new TheodisiAgendaResolver("ministerfools"));
        AGENDA_HANDLERS.put("darkinvasion", new TheodisiAgendaResolver("darkinvasion"));
        AGENDA_HANDLERS.put("fleetpoolingenforcement", new TheodisiAgendaResolver("fleetpoolingenforcement"));
        AGENDA_HANDLERS.put("lightspeedregulations", new TheodisiAgendaResolver("lightspeedregulations"));
        AGENDA_HANDLERS.put("freemarketcapitalism", new TheodisiAgendaResolver("freemarketcapitalism"));
        AGENDA_HANDLERS.put("legislativeanarchy", new TheodisiAgendaResolver("legislativeanarchy"));
        AGENDA_HANDLERS.put("reelectioncampaign", new TheodisiAgendaResolver("reelectioncampaign"));
        AGENDA_HANDLERS.put("falseprophets", new TheodisiAgendaResolver("falseprophets"));
        AGENDA_HANDLERS.put("opensourcerobotics", new TheodisiAgendaResolver("opensourcerobotics"));
        AGENDA_HANDLERS.put("explorationcharter", new TheodisiAgendaResolver("explorationcharter"));
        AGENDA_HANDLERS.put("privateequity", new TheodisiAgendaResolver("privateequity"));
        AGENDA_HANDLERS.put("acculturation", new TheodisiAgendaResolver("acculturation"));

        AGENDA_HANDLERS.put("cathedralofixth", new MonumentsAgendaResolver("cathedralofixth"));
        AGENDA_HANDLERS.put("ministerofculture", new MonumentsAgendaResolver("ministerofculture"));
    }

    @ButtonHandler("agendaResolution_")
    public static void resolveAgenda(Game game, String buttonID, ButtonInteractionEvent event) {
        String winner = buttonID.substring(buttonID.indexOf('_') + 1);
        String agendaId = game.getCurrentAgendaInfo().split("_")[2];
        if (guardDoublePress(game, winner, agendaId)) return;
        int aID = computeAgendaNumericId(game, agendaId);
        String agID = getAgendaId(game, aID);
        String agendaName = StringUtils.defaultString(Mapper.getAgendaTitleNoCap(agID));
        // Keyed by the id the web state reads back (for Covert Legislation that is "covert", not the hidden agenda).
        game.setStoredValue("resolvedAgendaId", StringUtils.defaultString(AgendaHelper.getCurrentAgendaId(game)));
        game.setStoredValue("resolvedAgendaOutcome", winner);
        AgendaHistory.recordResolved(game, StringUtils.defaultString(AgendaHelper.getCurrentAgendaId(game)), winner);
        GameEventService.commit(
                game,
                GameEventType.AGENDA_RESOLVED,
                null,
                Map.of(
                        "agendaId", agID,
                        "agendaName", agendaName,
                        "outcome", winner,
                        "votes", game.getCurrentAgendaVotes()));

        // Pre-resolution
        handlePredictiveIntelligence(game, winner);

        // Resolution
        handleLaw(game, event, aID, winner);
        AgendaResolver handler = AGENDA_HANDLERS.get(agID.toLowerCase());
        // NOTE: not every agenda has a 'handler'. Some agendas just add the law (from handleLaw above) and that's it.
        if (handler != null) {
            handler.handle(game, event, aID, winner);
        }
        RiftSetModeService.resolveRiftSetCrucible(agID, game.getPlayerFromColorOrFaction(winner), game);

        // Post-resolution
        if (game.getCurrentAgendaInfo().contains("Secret")) {
            handleSecretToPublicLaw(game, aID, winner, event);
        }
        if (!game.getLaws().isEmpty()) {
            CommanderUnlockCheckService.checkAllPlayersInGame(game, "edyn");
        }
        List<Player> riders = AgendaHelper.getWinningRiders(winner, game, event);
        ThirtyKActionCardHooks.resolveAgendaPredictions(game, winner, event);
        List<Player> voters = AgendaHelper.getWinningVoters(winner, game);
        AgendaHelper.getPlayersWhoCastLosingVotes(winner, game)
                .forEach(player -> CommanderUnlockCheckService.checkPlayer(player, "revenantveylor"));
        VeylorLeadersHandler.resolveVeylorHeroLosingVote(game, winner);
        VeylorAbilitiesHandler.resolveLobbyistDues(event, game, winner);
        VeylorLeadersHandler.resolveVeylorCommanderLosingVote(event, game, winner);
        notifyIndoctrinationTeam(game, voters);
        checkFlorzenUnlock(voters, riders);
        processRiders(game, riders);
        ThirtyKSecretHooks.onAgendaResolved(game);
        FogSecretHooks.onAgendaResolved(game, winner);
        Msg resMes = buildResolutionMessage(game, winner);
        int aCount = computeNextAgendaCount(game);
        List<Button> buttons = buildNextButtons(game, aCount);
        String voteMessage = buildVoteMessage(game, aCount);
        boolean isMiscount = "miscount".equalsIgnoreCase(agID) || "absol_miscount".equalsIgnoreCase(agID);
        boolean waitingForTightScheduling = !isMiscount
                && buttons.stream().anyMatch(button -> "flip_agenda".equals(button.getCustomId()))
                && VeylorAbilitiesHandler.offerTightSchedulingRevealChoice(game, false);
        if (!isMiscount) {
            if (waitingForTightScheduling) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        AgendaTexts.text(resMes, game) + "\n" + game.getPing() + " "
                                + Texts.getBean().render(Msg.of("agenda.outcome.wait"), Lang.of(game), game));
            } else {
                sendNextStepUi(game, event, resMes, voteMessage, buttons);
            }
        } else {
            handleMiscountRevote(game, winner, event);
        }
        ButtonHelper.deleteMessage(event);
    }

    private static boolean guardDoublePress(Game game, String winner, String agendaId) {
        String key = "agendaRes" + game.getRound() + game.getDiscardAgendas().size()
                + game.getLaws().size();
        if (game.getStoredValue(key).equalsIgnoreCase(winner + agendaId)) {
            AgendaTexts.toGame(game, Msg.of("agenda.resolve.doublePress"));
            return true;
        }
        game.setStoredValue(key, winner + agendaId);
        return false;
    }

    private static int computeAgendaNumericId(Game game, String agendaid) {
        if ("CL".equalsIgnoreCase(agendaid)) {
            String id2 = game.revealAgenda(false);
            Map<String, Integer> discardAgendas = game.getDiscardAgendas();
            AgendaModel agendaDetails = Mapper.getAgenda(id2);
            String agendaName = agendaDetails.getName();
            AgendaTexts.toGame(game, AgendaTexts.withRaw(Msg.of("agenda.resolve.hiddenAgenda"), "agenda", agendaName));
            MessageHelper.sendMessageToChannelWithEmbed(
                    game.getMainGameChannel(),
                    AgendaTexts.text(Msg.of("agenda.resolve.hiddenAgenda.title"), game),
                    agendaDetails.getRepresentationEmbed());
            return discardAgendas.get(id2);
        } else {
            return Integer.parseInt(agendaid);
        }
    }

    private static String getAgendaId(Game game, int agendaNumericId) {
        Map<String, Integer> discardAgendas = game.getDiscardAgendas();
        for (Map.Entry<String, Integer> agendas : discardAgendas.entrySet()) {
            Integer value = agendas.getValue();
            if (Integer.valueOf(agendaNumericId).equals(value)) {
                return agendas.getKey();
            }
        }
        return "";
    }

    private static void handlePredictiveIntelligence(Game game, String winner) {
        List<Player> predictiveCheck = AgendaHelper.getLosingVoters(winner, game);
        AgendaHelper.atokeraCommanderUnlockCheck(game);
        for (Player playerWL : predictiveCheck) {
            if (game.getStoredValue("riskedPredictive").contains(playerWL.getFaction()) && playerWL.hasTech("pi")) {
                playerWL.exhaustTech("pi");
                MessageHelper.sendMessageToCorrectChannel(
                        playerWL,
                        AgendaTexts.withPlayer(
                                Msg.of("agenda.resolve.predictiveIntelligence"), playerWL, PlayerForm.REPRESENTATION));
            }
        }
        game.setStoredValue("riskedPredictive", "");
    }

    private static void handleLaw(Game game, ButtonInteractionEvent event, int aID, String winner) {
        if (!game.getCurrentAgendaInfo().startsWith("Law")) {
            return;
        }
        if (game.getCurrentAgendaInfo().contains("For")) {
            if (!"for".equalsIgnoreCase(winner)) return;
            game.addLaw(aID, null);
            AgendaTexts.toChannel(
                    event.getChannel(),
                    game,
                    AgendaTexts.withRaw(Msg.of("agenda.resolve.lawAdded"), "gamePing", game.getPing()));
            return;
        }
        game.addLaw(aID, winner);
        AgendaTexts.toChannel(
                event.getChannel(),
                game,
                AgendaTexts.withRaw(Msg.of("agenda.resolve.lawAddedElected"), "elected", winner));
    }

    private static void handleSecretToPublicLaw(Game game, int aID, String winner, ButtonInteractionEvent event) {
        game.addLaw(aID, Mapper.getSecretObjectivesJustNames().get(winner));
        Player playerWithSO = null;
        int soID = 0;
        for (Map.Entry<String, Player> playerEntry : game.getPlayers().entrySet()) {
            Player player_ = playerEntry.getValue();
            Map<String, Integer> secretsScored = new LinkedHashMap<>(player_.getSecretsScored());
            for (Map.Entry<String, Integer> soEntry : secretsScored.entrySet()) {
                if (soEntry.getKey().equals(winner)) {
                    playerWithSO = player_;
                    soID = soEntry.getValue();
                    break;
                }
            }
        }
        if (playerWithSO == null) {
            AgendaTexts.toChannel(event.getChannel(), game, Msg.of("agenda.resolve.secret.playerNotFound"));
            return;
        }
        if (winner.isEmpty()) {
            AgendaTexts.toChannel(event.getChannel(), game, Msg.of("agenda.resolve.secret.notScored"));
            return;
        }
        game.addToSoToPoList(winner);
        playerWithSO.removeSecretScored(soID);
        Integer poIndex = game.addCustomPO(Mapper.getSecretObjectivesJustNames().get(winner), 1);
        game.scorePublicObjective(playerWithSO.getUserID(), poIndex);
        Msg madePublic = AgendaTexts.withPlayer(
                        Msg.of("agenda.resolve.secret.madePublic"), playerWithSO, PlayerForm.UNFOGGED)
                .with(
                        "objective",
                        Arg.raw(String.valueOf(
                                Mapper.getSecretObjectivesJustNames().get(winner))))
                .with("index", Arg.raw(String.valueOf(poIndex)))
                .with("fow", game.isFowMode() ? "yes" : "no");
        AgendaTexts.toChannel(event.getChannel(), game, madePublic);
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, playerWithSO, event);
    }

    private static void notifyIndoctrinationTeam(Game game, List<Player> voters) {
        for (Player voter : voters) {
            if (voter.hasTech("dskyrog")) {
                MessageHelper.sendMessageToChannel(
                        voter.getCorrectChannel(),
                        voter.getFactionEmoji() + " "
                                + Texts.getBean().render(Msg.of("agenda.outcome.infantry"), Lang.of(game), game));
                List<Button> buttons = new ArrayList<>(
                        Helper.getPlanetPlaceUnitButtons(voter, game, "2gf", "placeOneNDone_skipbuild"));
                MessageHelper.sendMessageToChannelWithButtons(
                        voter.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("agenda.outcome.place"), Lang.of(game), game),
                        buttons);
            }
        }
    }

    private static void checkFlorzenUnlock(List<Player> voters, List<Player> riders) {
        List<Player> everyone = new ArrayList<>(voters);
        everyone.addAll(riders);
        for (Player player : everyone) {
            CommanderUnlockCheckService.checkPlayer(player, "florzen");
        }
    }

    private static void processRiders(Game game, List<Player> riders) {
        Player machinations = null;
        for (Player rid : riders) {
            Msg message;
            if (rid.hasAbility("future_sight")
                    && game.getStoredValue("executiveOrder").isEmpty()) {
                message = AgendaTexts.withRaw(
                        AgendaTexts.withPlayer(Msg.of("agenda.resolve.riders.futureSight"), rid, PlayerForm.UNFOGGED),
                        "tgChange",
                        rid.gainTG(1, true));
                ButtonHelperAgents.resolveArtunoCheck(rid, 1);
                for (Player player2 : game.getRealPlayers()) {
                    if (player2.getPromissoryNotesInPlayArea().contains("sigma_machinations")) {
                        machinations = player2;
                    }
                }
            } else {
                message = AgendaTexts.withPlayer(Msg.of("agenda.resolve.riders.toResolve"), rid, PlayerForm.UNFOGGED);
            }
            if (rid.hasTech("dsatokcr") && ButtonHelper.getNumberOfUnitsOnTheBoard(game, rid, "cruiser", true) < 8) {
                MessageHelper.sendMessageToChannel(
                        rid.getCorrectChannel(),
                        rid.getFactionEmoji() + " "
                                + Texts.getBean().render(Msg.of("agenda.outcome.cruiser"), Lang.of(game), game));
                List<Button> buttons = new ArrayList<>(
                        Helper.getTileWithShipsPlaceUnitButtons(rid, game, "cruiser", "placeOneNDone_skipbuild"));
                MessageHelper.sendMessageToChannelWithButtons(
                        rid.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("agenda.outcome.placeCruiser"), Lang.of(game), game),
                        buttons);
            }
            if (rid.hasUnit("kaltrim_mech") && ButtonHelper.getNumberOfUnitsOnTheBoard(game, rid, "mech", true) < 4) {
                MessageHelper.sendMessageToChannel(
                        rid.getCorrectChannel(),
                        rid.getFactionEmoji() + " "
                                + Texts.getBean().render(Msg.of("agenda.outcome.mech"), Lang.of(game), game));
                List<Button> buttons =
                        new ArrayList<>(Helper.getPlanetPlaceUnitButtons(rid, game, "mech", "placeOneNDone_skipbuild"));
                buttons.add(Buttons.red("deleteButtons", Msg.of("agenda.outcome.skip.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        rid.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("agenda.outcome.placeMech"), Lang.of(game), game),
                        buttons);
            }
            if (game.isFowMode()) {
                MessageHelper.sendPrivateMessageToPlayer(rid, game, message);
                if (machinations != null) {
                    MessageHelper.sendPrivateMessageToPlayer(
                            machinations,
                            game,
                            machinations.getRepresentationUnfogged()
                                    + Texts.getBean().render(Msg.of("agenda.outcome.gain"), Lang.of(game), game) + " "
                                    + machinations.gainTG(1, true)
                                    + ".");
                }
            } else {
                AgendaTexts.toGame(game, message);
                if (machinations != null) {
                    MessageHelper.sendMessageToChannel(
                            game.getMainGameChannel(),
                            machinations.getRepresentationUnfogged()
                                    + Texts.getBean().render(Msg.of("agenda.outcome.extra"), Lang.of(game), game) + " "
                                    + machinations.gainTG(1, true) + ".");
                }
            }
        }
        if (game.isFowMode()) {
            AgendaTexts.toGame(game, Msg.of("agenda.resolve.riders.fogPinged"));
        } else if (!riders.isEmpty()) {
            AgendaTexts.toGame(game, Msg.of("agenda.resolve.riders.summary"));
        }
    }

    private static Msg buildResolutionMessage(Game game, String winner) {
        if (game.getCurrentAgendaInfo().contains("Elect Strategy Card")) {
            return AgendaTexts.withRaw(
                    Msg.of("agenda.resolve.resolvingStrategyCard"),
                    "card",
                    Helper.getSCName(Integer.parseInt(winner), game));
        }
        return AgendaTexts.withRaw(Msg.of("agenda.resolve.resolving"), "outcome", StringUtils.capitalize(winner));
    }

    private static int computeNextAgendaCount(Game game) {
        String agendaCount = game.getStoredValue("agendaCount");
        if (agendaCount.isEmpty()) {
            return 1;
        }
        return Integer.parseInt(agendaCount) + 1;
    }

    private static List<Button> buildNextButtons(Game game, int aCount) {
        List<Button> buttons = new ArrayList<>();
        boolean heroActive = VeylorLeadersHandler.isVeylorAgendaPhase(game)
                && game.getRealPlayers().stream().anyMatch(player -> player.hasLeaderUnlocked("veylorhero"));
        boolean veylorBtExtraAgenda = "yes".equals(game.getStoredValue("veylorBtExtraAgenda"));
        int agendaLimit = 2
                + (heroActive ? 1 : 0)
                + (veylorBtExtraAgenda ? 1 : 0)
                + (RelitigateLLButtonHandler.hasExtraAgenda(game) ? 1 : 0);
        if (aCount <= agendaLimit || game.isAbsolMode()) {
            buttons.add(Buttons.blue(
                    "flip_agenda",
                    AgendaTexts.withRaw(Msg.of("agenda.resolve.flipAgenda.button"), "number", String.valueOf(aCount)),
                    Lang.of(game)));
        }
        RiftSetModeService.includeCrucibleAgendaButton(buttons, game);

        if (!game.isOmegaPhaseMode()) {
            buttons.add(Buttons.green(
                    "proceed_to_strategy", Msg.of("agenda.resolve.proceedToStrategy.button"), Lang.of(game)));
        } else {
            Button proceedToScoring;
            Button electVoiceOfTheCouncil;
            String currentVotC = game.getLawsInfo().get(Constants.VOICE_OF_THE_COUNCIL_ID);
            boolean mustElectVoice = currentVotC == null || currentVotC.isEmpty();
            Msg electVoiceText =
                    mustElectVoice ? Msg.of("agenda.outcome.must.button") : Msg.of("agenda.outcome.may.button");
            if (aCount < 3) {
                electVoiceOfTheCouncil = Buttons.gray("elect_voice_of_the_council", electVoiceText, Lang.of(game));
                proceedToScoring = Buttons.gray(
                        "proceed_to_scoring", Msg.of("agenda.resolve.proceedToScoring.button"), Lang.of(game));
            } else {
                electVoiceOfTheCouncil = Buttons.green("elect_voice_of_the_council", electVoiceText, Lang.of(game));
                if (mustElectVoice) {
                    proceedToScoring = Buttons.gray(
                            "proceed_to_scoring", Msg.of("agenda.resolve.proceedToScoring.button"), Lang.of(game));
                } else {
                    String speakerUserID = game.getSpeakerUserID();
                    Player speaker = game.getPlayer(speakerUserID);
                    if (speaker != null) {
                        MessageChannel speakerCardsInfoThread = speaker.getCardsInfoThread();
                        MessageHelper.sendMessageToChannel(
                                speakerCardsInfoThread,
                                Texts.getBean().render(Msg.of("agenda.outcome.votes"), Lang.of(game), game));
                        AgendaHelper.listVoteCount(game, speakerCardsInfoThread);
                    }
                    proceedToScoring = Buttons.green(
                            "proceed_to_scoring", Msg.of("agenda.resolve.proceedToScoring.button"), Lang.of(game));
                }
            }
            buttons.add(electVoiceOfTheCouncil);
            buttons.add(proceedToScoring);
        }
        return buttons;
    }

    private static String buildVoteMessage(Game game, int aCount) {
        String voteMessage = AgendaTexts.text(Msg.of("agenda.resolve.nextSteps"), game);
        if (game.isOmegaPhaseMode() && aCount == 3) {
            String previousElectee = game.getLawsInfo().get(Constants.VOICE_OF_THE_COUNCIL_ID);
            if (previousElectee == null) {
                voteMessage += " " + Texts.getBean().render(Msg.of("agenda.outcome.must"), Lang.of(game), game);
            } else {
                Player previousPlayer = game.getPlayerFromColorOrFaction(previousElectee);
                voteMessage += " "
                        + Texts.getBean()
                                .render(
                                        Msg.of("agenda.outcome.may")
                                                .with(
                                                        "player",
                                                        previousPlayer == null
                                                                ? previousElectee
                                                                : previousPlayer.getRepresentationNoPing()),
                                        Lang.of(game),
                                        game);
            }
            voteMessage += " " + Texts.getBean().render(Msg.of("agenda.outcome.third"), Lang.of(game), game);
        }
        return voteMessage;
    }

    private static void sendNextStepUi(
            Game game, ButtonInteractionEvent event, Msg resMes, String voteMessage, List<Button> buttons) {
        AgendaTexts.toChannel(event.getChannel(), game, resMes);
        Player executiveOrderPlayer = game.getPlayerFromColorOrFaction(game.getStoredValue("executiveOrder"));
        if (executiveOrderPlayer != null) {
            voteMessage = AgendaTexts.text(
                    AgendaTexts.withPlayer(
                            Msg.of("agenda.resolve.executiveOrder.proceed"),
                            executiveOrderPlayer,
                            PlayerForm.REPRESENTATION),
                    executiveOrderPlayer);
            buttons = StartTurnService.getStartOfTurnButtons(executiveOrderPlayer, game, true, event);
            game.removeStoredValue("executiveOrder");
            game.removeStoredValue("executiveOrderBr");
            game.removeStoredValue("proFormaSession");
            game.updateActivePlayer(executiveOrderPlayer);
            Player oldSpeaker = game.getPlayer(game.getStoredValue("oldSpeakerExecutiveOrder"));
            game.setSpeaker(oldSpeaker);
            game.setPhaseOfGame("action");
            MessageChannel turnChannel =
                    game.isFowMode() ? executiveOrderPlayer.getCorrectChannel() : event.getChannel();
            MessageHelper.sendMessageToChannelWithButtons(turnChannel, voteMessage, buttons);
        }
        if (!"action".equalsIgnoreCase(game.getPhaseOfGame())) {
            MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), voteMessage, buttons);
        }
    }

    private static void handleMiscountRevote(Game game, String winner, ButtonInteractionEvent event) {
        game.removeLaw(winner);
        game.putAgendaBackIntoDeckOnTop(winner);
        int aCount;
        String agendaCount = game.getStoredValue("agendaCount");
        if (agendaCount.isEmpty()) {
            aCount = 0;
        } else {
            aCount = Integer.parseInt(agendaCount) - 1;
        }
        game.setStoredValue("agendaCount", aCount + "");
        AgendaHelper.revealAgenda(event, false, game, game.getMainGameChannel());
    }
}
