package ti4.service.statistics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.discord.interactions.commands.statistics.GameStatisticsFilterer;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;

@UtilityClass
public class FactionRecordOfTechService {

    public void queueReply(SlashCommandInteractionEvent event) {
        StatisticsPipeline.queue(event, () -> getFactionRecordOfTech(event));
    }

    private void getFactionRecordOfTech(SlashCommandInteractionEvent event) {
        String text = getTechResearched(event);
        MessageHelper.sendMessageToThread(
                event.getChannel(),
                Msg.of("common.factionRecordOfTech.technologyAcquisitionRecord"),
                Lang.of(event, null),
                text);
    }

    private String getTechResearched(SlashCommandInteractionEvent event) {
        String faction = event.getOption(Constants.FACTION, "", OptionMapping::getAsString);
        FactionModel factionModel = Mapper.getFaction(faction);
        if (factionModel == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.factionRecordOfStrategyCardPick.noFactionKnownAs")
                                            .with("faction", String.valueOf(faction)),
                                    Lang.of(event, null),
                                    null));
            return "UNKNOWN FACTION";
        }
        Map<String, Integer> techsResearched = new HashMap<>();
        AtomicInteger gamesThatHadThem = new AtomicInteger();

        ConsumeGameUtility.consumeAllGames(
                GameStatisticsFilterer.getGamesFilter(event),
                game -> getFactionRecordOfTech(game, techsResearched, gamesThatHadThem, faction, factionModel),
                ExecutionLockType.READ);

        StringBuilder sb = new StringBuilder();

        sb.append("## __**Technologies Researched By ")
                .append(factionModel.getFactionName())
                .append(" (From ")
                .append(gamesThatHadThem)
                .append(" Games)**__\n");

        boolean sortOrderAscending = event.getOption("ascending", Boolean.FALSE, OptionMapping::getAsBoolean);
        Comparator<Map.Entry<String, Integer>> comparator = (o1, o2) -> {
            int o1total = o1.getValue();
            int o2total = o2.getValue();
            return sortOrderAscending ? Integer.compare(o1total, o2total) : -Integer.compare(o1total, o2total);
        };

        AtomicInteger index = new AtomicInteger(1);

        techsResearched.entrySet().stream().sorted(comparator).forEach(techResearched -> {
            sb.append('`')
                    .append(Helper.leftpad(String.valueOf(index.get()), 3))
                    .append(". ");
            sb.append("` ").append(techResearched.getKey());
            sb.append(": ").append(techResearched.getValue());
            sb.append('\n');
            index.getAndIncrement();
        });

        return sb.toString();
    }

    private void getFactionRecordOfTech(
            Game game,
            Map<String, Integer> techsResearched,
            AtomicInteger gamesThatHadThem,
            String faction,
            FactionModel factionModel) {
        for (Player player : game.getRealPlayers()) {
            if (!player.getFaction().equalsIgnoreCase(faction)) {
                continue;
            }
            gamesThatHadThem.getAndIncrement();
            for (String tech : player.getTechs()) {
                List<String> startingTech = new ArrayList<>();
                if (factionModel.getStartingTech() != null) {
                    startingTech = factionModel.getStartingTech();
                }
                if (startingTech != null && !startingTech.contains(tech)) {
                    var techModel = Mapper.getTech(tech);
                    if (techModel == null) {
                        continue;
                    }
                    String techName = techModel.getName();
                    if (techsResearched.containsKey(techName)) {
                        techsResearched.put(techName, techsResearched.get(techName) + 1);
                    } else {
                        techsResearched.put(techName, 1);
                    }
                }
            }
        }
    }
}
