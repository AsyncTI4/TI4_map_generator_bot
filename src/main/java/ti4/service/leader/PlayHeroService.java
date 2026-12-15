package ti4.service.leader;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.contest.replay.service.CombatReplayService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.edict.EdictPhaseHandler;
import ti4.discord.interactions.buttons.handlers.faction.base.arborec.ArborecButtonHandlers;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinHeroHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.brynfolk.BrynfolkLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur.ValdyrjurLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ardentia.ArdentiaLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnLeadershandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kryxos.KryxosLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.morpha.MorphaLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.myrr.MyrrLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous.PonthousLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.vyserix.VyserixLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.xan.XanHeroHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AgendaHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.ButtonHelperRelics;
import ti4.helpers.ButtonHelperTwilightsFallActionCards;
import ti4.helpers.CombatTempModHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.helpers.RelicHelper;
import ti4.helpers.StringHelper;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thundersedge.DSHelperBreakthroughs;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.ActionCardModel;
import ti4.model.AgendaModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.model.TemporaryCombatModifierModel;
import ti4.service.RemoveCommandCounterService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.explore.AddFrontierTokensService;
import ti4.service.franken.FrankenAlternateTextService;
import ti4.service.info.ListTurnOrderService;
import ti4.service.planet.PlanetService;
import ti4.service.strategycard.PlayStrategyCardService;
import ti4.service.tech.ListTechService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.spring.context.SpringContext;
import ti4.spring.service.gameevent.GameEventDraft;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.GameSubEvent;

@UtilityClass
public class PlayHeroService {

