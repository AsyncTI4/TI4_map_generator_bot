package ti4.discord.interactions.commands.planet;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPrimordialTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesThroneHandler;
import ti4.discord.interactions.buttons.handlers.planet.AlfheimLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.planet.MnemosyneLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.planet.TheodisiLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.planet.VanaheimLegendaryButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AgendaRiderHelper;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.SecretObjectiveHelper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.TechnologyModel;
import ti4.service.map.RefractureRulesService;
import ti4.service.planet.AsgardLegendaryService;
import ti4.service.planet.EmelparService;
import ti4.service.planet.FaunusService;
import ti4.service.planet.IndustrexService;
import ti4.service.planet.JotunheimLegendaryService;
import ti4.service.turn.StartTurnService;

public class PlanetExhaustAbility extends PlanetAddRemove {

    public PlanetExhaustAbility() {
        super(Constants.PLANET_EXHAUST_ABILITY, "Exhaust Planet Ability");
    }

    @Override
    public void doAction(GenericInteractionCreateEvent event, Player player, String planet, Game game) {
        doAction(event, player, planet, game, true);
    }

    public static void doAction(
            GenericInteractionCreateEvent event, Player player, String planet, Game game, boolean exhaust) {
        if (player == null) return;
        planet = AliasHandler.resolvePlanet(planet);
        if (isRefractureLegendary(planet)
                && (!game.isRefractureMode()
                        || !player.getPlanets().contains(planet)
                        || player.getExhaustedPlanetsAbilities().contains(planet))) {
            return;
        }
        if (("innersanctum".equals(planet) && !player.hasTech("thveylorg"))
                || ("fabricatestation".equals(planet) && !player.hasTech("tharcanumpmy"))) {
            return;
        }
        if ("jotunheim".equals(planet)
                && (game.getCurrentActiveSystem().isEmpty() || player != game.getActivePlayer())) {
            return;
        }
        if ("fenrir".equals(planet) && !RefractureRulesService.canUseFenrir(game, player)) {
            return;
        }
        if (exhaust) {
            player.exhaustPlanetAbility(planet);
        }
        resolveAbility(event, player, planet, game);
    }

    private static boolean isRefractureLegendary(String planet) {
        return switch (planet) {
            case "matercalyxa", "experiment", "fenrir", "lekythoi", "maahes" -> true;
            default -> false;
        };
    }

