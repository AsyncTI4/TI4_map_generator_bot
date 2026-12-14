package ti4.discord.interactions.commands.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.map.OneWayAdjacencyHintService;

class AddCustomAdjacentTile extends GameStateSubcommand {

    public AddCustomAdjacentTile() {
        super(Constants.ADD_CUSTOM_ADJACENT_TILES, "Add Custom Adjacent Tiles.", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.PRIMARY_TILE, "Primary Tile").setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.ADJACENT_TILES, "Adjacent Tiles").setRequired(true));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.TWO_WAY,
                "Also link the adjacent tiles back to the primary (default: primary reaches them only)"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String primaryTile =
                event.getOption(Constants.PRIMARY_TILE).getAsString().toLowerCase();
        String adjacentTiles =
                event.getOption(Constants.ADJACENT_TILES).getAsString().toLowerCase();
        if (primaryTile.isBlank() || adjacentTiles.isBlank()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.addCustomAdjacentTile.badDataTryAgainExample"),
                                    Lang.of(getGame()),
                                    getGame()));
            return;
        }

        List<String> tiles = Helper.getListFromCSV(adjacentTiles);
        Game game = getGame();

        List<String> customTiles =
                new ArrayList<>(game.getCustomAdjacentTiles().getOrDefault(primaryTile, Collections.emptyList()));
        for (String tile : tiles) {
            if (!customTiles.contains(tile)) {
                customTiles.add(tile);
            }
        }
        game.addCustomAdjacentTiles(primaryTile, customTiles);
        OptionMapping twoWayOption = event.getOption(Constants.TWO_WAY);
        if (twoWayOption == null || !twoWayOption.getAsBoolean()) {
            OneWayAdjacencyHintService.hintOnce(game, event.getChannel());
        } else {
            for (String tile : tiles) {
                List<String> customReverseTiles =
                        new ArrayList<>(game.getCustomAdjacentTiles().getOrDefault(tile, Collections.emptyList()));
                if (!customReverseTiles.contains(primaryTile)) {
                    customReverseTiles.add(primaryTile);
                    game.addCustomAdjacentTiles(tile, customReverseTiles);
                }
            }
        }
    }
}
