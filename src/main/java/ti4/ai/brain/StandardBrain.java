package ti4.ai.brain;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import ti4.ai.AiExperiments;
import ti4.ai.Hostility;
import ti4.ai.actioncards.ActionCardResponses;
import ti4.ai.actioncards.ActionCardRules;
import ti4.ai.actioncards.ActionCardValue;
import ti4.ai.actioncards.AgendaCardRules;
import ti4.ai.actioncards.CombatCardRules;
import ti4.ai.actioncards.SabotageRules;
import ti4.ai.agenda.AgendaPolicy;
import ti4.ai.agenda.AgendaQueue;
import ti4.ai.agenda.AgendaVoting;
import ti4.ai.agenda.BoatFloat;
import ti4.ai.agenda.GalacticThreatRules;
import ti4.ai.agenda.OdlynnMyrrRules;
import ti4.ai.agenda.RiderPayouts;
import ti4.ai.agenda.ShenanigansRules;
import ti4.ai.component.ComponentAbilityRules;
import ti4.ai.component.FactionKits;
import ti4.ai.component.FreeTechnology;
import ti4.ai.component.FreeTokens;
import ti4.ai.eval.DecidingSeat;
import ti4.ai.expedition.ExpeditionRules;
import ti4.ai.explore.CrownOfEmphidiaRules;
import ti4.ai.explore.ExplorationRules;
import ti4.ai.explore.MawOfWorldsRules;
import ti4.ai.explore.RelicActionRules;
import ti4.ai.firmament.VosHollow;
import ti4.ai.hacan.CarthAgentRules;
import ti4.ai.hacan.DatahubRules;
import ti4.ai.hacan.WrathOfKenaraRules;
import ti4.ai.jolnar.DoctorSucabanRules;
import ti4.ai.jolnar.RinRules;
import ti4.ai.l1z1x.AssimilateRules;
import ti4.ai.l1z1x.HarrowRules;
import ti4.ai.l1z1x.HelmsmanRules;
import ti4.ai.l1z1x.I48sRules;
import ti4.ai.legendary.AvernusRules;
import ti4.ai.legendary.LegendaryRules;
import ti4.ai.letnev.DarktalonTreillaRules;
import ti4.ai.letnev.LetnevCombatRules;
import ti4.ai.letnev.RearAdmiralFarranRules;
import ti4.ai.letnev.ViscountUnlennSale;
import ti4.ai.naalu.ForesightRules;
import ti4.ai.naalu.IconoclastRules;
import ti4.ai.naalu.MatriarchRules;
import ti4.ai.naalu.OracleRules;
import ti4.ai.naalu.ZeuAgentRules;
import ti4.ai.nekro.CommandTokenPolicy;
import ti4.ai.nekro.NekroLeaderRules;
import ti4.ai.nekro.NekroRules;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.ai.promissory.CombatNoteSale;
import ti4.ai.promissory.ConvoysRules;
import ti4.ai.promissory.PromissoryRules;
import ti4.ai.sardakk.CommanderReach;
import ti4.ai.sardakk.NorrSupremacyRules;
import ti4.ai.sardakk.SardakkCommanderRules;
import ti4.ai.sardakk.SardakkHeroRules;
import ti4.ai.sardakk.TroAgentRules;
import ti4.ai.scoring.ObjectivePolicy;
import ti4.ai.scoring.PaymentRules;
import ti4.ai.scoring.ScoringRules;
import ti4.ai.secrets.ActionSecretRules;
import ti4.ai.secrets.SecretCostRules;
import ti4.ai.secrets.SecretRedrawRules;
import ti4.ai.secrets.SecretRules;
import ti4.ai.secrets.SecretValue;
import ti4.ai.sol.BellumGloriosumRules;
import ti4.ai.sol.OrbitalDropRules;
import ti4.ai.sol.SolAgentRules;
import ti4.ai.sol.SolCommanderRules;
import ti4.ai.sol.SolHeroRules;
import ti4.ai.strategy.CardPlanMemory;
import ti4.ai.strategy.ChecksAndBalances;
import ti4.ai.strategy.OverruleChoice;
import ti4.ai.strategy.SecondaryQueue;
import ti4.ai.strategy.SpeakerSale;
import ti4.ai.strategy.StrategyCardPickLog;
import ti4.ai.strategy.StrategyCardRanking;
import ti4.ai.strategy.StrategyCardRules;
import ti4.ai.strategy.StrategyCardTurn;
import ti4.ai.tactical.AttackLedger;
import ti4.ai.tactical.CombatMoment;
import ti4.ai.tactical.CombatRules;
import ti4.ai.tactical.FleetSupplyRules;
import ti4.ai.tactical.IntegratedEconomyRules;
import ti4.ai.tactical.MovementAgentRules;
import ti4.ai.tactical.SingularityRules;
import ti4.ai.tactical.SlayIntent;
import ti4.ai.tactical.SlingRelayRules;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlanner;
import ti4.ai.tactical.TacticalRules;
import ti4.ai.tactical.TransitDiodesRules;
import ti4.ai.tech.EntropicScarRules;
import ti4.ai.tech.TechRules;
import ti4.ai.trace.Thinking;
import ti4.ai.trace.TimingReport;
import ti4.ai.trade.TradeRules;
import ti4.ai.turn.TurnActionChooser;
import ti4.ai.turn.TurnShadow;
import ti4.ai.winnu.LazaxGateFolding;
import ti4.ai.winnu.MathisMathinusRules;
import ti4.ai.winnu.ReclaimerRules;
import ti4.ai.winnu.StartingTechRules;
import ti4.ai.xxcha.PeaceAccordsRules;
import ti4.ai.xxcha.QuashRules;
import ti4.ai.xxcha.XxchaAgentRules;
import ti4.ai.xxcha.XxekirGromRules;
import ti4.ai.yin.BrotherMilorRules;
import ti4.ai.yin.BrotherOmarRules;
import ti4.ai.yin.DannelRules;
import ti4.ai.yin.DevotionRules;
import ti4.ai.yin.IndoctrinationRules;
import ti4.ai.yin.YinSpinnerRules;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.service.player.StatusTokenGainService;

public class StandardBrain implements FactionBrain {

    public static final String ID = "standard";

