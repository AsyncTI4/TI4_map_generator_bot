package ti4.service.statistics;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.UnitHolder;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

@UtilityClass
public class StellarConverterStatisticsService {

    public void queueReply(SlashCommandInteractionEvent event) {
        StatisticsPipeline.queue(event, () -> getStellarConverterStatistics(event));
    }

    private void getStellarConverterStatistics(SlashCommandInteractionEvent event) {
        String text = getStellarConverts();
        MessageHelper.sendMessageToThread(
                event.getChannel(),
                Msg.of("common.stellarConverterStatistics.stellarConverterRecord"),
                Lang.of(event, null),
                text);
    }

    private String getStellarConverts() {
        Map<String, Integer> numberConverts = new HashMap<>();
        AtomicInteger count = new AtomicInteger();

        ConsumeGameUtility.consumeAllGames(
                game -> getStellarConverterInfo(game, count, numberConverts), ExecutionLockType.READ);

        Comparator<Map.Entry<String, Integer>> comparator =
                (p1, p2) -> (-1) * p1.getValue().compareTo(p2.getValue());

        int index = 1;
        int width = (int) Math.round(Math.ceil(Math.log10(count.get() + 1)));
        Map<String, String> planetRepresentations = Mapper.getPlanetRepresentations();
        StringBuilder output = new StringBuilder("## _Stellar Converter_ Statistics\n");
        for (Map.Entry<String, Integer> planetStats :
                numberConverts.entrySet().stream().sorted(comparator).toList()) {
            String planetName = planetRepresentations.get(planetStats.getKey());
            output.append("`(")
                    .append(Helper.leftpad(String.valueOf(index), width))
                    .append(")` ");
            output.append(planetName).append(": ").append(planetStats.getValue());
            output.append('\n');
            index++;
        }

        return output.toString();
    }

    private void getStellarConverterInfo(Game game, AtomicInteger count, Map<String, Integer> numberConverts) {
        List<String> worldsThisGame = game.getTileMap().values().stream()
                .flatMap(tile -> tile.getPlanetUnitHolders().stream()) // planets
                .filter(uh -> uh.getTokenList().contains(Constants.WORLD_DESTROYED_PNG))
                .map(UnitHolder::getName)
                .toList();

        if (worldsThisGame.size() != 1) {
            return;
        }
        count.incrementAndGet();
        String planet = worldsThisGame.getFirst();
        if (numberConverts.containsKey(planet)) {
            numberConverts.put(planet, numberConverts.get(planet) + 1);
        } else {
            numberConverts.put(planet, 1);
        }
    }
}