    private static void resolveAbility(GenericInteractionCreateEvent event, Player player, String planet, Game game) {
        planet = AliasHandler.resolvePlanet(planet);
        PlanetModel model = Mapper.getPlanet(planet);
        MessageChannel channel = player.getCorrectChannel();

        SupportedLanguage language = Lang.of(player);
        String exhaustMsg = Msg.of("planet.planetAbility.used")
                .with("emoji", player.getFactionEmoji())
                .with("planet", model.localizedName(language))
                .build(language);
        MessageHelper.sendMessageToChannelWithEmbed(channel, exhaustMsg, model.getLegendaryEmbed(language));

        String output = "blank";
        List<Button> buttons = new ArrayList<>();
        // List<Button> buttons2 = new ArrayList<>();
        switch (planet) {
            // Prophecy of Kings
            case "mallice", "hexmallice" -> {
                int commCount = player.getCommodities();
                if (commCount == 0) {
                    output =
                            Msg.of("planet.planetAbility.mallice.noCommodities").build(language);
                } else {
                    output = Msg.of("planet.planetAbility.mallice.convert")
                            .with("count", String.valueOf(commCount))
                            .build(language);
                }
                buttons.add(Buttons.green("mallice_2_tg", Msg.of("planet.gain2TradeGoods.button"), Lang.of(game)));
                buttons.add(Buttons.green(
                        "mallice_convert_comm", Msg.of("planet.convertCommodities.button"), Lang.of(game)));
            }
            case "hopesend" -> {
                output = Msg.of("planet.planetAbility.hopesEnd").build(language);
                buttons.addAll(Helper.getPlanetPlaceUnitButtons(player, game, "mech", "placeOneNDone_skipbuild"));
                buttons.add(Buttons.drawOneActionCardDelete(Lang.of(game)));
            }
            case "alfheim" -> {
                channel = player.getCardsInfoThread();
                output = player.getRepresentation() + ", choose a deck to look at and reorder.";
                buttons.addAll(AlfheimLegendaryButtonHandler.getDeckButtons(player, game));
            }
            case "asgard" -> {
                AsgardLegendaryService.activateBifrostBridge(game, player);
                output = player.getRepresentationNoPing()
                        + " exhausted _Bifrost Bridge_. Printed gravity-rift systems are adjacent and their ships ignore gravity-rift effects until the end of this turn.";
            }
            case "vanaheim" -> {
                VanaheimLegendaryButtonHandler.repairAllUnits(game, player);
                output = player.getRepresentationNoPing()
                        + " exhausted _Freyr's Fortifications_ to repair all their units.";
            }
            case "jotunheim" -> {
                JotunheimLegendaryService.activate(game, player);
                output = player.getRepresentationNoPing()
                        + " exhausted _Hrungnir's Husk_. Other players cannot use **SPACE CANNON** against their ships during this tactical action's Movement step.";
            }
            case "primor" -> {
                output = Msg.of("planet.planetAbility.primor").build(language);
                buttons.addAll(Helper.getPlanetPlaceUnitButtons(player, game, "2gf", "placeOneNDone_skipbuild"));
            }
            case "thundersedge", "apollo" -> {
                output = Msg.of("planet.planetAbility.thundersEdge").build(language);
                buttons.addAll(StartTurnService.getStartOfTurnButtons(player, game, true, null, true));
            }
            case "minerva", "terminus" -> output = "blank";
            case "garbozia" -> {
                NewStuffHelper.resolveGarboziaTE(event, game, player, "garbozia_page0");
                output = "blank";
            }
            case "mrte", "mc" -> {
                channel = player.getCardsInfoThread();
                output = Msg.of("planet.planetAbility.mecatol.discardSecret")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .build(language);
                buttons.addAll(SecretObjectiveHelper.getSODiscardButtonsWithSuffix(player, "redraw"));
            }
            case "ordinianc4", "ordinian" -> {
                ActionCardHelper.drawActionCards(player, 1);
                String msg = Msg.of("planet.planetAbility.ordinian")
                        .with("tokens", player.getCCRepresentation())
                        .build(language);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(), msg, ButtonHelper.getGainCCButtons(player));
            }
            case "faunus" -> {
                output = Msg.of("planet.planetAbility.faunus")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("fog", Arg.yesNo(game.isFowMode()))
                        .build(language);
                buttons = FaunusService.getFaunusButtons(game, player);
            }
            case "emelpar" -> {
                output = Msg.of("planet.planetAbility.emelpar")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(language);
                buttons = EmelparService.getReadyComponentButtons(game, player);
            }

            case "industrex" -> {
                output = Msg.of("planet.planetAbility.industrex")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(language);
                buttons.addAll(IndustrexService.getIndustrexButtonsPart1(game, player));
            }
            case "tempesta" -> {
                PlanetModel tempesta = Mapper.getPlanet("tempesta");
                output = Msg.of("planet.planetAbility.tempesta")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .with("ability", tempesta.localizedLegendaryAbilityName(language))
                        .build(language);
                game.setStoredValue("tempestaUsed", player.getFaction());
            }
            case "fenrir" -> {
                if (!game.isRefractureMode()) return;
                RefractureRulesService.activateFenrir(game, player);
                output = player.getRepresentationNoPing()
                        + " exhausted _Homotopic Engines_. Non-home edge systems are adjacent until the end of this tactical action.";
            }

            case "uikos" -> {
                int comms = player.getHarvestCounter();
                player.setHarvestCounter(0);
                player.setCommodities(player.getCommodities() + comms);
                ButtonHelperAgents.toldarAgentInitiation(game, player, comms);
                MessageHelper.sendMessageToChannel(
                        channel,
                        player.getRepresentation() + " now has " + player.getCommodities() + " commodit"
                                + (player.getCommodities() == 1 ? "y" : "ies") + " (from the " + comms
                                + " that were on the card).");
            }
            case "mirage", "illusion", "phantasm" -> {
                output = Msg.of("planet.planetAbility.flightAcademy").build(language);
                buttons.addAll(Helper.getTileWithShipsPlaceUnitButtons(player, game, "2ff", "placeOneNDone_skipbuild"));
            }
            // Homebrew
            case "avernus" -> {
                output = "Please choose the system where you wish to resolve **Star Forge** in.";
                List<Tile> tiles = ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Warsun);
                for (Tile tile : tiles) {
                    buttons.add(Buttons.green(
                            "starforgeTileFree_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
                }
            }
            case "conviction" -> {
                player.setCommodities(player.getCommodities() + 2);
                output = player.getFactionEmoji() + " exhausted Conviction to gain 2 commodities. They now have "
                        + player.getCommodities() + " commodities.";
            }
            case "silence" -> {
                output = "Use buttons to put 1 cruiser with your ships.";
                buttons.addAll(
                        Helper.getTileWithShipsPlaceUnitButtons(player, game, "cruiser", "placeOneNDone_skipbuild"));
            }
            case "tarrock" -> {
                String riderName = "Tarrock Ability";
                List<Button> riderButtons =
                        AgendaRiderHelper.getAgendaButtons(riderName, game, player.factionButtonChecker());
                // List<Button> afterButtons = AgendaHelper.getAfterButtons(game);
                MessageHelper.sendMessageToChannelWithFactionReact(
                        player.getCorrectChannel(),
                        player.getRepresentation() + ", please choose your target.",
                        game,
                        player,
                        riderButtons);
                // MessageHelper.sendMessageToChannelWithPersistentReacts(game.getActionsChannel(), "Please indicate
                // \"no afters\" again.", game, afterButtons, GameMessageType.AGENDA_AFTER);
            }
            case "innersanctum" -> {
                output = player.getRepresentation()
                        + ", predict an outcome. If correct, each player who voted for that outcome draws 1 action card.";
                buttons.addAll(
                        AgendaRiderHelper.getAgendaButtons("Inner Sanctum", game, player.factionButtonChecker()));
            }
            case "prism" -> {
                output = player.getFactionEmoji() + ", please choose a technology to return.";
                buttons.addAll(getNewPrismLoseTechOptions(player));
            }
            case "lethara" -> {
                output = player.getRepresentation() + ", you may spend 2 influence to gain 1 CC.";
                buttons.addAll(ButtonHelper.getExhaustButtonsWithTG(game, player, "inf"));
                buttons.addAll(ButtonHelper.getGainCCButtons(player));
                ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
            }
            case "skarnath" -> {
                output = player.getRepresentation()
                        + ", you may produce 2 ships of different types that a neighbor owns in a system containing your ships, reducing their cost by 2.";
                buttons.addAll(ThronesThroneHandler.getSkarnathSystems(player, game));
            }
            case "gyraxis" -> {
                PlanetModel gyraxis = Mapper.getPlanet("gyraxis");
                output = player.getFactionEmojiOrColor() + " is using " + gyraxis.getLegendaryAbilityName()
                        + " to add +1 to the move value of up to 1 ship in each system containing their ships.";
                game.setStoredValue("gyraxisActive", "yes");
            }
            case "cineron" -> {
                output = player.getRepresentation()
                        + ", choose a unit to destroy and place back on the board galvanized.";
                buttons.addAll(ThronesThroneHandler.getCineronSystems(player, game));
            }
            case "fabricatestation" -> {
                ArcanumPrimordialTechHandler.offerFabricateStationProduction(event, game, player);
                output = "blank";
            }
            case "echo" -> {
                output =
                        "Use buttons to place a frontier token in a system with no planets.\n-# Cannot yet place a double frontier token in a system, sorry.";
                buttons.addAll(ButtonHelper.getEchoAvailableSystems(game, player));
            }
            case "domna" -> {
                output = "Please choose the system that the ship you wish to move is in.";
                buttons.addAll(ButtonHelper.getDomnaStepOneTiles(player, game));
            }
            case "horace" -> {
                IxthLegendaryButtonHandler.offerHoraceAnomalies(game, player);
                output = "blank";
            }
            case "lapidus" -> {
                IxthLegendaryButtonHandler.offerLapidusExplore(game, player);
                output = "blank";
            }
            case "eko" -> {
                IxthLegendaryButtonHandler.offerEkoSystems(game, player);
                output = "blank";
            }
            case "lloyd" -> {
                IxthLegendaryButtonHandler.offerLloydInitiatives(game, player);
                output = "blank";
            }
            case "avarin" -> {
                TheodisiLegendaryButtonHandler.offerAvarinUnitUpgradeResearch(game, player);
                output = "blank";
            }
            case "celyon" -> {
                TheodisiLegendaryButtonHandler.offerCelyonPlanetSelection(game, player);
                output = "blank";
            }
            case "illyra" -> {
                TheodisiLegendaryButtonHandler.offerIllyraPlanetSelection(game, player);
                output = "blank";
            }
            case "thren" -> {
                TheodisiLegendaryButtonHandler.resolveThrenRemoteFactory(game, player);
                output = "blank";
            }
            case "vespix" -> {
                TheodisiLegendaryButtonHandler.offerVespixPlanetSelection(game, player);
                output = "blank";
            }
            case "petra", "petraunleashed" -> {
                output = "Please choose which planet you would like to explore.";
                buttons.addAll(ButtonHelper.getButtonsToExploreAllPlanets(player, game));
            }
            case "libertalia" -> BeansRelicHandler.chooseRiverOfParadisePlanet(game, player);
            case MnemosyneLegendaryButtonHandler.MNEMOSYNE -> MnemosyneLegendaryButtonHandler.offerPurge(player);
            default -> {
                if (ButtonHelper.getUnitHolderFromPlanetName(planet, game) != null
                        && game.isAbsolMode()
                        && ButtonHelper.getUnitHolderFromPlanetName(planet, game)
                                .getTokenList()
                                .contains("attachment_nanoforge.png")) {
                    player.refreshPlanet(planet);
                }
            }
        }

        if (!buttons.isEmpty()) buttons.add(Buttons.deleteButtons(Lang.of(game)));
        if (!"blank".equalsIgnoreCase(output)) {
            MessageHelper.sendMessageToChannelWithButtons(channel, output, buttons);
        }
    }

    private static List<Button> getNewPrismLoseTechOptions(Player player) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (String tech : player.getTechs()) {
            TechnologyModel techM = Mapper.getTech(tech);
            if (!techM.isUnitUpgrade()
                    && (techM.getFaction().isEmpty()
                            || techM.getFaction().orElse("").isEmpty())) {
                buttons.add(Buttons.gray(factionChecker + "newPrism@" + tech, techM.localizedName(Lang.of(player))));
            }
        }
        return buttons;
    }
}