    private static final String OPEN_SECRET_DISCARDS = "get_so_discard_buttons";
    private static final String REDISTRIBUTE = "redistributeCCButtons";
    private static final String READY_FOR_NEXT_PHASE = "pass_on_abilities";
    private static final String TIED_PLANETS = "tiedPlanets_";
    private static final String FLEET_LOGISTICS = "fl";
    private static final String CHECKS_AND_BALANCES = ChecksAndBalances.GIVE_PREFIX;
    private static final String GIVE_AWAY_KEY = "checksAndBalancesRecipient|";
    private static final String AC_DISCARD = "ac_discard_from_hand_";
    private static final Set<String> PUBLIC_WINDOW_PREFIXES = Set.of(
            "sc_no_follow_",
            Constants.PO_SCORING,
            Constants.PO_NO_SCORING,
            Constants.SO_NO_SCORING,
            "redistributeCCButtons",
            "pass_on_abilities",
            "declineToQueueAWhen",
            "declineToQueueAnAfter",
            "no_sabotage",
            "combatRoll_",
            "ringTile_",
            "getTilesThisFarAway_",
            CommanderReach.BUTTON_PREFIX,
            "spend_",
            "reduceTG_",
            "deleteButtons_tacticalAction",
            "getTech_",
            "resolveAgendaVote_outcomeTie",
            CHECKS_AND_BALANCES,
            "outcome_",
            "planetOutcomes_",
            "exhaustForVotes_",
            "draw_1_AC",
            "nekroAgentRes_",
            XxchaAgentRules.USER_PREFIX,
            XxchaAgentRules.READY_PREFIX,
            XxekirGromRules.UNIT_PREFIX,
            PromissoryRules.GREYFIRE_TARGET,
            DannelRules.TARGET_PREFIX,
            DannelRules.COMBAT_PREFIX,
            BrotherOmarRules.STEP_ONE,
            BrotherOmarRules.REMOVAL_PREFIX,
            YinSpinnerRules.START,
            TIED_PLANETS,
            "sendTGTo_",
            "deleteButtons_construction",
            "integratedBuild_",
            "resolveVolatile",
            "resolveExpedition",
            "resolveCoreMine",
            "resolveLocalFab_",
            "freelancersBuild_",
            "decline_explore",
            "comm_for_AC",
            "gain_1_comms",
            "gain_2_comms",
            "convert_2_comms",
            "addIonStorm_",
            "crownofemphidiaexplore",
            RelicActionRules.CODEX_PICK,
            RelicActionRules.NANOFORGE_PLANET,
            RelicActionRules.JR_CHOICE,
            RelicActionRules.JR_STRUCTURE,
            RelicActionRules.CIRCLET_TARGET,
            "acquireATech",
            "generic_button_id_",
            "genericReact4",
            FleetSupplyRules.OPEN_PREFIX,
            TechRules.BIOMES_TARGET,
            DatahubRules.START,
            DatahubRules.SELECT_PREFIX,
            DatahubRules.SWAP_PREFIX,
            WrathOfKenaraRules.FINISH_PREFIX,
            ReclaimerRules.PREFIX,
            MathisMathinusRules.IMPERIAL_POINT,
            RearAdmiralFarranRules.GAIN,
            OrbitalDropRules.MECH_PREFIX,
            OrbitalDropRules.FINISH,
            BellumGloriosumRules.OFFER_PREFIX,
            ExpeditionRules.TILE_PREFIX,
            LegendaryRules.MALLICE_PREFIX,
            LegendaryRules.EMELPAR_PREFIX,
            AvernusRules.TILE_PREFIX);
    private static final Set<String> WINDOW_PREFIXES = Stream.concat(
                    Stream.concat(PUBLIC_WINDOW_PREFIXES.stream(), FactionKits.windowPrefixes().stream()),
                    ActionCardRules.targetPrefixes().stream())
            .collect(Collectors.toUnmodifiableSet());
    private static final long SAME_TURN_TOLERANCE_MILLIS = TimeUnit.SECONDS.toMillis(5);

