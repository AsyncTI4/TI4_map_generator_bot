package ti4.discord.interactions.commands.uncategorized;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateCommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.CheckDistanceHelper;
import ti4.helpers.Constants;
import ti4.helpers.DisplayType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.image.map.MapRenderPipeline;
import ti4.message.MessageHelper;
import ti4.model.TileHelper;

public class ShowDistancesCommand extends GameStateCommand {

    public ShowDistancesCommand() {
        super(false, true);
    }

    @Override
    public String getName() {
        return Constants.SHOW_DISTANCES;
    }

    @Override
    public String getDescription() {
        return "Shows map with distances to each tile from specified tile";
    }

    @Override
    public List<OptionData> getOptions() {
        List<OptionData> options = new ArrayList<>();
        options.add(new OptionData(OptionType.STRING, Constants.TILE_NAME, "System/Tile name", true, true));
        options.add(new OptionData(OptionType.INTEGER, Constants.MAX_DISTANCE, "Max distance to check")
                .setRequiredRange(0, 30));
        options.add(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or color", false, true));
        return options;
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        OptionMapping tileOption = event.getOption(Constants.TILE_NAME);
        if (tileOption == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(Msg.of("common.showDistancesCommand.specifyTile"), Lang.of(event, null), null));
            return;
        }
        Game game = getGame();
        Player player = getPlayer();
        String tileID = tileOption.getAsString().toLowerCase();
        Tile tile = TileHelper.getTile(event, tileID, game);
        if (tile == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.checkDistance.couldNotResolveTileidTile")
                                            .with("tileID", String.valueOf(tileID)),
                                    Lang.of(game),
                                    game));
            return;
        }

        int maxDistance = event.getOption(Constants.MAX_DISTANCE, 10, OptionMapping::getAsInt);
        game.setTileDistances(
                CheckDistanceHelper.getTileDistances(game, player, tile.getPosition(), maxDistance, true));

        MapRenderPipeline.queue(
                game,
                event,
                DisplayType.map,
                fileUpload -> MessageHelper.sendFileUploadToChannel(event.getMessageChannel(), fileUpload));
    }
}
