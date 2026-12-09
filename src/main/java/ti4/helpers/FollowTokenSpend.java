package ti4.helpers;

record FollowTokenSpend(Outcome outcome, String text) {

    enum Outcome {
        SPENT("scs.followToken.spent"),
        ADMINISTRATIVE_EXEMPTION("scs.followToken.administrativeExemption"),
        ENDORSE("scs.followToken.endorse"),
        FREE_MARKET_CAPITALISM("scs.followToken.freeMarketCapitalism"),
        NET_RUNNERS_COMMANDER("scs.followToken.netRunnersCommander"),
        STRATEGIC_AID("scs.followToken.strategicAid"),
        NO_TOKEN(null);

        private final String key;

        Outcome(String key) {
            this.key = key;
        }

        String key() {
            return key;
        }
    }
}