    private final List<BrainRule> rules = List.of(
            AttackLedger::observe,
            Hostility::observe,
            ActionSecretRules::observe,
            PromissoryRules::observe,
            TradeRules::observe,
            this::finishCommandTokenGain,
            StrategyCardRules::exhaustAiDevelopmentForResearch,
            StrategyCardRules::exhaustProphetsTearsForResearch,
            BrotherOmarRules::returnInfantry,
            DoctorSucabanRules::next,
            PaymentRules::pay,
            SecretCostRules::pay,
            NekroLeaderRules::payAgentCost,
            RelicActionRules::next,
            CrownOfEmphidiaRules::scorePoint,
            MawOfWorldsRules::purge,
            OracleRules::play,
            LegendaryRules::next,
            AvernusRules::next,
            ExpeditionRules::next,
            ConvoysRules::next,
            NekroRules::propagationTokens,
            RiderPayouts::technology,
            RiderPayouts::leadership,
            NekroRules::commanderDraw,
            NekroRules::dacxiveAnimators,
            TechRules::reviveInfantry,
            EntropicScarRules::next,
            TechRules::placeSpinnerInfantry,
            YinSpinnerRules::afterOtherProduction,
            TechRules::placeSelfAssemblyMech,
            IconoclastRules::deploy,
            TechRules::placeMagenInfantry,
            MatriarchRules::returnFighters,
            TechRules::continueProductionBiomes,
            DatahubRules::next,
            SlingRelayRules::next,
            TransitDiodesRules::next,
            TechRules::nullificationField,
            TechRules::neuralParasite,
            TechRules::salvageOperations,
            IntegratedEconomyRules::next,
            ExplorationRules::next,
            StrategyCardRules::chooseTechnology,
            StartingTechRules::choose,
            StrategyCardRules::gainTokens,
            StrategyCardRules::placeStructure,
            StrategyCardRules::readyPlanets,
            PeaceAccordsRules::resolve,
            FleetSupplyRules::removeExcessShips,
            StrategyCardRules::buildWithWarfare,
            StrategyCardRules::buildWithConstruction,
            BellumGloriosumRules::next,
            XxchaAgentRules::next,
            XxekirGromRules::next,
            NorrSupremacyRules::next,
            ReclaimerRules::next,
            DarktalonTreillaRules::next,
            RearAdmiralFarranRules::gainTradeGood,
            MathisMathinusRules::next,
            LazaxGateFolding::next,
            OrbitalDropRules::next,
            SolHeroRules::next,
            RinRules::next,
            DannelRules::next,
            HelmsmanRules::next,
            I48sRules::next,
            NekroLeaderRules::chooseAgentTarget,
            CarthAgentRules::chooseTarget,
            SolAgentRules::chooseTarget,
            ZeuAgentRules::next,
            NekroLeaderRules::continueHero,
            ActionCardRules::continuePlay,
            ActionCardRules::afterActivation,
            ActionCardRules::movementCard,
            MovementAgentRules::next,
            FreeTokens::next,
            FreeTechnology::next,
            FactionKits::choose,
            FactionKits::produce,
            FactionKits::place,
            ComponentAbilityRules::next,
            TacticalRules::rollForRifts,
            ActionCardRules::presetSummit,
            PromissoryRules::continuePlay,
            this::queueProveEndurance,
            SecretRedrawRules::discardForRedraw,
            this::discardExcessSecret,
            this::discardExcessActionCards,
            TradeRules::rescindStale,
            TradeRules::answerOffers,
            TradeRules::askWhatTheyWant,
            ActionCardResponses::respond,
            SabotageRules::answerWindowsAimedAtSeat,
            SabotageRules::followUp,
            SabotageRules::answerWindows,
            PromissoryRules::answerOffers,
            PromissoryRules::playCeasefire,
            PromissoryRules::playCombatNotes,
            SingularityRules::next,
            WrathOfKenaraRules::next,
            SardakkHeroRules::next,
            SardakkCommanderRules::next,
            ForesightRules::next,
            CombatCardRules::hold,
            CombatCardRules::afterSpaceCannon,
            CombatCardRules::cancelHits,
            SolCommanderRules::next,
            BrotherMilorRules::next,
            IndoctrinationRules::next,
            DevotionRules::next,
            AssimilateRules::next,
            HarrowRules::next,
            ViscountUnlennSale::answer,
            CombatNoteSale::answer,
            SpeakerSale::answer,
            TradeRules::answerPromises,
            ViscountUnlennSale::holdRoll,
            CombatNoteSale::holdRoll,
            ViscountUnlennSale::offer,
            CombatNoteSale::offer,
            MatriarchRules::continueHits,
            VosHollow::obey,
            context -> CombatRules.next(context, StandardBrain::atRoundStart),
            ActionSecretRules::next,
            SecretRules::scoreAgendaSecret,
            PromissoryRules::queueAgendaNote,
            BoatFloat::arrange,
            this::declineWhens,
            GalacticThreatRules::next,
            OdlynnMyrrRules::next,
            AgendaCardRules::riders,
            this::declineAfters,
            TradeRules::payTheAnswerer,
            TradeRules::holdVoteForDeals,
            AgendaVoting::next,
            this::abstainFromAgenda,
            this::breakAgendaTie,
            TradeRules::offerDeadlyPlotBounty,
            ShenanigansRules::react,
            TradeRules::payDebtInAgenda,
            SpeakerSale::declare,
            this::pickStrategyCard,
            NekroLeaderRules::startAgent,
            CarthAgentRules::start,
            NekroLeaderRules::startHero,
            ActionCardRules::holdOwnTurn,
            PromissoryRules::holdForCeasefire,
            TradeRules::continueDraft,
            TradeRules::settleTrade,
            TradeRules::carthDeal,
            TradeRules::carthPreWash,
            TradeRules::startDeals,
            TradeRules::awaitExtortion,
            DannelRules::holdTurn,
            this::takeTurn,
            StrategyCardRules::follow,
            this::declineStrategyCardFollow,
            this::scorePublicObjective,
            SecretRules::scoreStatusSecret,
            this::startStatusHomework,
            StrategyCardRules::awaitSecondaries,
            StrategyCardRules::awaitFollowTurn);

    private final List<BrainRule.Named> namedRules = BrainRule.named(rules);

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Set<String> publicWindowHandlerPrefixes() {
        return WINDOW_PREFIXES;
    }

    @Override
    public AiDecision decide(AiTurnContext context) {
        return DecidingSeat.of(context.seat(), () -> firstRuleDecision(context));
    }

    private AiDecision firstRuleDecision(AiTurnContext context) {
        for (BrainRule.Named rule : namedRules) {
            Optional<AiDecision> decision;
            try (Thinking.Span timing = Thinking.measure(rule.spanName())) {
                decision = rule.rule().apply(context);
            }
            if (decision.isPresent()) {
                TimingReport.decidedBy(rule.name());
                return decision.get();
            }
        }
        return AiDecision.idle();
    }

    private static Optional<AiDecision> atRoundStart(AiTurnContext context, CombatMoment moment) {
        return SolAgentRules.atRoundStart(context, moment)
                .or(() -> CombatCardRules.atRoundStart(context, moment))
                .or(() -> LetnevCombatRules.atRoundStart(context, moment));
    }

    private Optional<AiDecision> finishCommandTokenGain(AiTurnContext context) {
        Game game = context.game();
        if (!"statusHomework".equalsIgnoreCase(game.getPhaseOfGame())) return Optional.empty();
        Player seat = context.seat();
        for (AiPrompt prompt : newestFirst(context.prompts())) {
            if (!prompt.isHidden()
                    || !prompt.hasHandlerPrefix("increase_tactic_cc")
                    || prompt.firstEnabled(StandardBrain::isDoneRedistributing).isEmpty()) {
                continue;
            }
            int gained = CommandTokenPolicy.netGainSoFar(game, seat);
            if (gained < gainTarget(game, seat)) {
                String handler = CommandTokenPolicy.poolToGrow(game, seat);
                return prompt.enabledHandler(handler)
                        .map(button -> AiDecision.press(prompt, button, "gain a command token"));
            }
            Optional<PromptButton> surplus =
                    CommandTokenPolicy.poolToRedistributeFrom(game, seat).flatMap(prompt::enabledHandler);
            if (surplus.isPresent()) {
                return Optional.of(
                        AiDecision.press(prompt, surplus.get(), "move a surplus command token to where it is needed"));
            }
            return prompt.firstEnabled(StandardBrain::isDoneRedistributing)
                    .map(button -> AiDecision.press(prompt, button, "finish gaining command tokens"));
        }
        return Optional.empty();
    }

    private static int gainTarget(Game game, Player seat) {
        return StatusTokenGainService.allowedGain(game, seat).max();
    }

