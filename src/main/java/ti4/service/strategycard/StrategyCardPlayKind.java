package ti4.service.strategycard;

public enum StrategyCardPlayKind {
    PLAYED("played"),
    OVERRULED("overruled"),
    OVERTHROWN("overthrown"),
    TEMPORAL_DISSIDENCE("temporalDissidence"),
    STRATEGIC_FLUIDITY("strategicFluidity");

    private final String selector;

    StrategyCardPlayKind(String selector) {
        this.selector = selector;
    }

    String selector() {
        return selector;
    }
}
