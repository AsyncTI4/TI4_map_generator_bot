package ti4.service.agenda;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.model.UnitModel;
import ti4.service.emoji.MiscEmojis;

@UtilityClass
public class AgendaRevealNotesService {

    private static final String NOTE = "-# ";
    private static final int ARMS_REDUCTION_DREADNOUGHTS_KEPT = 2;
    private static final int ARMS_REDUCTION_CRUISERS_KEPT = 4;
    private static final int FLEET_REGULATIONS_LIMIT = 4;
    private static final int STANDARDIZATION_TOKENS = 3 + 3 + 2;
    private static final Set<String> WAR_SUN_TECHS = Set.of("ws", "pws2", "dsrohdws");

    private static final Map<String, Function<Game, List<String>>> NOTES_BY_AGENDA = Map.ofEntries(
            Map.entry("wormhole_research", AgendaRevealNotesService::wormholeResearchNotes),
            Map.entry("arms_reduction", AgendaRevealNotesService::armsReductionNotes),
            Map.entry("plowshares", AgendaRevealNotesService::plowsharesNotes),
            Map.entry("defense_act", AgendaRevealNotesService::defenseActNotes),
            Map.entry("travel_ban", AgendaRevealNotesService::travelBanNotes),
            Map.entry("wormhole_recon", AgendaRevealNotesService::wormholeReconNotes),
            Map.entry("rearmament", AgendaRevealNotesService::rearmamentNotes),
            Map.entry("regulations", AgendaRevealNotesService::fleetRegulationsNotes),
            Map.entry("standardization", AgendaRevealNotesService::standardizationNotes),
            Map.entry("sanctions", AgendaRevealNotesService::sanctionsNotes),
            Map.entry("schematics", AgendaRevealNotesService::schematicsNotes),
            Map.entry("economic_equality", AgendaRevealNotesService::economicEqualityNotes));

    public static String buildNotes(Game game, String agendaId) {
        if (game.isFowMode()) return "";
        Function<Game, List<String>> builder = NOTES_BY_AGENDA.get(agendaId);
        if (builder == null) return "";
        return builder.apply(game).stream().map(line -> NOTE + line).collect(Collectors.joining("\n"));
    }

    private static List<String> wormholeResearchNotes(Game game) {
        List<String> destroyed = new ArrayList<>();
        List<String> researchOnly = new ArrayList<>();
        for (Tile tile : sortedTiles(game)) {
            if (!FoWHelper.doesTileHaveWHs(game, tile.getPosition())) continue;
            Map<Player, Float> shipCostByPlayer = shipCostByPlayer(game, tile);
            if (shipCostByPlayer.isEmpty()) continue;
            if (FoWHelper.doesTileHaveAlphaOrBeta(game, tile.getPosition())) {
                destroyed.add(tile.getPosition() + ": " + describeLosses(shipCostByPlayer));
            } else {
                researchOnly.add(tile.getPosition() + ": " + describeFactions(shipCostByPlayer.keySet()));
            }
        }

        List<String> lines = new ArrayList<>();
        if (destroyed.isEmpty()) {
            lines.add(note(game, "agenda.revealNotes.wormholeResearch.noShips"));
        } else {
            lines.add(Msg.of("agenda.revealNotes.wormholeResearch.destroyed")
                    .with("resources", Arg.emoji(MiscEmojis.resources))
                    .build(game));
            lines.addAll(destroyed);
        }
        if (!researchOnly.isEmpty()) {
            lines.add(listNote(game, "agenda.revealNotes.wormholeResearch.researchOnly", researchOnly));
        }
        lines.add(listNote(game, "agenda.revealNotes.commandTokens", commandTokenLayout(game)));
        return lines;
    }