    private static boolean isDoneRedistributing(PromptButton button) {
        return "deleteButtons".equals(button.handlerId()) && button.label().startsWith("Done Redistributing");
    }

    private Optional<AiDecision> discardExcessSecret(AiTurnContext context) {
        Player seat = context.seat();
        if (seat.getSecretsUnscored().size() <= allowedUnscoredSecrets(context.game(), seat)) return Optional.empty();
        Optional<String> worst = SecretValue.lowestValueSecret(context.game(), seat);
        if (worst.isEmpty()) return Optional.empty();
        Integer handIndex = seat.getSecretsUnscored().get(worst.get());
        String handler = "discardSecret_" + handIndex;
        for (AiPrompt prompt : newestFirst(context.prompts())) {
            if (!prompt.isHidden()) continue;
            Optional<PromptButton> button = prompt.enabledHandler(handler);
            if (button.isPresent()) {
                return Optional.of(AiDecision.press(prompt, button.get(), "discard the least promising secret"));
            }
        }
        return openSecretDiscards(context);
    }

    private static Optional<AiDecision> openSecretDiscards(AiTurnContext context) {
        for (AiPrompt prompt : newestFirst(context.prompts())) {
            if (!prompt.isHidden()) continue;
            Optional<PromptButton> button = prompt.enabledHandler(OPEN_SECRET_DISCARDS);
            if (button.isPresent() && !context.alreadyPressed(prompt, button.get())) {
                return Optional.of(AiDecision.press(
                        prompt, button.get(), "open the secret discard buttons to get back to the limit"));
            }
        }
        return Optional.empty();
    }

    private static int allowedUnscoredSecrets(Game game, Player seat) {
        if (game.getRound() <= 1 && !game.isExtraSecretMode() && noRealObjectiveRevealed(game)) return 1;
        return Math.max(0, seat.getMaxSOCount() - seat.getSoScored());
    }

    public static boolean noRealObjectiveRevealed(Game game) {
        return game.getRevealedPublicObjectives().keySet().stream().allMatch(game.getCustomPublicVP()::containsKey);
    }

    private Optional<AiDecision> discardExcessActionCards(AiTurnContext context) {
        if (!ButtonHelper.isPlayerOverLimit(context.game(), context.seat())) return Optional.empty();
        for (AiPrompt prompt : newestFirst(context.prompts())) {
            if (!prompt.isHidden()) continue;
            Optional<PromptButton> discard = ActionCardValue.worstDiscard(
                    context.game(),
                    context.seat(),
                    prompt,
                    AC_DISCARD,
                    "",
                    button -> !context.alreadyPressed(prompt, button));
            if (discard.isPresent()) {
                return Optional.of(AiDecision.press(prompt, discard.get(), "discard down to the action card limit"));
            }
        }
        return Optional.empty();
    }

    private Optional<AiDecision> queueProveEndurance(AiTurnContext context) {
        if (!context.seat().getSecretsUnscored().containsKey("pe")) return Optional.empty();
        return firstHandler(context, "autoProveEndurance_yes", "score Prove Endurance when passing last");
    }

    private Optional<AiDecision> declineWhens(AiTurnContext context) {
        if (context.game().getStoredValue("declinedWhens").contains(context.faction() + "_")) return Optional.empty();
        if (AgendaQueue.holdsQueuedWhen(context.game(), context.seat())) return Optional.empty();
        Optional<AiDecision> bountyOffer = TradeRules.offerDiscardBounty(context);
        if (bountyOffer.isPresent()) return bountyOffer;
        if (AgendaCardRules.holdsPlayedVeto(context)) return Optional.empty();
        Optional<AiDecision> veto = AgendaCardRules.queueVeto(context);
        if (veto.isPresent()) return veto;
        Optional<AiDecision> quash = QuashRules.queue(context);
        if (quash.isPresent()) return quash;
        Optional<AiDecision> bounty =
                AgendaCardRules.awaitVetoBounty(context).or(() -> QuashRules.awaitBounty(context));
        if (bounty.isPresent()) return bounty;
        return firstHandler(context, "declineToQueueAWhen", "pass on playing a \"when\"");
    }

    private Optional<AiDecision> declineAfters(AiTurnContext context) {
        if (context.game().getStoredValue("declinedAfters").contains(context.faction() + "_")) return Optional.empty();
        if (AgendaQueue.holdsQueuedAfter(context.game(), context.seat())) return Optional.empty();
        if (AgendaCardRules.holdsUnplacedRider(context)) return Optional.empty();
        Optional<AiDecision> rider = AgendaCardRules.queueRider(context);
        if (rider.isPresent()) return rider;
        return firstHandler(context, "declineToQueueAnAfter", "pass on playing an \"after\"");
    }

    private Optional<AiDecision> abstainFromAgenda(AiTurnContext context) {
        if (!context.isActivePlayer()) return Optional.empty();
        for (AiPrompt prompt : promptsThisTurn(context)) {
            Optional<PromptButton> abstain = prompt.firstEnabled(button -> button.isOwnedBy(context.faction())
                    && "resolveAgendaVote_0".equals(button.handlerId())
                    && !context.alreadyPressed(prompt, button));
            if (abstain.isPresent()) {
                AgendaVoting.markAbstained(context);
                return Optional.of(AiDecision.press(prompt, abstain.get(), "abstain from the vote"));
            }
        }
        return Optional.empty();
    }

    private Optional<AiDecision> breakAgendaTie(AiTurnContext context) {
        if (!context.seat().getUserID().equals(context.game().getSpeakerUserID())
                || !context.isActivePlayer()
                || "agendaEnd".equalsIgnoreCase(context.game().getPhaseOfGame())) {
            return Optional.empty();
        }
        for (AiPrompt prompt : promptsThisTurn(context)) {
            if (prompt.isHidden()) continue;
            List<PromptButton> outcomes = prompt.enabledButtons().stream()
                    .filter(button -> button.isUnowned() || button.isOwnedBy(context.faction()))
                    .filter(AgendaPolicy::isTieOutcome)
                    .filter(button -> !context.alreadyPressed(prompt, button))
                    .toList();
            Optional<PromptButton> outcome = AgendaPolicy.chooseOutcome(context.game(), context.seat(), outcomes);
            if (outcome.isPresent()) {
                return Optional.of(AiDecision.press(prompt, outcome.get(), "break the agenda tie as speaker"));
            }
            List<PromptButton> owners = prompt.enabledButtons().stream()
                    .filter(button -> button.isUnowned() && AgendaPolicy.isTiedPlanetOwner(button))
                    .filter(button -> !context.alreadyPressed(prompt, button))
                    .toList();
            Optional<PromptButton> owner = AgendaPolicy.choosePlanetOwner(context.game(), context.seat(), owners);
            if (owner.isPresent()) {
                return Optional.of(AiDecision.press(prompt, owner.get(), "choose whose planet breaks the tie"));
            }
        }
        return Optional.empty();
    }

