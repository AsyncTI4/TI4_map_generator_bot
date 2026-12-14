package ti4.service.draft;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringTokenizer;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.DeepReachesStartingTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixTomeHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.luminous.opa.OpaAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.LostLegaciesStartingTechsHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.commands.help.HelpFiles;
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.ColorChangeHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.helpers.TitlesHelper;
import ti4.helpers.Units;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.MapPositionMapper;
import ti4.model.Mapper;
import ti4.model.Source;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.emoji.MiscEmojis;
import ti4.service.game.MonumentsService;
import ti4.service.info.AbilityInfoService;
import ti4.service.info.CardsInfoService;
import ti4.service.info.LeaderInfoService;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.info.TechInfoService;
import ti4.service.info.UnitInfoService;
import ti4.service.leader.UnlockLeaderService;
import ti4.service.map.FractureService;
import ti4.service.objectives.CustomObjective;
import ti4.service.planet.AddPlanetService;
import ti4.service.planet.PlanetService;
import ti4.service.player.PlayerColorService;
import ti4.service.tech.ListTechService;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class PlayerSetupService {

    public static void setupPlayer(
            PlayerSetupState setupState, Player player, Game game, GenericInteractionCreateEvent event) {
        String color = setupState.getColor();
        String faction = setupState.getFaction();
        String positionHS = setupState.getHomeSystemPosition();
        boolean isSpeaker = setupState.isSpeaker();

        Map<String, Player> players = game.getPlayers();
        for (Player playerInfo : players.values()) {
            if (playerInfo != player) {
                if (color != null && color.equals(playerInfo.getColor())) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("setup.afterDraft.color")
                                                    .with("player", playerInfo.getUserName())
                                                    .with("color", color),
                                            Lang.of(game),
                                            game));
                    // if color is null, we set it later
                    color = null;
                }
                if (faction.equals(playerInfo.getFaction())) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("setup.afterDraft.faction")
                                                    .with("player", playerInfo.getUserName())
                                                    .with("faction", faction),
                                            Lang.of(game),
                                            game));
                    return;
                }
                if ("franken1".equalsIgnoreCase(faction) || "franken2".equalsIgnoreCase(faction)) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Texts.getBean().render(Msg.of("setup.afterDraft.franken"), Lang.of(game), game));
                    return;
                }
            }
        }

        if (color != null && !ColorChangeHelper.isColorAllowedForPlayer(color, player)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(Msg.of("setup.afterDraft.reserved").with("color", color), Lang.of(game), game));
            color = null;
        }

        if (player.isRealPlayer() && player.getSo() > 0) {
            String message = player.getRepresentationNoPing()
                    + " " + Texts.getBean().render(Msg.of("setup.afterDraft.secrets"), Lang.of(game), game)
                    + " " + Texts.getBean().render(Msg.of("setup.afterDraft.changeColor"), Lang.of(game), game);
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
            SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
            return;
        }

        player.setFaction(game, faction);
        if (color == null) color = PlayerColorService.getPreferredColor(player);
        player.setColor(color);
        player.setFactionEmoji(null);
        player.getPlanets().clear();
        player.getTechs().clear();
        player.getFactionTechs().clear();
        for (String bt : new ArrayList<>(player.getBreakthroughIDs())) player.removeBreakthrough(bt);

        FactionModel factionModel = player.getFactionSetupInfo();

        if (game.isBaseGameMode()) {
            player.setLeaders(new ArrayList<>());
        }

        if (factionModel.getSource() == Source.ComponentSource.miltymod && !game.isMiltyModMode()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("setup.afterDraft.mod"), Lang.of(game), game));
            return;
        }

        String breakthrough = factionModel.getBreakthrough();
        // BREAKTHROUGH
        if (Mapper.getBreakthrough(breakthrough) != null) {
            player.addBreakthrough(breakthrough);
            if (!game.isTwilightsFallMode() && game.isThundersEdge()) {
                List<MessageEmbed> embeds = new ArrayList<>();
                for (var bt : player.getBreakthroughModels())
                    embeds.add(bt.getRepresentationEmbed(false, Lang.of(game)));
                MessageHelper.sendMessageToChannelWithEmbeds(
                        player.getCardsInfoThread(),
                        Texts.getBean().render(Msg.of("setup.afterDraft.breakthrough"), Lang.of(game), game),
                        embeds);
            }
        }

        // HOME SYSTEM
        if (!MapPositionMapper.isTilePositionValid(game, positionHS)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(Msg.of("setup.afterDraft.tile").with("position", positionHS), Lang.of(game), game));
            return;
        }

        String hsTile = AliasHandler.resolveTile(factionModel.getHomeSystem());
        Tile tile = new Tile(hsTile, positionHS);
        if (!StringUtils.isBlank(hsTile)) {
            game.setTile(tile);
        }

        // String statsAnchor = MapPositionMapper.getEquivalentPositionAtRing(game.getRingCount(), positionHS);
        player.setPlayerStatsAnchorPosition(positionHS);

        // GHOST AND CRIMSON EXTRA HS TILES
        if ("ghost".equals(faction) || "miltymod_ghost".equals(faction)) {
            if (!game.isBaseGameMode()) {
                tile.addToken(Mapper.getTokenID(Constants.FRONTIER), Constants.SPACE);
            }
            String pos = "tr";
            if ("307".equalsIgnoreCase(positionHS) || "310".equalsIgnoreCase(positionHS)) {
                pos = "br";
            }
            if ("313".equalsIgnoreCase(positionHS) || "316".equalsIgnoreCase(positionHS)) {
                pos = "bl";
            }
            if (game.getTileByPosition(pos) != null) {
                if ("tr".equalsIgnoreCase(pos)) {
                    pos = "br";
                } else {
                    pos = "tr";
                }
            }
            tile = new Tile("51", pos);
            game.setTile(tile);
            player.setHomeSystemPosition(pos);
        }

        // HANDLE Crimson' HOME SYSTEM LOCATION
        if ("crimson".equals(faction)) {
            if (!game.isBaseGameMode()) {
                tile.addToken(Mapper.getTokenID(Constants.FRONTIER), Constants.SPACE);
            }
            tile.addToken(Constants.TOKEN_BREACH_INACTIVE, Constants.SPACE);
            String pos = "tr";
            if ("307".equalsIgnoreCase(positionHS) || "310".equalsIgnoreCase(positionHS)) {
                pos = "br";
            }
            if ("313".equalsIgnoreCase(positionHS) || "316".equalsIgnoreCase(positionHS)) {
                pos = "bl";
            }
            if (game.getTileByPosition(pos) != null) {
                if ("tr".equalsIgnoreCase(pos)) {
                    pos = "br";
                } else {
                    pos = "tr";
                }
            }
            tile = new Tile("118", pos);
            game.setTile(tile);
            player.setHomeSystemPosition(pos);
        }

        // STARTING COMMODITIES
        player.setCommoditiesBase(factionModel.getCommodities());

        // STARTING PLANETS
        for (String planet : factionModel.getHomePlanets()) {
            if (planet.isEmpty()) {
                continue;
            }
            String planetResolved = AliasHandler.resolvePlanet(planet.toLowerCase());
            AddPlanetService.addPlanet(player, planetResolved, game, event, true);
            player.refreshPlanet(planetResolved);
        }

        player.getExhaustedPlanets().clear();

        // STARTING UNITS
        addUnits(factionModel, tile, color, event);
        if (player.hasAbility("origin_unknown")) {
            DeepUnitHandler.setup(game, player, tile, event);
        }

        // STARTING TECH
        List<String> startingTech = factionModel.getStartingTech();
        if (startingTech != null) {
            for (String tech : factionModel.getStartingTech()) {
                if (tech.trim().isEmpty()) {
                    continue;
                }
                player.addTech(tech);
            }
        }

        if (!game.getTechnologyDeckID().equals(game.getAbilitySpliceDeckID())) {
            Map<String, TechnologyModel> techReplacements =
                    Mapper.getHomebrewTechReplaceMap(game.getTechnologyDeckID());
            List<String> playerTechs = new ArrayList<>(player.getTechs());
            for (String tech : playerTechs) {
                TechnologyModel model = techReplacements.getOrDefault(tech, Mapper.getTech(tech));
                if (!playerTechs.contains(model.getAlias())) {
                    player.addTech(model.getAlias());
                    player.removeTech(tech);
                }
            }

            for (String tech : factionModel.getFactionTech()) {
                if (tech.trim().isEmpty()) continue;
                if ("iihq".equalsIgnoreCase(tech) && game.isThundersEdge()) {
                    tech = "executiveorder";
                }
                TechnologyModel factionTech = techReplacements.getOrDefault(tech, Mapper.getTech(tech));

                player.addFactionTech(factionTech.getAlias());
            }
        }

        if (isSpeaker) {
            game.setSpeakerUserID(player.getUserID());
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    MiscEmojis.SpeakerToken + " "
                            + Texts.getBean().render(Msg.of("setup.afterDraft.speaker"), Lang.of(game), game) + " "
                            + player.getRepresentation());
        }
        if (!game.isTwilightsFallMode()) {
            // STARTING PNs
            player.initPNs();
            Set<String> playerPNs = new HashSet<>(player.getPromissoryNotes().keySet());
            playerPNs.addAll(factionModel.getPromissoryNotes());
            player.setPromissoryNotesOwned(playerPNs);
            if (game.isBaseGameMode()) {
                Set<String> pnsOwned = new HashSet<>(player.getPromissoryNotesOwned());
                for (String pnID : pnsOwned) {
                    if (pnID.endsWith("_an")
                            && "Alliance".equals(Mapper.getPromissoryNote(pnID).getName())) {
                        player.removeOwnedPromissoryNoteByID(pnID);
                    }
                }
            }
            if (game.isAbsolMode()) {
                Set<String> pnsOwned = new HashSet<>(player.getPromissoryNotesOwned());
                for (String pnID : pnsOwned) {
                    if (pnID.endsWith("_ps")
                            && "Political Secret"
                                    .equals(Mapper.getPromissoryNote(pnID).getName())) {
                        player.removeOwnedPromissoryNoteByID(pnID);
                        player.addOwnedPromissoryNoteByID("absol_" + pnID);
                    }
                }
            }
        }

        // STARTING OWNED UNITS
        Set<String> playerOwnedUnits = new HashSet<>(factionModel.getUnits());
        player.setUnitsOwned(playerOwnedUnits);
        MonumentsService.addFactionMonument(player, game);
        if (game.isBaseGameMode()) {
            UnitModel mech = player.getUnitByBaseType("mech");
            if (mech != null) {
                player.removeOwnedUnitByID(mech.getId());
            }
        }

        // In Twilight's Fall, every faction (including Franken) should always start with the base TF War Sun
        if (game.isTwilightsFallMode()) {
            player.addOwnedUnitByID("tf_warsun");
        }

        // Don't do special stuff if Franken Faction
        if (faction.startsWith("franken")) {
            return;
        }

        // SEND STUFF
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, factionModel.getFactionSheetMessage());
        AbilityInfoService.sendAbilityInfo(player, event);
        TechInfoService.sendTechInfo(player, event);
        if (!game.getStoredValue("useOldPok").isEmpty() && player.hasLeader("naaluagent-te")) {
            player.removeLeader("naaluagent-te");
            player.addLeader("naaluagent");
            player.removeOwnedUnitByID("naalu_mech_te");
            player.addOwnedUnitByID("naalu_mech_omega");
        }
        if (game.isThundersEdge() && player.hasLeader("xxchahero")) {
            player.removeLeader("xxchahero");
            player.addLeader("xxchahero-te");
        }
        LeaderInfoService.sendLeadersInfo(game, player, event);
        UnitInfoService.sendUnitInfo(game, player, event, false);
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, false, event);

        if (!DeepReachesStartingTechHandler.offerStartingTechButtons(game, player)
                && player.getTechs().isEmpty()
                && !player.getFaction().contains("sardakk")) {
            if (LostLegaciesStartingTechsHandler.offerStartingTechButtons(game, player, null)) {
                // Lost Legacies starting-tech restrictions are handled by their faction handler.
            } else if (player.getFaction().contains("keleres")) {
                Button getTech = Buttons.green(
                        player.factionButtonChecker() + "getKeleresTechOptions",
                        Msg.of("setup.afterDraft.keleres.button"),
                        Lang.of(game));
                String msg = player.getRepresentationUnfogged()
                        + " " + Texts.getBean().render(Msg.of("setup.afterDraft.techWait"), Lang.of(game), game)
                        + " " + Texts.getBean().render(Msg.of("setup.afterDraft.techClick"), Lang.of(game), game);
                MessageHelper.sendMessageToChannelWithButton(player.getCorrectChannel(), msg, getTech);
            } else {
                // STARTING TECH OPTIONS
                Integer bonusOptions = factionModel.getStartingTechAmount();
                List<String> startingTechOptions = factionModel.getStartingTechOptions();
                if (startingTechOptions != null && bonusOptions != null && bonusOptions > 0) {
                    List<TechnologyModel> techs = new ArrayList<>();
                    if (!startingTechOptions.isEmpty()) {
                        for (String tech : game.getTechnologyDeck()) {
                            TechnologyModel model = Mapper.getTech(tech);
                            boolean homebrewReplacesAnOption = model.getHomebrewReplacesID()
                                    .map(startingTechOptions::contains)
                                    .orElse(false);
                            if (startingTechOptions.contains(model.getAlias()) || homebrewReplacesAnOption) {
                                techs.add(model);
                            }
                        }
                    }

                    List<Button> buttons = ListTechService.getTechButtons(techs, player, "free");
                    String msg = player.getRepresentationUnfogged() + " "
                            + Texts.getBean().render(Msg.of("setup.afterDraft.chooseTech"), Lang.of(game), game);
                    if (techs.isEmpty()) {
                        buttons = List.of(
                                Buttons.green(
                                        "acquireAFreeTech",
                                        Msg.of("scs.technology.getTechnology.button"),
                                        Lang.of(game)),
                                Buttons.doneDeleteButtons(Lang.of(game)));
                        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
                        if (factionModel.getStartingTechAmount() > 1) {
                            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
                        }
                    } else {
                        for (int x = 0; x < bonusOptions; x++) {
                            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
                        }
                    }
                }
            }
        }

        for (String fTech : player.getFactionTechs()) {
            if (!game.getTechnologyDeck().contains(fTech) && fTech.contains("ds")) {
                game.setTechnologyDeckID("techs_ds");
                break;
            }
        }

        if (player.hasAbility("diplomats")) {
            ButtonHelperAbilities.resolveFreePeopleAbility(game);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.playerSetup.setUpFreePeopleAbility")
                                            .with("player", String.valueOf(player.getRepresentationUnfogged())),
                                    Lang.of(game),
                                    game));
        }
        if (player.hasAbility("ancient_empire")) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.PLACE_A_TOMB_TOKEN);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + Texts.getBean().render(Msg.of("setup.afterDraft.tomb"), Lang.of(game), game),
                    buttons);
        }
        if (player.hasAbility("tomebound_tutelage")) {
            XyrixTomeHandler.initialize(player);
        }

        if (player.hasAbility("private_fleet")) {
            String unitID = AliasHandler.resolveUnit("destroyer");
            player.setUnitCap(unitID, 12);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.playerSetup.setDestroyerMax12Due")
                                            .with("player", String.valueOf(player.getRepresentation())),
                                    Lang.of(game),
                                    game));
        }
        if (player.hasAbility("industrialists")) {
            String unitID = AliasHandler.resolveUnit("spacedock");
            player.setUnitCap(unitID, 4);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.playerSetup.setSpaceDockMax4")
                                            .with("player", String.valueOf(player.getRepresentation())),
                                    Lang.of(game),
                                    game));
        }
        if (player.hasAbility("teeming")) {
            String unitID = AliasHandler.resolveUnit("dreadnought");
            player.setUnitCap(unitID, 7);
            unitID = AliasHandler.resolveUnit("mech");
            player.setUnitCap(unitID, 5);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.playerSetup.setDreadnoughtUnitMax7")
                                            .with("player", String.valueOf(player.getRepresentation())),
                                    Lang.of(game),
                                    game));
        }
        if (player.hasAbility("occupational_hazard")) {
            game.setStoredValue("opaBelterWayResolved", "");
            OpaAbilitiesHandler.offerOccupationalHazardButtons(game, player);
        }
        if (game.isAgeOfFightersMode()) {
            String tech = "ff2";
            for (String factionTech : player.getNotResearchedFactionTechs()) {
                TechnologyModel fTech = Mapper.getTech(factionTech);
                if (fTech != null
                        && !fTech.getAlias()
                                .equalsIgnoreCase(Mapper.getTech(tech).getAlias())
                        && fTech.isUnitUpgrade()
                        && fTech.getBaseUpgrade()
                                .orElse("bleh")
                                .equalsIgnoreCase(Mapper.getTech(tech).getAlias())) {
                    tech = fTech.getAlias();
                    break;
                }
            }
            player.addTech(tech);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " gained the "
                            + Mapper.getTech(tech).getNameRepresentation()
                            + " technology due to the _Age of Fighters_ galactic event.");
        }
        if (game.isAdventOfTheWarsunMode()) {
            if ("muaat".equalsIgnoreCase(player.getFaction())) {
                player.removeOwnedPromissoryNoteByID("fires");
                UnlockLeaderService.unlockLeader("muaatcommander", game, player);
                AddUnitService.addUnits(event, tile, game, color, "ws");
            } else {
                String tech = "ws";
                for (String factionTech : player.getNotResearchedFactionTechs()) {
                    TechnologyModel fTech = Mapper.getTech(factionTech);
                    if (fTech != null
                            && !fTech.getAlias()
                                    .equalsIgnoreCase(Mapper.getTech(tech).getAlias())
                            && fTech.isUnitUpgrade()
                            && fTech.getBaseUpgrade()
                                    .orElse("bleh")
                                    .equalsIgnoreCase(Mapper.getTech(tech).getAlias())) {
                        tech = fTech.getAlias();
                        break;
                    }
                }
                player.addTech(tech);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " gained the "
                                + Mapper.getTech(tech).getNameRepresentation()
                                + " technology due to the _Advent of the Warsun_ galactic event.");
            }
        }
        if (game.isStellarAtomicsMode()) {
            if (game.isRevealed(CustomObjective.STELLAR_ATOMICS)) {
                int stellarID = game.revealedIndex(CustomObjective.STELLAR_ATOMICS);
                game.scorePublicObjective(player.getUserID(), stellarID);
            } else {
                int poIndex = game.addCustomPO(CustomObjective.STELLAR_ATOMICS, 0);
                for (Player playerWL : game.getRealPlayers()) {
                    game.scorePublicObjective(playerWL.getUserID(), poIndex);
                }
            }
        }
        if (player.hasAbility("policies")) {
            player.removeAbility("policies");
            player.addAbility("policy_the_people_connect");
            player.addAbility("policy_the_environment_preserve");
            player.addAbility("policy_the_economy_empower");
            player.removeOwnedUnitByID("olradin_mech");
            player.addOwnedUnitByID("olradin_mech_positive");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged()
                            + Texts.getBean().render(Msg.of("setup.afterDraft.policies"), Lang.of(game), game));
            ButtonHelperHeroes.offerOlradinHeroFlips(player);
            ButtonHelperHeroes.offerOlradinHeroFlips(player);
            ButtonHelperHeroes.offerOlradinHeroFlips(player);
        }
        if (player.hasAbility("oracle_ai")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged()
                            + " " + Texts.getBean().render(Msg.of("setup.afterDraft.peek"), Lang.of(game), game) + " "
                            + Texts.getBean().render(Msg.of("setup.afterDraft.fates"), Lang.of(game), game));
        }
        if (player.hasAbility("phoenix_rising")) {
            AddUnitService.addUnits(event, player.getNomboxTile(), game, player.getColor(), "12 infantry");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " "
                            + Texts.getBean().render(Msg.of("setup.afterDraft.infantry"), Lang.of(game), game));
        }
        if (player.hasAbility("mechanized_military")) {
            String unitID = AliasHandler.resolveUnit("mech");
            player.setUnitCap(unitID, 6);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.playerSetup.setMechUnitMaximum6")
                                            .with("player", String.valueOf(player.getRepresentation())),
                                    Lang.of(game),
                                    game));
        }
        if (player.hasAbility("primordial_secrets")) {
            ArcanumAbilityHandler.offerPrimordialSecretsButtons(game, player);
        }
        if (player.hasAbility("custom_rigs")) {
            ScrapyardAbilitiesHandler.getScrapyardRigsButtons(game, player);
        }
        if ("scrapyard".equalsIgnoreCase(player.getFaction())) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + Texts.getBean().render(Msg.of("setup.afterDraft.fleet"), Lang.of(game), game)
                            + " " + Texts.getBean().render(Msg.of("setup.afterDraft.cost"), Lang.of(game), game)
                            + Texts.getBean().render(Msg.of("setup.afterDraft.free"), Lang.of(game), game));
            ButtonHelper.offerBuildOrRemove(player, game, player.getHomeSystemTile());
        }
        if (player.hasAbility("call_of_the_haunted")) {
            RevenantAbilityHandler.offerCallOfTheHauntedButtons(game, player);
        }
        if (player.hasAbility("factory_lease")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " added the three \"Factory Lease\" promissory notes to their reinforcements.");
        }
        if (player.hasAbility("cycle_of_reclamation")) {
            player.addRelic("full_moonphase");
            player.addRelic("waxing_moonphase");
            player.addRelic("waning_moonphase");
            player.addRelic("new_moonphase");
            player.addRelic("half_moonphase");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " "
                            + Texts.getBean().render(Msg.of("setup.afterDraft.moon"), Lang.of(game), game));
        }
        if (player.hasAbility("initiation")) {
            LunariumAbilityHandler.setFactionSheetCCs(game, player, 1);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " "
                            + Texts.getBean().render(Msg.of("setup.afterDraft.initiation"), Lang.of(game), game));
        }
        if (player.hasAbility("thrones_of_ruin")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("setup.afterDraft.throne"), Lang.of(game), game));
            ThronesAbilityHandler.getUnplacedThronePlanetButtons(event, game, player);
        }
        if (player.hasAbility("matters_of_state")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + Texts.getBean().render(Msg.of("setup.afterDraft.balance"), Lang.of(game), game),
                    ButtonHelper.getBalanceButtons(player));
        }
        if (player.hasAbility("harvest")) {
            Tile tileHs = player.getHomeSystemTile();
            for (Planet planet : tileHs.getPlanetUnitHolders()) {
                if (planet.getTechSpecialities().isEmpty()) {
                    continue;
                }
                MigoAbilityHandler.onPlanetGained(player, planet.getName());
            }
        }
        if (player.hasAbility("morbid_harmony")) {
            ChoirAbilityHandler.syncMorbidHarmony(player);
        }
        BloomAbilityHandler.syncCoexistingAbilities(game, player);
        CardsInfoService.sendVariousAdditionalButtons(game, player);

        if (!game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.afterDraft.ready").with("player", player.getRepresentationNoPing()),
                                    Lang.of(game),
                                    game));
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("setup.afterDraft.done"), Lang.of(game), game));
        }

        if (!game.isFowMode()) {
            String username = player.getUserName();
            StringBuilder sb = TitlesHelper.getPlayerTitles(player.getUserID(), username, false);
            if (!sb.toString().contains("No titles yet")) {
                String msg = Texts.getBean()
                        .render(
                                Msg.of("setup.afterDraft.titles")
                                        .with("player", username)
                                        .with("titles", sb.toString()),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msg);
            }
        }
        if ("d11".equalsIgnoreCase(hsTile)) {
            AddTokenCommand.addToken(event, tile, Constants.FRONTIER, game);
        }
        if ("true".equalsIgnoreCase(game.getStoredValue("removeSupports")) || game.isMuaatManiaMode()) {
            player.removeOwnedPromissoryNoteByID(player.getColor() + "_sftt");
            player.removePromissoryNote(player.getColor() + "_sftt");
        }

        if (game.isThundersEdge() && "crimson".equalsIgnoreCase(player.getFaction())) {
            BreakthroughCommandHelper.unlockBreakthrough(game, player, "crimsonbt");
        }
        if (player.getFaction().contains("kaltrim")) {
            player.setFleetCC(2);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.playerSetup.setFleetPoolContain2")
                                            .with("player", String.valueOf(player.getRepresentation())),
                                    Lang.of(game),
                                    game));
        }

        if (game.isRapidMobilizationMode()) {
            Tile tile2 = player.getHomeSystemTile();
            if (tile2 != null
                    && !FoWHelper.getAdjacentTilesAndNotThisTile(game, tile2.getPosition(), player, false)
                            .isEmpty()) {
                ButtonHelper.rapidMobilization(game, null, "rapid_" + player.getFaction());
            } else {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "rapidMobilization_" + player.getFaction(),
                        Texts.getBean().render(Msg.of("setup.afterDraft.rapid"), Lang.of(game), game) + " "
                                + player.getFaction()));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("setup.afterDraft.wait"), Lang.of(game), game),
                        buttons);
            }
        }
        if (isSpeaker && !FractureService.isFractureInPlay(game)) {
            if (game.isRapidMobilizationMode() || game.isCosmicConvergenceMode()) {
                FractureService.spawnFracture(event, game);
                FractureService.spawnIngressTokens(event, game, player, "nah");
            }
        }
        if (game.isMuaatManiaMode()) {
            player.addOwnedUnitByID("mm_warsun");
            if (player.getHomeSystemTile() != null) {
                AddUnitService.addUnits(event, tile, game, color, "ws");
            }
        }

        if (game.isMonumentsMode()
                && game.getStoredValue("monumentsSetupAnnouncementSent").isEmpty()) {
            game.setStoredValue("monumentsSetupAnnouncementSent", "true");
            String helpFileName = "Monuments.txt";
            String message = HelpFiles.read(helpFileName, Lang.of(game));
            MessageHelper.sendMessageToChannel(
                    game.getTableTalkChannel(), message == null ? "HELP FILE " + helpFileName + " IS BLANK" : message);
        }
    }

    private static void addUnits(FactionModel setupInfo, Tile tile, String color, GenericInteractionCreateEvent event) {
        String units = setupInfo.getStartingFleet();
        units = units.replace(", ", ",");
        StringTokenizer tokenizer = new StringTokenizer(units, ",");
        while (tokenizer.hasMoreTokens()) {
            StringTokenizer unitInfoTokenizer = new StringTokenizer(tokenizer.nextToken(), " ");

            int count = 1;
            boolean numberIsSet = false;
            String planetName = Constants.SPACE;
            String unit = "";
            if (unitInfoTokenizer.hasMoreTokens()) {
                String ifNumber = unitInfoTokenizer.nextToken();
                try {
                    count = Integer.parseInt(ifNumber);
                    numberIsSet = true;
                } catch (Exception e) {
                    unit = AliasHandler.resolveUnit(ifNumber);
                }
            }
            if (unitInfoTokenizer.hasMoreTokens() && numberIsSet) {
                unit = AliasHandler.resolveUnit(unitInfoTokenizer.nextToken());
            }
            Units.UnitKey unitID = Mapper.getUnitKey(unit, color);
            if (unitID == null) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), "Unit: " + unit + " is not valid and not supported.");
                continue;
            }
            if (unitInfoTokenizer.hasMoreTokens()) {
                planetName = AliasHandler.resolvePlanet(unitInfoTokenizer.nextToken());
            }
            planetName = PlanetService.getPlanet(tile, planetName);
            tile.addUnit(planetName, unitID, count);
        }
    }
}
