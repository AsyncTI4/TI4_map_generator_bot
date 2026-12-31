package ti4.discord.interactions.commands.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.helpers.EronousTiles;
import ti4.helpers.RandomHelper;
import ti4.i18n.FracturePositions;
import ti4.message.MessageHelper;
import ti4.model.MapPositionMapper;
import ti4.model.Source.ComponentSource;
import ti4.model.TileModel;
import ti4.service.map.AddTileService;
import ti4.service.map.AddTileService.RandomOption;
import ti4.service.map.TileBoundData;

class AddTileRandom extends GameStateSubcommand {

    public AddTileRandom() {
        super(Constants.ADD_TILE_RANDOM, "Add random tile to map (empty tiles can be duplicates)", true, false);
        addOption(OptionType.STRING, Constants.POSITION, "Tile positions", true, true);
        addOption(OptionType.STRING, Constants.RANDOM_TYPE, "Tile type (B/R/HS/HL/BR)", true, true);
        if (EronousTiles.OFFERED) {
            addOption(OptionType.BOOLEAN, Constants.INCLUDE_ERONOUS_TILES, "Include Eronous tiles");
        }
        addOption(OptionType.BOOLEAN, Constants.DRAW_ONLY, "Only draw, don't add to map");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String positionString =
                FracturePositions.canonical(event.getOption(Constants.POSITION).getAsString());
        String randomType =
                event.getOption(Constants.RANDOM_TYPE).getAsString().trim().toUpperCase();
        boolean drawOnly = event.getOption(Constants.DRAW_ONLY, Boolean.FALSE, OptionMapping::getAsBoolean);

        Game game = getGame();

        if (!RandomOption.isValid(randomType)) {
            MessageHelper.replyToMessage(event, "Invalid type: " + randomType);
            return;
        }
        RandomOption randomOption = RandomOption.valueOf(randomType);

        List<String> positions = new ArrayList<>();
        StringTokenizer positionTokenizer = new StringTokenizer(positionString, ",");
        while (positionTokenizer.hasMoreTokens()) {
            String position = positionTokenizer.nextToken().trim();
            if (!MapPositionMapper.isTilePositionValid(getGame(), position)) {
                MessageHelper.replyToMessage(event, "Invalid position: " + position);
                return;
            }
            positions.add(position);
        }

        Set<ComponentSource> sources = AddTileService.getSources(event, game);

        List<String> drawnTiles = new ArrayList<>();
        StringBuilder msg = new StringBuilder();
        for (String position : positions) {
            Set<TileModel> existingTileModels =
                    game.getTileMap().values().stream().map(Tile::getTileModel).collect(Collectors.toSet());

            List<TileModel> availableTiles =
                    AddTileService.availableTiles(sources, randomOption, existingTileModels, drawnTiles);
            if (availableTiles.isEmpty()) {
                msg.append("No available tiles found.");
                break;
            }
            Collections.shuffle(availableTiles, RandomHelper.current());
            TileModel randomTile = availableTiles.getFirst();
            drawnTiles.add(randomTile.getId());
            if (!drawOnly) {
                TileBoundData.clear(getGame(), position);
                AddTileService.addTile(getGame(), new Tile(randomTile.getId(), position));
            }

            msg.append(drawOnly ? "Drew " : "Added ")
                    .append(randomTile.getEmbedTitle())
                    .append(" to ")
                    .append(position)
                    .append(" from ")
                    .append(availableTiles.size())
                    .append(" options.\n");
        }

        MessageHelper.sendMessageToChannel(event.getChannel(), msg.toString());

        if (!drawOnly) game.rebuildTilePositionAutoCompleteList();
    }
}
