package ti4.ai.tactical;

import java.util.Map;

record ContextTerms(
        double ownObjectiveGain,
        Map<String, Double> exploreValues,
        double spaceSecretBonus,
        double groundSecretBonus,
        double homeDefence,
        double retakeValue,
        double makeAnExample,
        Map<String, Double> territoryValues,
        double exposedObjective,
        double seatStake,
        double laterLanding,
        double breach) {

    ContextTerms(
            double ownObjectiveGain,
            Map<String, Double> exploreValues,
            double spaceSecretBonus,
            double groundSecretBonus,
            double homeDefence,
            double retakeValue,
            double makeAnExample,
            Map<String, Double> territoryValues,
            double exposedObjective,
            double seatStake,
            double laterLanding) {
        this(
                ownObjectiveGain,
                exploreValues,
                spaceSecretBonus,
                groundSecretBonus,
                homeDefence,
                retakeValue,
                makeAnExample,
                territoryValues,
                exposedObjective,
                seatStake,
                laterLanding,
                0);
    }

    ContextTerms(
            double ownObjectiveGain,
            Map<String, Double> exploreValues,
            double spaceSecretBonus,
            double groundSecretBonus,
            double homeDefence,
            double retakeValue,
            double makeAnExample,
            Map<String, Double> territoryValues,
            double exposedObjective,
            double seatStake) {
        this(
                ownObjectiveGain,
                exploreValues,
                spaceSecretBonus,
                groundSecretBonus,
                homeDefence,
                retakeValue,
                makeAnExample,
                territoryValues,
                exposedObjective,
                seatStake,
                0,
                0);
    }

    static ContextTerms none() {
        return new ContextTerms(0, Map.of(), 0, 0, 0, 0, 0, Map.of(), 0, 0);
    }

    ContextTerms withBreach(double value) {
        if (value == breach) return this;
        return new ContextTerms(
                ownObjectiveGain,
                exploreValues,
                spaceSecretBonus,
                groundSecretBonus,
                homeDefence,
                retakeValue,
                makeAnExample,
                territoryValues,
                exposedObjective,
                seatStake,
                laterLanding,
                value);
    }
}