    private Optional<AiDecision> pickStrategyCard(AiTurnContext context) {
        if (!context.isActivePlayer()
                || !"strategy".equalsIgnoreCase(context.game().getPhaseOfGame())) {
            return Optional.empty();
        }
        Optional<AiDecision> giveAway = giveAwayStrategyCard(context);
        if (giveAway.isPresent()) return giveAway;
        Optional<AiDecision> promised = SpeakerSale.awaitSellerPick(context);
        if (promised.isPresent()) return promised;
        for (AiPrompt prompt : promptsThisTurn(context)) {
            List<PromptButton> picks = prompt.enabledButtons().stream()
                    .filter(button -> button.handlerId().startsWith("scPick_"))
                    .filter(button -> button.isOwnedBy(context.faction()))
                    .filter(button -> !context.alreadyPressed(prompt, button))
                    .toList();
            picks = SpeakerSale.withoutPromisedCard(context, picks);
            if (ChecksAndBalances.inPlay(context.game())) {
                Optional<ChecksAndBalances.Plan> plan = ChecksAndBalances.plan(context.game(), context.seat(), picks);
                if (plan.isPresent()) {
                    context.memory()
                            .put(GIVE_AWAY_KEY + context.turnKey(), plan.get().recipientFaction());
                    return Optional.of(AiDecision.press(
                            prompt, plan.get().card(), plan.get().reason()));
                }
            }
            List<StrategyCardRanking.Pick> ranked = StrategyCardRanking.ranked(context.game(), context.seat(), picks);
            if (!ranked.isEmpty()) {
                StrategyCardRanking.Pick best = ranked.getFirst();
                CardPlanMemory.write(context, best.plan());
                StrategyCardPickLog.record(context.game(), context.seat(), ranked);
                return Optional.of(AiDecision.press(
                        prompt, best.button(), "pick " + best.plan().describe()));
            }
        }
        return Optional.empty();
    }

    private static Optional<AiDecision> giveAwayStrategyCard(AiTurnContext context) {
        String planned = context.memory().get(GIVE_AWAY_KEY + context.turnKey()).orElse(null);
        for (AiPrompt prompt : promptsThisTurn(context)) {
            List<PromptButton> recipients = prompt.enabledButtons().stream()
                    .filter(button -> button.isUnowned() && button.handlerId().startsWith(CHECKS_AND_BALANCES))
                    .filter(button -> !context.alreadyPressed(prompt, button))
                    .toList();
            Optional<PromptButton> recipient =
                    ChecksAndBalances.recipient(context.game(), context.seat(), planned, recipients);
            if (recipient.isPresent()) {
                return Optional.of(AiDecision.press(prompt, recipient.get(), "hand over the strategy card"));
            }
        }
        return Optional.empty();
    }

    private Optional<AiDecision> takeTurn(AiTurnContext context) {
        if (!context.isActivePlayer()
                || !"action".equalsIgnoreCase(context.game().getPhaseOfGame())) {
            return Optional.empty();
        }
        if (TacticalRules.inProgress(context)) return TacticalRules.continueAction(context);
        if (StrategyCardRules.followsPending(context)) {
            Optional<AiDecision> follows = finishFollowsFirst(context);
            if (follows.isPresent() || StrategyCardRules.busyPaying(context)) return follows;
        }
        Optional<AiDecision> slay = SlayIntent.announce(context);
        if (slay.isPresent()) return slay;
        Optional<AiDecision> primary = StrategyCardRules.resolvePrimary(context);
        if (primary.isPresent()) return primary;
        if (StrategyCardRules.awaitingSecondaries(context)) return Optional.empty();
        Optional<AiDecision> troAgent = TroAgentRules.afterTacticalAction(context);
        if (troAgent.isPresent()) return troAgent;
        List<AiPrompt> thisTurn = promptsThisTurn(context);
        boolean ranked = TurnActionChooser.ranks(context.seat());
        if (!TurnActionChooser.skipsSecondActions(context.seat())) {
            Optional<AiDecision> secondAction = secondActionByCascade(context, thisTurn);
            if (secondAction.isPresent()) return secondAction;
        }
        boolean earlyPick = AiExperiments.auditFixes(context.seat());
        Optional<AiDecision> pick =
                earlyPick && TacticalRules.pickingSystem(context) ? TacticalRules.start(context) : Optional.empty();
        if (pick.isPresent() && pick.get() instanceof AiDecision.Press) return pick;
        Optional<AiDecision> expedition = ExpeditionRules.endOfTurn(context, thisTurn);
        if (expedition.isPresent()) return expedition;
        Optional<AiDecision> endOfTurnTech = TechRules.endOfTurn(context, thisTurn);
        if (endOfTurnTech.isPresent()) return endOfTurnTech;
        Optional<AiDecision> secretRedraw = SecretRedrawRules.endOfTurn(context, thisTurn);
        if (secretRedraw.isPresent()) return secretRedraw;
        Optional<AiDecision> legendary = LegendaryRules.endOfTurn(context, thisTurn);
        if (legendary.isPresent()) return legendary;
        for (String handler : List.of("turnEnd", "endOfTurnAbilities")) {
            Optional<AiDecision> end = ownedHandler(context, thisTurn, handler, "end the turn");
            if (end.isPresent()) return end;
        }
        if (pick.isPresent()) return pick;
        if (!earlyPick && TacticalRules.pickingSystem(context)) return TacticalRules.start(context);
        if (TacticalRules.actionTaken(context)) return Optional.empty();
        Optional<TurnShadow.Ranked> shadow = ranked ? Optional.empty() : TurnShadow.rankBefore(context, thisTurn);
        Optional<AiDecision> firstAction =
                ranked ? rankedFirstAction(context, thisTurn) : firstActionByCascade(context, thisTurn);
        shadow.ifPresent(found -> TurnShadow.record(context, found, firstAction));
        if (firstAction.isPresent()) return firstAction;
        return endTheTurn(context, thisTurn);
    }

