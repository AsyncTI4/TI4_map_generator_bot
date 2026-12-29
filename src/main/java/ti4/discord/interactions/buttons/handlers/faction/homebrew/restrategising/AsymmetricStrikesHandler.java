package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.Comparator;
import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghemina.GheminaUnitHandler.RerollCandidate;
import ti4.helpers.DiceHelper.Die;

@UtilityClass
public class AsymmetricStrikesHandler {
    public static void removeDie(List<RerollCandidate> candidates, Die die) {
        for (RerollCandidate candidate : candidates) {
            if (candidate.misses().remove(die)) return;
        }
    }

    public static List<RerollCandidate> bestDice(List<RerollCandidate> candidates) {
        return candidates.stream()
                .flatMap(candidate -> candidate.misses().stream()
                        .map(die -> new RerollCandidate(
                                candidate.unit(), candidate.combatValue(), candidate.fundingThreshold(), List.of(die))))
                .sorted(Comparator.comparingInt(candidate -> candidate.die().getThreshold()))
                .limit(2)
                .toList();
    }
}
