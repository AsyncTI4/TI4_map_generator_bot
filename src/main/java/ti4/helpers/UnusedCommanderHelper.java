package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.model.FactionModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;

@UtilityClass
public class UnusedCommanderHelper {

    public static String getUnusedCommander(Game game) {
        return getUnusedCommander(game, Set.of());
    }

    public static String getUnusedCommander(Game game, Set<String> excludedCommanders) {
        List<String> commanders = new ArrayList<>();
        List<FactionModel> allFactions = Mapper.getFactionsValues().stream()
                .filter(f -> FactionPool.isInPool(game, f.getSource()))
                .toList();

        for (FactionModel faction : allFactions) {
            if (isFactionOutOfMercenaryPool(game, faction)) continue;
            for (String commanderName : sheetLeadersOfType(faction, "commander")) {
                if ((game.isFrankenGame() && "mahactcommander".equalsIgnoreCase(commanderName))
                        || Constants.CALL_OF_THE_HAUNTED_LEADERS.contains(commanderName)
                        || (Helper.getPlayerFromLeader(game, commanderName) != null)
                        || commanders.contains(commanderName)
                        || "unknown"
                                .equalsIgnoreCase(
                                        Mapper.getLeader(commanderName).getAbilityText())
                        || game.getStoredValue("mercCommander").contains(commanderName)
                        || excludedCommanders.contains(commanderName)
                        || Mapper.getLeader(commanderName)
                                .getAbilityText()
                                .toLowerCase()
                                .contains("fracture")) {
                    continue;
                }
                commanders.add(commanderName);
            }
        }
        if (!commanders.isEmpty()) {
            Collections.shuffle(commanders, RandomHelper.current());
            return commanders.getFirst();
        }
        return "";
    }

    public static String topMercenaryName(Game game) {
        String mercenaryId = game.getStoredValue("mercCommander");
        LeaderModel mercenary = Mapper.getLeader(mercenaryId);
        return Lang.of(game) == SupportedLanguage.EN || mercenary == null
                ? StringUtils.capitalize(mercenaryId.replace("commander", " Commander"))
                : mercenary.localizedName(Lang.of(game));
    }

    private static boolean isFactionOutOfMercenaryPool(Game game, FactionModel faction) {
        return game.getFactions().contains(faction.getAlias())
                || ("obsidian".equalsIgnoreCase(faction.getAlias())
                        && game.getFactions().contains("firmament"))
                || ("firmament".equalsIgnoreCase(faction.getAlias())
                        && game.getFactions().contains("obsidian"))
                || (game.isMinorFactionsMode() && game.getTile(faction.getHomeSystem()) != null);
    }

    private static List<String> sheetLeadersOfType(FactionModel faction, String type) {
        return faction.getLeaders().stream()
                .filter(id -> Mapper.getLeader(id) != null)
                .filter(id -> type.equalsIgnoreCase(Mapper.getLeader(id).getType()))
                .toList();
    }

    public static String getUnusedAgent(Game game) {
        List<String> commanders = new ArrayList<>();
        List<FactionModel> allFactions = Mapper.getFactionsValues().stream()
                .filter(f -> f.getSource() != ComponentSource.twilights_fall
                        && (f.getSource().isOfficial()
                                || (game.isDiscordantStarsMode()
                                        && f.getSource().isDs())
                                || (game.isBlueReverieMode() && f.getSource().isBr())))
                .toList();

        for (FactionModel faction : allFactions) {
            String commanderName = faction.getAlias() + "agent";
            if (commanderName.contains("keleres")) {
                commanderName = "keleresagent";
            }
            if (game.getFactions().contains(faction.getAlias())
                    || ("obsidian".equalsIgnoreCase(faction.getAlias())
                            && game.getFactions().contains("firmament"))
                    || ("firmament".equalsIgnoreCase(faction.getAlias())
                            && game.getFactions().contains("obsidian"))
                    || (Helper.getPlayerFromLeader(game, commanderName) != null)
                    || commanders.contains(commanderName)
                    || Mapper.getLeader(commanderName) == null) {
                continue;
            }
            commanders.add(commanderName);
        }
        if (!commanders.isEmpty()) {
            Collections.shuffle(commanders, RandomHelper.current());
            return commanders.getFirst();
        }
        return "";
    }
}
