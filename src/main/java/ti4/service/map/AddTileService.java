package ti4.service.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Constants;
import ti4.helpers.EronousTiles;
import ti4.helpers.RandomHelper;
import ti4.model.Source.ComponentSource;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.model.TileModel.TileBack;

@UtilityClass
public class AddTileService {

    public static void addTile(Game game, Tile tile) {
        game.removeTile(tile.getPosition()); // remove old tile first to clean up associated planet ownership
        game.setTile(tile);
        if (!CustomHyperlaneService.isCustomHyperlaneTile(tile)) HyperlanePortals.remove(game, tile.getPosition());
        addCustodianToken(tile, game);
    }

    public static void addCustodianToken(Tile tile, Game game) {
        if (!tile.isMecatol(game) || game.isLiberationC4Mode()) {
            return;
        }
        Map<String, UnitHolder> unitHolders = tile.getUnitHolders();
        for (String mecatol : game.mecatols()) {
            UnitHolder unitHolder = unitHolders.get(mecatol);
            if (unitHolder instanceof Planet && mecatol.equals(unitHolder.getName())) {
                unitHolder.addToken(Constants.CUSTODIAN_TOKEN_PNG);
            }
        }
    }

    public static Set<ComponentSource> getSources(SlashCommandInteractionEvent event, Game game) {
        return getSources(
                game, event.getOption(Constants.INCLUDE_ERONOUS_TILES, Boolean.FALSE, OptionMapping::getAsBoolean));
    }

    // This should be changed to support multiple sources and not just Eronous
    public static Set<ComponentSource> getSources(Game game, boolean eronousTiles) {
        Set<ComponentSource> sources = EnumSet.noneOf(ComponentSource.class);
        sources.add(ComponentSource.base);
        sources.add(ComponentSource.codex1);
        sources.add(ComponentSource.codex2);
        sources.add(ComponentSource.codex3);
        sources.add(ComponentSource.codex4);
        sources.add(ComponentSource.pok);
        if (game.isDiscordantStarsMode()) {
            sources.add(ComponentSource.ds);
        }
        if (game.isUnchartedSpaceStuff()) {
            sources.add(ComponentSource.uncharted_space);
        }
        if (game.isLostLegaciesTiles()) {
            sources.add(ComponentSource.theodisi);
        }
        if (EronousTiles.OFFERED && eronousTiles) {
            sources.add(ComponentSource.eronous);
        }
        return sources;
    }

    public static List<TileModel> availableTiles(
            Set<ComponentSource> sources,
            RandomOption type,
            Set<TileModel> existingTileModels,
            List<String> drawnTiles) {
        List<TileModel> availableTiles = new ArrayList<>();
        switch (type) {
            case BR:
                List<Supplier<List<TileModel>>> tileFinders = new ArrayList<>(List.of(
                        () -> findBlueTiles(sources, existingTileModels, drawnTiles),
                        () -> findRedTiles(sources, existingTileModels, drawnTiles)));

                Collections.shuffle(tileFinders, RandomHelper.current());

                for (Supplier<List<TileModel>> tileFinder : tileFinders) {
                    availableTiles = tileFinder.get();
                    if (!availableTiles.isEmpty()) {
                        break;
                    }
                }
                break;
            case B:
                availableTiles = findBlueTiles(sources, existingTileModels, drawnTiles);
                break;
            case R:
                availableTiles = findRedTiles(sources, existingTileModels, drawnTiles);
                break;
            case HS:
                availableTiles = TileHelper.getAllTileModels().stream()
                        .filter(tileModel -> tileModel.getTileBack() == TileBack.GREEN)
                        .filter(tileModel -> sources.contains(tileModel.getSource()))
                        .filter(AddTileService::isSelectedTileSource)
                        .filter(tileModel -> !existingTileModels.contains(tileModel))
                        .filter(tileModel -> !drawnTiles.contains(tileModel.getId()))
                        .filter(tileModel -> new Tile(tileModel.getId(), "none").isHomeSystem())
                        .collect(Collectors.toList());
                break;
            case HL:
                availableTiles = TileHelper.getAllTileModels().stream()
                        .filter(TileModel::isHyperlane)
                        .collect(Collectors.toList());
                break;
        }
        return availableTiles;
    }

    private static List<TileModel> findBlueTiles(
            Set<ComponentSource> sources, Set<TileModel> existingTileModels, List<String> drawnTiles) {
        return TileHelper.getAllTileModels().stream()
                .filter(tileModel -> tileModel.getTileBack() == TileBack.BLUE)
                .filter(tileModel -> sources.contains(tileModel.getSource()))
                .filter(AddTileService::isSelectedTileSource)
                .filter(tileModel -> !existingTileModels.contains(tileModel))
                .filter(tileModel -> !drawnTiles.contains(tileModel.getId()))
                .collect(Collectors.toList());
    }

    private static List<TileModel> findRedTiles(
            Set<ComponentSource> sources, Set<TileModel> existingTileModels, List<String> drawnTiles) {
        return TileHelper.getAllTileModels().stream()
                .filter(tileModel -> tileModel.getTileBack() == TileBack.RED)
                .filter(tileModel -> sources.contains(tileModel.getSource()))
                .filter(AddTileService::isSelectedTileSource)
                // Allow duplicate tiles if they are empty
                .filter(tileModel -> tileModel.isEmpty()
                        || (!existingTileModels.contains(tileModel) && !drawnTiles.contains(tileModel.getId())))
                .collect(Collectors.toList());
    }

    private static boolean isSelectedTileSource(TileModel tileModel) {
        return tileModel.getSource() != ComponentSource.theodisi || TileHelper.isLostLegaciesTile(tileModel);
    }

    public enum RandomOption {
        B("Blue tile"),
        R("Red tile"),
        HS("Home System"),
        HL("Hyperlane"),
        BR("50/50 for Blue/Red tile");

        private final String description;

        RandomOption(String description) {
            this.description = description;
        }

        public String getAutoCompleteName() {
            return this + ": " + description;
        }

        public boolean search(String searchString) {
            return toString().toLowerCase().contains(searchString)
                    || description.toLowerCase().contains(searchString);
        }

        public static boolean isValid(String value) {
            return EnumSet.allOf(RandomOption.class).stream().anyMatch(r -> value.equals(r.name()));
        }
    }
}
