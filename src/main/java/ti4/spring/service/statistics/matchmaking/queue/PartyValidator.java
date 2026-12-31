package ti4.spring.service.statistics.matchmaking.queue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedPlayer;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.statistics.UserGameInfoService;

@UtilityClass
public class PartyValidator {

    public static List<String> getValidPaces(List<String> userIds) {
        UserGameInfoService userGameInfoService = UserGameInfoService.get();
        List<String> paces = new ArrayList<>(MatchmakingOptions.PACE_RESTRICTION_OPTIONS);
        for (String userId : userIds.stream().distinct().toList()) {
            MatchmakingOptions.PACE_RESTRICTION_TO_GAME_DAYS_TO_COMPLETE_REQUIREMENT.forEach((pace, days) -> {
                if (!userGameInfoService.hasCompletedGameInDays(userId, days)) {
                    paces.remove(pace);
                }
            });
        }
        return paces;
    }

    public static List<String> getValidRestrictions(List<String> userIds, List<String> restrictions) {
        List<String> members = userIds.stream().distinct().toList();

        List<String> available = new ArrayList<>();
        for (String restriction : restrictions) {
            Map<String, PlayerMatchmakingData> dataById =
                    PlayerMatchmakingDataFactory.buildForUsers(members, List.of(restriction));
            if (!everyMemberCanUseRestriction(restriction, members, dataById)) {
                continue;
            }
            if (members.size() >= 2 && !everyMemberPairSatisfiesRestriction(restriction, members, dataById)) {
                continue;
            }
            available.add(restriction);
        }
        return available;
    }

    private static boolean everyMemberCanUseRestriction(
            String restriction, List<String> members, Map<String, PlayerMatchmakingData> dataById) {
        if (!MatchmakingOptions.SIMILAR_ACTIVE_HOURS_OPTION.equals(restriction)) {
            return true;
        }
        return members.stream()
                .map(dataById::get)
                .allMatch(MatchmakingCompatibilityService::hasEnoughActiveHourDataToMatch);
    }

    private static boolean everyMemberPairSatisfiesRestriction(
            String restriction, List<String> members, Map<String, PlayerMatchmakingData> dataById) {
        if (!MatchmakingOptions.SIMILAR_ACTIVE_HOURS_OPTION.equals(restriction)) {
            return true;
        }
        for (int i = 0; i < members.size(); i++) {
            for (int j = i + 1; j < members.size(); j++) {
                if (!MatchmakingCompatibilityService.shareEnoughActiveHours(
                        dataById.get(members.get(i)), dataById.get(members.get(j)))) {
                    return false;
                }
            }
        }
        return true;
    }

    static List<String> distinctMembers(String leaderId, List<String> memberIds) {
        List<String> allIds = new ArrayList<>();
        allIds.add(leaderId);
        for (String id : memberIds) {
            if (!allIds.contains(id)) allIds.add(id);
        }
        return allIds;
    }

    static Optional<String> validateGameLimits(List<String> userIds) {
        for (String id : userIds) {
            ManagedPlayer managedPlayer = GameManager.getManagedPlayer(id);
            if (managedPlayer == null) continue;
            if (UserGameInfoService.isOverStandardGameLimit(managedPlayer)) {
                return Optional.of("<@" + id + "> is at their game limit and can't join more games right now.");
            }
            UserSettings ownSettings = UserSettingsManager.get(id);
            int ongoing = UserGameInfoService.countOngoingGamesThatAffectJoinLimit(managedPlayer);
            if (ownSettings.getGameLimit() > 0 && ongoing >= ownSettings.getGameLimit()) {
                return Optional.of("<@" + id + "> is under a personal game limit and can't join more games right now.");
            }
        }
        return Optional.empty();
    }
}
