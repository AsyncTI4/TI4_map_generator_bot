package ti4.discord.interactions.commands.special;

import java.util.Map;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.CheckDistanceHelper;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.TileHelper;

class CheckDistance extends GameStateSubcommand {

    public CheckDistance() {
        super(Constants.CHECK_DISTANCE, "Check Distance", false, true);
        addOptions(new OptionData(OptionType.STRING, Constants.TILE_NAME, "System/Tile name")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.INTEGER, Constants.MAX_DISTANCE, "Max distance to check")
                .setRequiredRange(0, 30));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();

        String tileID = event.getOption(Constants.TILE_NAME).getAsString().toLowerCase();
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

        Player player = getPlayer();
        int maxDistance = event.getOption(Constants.MAX_DISTANCE, 8, OptionMapping::getAsInt);
        Map<String, Integer> distances =
                CheckDistanceHelper.getTileDistances(game, player, tile.getPosition(), maxDistance, true);

        MessageHelper.sendMessageToEventChannel(
                event,
                distances.entrySet().stream()
                        .map(entry -> entry.getKey() + ": " + entry.getValue())
                        .sorted()
                        .reduce("Distances: \n", (a, b) -> a + "\n" + b));
    }
}
