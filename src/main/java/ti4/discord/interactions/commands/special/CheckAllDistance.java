package ti4.discord.interactions.commands.special;

import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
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
import ti4.helpers.FoWHelper;
import ti4.message.MessageHelper;

class CheckAllDistance extends GameStateSubcommand {

    public CheckAllDistance() {
        super(Constants.CHECK_ALL_DISTANCE, "Check All Distance", false, true);
        addOptions(new OptionData(OptionType.INTEGER, Constants.MAX_DISTANCE, "Max distance to check")
                .setRequiredRange(0, 30));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        if (!FoWHelper.canSeeWholeMap(game, event)) {
            MessageHelper.replyToMessage(
                    event, "In fog of war games, only the GM may use this command, and only in the GM room.");
            return;
        }

        int maxDistance = event.getOption(Constants.MAX_DISTANCE, 10, OptionMapping::getAsInt);

        List<String> data = new ArrayList<>();
        StringBuilder sb = new StringBuilder("Distances");
        List<String> positions = game.getTileMap().values().stream() // .filter(t -> t.getHyperlaneData(0) == null)
                .map(Tile::getPosition)
                .sorted()
                .toList();
        for (String pos : positions) {
            sb.append(",").append(pos);
        }
        data.add(sb.toString());

        Player player = getPlayer();
        for (String pos : positions) {
            Map<String, Integer> distances = CheckDistanceHelper.getTileDistances(game, player, pos, maxDistance, true);
            String row = distances.entrySet().stream()
                    .filter(dist -> positions.contains(dist.getKey()))
                    .sorted(Entry.comparingByKey())
                    .map(entry -> entry.getValue() == null ? "99" : Integer.toString(entry.getValue()))
                    .reduce(pos, (a, b) -> a + "," + b);
            data.add(row);
        }

        File csv = new File("distances.csv");
        try (PrintWriter pw = new PrintWriter(csv, StandardCharsets.UTF_8)) {
            for (String s : data) {
                pw.print(s);
                pw.println();
            }
            MessageHelper.sendFileToChannel(event.getChannel(), csv);
        } catch (Exception e) {
            MessageHelper.sendMessageToEventChannel(event, "Something broke. Ping jazz");
        }
    }
}
