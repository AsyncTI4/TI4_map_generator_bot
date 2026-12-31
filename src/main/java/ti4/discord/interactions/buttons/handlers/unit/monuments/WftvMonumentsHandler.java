package ti4.discord.interactions.buttons.handlers.unit.monuments;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.ButtonHelperTacticalAction;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.game.MonumentsService;
import ti4.service.tactical.TacticalActionOutputService;

@UtilityClass
public class WftvMonumentsHandler {
    static final String GNAWED_SCHEMATICS = "xan_monument";
    static final String ANACHRON_SALLYPORT = "tyris_monument";
    static final String QUEENS_MEMORY = "kalora_monument";
    static final String ROSTRUM_OF_DUES = "arvaxi_monument";
    static final String VAXEL_DEEPWORKS = "vyserix_monument";
    static final String ROSTRUM_VOTES = "rostrumOfDuesVotes_";
    static final String VAXEL_DEEPWORKS_TOKEN_PREFIX = "attachment_vaxel_deepworks_";
    static final int VAXEL_DEEPWORKS_MAX_BONUS = 5;

    private static final String USE_GNAWED_SCHEMATICS = "useGnawedSchematics_";
    private static final String USE_ANACHRON_SALLYPORT = "useAnachronSallyport_";
    private static final String ROSTRUM_EXHAUST_PLANET = "rostrumOfDuesExhaust_";
    private static final String ROSTRUM_DONE = "rostrumOfDuesDone";
    private static final Map<Character, TechnologyType> PREREQUISITE_COLOURS = Map.of(
            'B', TechnologyType.PROPULSION,
            'G', TechnologyType.BIOTIC,
            'R', TechnologyType.WARFARE,
            'Y', TechnologyType.CYBERNETIC);

