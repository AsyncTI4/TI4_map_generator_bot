package ti4.ai.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

// Hacan players research Gravity Drive in 85% of games and PDS II in 3%; Xxcha players take PDS II in 62%. A rate of
// a quarter of games is neutral, and the nudge never passes the weight either way.
class ResearchPriorTest {

    @Test
    void followsEachFactionsResearchRates() {
        assertThat(ResearchPrior.nudge("hacan", "gd")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge("hacan", "pds2")).isCloseTo(-0.44, within(0.01));
        assertThat(ResearchPrior.nudge("xxcha", "pds2")).isCloseTo(0.75, within(0.01));
    }

    // Sardakk players research Carrier II in 84% of games (capped), their own Exotrireme II in 82% and PDS II in 12%.
    @Test
    void followsTheSardakkResearchRates() {
        assertThat(ResearchPrior.nudge("sardakk", "cv2")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge("sardakk", "exo2")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge("sardakk", "dd2")).isCloseTo(0.35, within(0.01));
        assertThat(ResearchPrior.nudge("sardakk", "pds2")).isCloseTo(-0.27, within(0.01));
        assertThat(ResearchPrior.nudge("sardakk", "gls")).isCloseTo(-0.49, within(0.01));
        assertThat(ResearchPrior.nudge("sardakk", "dn2")).isZero();
    }

    // Letnev players take Non-Euclidean Shielding in 86% of games and L4 Disruptors in 10%.
    @Test
    void followsLetnevResearchRates() {
        assertThat(ResearchPrior.nudge("letnev", "nes")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge("letnev", "da")).isCloseTo(0.56, within(0.01));
        assertThat(ResearchPrior.nudge("letnev", "l4")).isCloseTo(-0.29, within(0.01));
        assertThat(ResearchPrior.nudge("letnev", "sd2")).isCloseTo(-0.48, within(0.01));
        assertThat(ResearchPrior.nudge("letnev", "it")).isZero();
    }

    // Sol players research Advanced Carrier II and Gravity Drive in over 90% of games, Spec Ops II in 42%, PDS II in
    // 1%.
    @Test
    void followsSolsResearchRates() {
        assertThat(ResearchPrior.nudge("sol", "ac2")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge("sol", "gd")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge("sol", "so2")).isCloseTo(0.33, within(0.01));
        assertThat(ResearchPrior.nudge("sol", "x89c4")).isCloseTo(0.16, within(0.01));
        assertThat(ResearchPrior.nudge("sol", "pds2")).isCloseTo(-0.48, within(0.01));
        assertThat(ResearchPrior.nudge("sol", "it")).isZero();
    }

    // L1Z1X players research their own Super Dreadnought II in 85% of games, X-89 in 57%, Hyper Metabolism in 40% and
    // PDS II in 3%.
    @Test
    void followsTheL1z1xResearchRates() {
        assertThat(ResearchPrior.nudge("l1z1x", "sdn2")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge("l1z1x", "x89c4")).isCloseTo(0.64, within(0.01));
        assertThat(ResearchPrior.nudge("l1z1x", "hm")).isCloseTo(0.30, within(0.01));
        assertThat(ResearchPrior.nudge("l1z1x", "pds2")).isCloseTo(-0.44, within(0.01));
        assertThat(ResearchPrior.nudge("l1z1x", "it")).isZero();
    }

    // Naalu players research Hybrid Crystal Fighter II in 89% of games, Neuroglaive in 63% and PDS II in 6%.
    @Test
    void followsTheNaaluResearchRates() {
        assertThat(ResearchPrior.nudge("naalu", "hcf2")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge("naalu", "ng")).isCloseTo(0.77, within(0.01));
        assertThat(ResearchPrior.nudge("naalu", "pds2")).isCloseTo(-0.39, within(0.01));
    }

    // Jol-Nar players research E-Res Siphons in 85% of games, PDS II in 51%, Spatial Conduit Cylinder in 17% and
    // Psychoarchaeology in 1%.
    @Test
    void followsTheJolNarResearchRates() {
        assertThat(ResearchPrior.nudge("jolnar", "ers")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge("jolnar", "pds2")).isCloseTo(0.52, within(0.01));
        assertThat(ResearchPrior.nudge("jolnar", "scc")).isCloseTo(-0.17, within(0.01));
        assertThat(ResearchPrior.nudge("jolnar", "pa")).isCloseTo(-0.47, within(0.01));
    }

    // Yin players research Yin Spinner in 87% of games, Integrated Economy in 46%, Impulse Core in 15% and PDS II in
    // 1%.
    @Test
    void followsTheYinResearchRates() {
        assertThat(ResearchPrior.nudge("yin", "yso")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge("yin", "ie")).isCloseTo(0.42, within(0.01));
        assertThat(ResearchPrior.nudge("yin", "ic")).isCloseTo(-0.21, within(0.01));
        assertThat(ResearchPrior.nudge("yin", "pds2")).isCloseTo(-0.48, within(0.01));
    }

    // Winnu players research Magen Defense Grid in 64% of games, PDS II in 31%, and their own Hegemonic Trade Policy
    // and
    // Lazax Gate Folding in 16-18%.
    @Test
    void followsTheWinnuResearchRates() {
        assertThat(ResearchPrior.nudge("winnu", "md")).isCloseTo(0.79, within(0.01));
        assertThat(ResearchPrior.nudge("winnu", "pds2")).isCloseTo(0.11, within(0.01));
        assertThat(ResearchPrior.nudge("winnu", "htp")).isCloseTo(-0.15, within(0.01));
        assertThat(ResearchPrior.nudge("winnu", "lgf")).isCloseTo(-0.18, within(0.01));
    }

    // Nekro cannot research, so these are the techs Nekro players end games holding: Gravity Drive in 90%, X-89 in 59%,
    // PDS II in 10% and Proxima Targeting VI once in 860 games.
    @Test
    void followsTheTechsNekroEndsGamesWith() {
        assertThat(ResearchPrior.nudge("nekro", "gd")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge("nekro", "x89c4")).isCloseTo(0.69, within(0.01));
        assertThat(ResearchPrior.nudge("nekro", "pds2")).isCloseTo(-0.31, within(0.01));
        assertThat(ResearchPrior.nudge("nekro", "proxima")).isCloseTo(-0.50, within(0.01));
        assertThat(ResearchPrior.nudge("nekro", "it")).isCloseTo(-0.48, within(0.01));
    }

    @Test
    void givesNothingWithoutData() {
        assertThat(ResearchPrior.nudge("mentak", "gd")).isZero();
        assertThat(ResearchPrior.nudge("hacan", "it")).isZero();
    }
}
