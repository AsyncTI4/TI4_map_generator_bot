package ti4.service.planet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.brynfolk.BrynfolkAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.CRadiumAttritionHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.RelayContingenciesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.VanquisherBiocircuitryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.vyserix.VyserixAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.xan.XanLeaderHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperActionCards;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperSCs;
import ti4.helpers.ButtonHelperStats;
import ti4.helpers.Constants;
import ti4.helpers.DiscordantStarsHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thirtyk.ThirtyKActionCardHooks;
import ti4.helpers.thirtyk.ThirtyKSecretHooks;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.image.io.ImageResources;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.PlanetTypeModel.PlanetType;
import ti4.model.PromissoryNoteModel;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.breakthrough.FealtyUplinkService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.UnlockLeaderService;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.leader.agent.modules.homebrew.VaylerianAgent;
import ti4.service.objectives.CustomObjective;
import ti4.service.objectives.fog.FogSecretHooks;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.spring.service.gameevent.GameEventDraft;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;
import ti4.spring.service.gameevent.GameSubEvent;

@UtilityClass
public class AddPlanetService {

    public static void addPlanet(Player player, String planet, Game game) {
        addPlanet(player, planet, game, null, false);
    }

    private static void recordControlEstablished(
            Game game, Player player, String planet, Player previousOwner, boolean setup) {
        String previousFaction = previousOwner == null ? null : previousOwner.getFaction();
        GameSubEvent.ControlEstablished controlEstablished =
                new GameSubEvent.ControlEstablished(planet, player.getFaction(), previousFaction);
        if (GameEventDraft.stage(game, controlEstablished) || setup) {
            return;
        }
        Map<String, Object> payload = new HashMap<>();
        payload.put("planet", planet);
        if (previousFaction != null) {
            payload.put("previousOwner", previousFaction);
        }
        GameEventService.commit(game, GameEventType.CONTROL_ESTABLISHED, player, payload);
    }