    public static boolean removeLeader(Game game, Player player, Leader leader) {
        rememberFrankenFirmamentHero(player, leader);
        LeaderRemovalReason reason = LeaderRemovalReason.fromHeroId(leader.getId());
        boolean removed = player.removeLeader(leader);
        if (removed && reason != LeaderRemovalReason.ATTACHED && player.hasAbility("commanding_presence")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", **Commanding Presence** allows you to gain 1 command token after purging "
                            + Helper.getLeaderFullRepresentation(leader) + ".",
                    ButtonHelper.getGainCCButtons(player));
        }
        if (removed && (reason == LeaderRemovalReason.PURGED || reason == LeaderRemovalReason.STATUS_CLEANUP)) {
            DSHelperBreakthroughs.doLanefirBtCheck(game, player);
            OblivionUnitHandler.doOblivionMechCheck(game, player);
            StonebornLeadersHandler.resolveTempusAfterNonActionCardComponentPurge(game, player);
        }
        if (removed && reason == LeaderRemovalReason.PURGED) {
            RevenantTechHandler.doLazarusPodsLeaderCheck(game, player);
        }
        return removed;
    }

    public static void rememberFrankenFirmamentHero(Player player, Leader leader) {
        if (player == null
                || leader == null
                || player.getGame() == null
                || !player.getGame().isFrankenGame()) {
            return;
        }
        if (!"firmamenthero".equals(leader.getId())) {
            return;
        }
        if (!player.getStoredList("appliedFrankenItems").contains("HERO:firmamenthero")) {
            player.addToStoredList("appliedFrankenItems", "HERO:firmamenthero");
        }
    }

    private static boolean hasNoGheminaHeroTargets(Game game, Player player, Leader playerLeader) {
        return switch (playerLeader.getId()) {
            case "gheminaherolady" ->
                ButtonHelperHeroes.getButtonsForGheminaLadyHero(player, game).isEmpty();
            case "gheminaherolord" ->
                ButtonHelperHeroes.getButtonsForGheminaLordHero(player, game).isEmpty();
            default -> false;
        };
    }

    public static void playHero(GenericInteractionCreateEvent event, Game game, Player player, Leader playerLeader) {
        if ("morphahero".equals(playerLeader.getId())
                && !"resolve".equals(player.getStoredValue("morphaHeroPending"))) {
            MorphaLeadersHandler.startMorphaHero(game, player);
            return;
        }
        if ("oblivionhero".equals(playerLeader.getId()) && !OblivionLeadersHandler.canStartOblivionHero(game, player)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation()
                            + ", Frontiersman Nothi, the Oblivion hero, cannot be played because there are not enough unused red-backed and blue-backed tiles or legal edge positions.");
            return;
        }
        if (("stonebornherodormant".equals(playerLeader.getId())
                        || "stonebornherounleashed".equals(playerLeader.getId()))
                && game.getAllRelics().size() < 3) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing()
                            + " cannot play _"
                            + playerLeader
                                    .getLeaderModel()
                                    .map(LeaderModel::getName)
                                    .orElse("Meteorime")
                            + "_ because fewer than 3 relics remain.");
            return;
        }

        if (hasNoGheminaHeroTargets(game, player, playerLeader)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation()
                            + ", this Ghemina hero cannot be played because there are no valid planets adjacent to your flagship.");
            return;
        }

        LeaderModel leaderModel = playerLeader.getLeaderModel().orElse(null);
        if (!GameEventDraft.stage(
                game, new GameSubEvent.LeaderPlayed(player.getFaction(), "HERO", playerLeader.getId()))) {
            GameEventService.commit(game, GameEventType.CARD_PLAY_HERO, player, Map.of("cardId", playerLeader.getId()));
        }
        boolean showFlavourText = Constants.VERBOSITY_VERBOSE.equals(game.getOutputVerbosity());
        StringBuilder sb = new StringBuilder();
        if (leaderModel != null) {
            SpringContext.getBean(CombatReplayService.class)
                    .mirrorLeaderPlayed(
                            game,
                            player,
                            leaderModel.getAlias(),
                            event.getChannel().getName());
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    build(game, Msg.of("common.playHero.played").with("player", rep(player))));
            player.getCorrectChannel()
                    .sendMessageEmbeds(FrankenAlternateTextService.getLeaderEmbed(
                            game, leaderModel, false, true, false, showFlavourText, game.isTwilightsFallMode()))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    LeaderEmojis.getLeaderEmoji(playerLeader).toString());
            sb.append(build(
                    game,
                    Msg.of("common.heroes.played")
                            .with("player", rep(player))
                            .with("leader", Arg.raw(Helper.getLeaderFullRepresentation(playerLeader)))));
            BotLogger.warning(new LogOrigin(event), "Missing LeaderModel: " + playerLeader.getId());
        }

        LeaderRemovalReason removalReason = LeaderRemovalReason.fromHeroId(playerLeader.getId());
        if (removalReason == LeaderRemovalReason.STATUS_CLEANUP) {
            playerLeader.setLocked(false);
            playerLeader.setActive(true);
            sb.append('\n').append(build(game, Msg.of("common.playHero.purgedAfterStatusCleanup")));
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), sb.toString());
            if ("zealotshero".equals(playerLeader.getId())) {
                MessageHelper.sendMessageToChannelWithButton(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", please choose your first non-faction technology.",
                        Buttons.GET_A_FREE_TECH);
                MessageHelper.sendMessageToChannelWithButton(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", please choose your second non-faction technology.",
                        Buttons.GET_A_FREE_TECH);
                MessageHelper.sendMessageToChannelWithButton(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", please choose your third non-faction technology.",
                        Buttons.GET_A_FREE_TECH);
            }
        } else {
            boolean purged = true;
            LeaderModel playerLeaderModel = playerLeader.getLeaderModel().orElse(null);
            String msg = build(
                    game,
                    heroRemoval(playerLeader, playerLeaderModel, "common.playHero.removed")
                            .with("reason", removalReason == LeaderRemovalReason.ATTACHED ? "attached" : "purged"));
            if (!"mykomentorihero".equals(playerLeader.getId())) {
                purged = removeLeader(game, player, playerLeader);
                ButtonHelperHeroes.checkForMykoHero(game, playerLeader.getId(), player);
            } else {
                msg = "Coprinus Comatus, the Myko-Mentori hero, was used to copy another hero.";
            }

            if (purged) {
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);

            } else {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        build(game, heroRemoval(playerLeader, playerLeaderModel, "common.playHero.notPurged")));
                return;
            }
        }

        switch (playerLeader.getId()) {
            case "valdyrjurhero" -> ValdyrjurLeadersHandler.startHero(event, game, player);
            case "deephero" -> DeepLeadersHandler.resolveHero(event, game, player);
            case "stonebornherodormant" -> StonebornLeadersHandler.drawThreeRelicsAndOfferOne(game, player);
            case "stonebornherounleashed" -> {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " drew the following relics with _Meteorime Unleashed_.");
                RelicHelper.drawRelicAndNotify(player, event, game);
                RelicHelper.drawRelicAndNotify(player, event, game);
                RelicHelper.drawRelicAndNotify(player, event, game);
            }
            case "scrapyardhero" ->
                ScrapyardLeaderHandler.resolveScrapyardHero(
                        event instanceof ButtonInteractionEvent buttonEvent ? buttonEvent : null, game, player);
            case "kollecchero" ->
                RelicHelper.drawWithAdvantage(
                        player, game, game.getRealPlayers().size());
            case "xxchahero-te" -> ButtonHelperHeroes.xxchaHeroTEStart(player);
            case "ralnelhero" -> {
                // You may choose to no longer be passed; if you do, gain 2 command tokens, draw 1 action card, and
                // purge this card
                player.setPassed(false);
                String prefix = player.factionButtonChecker();
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        prefix + "gain_CC", Msg.of("common.playHero.ralnel.gainCc.button"), Lang.of(game)));
                buttons.add(Buttons.green(
                        prefix + "drawActionCards_1",
                        Msg.of("common.playHero.ralnel.drawActionCard.button"),
                        Lang.of(game)));
                buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Texts.getBean().build(Msg.of("common.playHero.useTheseButtonsGain2"), Lang.of(game)),
                        buttons);
            }
            case "obsidianhero" -> {
                player.clearExhaustedPlanets(false);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        build(game, Msg.of("common.playHero.obsidian.readied").with("player", unfogged(player))));
            }
            case "firmamenthero" -> {
                ActionCardHelper.sendPlotCardInfo(game, player);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.firmament.choosePlot").with("player", unfogged(player))));
            }
            case "deepwroughthero" -> {
                List<Button> buttons = new ArrayList<>();
                for (TechnologyType type : TechnologyType.mainFive) {
                    List<TechnologyModel> techs =
                            ListTechService.getAllTechOfAType(game, type.toString(), player, false, false, true);
                    for (TechnologyModel tech : techs) {
                        if (tech.isUnitUpgrade()) {
                            continue;
                        }
                        buttons.add(Buttons.gray(
                                "dwsHeroPurge_" + tech.getAlias(), tech.getName(), tech.getSingleTechEmoji()));
                    }
                }
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.deepwrought.chooseTech").with("player", unfogged(player))),
                        buttons);
            }
            case "titanshero" -> {
                Tile tile = player.getHomeSystemTile();
                if (!game.isTwilightsFallMode() && isElysium(game, tile)) {
                    tile.addToken("attachment_titanshero.png", "elysium");
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Texts.getBean().build(Msg.of("common.playHero.elysiumHasHadUlProgenitor"), Lang.of(game)));
                    PlanetService.refreshPlanet(player, "elysium");
                } else {
                    ButtonHelperRelics.offerTitansHeroButtons(player, game, event);
                }
            }
            case "vyserixhero" -> VyserixLeaderHandler.offerHeroAttachmentButtons(event, game, player);
            case "xinhero" -> XinHeroHandler.startXinHero(game, player);
            case "veylorhero" -> VeylorLeadersHandler.startVeylorHero(game, player);
            case "xyrixhero" -> XyrixLeadersHandler.startHero(game, player);
            case "onyxxahero" -> OnyxxaLeaderHandler.startHero(game, player);
            case "onyxxahero_legacy" -> OnyxxaLeaderHandler.postLegacyHeroMoveShipButtons(game, player);
            case "xanhero" -> XanHeroHandler.postInitialButtons(game, player);
            case "ashenhero" -> AshenLeadersHandler.postHeroButtons(event, game, player);
            case "brynfolkhero" -> BrynfolkLeadersHandler.resolveHero(game, player);
            case "vaettirhero" -> VaettirLeadersHandler.startHero(event, game, player);
            case "crystellumhero" -> CrystellumLeadersHandler.startCrystellumHero(event, game, player);
            case "dreamhero" -> DreamLeadersHandler.postDreamHeroButtons(game, player);
            case "ironhero" -> IronLeadersHandler.startAdmiralThalenHero(game, player);
            case "netrunnershero" -> NetrunnersLeadersHandler.startNetrunnersHero(game, player);
            case "tahero" -> TaLeadersHandler.postHeroButtons(game, player, event);
            case "migohero" -> MigoLeadersHandler.startMigoHero(event, game, player);
            case "bloomhero" -> BloomLeadersHandler.startFungalBloom(event, game, player);
            case "tyrishero" ->
                game.setStoredValue("tyrisHeroRound" + game.getRound() + "_" + player.getFaction(), "true");
            case "mirvedahero" -> {
                List<Button> buttons = Helper.getPlanetPlaceUnitButtons(player, game, "pds", "placeOneNDone_skipbuild");
                String message = "Please choose a planet to place a PDS";
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .build(Msg.of("common.playHero.willUnfortunatelyNeedUseDicecord"), Lang.of(game)));
            }
            case "ardentiahero" -> ArdentiaLeadersHandler.startArdentiaHero(event, game, player);
            case "revenantkairnhero" -> RevenantLeadersHandler.startRevKairnHero(event, game, player);
            case "revenantthurvialihero" -> RevenantLeadersHandler.startRevThurvialiHero(event, game, player);
            case "throneshero" -> ThronesLeadersHandler.getUnplacedThronePlanetButtons(event, game, player);
            case "kairnhero" -> KairnLeadershandler.startKairnHero(event, game, player);
            case "ponthoushero" -> PonthousLeadersHandler.startPonthousHero(event, game, player);
            case "arcanumhero" -> ArcanumLeadersHandler.startArcanumHero(event, game, player);
            case "kryxoshero" -> KryxosLeadersHandler.startKryxosHero(event, game, player);
            case "myrrhero" -> MyrrLeadersHandler.startMyrrHero(event, game, player);
            case "oblivionhero" -> OblivionLeadersHandler.startOblivionHero(event, game, player);
            case "verydithhero" -> VerydithLeadersHandler.startVerydithHero(event, game, player);
            case "vanguardhero" -> VanguardLeadersHandler.startHero(event, game, player);
            case "thurvialihero" -> ThurvialiLeadersHandler.startThurvialiHero(event, game, player);
            case "florzenhero" -> {
                for (Tile tile : game.getTileMap().values()) {
                    for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                        if (player.getPlanetsAllianceMode().contains(uH.getName())
                                && !FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
                            AddUnitService.addUnits(event, tile, game, player.getColor(), "2 ff");
                            break;
                        }
                    }
                }
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentationUnfogged()
                                + " has added 2 fighters to every system with an owned planet and no other players' ships.");
                ButtonHelperHeroes.resolveFlorzenHeroStep1(player, game);
            }
            case "kyrohero" -> {
                int dieResult = player.getLowestSC();
                game.setStoredValue("kyroHeroSC", dieResult + "");
                game.setStoredValue("kyroHeroPlayer", player.getFaction());
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Helper.getSCName(dieResult, game)
                                + " has been blighted with Speygh, the Kyro hero"
                                + (game.isFrankenGame()
                                        ? ", and the faction that played the hero as " + player.getFaction()
                                        : "")
                                + ".");
                ListTurnOrderService.turnOrder(event, game);
            }
            case "ghotihero" ->
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean().build(Msg.of("common.playHero.chooseSystemsWhichWishResolve"), Lang.of(game)),
                        ButtonHelperHeroes.getTilesToGhotiHeroIn(player, game));
            case "gledgehero" -> ButtonHelperHeroes.resolveGledgeHero(player, game);
            case "khraskhero" -> {
                ButtonHelperHeroes.resolveKhraskHero(player, game);
                ButtonHelperHeroes.resolveKhraskHero(player, game);
                ButtonHelperHeroes.resolveKhraskHero(player, game);
                ButtonHelperHeroes.resolveKhraskHero(player, game);
            }
            case "mortheushero" ->
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .build(Msg.of("common.playHero.chooseSystemsWhichWishResolveBayan"), Lang.of(game)),
                        ButtonHelperHeroes.getTilesToGlimmersHeroIn(player, game));
            case "axishero" -> ButtonHelperHeroes.resolveAxisHeroStep1(player);
            case "lanefirhero" -> ButtonHelperHeroes.resolveLanefirHeroStep1(player, game);
            case "cymiaehero" -> {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "cymiaeHeroStep1_" + (game.getRealPlayers().size() + 1), "Resolve Cymiae Hero"));
                buttons.add(Buttons.blue("cymiaeHeroAutonetic", Msg.of("common.game.autonetic.button"), Lang.of(game)));

                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentation() + ", please choose whether to resolve **Autonetic Memory** or not.",
                        buttons);
            }
            case "lizhohero" ->
                MessageHelper.sendMessageToChannelWithButton(
                        event.getMessageChannel(),
                        Texts.getBean().build(Msg.of("common.playHero.mayUseButtonsCardsInfo"), Lang.of(game)),
                        Buttons.green(
                                "lizhoHeroFighterResolution", Msg.of("common.game.distribute.button"), Lang.of(game)));
            case "solhero" -> {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        build(game, Msg.of("common.playHero.sol.tokensReturned").with("player", unfogged(player))));
                for (Tile t : game.getTileMap().values()) {
                    if (CommandCounterHelper.hasCC(event, player.getColor(), t)) {
                        RemoveCommandCounterService.fromTile(player.getColor(), t, game);
                    }
                }
            }
            case "cheiranhero" -> ButtonHelperHeroes.cheiranHeroResolution(player, game, event);
            case "olradinhero" -> {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentationUnfogged() + " added 1 infantry to each planet.");
                ActionCardHelper.doRise(player, event, game);
                ButtonHelperHeroes.offerOlradinHeroFlips(player);
            }
            case "argenthero" -> ButtonHelperHeroes.argentHeroStep1(game, player, event);
            case "l1z1xhero" -> {
                String message =
                        build(game, Msg.of("common.playHero.l1z1x.resolving").with("player", rep(player)));
                List<Button> ringButtons = ButtonHelper.getPossibleRings(player, game);
                game.setL1Hero(true);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, ringButtons);
            }
            case "winnuhero" -> {
                List<Button> buttons = ButtonHelperHeroes.getWinnuHeroSCButtons(game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.winnu.imperialSeal")
                                        .with("player", hero(player, showFlavourText))
                                        .with("seal", RandomHelper.isOneInX(50) ? "yes" : "no")),
                        buttons);
            }
            case "gheminaherolady" -> {
                List<Button> buttons = ButtonHelperHeroes.getButtonsForGheminaLadyHero(player, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentationUnfogged()
                                + ", please choose which planet you wish to resolve The Lady, a Ghemina hero.",
                        buttons);
            }
            case "gheminaherolord" -> {
                List<Button> buttons = ButtonHelperHeroes.getButtonsForGheminaLordHero(player, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentationUnfogged()
                                + ", please choose which planet you wish to resolve The Lord, a Ghemina hero.",
                        buttons);
            }
            case "arborechero" -> {
                List<Button> buttons = ArborecButtonHandlers.getArboHeroButtons(game, player);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.arborec.build").with("player", hero(player, showFlavourText))),
                        buttons);
            }
            case "saarhero" -> {
                List<Button> buttons = ButtonHelperHeroes.getSaarHeroButtons(game, player);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.saar.chooseSystem")
                                        .with("player", hero(player, showFlavourText))),
                        buttons);
            }
            case "edynhero" -> {
                int size = CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Mech)
                        .size();
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getFactionEmoji() + " may resolve " + StringHelper.pluralize(size, "agenda")
                                + " because that's how many Sigils they got."
                                + " After putting the agendas on top in the order you wish (don't bottom any), please press the button to reveal an agenda.");
                AgendaHelper.drawAgenda(size, game, player);
                Button flipAgenda =
                        Buttons.blue("flip_agenda", Msg.of("common.game.revealAgenda.button"), Lang.of(game));
                List<Button> buttons = List.of(flipAgenda);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean().build(Msg.of("common.game.flipAgenda"), Lang.of(game)),
                        buttons);
            }
            case "kjalengardhero" -> {
                int size = ButtonHelperAgents.getGloryTokenTiles(game).size();
                for (Tile tile : ButtonHelperAgents.getGloryTokenTiles(game)) {
                    List<Button> buttons = ButtonHelper.getButtonsToRemoveYourCC(
                            player, game, event, "kjalHero_" + tile.getPosition());
                    if (!buttons.isEmpty()) {
                        MessageHelper.sendMessageToChannelWithButtons(
                                player.getCorrectChannel(),
                                Texts.getBean()
                                        .build(
                                                Msg.of("common.playHero.useButtonsRemoveCommandToken")
                                                        .with(
                                                                "tile",
                                                                String.valueOf(tile.getRepresentationForButtons(
                                                                        game, player))),
                                                Lang.of(game)),
                                buttons);
                    }
                }
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getFactionEmoji() + " may gain " + StringHelper.pluralize(size, "command token") + ".");
                List<Button> buttons = ButtonHelper.getGainCCButtons(player);
                String trueIdentity = player.getRepresentationUnfogged();
                String message2 = trueIdentity + ", your current command tokens are " + player.getCCRepresentation()
                        + ". Use buttons to gain command tokens.";
                MessageHelper.sendMessageToChannelWithButtons((MessageChannel) event.getChannel(), message2, buttons);
                game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
            }
            case "vaylerianhero" -> {
                List<Button> removeCCs = ButtonHelper.getButtonsToRemoveYourCC(player, game, event, "vaylerianhero");
                if (!removeCCs.isEmpty()) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            Texts.getBean().build(Msg.of("common.playHero.useButtonsRemove1Command"), Lang.of(game)),
                            removeCCs);
                }
                game.setStoredValue("vaylerianHeroActive", "true");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(), player.getFactionEmoji() + " may gain 1 command token.");
                List<Button> buttons = ButtonHelper.getGainCCButtons(player);
                String trueIdentity = player.getRepresentationUnfogged();
                String message2 = trueIdentity + "! Your current command tokens are " + player.getCCRepresentation()
                        + ". Use buttons to gain command tokens.";
                MessageHelper.sendMessageToChannelWithButtons((MessageChannel) event.getChannel(), message2, buttons);
                game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
            }
            case "freesystemshero" -> ButtonHelperHeroes.offerFreeSystemsButtons(player, game, event);
            case "vadenhero" -> ButtonHelperHeroes.startVadenHero(game, player);
            case "veldyrhero" -> {
                game.setComponentAction(true);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + ", for each planet with a _Branch Office_, you may copy 1 unit upgrade technology from the player that controls that planet.");
                for (Player p2 : ButtonHelperFactionSpecific.getPlayersWithBranchOffices(game, player)) {
                    if (ButtonHelperFactionSpecific.getNumberOfBranchOffices(game, p2) == 1) {
                        String msg = p2.getFactionEmojiOrColor()
                                + " owns 1 _Branch Office_. You may copy 1 of these unit upgrade technologies.";
                        MessageHelper.sendMessageToChannelWithButtons(
                                player.getCorrectChannel(),
                                msg,
                                ButtonHelperHeroes.getPossibleTechForVeldyrToGainFromPlayer(player, p2));
                    } else {
                        String msg = p2.getFactionEmojiOrColor() + " owns "
                                + ButtonHelperFactionSpecific.getNumberOfBranchOffices(game, p2)
                                + " _Branch Offices_. You may copy "
                                + ButtonHelperFactionSpecific.getNumberOfBranchOffices(game, p2)
                                + " of these unit upgrade technologies.";
                        MessageHelper.sendMessageToChannelWithButtons(
                                player.getCorrectChannel(),
                                msg,
                                ButtonHelperHeroes.getPossibleTechForVeldyrToGainFromPlayer(player, p2));
                        for (int x = 1; x < ButtonHelperFactionSpecific.getNumberOfBranchOffices(game, p2); x++) {
                            if (!ButtonHelperHeroes.getPossibleTechForVeldyrToGainFromPlayer(player, p2)
                                    .isEmpty()) {
                                MessageHelper.sendMessageToChannelWithButtons(
                                        player.getCorrectChannel(),
                                        "",
                                        ButtonHelperHeroes.getPossibleTechForVeldyrToGainFromPlayer(player, p2));
                            }
                        }
                    }
                }
            }
            case "nekrohero" -> {
                List<Button> buttons = ButtonHelperHeroes.getNekroHeroButtons(player, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.nekro.choosePlanet")
                                        .with("player", hero(player, showFlavourText))),
                        buttons);
            }
            case "witchinghero" -> {
                String assignSpeakerMessage = build(
                        game,
                        Msg.of("common.playHero.witching.chooseSpeaker")
                                .with("player", rep(player))
                                .with("speaker", Arg.emoji(MiscEmojis.SpeakerToken)));

                List<Button> assignSpeakerActionRow =
                        PlayStrategyCardService.getPoliticsAssignSpeakerButtons(game, player);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(), assignSpeakerMessage, assignSpeakerActionRow);
            }
            case "lawshero" -> ButtonHelperTwilightsFallActionCards.resolveLawsHero(game, player);
            case "devourhero" -> {
                List<Button> buttons = ButtonHelperHeroes.getNekroHeroButtons(player, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.devour.choosePlanet")
                                        .with("player", hero(player, showFlavourText))),
                        buttons);
            }
            case "sanctionhero" -> {
                boolean singleDock = false;
                Tile tile = player.getHomeSystemTile();
                if (tile == null) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            build(
                                    game,
                                    Msg.of("common.playHero.sanction.noHomeSystem")
                                            .with("player", unfogged(player))));
                    return;
                }
                List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "warfare", "place");
                int productionValue = Helper.getProductionValue(player, game, tile, singleDock);

                boolean cabalCommander =
                        productionValue > 0 && game.playerHasLeaderUnlockedOrAlliance(player, "cabalcommander");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.sanction.produce")
                                        .with("player", rep(player))
                                        .with("production", productionValue)
                                        .with("cabalCommander", cabalCommander ? "yes" : "no")));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Texts.getBean().build(Msg.of("common.game.produce"), Lang.of(game)),
                        buttons);

                if (player.hasUnit("tf-productionbiomes")
                        && ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock)
                                .contains(tile)) {
                    String msg = build(
                            game,
                            Msg.of("common.playHero.sanction.productionBiomes").with("player", rep(player)));
                    List<Button> buttons2 = new ArrayList<>();
                    buttons2.add(Buttons.USE_PRODUCTION_BIOMES);
                    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons2);
                }
            }
            case "voicehero" -> {
                List<String> edicts = EdictPhaseHandler.getEdictDeck(game);
                List<Button> buttons = new ArrayList<>();
                List<MessageEmbed> embeds = new ArrayList<>();
                Player tyrant = player;
                for (int x = 0; x < 3; x++) {
                    AgendaModel edict = Mapper.getAgenda(edicts.get(x));
                    buttons.add(Buttons.green(
                            tyrant.factionButtonChecker() + "resolveEdict_" + edicts.get(x), edict.getName()));
                    embeds.add(edict.getRepresentationEmbed());
                }
                String msg =
                        build(game, Msg.of("common.playHero.voice.chooseEdict").with("player", rep(tyrant)));
                MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                        tyrant.getCorrectChannel(), msg, embeds, buttons);
            }
            case "brilliancehero" -> {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.DRAW_1_ABILITY);
                buttons.add(Buttons.DRAW_1_UNIT_UPGRADE);
                buttons.add(Buttons.green(
                        "drawSingularNewSpliceCard_genome", Msg.of("common.game.genome.button"), Lang.of(game)));
                buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.useButtonsToResolve")
                                        .with("player", hero(player, showFlavourText))),
                        buttons);
            }
            case "poisonhero" -> ButtonHelperTwilightsFallActionCards.resolvePoison(game, player);
            case "eternityhero" -> {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "searchSpliceDeck_ability", Msg.of("common.game.abilitySearch.button"), Lang.of(game)));
                buttons.add(Buttons.green(
                        "searchSpliceDeck_units", Msg.of("common.game.upgradeSearch.button"), Lang.of(game)));
                buttons.add(Buttons.green(
                        "searchSpliceDeck_genome", Msg.of("common.game.genomeSearch.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.useButtonsToResolve")
                                        .with("player", hero(player, showFlavourText))),
                        buttons);
            }
            case "bentorhero" -> {
                ButtonHelperHeroes.resolveBentorHero(game, player);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getFactionEmoji() + " has been offered buttons to explore all their planets.");
            }
            case "kaltrimhero" -> {
                List<Button> buttons = ButtonHelper.getGainCCButtons(player);
                String propMsg = player.getRepresentation() + ", your current command tokens are "
                        + player.getCCRepresentation() + ". Use these buttons to gain command tokens.";
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), propMsg, buttons);
                game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getFactionEmoji()
                                + " has been offered buttons to gain command tokens and look at Shrines.");
                if (game.isFowMode()) {
                    // One prompt, not one per opponent: the fog list is built from what this player knows
                    // rather than from any particular opponent's holdings, so a per-opponent loop would post
                    // identical panels and name who is behind on secret objectives into the bargain.
                    boolean anyBehind = game.getRealPlayersExcludingThis(player).stream()
                            .anyMatch(p2 -> p2.getSoScored() < player.getSoScored());
                    if (anyBehind) {
                        MessageHelper.sendMessageToChannelWithButtons(
                                player.getCorrectChannel(),
                                player.getRepresentationUnfogged()
                                        + ", you have scored more secret objectives than at least one other player,"
                                        + " and so here are buttons to look at a shrine. You can decline to gain 2 CC"
                                        + " instead, using the CC buttons above.",
                                ButtonHelperHeroes.getShrineButtons(null, player, game));
                    }
                } else {
                    for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                        if (p2.getSoScored() < player.getSoScored()) {
                            List<Button> shrineButtons = ButtonHelperHeroes.getShrineButtons(p2, player, game);
                            MessageHelper.sendMessageToChannelWithButtons(
                                    player.getCorrectChannel(),
                                    player.getRepresentationUnfogged() + " you have scored more secret objectives than "
                                            + p2.getRepresentation()
                                            + ", and so here are buttons to look at one of their shrines. You can decline to gain 2 CC instead, using the CC buttons above.",
                                    shrineButtons);
                        }
                    }
                }
            }
            case "toldarhero" -> ButtonHelperHeroes.resolveToldarHero(game, player);
            case "nivynhero" -> {
                ButtonHelperHeroes.resolveNivynHeroSustainEverything(game, player);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getFactionEmoji() + " has sustained each unit on the game board, except their mechs.");
            }
            case "jolnarhero" -> {
                List<Button> buttons = ButtonHelperHeroes.getJolNarHeroSwapOutOptions(player);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                        game,
                                        Msg.of("common.playHero.jolnar.chooseTech")
                                                .with("player", hero(player, showFlavourText)))
                                + "\n"
                                + build(game, Msg.of("common.playHero.jolnar.simultaneousReminder")),
                        buttons);
            }
            case "yinhero" -> {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.blue(
                        player.factionButtonChecker() + "yinHeroStart",
                        Msg.of("common.playHero.yin.invade.button"),
                        Lang.of(game)));
                buttons.add(Buttons.deleteButtons(Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.yin.invasions").with("player", hero(player, showFlavourText))),
                        buttons);
            }
            case "yinhero_br" -> {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.blue(
                        player.factionButtonChecker() + "yinBrHeroStart", "Invade A Planet With Yin Hero"));
                buttons.add(Buttons.DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation(true, showFlavourText)
                                + ", use the button to do individual invasions, then delete the buttons when you have placed 3 total infantry.",
                        buttons);
            }
            case "naazhero" -> {
                RelicHelper.drawRelicAndNotify(player, event, game);
                List<Button> buttons = ButtonHelperHeroes.getNRAHeroButtons(game, player);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                        game,
                                        Msg.of("common.playHero.naaz.twoSecondaries")
                                                .with("player", hero(player, showFlavourText)))
                                + "\n"
                                + build(game, Msg.of("common.playHero.naaz.twoSecondariesNote")),
                        buttons);
            }
            case "forgehero" -> {
                RelicHelper.drawRelicAndNotify(player, event, game);
                List<Button> buttons = ButtonHelper.getGainCCButtons(player);
                String message2 = build(
                        game,
                        Msg.of("common.playHero.forge.gainTokens")
                                .with("player", unfogged(player))
                                .with("tokens", Arg.raw(player.getCCRepresentation())));
                MessageHelper.sendMessageToChannelWithButtons((MessageChannel) event.getChannel(), message2, buttons);
                game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
            }
            case "mahacthero" -> {
                List<Button> buttons = ButtonHelperHeroes.getBenediction1stTileOptions(player, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.mahact.chooseSystem")
                                        .with("player", hero(player, showFlavourText))),
                        buttons);
            }
            case "ghosthero" -> {
                List<Button> buttons = ButtonHelperHeroes.getGhostHeroTilesStep1(game, player);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.creuss.chooseSystem")
                                        .with("player", hero(player, showFlavourText))),
                        buttons);
            }
            case "augershero" -> {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.blue(
                        player.factionButtonChecker() + "augersHeroStart_" + 1, "Resolve Ilyxum Hero on Stage 1 Deck"));
                buttons.add(Buttons.blue(
                        player.factionButtonChecker() + "augersHeroStart_" + 2, "Resolve Ilyxum Hero on Stage 2 Deck"));
                buttons.add(Buttons.DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation(true, showFlavourText)
                                + ", please choose on which objective type you wish to resolve Atropha, the Ilyxum hero.",
                        buttons);
            }
            case "empyreanhero" -> {
                AddFrontierTokensService.addFrontierTokensIncludingFracture(event, game);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean().build(Msg.of("common.game.frontierAdded"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean().build(Msg.of("common.game.exploreSystems"), Lang.of(game)),
                        ButtonHelperHeroes.getEmpyHeroButtons(player, game));
            }
            case "cabalhero" -> {
                List<Button> buttons = ButtonHelperHeroes.getCabalHeroButtons(player, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean().build(Msg.of("common.playHero.useButtonsRollSomeDice"), Lang.of(game)),
                        buttons);
            }
            case "eventhero" -> {
                List<Button> buttons = ButtonHelperHeroes.getCabalHeroButtons(player, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean().build(Msg.of("common.playHero.useButtonsRollSomeDiceAnd"), Lang.of(game)),
                        buttons);
            }
            case "yssarilhero" -> {
                for (Player p2 : game.getRealPlayers()) {
                    if (p2 == player || p2.getAcCount() == 0) {
                        continue;
                    }
                    List<Button> buttons = new ArrayList<>(getYssarilHeroActionCardButtons(player, p2));
                    MessageHelper.sendMessageToChannelWithButtons(
                            p2.getCardsInfoThread(),
                            Texts.getBean()
                                    .build(
                                            Msg.of("common.playHero.yssaril.chooseOffer")
                                                    .with("player", unfogged(p2)),
                                            Lang.of(p2)),
                            buttons);
                }
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        build(
                                game,
                                Msg.of("common.playHero.yssaril.offersRequested")
                                        .with("player", hero(player, showFlavourText))));
            }
            case "keleresheroharka" -> resolveKeleresHeroMentak(game, player, event);
        }
        TemporaryCombatModifierModel posssibleCombatMod = CombatTempModHelper.getPossibleTempModifier(
                Constants.LEADER, playerLeader.getId(), player.getNumberOfTurns());
        if (posssibleCombatMod != null) {
            player.addNewTempCombatMod(posssibleCombatMod);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Texts.getBean().build(Msg.of("common.game.nextRoll"), Lang.of(game)));
        }
    }

    private static boolean isElysium(Game game, Tile tile) {
        Tile elysiumTile = game.getTileFromPlanet("elysium");
        return elysiumTile != null && elysiumTile == tile;
    }

    private static List<Button> getYssarilHeroActionCardButtons(Player yssaril, Player notYssaril) {
        List<Button> acButtons = new ArrayList<>();
        Map<String, Integer> actionCards = notYssaril.getActionCards();
        if (actionCards != null && !actionCards.isEmpty()) {
            for (Map.Entry<String, Integer> ac : actionCards.entrySet()) {
                Integer value = ac.getValue();
                String key = ac.getKey();
                String acName = Mapper.getActionCard(key).getName();
                acButtons.add(Buttons.gray(
                        "yssarilHeroInitialOffering_" + value + "_" + yssaril.getFaction(),
                        acName,
                        CardEmojis.getACEmoji(yssaril)));
            }
        }
        return acButtons;
    }

    private static void resolveKeleresHeroMentak(Game game, Player player, GenericInteractionCreateEvent event) {
        int originalACDeckCount = game.getActionCards().size();
        StringBuilder acRevealMessage =
                new StringBuilder(build(game, Msg.of("common.playHero.keleres.revealedHeader"))).append('\n');
        StringBuilder acDrawMessage =
                new StringBuilder(build(game, Msg.of("common.playHero.keleres.drawnHeader"))).append('\n');
        List<String> cardsToShuffleBackIntoDeck = new ArrayList<>();
        int componentActionACCount = 0;
        int index = 1;
        boolean noMoreComponentActionCards = false;
        while (componentActionACCount < 3) {
            Integer acID = null;
            String acKey = null;
            for (Map.Entry<String, Integer> ac : Helper.getLastEntryInHashMap(game.drawActionCard(player.getUserID()))
                    .entrySet()) {
                acID = ac.getValue();
                acKey = ac.getKey();
            }
            ActionCardModel actionCard = Mapper.getActionCard(acKey);
            String acName = actionCard.getName();
            if (actionCard.isActionWindow()) {
                acDrawMessage
                        .append("> `")
                        .append(String.format("%02d", index))
                        .append(".` ")
                        .append(actionCard.getRepresentation(game));
                componentActionACCount++;
            } else {
                acRevealMessage
                        .append("> `")
                        .append(String.format("%02d", index))
                        .append(".` ")
                        .append(CardEmojis.getACEmoji(game))
                        .append(' ')
                        .append(acName)
                        .append('\n');
                game.discardActionCard(player.getUserID(), acID);
                cardsToShuffleBackIntoDeck.add(acKey);
            }
            index++;
            if (index >= originalACDeckCount) {
                if (index > originalACDeckCount * 2) {
                    noMoreComponentActionCards = true;
                    break;
                }
            }
        }
        if (noMoreComponentActionCards) {
            noMoreComponentActionCards = false;
            originalACDeckCount = game.getActionCards().size();
            while (componentActionACCount < 3) {
                Integer acID = null;
                String acKey = null;
                for (Map.Entry<String, Integer> ac : Helper.getLastEntryInHashMap(
                                game.drawActionCard(player.getUserID()))
                        .entrySet()) {
                    acID = ac.getValue();
                    acKey = ac.getKey();
                }
                ActionCardModel actionCard = Mapper.getActionCard(acKey);
                String acName = actionCard.getName();
                if (actionCard.isActionWindow()) {
                    acDrawMessage
                            .append("> `")
                            .append(String.format("%02d", index))
                            .append(".` ")
                            .append(actionCard.getRepresentation(game));
                    componentActionACCount++;
                } else {
                    acRevealMessage
                            .append("> `")
                            .append(String.format("%02d", index))
                            .append(".` ")
                            .append(CardEmojis.getACEmoji(game))
                            .append(' ')
                            .append(acName)
                            .append('\n');
                    game.discardActionCard(player.getUserID(), acID);
                    cardsToShuffleBackIntoDeck.add(acKey);
                }
                index++;
                if (index >= originalACDeckCount) {
                    if (index > originalACDeckCount * 2) {
                        noMoreComponentActionCards = true;
                        break;
                    }
                }
            }
        }
        for (String card : cardsToShuffleBackIntoDeck) {
            Integer cardID = game.getDiscardActionCards().get(card);
            game.shuffleActionCardBackIntoDeck(cardID);
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), LeaderEmojis.KeleresHeroHarka.toString());
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                build(
                                game,
                                Msg.of("common.playHero.keleres.revealing")
                                        .with("player", rep(player))
                                        .with("actionCard", Arg.emoji(CardEmojis.getACEmoji(game))))
                        + "\n");
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), acRevealMessage.toString());
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), acDrawMessage.toString());
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean().build(Msg.of("common.playHero.allNonComponentActionCards"), Lang.of(game)));
        ActionCardHelper.sendActionCardInfo(game, player);
        ButtonHelper.checkACLimit(game, player);
        if (noMoreComponentActionCards) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), build(game, Msg.of("common.playHero.keleres.noComponentCardsLeft")));
        }
    }

    private static String build(Game game, Msg msg) {
        return Texts.getBean().build(msg, Lang.of(game));
    }

    private static Arg.Value rep(Player player) {
        return Arg.player(player, PlayerForm.REPRESENTATION);
    }

    private static Arg.Value unfogged(Player player) {
        return Arg.player(player, PlayerForm.UNFOGGED);
    }

    private static Arg.Value hero(Player player, boolean showFlavourText) {
        return Arg.raw(player.getRepresentation(true, showFlavourText));
    }

    private static Msg heroRemoval(Leader leader, LeaderModel model, String key) {
        Msg msg = Msg.of(key).with("known", model == null ? "no" : "yes").with("id", Arg.raw(leader.getId()));
        if (model == null) {
            return msg.with("name", Arg.raw("")).with("faction", Arg.raw(""));
        }
        return msg.with("name", Arg.raw(model.getName()))
                .with("faction", Arg.raw(StringUtils.capitalize(model.getFaction())));
    }
}
