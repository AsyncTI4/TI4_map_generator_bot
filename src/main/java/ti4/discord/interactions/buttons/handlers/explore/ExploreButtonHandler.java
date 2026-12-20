package ti4.discord.interactions.buttons.handlers.explore;

import static ti4.helpers.RelicExploreTexts.lang;
import static ti4.helpers.RelicExploreTexts.text;
import static ti4.helpers.RelicExploreTexts.withPlayer;
import static ti4.helpers.RelicExploreTexts.withRaw;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ExploreHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.ExploreModel;
import ti4.model.Mapper;
import ti4.model.TileHelper;
import ti4.service.button.ReactionService;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.explore.ExploreService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.RefreshLeaderService;
import ti4.service.leader.agent.modules.homebrew.theodisi.KairnAgent;
import ti4.service.planet.PlanetService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
class ExploreButtonHandler {

    @ButtonHandler("resolveLocalFab_")
    public static void resolveLocalFabricators(
            String buttonID, Game game, Player player, ButtonInteractionEvent event) {
        String planetName = buttonID.split("_")[1];
        String spent;
        if (player.getCommodities() > 0) {
            player.setCommodities(player.getCommodities() - 1);
            spent = "commodity";
            if (player.getPromissoryNotesInPlayArea().contains("dark_pact")) {
                spent = "darkPact";
            }
        } else if (player.getTg() > 0) {
            player.setTg(player.getTg() - 1);
            spent = "tradeGood";
        } else {
            ReactionService.addReaction(
                    event,
                    game,
                    player,
                    Msg.of("explore.localFab.nothingToSpend").build(game));
            return;
        }
        Tile tile = TileHelper.getTile(event, planetName, game);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "mech " + planetName);
        planetName = Mapper.getPlanet(planetName) == null
                ? Msg.of("explore.command.unknownPlanet").build(game)
                : Mapper.getPlanet(planetName).localizedName(Lang.of(game));
        ReactionService.addReaction(
                event,
                game,
                player,
                withRaw(Msg.of("explore.localFab.spent.reaction"), "planet", planetName)
                        .with("spent", spent)
                        .build(game));
        ButtonHelper.deleteMessage(event);
        if (!game.isFowMode() && (event.getChannel() != game.getActionsChannel())) {
            MessageHelper.sendMessageToCorrectChannel(
                    player,
                    withRaw(
                                    withPlayer(Msg.of("explore.localFab.spent"), player, PlayerForm.FACTION_EMOJI),
                                    "planet",
                                    planetName)
                            .with("spent", spent));
        }
        CommanderUnlockCheckService.checkPlayer(player, "naaz");
        if (tile != null && tile.isFracture()) {
            CommanderUnlockCheckService.checkPlayer(player, "obsidian");
        }
    }

    @ButtonHandler("resolveVolatileMech_")
    public static void resolveVolatileFuelSourceMech(
            String buttonID, Game game, Player player, ButtonInteractionEvent event) {
        String planetID = StringUtils.substringAfter(buttonID, "_");
        if (!ExploreHelper.checkForMech(planetID, game, player)) {
            sendNoMech(event, planetID, player);
            return;
        }

        String message = text(
                withRaw(
                        withPlayer(
                                Msg.of("explore.volatileFuelSource.mech"), player, PlayerForm.REPRESENTATION_NO_PING),
                        "tokens",
                        player.getCCRepresentation()),
                player);
        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        List<Button> buttons = ButtonHelper.getGainCCButtons(player);
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, buttons);

        if (!event.getMessage().getContentRaw().contains("fragment")) {
            ButtonHelper.deleteMessage(event);
            if (!game.isFowMode() && event.getChannel() != game.getActionsChannel()) {
                MessageHelper.sendMessageToCorrectChannel(
                        player,
                        withPlayer(Msg.of("explore.volatileFuelSource.hasMech"), player, PlayerForm.FACTION_EMOJI));
            }
        }
    }

    @ButtonHandler("resolveVolatileInf_")
    public static void resolveVolatileFuelSourceInf(
            String buttonID, Game game, Player player, ButtonInteractionEvent event) {
        String planetID = StringUtils.substringAfter(buttonID, "_");
        if (!ExploreHelper.checkForInf(planetID, game, player)) {
            sendNoInfantry(event, planetID, player);
            return;
        }

        Tile tile = game.getTile(AliasHandler.resolveTile(planetID));
        Planet planet = tile.getUnitHolderFromPlanet(planetID);
        RemoveUnitService.removeUnit(event, tile, game, player, planet, UnitType.Infantry, 1);
        ButtonHelper.resolveInfantryRemoval(player, 1, tile);

        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                withPlayer(Msg.of("explore.volatileFuelSource.infantry"), player, PlayerForm.REPRESENTATION),
                lang(player),
                game);
        String message = text(
                withRaw(Msg.of("explore.volatileFuelSource.gainToken"), "tokens", player.getCCRepresentation()),
                player);
        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        List<Button> buttons = ButtonHelper.getGainCCButtons(player);
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, buttons);

        if (!event.getMessage().getContentRaw().contains("fragment")) {
            // what is this here for?
            ButtonHelper.deleteMessage(event);
            if (!game.isFowMode() && event.getChannel() != game.getActionsChannel()) {
                MessageHelper.sendMessageToCorrectChannel(
                        player,
                        withPlayer(
                                Msg.of("explore.volatileFuelSource.infantryRemoved"),
                                player,
                                PlayerForm.FACTION_EMOJI));
            }
        }
    }

    @ButtonHandler("resolveExpeditionMech_")
    public static void resolveExpeditionMech(String buttonID, Game game, Player player, ButtonInteractionEvent event) {
        String planetID = StringUtils.substringAfter(buttonID, "_");
        if (!ExploreHelper.checkForMech(planetID, game, player)) {
            sendNoMech(event, planetID, player);
            return;
        }

        PlanetService.refreshPlanet(player, planetID);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                withRaw(
                        withPlayer(Msg.of("explore.expedition.mech"), player, PlayerForm.REPRESENTATION_NO_PING),
                        "planet",
                        Helper.getPlanetRepresentation(planetID, game)),
                lang(player),
                game);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveExpeditionInf_")
    public static void resolveExpeditionInf(String buttonID, Game game, Player player, ButtonInteractionEvent event) {
        String planetID = StringUtils.substringAfter(buttonID, "_");
        if (!ExploreHelper.checkForInf(planetID, game, player)) {
            sendNoInfantry(event, planetID, player);
            return;
        }

        Tile tile = game.getTile(AliasHandler.resolveTile(planetID));
        Planet planet = tile.getUnitHolderFromPlanet(planetID);
        RemoveUnitService.removeUnit(event, tile, game, player, planet, UnitType.Infantry, 1);
        ButtonHelper.resolveInfantryRemoval(player, 1, tile);

        PlanetService.refreshPlanet(player, planetID);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                withRaw(
                        withPlayer(Msg.of("explore.expedition.infantry"), player, PlayerForm.REPRESENTATION),
                        "planet",
                        Helper.getPlanetRepresentation(planetID, game)),
                lang(player),
                game);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveScorchedDepot_")
    public static void resolveScorchedDepot(String buttonID, Game game, Player player, ButtonInteractionEvent event) {
        String unit = buttonID.split("_")[1];
        String planetID = buttonID.split("_")[2];
        Tile tile = game.getTileFromPlanet(planetID);
        if ("mech".equalsIgnoreCase(unit)) {
            if (!ExploreHelper.checkForMech(planetID, game, player)) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(), planetID + " does not seem to contain a mech, please try again.");
                return;
            }
        } else {
            if (!ExploreHelper.checkForInf(planetID, game, player)) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(), planetID + " does not seem to contain an infantry, please try again.");
                return;
            }
            Planet planet = tile.getUnitHolderFromPlanet(planetID);
            RemoveUnitService.removeUnit(event, tile, game, player, planet, UnitType.Infantry, 1);
            ButtonHelper.resolveInfantryRemoval(player, 1, tile);
            String message = player.getRepresentation() + " is removing an infantry to resolve _Scorched Depot_. ";
            MessageHelper.sendMessageToChannel(event.getChannel(), message);
        }

        String id = player.getFactionCheckerPrefix() + "removeCCFromBoard_depot_" + tile.getPosition() + "_"
                + player.getFaction();
        String label = Msg.of("explore.explore.removeTokenFrom")
                .with("system", tile.getRepresentationForButtons(game, player))
                .build(game);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(id, label));
        buttons.add(Buttons.REDISTRIBUTE_CCs);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                player.getRepresentationNoPing()
                        + " is resolving _Scorched Depot_. Please remove a command token from the tile or redistribute command tokens.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveCoreMineMech_")
    public static void resolveCoreMineMech(String buttonID, Game game, Player player, ButtonInteractionEvent event) {
        String planetID = StringUtils.substringAfter(buttonID, "_");
        if (!ExploreHelper.checkForMech(planetID, game, player)) {
            sendNoMech(event, planetID, player);
            return;
        }

        String message = text(
                withRaw(
                        withPlayer(Msg.of("explore.coreMine.mech"), player, PlayerForm.REPRESENTATION_NO_PING),
                        "change",
                        player.gainTG(1, true)),
                player);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        ButtonHelper.deleteMessage(event);
        if (!game.isFowMode() && (event.getChannel() != game.getActionsChannel())) {
            String pF = player.getFactionEmoji();
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), pF + " " + message);
        }
    }

    @ButtonHandler("resolveCoreMineInf_")
    public static void resolveCoreMineInf(String buttonID, Game game, Player player, ButtonInteractionEvent event) {
        String planetID = StringUtils.substringAfter(buttonID, "_");
        if (!ExploreHelper.checkForInf(planetID, game, player)) {
            sendNoInfantry(event, planetID, player);
            return;
        }

        Tile tile = game.getTile(AliasHandler.resolveTile(planetID));
        Planet planet = tile.getUnitHolderFromPlanet(planetID);
        RemoveUnitService.removeUnit(event, tile, game, player, planet, UnitType.Infantry, 1);
        ButtonHelper.resolveInfantryRemoval(player, 1, tile);

        String message = text(
                withRaw(
                        withPlayer(Msg.of("explore.coreMine.infantry"), player, PlayerForm.REPRESENTATION),
                        "change",
                        player.gainTG(1, true)),
                player);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        ButtonHelper.deleteMessage(event);
        if (!game.isFowMode() && (event.getChannel() != game.getActionsChannel())) {
            String pF = player.getFactionEmoji();
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), pF + " " + message);
        }
    }

    @ButtonHandler("resolveRuinsMech_")
    public static void resolveWarForgeRuinsMech(
            Game game, String buttonID, Player player, ButtonInteractionEvent event) {
        String planetID = buttonID.split("_")[1];
        String placedUnit = "mech".equalsIgnoreCase(buttonID.split("_")[2]) ? "mech" : "2 infantry";
        if (!ExploreHelper.checkForMech(planetID, game, player)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), planetID + " does not seem to contain a mech, please try again.");
            return;
        }

        AddUnitService.addUnits(
                event, game.getTileFromPlanet(planetID), game, player.getColor(), placedUnit + " " + planetID);
        String message = Msg.of("explore.warForgeRuins.mech")
                .with("player", player.getRepresentationNoPing())
                .with("unit", placedUnit)
                .with("planet", Helper.getPlanetRepresentation(planetID, game))
                .build(game);
        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveRuinsInf_")
    public static void resolveWarForgeRuinsInf(
            Game game, String buttonID, Player player, ButtonInteractionEvent event) {
        String planetID = buttonID.split("_")[1];
        String placedUnit = "mech".equalsIgnoreCase(buttonID.split("_")[2]) ? "mech" : "2 infantry";
        if (!ExploreHelper.checkForInf(planetID, game, player)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), planetID + " does not seem to contain an infantry, please try again.");
            return;
        }

        Tile tile = game.getTile(AliasHandler.resolveTile(planetID));
        Planet planet = tile.getUnitHolderFromPlanet(planetID);
        RemoveUnitService.removeUnit(event, tile, game, player, planet, UnitType.Infantry, 1);
        ButtonHelper.resolveInfantryRemoval(player, 1, tile);

        AddUnitService.addUnits(
                event, game.getTileFromPlanet(planetID), game, player.getColor(), placedUnit + " " + planetID);
        String message = Msg.of("explore.warForgeRuins.infantry")
                .with("player", player.getRepresentation())
                .with("unit", placedUnit)
                .with("planet", Helper.getPlanetRepresentation(planetID, game))
                .build(game);
        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveSeedySpaceMech_")
    public static void resolveSeedySpaceMech(Game game, String buttonID, Player player, ButtonInteractionEvent event) {
        String planetID = buttonID.split("_")[2];
        String agent = buttonID.split("_")[1];
        if (!ExploreHelper.checkForMech(planetID, game, player)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), planetID + " does not seem to contain a mech, please try again.");
            return;
        }

        String message = " is using a mech to resolve _Seedy Space Port_.";
        if ("ac".equalsIgnoreCase(agent)) {
            ActionCardHelper.drawActionCards(player, 1);
        } else {
            Leader playerLeader = player.getLeader(agent).orElse(null);
            if (playerLeader == null) {
                return;
            }
            RefreshLeaderService.refreshLeader(player, playerLeader, game);
            message += " Readied " + Mapper.getLeader(agent).getName() + ".";
        }
        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveSeedySpaceInf_")
    public static void resolveSeedySpaceInf(Game game, String buttonID, Player player, ButtonInteractionEvent event) {
        String planetID = buttonID.split("_")[2];
        String agent = buttonID.split("_")[1];
        if (!ExploreHelper.checkForInf(planetID, game, player)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), planetID + " does not seem to contain an infantry, please try again.");
            return;
        }

        Tile tile = game.getTile(AliasHandler.resolveTile(planetID));
        Planet planet = tile.getUnitHolderFromPlanet(planetID);
        RemoveUnitService.removeUnit(event, tile, game, player, planet, UnitType.Infantry, 1);

        String message = player.getRepresentation() + " is removing an infantry to resolve _Seedy Space Port_.";
        if ("ac".equalsIgnoreCase(agent)) {
            ActionCardHelper.drawActionCards(player, 1);
        } else {
            Leader playerLeader = player.getLeader(agent).orElse(null);
            if (playerLeader == null) {
                return;
            }
            RefreshLeaderService.refreshLeader(player, playerLeader, game);
            message += " Readied " + Mapper.getLeader(agent).getName() + ".";
        }
        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolve_explore_")
    public static void resolveExplore(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        ExploreService.resolveExplore(event, player, buttonID, game);
    }

    @ButtonHandler("comm_for_AC")
    static void commForAC(ButtonInteractionEvent event, Game game, Player player) {
        String spent = player.getCommodities() > 0 ? "commodity" : "tradeGood";
        if (player.getCommodities() > 0) {
            player.setCommodities(player.getCommodities() - 1);
        } else if (player.getTg() > 0) {
            player.setTg(player.getTg() - 1);
        } else {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    text(
                            withPlayer(
                                    Msg.of("explore.functioningBase.nothingToSpend"), player, PlayerForm.FACTION_EMOJI),
                            player));
            return;
        }
        MessageHelper.sendMessageToEventChannel(
                event,
                text(
                        withPlayer(Msg.of("explore.functioningBase.spent"), player, PlayerForm.FACTION_EMOJI)
                                .with("spent", spent),
                        player));
        ActionCardHelper.drawActionCards(player, 1);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resFrontier_")
    static void resFrontier(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        buttonID = buttonID.replace("resFrontier_", "");
        String[] stuff = buttonID.split("_");
        String cardChosen = stuff[0];
        String pos = stuff[1];
        String cardRefused = stuff[2];
        game.addExplore(cardRefused);
        ExploreService.expFrontAlreadyDone(event, game.getTileByPosition(pos), game, player, cardChosen);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("explore_look_All")
    static void exploreLookAll(ButtonInteractionEvent event, Player player, Game game) {
        List<String> order = List.of("cultural", "industrial", "hazardous");
        for (String type : order) {
            List<String> deck = game.getExploreDeck(type);
            List<String> discard = game.getExploreDiscard(type);

            String traitNameWithEmoji = ExploreEmojis.getTraitEmoji(type) + type;
            if (deck.isEmpty() && discard.isEmpty()) {
                MessageHelper.sendMessageToCorrectChannel(
                        player, withRaw(Msg.of("explore.lookAtTop.empty"), "trait", traitNameWithEmoji));
                continue;
            }

            ExploreModel exp = Mapper.getExplore(deck.getFirst());
            String header = withRaw(Msg.of("explore.lookAtTop.header"), "trait", traitNameWithEmoji)
                    .build(player);
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    player, header + "\n" + exp.textRepresentation(Lang.of(player)));
        }

        MessageHelper.sendMessageToCorrectChannel(
                player, withPlayer(Msg.of("explore.lookAtTop.allSent"), player, PlayerForm.FACTION_EMOJI));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("discardExploreTop_")
    static void discardExploreTop(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String deckType = buttonID.replace("discardExploreTop_", "");
        ButtonHelperFactionSpecific.resolveExpDiscard(player, game, event, deckType);
    }

    @ButtonHandler("resolveExp_Look_")
    static void resolveExpLook(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String deckType = buttonID.replace("resolveExp_Look_", "");
        ButtonHelperFactionSpecific.resolveExpLook(player, game, event, deckType);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("movedNExplored_")
    static void movedNExplored(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String bID = buttonID.replace("movedNExplored_", "");
        boolean skipKairnAgentInterrupt = bID.startsWith("skipKairnAgent_");
        if (skipKairnAgentInterrupt) {
            bID = bID.substring("skipKairnAgent_".length());
        }
        String[] info = bID.split("_");
        if (!skipKairnAgentInterrupt && KairnAgent.offerExploreInterrupt(event, game, player, buttonID, info)) {
            return;
        }
        boolean dsdihmy = bID.startsWith("dsdihmy_");
        boolean scanlink = bID.startsWith("scanlink_");
        Tile tile = game.getTileFromPlanet(info[1]);
        if (buttonID.contains("frontier")) {
            player.setBreakthroughExhausted("bentorbt", true);
            ExploreService.expFront(event, tile, game, player, true);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + " exhausted their breakthrough to explore the frontier deck instead of a normal explore.");
        } else {
            ExploreService.explorePlanet(
                    event, game.getTileFromPlanet(info[1]), info[1], info[2], player, false, game, 1, scanlink);
        }
        if (dsdihmy) {
            player.exhaustPlanet(info[1]);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), info[1] + " was exhausted by _Impressment Programs_.");
        }
        if (tile != null && player.getTechs().contains("dsdihmy")) {
            var produce = new ArrayList<Button>();
            String pos = tile.getPosition();
            produce.add(Buttons.blue("dsdihmy_" + pos, "Produce (1) Units"));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", you explored a planet, and due to _Impressment Programs_ you may now produce 1 ship in the system.",
                    produce);
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("exploreAPlanet")
    static void exploreAPlanet(ButtonInteractionEvent event, Player player, Game game) {
        List<Button> buttons = ButtonHelper.getButtonsToExploreAllPlanets(player, game);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                withPlayer(Msg.of("explore.planet.chooseButtons"), player, PlayerForm.REPRESENTATION),
                lang(player),
                game,
                buttons);
    }

    @ButtonHandler("shuffleExplores")
    static void shuffleExplores(ButtonInteractionEvent event, Game game) {
        game.shuffleExplores();
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("decline_explore")
    static void declineExplore(ButtonInteractionEvent event, Player player, Game game, MessageChannel mainGameChannel) {
        ReactionService.addReaction(
                event, game, player, Msg.of("explore.declined.reaction").build(game));
        ButtonHelper.deleteMessage(event);
        if (!game.isFowMode() && (event.getChannel() != game.getActionsChannel())) {
            MessageHelper.sendMessageToChannel(
                    mainGameChannel, withPlayer(Msg.of("explore.declined"), player, PlayerForm.FACTION_EMOJI), game);
        }
    }

    private static void sendNoMech(ButtonInteractionEvent event, String planetID, Player player) {
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                withRaw(Msg.of("explore.handler.noMech"), "planet", planetID),
                lang(player),
                player.getGame());
    }

    private static void sendNoInfantry(ButtonInteractionEvent event, String planetID, Player player) {
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                withRaw(Msg.of("explore.handler.noInfantry"), "planet", planetID),
                lang(player),
                player.getGame());
    }
}
