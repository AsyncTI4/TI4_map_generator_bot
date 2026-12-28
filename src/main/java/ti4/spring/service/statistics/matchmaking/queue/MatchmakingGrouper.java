package ti4.spring.service.statistics.matchmaking.queue;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions;
import ti4.helpers.RandomHelper;
import ti4.settings.users.UserSettings;

@UtilityClass
class MatchmakingGrouper {

    private static final Duration NEAR_QUEUE_EXPIRY_HOURS = Duration.ofHours(1);
    private static final Duration LONG_QUEUE_DURATION = Duration.ofHours(24);

    static List<MatchedGame> formGames(List<QueuedParty> queuedParties) {
        if (queuedParties.isEmpty()) return List.of();

        List<QueuedParty> parties = queuedParties.stream()
                .sorted(Comparator.comparing(party -> party.party().getQueuedAt()))
                .toList();
        Map<MatchmakingQueueMember, PlayerMatchmakingData> playerMatchmakingData =
                PlayerMatchmakingDataFactory.buildForParties(parties);
        List<GameConfig> configs = acceptedConfigsInRandomOrder(parties);
        CompatibleGroupFinder groupFinder = new CompatibleGroupFinder(parties, configs, playerMatchmakingData);
        MatchGroupScorer scorer = new MatchGroupScorer(parties, playerMatchmakingData);

        List<MatchedGame> gamesToCreate = new ArrayList<>();
        BitSet unmatched = new BitSet();
        unmatched.set(0, parties.size());
        for (MatchGroup group : new MatchPlanner(groupFinder, scorer, configs).planFullGames(unmatched)) {
            gamesToCreate.add(createGame(partiesIn(group, parties), group.config(), playerMatchmakingData));
            unmatched.andNot(group.partyIndexes());
        }

        Optional<MatchGroup> nearMatch = findBestNearMatch(parties, unmatched, configs, groupFinder, scorer);
        while (nearMatch.isPresent()) {
            MatchGroup group = nearMatch.get();
            gamesToCreate.add(createGame(partiesIn(group, parties), group.config(), playerMatchmakingData));
            unmatched.andNot(group.partyIndexes());
            nearMatch = findBestNearMatch(parties, unmatched, configs, groupFinder, scorer);
        }
        return gamesToCreate;
    }

    private static Optional<MatchGroup> findBestNearMatch(
            List<QueuedParty> parties,
            BitSet unmatched,
            List<GameConfig> configs,
            CompatibleGroupFinder groupFinder,
            MatchGroupScorer scorer) {
        Instant now = Instant.now();
        List<Integer> fullPlayerCounts =
                configs.stream().map(GameConfig::playerCountValue).distinct().toList();
        List<MatchGroup> candidates = new ArrayList<>();
        for (int seed : unmatched.stream().toArray()) {
            if (!canStartNearMatch(parties.get(seed), now)) continue;
            for (int fullPlayerCount : fullPlayerCounts) {
                for (int groupSize = minPlayersForNearMatch(fullPlayerCount);
                        groupSize < fullPlayerCount;
                        groupSize++) {
                    candidates.addAll(groupFinder.findGroupsWith(seed, unmatched, fullPlayerCount, groupSize));
                }
            }
        }
        return candidates.stream().min(nearMatchPreference(parties, scorer));
    }

    private static Comparator<MatchGroup> nearMatchPreference(List<QueuedParty> parties, MatchGroupScorer scorer) {
        Comparator<MatchGroup> mostPlayers =
                Comparator.comparingInt(group -> -scorer.playerCount(group.partyIndexes()));
        Comparator<MatchGroup> longestWaiting = (a, b) -> MatchGroupScorer.compareHoursWaited(
                scorer.hoursWaitedLongestFirst(b.partyIndexes()), scorer.hoursWaitedLongestFirst(a.partyIndexes()));
        Comparator<MatchGroup> highestQuality =
                Comparator.comparingDouble(group -> -scorer.quality(group.partyIndexes()));
        return Comparator.comparingInt((MatchGroup group) -> group.openSeats(scorer))
                .thenComparing(mostPlayers)
                .thenComparing(group -> getEarliestExpiry(partiesIn(group, parties)))
                .thenComparing(longestWaiting)
                .thenComparing(highestQuality);
    }

    private static List<QueuedParty> partiesIn(MatchGroup group, List<QueuedParty> parties) {
        return group.partyIndexes().stream().mapToObj(parties::get).toList();
    }