    private static Optional<AiDecision> secondActionByCascade(AiTurnContext context, List<AiPrompt> thisTurn) {
        Optional<AiDecision> masterPlan = ActionCardRules.masterPlan(context, secondActionIsWorthIt(context, thisTurn));
        if (masterPlan.isPresent()) return masterPlan;
        return TacticalRules.secondAction(context, thisTurn).or(() -> secondStrategicAction(context, thisTurn));
    }

    private static Optional<AiDecision> rankedFirstAction(AiTurnContext context, List<AiPrompt> thisTurn) {
        Optional<AiDecision> diodes = TransitDiodesRules.start(context, thisTurn);
        if (diodes.isPresent()) return diodes;
        Optional<AiDecision> hero = DarktalonTreillaRules.insteadOfTacticalAction(context, thisTurn);
        if (hero.isPresent()) return hero;
        Optional<AiDecision> helmsman = HelmsmanRules.insteadOfTacticalAction(context, thisTurn);
        if (helmsman.isPresent()) return helmsman;
        return TurnActionChooser.first(context, thisTurn);
    }

    private Optional<AiDecision> firstActionByCascade(AiTurnContext context, List<AiPrompt> thisTurn) {
        Optional<AiDecision> diodes = TransitDiodesRules.start(context, thisTurn);
        if (diodes.isPresent()) return diodes;
        Optional<AiDecision> hero = DarktalonTreillaRules.insteadOfTacticalAction(context, thisTurn);
        if (hero.isPresent()) return hero;
        Optional<AiDecision> warfareFirst = warfareBeforeFollowUp(context, thisTurn);
        if (warfareFirst.isPresent()) return warfareFirst;
        Optional<AiDecision> sling = SlingRelayRules.insteadOfTacticalAction(context, thisTurn);
        if (sling.isPresent()) return sling;
        Optional<AiDecision> relicAction = RelicActionRules.insteadOfTacticalAction(context, thisTurn);
        if (relicAction.isPresent()) return relicAction;
        Optional<AiDecision> convoys = ConvoysRules.insteadOfTacticalAction(context, thisTurn);
        if (convoys.isPresent()) return convoys;
        Optional<AiDecision> planned = StrategyCardTurn.playIfDue(context, thisTurn);
        if (planned.isPresent()) return planned;
        Optional<AiDecision> cardAction = ActionCardRules.insteadOfTacticalAction(context);
        if (cardAction.isPresent()) return cardAction;
        Optional<AiDecision> techAction = TechRules.insteadOfTacticalAction(context, thisTurn);
        if (techAction.isPresent()) return techAction;
        Optional<AiDecision> winnuHero = MathisMathinusRules.insteadOfTacticalAction(context, thisTurn);
        if (winnuHero.isPresent()) return winnuHero;
        Optional<AiDecision> gateFolding = LazaxGateFolding.insteadOfTacticalAction(context, thisTurn);
        if (gateFolding.isPresent()) return gateFolding;
        Optional<AiDecision> xxchaHero = XxekirGromRules.insteadOfTacticalAction(context, thisTurn);
        if (xxchaHero.isPresent()) return xxchaHero;
        Optional<AiDecision> xxchaStall = XxchaAgentRules.insteadOfTacticalAction(context, thisTurn);
        if (xxchaStall.isPresent()) return xxchaStall;
        Optional<AiDecision> solHero = SolHeroRules.insteadOfTacticalAction(context, thisTurn);
        if (solHero.isPresent()) return solHero;
        Optional<AiDecision> yinHero = DannelRules.insteadOfTacticalAction(context, thisTurn);
        if (yinHero.isPresent()) return yinHero;
        Optional<AiDecision> l1z1xHero = HelmsmanRules.insteadOfTacticalAction(context, thisTurn);
        if (l1z1xHero.isPresent()) return l1z1xHero;
        Optional<AiDecision> orbitalDrop = OrbitalDropRules.insteadOfTacticalAction(context, thisTurn);
        if (orbitalDrop.isPresent()) return orbitalDrop;
        Optional<AiDecision> factionAbility = FactionKits.insteadOfTacticalAction(context, thisTurn);
        if (factionAbility.isPresent()) return factionAbility;
        SardakkHeroRules.planTacticalAction(context);
        return TacticalRules.start(context);
    }