    private static List<String> armsReductionNotes(Game game) {
        List<String> losses = new ArrayList<>();
        List<String> exhausted = new ArrayList<>();
        for (Player player : game.getRealPlayers()) {
            String shipsLost = armsReductionShipsLost(game, player);
            if (!shipsLost.isEmpty()) losses.add(player.getFactionEmoji() + " " + shipsLost);
            String techSkipValue = techSkipPlanetValue(game, player);
            if (!techSkipValue.isEmpty()) exhausted.add(player.getFactionEmoji() + " " + techSkipValue);
        }
        return List.of(
                listNote(game, "agenda.revealNotes.armsReduction.losses", losses),
                listMsg("agenda.revealNotes.armsReduction.exhausted", exhausted)
                        .with("resources", Arg.emoji(MiscEmojis.resources))
                        .with("influence", Arg.emoji(MiscEmojis.influence))
                        .build(game));
    }

    private static String armsReductionShipsLost(Game game, Player player) {
        int dreadnoughts = ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "dreadnought", false)
                - ARMS_REDUCTION_DREADNOUGHTS_KEPT;
        int cruisers =
                ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "cruiser", false) - ARMS_REDUCTION_CRUISERS_KEPT;
        if (dreadnoughts <= 0 && cruisers <= 0) return "";
        return Msg.of("agenda.revealNotes.armsReduction.ships")
                .with("dreadnoughts", Math.max(dreadnoughts, 0))
                .with("both", dreadnoughts > 0 && cruisers > 0 ? "yes" : "no")
                .with("cruisers", Math.max(cruisers, 0))
                .build(game);
    }

    private static String techSkipPlanetValue(Game game, Player player) {
        int resources = 0;
        int influence = 0;
        for (String planetName : player.getPlanets()) {
            if (planetName.contains("custodia") || planetName.contains("ghoti")) continue;
            if (!ButtonHelper.isPlanetTechSkip(planetName, game)) continue;
            Planet planet = game.getPlanetsInfo().get(planetName);
            if (planet == null) continue;
            resources += planet.getResources();
            influence += planet.getInfluence();
        }
        if (resources == 0 && influence == 0) return "";
        return resources + "/" + influence;
    }

    private static List<String> plowsharesNotes(Game game) {
        List<String> destroyed = new ArrayList<>();
        List<String> placed = new ArrayList<>();
        for (Player player : game.getRealPlayers()) {
            int infantryLost = plowsharesInfantryLost(game, player);
            if (infantryLost > 0) {
                destroyed.add(player.getFactionEmoji() + " " + infantryLost);
            }
            int planets = planetsThatCanReceiveInfantry(game, player);
            if (planets > 0) placed.add(player.getFactionEmoji() + " " + planets);
        }
        return List.of(
                listNote(game, "agenda.revealNotes.plowshares.destroyed", destroyed),
                listNote(game, "agenda.revealNotes.plowshares.placed", placed));
    }

    private static int plowsharesInfantryLost(Game game, Player player) {
        int lost = 0;
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder holder : tile.getUnitHolders().values()) {
                if (!player.getPlanets().contains(holder.getName())) continue;
                lost += (holder.getUnitCount(UnitType.Infantry, player) + 1) / 2;
            }
        }
        return lost;
    }

    private static int planetsThatCanReceiveInfantry(Game game, Player player) {
        List<String> planets = player.getPlanetsAllianceMode();
        int count = 0;
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder holder : tile.getPlanetUnitHolders()) {
                if (planets.contains(holder.getName()) && canReceiveInfantry(holder)) count++;
            }
        }
        return count;
    }

    private static boolean canReceiveInfantry(UnitHolder planet) {
        return planet.getTokenList().stream()
                .noneMatch(token -> token.contains("dmz")
                        || token.contains(Constants.WORLD_DESTROYED)
                        || token.contains("arcane_shield"));
    }

    private static List<String> defenseActNotes(Game game) {
        List<Player> withPds = game.getRealPlayers().stream()
                .filter(player -> ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "pds", false) > 0)
                .toList();
        return List.of(listNote(
                game,
                "agenda.revealNotes.defenseAct.losses",
                withPds.isEmpty() ? List.of() : List.of(describeFactions(withPds))));
    }

    private static List<String> travelBanNotes(Game game) {
        Set<String> wormholesAndAdjacent = new TreeSet<>(AgendaRevealNotesService::comparePositions);
        Adjacency adjacency = Adjacency.of(game).forEffects();
        for (Tile tile : ButtonHelper.getAllWormholeTiles(game)) {
            wormholesAndAdjacent.add(tile.getPosition());
            wormholesAndAdjacent.addAll(adjacency.into(tile.getPosition()));
        }
        List<String> systems = new ArrayList<>();
        for (String position : wormholesAndAdjacent) {
            Tile tile = game.getTileByPosition(position);
            if (tile == null) continue;
            String pdsLost = describeCounts(game.getRealPlayersNNeutral(), player -> pdsCount(tile, player));
            if (!pdsLost.isEmpty()) systems.add(position + ": " + pdsLost);
        }
        List<String> lines = new ArrayList<>();
        if (systems.isEmpty()) {
            lines.add(note(game, "agenda.revealNotes.travelBan.noPds"));
        } else {
            lines.add(note(game, "agenda.revealNotes.travelBan.destroyed"));
            lines.addAll(systems);
        }
        return lines;
    }

    private static int pdsCount(Tile tile, Player player) {
        return tile.getUnitHolders().values().stream()
                .mapToInt(holder -> holder.getUnitCount(UnitType.Pds, player))
                .sum();
    }

    private static List<String> wormholeReconNotes(Game game) {
        List<String> placements = new ArrayList<>();
        List<Tile> wormholeTiles = ButtonHelper.getAllWormholeTiles(game).stream()
                .sorted((a, b) -> comparePositions(a.getPosition(), b.getPosition()))
                .toList();
        for (Player player : game.getRealPlayers()) {
            List<String> positions = wormholeTiles.stream()
                    .filter(tile -> FoWHelper.playerHasShipsInSystem(player, tile))
                    .map(Tile::getPosition)
                    .toList();
            if (positions.isEmpty()) continue;
            placements.add(
                    player.getFactionEmoji() + " " + positions.size() + " (" + String.join(", ", positions) + ")");
        }
        return List.of(listNote(game, "agenda.revealNotes.wormholeRecon.placed", placements));
    }

    private static List<String> rearmamentNotes(Game game) {
        return List.of(listNote(
                game,
                "agenda.revealNotes.rearmament.mechs",
                describeAll(game, player -> ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech", false))));
    }

    private static List<String> fleetRegulationsNotes(Game game) {
        String fleets = game.getRealPlayers().stream()
                .map(player -> {
                    int fleet = player.getFleetCC();
                    int over = Math.max(fleet - FLEET_REGULATIONS_LIMIT, 0);
                    return Msg.of("agenda.revealNotes.regulations.fleet")
                            .with("player", Arg.raw(player.getFactionEmoji()))
                            .with("fleet", fleet)
                            .with("exceeds", over > 0 ? "yes" : "no")
                            .with("over", over)
                            .build(game);
                })
                .collect(Collectors.joining(", "));
        return List.of(listNote(game, "agenda.revealNotes.regulations.fleets", fleets));
    }

    private static List<String> standardizationNotes(Game game) {
        String changes = game.getRealPlayers().stream()
                .map(player ->
                        player.getFactionEmoji() + " " + signed(STANDARDIZATION_TOKENS - totalCommandTokens(player)))
                .collect(Collectors.joining(", "));
        return List.of(listNote(game, "agenda.revealNotes.standardization.changes", changes));
    }

    private static int totalCommandTokens(Player player) {
        return player.getTacticalCC() + player.getFleetCC() + player.getStrategicCC();
    }

    private static String signed(int value) {
        return value > 0 ? "+" + value : String.valueOf(value);
    }

    private static List<String> sanctionsNotes(Game game) {
        String losses = game.getRealPlayers().stream()
                .map(player -> player.getFactionEmoji() + " " + sanctionsForLoss(game, player) + "/"
                        + sanctionsAgainstLoss(player))
                .collect(Collectors.joining(", "));
        return List.of(listNote(game, "agenda.revealNotes.sanctions.losses", losses));
    }

    private static int sanctionsForLoss(Game game, Player player) {
        return Math.max(player.getAcCount() - ButtonHelper.getACLimitUnderSanctions(game, player), 0);
    }

    private static int sanctionsAgainstLoss(Player player) {
        if (ButtonHelper.areActionCardsImmuneToLaws(player)) return 0;
        return Math.min(player.getAcCount(), 1);
    }

    private static List<String> schematicsNotes(Game game) {
        List<String> owners = game.getRealPlayers().stream()
                .filter(AgendaRevealNotesService::ownsWarSunTech)
                .map(player -> Msg.of("agenda.revealNotes.schematics.owner")
                        .with("player", Arg.raw(player.getFactionEmoji()))
                        .with("count", player.getAcCount())
                        .build(game))
                .toList();
        return List.of(listNote(game, "agenda.revealNotes.schematics.owners", owners));
    }

    private static boolean ownsWarSunTech(Player player) {
        return player.getTechs().stream().anyMatch(WAR_SUN_TECHS::contains);
    }

    private static List<String> economicEqualityNotes(Game game) {
        return List.of(
                listNote(game, "agenda.revealNotes.economicEquality.tradeGoods", describeAll(game, Player::getTg)));
    }

    private static String note(Game game, String key) {
        return Msg.of(key).build(game);
    }

    private static String listNote(Game game, String key, String list) {
        return Msg.of(key).with("list", Arg.raw(list)).build(game);
    }

    private static String listNote(Game game, String key, List<String> entries) {
        return listMsg(key, entries).build(game);
    }

    private static Msg listMsg(String key, List<String> entries) {
        return Msg.of(key)
                .with("empty", entries.isEmpty() ? "yes" : "no")
                .with("list", Arg.raw(String.join(", ", entries)));
    }

    private static String describeAll(Game game, ToIntFunction<Player> value) {
        return game.getRealPlayers().stream()
                .map(player -> player.getFactionEmoji() + " " + value.applyAsInt(player))
                .collect(Collectors.joining(", "));
    }

    private static String describeCounts(List<Player> players, ToIntFunction<Player> value) {
        return players.stream()
                .filter(player -> value.applyAsInt(player) > 0)
                .map(player -> player.getFactionEmoji() + " " + value.applyAsInt(player))
                .collect(Collectors.joining(", "));
    }

    private static List<Tile> sortedTiles(Game game) {
        return game.getTileMap().values().stream()
                .sorted((a, b) -> comparePositions(a.getPosition(), b.getPosition()))
                .toList();
    }

    private static int comparePositions(String a, String b) {
        boolean aNumeric = a.chars().allMatch(Character::isDigit);
        boolean bNumeric = b.chars().allMatch(Character::isDigit);
        if (aNumeric && bNumeric) return Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
        if (aNumeric != bNumeric) return aNumeric ? -1 : 1;
        return a.compareTo(b);
    }

    private static Map<Player, Float> shipCostByPlayer(Game game, Tile tile) {
        Map<Player, Float> costByPlayer = new LinkedHashMap<>();
        UnitHolder space = tile.getUnitHolders().get(Constants.SPACE);
        if (space == null) return costByPlayer;
        for (UnitKey key : space.getUnitKeys()) {
            game.getPlayerByUnitKey(key).ifPresent(owner -> {
                UnitModel unit = owner.getUnitFromUnitKey(key);
                if (unit == null || !unit.getIsShip()) return;
                float cost = Math.max(unit.getCost(), 0) * space.getUnitCount(key);
                costByPlayer.merge(owner, cost, Float::sum);
            });
        }
        return costByPlayer;
    }

    private static String describeLosses(Map<Player, Float> shipCostByPlayer) {
        return shipCostByPlayer.entrySet().stream()
                .map(entry -> entry.getKey().getFactionEmoji() + " " + formatCost(entry.getValue()))
                .collect(Collectors.joining(", "));
    }

    private static String describeFactions(Collection<Player> players) {
        return players.stream().map(Player::getFactionEmoji).collect(Collectors.joining(" "));
    }

    private static String formatCost(float cost) {
        if (cost == Math.floor(cost)) return String.valueOf((int) cost);
        return String.valueOf(cost);
    }

    private static String commandTokenLayout(Game game) {
        return game.getRealPlayers().stream()
                .map(player -> player.getFactionEmoji() + " " + player.getCCRepresentation())
                .collect(Collectors.joining(", "));
    }
}
