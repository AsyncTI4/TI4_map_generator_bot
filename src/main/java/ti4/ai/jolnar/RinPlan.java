package ti4.ai.jolnar;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.ai.strategy.ResearchPolicy;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.tech.ListTechService;

@UtilityClass
public class RinPlan {

    static final double MIN_SWAP_GAIN = 0.5;

    public record Swap(String out, String in, double gain) {}

    public record Plan(List<Swap> swaps) {

        public double gain() {
            return swaps.stream().mapToDouble(Swap::gain).sum();
        }

        public boolean isEmpty() {
            return swaps.isEmpty();
        }
    }

    public static Plan best(Game game, Player seat) {
        List<Swap> candidates = new ArrayList<>();
        for (String out : seat.getTechs()) {
            TechnologyModel owned = Mapper.getTech(out);
            if (owned == null || owned.isUnitUpgrade()) continue;
            double kept = ResearchPolicy.heldValue(out);
            for (String in : replacements(game, seat, owned)) {
                double gain = ResearchPolicy.heldValue(in) - kept;
                if (gain >= MIN_SWAP_GAIN) candidates.add(new Swap(out, in, gain));
            }
        }
        candidates.sort(Comparator.comparingDouble(Swap::gain)
                .reversed()
                .thenComparing(Swap::out)
                .thenComparing(Swap::in));
        Set<String> outs = new HashSet<>();
        Set<String> ins = new HashSet<>();
        List<Swap> chosen = new ArrayList<>();
        for (Swap swap : candidates) {
            if (outs.contains(swap.out()) || ins.contains(swap.in())) continue;
            outs.add(swap.out());
            ins.add(swap.in());
            chosen.add(swap);
        }
        return new Plan(List.copyOf(chosen));
    }

    static List<String> replacements(Game game, Player seat, TechnologyModel owned) {
        Set<String> aliases = new HashSet<>();
        for (TechnologyModel.TechnologyType type : owned.getTypes()) {
            ListTechService.getAllTechOfAType(game, type.toString(), seat).stream()
                    .filter(tech -> !tech.isUnitUpgrade())
                    .map(TechnologyModel::getAlias)
                    .forEach(aliases::add);
        }
        return aliases.stream().sorted().toList();
    }
}