    private static boolean canStartNearMatch(QueuedParty party, Instant now) {
        return hasLongQueueDuration(party, now) || isNearExpiry(party, now);
    }

    private static int minPlayersForNearMatch(int fullPlayerCount) {
        return fullPlayerCount / 2 + 1;
    }

    private static boolean hasLongQueueDuration(QueuedParty queuedParty, Instant now) {
        Duration queuedFor = Duration.between(queuedParty.party().getQueuedAt(), now);
        return queuedFor.compareTo(LONG_QUEUE_DURATION) >= 0;
    }

    private static List<GameConfig> acceptedConfigsInRandomOrder(List<QueuedParty> parties) {
        Set<GameConfig> configs = new HashSet<>();
        for (QueuedParty party : parties) {
            UserSettings settings = party.leaderSettings();
            for (String playerCount : settings.getMatchmakingPlayerCounts()) {
                for (String victoryPointGoal : settings.getMatchmakingVictoryPointGoals()) {
                    for (String expansion : settings.getMatchmakingExpansions()) {
                        for (String pace : settings.getMatchmakingPaces()) {
                            for (MatchmakingPool pool : party.party().acceptedPools()) {
                                configs.add(new GameConfig(playerCount, victoryPointGoal, expansion, pace, pool));
                            }
                        }
                    }
                }
            }
        }
        List<GameConfig> shuffled = new ArrayList<>(configs);
        Collections.shuffle(shuffled, RandomHelper.current());
        return shuffled;
    }

    private static MatchedGame createGame(
            List<QueuedParty> groupParties,
            GameConfig config,
            Map<MatchmakingQueueMember, PlayerMatchmakingData> playerMatchmakingData) {
        List<MatchmakingQueueMember> members = groupParties.stream()
                .flatMap(party -> party.members().stream())
                .collect(Collectors.toCollection(ArrayList::new));
        List<String> restrictions = groupParties.stream()
                .flatMap(party -> party.leaderSettings().getMatchmakingRestrictions().stream())
                .distinct()
                .sorted()
                .toList();
        MatchedGame game = new MatchedGame(
                members,
                new ArrayList<>(groupParties.stream().map(QueuedParty::party).toList()),
                config.playerCount(),
                config.victoryPointGoal(),
                config.expansion(),
                config.pace(),
                restrictions,
                tiglRanksForGame(members, playerMatchmakingData),
                config.pool());
        MatchDescriber.logFormedMatch(game, playerMatchmakingData);
        return game;
    }

    private static boolean isNearExpiry(QueuedParty party, Instant now) {
        return getExpirationInstant(party).minus(NEAR_QUEUE_EXPIRY_HOURS).isBefore(now);
    }

    private static Instant getEarliestExpiry(List<QueuedParty> parties) {
        return parties.stream()
                .map(MatchmakingGrouper::getExpirationInstant)
                .min(Comparator.naturalOrder())
                .orElse(Instant.MAX);
    }

    private static Instant getExpirationInstant(QueuedParty party) {
        int maxHours = MatchmakingOptions.getHours(party.leaderSettings().getMatchmakingMaxQueueTime());
        return party.party().getQueuedAt().plus(Duration.ofHours(maxHours));
    }

    private static List<String> tiglRanksForGame(
            List<MatchmakingQueueMember> matchMembers,
            Map<MatchmakingQueueMember, PlayerMatchmakingData> playerMatchmakingData) {
        if (!isTiglGroup(matchMembers, playerMatchmakingData)) {
            return List.of();
        }
        Set<String> common = getMatchingTiglRanks(matchMembers, playerMatchmakingData);
        return MatchmakingOptions.TIGL_RANK_OPTIONS.stream()
                .filter(common::contains)
                .toList();
    }

    private static boolean isTiglGroup(
            List<MatchmakingQueueMember> members,
            Map<MatchmakingQueueMember, PlayerMatchmakingData> playerMatchmakingData) {
        return members.stream()
                .anyMatch(member -> playerMatchmakingData.get(member).tigl());
    }

    private static Set<String> getMatchingTiglRanks(
            List<MatchmakingQueueMember> members,
            Map<MatchmakingQueueMember, PlayerMatchmakingData> playerMatchmakingData) {
        Set<String> common = null;
        for (MatchmakingQueueMember member : members) {
            Set<String> ranks = new HashSet<>(playerMatchmakingData.get(member).tiglRanks());
            if (common == null) {
                common = ranks;
            } else {
                common.retainAll(ranks);
            }
        }
        return common == null ? Set.of() : common;
    }
}
