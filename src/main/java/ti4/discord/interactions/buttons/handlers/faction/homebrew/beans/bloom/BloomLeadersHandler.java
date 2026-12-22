package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiAbilityHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class BloomLeadersHandler {
    private static final String COMMANDER = "bloomcommander";
    private static final String COMMANDER_USE = "bloomCommanderUse_";
    private static final String COMMANDER_MOVE = "bloomCommanderMove_";
    private static final String HERO_SOURCE = "bloomHeroSource_";
    private static final String HERO_PLACE = "bloomHeroPlace_";
    private static final String HERO_DONE = "bloomHeroDone";
    private static final String HERO_SOURCES = "bloomHeroSources_";
    private static final String HERO_USED_SOURCES = "bloomHeroUsedSources_";

    public static void offerCommander(Game game, Player committer, Tile destinationTile, String destinationPlanet) {
        Planet destination =
                destinationTile == null ? null : destinationTile.getUnitHolderFromPlanet(destinationPlanet);
        if (destination == null) {
            return;
        }
        for (Player owner : game.getRealPlayers()) {
            if (!game.playerHasLeaderUnlockedOrAlliance(owner, COMMANDER)
                    || !destination.hasGroundForces(owner)
                    || getCommanderSourceButtons(game, owner, destinationTile, destinationPlanet)
                            .isEmpty()) {
                continue;
            }

            String committerName = game.isFowMode() ? "another player" : committer.getRepresentationNoPing();
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCorrectChannel(),
                    Msg.of("homebrew.bloomLeaders.committedUnitsToWhichContainsYour")
                            .withPlayer(owner, PlayerForm.REPRESENTATION_NO_PING)
                            .with("committerName", committerName)
                            .with("planet", Helper.getPlanetRepresentation(destinationPlanet, game))
                            .build(game),
                    List.of(
                            Buttons.green(
                                    owner.factionButtonChecker() + COMMANDER_USE + destinationTile.getPosition() + "|"
                                            + destinationPlanet,
                                    "Use Vaa'kul"),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
    }

    @ButtonHandler(COMMANDER_USE)
    public static void useCommander(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] values = buttonID.substring(COMMANDER_USE.length()).split("\\|", 2);
        Tile destinationTile = values.length == 2 ? game.getTileByPosition(values[0]) : null;
        String destinationPlanet = values.length == 2 ? values[1] : null;
        List<Button> buttons = getCommanderSourceButtons(game, player, destinationTile, destinationPlanet);
        if (destinationTile == null
                || !game.playerHasLeaderUnlockedOrAlliance(player, COMMANDER)
                || buttons.isEmpty()) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        NewStuffHelper.sendPaginated(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + ", choose 1 ground force to move with _Vaa'kul_.",
                buttons,
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + COMMANDER_MOVE + destinationTile.getPosition() + "|" + destinationPlanet
                        + "|");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(COMMANDER_MOVE)
    public static void chooseCommanderSource(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] pageValues = buttonID.substring(COMMANDER_MOVE.length()).split("\\|", 4);
        Tile destinationTile = pageValues.length >= 2 ? game.getTileByPosition(pageValues[0]) : null;
        String destinationPlanet = pageValues.length >= 2 ? pageValues[1] : null;
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                player.getRepresentationNoPing() + ", choose 1 ground force to move with _Vaa'kul_.",
                () -> getCommanderSourceButtons(game, player, destinationTile, destinationPlanet),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + COMMANDER_MOVE + pageValues[0] + "|" + destinationPlanet + "|")) {
            return;
        }
        if (pageValues.length != 4) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String sourcePlanet = pageValues[2];
        UnitType unitType = Units.findUnitType(pageValues[3]);
        Planet source = game.getUnitHolderFromPlanet(sourcePlanet);
        Planet target = game.getUnitHolderFromPlanet(destinationPlanet);
        Tile sourceTile = game.getTileFromPlanet(sourcePlanet);
        if (destinationTile == null
                || source == null
                || target == null
                || sourceTile == null
                || !game.playerHasLeaderUnlockedOrAlliance(player, COMMANDER)
                || sourcePlanet.equals(destinationPlanet)
                || !target.hasGroundForces(player)
                || !isCommanderSource(game, player, destinationTile, destinationPlanet, sourcePlanet, unitType)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        var removed = RemoveUnitService.removeUnit(event, sourceTile, game, player, source, unitType, 1);
        AddUnitService.addUnits(
                event,
                destinationTile,
                game,
                player.getColor(),
                removed.stream()
                        .map(unit -> unit.onUnitHolder(destinationTile, destinationPlanet))
                        .toList());
        BloomAbilityHandler.syncCoexistingAbilities(game, player);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.bloomLeaders.moved1FromToWithVaa")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with(
                                "unit",
                                Msg.of("common.unitType.name")
                                        .with("unit", unitType.plainName())
                                        .with("name", unitType.humanReadableName()))
                        .with("planet", Helper.getPlanetRepresentation(sourcePlanet, game))
                        .with("planet2", Helper.getPlanetRepresentation(destinationPlanet, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    public static void startFungalBloom(GenericInteractionCreateEvent event, Game game, Player player) {
        List<String> sourcePlanets =
                game.getPlanetsPlayerIsCoexistingOn(player).stream().sorted().toList();
        game.setStoredValue(getHeroSourcesKey(player), String.join("|", sourcePlanets));
        game.removeStoredValue(getHeroUsedSourcesKey(player));
        offerHeroSources(event, game, player);
    }

    @ButtonHandler(HERO_SOURCE)
    public static void chooseHeroSource(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                heroSourcePrompt(player),
                () -> getHeroSourceButtons(game, player),
                List.of(Buttons.red(player.factionButtonChecker() + HERO_DONE, "Done")),
                player.factionButtonChecker() + HERO_SOURCE)) {
            return;
        }
        String sourcePlanet = buttonID.substring(HERO_SOURCE.length());
        if (!getHeroSourcePlanets(game, player).contains(sourcePlanet)
                || getUsedHeroSources(game, player).contains(sourcePlanet)) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        NewStuffHelper.sendPaginated(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + ", choose an eligible planet for _Fungal Bloom_.",
                getHeroTargetButtons(game, player, sourcePlanet),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + HERO_PLACE + sourcePlanet + "|");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(HERO_PLACE)
    public static void placeHeroInfantry(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] values = buttonID.substring(HERO_PLACE.length()).split("\\|", 2);
        if (values.length != 2) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String sourcePlanet = values[0];
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                player.getRepresentationNoPing() + ", choose an eligible planet for _Fungal Bloom_.",
                () -> getHeroTargetButtons(game, player, sourcePlanet),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + HERO_PLACE + sourcePlanet + "|")) {
            return;
        }
        String targetPlanet = values[1];
        if (!getHeroSourcePlanets(game, player).contains(sourcePlanet)
                || getUsedHeroSources(game, player).contains(sourcePlanet)
                || !getEligibleHeroTargets(game, player, sourcePlanet).contains(targetPlanet)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        placeCoexistingInfantry(event, game, player, targetPlanet);
        addUsedHeroSource(game, player, sourcePlanet);
        BloomAbilityHandler.syncCoexistingAbilities(game, player);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.bloomLeaders.placed1InfantryIntoCoexistenceOn")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(targetPlanet, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
        offerHeroSources(event, game, player);
    }

    @ButtonHandler(HERO_DONE)
    public static void finishFungalBloom(ButtonInteractionEvent event, Game game, Player player) {
        game.removeStoredValue(getHeroSourcesKey(player));
        game.removeStoredValue(getHeroUsedSourcesKey(player));
        ButtonHelper.deleteMessage(event);
    }

    private static void offerHeroSources(GenericInteractionCreateEvent event, Game game, Player player) {
        List<Button> buttons = getHeroSourceButtons(game, player);
        if (buttons.isEmpty()) {
            game.removeStoredValue(getHeroSourcesKey(player));
            game.removeStoredValue(getHeroUsedSourcesKey(player));
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), player.getRepresentationNoPing() + " resolved _Fungal Bloom_.");
            return;
        }
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                heroSourcePrompt(player),
                buttons,
                List.of(Buttons.red(player.factionButtonChecker() + HERO_DONE, "Done")),
                player.factionButtonChecker() + HERO_SOURCE);
    }

    private static List<Button> getCommanderSourceButtons(
            Game game, Player player, Tile destinationTile, String destinationPlanet) {
        if (destinationTile == null || destinationTile.getUnitHolderFromPlanet(destinationPlanet) == null) {
            return List.of();
        }
        List<Button> buttons = new ArrayList<>();
        for (Tile sourceTile : game.getTileMap().values()) {
            for (Planet source : sourceTile.getPlanetUnitHolders()) {
                String sourcePlanet = source.getName();
                for (UnitType unitType : List.of(UnitType.Infantry, UnitType.Mech)) {
                    if (!isCommanderSource(game, player, destinationTile, destinationPlanet, sourcePlanet, unitType)) {
                        continue;
                    }
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + COMMANDER_MOVE + destinationTile.getPosition() + "|"
                                    + destinationPlanet + "|" + sourcePlanet + "|" + unitType.value,
                            Msg.of("homebrew.bloomLeaders.moveFrom.button")
                                    .with(
                                            "unit",
                                            Msg.of("common.unitType.name")
                                                    .with("unit", unitType.plainName())
                                                    .with("name", unitType.humanReadableName()))
                                    .with("planet", Helper.getPlanetRepresentation(sourcePlanet, game))
                                    .build(game)));
                }
            }
        }
        return buttons;
    }

    private static boolean isCommanderSource(
            Game game,
            Player player,
            Tile destinationTile,
            String destinationPlanet,
            String sourcePlanet,
            UnitType unitType) {
        Planet source = game.getUnitHolderFromPlanet(sourcePlanet);
        Tile sourceTile = game.getTileFromPlanet(sourcePlanet);
        if (source == null
                || sourceTile == null
                || sourcePlanet.equals(destinationPlanet)
                || source.getUnitCount(unitType, player) < 1) {
            return false;
        }
        return game.getPlanetsPlayerIsCoexistingOn(player).contains(sourcePlanet)
                || Adjacency.of(game, player)
                        .forEffects()
                        .from(sourceTile.getPosition())
                        .contains(destinationTile.getPosition());
    }

    private static List<Button> getHeroSourceButtons(Game game, Player player) {
        return getHeroSourcePlanets(game, player).stream()
                .filter(source -> !getUsedHeroSources(game, player).contains(source))
                .filter(source -> getEligibleHeroTargets(game, player, source).size() > 0)
                .map(source -> Buttons.green(
                        player.factionButtonChecker() + HERO_SOURCE + source,
                        Msg.of("ac.sharedResourcesLL.use.button")
                                .with("planet", Helper.getPlanetRepresentation(source, game))
                                .build(game)))
                .toList();
    }

    private static List<Button> getHeroTargetButtons(Game game, Player player, String sourcePlanet) {
        return getEligibleHeroTargets(game, player, sourcePlanet).stream()
                .map(target -> Buttons.green(
                        player.factionButtonChecker() + HERO_PLACE + sourcePlanet + "|" + target,
                        Helper.getPlanetRepresentation(target, game)))
                .toList();
    }

    private static List<String> getEligibleHeroTargets(Game game, Player player, String sourcePlanet) {
        Tile sourceTile = game.getTileFromPlanet(sourcePlanet);
        Planet source = game.getUnitHolderFromPlanet(sourcePlanet);
        if (sourceTile == null || source == null || getGroundForceCount(source, player) < 2) {
            return List.of();
        }
        return game.getTileMap().values().stream()
                .filter(tile -> tile == sourceTile
                        || Adjacency.of(game, player)
                                .forEffects()
                                .from(sourceTile.getPosition())
                                .contains(tile.getPosition()))
                .flatMap(tile -> tile.getPlanetUnitHolders().stream())
                .map(Planet::getName)
                .filter(planet -> {
                    Player controller = game.getPlayerThatControlsPlanet(planet, true);
                    Tile tile = game.getTileFromPlanet(planet);
                    return controller != null
                            && controller != player
                            && tile != null
                            && !tile.isHomeSystem(game)
                            && (!game.isFowMode()
                                    || FoWHelper.getTilePositionsToShow(game, player)
                                            .contains(tile.getPosition()))
                            && BloomAbilityHandler.hasOtherPlayersUnits(game, player, planet);
                })
                .sorted()
                .toList();
    }

    private static List<String> getHeroSourcePlanets(Game game, Player player) {
        String storedSources = game.getStoredValue(getHeroSourcesKey(player));
        if (storedSources.isEmpty()) {
            return List.of();
        }
        return Arrays.stream(storedSources.split("\\|"))
                .filter(planet -> !planet.isEmpty())
                .filter(planet -> game.getPlanetsPlayerIsCoexistingOn(player).contains(planet))
                .filter(planet -> {
                    Planet holder = game.getUnitHolderFromPlanet(planet);
                    return holder != null && getGroundForceCount(holder, player) >= 2;
                })
                .toList();
    }

    private static Set<String> getUsedHeroSources(Game game, Player player) {
        String storedSources = game.getStoredValue(getHeroUsedSourcesKey(player));
        return storedSources.isEmpty() ? Set.of() : Set.copyOf(Arrays.asList(storedSources.split("\\|")));
    }

    private static void addUsedHeroSource(Game game, Player player, String sourcePlanet) {
        List<String> usedSources = new ArrayList<>(getUsedHeroSources(game, player));
        usedSources.add(sourcePlanet);
        game.setStoredValue(getHeroUsedSourcesKey(player), String.join("|", usedSources));
    }

    private static void placeCoexistingInfantry(
            GenericInteractionCreateEvent event, Game game, Player player, String planetName) {
        Tile tile = game.getTileFromPlanet(planetName);
        if (tile == null) {
            return;
        }
        String coexistenceFlag = game.getStoredValue("coexistFlag");
        game.setStoredValue("coexistFlag", "yes");
        try {
            AddUnitService.addUnits(event, tile, game, player.getColor(), "1 infantry " + planetName);
        } finally {
            if (coexistenceFlag.isEmpty()) {
                game.removeStoredValue("coexistFlag");
            } else {
                game.setStoredValue("coexistFlag", coexistenceFlag);
            }
        }
        ButtonHelperAbilities.oceanBoundCheck(game);
        ThurvialiAbilityHandler.checkRadiantGrafting(game);
    }

    private static int getGroundForceCount(Planet planet, Player player) {
        return planet.getUnitCount(UnitType.Infantry, player) + planet.getUnitCount(UnitType.Mech, player);
    }

    private static String getHeroSourcesKey(Player player) {
        return HERO_SOURCES + player.getFaction();
    }

    private static String getHeroUsedSourcesKey(Player player) {
        return HERO_USED_SOURCES + player.getFaction();
    }

    private static String heroSourcePrompt(Player player) {
        return player.getRepresentationNoPing()
                + ", choose each coexisting planet that has 2 or more of your ground forces to place 1 infantry into coexistence on an eligible planet.";
    }
}