    public static void offerGnawedSchematics(Game game, Player player, TechnologyModel technology) {
        if (technology == null || !MonumentsService.isMonumentReady(game, player, GNAWED_SCHEMATICS)) {
            return;
        }
        Set<TechnologyType> ignorableColours = game.isFowMode()
                ? getPrerequisiteColours(technology)
                : getGnawedSchematicsColours(game, player, technology);
        if (ignorableColours.isEmpty()) {
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (TechnologyType colour : ignorableColours) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + USE_GNAWED_SCHEMATICS + colour.name() + "_" + technology.getAlias(),
                    "Exhaust Gnawed Schematics: ignore 1 " + colourName(colour) + " prerequisite",
                    TechEmojis.getBasicTechEmoji(colour.name())));
        }
        buttons.add(Buttons.red(player.factionButtonChecker() + "deleteButtons", "Decline"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationNoPing() + ", after researching " + technology.getNameRepresentation()
                        + ", you may exhaust _Gnawed Schematics_ to ignore 1 prerequisite.",
                buttons);
    }

    private static Set<TechnologyType> getPrerequisiteColours(TechnologyModel technology) {
        Set<TechnologyType> prerequisiteColours = new LinkedHashSet<>();
        for (char letter : technology.getRequirements().orElse("").toCharArray()) {
            TechnologyType colour = PREREQUISITE_COLOURS.get(letter);
            if (colour != null) {
                prerequisiteColours.add(colour);
            }
        }
        return prerequisiteColours;
    }

    static Set<TechnologyType> getGnawedSchematicsColours(Game game, Player player, TechnologyModel technology) {
        Set<TechnologyType> prerequisiteColours = getPrerequisiteColours(technology);
        if (prerequisiteColours.isEmpty()) {
            return Set.of();
        }
        Set<TechnologyType> ownedColours = new LinkedHashSet<>();
        for (Player other : getPlayersWithStructuresNearGnawedSchematics(game, player)) {
            for (String techId : other.getTechs()) {
                TechnologyModel tech = Mapper.getTech(techId);
                if (tech != null) {
                    prerequisiteColours.stream()
                            .filter(colour -> tech.isType(colour.name()))
                            .forEach(ownedColours::add);
                }
            }
        }
        prerequisiteColours.retainAll(ownedColours);
        return prerequisiteColours;
    }

    private static List<Player> getPlayersWithStructuresNearGnawedSchematics(Game game, Player player) {
        Tile monumentTile = MonumentsService.getMonumentTile(game, player, GNAWED_SCHEMATICS);
        if (monumentTile == null) {
            return List.of();
        }
        List<Tile> nearbyTiles =
                Adjacency.of(game, player).forEffects().withSelf().into(monumentTile.getPosition()).stream()
                        .map(game::getTileByPosition)
                        .filter(Objects::nonNull)
                        .toList();
        return game.getRealPlayers().stream()
                .filter(other -> other != player)
                .filter(other -> nearbyTiles.stream().anyMatch(tile -> hasStructureInSystem(other, tile)))
                .toList();
    }

    private static boolean hasStructureInSystem(Player player, Tile tile) {
        return tile.getUnitHolders().values().stream().anyMatch(holder -> countStructures(player, holder, false) > 0);
    }

    private static String colourName(TechnologyType colour) {
        return switch (colour) {
            case PROPULSION -> "Propulsion";
            case BIOTIC -> "Biotic";
            case WARFARE -> "Warfare";
            case CYBERNETIC -> "Cybernetic";
            default -> colour.name();
        };
    }

    @ButtonHandler(USE_GNAWED_SCHEMATICS)
    public static void useGnawedSchematics(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(USE_GNAWED_SCHEMATICS.length()).split("_", 2);
        TechnologyType colour = parts.length == 2 ? TechnologyType.valueOf(parts[0]) : null;
        TechnologyModel technology = parts.length == 2 ? Mapper.getTech(parts[1]) : null;
        if (colour == null
                || technology == null
                || !MonumentsService.exhaustMonument(game, player, GNAWED_SCHEMATICS)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (game.isFowMode()
                && !getGnawedSchematicsColours(game, player, technology).contains(colour)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "_Gnawed Schematics_ had no effect. If you needed it to research " + technology.getName()
                            + ", undo that research.");
            ButtonHelper.deleteMessage(event);
            return;
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " exhausted _Gnawed Schematics_ to ignore 1 "
                        + TechEmojis.getBasicTechEmoji(colour.name()) + " " + colourName(colour)
                        + " prerequisite for " + technology.getNameRepresentation() + ".");
        ButtonHelper.deleteMessage(event);
    }

    public static boolean canTransportFromAnachronSallyport(Game game, Player player, Tile tile) {
        if (tile == null
                || !MonumentsService.isMonumentReady(game, player, ANACHRON_SALLYPORT)
                || tile != MonumentsService.getMonumentTile(game, player, ANACHRON_SALLYPORT)) {
            return false;
        }
        Planet planet = getMonumentPlanet(game, player, ANACHRON_SALLYPORT);
        return planet != null
                && planet.getUnitCount(UnitType.Infantry, player) + planet.getUnitCount(UnitType.Mech, player) > 0;
    }

    public static Button getAnachronSallyportMoveFromButton(Game game, Player player, Tile tile) {
        return Buttons.green(
                player.factionButtonChecker() + USE_ANACHRON_SALLYPORT + "tacticalMoveFrom_" + tile.getPosition(),
                Msg.of("homebrew.wftvMonuments.exhaustsAnachronSallyport.button")
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game),
                tile.getTileEmoji(player));
    }

    @ButtonHandler(USE_ANACHRON_SALLYPORT)
    public static void useAnachronSallyport(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String moveFromId = buttonID.substring(USE_ANACHRON_SALLYPORT.length());
        Tile tile = game.getTileByPosition(moveFromId.replace("tacticalMoveFrom_", ""));
        Planet planet = getMonumentPlanet(game, player, ANACHRON_SALLYPORT);
        if (!canTransportFromAnachronSallyport(game, player, tile)
                || planet == null
                || !MonumentsService.exhaustMonument(game, player, ANACHRON_SALLYPORT)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "_Anachron Sallyport_ cannot be used right now.");
            return;
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.wftvMonuments.exhaustedAnachronSallyportOnlyGroundForces")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                        .build(game));
        MessageHelper.sendMessageToEventChannelWithButtons(
                event,
                TacticalActionOutputService.buildMessageForSingleSystem(game, player, tile),
                ButtonHelperTacticalAction.getButtonsForAllUnitsInSystem(player, game, tile, "Move"));
        ButtonHelper.deleteMessage(event);
    }

    public static Tile getQueensMemoryRetreatTile(Game game, Player player, String retreatFrom, Set<String> positions) {
        if (!retreatFrom.equals(game.getActiveSystem())
                || !MonumentsService.isMonumentReady(game, player, QUEENS_MEMORY)) {
            return null;
        }
        Tile monumentTile = MonumentsService.getMonumentTile(game, player, QUEENS_MEMORY);
        if (monumentTile == null
                || monumentTile.getPosition().equals(retreatFrom)
                || positions.contains(monumentTile.getPosition())) {
            return null;
        }
        return monumentTile;
    }

    public static void resolveQueensMemoryOnRetreat(
            ButtonInteractionEvent event, Game game, Player player, String retreatFrom, String retreatTo) {
        if (!retreatFrom.equals(game.getActiveSystem())
                || !MonumentsService.isMonumentOnBoard(game, player, QUEENS_MEMORY)) {
            return;
        }
        Tile monumentTile = MonumentsService.getMonumentTile(game, player, QUEENS_MEMORY);
        boolean usedQueensMemory = monumentTile != null
                && monumentTile.getPosition().equals(retreatTo)
                && !ButtonHelperModifyUnits.getRetreatPositions(player, game, retreatFrom)
                        .contains(retreatTo);
        if (usedQueensMemory && MonumentsService.exhaustMonument(game, player, QUEENS_MEMORY)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing()
                            + " exhausted _Queen's Memory_ to treat its system as adjacent to the active system.");
        } else if (!usedQueensMemory && MonumentsService.readyMonument(game, player, QUEENS_MEMORY)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), player.getRepresentationNoPing() + " readied _Queen's Memory_.");
        }
    }

    public static boolean canQueueRostrumOfDues(Player player) {
        Game game = player.getGame();
        return MonumentsService.isMonumentReady(game, player, ROSTRUM_OF_DUES)
                && !getRostrumOfDuesOfferPlanets(game, player).isEmpty();
    }

    public static Button getRostrumOfDuesAfterButton() {
        return Buttons.red("queueAfter_monument_" + ROSTRUM_OF_DUES, "Rostrum of Dues", FactionEmojis.arvaxi);
    }

    public static void resolveQueuedMonumentAfter(Game game, Player player, String monumentId) {
        if (!ROSTRUM_OF_DUES.equals(monumentId)) {
            return;
        }
        List<Planet> planets = getRostrumOfDuesOfferPlanets(game, player);
        if (planets.isEmpty() || !MonumentsService.exhaustMonument(game, player, ROSTRUM_OF_DUES)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + " could not use _Rostrum of Dues_: it is exhausted or no other player has a readied planet in or adjacent to its system.");
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Planet planet : planets) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + ROSTRUM_EXHAUST_PLANET + planet.getName(),
                    Helper.getPlanetRepresentation(planet.getName(), game) + " (" + planet.getInfluence() + ")"));
        }
        buttons.add(Buttons.red(player.factionButtonChecker() + ROSTRUM_DONE, "Done Exhausting Planets"));
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(), player.getRepresentationNoPing() + " exhausted _Rostrum of Dues_.");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged()
                        + ", choose the planets to exhaust with _Rostrum of Dues_. You get extra votes equal to their combined influence on this agenda.",
                buttons);
    }

    private static List<Planet> getRostrumOfDuesOfferPlanets(Game game, Player player) {
        if (!game.isFowMode()) return getRostrumOfDuesPlanets(game, player);
        Tile monumentTile = MonumentsService.getMonumentTile(game, player, ROSTRUM_OF_DUES);
        if (monumentTile == null) return List.of();
        List<Planet> planets = new ArrayList<>();
        for (String position :
                Adjacency.of(game, player).forEffects().withSelf().into(monumentTile.getPosition())) {
            Tile tile = game.getTileByPosition(position);
            if (tile == null) continue;
            for (Planet planet : tile.getPlanetUnitHolders()) {
                Player owner = game.getPlayerThatControlsPlanet(planet.getName());
                if (owner != null
                        && owner != player
                        && owner.isRealPlayer()
                        && (owner.getReadiedPlanets().contains(planet.getName())
                                || !FoWHelper.canSeeStatsOfPlayer(game, owner, player))) {
                    planets.add(planet);
                }
            }
        }
        return planets;
    }

    static List<Planet> getRostrumOfDuesPlanets(Game game, Player player) {
        Tile monumentTile = MonumentsService.getMonumentTile(game, player, ROSTRUM_OF_DUES);
        if (monumentTile == null) {
            return List.of();
        }
        List<Planet> planets = new ArrayList<>();
        for (String position :
                Adjacency.of(game, player).forEffects().withSelf().into(monumentTile.getPosition())) {
            Tile tile = game.getTileByPosition(position);
            if (tile == null) {
                continue;
            }
            for (Planet planet : tile.getPlanetUnitHolders()) {
                Player owner = game.getPlayerThatControlsPlanet(planet.getName());
                if (owner != null
                        && owner != player
                        && owner.isRealPlayer()
                        && owner.getReadiedPlanets().contains(planet.getName())) {
                    planets.add(planet);
                }
            }
        }
        return planets;
    }

    @ButtonHandler(ROSTRUM_EXHAUST_PLANET)
    public static void exhaustPlanetForRostrumOfDues(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planetName = buttonID.substring(ROSTRUM_EXHAUST_PLANET.length());
        Planet planet = getRostrumOfDuesPlanets(game, player).stream()
                .filter(candidate -> candidate.getName().equals(planetName))
                .findFirst()
                .orElse(null);
        if (planet == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That planet can no longer be exhausted.");
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        Player owner = game.getPlayerThatControlsPlanet(planetName);
        owner.exhaustPlanet(planetName);
        int votes = getRostrumOfDuesVotes(game, player) + planet.getInfluence();
        game.setStoredValue(ROSTRUM_VOTES + player.getFaction(), String.valueOf(votes));
        String planetRepresentation = Helper.getPlanetRepresentation(planetName, game);
        FoWHelper.notifyPlayerAndAffectedInFog(
                game,
                player,
                Msg.of("homebrew.wftvMonuments.exhaustedWithRostrumOfDuesExtra")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planetRepresentation", planetRepresentation)
                        .with("votes", votes)
                        .build(game),
                owner,
                Msg.of("homebrew.wftvMonuments.exhaustedYourPlanetWithRostrumOf")
                        .withPlayer(owner, PlayerForm.UNFOGGED)
                        .with("foWHelper", FoWHelper.actorOrAnon(game, player, "another player"))
                        .with("planetRepresentation", planetRepresentation)
                        .build(game));
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler(ROSTRUM_DONE)
    public static void finishRostrumOfDues(ButtonInteractionEvent event, Game game, Player player) {
        int votes = getRostrumOfDuesVotes(game, player);
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                Msg.of("homebrew.wftvMonuments.willRostrumDuesButtonOther")
                        .with("count", votes)
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    static int getRostrumOfDuesVotes(Game game, Player player) {
        return NumberUtils.toInt(game.getStoredValue(ROSTRUM_VOTES + player.getFaction()), 0);
    }

    public static List<Button> getRostrumOfDuesVoteButtons(Game game, Player player) {
        int votes = getRostrumOfDuesVotes(game, player);
        if (votes <= 0) {
            return List.of();
        }
        return List.of(Buttons.gray(
                "exhaustForVotes_arvaxiMonument_" + votes,
                "Rostrum of Dues (+" + votes + " votes)",
                FactionEmojis.arvaxi));
    }

    public static void clearRostrumOfDuesVotes(Game game) {
        game.getRealPlayers().forEach(player -> game.removeStoredValue(ROSTRUM_VOTES + player.getFaction()));
    }

    public static void syncVaxelDeepworks(Game game) {
        if (game == null || !game.isMonumentsMode()) {
            return;
        }
        Map<String, String> bonusTokens = new HashMap<>();
        for (Player player : game.getRealPlayers()) {
            Planet planet = MonumentsService.isMonumentOnBoard(game, player, VAXEL_DEEPWORKS)
                    ? getMonumentPlanet(game, player, VAXEL_DEEPWORKS)
                    : null;
            if (planet == null) {
                continue;
            }
            int bonus = Math.min(VAXEL_DEEPWORKS_MAX_BONUS, countStructures(player, planet, true));
            if (bonus > 0) {
                bonusTokens.put(planet.getName(), VAXEL_DEEPWORKS_TOKEN_PREFIX + bonus + ".png");
            }
        }
        for (Planet planet : game.getPlanetsInfo().values()) {
            String wantedToken = bonusTokens.get(planet.getName());
            for (int bonus = 1; bonus <= VAXEL_DEEPWORKS_MAX_BONUS; bonus++) {
                String token = VAXEL_DEEPWORKS_TOKEN_PREFIX + bonus + ".png";
                if (token.equals(wantedToken)) {
                    planet.addToken(token);
                } else {
                    planet.removeToken(token);
                }
            }
        }
    }

    public static boolean isStructure(Player player, UnitKey unitKey) {
        UnitModel unit = player == null ? null : player.getUnitFromUnitKey(unitKey);
        return unit != null && unit.getIsStructure();
    }

    private static int countStructures(Player player, UnitHolder holder, boolean excludeMonuments) {
        int structures = 0;
        for (UnitKey unitKey : holder.getUnitKeysForPlayer(player)) {
            if (excludeMonuments && unitKey.unitType() == UnitType.Monument) {
                continue;
            }
            if (isStructure(player, unitKey)) {
                structures += holder.getUnitCount(unitKey.unitType(), player);
            }
        }
        return structures;
    }

    private static Planet getMonumentPlanet(Game game, Player player, String monumentId) {
        Tile tile = MonumentsService.getMonumentTile(game, player, monumentId);
        if (tile == null) {
            return null;
        }
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> planet.getUnitCount(UnitType.Monument, player) > 0)
                .findFirst()
                .orElse(null);
    }
}
