package ti4.service.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;
import java.util.function.Consumer;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.WarGamesBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.RelitigateLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.TheodisiAgendaResolver;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixTomeHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnLeadershandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.myrr.MyrrAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.ObsidianPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AgendaHelper;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperActionCards;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.ButtonHelperTwilightsFall;
import ti4.helpers.DisplayType;
import ti4.helpers.FoWHelper;
import ti4.helpers.GameLaunchThreadHelper;
import ti4.helpers.Helper;
import ti4.helpers.HydromorphicHelper;
import ti4.helpers.PlayerTitleHelper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.helpers.RandomHelper;
import ti4.helpers.StatusHelper;
import ti4.helpers.omega_phase.PriorityTrackHelper;
import ti4.helpers.omega_phase.PriorityTrackHelper.PriorityTrackMode;
import ti4.helpers.thirtyk.ThirtyKActionCardHooks;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.image.card.BannerGenerator;
import ti4.image.map.MapRenderPipeline;
import ti4.logging.BotLogger;
import ti4.message.GameMessage;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.DeckModel;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.TechnologyModel;
import ti4.service.StatusCleanupService;
import ti4.service.VeiledHeartService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.agenda.IxthianArtifactService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.FowCommunicationThreadService;
import ti4.service.fow.GMService;
import ti4.service.fow.LoreService;
import ti4.service.info.ListPlayerInfoService;
import ti4.service.info.ListTurnOrderService;
import ti4.service.leader.PlayHeroService;
import ti4.service.map.PlayerAreaWarningService;
import ti4.service.map.SpinService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.megagame.MegagameStrategyPhaseService;
import ti4.service.planet.PlanetService;
import ti4.service.strategycard.PickStrategyCardService;
import ti4.service.turn.StartTurnService;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.GameStartedRecorder;
import ti4.spring.service.gameevent.TurnActionLog;

@UtilityClass
public class StartPhaseService {

    public static String statusEndNextPhase(Game game) {
        if (!game.isCustodiansScored() && !game.isOmegaPhaseMode()) {
            return "strategy";
        }
        return game.isTwilightsFallMode() ? "benediction" : "agenda";
    }