    private Optional<AiDecision> endTheTurn(AiTurnContext context, List<AiPrompt> thisTurn) {
        for (AiPrompt prompt : thisTurn) {
            Optional<PromptButton> play = prompt.firstEnabled(button -> button.isOwnedBy(context.faction())
                    && button.handlerId().startsWith("strategicAction_")
                    && unplayed(context.game(), StrategyCardRanking.initiative(button))
                    && !yieldsToOverrule(context, StrategyCardRanking.initiative(button)));
            if (play.isPresent()) {
                return Optional.of(StrategyCardRules.play(
                        context, prompt, play.get(), StrategyCardRanking.initiative(play.get())));
            }
        }
        Optional<AiDecision> card = ActionCardRules.playBeforePassing(context);
        if (card.isPresent()) return card;
        Optional<AiDecision> winnuHeroBeforePassing = MathisMathinusRules.beforePassing(context, thisTurn);
        if (winnuHeroBeforePassing.isPresent()) return winnuHeroBeforePassing;
        Optional<AiDecision> gateFoldingBeforePassing = LazaxGateFolding.beforePassing(context, thisTurn);
        if (gateFoldingBeforePassing.isPresent()) return gateFoldingBeforePassing;
        Optional<AiDecision> relicBeforePassing = RelicActionRules.beforePassing(context, thisTurn);
        if (relicBeforePassing.isPresent()) return relicBeforePassing;
        Optional<AiDecision> expeditionBeforePassing = ExpeditionRules.beforePassing(context, thisTurn);
        if (expeditionBeforePassing.isPresent()) return expeditionBeforePassing;
        Optional<AiDecision> letnevStall = DarktalonTreillaRules.beforePassing(context, thisTurn);
        if (letnevStall.isPresent()) return letnevStall;
        Optional<AiDecision> xxchaHeroBeforePassing = XxekirGromRules.beforePassing(context, thisTurn);
        if (xxchaHeroBeforePassing.isPresent()) return xxchaHeroBeforePassing;
        Optional<AiDecision> xxchaAgent = XxchaAgentRules.beforePassing(context, thisTurn);
        if (xxchaAgent.isPresent()) return xxchaAgent;
        Optional<AiDecision> solHeroBeforePassing = SolHeroRules.beforePassing(context, thisTurn);
        if (solHeroBeforePassing.isPresent()) return solHeroBeforePassing;
        Optional<AiDecision> yinHeroBeforePassing = DannelRules.beforePassing(context, thisTurn);
        if (yinHeroBeforePassing.isPresent()) return yinHeroBeforePassing;
        Optional<AiDecision> l1z1xHeroBeforePassing = HelmsmanRules.beforePassing(context, thisTurn);
        if (l1z1xHeroBeforePassing.isPresent()) return l1z1xHeroBeforePassing;
        Optional<AiDecision> jolNarHero = RinRules.beforePassing(context, thisTurn);
        if (jolNarHero.isPresent()) return jolNarHero;
        Optional<AiDecision> orbitalDropBeforePassing = OrbitalDropRules.beforePassing(context, thisTurn);
        if (orbitalDropBeforePassing.isPresent()) return orbitalDropBeforePassing;
        Optional<AiDecision> factionAbilityBeforePassing = FactionKits.beforePassing(context, thisTurn);
        if (factionAbilityBeforePassing.isPresent()) return factionAbilityBeforePassing;
        Optional<AiDecision> convoysBeforePassing = ConvoysRules.beforePassing(context, thisTurn);
        if (convoysBeforePassing.isPresent()) return convoysBeforePassing;
        Optional<AiDecision> beforePassing = TechRules.beforePassing(context, thisTurn);
        if (beforePassing.isPresent()) return beforePassing;
        Optional<AiDecision> enduranceStall = TacticalRules.stall(context);
        if (enduranceStall.isPresent()) return enduranceStall;
        Optional<AiDecision> redrawBeforePassing = SecretRedrawRules.endOfTurn(context, thisTurn);
        if (redrawBeforePassing.isPresent()) return redrawBeforePassing;
        Optional<AiDecision> legendaryBeforePassing = LegendaryRules.beforePassing(context, thisTurn);
        if (legendaryBeforePassing.isPresent()) return legendaryBeforePassing;
        Optional<AiDecision> nucleus = AvernusRules.beforePassing(context, thisTurn);
        if (nucleus.isPresent()) return nucleus;
        for (String handler : List.of("passForRound", "passingAbilities")) {
            Optional<AiDecision> pass = ownedHandler(context, thisTurn, handler, "pass for the round");
            if (pass.isPresent()) return pass;
        }
        return Optional.empty();
    }

    private static boolean secondActionIsWorthIt(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (TacticalRules.anotherActionButton(context, thisTurn).isEmpty()
                || TacticalRules.secondActionStarted(context)
                || TacticalRules.inProgress(context.game(), context.seat())) {
            return false;
        }
        return TacticalRules.secondTacticalActionIsWorthIt(context) || strategicActionIsWorthIt(context, thisTurn);
    }

    private static boolean strategicActionIsWorthIt(AiTurnContext context, List<AiPrompt> thisTurn) {
        return thisTurn.stream()
                .anyMatch(prompt -> prompt.firstEnabled(button -> button.isOwnedBy(context.faction())
                                && button.handlerId().startsWith("strategicAction_")
                                && unplayed(context.game(), StrategyCardRanking.initiative(button))
                                && worthPlayingNow(context, StrategyCardRanking.initiative(button)))
                        .isPresent());
    }

    private static Optional<AiDecision> secondStrategicAction(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (!TacticalRules.mayTakeAnotherAction(context)
                || !TacticalRules.firstActionConcluded(context, thisTurn)
                || TacticalRules.secondActionStarted(context)) {
            return Optional.empty();
        }
        for (AiPrompt prompt : thisTurn) {
            Optional<PromptButton> play = prompt.firstEnabled(button -> button.isOwnedBy(context.faction())
                    && button.handlerId().startsWith("strategicAction_")
                    && !context.alreadyPressed(prompt, button)
                    && unplayed(context.game(), StrategyCardRanking.initiative(button))
                    && worthPlayingNow(context, StrategyCardRanking.initiative(button)));
            if (play.isPresent()) {
                TacticalRules.markSecondAction(context, false);
                return Optional.of(StrategyCardRules.play(
                        context, prompt, play.get(), StrategyCardRanking.initiative(play.get())));
            }
        }
        return Optional.empty();
    }

    private static boolean yieldsToOverrule(AiTurnContext context, int initiative) {
        return StrategyCard.of(context.game(), initiative) == StrategyCard.IMPERIAL
                && OverruleChoice.overrulesOwnImperialFirst(context.game(), context.seat());
    }

    private static boolean worthPlayingNow(AiTurnContext context, int initiative) {
        if (yieldsToOverrule(context, initiative)) return false;
        if (StrategyCardTurn.dueNow(context, initiative)) return true;
        return StrategyCard.of(context.game(), initiative) == StrategyCard.IMPERIAL
                && StrategyCardRanking.imperialScoresNow(context.game(), context.seat());
    }

    private static Optional<AiDecision> warfareBeforeFollowUp(AiTurnContext context, List<AiPrompt> thisTurn) {
        Game game = context.game();
        Player seat = context.seat();
        if (!seat.hasTech(FLEET_LOGISTICS) || TurnActionChooser.skipsSecondActions(seat)) return Optional.empty();
        boolean attack = TacticalPlanner.bestForWarfare(game, seat)
                .filter(plan -> plan.kind() == TacticalPlan.Kind.ATTACK)
                .isPresent();
        if (!attack) return Optional.empty();
        for (AiPrompt prompt : thisTurn) {
            Optional<PromptButton> warfare = prompt.firstEnabled(button -> {
                int initiative = StrategyCardRanking.initiative(button);
                return button.isOwnedBy(context.faction())
                        && button.handlerId().startsWith("strategicAction_")
                        && !context.alreadyPressed(prompt, button)
                        && unplayed(game, initiative)
                        && StrategyCard.of(game, initiative) == StrategyCard.WARFARE
                        && StrategyCardRules.isThundersEdgeWarfare(game, initiative);
            });
            if (warfare.isPresent()) {
                return Optional.of(StrategyCardRules.play(
                        context, prompt, warfare.get(), StrategyCardRanking.initiative(warfare.get())));
            }
        }
        return Optional.empty();
    }