    public static void addPlanet(
            Player player, String planet, Game game, GenericInteractionCreateEvent event, boolean setup) {
        boolean setupRequested = setup;
        boolean alreadyControlled = player.getPlanets().contains(planet);
        boolean doubleCheck = Helper.doesAllianceMemberOwnPlanet(game, planet, player);
        boolean fogSecretGain =
                !setup && FogSecretHooks.inPlay(game) && !player.getPlanets().contains(planet);
        player.addPlanet(planet);
        if (fogSecretGain) {
            FogSecretHooks.onPlanetGained(game, player, planet);
        }
        DiscordantStarsHelper.checkBRTaranisCrest(game);
        EronousPlanetService.resolveCantrisPO(game, planet, player);
        IxthLegendaryButtonHandler.onPlanetGained(game, player, planet);
        if (setup && "ponthous".equalsIgnoreCase(planet)) {
            // Setup exhausts Ponthous without opening its optional ready-planet window.
            player.getExhaustedPlanets().add(planet);
        } else {
            player.exhaustPlanet(planet, false);
        }
        if ("mirage".equals(planet)
                || "avernus".equals(planet)
                || "thundersedge".equals(planet)
                || "oceanus".equals(planet)) {
            game.clearPlanetsCache();
        }
        Tile tile = game.getTileFromPlanet(planet);
        Planet unitHolder = game.getPlanetsInfo().get(planet);

        if (!"custodiavigilia".equalsIgnoreCase(planet) && !"ghoti".equalsIgnoreCase(planet)) {
            if (unitHolder == null || tile == null) {
                return;
            }
        }
        if (!game.hasSetupEnded() || (unitHolder != null && unitHolder.isSpaceStation(game))) {
            setup = true;
        }
        if ("avernus".equalsIgnoreCase(planet)) {
            setup = false;
        }
        if (unitHolder == null) {
            BotLogger.error(
                    event != null ? new LogOrigin(event) : null,
                    "Unitholder found null in addPlanet for planet " + planet);
            unitHolder = game.getUnitHolderFromPlanet(planet);
        }
        if (player.isRealPlayer() && unitHolder.getTokenList().contains("token_freepeople.png")) {
            unitHolder.removeToken("token_freepeople.png");
        }
        if (unitHolder.getTokenList().contains("token_tomb.png") && player.hasAbility("ancient_empire")) {
            unitHolder.removeToken("token_tomb.png");
            AddUnitService.addUnits(event, player.getNomboxTile(), game, player.getColor(), "2 inf");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", you captured 2 infantry from a Tomb token.");
        }
        if (player.ownsUnit("kairn_flagship") && ButtonHelper.doesPlayerHaveFSHere("kairn_flagship", player, tile)) {
            player.gainCommodities(1);
            ButtonHelperStats.afterGainCommsChecks(game, player, 1);
        }
        if (!setup && tile != null && tile.isFracture()) {
            CommanderUnlockCheckService.checkPlayer(player, "natau");
        }
        int shrineCount = 0;
        shrineCount += (unitHolder.getTokenList().contains("token_kaltrimshrine1.png") ? 1 : 0);
        shrineCount += (unitHolder.getTokenList().contains("token_kaltrimshrine2.png") ? 1 : 0);
        shrineCount += (unitHolder.getTokenList().contains("token_kaltrimshrine3.png") ? 1 : 0);
        shrineCount += (unitHolder.getTokenList().contains("token_kaltrimshrine4.png") ? 1 : 0);
        if ((shrineCount >= 1) && player.hasAbility("questing_prince")) {
            unitHolder.removeToken("token_kaltrimshrine1.png");
            unitHolder.removeToken("token_kaltrimshrine2.png");
            unitHolder.removeToken("token_kaltrimshrine3.png");
            unitHolder.removeToken("token_kaltrimshrine4.png");
            if (game.getStoredValue("kaltrimcrownplanet").equalsIgnoreCase(planet)) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("planet.addPlanet.youReclaimedYourCrownShrineFrom")
                                .withPlayer(player)
                                .with("planet", Helper.getPlanetRepresentation(planet, game))
                                .build(game));
                String kalt = "Kaltrim Crown Token";
                Integer id = game.addCustomPO(kalt, 1);
                game.scorePublicObjective(player.getUserID(), id);
                String message2 = "Custom public objective \"_" + kalt + "_\" has been added.\n"
                        + player.getRepresentation() + " scored \"_" + kalt + "_\".";
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message2);
                CommanderUnlockCheckService.checkPlayer(player, "kaltrim");
                if (game.isMonumentsMode()) {
                    MonumentsBRButtonHandler.offerKaltrimMonumentDeploy(game, player);
                }
            } else {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("planet.addPlanet.youReclaimedFromWithYourThe")
                                .withPlayer(player)
                                .with("detail", Msg.of("planet.shrine.count").with("count", shrineCount))
                                .with("planet", Helper.getPlanetRepresentation(planet, game))
                                .build(game));
            }
        }

        if (game.mecatols().contains(planet) && player.hasIIHQ()) {
            PlanetModel custodiaVigilia = Mapper.getPlanet("custodiavigilia");
            unitHolder.setSpaceCannonDieCount(custodiaVigilia.getSpaceCannonDieCount());
            unitHolder.setSpaceCannonHitsOn(custodiaVigilia.getSpaceCannonHitsOn());
        }
        String color = player.getColor();
        if (color != null && !"null".equals(color)) {
            String ccID = Mapper.getControlID(color);
            String ccPath = ImageResources.commandToken(ccID);
            if (ccPath != null) {
                unitHolder.addControl(ccID);
            }
            if (unitHolder.getTokenList().contains(Constants.CUSTODIAN_TOKEN_PNG) && !player.isDummy()) {
                unitHolder.removeToken(Constants.CUSTODIAN_TOKEN_PNG);
                game.scorePublicObjective(player.getUserID(), 0);
                GameEventService.commit(game, GameEventType.OBJECTIVE_SCORED, player, Map.of("category", "CUSTODIAN"));
                MessageChannel channel = game.getMainGameChannel();
                if (game.isFowMode()) {
                    channel = player.getPrivateChannel();
                }
                MessageHelper.sendMessageToChannel(
                        channel,
                        Msg.of("planet.addPlanet.custodians.scored")
                                .withPlayer(player)
                                .build(game));
                String message2 = Msg.of("planet.addPlanet.custodians.spend")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("influence", MiscEmojis.Influence_6)
                        .build(game);
                List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
                Button doneExhausting = Buttons.doneExhaustingPlanets(Lang.of(game));
                buttons.add(doneExhausting);
                if (!player.hasAbility("blood_ties")) {
                    MessageHelper.sendMessageToChannelWithButtons(channel, message2, buttons);
                }
                if (game.isMuaatManiaMode()) {
                    ButtonHelper.offerMMBoon(player, game);
                }
            }
        }
        boolean alreadyOwned = false;
        Player previousOwner = null;
        for (Player player_ : game.getPlayers().values()) {
            if (player_ != player) {
                List<String> planets = player_.getPlanets();
                if (planets.contains(planet)) {
                    if (player_.getExhaustedPlanetsAbilities().contains(planet)) {
                        player.exhaustPlanetAbility(planet);
                    }
                    if (player_.isRealPlayer()) {
                        alreadyOwned = true;
                        previousOwner = player_;
                    }
                    if ("garbozia".equalsIgnoreCase(planet)
                            && !ActionCardHelper.getGarboziaActionCards(game).isEmpty()) {
                        ActionCardHelper.clearActionCardPresets(
                                game,
                                ActionCardHelper.getGarboziaActionCards(game).keySet());
                    }
                    if (player_.hasAbility("planetary_reconfiguration")) {
                        TaAbilityHandler.returnPlanetaryReconfigurationDesigns(player_, game, unitHolder);
                    }
                    if (player_.hasTech("pa")
                            && !player_.getExhaustedPlanets().contains(planet)
                            && "action".equalsIgnoreCase(game.getPhaseOfGame())
                            && ButtonHelper.checkForTechSkips(game, planet)
                            && !ButtonHelperAbilities.canBePillaged(player_, game, player_.getTg() + 1)) {
                        player_.exhaustPlanet(planet);
                        MessageHelper.sendMessageToChannel(
                                player_.getCorrectChannel(),
                                Msg.of("planet.addPlanet.psychoarchaeology")
                                        .withPlayer(player_)
                                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                                        .build(game));
                        player_.gainTG(1, true);
                        ButtonHelperAgents.resolveArtunoCheck(player_, 1);
                    }
                    player_.removePlanet(planet);
                    MigoAbilityHandler.reconcileHarvestCards(game, player_);
                    ThirtyKSecretHooks.onPlanetLost(game, player_, unitHolder);
                    CommanderUnlockCheckService.checkPlayer(player_, "uydai");
                    List<String> relics = new ArrayList<>(player_.getRelics());
                    if ("mr".equalsIgnoreCase(planet)) {
                        if (game.isRevealed(CustomObjective.IXTHIAN_REX_POINT)) {
                            int shardID = game.revealedIndex(CustomObjective.IXTHIAN_REX_POINT);
                            game.unscorePublicObjective(player_.getUserID(), shardID);
                            game.scorePublicObjective(player.getUserID(), shardID);
                            String msg2 = Msg.of("planet.addPlanet.mecatol.transferred")
                                    .with("loser", Arg.player(player_, PlayerForm.REPRESENTATION))
                                    .with("gainer", Arg.player(player, PlayerForm.REPRESENTATION))
                                    .build(game);
                            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg2);
                            Helper.checkEndGame(game, player);
                        }
                    }
                    for (String relic : relics) {
                        if (relic.contains("shard")
                                && player.isRealPlayer()
                                && ButtonHelper.isPlanetLegendaryOrHome(planet, game, true, player_)
                                && !doubleCheck) {
                            String msg2 = Msg.of("planet.addPlanet.shard.transferred")
                                    .with("loser", Arg.player(player_, PlayerForm.REPRESENTATION))
                                    .with("gainer", Arg.player(player, PlayerForm.REPRESENTATION))
                                    .build(game);
                            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg2);
                            player_.removeRelic(relic);
                            player.addRelic(relic);
                            Integer shardID = game.revealedIndex(CustomObjective.SHARD_OF_THE_THRONE);
                            if (relic.contains("absol_")) {
                                int absolShardNum = Integer.parseInt(StringUtils.right(relic, 1));
                                shardID = game.revealedIndex(CustomObjective.SHARD_OF_THE_THRONE, absolShardNum);
                            }
                            game.unscorePublicObjective(player_.getUserID(), shardID);
                            game.scorePublicObjective(player.getUserID(), shardID);
                            Helper.checkEndGame(game, player);
                        }
                    }
                    List<String> currentPns = new ArrayList<>(player_.getPromissoryNotesInPlayArea());
                    for (String pn : currentPns) {
                        PromissoryNoteModel pnModel = Mapper.getPromissoryNote(pn);
                        if (pnModel.getAttachment().isPresent()
                                && unitHolder.getTokenList().stream()
                                        .anyMatch(s -> s.contains(
                                                pnModel.getAttachment().get()))) {
                            player_.removePromissoryNote(pn);
                            player.setPromissoryNote(pn);
                            player.addPromissoryNoteToPlayArea(pn);
                        }
                    }
                    Set<String> tokens = new HashSet<>(unitHolder.getTokenList());
                    for (String token : tokens) {
                        if (token.contains("facility") || token.contains("superweapon")) {
                            unitHolder.removeToken(token);
                            if (token.contains("embassy")) {
                                ButtonHelperSCs.updateEmbassies(game, player_, tile);
                            }
                            if (token.contains("superweapon")) {
                                player_.removeRelic(token.replace(".png", "")
                                        .replace("attachment", "")
                                        .replace("_", ""));
                            }
                        }
                    }
                    if (player.hasRelic("taraniscrest")) {
                        List<Button> buttons = new ArrayList<>();
                        buttons.add(Buttons.green(
                                player_.dummyPlayerSpoof() + "exchangeProgramPart3_" + planet,
                                "Place Enemy into Coexistence"));
                        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                Msg.of("planet.taranis.coexist")
                                        .with(
                                                "player",
                                                game.isFowMode()
                                                        ? player.getRepresentationUnfogged()
                                                        : player.getRepresentation())
                                        .with("owner", Arg.player(player_, PlayerForm.FACTION_EMOJI))
                                        .with("planet", Mapper.getPlanet(planet).localizedName(Lang.of(game)))
                                        .build(game),
                                buttons);
                    }
                    if (Mapper.getPlanet(planet) != null) {
                        String msg = Msg.of("planet.addPlanet.lostControl")
                                .withPlayer(player_)
                                .with("planet", Mapper.getPlanet(planet).localizedName(Lang.of(game)))
                                .with("neutral", Arg.yesNo(player_.isNeutral()))
                                .build(game);
                        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                        if (game.isFowMode() && player_.isRealPlayer()) {
                            MessageHelper.sendMessageToChannel(
                                    player_.getPrivateChannel(),
                                    Msg.of("planet.addPlanet.lostControlYou")
                                            .withPlayer(player_, PlayerForm.UNFOGGED)
                                            .with(
                                                    "planet",
                                                    Mapper.getPlanet(planet).localizedName(Lang.of(game)))
                                            .build(game));
                        }
                        if (player_.isRealPlayer()
                                && player_.getNumberOfRealPlanetsAllianceMode() == 0
                                && CheckUnitContainmentService.getTilesContainingPlayersUnits(
                                                game, player_, UnitType.Infantry, UnitType.Mech, UnitType.Spacedock)
                                        .isEmpty()) {
                            List<Button> buttons = new ArrayList<>();
                            buttons.add(Buttons.red(
                                    "eliminatePlayer_" + player_.getFaction(),
                                    Msg.of("planet.addPlanet.eliminate.button")
                                            .with("player", player_.getFlexibleDisplayName()),
                                    Lang.of(game)));
                            msg = Msg.of("planet.addPlanet.eliminate.prompt")
                                    .withPlayer(player_)
                                    .build(game);
                            MessageHelper.sendMessageToChannel(player_.getCorrectChannel(), msg, buttons);
                        }
                    }
                }
            }
        }
        ThirtyKActionCardHooks.onPlanetControlChanged(game, player, previousOwner, planet);
        if (!alreadyControlled && previousOwner != null && !setupRequested && !setup) {
            VanquisherBiocircuitryHandler.offer(game, player, planet);
            CRadiumAttritionHandler.offer(game, player, previousOwner, planet);
        }
        if (alreadyOwned && !doubleCheck && !setup) {
            BrynfolkAbilityHandler.offerWarSpoils(player, previousOwner, unitHolder, game);
        }
        if (!doubleCheck && !setup) {
            MigoAbilityHandler.onPlanetGained(player, planet);
            MigoUnitHandler.syncNevermen(game);
            MigoAbilityHandler.reconcileHarvestCards(game, player);
            MigoAbilityHandler.offerMechHarvestChoices(game, player);
        }
        if ((!alreadyOwned && player.hasAbility("contagion_blex") || player.hasAbility("plague_reservoir"))
                && player.hasTech("dxa")
                && !doubleCheck
                && !setup
                && !unitHolder.isSpaceStation(game)) {
            String msg10 = Msg.of("common.opportunityDacxiveAnimatorsClickConfirmCombat")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .with("planet", Helper.getPlanetRepresentation(planet, game))
                    .build(game);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(), msg10, ButtonHelper.getDacxiveButtons(planet, player));
        }

        if ((alreadyOwned || player.hasAbility("contagion_blex") || player.hasAbility("plague_reservoir"))
                && player.hasTech("dsvaylr")
                && !doubleCheck) {
            String msg10 = Msg.of("planet.addPlanet.youMayHaveAnOpportunityTo")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .with("planet", Helper.getPlanetRepresentation(planet, game))
                    .build(game);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(), msg10, ButtonHelper.getScavengerExosButtons(player));
        }
        if (!alreadyOwned
                && game.isMinorFactionsMode()
                && player.isRealPlayer()
                && tile != null
                && !tile.isHomeSystem(game)
                && (unitHolder.getPlanetModel().getPlanetTypes().contains(PlanetType.FACTION))) {
            PlanetModel p = Mapper.getPlanet(unitHolder.getName());
            if (!p.getFactionHomeworld().equalsIgnoreCase(player.getFaction())) {
                unitHolder.addToken("attachment_threetraits.png");
            }
        }
        if (!setup
                && !alreadyControlled
                && tile != null
                && tile.getPosition().equals(game.getCurrentActiveSystem())
                && "action".equalsIgnoreCase(game.getPhaseOfGame())
                && game.getActivePlayer() == player
                && player.hasPlayablePromissoryInHand("dspnfree")
                && game.getRealPlayersNDummies().stream()
                        .noneMatch(other -> other != player && FoWHelper.playerHasActualShipsInSystem(other, tile))) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(
                    Buttons.green(player.factionButtonChecker() + "resolvePNPlay_dspnfree", "Play Broadcast Teams"));
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);

            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    player.getRepresentation()
                            + ", a reminder that you have _Broadcast Teams_ and now would be the time to play it after gaining "
                            + Helper.getPlanetRepresentation(unitHolder.getName(), game) + ".",
                    buttons);
        }
        if (!alreadyOwned
                && game.isDangerousWildsMode()
                && player.isRealPlayer()
                && tile != null
                && ButtonHelper.getTypeOfPlanet(game, unitHolder.getName()).contains("hazardous")) {
            if (!player.hasAbility("propagation")) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Msg.of("explore.wilds.research")
                                .withPlayer(player, PlayerForm.UNFOGGED)
                                .with("count", unitHolder.getResources())
                                .build(game),
                        List.of(Buttons.getATech(Lang.of(game))));
            } else {
                List<Button> buttons = ButtonHelper.getGainCCButtons(player);
                String message2 = Msg.of("common.wouldResearchTechnologyButPropagationInstead")
                        .withPlayer(player)
                        .with("tokens", player.getCCRepresentation())
                        .build(game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
                game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
            }
        }
        if (!alreadyOwned && player.hasLeader("tacommander")) {
            CommanderUnlockCheckService.checkPlayer(player, "ta");
        }
        if (!alreadyOwned
                && !setup
                && !"setup".equalsIgnoreCase(game.getPhaseOfGame())
                && player.hasAbility("hydrospheric_extraction")
                && !"used".equals(game.getStoredValue("hydroExtractUsed_" + player.getFaction()))) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "useHydroExtract_" + planet,
                    "Use Hydrospheric Extraction",
                    FactionEmojis.morpha));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", you may use _Hydrospheric Extraction_ and destroy 1 unit on this planet to draw 1 Action Card.",
                    buttons);
        }
        if (game.isMinorFactionsMode()
                && tile != null
                && unitHolder.getTokenList().contains("attachment_threetraits.png")
                && player.isRealPlayer()) {
            boolean ownsThemAll = true;
            for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                if (!player.getPlanets().contains(uH.getName())) {
                    ownsThemAll = false;
                    break;
                }
            }
            if (ownsThemAll) {
                PlanetModel p = Mapper.getPlanet(unitHolder.getName());
                if (p != null
                        && p.getFactionHomeworld() != null
                        && !player.hasLeader(p.getFactionHomeworld() + "commander")) {
                    String leaderID = p.getFactionHomeworld() + "commander";
                    if (leaderID.toLowerCase().contains("keleres")) {
                        leaderID = "kelerescommander";
                    }
                    player.addLeader(leaderID);
                    game.addFakeCommander(leaderID);
                    UnlockLeaderService.unlockLeader(leaderID, game, player);
                    for (Player p2 : game.getRealPlayers()) {
                        if (p2 == player) {
                            continue;
                        }
                        if (p2.hasLeader(leaderID)) {
                            p2.removeLeader(leaderID);
                        }
                    }
                }
            }
        }

        if (!game.getStoredValue("CommsOnPlanet" + planet).isEmpty() && game.isTotalWarMode()) {
            int comms = Integer.parseInt(game.getStoredValue("CommsOnPlanet" + planet));
            String planet2 = ButtonHelperActionCards.getBestResPlanetInHomeSystem(player, game);
            game.changeCommsOnPlanet(-comms, planet);
            game.changeCommsOnPlanet(comms, planet2);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("planet.addPlanet.moveCommodities")
                            .with("comms", comms)
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .with("planet2", Helper.getPlanetRepresentation(planet2, game))
                            .build(game));
        }

        Tile tileFrac = game.getTileFromPlanet(unitHolder.getName());
        if ((unitHolder.getTokenList().contains("token_relictoken.png")
                        || (!alreadyOwned
                                && tileFrac != null
                                && tileFrac.isFracture()
                                && !"mirage".equalsIgnoreCase(unitHolder.getName())))
                && player.isRealPlayer()) {
            unitHolder.removeToken("token_relictoken.png");
            if (!alreadyOwned) {
                Button draw = Buttons.green(
                        player.factionButtonChecker() + "drawRelic", Msg.of("common.drawARelic.button"), Lang.of(game));
                String message = Msg.of("planet.addPlanet.relic.gained")
                        .withPlayer(player)
                        .build(game);
                MessageHelper.sendMessageToChannelWithButton(player.getCorrectChannel(), message, draw);
            }
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "verydithcommander")) {
            VerydithLeadersHandler.checkVerydithCommander(game);
        }

        if (game.playerHasLeaderUnlockedOrAlliance(player, OnyxxaLeaderHandler.KREEL_LEGACY)
                && alreadyOwned
                && !setup
                && tile != null
                && tile.isFracture()) {
            OnyxxaLeaderHandler.onGainFracturePlanet(event, player, game, previousOwner);
        }
        if (!setup) {
            OnyxxaBreakthroughHandler.recordFracturePlanetTaken(game, player, previousOwner, tile, planet);
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "naazcommander") && !setup) {
            if (alreadyOwned && "mirage".equalsIgnoreCase(planet)) {
                List<Button> buttons = ButtonHelper.getPlanetExplorationButtons(game, unitHolder, player);
                if (buttons != null && !buttons.isEmpty()) {
                    String message = Msg.of("planet.addPlanet.explore.prompt")
                            .withFaction(player)
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game);
                    MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                }
            }
            alreadyOwned = false;
        }
        if (!game.getPhaseOfGame().contains("agenda")) {
            game.setStoredValue("planetsTakenThisRound", game.getStoredValue("planetsTakenThisRound") + "_" + planet);
        }

        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                Msg.of("planet.addPlanet.establishedControlOf")
                        .with("faction", game.getStoredValue("currentActionSummary" + player.getFaction()))
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game));
        recordControlEstablished(game, player, planet, previousOwner, setupRequested);
        if ((game.getPhaseOfGame().contains("agenda")
                        || (game.getActivePlayerID() != null && !("".equalsIgnoreCase(game.getActivePlayerID()))))
                && player.hasAbility("scavenge")
                && !doubleCheck
                && !setup) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("planet.addPlanet.scavenge")
                            .withFaction(player)
                            .with("before", player.getTg())
                            .with("after", player.getTg() + 1)
                            .build(game));
            player.setTg(player.getTg() + 1);
            ButtonHelperAbilities.pillageCheck(player, game);
            ButtonHelperAgents.resolveArtunoCheck(player, 1);
        }

        if ((game.getPhaseOfGame().contains("agenda")
                        || game.getActivePlayerID() != null && !"".equalsIgnoreCase(game.getActivePlayerID()))
                && player.hasUnlockedBreakthrough("zealotsbt")
                && tile != null
                && (tile.isFracture() || unitHolder.isLegendary())
                && !doubleCheck
                && !setup) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green("removeCCFromBoard_zealotsbt_" + tile.getPosition(), "Remove Command Token"));
            buttons.add(Buttons.researchATechnology(Lang.of(game)));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));

            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " is resolving _Rhodun's Reliquary_ to either research a technology or remove the command token from the system.");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", please choose whether you want to __research__ a technology or remove the command token from the system (or neither).",
                    buttons);
        }

        if ((game.getPhaseOfGame().contains("agenda")
                        || (game.getActivePlayerID() != null && !("".equalsIgnoreCase(game.getActivePlayerID()))))
                && player.hasAbility("veiled_ember_forge")
                && !doubleCheck
                && !setup
                && !unitHolder.getTechSpecialities().isEmpty()) {
            VyserixAbilityHandler.onGainPlanetWithTechSpec(player, game, event, tile, unitHolder);
        }
        if ((game.getPhaseOfGame().contains("agenda")
                        || (game.getActivePlayerID() != null && !("".equalsIgnoreCase(game.getActivePlayerID()))))
                && player.hasTech("absol_dxa")
                && !doubleCheck
                && !setup) {
            String message;
            if (tile != null && planet != null) {
                Set<String> tokenList =
                        ButtonHelper.getUnitHolderFromPlanetName(planet, game).getTokenList();
                boolean containsDMZ = tokenList.stream().anyMatch(token -> token.contains(Constants.DMZ_LARGE));
                if (!containsDMZ) {
                    AddUnitService.addUnits(event, tile, game, player.getColor(), "inf " + planet);
                    message = Msg.of("planet.absol.daxcive")
                            .withPlayer(player, PlayerForm.FACTION_EMOJI)
                            .with("color", player.getColorEmojiWithName())
                            .with("infantry", UnitEmojis.infantry)
                            .with("planet", Helper.getPlanetRepresentationPlusEmoji(planet, Lang.of(game)))
                            .build(game);
                } else {
                    message = Msg.of("explore.mercenaryOutfit.dmz").build(game);
                }
            } else {
                message = Msg.of("explore.mercenaryOutfit.noTile").build(game);
            }
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        }

        if (player.hasAbility("liberate") && tile != null && !setup) {
            // When you gain control of a planet
            // (MUST) ready that planet if it contains a number of your infantry equal to or greater than that planet's
            // resource value;
            // otherwise, place 1 infantry on that planet.
            List<Button> liberateButtons = new ArrayList<>();
            String planetStr = unitHolder.getName();
            String planetName = Mapper.getPlanet(planetStr).localizedName(Lang.of(game));
            liberateButtons.add(Buttons.green(
                    player.factionButtonChecker() + "liberate_" + planetStr,
                    Msg.of("planet.addPlanet.liberate.button")
                            .with("planetName", planetName)
                            .build(game),
                    FactionEmojis.Bastion));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("planet.addPlanet.resolveLiberateBeforeOrAfter")
                            .with("planetName", String.valueOf(planetName))
                            .build(game),
                    liberateButtons);
        }

        if (game.getActivePlayerID() != null
                && !("".equalsIgnoreCase(game.getActivePlayerID()))
                && player.hasUnexhaustedLeader("vaylerianagent")
                && !setup) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(VaylerianAgent.button(player));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            String msg2 = Msg.of("planet.addPlanet.vaylerianAgent.prompt")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .with("agent", AgentLifecycle.agentNameForHolder(game, player, "vaylerianagent"))
                    .build(game);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg2, buttons);
        }
        if (game.getActivePlayerID() != null
                && !("".equalsIgnoreCase(game.getActivePlayerID()))
                && player.hasAbility("scour")
                && !setup) {
            List<Button> buttons = new ArrayList<>();
            Arg.Value scour = Arg.model(ModelType.ABILITY, "scour");
            buttons.add(Buttons.green(
                    "scourPlanet_" + planet,
                    Msg.of("common.useAbility.button").with("ability", scour).build(game),
                    FactionEmojis.vaylerian));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            String msg2 = Msg.of("planet.addPlanet.ifYouHaveNotAlreadyUsed")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .with("ability", scour)
                    .with("planet", Helper.getPlanetRepresentation(planet, game))
                    .build(game);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg2, buttons);
        }

        if (tile != null
                && game.getActivePlayer() == player
                && !setup
                && game.playerHasLeaderUnlockedOrAlliance(player, "freesystemscommander")
                && !tile.isHomeSystem(game)
                && FoWHelper.playerHasShipsInSystem(player, tile)) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    "produceOneUnitInTile_" + tile.getPosition() + "_sling",
                    "Produce 1 Ship",
                    FactionEmojis.freesystems));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            String msg2 = player.getRepresentationUnfogged()
                    + ", you may produce 1 ship in the system due to President Cyhn, the Free Systems Commander.";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg2, buttons);
        }

        if (game.getActivePlayer() == player && game.playerHasLeaderUnlockedOrAlliance(player, "cymiaecommander")) {
            List<Button> saarButton = new ArrayList<>();
            saarButton.add(Buttons.green(
                    "cymiaeCommanderRes_" + planet,
                    Msg.of("planet.addPlanet.discardActionCardForMechOn.button")
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game)));
            saarButton.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("planet.addPlanet.dueToKorylFeraxTheCymiae")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game),
                    saarButton);
        }

        if (game.getActivePlayer() == player && game.playerHasLeaderUnlockedOrAlliance(player, "xancommander")) {
            XanLeaderHandler.offerStructureMoveButton(game, player);
        }

        if (game.getActivePlayerID() != null
                && !("".equalsIgnoreCase(game.getActivePlayerID()))
                && !setup
                && (player.hasUnit("mykomentori_spacedock") || player.hasUnit("mykomentori_spacedock2"))
                && !doubleCheck) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green("deployMykoSD_" + planet, "Deploy Space Dock " + planet));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            if (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "sd")
                            + RelayContingenciesHandler.storedDocks(game, player)
                    < 3) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + ", if you have the correct amount of infantry (3 or 4), you may remove them and DEPLOY 1 space dock on "
                                + planet
                                + " using the buttons. Note that you will be able to build out of this space dock this action.",
                        buttons);
            }
        }
        if (!unitHolder.isSpaceStation(game)
                && IsPlayerElectedService.isPlayerElected(game, player, "minister_exploration")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("planet.addPlanet.ministerExploration")
                            .withFaction(player)
                            .with("before", player.getTg())
                            .with("after", player.getTg() + 1)
                            .build(game));
            player.setTg(player.getTg() + 1);
            ButtonHelperAbilities.pillageCheck(player, game);
            ButtonHelperAgents.resolveArtunoCheck(player, 1);
        }

        if (!alreadyOwned
                && !doubleCheck
                && (!"mirage".equals(planet))
                && !game.isBaseGameMode()
                && !setup
                && player.isRealPlayer()) {
            List<Button> buttons = ButtonHelper.getPlanetExplorationButtons(game, unitHolder, player);
            if (buttons != null && !buttons.isEmpty()) {
                String message = Msg.of("planet.addPlanet.explore.prompt")
                        .withFaction(player)
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
            }
        }
        UnitHolder uH = ButtonHelper.getUnitHolderFromPlanetName(planet, game);

        if (!setup && tile != null && FealtyUplinkService.canUseFealty(game, player, tile) && uH != null) {
            Set<String> tokenList = uH.getTokenList();
            boolean containsDMZ = tokenList.stream().anyMatch(token -> token.contains(Constants.DMZ_LARGE));
            Planet p = tile.getUnitHolderFromPlanet(planet);
            if (p != null && !alreadyOwned && !containsDMZ) {
                FealtyUplinkService.postInitialButtons(game, player, planet);
            } else {
                FealtyUplinkService.resolveAddInf(player, p);
            }
        }

        if (((game.getActivePlayerID() != null && !("".equalsIgnoreCase(game.getActivePlayerID())))
                        || game.getPhaseOfGame().contains("agenda"))
                && player.hasUnit("saar_mech")
                && !setup
                && game.getTileFromPlanet(planet) != null
                && (!game.getTileFromPlanet(planet).isScar(game)
                        || player.hasTech("resjolr")
                        || NatauAbilityHandler.commanderIgnoresAnomaly(
                                game, player, game.getTileFromPlanet(planet), "scar"))
                && (!ButtonHelper.isLawInPlay(game, "articles_war") || player.hasTech("resjolr"))
                && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech") < 4) {
            List<Button> saarButton = new ArrayList<>();
            saarButton.add(Buttons.green(
                    "saarMechRes_" + planet,
                    Msg.of("planet.addPlanet.saarMech.button")
                            .with("planet", Helper.getPlanetRepresentation(planet, game)),
                    Lang.of(game)));
            saarButton.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("planet.addPlanet.saarMech.prompt")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game),
                    saarButton);
        }
        if (player.hasTech("ie") && unitHolder.getResources() > 0 && !setup) {
            String message = Msg.of("planet.addPlanet.integratedEconomy.prompt")
                    .withPlayer(player)
                    .with("planet", Helper.getPlanetRepresentation(planet, game))
                    .build(game);
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.blue(
                    "integratedBuild_" + planet,
                    Msg.of("planet.addPlanet.integratedEconomy.button")
                            .with("planet", Helper.getPlanetRepresentation(planet, game)),
                    Lang.of(game)));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        }
        CommanderUnlockCheckService.checkPlayer(
                player,
                "sol",
                "vaylerian",
                "olradin",
                "xxcha",
                "sardakk",
                "revenantoblivion",
                "kairn",
                "migo",
                "vaettir");
        MigoLeadersHandler.syncMigoCommanderBonus(game);
        CommanderUnlockCheckService.checkAllPlayersInGame(game, "freesystems");
        if (game.mecatols().contains(planet) && player.controlsMecatol(true)) {
            CommanderUnlockCheckService.checkPlayer(player, "winnu");
        }
        if (player.isRealPlayer() && "styx".equalsIgnoreCase(planet) && !game.isMuaatManiaMode()) {
            String marrow = "A Song Like Marrow";
            Integer id = game.getRevealedPublicObjectives().getOrDefault(marrow, null);
            if (id == null) id = game.getRevealedPublicObjectives().getOrDefault("styx", null);
            if (id == null) id = game.getRevealedPublicObjectives().getOrDefault("Styx", null);

            String message;
            if (id != null) {
                game.scorePublicObjective(player.getUserID(), id);
                message = Msg.of("planet.addPlanet.objective.scored")
                        .withPlayer(player)
                        .with("objective", marrow)
                        .build(game);
            } else {
                id = game.addCustomPO(marrow, 1);
                game.scorePublicObjective(player.getUserID(), id);
                message = Msg.of("planet.addPlanet.objective.addedAndScored")
                        .withPlayer(player)
                        .with("objective", marrow)
                        .build(game);
            }
            for (Player p : game.getRealPlayers()) {
                if (p.is(player)) continue;
                game.unscorePublicObjective(p.getUserID(), id);
            }
            Helper.checkEndGame(game, player);

            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        }

        if ("thundersedge".equalsIgnoreCase(planet) && player.isRealPlayer()) {
            BreakthroughCommandHelper.unlockAllBreakthroughs(game, player);
        }
        ButtonHelperAbilities.oceanBoundCheck(game);
    }
}