    public static void startPhase(GenericInteractionCreateEvent event, Game game, String phase) {
        switch (phase) {
            case "strategy" -> startStrategyPhase(event, game);
            case "voting", "agendaVoting" -> AgendaHelper.startTheVoting(game);
            case "shuffleDecks" -> game.shuffleDecks();
            case "agenda" -> {
                StatusHelper.commitStatusScoringEvent(game);
                LoreService.showPhaseLore(game, "agenda"); // before setPhaseOfGame: END lore reads the old phase
                game.setPhaseOfGame("agenda");
                GameEventService.commit(game, GameEventType.PHASE_STARTED, null, Map.of("phase", "agenda"));
                PlayerAreaWarningService.warnAllPlayers(game);
                RelitigateLLButtonHandler.clearAgendaPhaseState(game);
                if (RelitigateLLButtonHandler.offerPreassignedRelitigate(event, game, event.getMessageChannel())) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(), Msg.of("status.transition.wait"), game);
                } else {
                    Button flipAgenda =
                            Buttons.blue("flip_agenda", Msg.of("status.transition.flip.button"), Lang.of(game));
                    List<Button> buttons = List.of(flipAgenda);
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(), Msg.of("status.transition.flip"), game, buttons);
                }
            }
            case "publicObj" ->
                ListPlayerInfoService.displayerScoringProgression(game, true, event.getMessageChannel(), "both");
            case "publicObjAll" ->
                ListPlayerInfoService.displayerScoringProgression(game, false, event.getMessageChannel(), "1");
            case "ixthian" -> IxthianArtifactService.rollIxthian(game, false);
            case "gameTitles" -> PlayerTitleHelper.offerEveryoneTitlePossibilities(game);
            case "giveAgendaButtonsBack" -> Helper.giveMeBackMyAgendaButtons(game);
            case "finSpecialSomnoFix" -> Helper.addBotHelperPermissionsToGameChannels(event);
            case "finSpecialAbsol" -> AgendaHelper.resolveAbsolAgainstChecksNBalances(game);
            case "finSpecial" -> ButtonHelper.fixAllianceMembers(game);
            case "finFixSecrets" -> game.fixScrewedSOs();
            case "finFixScrewedRelics" -> game.fixScrewedRelics();
            case "finTFSlice" -> ButtonHelperTwilightsFall.startSliceBuild(game, event);
            case "setupHomebrew" -> HomebrewService.offerGameHomebrewButtons(event.getMessageChannel(), game);
            case "offerSetup" -> CreateGameService.presentSetupToPlayers(game);
            case "cptiExplores" -> {
                game.setCptiExploreMode(true);
                DeckModel deckModel = Mapper.getDeck("explores_cpti");
                game.setExploreDeck(new ArrayList<>(deckModel.getNewShuffledDeck()));
                game.setExplorationDeckID(deckModel.getAlias());
            }
            case "statusScoring" -> {
                StatusHelper.announceStatusPhase(game);
                BloomPromissoryHandler.returnStarterCultureAtStatusStart(event, game);
                DeepPromissoryHandler.returnDarkMatterAtStatusStart(event, game);
                NetrunnersPromissoryHandler.returnSharedNetworkAccess(game);
                StatusHelper.beginScoring(event, game, event.getMessageChannel());
                StatusHelper.handleStatusPhaseMiddle(game);
                game.updateActivePlayer(null);
            }
            case "endOfGameSummary" -> {
                StringBuilder endOfGameSummary = new StringBuilder();

                for (int x = 1; x < game.getRound() + 1; x++) {
                    StringBuilder summary = new StringBuilder();
                    for (Player player : game.getRealPlayers()) {
                        if (!game.getStoredValue("endofround" + x + player.getFaction())
                                .isEmpty()) {
                            summary.append(player.getFactionEmoji())
                                    .append(": ")
                                    .append(game.getStoredValue("endofround" + x + player.getFaction()))
                                    .append('\n');
                        }
                    }
                    if (!summary.isEmpty()) {
                        summary.insert(
                                0,
                                Texts.getBean()
                                        .render(Msg.of("status.window.round").with("round", x), Lang.of(game), game));
                        endOfGameSummary.append(summary);
                    }
                }
                if (!endOfGameSummary.isEmpty()) {
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), endOfGameSummary.toString());
                }
            }
            case "statusHomework" -> startStatusHomework(event, game);
            case "agendaResolve" -> AgendaHelper.resolveTime(game, null);
            case "pbd1000decks" -> game.pbd1000decks();
            case "action" -> startActionPhase(event, game);
            case "playerSetup" -> ButtonHelper.offerPlayerSetupButtons(event.getMessageChannel(), game);
            default ->
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("status.phaseEffects.unknown").with("phase", phase),
                                        Lang.of(game),
                                        game));
        }
    }

    public static List<Button> getQueueSCPickButtons(Game game, Player player) {
        SupportedLanguage language = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        String alreadyQueued = game.getStoredValue(player.getFaction() + "scpickqueue");
        Set<Integer> alreadyPicked = new HashSet<>();
        for (Player p : game.getRealPlayers()) {
            if (p.getSCs() != null) {
                alreadyPicked.addAll(p.getSCs());
            }
        }
        boolean hasQueue = false;
        for (int x = 1; x < 9; x++) {
            String num = x + "";
            if (alreadyQueued.contains(num)) {
                hasQueue = true;
                continue;
            } else if (alreadyPicked.contains(x) && !game.isFowMode()) {
                continue;
            }
            TI4Emoji scEmoji = CardEmojis.getSCBackFromInteger(x);
            buttons.add(Buttons.green("queueScPick_" + num, game.getSCName(x, language), scEmoji));
        }
        if (!hasQueue)
            buttons.add(Buttons.red("deleteButtons", Msg.of("status.actions.decline.button"), Lang.of(game)));
        buttons.add(Buttons.gray("restartSCQueue", Msg.of("status.actions.restart.button"), Lang.of(game)));
        return buttons;
    }

    public static String getQueueSCMessage(Game game, Player player) {
        SupportedLanguage language = Lang.of(player);
        int number = PickStrategyCardService.getSCPickOrderNumber(game, player);
        String alreadyQueued = game.getStoredValue(player.getFaction() + "scpickqueue");
        int numQueued = alreadyQueued.split("_").length;
        if (alreadyQueued.isEmpty()) {
            numQueued = 0;
        }
        Msg prompt = game.isFowMode()
                ? Msg.of("status.queue.fog").with("player", player.getRepresentation())
                : Msg.of("status.queue.normal")
                        .with("player", player.getRepresentationNoPing())
                        .with("number", number);
        StringBuilder msg = new StringBuilder(Texts.getBean().render(prompt.with("count", numQueued), language, game));
        if (numQueued > 0) {
            msg.append(" ").append(Texts.getBean().render(Msg.of("status.queue.order"), Lang.of(game), game));
            int count = 1;
            for (String num : alreadyQueued.split("_")) {
                if (num.isEmpty()) {
                    continue;
                }
                TI4Emoji scEmoji = CardEmojis.getSCBackFromInteger(Integer.parseInt(num));
                msg.append(count)
                        .append(". ")
                        .append(game.getSCName(Integer.parseInt(num), language))
                        .append(' ')
                        .append(scEmoji)
                        .append('\n');
            }
        }
        return msg.toString();
    }

    public static void startStrategyPhase(GenericInteractionCreateEvent event, Game game) {
        StatusHelper.commitStatusScoringEvent(game);
        StatusCleanupService.returnEndStatusPNs(game);
        // Phase-end lore must fire before the round number increments below, so "end of round N"
        // round gates see the round they close; the matching phase-START fires after setPhaseOfGame.
        LoreService.showPhaseEndLore(game, "strategy");
        // for (Player player2 : game.getRealPlayers()) {
        //     if (game.getStoredValue("SpecialSession") != null
        //             && game.getStoredValue("SpecialSession").contains(player2.getFaction())
        //             && player2.getPlayableActionCards().contains("special_session")) {
        //         ActionCardHelper.playAC(event, game, player2, "special session", game.getMainGameChannel());
        //         return;
        //     }
        // }
        game.removeStoredValue("veylorBtExtraAgenda");
        ThirtyKActionCardHooks.onStrategyPhaseStart(event, game);

        for (Player player2 : game.getRealPlayers()) {
            String id = "sigma_machinations";
            ButtonHelperActionCards.checkForAssigningCrisis(game, player2);
            ButtonHelperActionCards.checkForAssigningStasis(game, player2);
            ButtonHelperActionCards.checkForAssigningExtremeDuress(game, player2);
            if (player2.getPromissoryNotesInPlayArea().contains(id)) {
                player2.removePromissoryNote(id);
                Player nomad = game.getPNOwner(id);
                nomad.setPromissoryNote(id);
                if (game.isFowMode()) {
                    MessageHelper.sendMessageToChannel(
                            player2.getCardsInfoThread(), "_Machinations_ has been returned to its owner.");
                    MessageHelper.sendMessageToChannel(
                            nomad.getCardsInfoThread(), "_Machinations_ has been returned to you.");
                } else {
                    MessageHelper.sendMessageToChannel(
                            game.getMainGameChannel(),
                            player2.getRepresentationNoPing() + " has returned _Machinations_ to "
                                    + nomad.getRepresentationNoPing() + ".");
                }
            }
        }
        int round = game.getRound();
        if (game.isHasHadAStatusPhase()) {
            round++;
            game.setRound(round);
            GameEventService.commit(game, GameEventType.ROUND_STARTED, null, Map.of("round", round));
            if (MegagameGroupService.isActive(game)) {
                MegagameStrategyPhaseService.startRound(game);
            }
        }
        if (game.getRound() == 1 && !game.isFowMode()) {
            Helper.setOrder(game);
            if (game.getActionsChannel() != null) {
                for (ThreadChannel threadChannel : game.getActionsChannel().getThreadChannels()) {
                    if ((!threadChannel.getName().contains("Cards Info-" + game.getName())
                                    && threadChannel.getName().contains("Cards Info-"))
                            || threadChannel.getName().contains("Draft Bag")) {
                        threadChannel.getManager().setArchived(true).queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                }
            }
        }
        game.removeStoredValue("shouldntChangeTurnOrder");
        for (Player p2 : game.getRealPlayers()) {
            if (p2.hasTech("tf-telepathic")) {
                game.setStoredValue("TFTelepathicHolder", p2.getFaction());
            } else {
                game.setStoredValue(
                        "TFTelepathicHolder",
                        game.getStoredValue("TFTelepathicHolder").replace(p2.getFaction(), ""));
            }
            if (game.isVeiledHeartMode()) {
                VeiledHeartService.checkForAssigningTelepathic(game, p2);
            }
        }
        // In FoW, this may be triggered from the GM room (the `/fow setup` wizard's Start Game button) -
        // route to the public game channel there instead of leaking into the GM's own channel. Non-fog
        // callers all already fire from the main channel, so event.getMessageChannel() stays unchanged.
        MessageHelper.sendMessageToChannel(
                game.isFowMode() ? game.getMainGameChannel() : event.getMessageChannel(),
                Msg.of("status.transition.round").with("round", round),
                game);
        for (Player player : game.getRealPlayers()) {
            StonebornAbilityHandler.drawTrovantousFragment(game, player);
        }
        for (Player player : game.getRealPlayers()) {
            if (!player.hasAbility("allure_of_darkness")) {
                continue;
            }
            List<Button> buttons = RevenantLeadersHandler.offerLichTokenChoices(player, game);
            if (!buttons.isEmpty()) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        player.getRepresentation()
                                + ", due to **Allure of Darkness**, please choose the player on whom to place the _Lich_ token.",
                        buttons);
            }
        }
        if (game.isShowBanners()) {
            BannerGenerator.drawPhaseBanner("strategy", round, game.getActionsChannel());
        }
        if (game.getRealPlayers().size() == 6) {
            game.setStrategyCardsPerPlayer(1);
        }
        if (game.isFeastOrFamineMode() && game.getRealPlayers().size() < 5) {
            if (game.getRound() % 2 == 0) {
                game.setStrategyCardsPerPlayer(1);
                MessageHelper.sendMessageToChannel(game.getMainGameChannel(), Msg.of("status.transition.famine"), game);
            } else {
                game.setStrategyCardsPerPlayer(2);
                MessageHelper.sendMessageToChannel(game.getMainGameChannel(), Msg.of("status.transition.feast"), game);
            }
        }
        ButtonHelperFactionSpecific.checkForNaaluPN(game);
        for (Player player2 : game.getRealPlayers()) {
            if (game.getStoredValue("Summit") != null
                    && game.getStoredValue("Summit").contains(player2.getFaction())
                    && player2.getPlayableActionCards().contains("summit")) {
                ActionCardHelper.playAC(event, game, player2, "summit", game.getMainGameChannel());
            }

            if (game.getStoredValue("Investments") != null
                    && game.getStoredValue("Investments").contains(player2.getFaction())
                    && player2.getPlayableActionCards().contains("investments")) {
                ActionCardHelper.playAC(event, game, player2, "investments", game.getMainGameChannel());
            }

            if (game.getStoredValue("PreRevolution") != null
                    && game.getStoredValue("PreRevolution").contains(player2.getFaction())
                    && player2.getPlayableActionCards().contains("revolution")) {
                ActionCardHelper.playAC(event, game, player2, "revolution", game.getMainGameChannel());
            }
            if (game.getStoredValue("Deflection") != null
                    && game.getStoredValue("Deflection").contains(player2.getFaction())
                    && player2.getPlayableActionCards().contains("deflection")) {
                ActionCardHelper.playAC(event, game, player2, "deflection", game.getMainGameChannel());
            }
            if (game.getStoredValue("Tartarus") != null
                    && game.getStoredValue("Tartarus").contains(player2.getFaction())
                    && player2.getPlayableActionCards().contains("tf-tartarus")) {
                ActionCardHelper.playAC(event, game, player2, "tf-tartarus", game.getMainGameChannel());
            }
            if (game.getStoredValue("Compose") != null
                    && game.getStoredValue("Compose").contains(player2.getFaction())
                    && player2.getPlayableActionCards().contains("tk-compose")) {
                ActionCardHelper.playAC(event, game, player2, "tk-compose", game.getMainGameChannel());
            }
            if (player2.hasLeader("zealotshero")
                    && player2.getLeader("zealotshero").get().isActive()
                    && !game.getStoredValue("zealotsHeroTechs").isEmpty()) {
                String list = game.getStoredValue("zealotsHeroTechs");
                List<Button> buttons = new ArrayList<>();
                for (String techID : list.split("-")) {
                    buttons.add(Buttons.green(
                            "purgeTech_" + techID,
                            "Purge " + Mapper.getTech(techID).getName()));
                }
                String msg = player2.getRepresentationUnfogged()
                        + " due to Saint Binal, the Rhodun hero, you have to purge 2 technologies. Use buttons to purge ";
                MessageHelper.sendMessageToChannelWithButtons(
                        player2.getCorrectChannel(), msg + "the first technology.", buttons);
                MessageHelper.sendMessageToChannelWithButtons(
                        player2.getCorrectChannel(), msg + "the second technology.", buttons);
                PlayHeroService.removeLeader(game, player2, player2.unsafeGetLeader("zealotshero"));
                ButtonHelperHeroes.checkForMykoHero(game, "zealotshero", player2);
                game.setStoredValue("zealotsHeroTechs", "");
                game.setStoredValue("zealotsHeroPurged", "true");
            }
            if (player2.hasAbility("tight_scheduling")
                    && !game.getStoredValue("tightSchedulingAgendas_" + player2.getFaction())
                            .isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        game.isFowMode() ? player2.getCorrectChannel() : game.getActionsChannel(),
                        player2.getRepresentation()
                                + " **REMINDER**: please finish resolving _Tight Scheduling_. Buttons are in your cards info thread.");
            }
            if (game.playerHasLeaderUnlockedOrAlliance(player2, "kairncommander")) {
                var commanderButtons = KairnLeadershandler.offerSerelVennButtons(player2, game);
                if (!commanderButtons.isEmpty()) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            game.isFowMode() ? player2.getCorrectChannel() : event.getMessageChannel(),
                            player2.getRepresentation()
                                    + ", due to Serel Venn, the Kairn commander, you may explore 1 non-home, non-legendary planet as any trait.",
                            commanderButtons);
                }
            }
        }
        if (!game.getStoredValue("agendaConstitution").isEmpty()) {
            game.setStoredValue("agendaConstitution", "");
            for (Player player2 : game.getRealPlayers()) {
                var exhausted = new ArrayList<String>();
                for (String planet : player2.getPlanets()) {
                    if (planet.contains("custodia") || planet.contains("ghoti")) {
                        continue;
                    }
                    if (game.getTileFromPlanet(planet) == player2.getHomeSystemTile()) {
                        player2.exhaustPlanet(planet);
                        exhausted.add(Helper.getPlanetRepresentation(planet, game));
                    }
                }
                if (exhausted.size() >= 2) {
                    MessageHelper.sendMessageToChannel(
                            player2.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("status.phaseEffects.constitutionMany")
                                                    .with("player", player2.getRepresentationUnfogged())
                                                    .with(
                                                            "others",
                                                            String.join(
                                                                    ", ", exhausted.subList(0, exhausted.size() - 1)))
                                                    .with("last", exhausted.getLast()),
                                            Lang.of(game),
                                            game));
                } else if (exhausted.size() == 1) {
                    MessageHelper.sendMessageToChannel(
                            player2.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("status.phaseEffects.constitutionOne")
                                                    .with("player", player2.getRepresentationUnfogged())
                                                    .with("planet", exhausted.getFirst()),
                                            Lang.of(game),
                                            game));
                } else {
                    MessageHelper.sendMessageToChannel(
                            player2.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("status.phaseEffects.constitutionNone")
                                                    .with("player", player2.getRepresentationUnfogged()),
                                            Lang.of(game),
                                            game));
                }
            }
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean().render(Msg.of("status.phaseEffects.constitution"), Lang.of(game), game));
        }
        if (!game.getStoredValue("agendaChecksNBalancesAgainst").isEmpty()) {
            game.setStoredValue("agendaChecksNBalancesAgainst", "");
            for (Player player2 : game.getRealPlayers()) {
                String message;
                List<Button> buttons = Helper.getPlanetRefreshButtons(player2, game);
                if (buttons.size() <= 3) {
                    message = Texts.getBean()
                            .render(
                                    Msg.of("status.phaseEffects.ready")
                                            .with("player", player2.getRepresentationUnfogged()),
                                    Lang.of(game),
                                    game);
                    PlanetService.refreshAllPlanets(player2);
                    buttons = new ArrayList<>();
                } else {
                    message = Texts.getBean()
                            .render(
                                    Msg.of("status.phaseEffects.choose")
                                            .with("player", player2.getRepresentationUnfogged()),
                                    Lang.of(game),
                                    game);
                    buttons.add(Buttons.red(
                            "deleteButtons_spitItOut",
                            Msg.of("status.actions.ready.button"),
                            Lang.of(game))); // spitItOut
                }
                MessageHelper.sendMessageToChannelWithButtons(player2.getCorrectChannel(), message, buttons);
            }
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean().render(Msg.of("status.phaseEffects.refresh"), Lang.of(game), game));
        }
        if (!game.getStoredValue("agendaArmsReduction").isEmpty()) {
            game.setStoredValue("agendaArmsReduction", "");
            for (Player player2 : game.getRealPlayers()) {
                var exhausted = new ArrayList<String>();
                for (String planet : player2.getPlanets()) {
                    if (planet.contains("custodia") || planet.contains("ghoti")) {
                        continue;
                    }
                    if (ButtonHelper.isPlanetTechSkip(planet, game)) {
                        player2.exhaustPlanet(planet);
                        exhausted.add(Helper.getPlanetRepresentation(planet, game));
                    }
                }
                if (exhausted.size() >= 2) {
                    MessageHelper.sendMessageToChannel(
                            player2.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("status.phaseEffects.armsMany")
                                                    .with("player", player2.getRepresentationUnfogged())
                                                    .with(
                                                            "others",
                                                            String.join(
                                                                    ", ", exhausted.subList(0, exhausted.size() - 1)))
                                                    .with("last", exhausted.getLast()),
                                            Lang.of(game),
                                            game));
                } else if (exhausted.size() == 1) {
                    MessageHelper.sendMessageToChannel(
                            player2.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("status.phaseEffects.armsOne")
                                                    .with("player", player2.getRepresentationUnfogged())
                                                    .with("planet", exhausted.getFirst()),
                                            Lang.of(game),
                                            game));
                }
            }
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean().render(Msg.of("status.phaseEffects.arms"), Lang.of(game), game));
        }

        if (!game.getStoredValue("agendaRevolution").isEmpty()) {
            game.setStoredValue("agendaRevolution", "");
            for (Player player2 : game.getRealPlayers()) {
                String message = Texts.getBean()
                        .render(
                                Msg.of("status.phaseEffects.revolution")
                                        .with("player", player2.getRepresentationUnfogged())
                                        .with("count", player2.getTechs().size()),
                                Lang.of(game),
                                game);

                List<Button> buttons = Helper.getPlanetExhaustButtons(player2, game);
                buttons.add(Buttons.red(
                        "deleteButtons_spitItOut",
                        Msg.of("status.actions.exhaust.button"),
                        Lang.of(game))); // spitItOut
                MessageHelper.sendMessageToChannelWithButtons(player2.getCardsInfoThread(), message, buttons);
            }
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean().render(Msg.of("status.phaseEffects.revolutionSent"), Lang.of(game), game));
        }

        if (!game.getStoredValue("agendaRepGov").isEmpty()) {
            for (Player player2 : game.getRealPlayers()) {
                if (game.getStoredValue("agendaRepGov").contains(player2.getFaction())) {
                    var exhausted = new ArrayList<String>();
                    for (String planet : player2.getPlanets()) {
                        Planet p = game.getPlanetsInfo().get(planet);
                        if (p != null && p.getPlanetTypes().contains("cultural")) {
                            player2.exhaustPlanet(planet);
                            exhausted.add(Helper.getPlanetRepresentation(planet, game));
                        }
                    }
                    if (exhausted.size() >= 2) {
                        MessageHelper.sendMessageToChannel(
                                player2.getCardsInfoThread(),
                                Texts.getBean()
                                        .render(
                                                Msg.of("status.phaseEffects.representativeMany")
                                                        .with("player", player2.getRepresentationUnfogged())
                                                        .with(
                                                                "others",
                                                                String.join(
                                                                        ", ",
                                                                        exhausted.subList(0, exhausted.size() - 1)))
                                                        .with("last", exhausted.getLast()),
                                                Lang.of(game),
                                                game));
                    } else if (exhausted.size() == 1) {
                        MessageHelper.sendMessageToChannel(
                                player2.getCardsInfoThread(),
                                Texts.getBean()
                                        .render(
                                                Msg.of("status.phaseEffects.representativeOne")
                                                        .with("player", player2.getRepresentationUnfogged())
                                                        .with("planet", exhausted.getFirst()),
                                                Lang.of(game),
                                                game));
                    } else {
                        MessageHelper.sendMessageToChannel(
                                player2.getCardsInfoThread(),
                                Texts.getBean()
                                        .render(
                                                Msg.of("status.phaseEffects.representativeNone")
                                                        .with("player", player2.getRepresentationUnfogged()),
                                                Lang.of(game),
                                                game));
                    }
                }
            }
            game.setStoredValue("agendaRepGov", "");
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean().render(Msg.of("status.phaseEffects.representative"), Lang.of(game), game));
        }
        if (game.isFowMode()) {
            // See the "Started Round" send above - same GM-room leak, same fix.
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), Msg.of("status.transition.speaker"), game);
        }
        Player firstSCPicker;
        if (!game.hasAnyPriorityTrackMode()) {
            if (game.getPlayer(game.getSpeakerUserID()) != null) {
                firstSCPicker = game.getPlayers().get(game.getSpeakerUserID());
            } else {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("status.transition.speakerMissing"), game);
                return;
            }
            if (!firstSCPicker.getSCs().isEmpty() && game.getRealPlayers().size() > 1) {
                firstSCPicker = Helper.getSpeakerOrderFromThisPlayer(firstSCPicker, game)
                        .get(1);
            }
        } else {
            if (game.getPriorityTrackMode() != PriorityTrackMode.AFTER_SPEAKER) {
                PriorityTrackHelper.PrintPriorityTrack(game);
            } else {
                Player speaker = game.getSpeaker();
                List<Player> priorityTrack = PriorityTrackHelper.getPriorityTrack(game);
                StringBuilder sb = new StringBuilder("**Priority Track (Speaker first)**\n");
                if (speaker != null) {
                    sb.append(MiscEmojis.SpeakerToken)
                            .append(' ')
                            .append(speaker.getRepresentation())
                            .append('\n');
                }
                for (var i = 0; i < priorityTrack.size(); i++) {
                    int priority = i + 1;
                    if (priorityTrack.get(i) == null) {
                        sb.append(String.format("%d.\n", priority));
                    } else if (priorityTrack.get(i).equals(speaker)) {
                        Player player = priorityTrack.get(i);
                        sb.append(String.format("%d. ~~%s~~\n", priority, player.getRepresentationNoPing()));
                    } else {
                        Player player = priorityTrack.get(i);
                        sb.append(String.format("%d. %s\n", priority, player.getRepresentation()));
                    }
                }
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), sb.toString());
            }
            // Use this helper to get the Priority Track, because it also respects Speaker-first SC pick setting
            List<Player> scPickOrder = PickStrategyCardService.getSCPickOrder(game);
            var firstInPriorityOrder = scPickOrder.stream()
                    .filter(Objects::nonNull)
                    .filter(p -> p.getSCs().size() < game.getStrategyCardsPerPlayer())
                    .findFirst();
            if (firstInPriorityOrder.isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("status.transition.priority"), game);
                return;
            }
            firstSCPicker = firstInPriorityOrder.get();
        }
        String message = Texts.getBean()
                .render(
                        Msg.of("status.transition.firstPick").with("player", firstSCPicker.getRepresentationUnfogged()),
                        Lang.of(game),
                        game);
        game.updateActivePlayer(firstSCPicker);
        game.setPhaseOfGame("strategy");
        BeansRelicHandler.addHamitsTreasureTradeGoodsAtStrategyPhaseStart(game);
        BeansRelicHandler.offerTheSilenceAtStrategyPhaseStart(game);
        for (Player player : game.getRealPlayers()) {
            XyrixLeadersHandler.offerHeroAtStrategyPhaseStart(game, player);
        }
        if (game.getRound() == 1) {
            GameStartedRecorder.recordOnce(game);
        }
        GameEventService.commit(game, GameEventType.PHASE_STARTED, null, Map.of("phase", "strategy"));
        PlayerAreaWarningService.warnAllPlayers(game);
        GMService.logActivity(
                game,
                Texts.getBean()
                        .render(
                                Msg.of("status.window.log.Strategy").with("round", game.getRound()),
                                Lang.of(game),
                                game),
                true);
        LoreService.showPhaseStartLore(game, "strategy");
        FowCommunicationThreadService.checkAllCommThreads(game);
        SpinService.executeSpinsForTrigger(game, SpinService.AutoTrigger.STRATEGY);
        String pickSCMsg = " " + Texts.getBean().render(Msg.of("status.transition.pick"), Lang.of(game), game);
        if (game.getLaws().containsKey("checks") || game.getLaws().containsKey("absol_checks")) {
            pickSCMsg = " " + Texts.getBean().render(Msg.of("status.transition.give"), Lang.of(game), game);
        } else {
            if (game.getRealPlayers().size() < 9 && game.getStrategyCardsPerPlayer() == 1 && !game.isHomebrewSCMode()) {
                for (Player player2 : game.getRealPlayers()) {
                    int number = PickStrategyCardService.getSCPickOrderNumber(game, player2);
                    if (number == 1
                            || (number == 8 && !game.isFowMode())
                            || !player2.getSCs().isEmpty()) {
                        continue;
                    }
                    var userSettings = UserSettingsManager.get(player2.getUserID());
                    if (!userSettings.isPrefersPrePassOnSC()) {
                        continue;
                    }
                    MessageHelper.sendMessageToChannel(
                            player2.getCardsInfoThread(),
                            Msg.of("status.transition.rank").with("player", player2.getRepresentationUnfogged()),
                            game);
                    MessageHelper.sendMessageToChannelWithButtons(
                            player2.getCardsInfoThread(),
                            getQueueSCMessage(game, player2),
                            getQueueSCPickButtons(game, player2));
                }
            }
        }
        ButtonHelperAbilities.giveKeleresCommsNTg(game, event);
        game.setStoredValue("startTimeOfRound" + game.getRound() + "Strategy", System.currentTimeMillis() + "");
        if (MegagameGroupService.isActive(game)) {
            MegagameStrategyPhaseService.pingFirstPickers(game, pickSCMsg);
        } else if (firstSCPicker.isNpc()) {
            PickStrategyCardService.checkForQueuedSCPick(null, firstSCPicker, game, "");
        } else {
            MessageHelper.sendMessageToChannelWithButtons(
                    firstSCPicker.getCorrectChannel(),
                    message + pickSCMsg,
                    Helper.getRemainingSCButtons(game, firstSCPicker));
        }

        for (Player player2 : game.getRealPlayers()) {
            TheodisiAgendaResolver.resolveMinisterFools(game, player2);
            if (player2.hasAbility("hydromorphic")) {
                HydromorphicHelper.draw(game, player2, 2);
                ActionCardHelper.drawActionCards(player2, 2);
            }
            KairnBreakthroughHandler.refreshRelics(game, player2);
            ArcanumPromissoryHandler.offerScrollOfAscension(game, player2);
            if (player2.getActionCards() != null
                    && player2.getPlayableActionCards().contains("summit")) {
                MessageHelper.sendMessageToChannel(
                        player2.getCardsInfoThread(),
                        Msg.of("status.transition.summit").with("player", player2.getRepresentationUnfogged()),
                        game);
            }
            if (player2.hasAbility("underhanded_maneuver")
                    && !player2.getAbilityNeighbours().isEmpty()) {
                ArvaxiAbilityHandler.offerUndHandManeuver(player2);
            }
            for (String pn : player2.getPromissoryNotes().keySet()) {
                if (!player2.ownsPromissoryNote("scepter") && "scepter".equalsIgnoreCase(pn)) {
                    PromissoryNoteModel promissoryNote = Mapper.getPromissoryNote(pn);
                    Player owner = game.getPNOwner(pn);
                    Button transact = Buttons.green(
                            "resolvePNPlay_" + pn, "Play " + promissoryNote.getName(), owner.getFactionEmoji());
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(transact);
                    buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                    String cyberMessage = player2.getRepresentationUnfogged()
                            + Texts.getBean().render(Msg.of("status.window.scepter"), Lang.of(game), game);
                    MessageHelper.sendMessageToChannelWithButtons(player2.getCardsInfoThread(), cyberMessage, buttons);
                    if (!game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                game.getMainGameChannel(),
                                Texts.getBean().render(Msg.of("status.window.wait"), Lang.of(game), game));
                    }
                }
            }
        }

        // Pulsar destruction logic
        game.getTileMap().values().stream()
                .filter(tile -> "sig02".equals(tile.getTileID()))
                .forEach(pulsar -> pulsar.getSpaceUnitHolder()
                        .getUnitColorsOnHolder()
                        .forEach(playerColor -> {
                            pulsar.removeAllUnits(playerColor);
                            Player p = game.getPlayerFromColorOrFaction(playerColor);
                            if (p.isRealPlayer()) {
                                MessageHelper.sendMessageToChannel(
                                        p.getCorrectChannel(),
                                        p.getRepresentationUnfogged() + ", units in Pulsar (" + pulsar.getPosition()
                                                + ") were destroyed.");
                            }
                        }));

        if (game.isAcd2() && game.getRound() > 1) {
            handleStartOfStrategyForAcd2(game);
        }
        if (!game.isFowMode()) {
            ButtonHelper.updateMap(game, event, Msg.of("status.map.strategy").with("round", game.getRound()));
        }
    }

    private static void handleStartOfStrategyForAcd2(Game game) {
        boolean deflectionDiscarded = game.isACInDiscard("Deflection");
        boolean revolutionDiscarded = game.isACInDiscard("Revolution");
        StringJoiner stringJoiner =
                new StringJoiner(" " + Texts.getBean().render(Msg.of("status.window.and"), Lang.of(game), game) + " ");
        if (!deflectionDiscarded) stringJoiner.add("_Deflection_");
        if (!revolutionDiscarded) stringJoiner.add("_Revolution_");
        String acd2Shenanigans;
        if (stringJoiner.length() > 0) {
            acd2Shenanigans = Texts.getBean()
                    .render(
                            Msg.of("status.window.cards")
                                    .with("cards", stringJoiner.toString())
                                    .with("ping", game.getPing()),
                            Lang.of(game),
                            game);
            handleStartOfStrategyForAcd2Player(game);
        } else {
            acd2Shenanigans = Texts.getBean().render(Msg.of("status.window.discarded"), Lang.of(game), game);
        }
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), acd2Shenanigans);
    }

    private static void handleStartOfStrategyForAcd2Player(Game game) {
        for (Player player : game.getRealPlayers()) {
            if (player.getPlayableActionCards().contains("deflection")) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        player.getRepresentationUnfogged()
                                + Texts.getBean().render(Msg.of("status.window.deflection"), Lang.of(game), game));
            }
            if (player.getPlayableActionCards().contains("revolution")) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        player.getRepresentationUnfogged()
                                + Texts.getBean().render(Msg.of("status.window.revolution"), Lang.of(game), game));
            }
        }
    }

    public static void sendStatusReminders(Game game, Player player) {
        if (game.getRound() < 4) {
            StringBuilder preferences = new StringBuilder();
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) {
                    continue;
                }
                String old = game.getStoredValue(p2.getUserID() + "anonDeclare");
                if (!old.isEmpty() && !old.toLowerCase().contains("strong")) {
                    preferences
                            .append(GameSurveyService.displayAnswer(game, old))
                            .append("; ");
                }
            }
            if (!preferences.isEmpty()) {
                preferences = new StringBuilder(preferences.substring(0, preferences.length() - 2));
                preferences = new StringBuilder(Texts.getBean()
                        .render(
                                Msg.of("status.window.preferences")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("preferences", preferences.toString()),
                                Lang.of(game),
                                game));
                MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), preferences.toString());
            }
        }

        Leader playerLeader = player.getLeader("naaluhero").orElse(null);
        if (player.hasLeader("naaluhero")
                && player.getLeaderByID("naaluhero").isPresent()
                && playerLeader != null
                && !playerLeader.isLocked()) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    "naaluHeroInitiation",
                    Msg.of("status.actions.naalu.button"),
                    Lang.of(game),
                    LeaderEmojis.NaaluHero));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    player.getRepresentationUnfogged()
                            + Texts.getBean().render(Msg.of("status.window.oracle"), Lang.of(game), game),
                    buttons);
        }
        playerLeader = player.getLeader("poisonhero").orElse(null);
        if (player.hasLeader("poisonhero")
                && player.getLeaderByID("poisonhero").isPresent()
                && !playerLeader.isLocked()) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    "poisonHeroInitiation",
                    Msg.of("status.actions.poison.button"),
                    Lang.of(game),
                    LeaderEmojis.NaaluHero));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    player.getRepresentationUnfogged()
                            + Texts.getBean().render(Msg.of("status.window.poison"), Lang.of(game), game),
                    buttons);
        }

        if (player.getRelics() != null && player.hasRelic("mawofworlds") && game.isCustodiansScored()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentationUnfogged()
                            + Texts.getBean().render(Msg.of("status.window.maw"), Lang.of(game), game)
                            + " " + Texts.getBean().render(Msg.of("status.window.timing"), Lang.of(game), game));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    player.getRepresentationUnfogged()
                            + Texts.getBean().render(Msg.of("status.window.resolveMaw"), Lang.of(game), game),
                    ButtonHelper.getMawButtons(Lang.of(game)));
        }
        if (player.hasTech("bio")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + " "
                            + Texts.getBean().render(Msg.of("status.window.bio"), Lang.of(game), game));
            ButtonHelper.resolveTransitDiodesStep1(game, player);
        }
        if (game.isCustodiansScored() && player.hasTech("dsrohdy")) {
            TechnologyModel dsrohdy = Mapper.getTech("dsrohdy");
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentationUnfogged()
                            + " you have " + dsrohdy.getRepresentation(false) + " and may choose a player.\n"
                            + "They must produce 1 ship in a system that contains 1 or more of their space docks or war suns.");
            for (String tech : player.getTechs()) {
                if (Mapper.getTech(tech).isUnitUpgrade()) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCardsInfoThread(),
                            "",
                            ButtonHelperModifyUnits.getContractualObligationsButtons(game, player));
                }
            }
        }
        if (player.getRelics() != null && player.hasRelic("twilight_mirror") && game.isCustodiansScored()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentationUnfogged()
                            + Texts.getBean().render(Msg.of("status.window.mirror"), Lang.of(game), game));
            List<Button> playerButtons = new ArrayList<>();
            playerButtons.add(Buttons.green(
                    "resolveTwilightMirror",
                    Msg.of("status.actions.mirror.button"),
                    Lang.of(game),
                    ExploreEmojis.Relic));
            playerButtons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    player.getRepresentationUnfogged() + " "
                            + Texts.getBean().render(Msg.of("status.window.useMirror"), Lang.of(game), game),
                    playerButtons);
        }
        if (player.getRelics() != null && player.hasRelic("emphidia")) {
            for (String pl : player.getPlanetsAllianceMode()) {
                Tile tile = game.getTile(AliasHandler.resolveTile(pl));
                if (tile == null) {
                    continue;
                }
                UnitHolder unitHolder = tile.getUnitHolders().get(pl);
                if (unitHolder != null
                        && unitHolder.getTokenList() != null
                        && unitHolder.getTokenList().contains("attachment_tombofemphidia.png")) {
                    MessageHelper.sendMessageToChannel(
                            player.getCardsInfoThread(),
                            player.getRepresentationUnfogged()
                                    + Texts.getBean().render(Msg.of("status.window.crown"), Lang.of(game), game));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCardsInfoThread(),
                            player.getRepresentationUnfogged()
                                    + Texts.getBean().render(Msg.of("status.window.resolveCrown"), Lang.of(game), game),
                            ButtonHelper.getCrownButtons(Lang.of(game)));
                }
            }
        }

        if (player.getPlayableActionCards().contains("stability")) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentationUnfogged()
                            + Texts.getBean().render(Msg.of("status.window.political"), Lang.of(game), game));
        }

        if (player.getPlayableActionCards().contains("abs") && game.isCustodiansScored()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentationUnfogged()
                            + Texts.getBean().render(Msg.of("status.window.ancient"), Lang.of(game), game));
        }

        ObsidianPromissoryHandler.sendStatusPhaseReminder(player);
        for (String pn : player.getPromissoryNotes().keySet()) {
            if (!player.ownsPromissoryNote("sigma_machinations") && "sigma_machinations".equalsIgnoreCase(pn)) {
                String cyberMessage = player.getRepresentationUnfogged()
                        + Texts.getBean().render(Msg.of("status.window.machinations"), Lang.of(game), game);
                MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), cyberMessage);
            }
        }

        if (game.isMonumentsMode()
                && (player.hasUnit("winnu_monument")
                        || MonumentsService.isMonumentOnBoard(game, player, "winnu_monument"))
                && !MonumentsService.isMonumentOnBoard(game, player, "winnu_monument")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    player.getRepresentation()
                            + Texts.getBean().render(Msg.of("status.window.vault"), Lang.of(game), game)
                            + Texts.getBean().render(Msg.of("status.window.vaultCost"), Lang.of(game), game),
                    List.of(
                            Buttons.green(
                                    player.factionButtonChecker() + "winnuMonumentSpendResources",
                                    Msg.of("status.actions.vault.button"),
                                    Lang.of(game),
                                    UnitEmojis.Monument),
                            Buttons.declineDeleteButtons(Lang.of(game))));
        } else if (game.isMonumentsMode() && MonumentsService.isMonumentOnBoard(game, player, "winnu_monument")) {
            int gainedTg = MonumentsService.getWinnuMonumentTradeGoodCount(game, player);
            player.setTg(player.getTg() + gainedTg);
            MonumentsService.setWinnuMonumentTradeGoodCount(game, player, 0);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " gained " + gainedTg + " trade good" + (gainedTg == 1 ? "" : "s")
                            + " from _The Imperial Vault_."
                            + " Their trade goods are now " + player.getTg() + ".");
        }
    }

    public static void startStatusHomework(GenericInteractionCreateEvent event, Game game) {
        StatusHelper.commitStatusScoringEvent(game);
        game.setPhaseOfGame("statusHomework");
        VeylorAbilitiesHandler.returnUnassignedTightSchedulingAgendas(game);
        game.setStoredValue("startTimeOfRound" + game.getRound() + "StatusHomework", System.currentTimeMillis() + "");
        GMService.logActivity(
                game,
                Texts.getBean()
                        .render(
                                Msg.of("status.window.log.StatusHomework").with("round", game.getRound()),
                                Lang.of(game),
                                game),
                true);
        for (Player player : game.getRealPlayers()) {
            ActionCardHelper.sendAmendmentReminder(player);
        }
        // first do cleanup if necessary
        int playersWithSCs = 0;
        for (Player player : game.getRealPlayers()) {
            if (player.getSCs() != null
                    && !player.getSCs().isEmpty()
                    && !player.getSCs().contains(0)) {
                playersWithSCs++;
            }
        }
        String message2 = Texts.getBean().render(Msg.of("status.transition.homework"), Lang.of(game), game);

        if (playersWithSCs > 0) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Msg.of("status.transition.cleanup").with("game", game.getPing()),
                    game);
            StatusCleanupService.runStatusCleanup(game);
            if (!game.isFowMode()) {
                MapRenderPipeline.queue(
                        game,
                        event,
                        DisplayType.map,
                        fileUpload -> MessageHelper.sendFileUploadToChannel(game.getActionsChannel(), fileUpload));
            }
        }
        for (Player player : game.getRealPlayers()) {
            sendStatusReminders(game, player);
        }
        MyrrAbilitiesHandler.offerFactoryLeaseProduction(game);
        if (game.getRealPlayers().stream().anyMatch(player -> player.hasAbility("the_waking"))) {
            DreamAbilitiesHandler.offerTheWakingButtons(game);
        }

        Button yssarilPolicy = null;
        for (Player player : game.getRealPlayers()) {
            if (IsPlayerElectedService.isPlayerElected(game, player, "minister_policy")
                    && player.hasAbility("scheming")) {
                yssarilPolicy = Buttons.gray(
                        player.factionButtonChecker() + "yssarilMinisterOfPolicy",
                        Msg.of("status.actions.policy.button"),
                        Lang.of(game),
                        FactionEmojis.Yssaril);
            }
            if (ButtonHelper.isLawInPlay(game, "absol_minspolicy")
                    && IsPlayerElectedService.isPlayerElected(game, player, "absol_minspolicy")) {
                List<Button> absButtons = new ArrayList<>();
                absButtons.add(Buttons.green(
                        player.factionButtonChecker() + "cymiaeHeroStep1_"
                                + (game.getRealPlayers().size() + 1),
                        Msg.of("status.window.minister.button"),
                        Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " "
                                + Texts.getBean().render(Msg.of("status.window.minister"), Lang.of(game), game),
                        absButtons);
            }
        }
        boolean custodiansTaken = game.isCustodiansScored();
        Button passOnAbilities = Buttons.red(
                "pass_on_abilities",
                Msg.of("status.end.readyFor.button").with("phase", statusEndNextPhase(game)),
                Lang.of(game));
        if (custodiansTaken || game.isOmegaPhaseMode()) {
            message2 += "- _Political Stability_\n- _Ancient Burial Sites_\n";
            boolean crownPresent = false, mawPresent = false, neuraloopPresent = false, oraclePresent = false;
            for (Player p : game.getRealPlayers()) {
                crownPresent |= p.hasRelic("emphidia");
                mawPresent |= p.hasRelic("mawofworlds");
                neuraloopPresent |= p.hasRelic("neuraloop");
                oraclePresent |= p.hasLeader("naaluHero");
            }
            if (crownPresent) message2 += "- _The Crown of Emphidia_\n";
            if (mawPresent) message2 += "- _Maw of Worlds_\n";
            if (neuraloopPresent) message2 += "- _Neuraloop_\n";
            if (oraclePresent)
                message2 += Texts.getBean().render(Msg.of("status.transition.oracle"), Lang.of(game), game);
        } else {
            message2 += "- _Political Stability_\n- _Summit_\n- _Manipulate Investments_\n";
        }
        message2 += Texts.getBean()
                .render(
                        Msg.of("status.transition.ready").with("button", passOnAbilities.getLabel()),
                        Lang.of(game),
                        game);
        List<Button> buttons = new ArrayList<>();
        if (game.isFowMode() && !FoWHelper.isFogQol01(game)) {
            Button draw1AC = Buttons.green(
                    "drawStatusACs", Msg.of("status.actions.draw.button"), Lang.of(game), CardEmojis.getACEmoji(game));
            buttons.add(draw1AC);
        }
        Button getCCs = Buttons.green(
                        "redistributeCCButtons", Msg.of("status.actions.redistribute.button"), Lang.of(game))
                .withEmoji(Emoji.fromFormatted("🔺"));
        buttons.add(getCCs);
        buttons.add(passOnAbilities);
        if (yssarilPolicy != null) {
            buttons.add(yssarilPolicy);
        }

        Consumer<Message> trackStatusEnd = message -> GameMessageManager.replace(
                game.getName(),
                new GameMessage(message.getId(), GameMessageType.STATUS_END, game.getLastModifiedDate()));
        if (MegagameGroupService.hasTagOutsideFog(game)) {
            MessageHelper.splitAndSentWithAction(message2, game.getMainGameChannel(), buttons, trackStatusEnd);
        } else {
            MessageCreateData messageObject = new MessageCreateBuilder()
                    .addContent(message2)
                    .addComponents(ActionRow.of(buttons))
                    .build();
            game.getMainGameChannel().sendMessage(messageObject).queue(trackStatusEnd);
        }

        for (Player player : game.getRealPlayers()) {
            if (!player.getAllianceMembers().isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(), Msg.of("status.transition.exchange"), game);
                break;
            }
            if (player.hasTech("dsrohdy") && custodiansTaken) {
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(), Msg.of("status.transition.contract"), game);
                break;
            }
        }
        GMService.createFOWStatusSummary(game);
        GameLaunchThreadHelper.checkIfCanCloseGameLaunchThread(game, false);
        if (game.isCivilizedSocietyMode()) {
            Helper.checkEndGameCivilizedSociety(game);
        }
        if (!game.isFowMode()) {
            ButtonHelper.updateMap(game, event, Msg.of("status.map.homework").with("round", game.getRound()));
        }
        StatusHelper.sendRemoveBreachButtons(game);
    }

    public static void startActionPhase(GenericInteractionCreateEvent event, Game game) {
        startActionPhase(event, game, true);
    }

    public static void postSurveyResults(Game game) {
        int completedSurvey = 0;
        if (!game.getRealPlayers().isEmpty()) {
            for (Player p2 : game.getRealPlayers()) {
                var userSettings = UserSettingsManager.get(p2.getUserID());
                if (userSettings.isHasAnsweredSurvey()) {
                    completedSurvey++;
                }
            }
        } else {
            for (Player p2 : game.getPlayers().values()) {
                var userSettings = UserSettingsManager.get(p2.getUserID());
                if (userSettings.isHasAnsweredSurvey()) {
                    completedSurvey++;
                }
            }
        }
        if (game.getRound() == 1
                && !game.isFowMode()
                && completedSurvey > 2
                && game.getStoredValue("postedSurvey").isEmpty()) {
            String header = Texts.getBean().render(Msg.of("status.survey.header"), Lang.of(game), game);
            StringBuilder question1 =
                    new StringBuilder(Texts.getBean().render(Msg.of("status.survey.whispers"), Lang.of(game), game));
            StringBuilder question2 =
                    new StringBuilder(Texts.getBean().render(Msg.of("status.survey.support"), Lang.of(game), game));
            StringBuilder question4 =
                    new StringBuilder(Texts.getBean().render(Msg.of("status.survey.win"), Lang.of(game), game));
            StringBuilder question3 =
                    new StringBuilder(Texts.getBean().render(Msg.of("status.survey.rollback"), Lang.of(game), game));
            StringBuilder question5 =
                    new StringBuilder(Texts.getBean().render(Msg.of("status.survey.meta"), Lang.of(game), game));
            List<Player> randomPlayers = new ArrayList<>();
            if (!game.getRealPlayers().isEmpty()) {
                randomPlayers.addAll(game.getRealPlayers());
            } else {
                randomPlayers.addAll(game.getPlayers().values());
            }
            boolean anyoneWantsToBan = false;
            boolean anyoneWantsNoSwaps = false;
            boolean anyoneWantsLimitedWhispers = false;
            int noWhispersCount = 0;
            Collections.shuffle(randomPlayers, RandomHelper.current());
            for (Player player : randomPlayers) {
                var userSettings = UserSettingsManager.get(player.getUserID());
                if (!userSettings.isHasAnsweredSurvey()) {
                    continue;
                }
                if ("No Whispers".equalsIgnoreCase(userSettings.getWhisperPref())) {
                    noWhispersCount++;
                }
                question1
                        .append("* ")
                        .append(GameSurveyService.displayAnswer(game, userSettings.getWhisperPref()))
                        .append('\n');
                question2
                        .append("* ")
                        .append(GameSurveyService.displayAnswer(game, userSettings.getSupportPref()))
                        .append('\n');
                if (userSettings.getSupportPref().contains("Purge")) {
                    anyoneWantsToBan = true;
                }
                if (userSettings.getSupportPref().contains("Swap")) {
                    anyoneWantsNoSwaps = true;
                }
                if (userSettings.getWhisperPref().contains("Limited")) {
                    anyoneWantsLimitedWhispers = true;
                }
                question4
                        .append("* ")
                        .append(GameSurveyService.displayAnswer(game, userSettings.getWinmakingPref()))
                        .append('\n');
                question3
                        .append("* ")
                        .append(GameSurveyService.displayAnswer(game, userSettings.getTakebackPref()))
                        .append('\n');
                question5
                        .append("* ")
                        .append(GameSurveyService.displayAnswer(game, userSettings.getMetaPref()))
                        .append('\n');
            }
            MessageHelper.sendMessageToChannelAndPin(
                    game.getTableTalkChannel(),
                    game.getPing() + "\n" + header + question1 + question2 + question3 + question4 + question5);

            List<Button> buttons = new ArrayList<>();
            if (anyoneWantsNoSwaps || anyoneWantsToBan) {
                if (anyoneWantsNoSwaps) {
                    buttons.add(Buttons.blue("noSupportSwaps", Msg.of("status.actions.ban.button"), Lang.of(game)));
                }
                if (anyoneWantsToBan) {
                    buttons.add(Buttons.red("purgeSupports", Msg.of("status.actions.purge.button"), Lang.of(game)));
                }
                buttons.add(Buttons.gray("deleteButtons", Msg.of("status.actions.standard.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        game.getTableTalkChannel(), Msg.of("status.survey.supports"), game, buttons);
            }

            if (anyoneWantsLimitedWhispers) {
                buttons = new ArrayList<>();
                buttons.add(
                        Buttons.blue("setLimitedWhispers", Msg.of("status.actions.whispers.button"), Lang.of(game)));
                buttons.add(Buttons.gray("deleteButtons", Msg.of("status.actions.dismiss.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        game.getTableTalkChannel(), Msg.of("status.survey.limited"), game, buttons);
            }

            boolean majorityPrefersNoWhispers = noWhispersCount > randomPlayers.size() / 2;
            if (majorityPrefersNoWhispers) {
                game.setWhispersDisabled(true);
                MessageHelper.sendMessageToChannel(game.getMainGameChannel(), Msg.of("status.survey.disabled"), game);
            }

            MessageHelper.sendMessageToChannel(game.getTableTalkChannel(), Msg.of("status.survey.discuss"), game);
            game.setStoredValue("postedSurvey", "yes");
        }

        if (game.getRound() == 1
                && !game.isFowMode()
                && game.getStoredValue("offeredOverrulePurge").isEmpty()) {
            SupportedLanguage lang = Lang.of(game);
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.red("purgeOverrule", Msg.of("setup.create.purge.button"), lang));
            buttons.add(Buttons.gray("deleteButtons", Msg.of("setup.create.keep.button"), lang));
            MessageHelper.sendMessageToChannelWithButtons(
                    game.getTableTalkChannel(), Msg.of("setup.create.overrule"), game, buttons);
            game.setStoredValue("offeredOverrulePurge", "yes");
        }
    }

    public static void startActionPhase(GenericInteractionCreateEvent event, Game game, boolean incrementTgs) {
        WarGamesBrActionCardHandler.clear(game);
        boolean isFowPrivateGame = game.isFowMode();
        game.setStoredValue("willRevolution", "");
        playPreassignedGiftOfPrescience(event, game);
        LoreService.showPhaseLore(game, "action"); // before setPhaseOfGame: END lore reads the old phase
        game.setPhaseOfGame("action");
        for (Player player : game.getRealPlayers()) {
            XyrixTomeHandler.offerEndOfStrategyTome(game, player);
        }
        TurnActionLog.drain(game);
        for (Player player : game.getRealPlayers()) {
            MonumentsBRButtonHandler.offerArmageddonProject(game, player);
        }
        GameEventService.commit(game, GameEventType.PHASE_STARTED, null, Map.of("phase", "action"));
        GMService.logActivity(
                game,
                Texts.getBean()
                        .render(Msg.of("status.window.log.Action").with("round", game.getRound()), Lang.of(game), game),
                true);
        for (Player p2 : game.getRealPlayers()) {

            ButtonHelperActionCards.checkForAssigningCoup(game, p2);
            if (game.isVeiledHeartMode()) {
                VeiledHeartService.resolveTelepathicPreset(game, p2);
            }
            game.removeStoredValue("autoProveEndurance_" + p2.getFaction());
        }

        if (game.hasAnyPriorityTrackMode()) {
            PriorityTrackHelper.ClearPriorityTrack(game);
            if (game.getPriorityTrackMode() == PriorityTrackMode.THIS_ROUND_ONLY) {
                game.setPriorityTrackMode(PriorityTrackMode.NONE);
            }
        }

        List<Player> actionPhaseTurnOrder = game.getActionPhaseTurnOrder();
        TheodisiAgendaResolver.grantUnchosenTradeStrategyCard(game);
        actionPhaseTurnOrder = game.getActionPhaseTurnOrder();
        if (actionPhaseTurnOrder.isEmpty()) {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), Msg.of("status.transition.noOrder"), game);
            return;
        }
        Player nextPlayer = actionPhaseTurnOrder.getFirst();
        if (nextPlayer == null) {
            return;
        }
        PlayerAreaWarningService.warnAllPlayersExcept(game, nextPlayer);
        Set<Integer> scPickedList = new HashSet<>();
        for (Player player_ : game.getRealPlayers()) {
            scPickedList.addAll(player_.getSCs());
        }

        // ADD A TRADE GOOD TO UNPICKED STRATEGY CARDS
        if (incrementTgs) {
            game.incrementScTradeGoods();
            for (int sc : scPickedList) {
                game.setScTradeGood(sc, 0);
            }
        }
        if (isFowPrivateGame) {
            for (Player p2 : Helper.getSpeakerOrFullPriorityOrder(game)) {
                if (p2.hasTechReady("qdn") && p2.getTg() > 2 && p2.getStrategicCC() > 0) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            "startQDN",
                            Msg.of("status.actions.quantum.button"),
                            Lang.of(game),
                            TechEmojis.CyberneticTech));
                    buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            p2.getCorrectChannel(),
                            Msg.of("status.transition.privateOffer")
                                    .with("player", p2.getRepresentationUnfogged())
                                    .with("card", "Quantum Datahub Node"),
                            game,
                            buttons);
                }
                if (IsPlayerElectedService.isPlayerElected(game, p2, "arbiter")) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            "startArbiter", Msg.of("status.actions.arbiter.button"), Lang.of(game), CardEmojis.Agenda));
                    buttons.add(Buttons.red("declineArbiter", Msg.of("status.actions.decline.button"), Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            p2.getCorrectChannel(),
                            Msg.of("status.transition.privateOffer")
                                    .with("player", p2.getRepresentationUnfogged())
                                    .with("card", "Imperial Arbiter"),
                            game,
                            buttons);
                    MessageHelper.sendMessageToChannel(
                            game.getMainGameChannel(),
                            Msg.of("status.transition.waitArbiter").with("game", game.getPing()),
                            game);
                }
            }
            StartTurnService.turnStart(event, game, nextPlayer);
        } else {
            StringBuilder hold = new StringBuilder();
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Msg.of("status.transition.initiative").with("player", nextPlayer.getRepresentationNoPing()),
                    game);
            postSurveyResults(game);
            if (game.isShowBanners()) {
                BannerGenerator.drawPhaseBanner("action", game.getRound(), game.getActionsChannel());
            }
            ListTurnOrderService.turnOrder(event, game);
            StartTurnService.turnStart(event, game, nextPlayer);
            for (Player p2 : game.getRealPlayers()) {
                if (p2.hasTechReady("qdn") && p2.getTg() > 2 && p2.getStrategicCC() > 0) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            "startQDN",
                            Msg.of("status.actions.quantum.button"),
                            Lang.of(game),
                            TechEmojis.CyberneticTech));
                    buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            p2.getCorrectChannel(),
                            Msg.of("status.transition.offer")
                                    .with("player", p2.getRepresentationUnfogged())
                                    .with("card", "Quantum Datahub Node"),
                            game,
                            buttons);
                    hold = new StringBuilder("_Quantum Datahub Node_");
                }
                if (IsPlayerElectedService.isPlayerElected(game, p2, "arbiter")) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            "startArbiter", Msg.of("status.actions.arbiter.button"), Lang.of(game), CardEmojis.Agenda));
                    buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            p2.getCorrectChannel(),
                            Msg.of("status.transition.offer")
                                    .with("player", p2.getRepresentationUnfogged())
                                    .with("card", "Imperial Arbiter"),
                            game,
                            buttons);
                    hold.append((hold.isEmpty()) ? "" : " or ").append("_Imperial Arbiter_");
                }
            }
        }
        for (Player p2 : game.getRealPlayers()) {
            if (!game.isFowMode() || FoWHelper.isFogQol01(game)) {

                var userSettings = UserSettingsManager.get(p2.getUserID());
                if (!userSettings.isPrefersPrePassOnSC()) {
                    continue;
                }
                MessageHelper.sendMessageToChannel(
                        p2.getCardsInfoThread(),
                        Msg.of("status.transition.preDecline").with("player", p2.getRepresentationUnfogged()),
                        game);
                for (Integer sc : game.getSCList()) {
                    if (sc <= 0
                            || p2.getSCs().contains(sc)
                            || game.getStrategyCardModelByInitiative(sc).get().usesAutomationForSCID("pok5trade")
                            || (!game.isFowMode() && !scPickedList.contains(sc))
                            || !MegagameGroupService.allowsCard(game, p2, sc)) {
                        continue;
                    }
                    String card = game.getSCName(sc, Lang.of(game));
                    List<Button> scButtons = new ArrayList<>();
                    scButtons.add(Buttons.red(
                            "preDeclineSC_" + sc + "_yes",
                            Msg.of("status.transition.skip.button").with("card", card),
                            Lang.of(game)));
                    scButtons.add(Buttons.gray(
                            "preDeclineSC_" + sc + "_no", Msg.of("status.actions.later.button"), Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            p2.getCardsInfoThread(),
                            Msg.of("status.transition.decide").with("card", card),
                            game,
                            scButtons);
                }
            }
        }
        GameLaunchThreadHelper.checkIfCanCloseGameLaunchThread(game, false);
        if (!game.isFowMode()) {
            ButtonHelper.updateMap(game, event, Msg.of("status.map.action").with("round", game.getRound()));
        }
    }

    private static void playPreassignedGiftOfPrescience(GenericInteractionCreateEvent event, Game game) {
        String preassignedFactions = game.getStoredValue("Play Naalu PN");
        for (Player player : game.getRealPlayers()) {
            if (preassignedFactions.contains(player.getFaction())
                    && !player.getPromissoryNotesInPlayArea().contains("gift")
                    && player.getPromissoryNotes().containsKey("gift")) {
                PromissoryNoteHelper.resolvePNPlay("gift", player, game, event);
            }
        }
    }
}
