package ti4.website.model;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import ti4.game.Game;

@UtilityClass
public class WebGalacticEvents {

    public static List<String> fromGame(Game game) {
        return Stream.of(
                        Map.entry("age_commerce", game.isAgeOfCommerceMode()),
                        Map.entry("call_of_the_void", game.isCallOfTheVoidMode()),
                        Map.entry("dangerous_wilds", game.isDangerousWildsMode()),
                        Map.entry("hidden_agenda", game.isHiddenAgendaMode()),
                        Map.entry("age_exploration", game.isAgeOfExplorationMode()),
                        Map.entry("civilized_society", game.isCivilizedSocietyMode()),
                        Map.entry("minor_factions", game.isMinorFactionsMode()),
                        Map.entry("stellar_atomics", game.isStellarAtomicsMode()),
                        Map.entry("age_fighters", game.isAgeOfFightersMode()),
                        Map.entry("total_war", game.isTotalWarMode()),
                        Map.entry("wild_wild_galaxy", game.isWildWildGalaxyMode()),
                        Map.entry("weird_wormholes", game.isWeirdWormholesMode()),
                        Map.entry("monuments_ages", game.isMonumentToTheAgesMode()),
                        Map.entry("cosmic_phenomenae", game.isCosmicPhenomenaeMode()),
                        Map.entry("cultural_exchange", game.isCulturalExchangeProgramMode()),
                        Map.entry("mercenaries", game.isMercenariesForHireMode()),
                        Map.entry("mobilization", game.isRapidMobilizationMode()),
                        Map.entry("zealous_orthodoxy", game.isZealousOrthodoxyMode()),
                        Map.entry("advent_war_sun", game.isAdventOfTheWarsunMode()),
                        Map.entry("cowabunga", game.isConventionsOfWarAbandonedMode()),
                        Map.entry("cosmic_convergence", game.isCosmicConvergenceMode()),
                        Map.entry("oplusplus_council", game.isOplusplusCouncilMode()),
                        Map.entry("refracture_reference", game.isRefractureMode()))
                .filter(Map.Entry::getValue)
                .map(Map.Entry::getKey)
                .toList();
    }
}