    private static boolean unplayed(Game game, int initiative) {
        return initiative > 0 && !game.getPlayedSCs().contains(initiative);
    }

    private Optional<AiDecision> finishFollowsFirst(AiTurnContext context) {
        return StrategyCardRules.follow(context)
                .or(() -> declineStrategyCardFollow(context))
                .or(() -> StrategyCardRules.awaitFollowTurn(context));
    }

    private Optional<AiDecision> declineStrategyCardFollow(AiTurnContext context) {
        Player seat = context.seat();
        for (AiPrompt prompt : newestFirst(context.prompts())) {
            if (prompt.isHidden()) continue;
            Optional<PromptButton> decline = prompt.firstEnabled(button -> {
                if (!button.handlerId().startsWith("sc_no_follow_")) return false;
                int initiative = StrategyCardRanking.initiative(button);
                return initiative > 0
                        && context.game().getPlayedSCs().contains(initiative)
                        && !seat.hasFollowedSC(initiative)
                        && !seat.getSCs().contains(initiative)
                        && !StrategyCardRules.waitsToFollow(context, initiative)
                        && SecondaryQueue.blockerFor(context.game(), seat, initiative, context.now())
                                .isEmpty()
                        && !context.alreadyPressed(prompt, button);
            });
            if (decline.isPresent()) {
                return Optional.of(AiDecision.press(prompt, decline.get(), "not follow a strategy card"));
            }
        }
        return Optional.empty();
    }

    private Optional<AiDecision> scorePublicObjective(AiTurnContext context) {
        Game game = context.game();
        if (!"statusScoring".equalsIgnoreCase(game.getPhaseOfGame())) return Optional.empty();
        String key = context.faction() + "round" + game.getRound() + "PO";
        if (!game.getStoredValue(key).isEmpty()) return Optional.empty();
        for (AiPrompt prompt : newestFirst(context.prompts())) {
            if (prompt.isHidden()) continue;
            Optional<PromptButton> noScoring = prompt.enabledHandler(Constants.PO_NO_SCORING);
            if (noScoring.isEmpty()) continue;
            List<PromptButton> scoring = prompt.enabledButtons().stream()
                    .filter(button -> button.handlerId().startsWith(Constants.PO_SCORING))
                    .toList();
            Optional<ObjectivePolicy.ScoringChoice> best =
                    ObjectivePolicy.bestScorablePublic(game, context.seat(), scoring);
            if (best.isPresent()) {
                return Optional.of(
                        ScoringRules.scoreAndExpectPayment(context, prompt, best.get(), "score a public objective"));
            }
            return Optional.of(AiDecision.press(prompt, noScoring.get(), "no public objective to score"));
        }
        return Optional.empty();
    }

    private Optional<AiDecision> startStatusHomework(AiTurnContext context) {
        Game game = context.game();
        if (!"statusHomework".equalsIgnoreCase(game.getPhaseOfGame())) return Optional.empty();
        String key = "statusHomeworkReactionFor" + context.faction() + "Round" + game.getRound();
        if (!game.getStoredValue(key).isEmpty()) return readyOnTheHomeworkMessage(context);
        for (AiPrompt prompt : homeworkMessages(context)) {
            Optional<PromptButton> redistribute = prompt.enabledHandler(REDISTRIBUTE);
            if (redistribute.isPresent()) {
                return Optional.of(AiDecision.press(prompt, redistribute.get(), "gain status phase command tokens"));
            }
        }
        return Optional.empty();
    }

    private Optional<AiDecision> readyOnTheHomeworkMessage(AiTurnContext context) {
        if (CommandTokenPolicy.netGainSoFar(context.game(), context.seat())
                < gainTarget(context.game(), context.seat())) {
            return Optional.empty();
        }
        for (AiPrompt prompt : homeworkMessages(context)) {
            Optional<PromptButton> redistribute = prompt.enabledHandler(REDISTRIBUTE);
            Optional<PromptButton> ready = prompt.enabledHandler(READY_FOR_NEXT_PHASE);
            if (redistribute.isEmpty() || ready.isEmpty()) continue;
            if (context.alreadyPressed(prompt, redistribute.get()) || context.alreadyPressed(prompt, ready.get())) {
                return Optional.empty();
            }
            return Optional.of(AiDecision.press(prompt, ready.get(), "mark the status phase homework done"));
        }
        return Optional.empty();
    }

    private static List<AiPrompt> homeworkMessages(AiTurnContext context) {
        return newestFirst(context.prompts()).stream()
                .filter(prompt -> !prompt.isHidden())
                .filter(prompt -> prompt.enabledHandler(READY_FOR_NEXT_PHASE).isPresent())
                .toList();
    }

    private Optional<AiDecision> firstHandler(AiTurnContext context, String handler, String reason) {
        for (AiPrompt prompt : newestFirst(context.prompts())) {
            Optional<PromptButton> button = prompt.enabledHandler(handler);
            if (button.isPresent() && !context.alreadyPressed(prompt, button.get())) {
                return Optional.of(AiDecision.press(prompt, button.get(), reason));
            }
        }
        return Optional.empty();
    }

    private static Optional<AiDecision> ownedHandler(
            AiTurnContext context, List<AiPrompt> prompts, String handler, String reason) {
        for (AiPrompt prompt : prompts) {
            Optional<PromptButton> button = prompt.firstEnabled(
                    candidate -> candidate.handlerId().equals(handler) && candidate.isOwnedBy(context.faction()));
            if (button.isPresent()) return Optional.of(AiDecision.press(prompt, button.get(), reason));
        }
        return Optional.empty();
    }

    private static List<AiPrompt> promptsThisTurn(AiTurnContext context) {
        long turnStart = context.game().getLastActivePlayerChange().getTime() - SAME_TURN_TOLERANCE_MILLIS;
        return newestFirst(context.prompts()).stream()
                .filter(prompt -> prompt.createdAtMillis() >= turnStart)
                .toList();
    }

    private static List<AiPrompt> newestFirst(List<AiPrompt> prompts) {
        return prompts.stream()
                .sorted(Comparator.comparingLong(AiPrompt::createdAtMillis).reversed())
                .toList();
    }
}
