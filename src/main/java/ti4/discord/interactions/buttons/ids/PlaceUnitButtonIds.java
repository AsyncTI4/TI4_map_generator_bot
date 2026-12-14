package ti4.discord.interactions.buttons.ids;

public final class PlaceUnitButtonIds {

    public static final String RESET_BUILD = "resetProducedThings";
    private static final String FLAGSHIP = "_flagship_";
    private static final String TWO_FIGHTERS = "_2ff_";
    private static final String TWO_INFANTRY = "_2gf_";

    private PlaceUnitButtonIds() {}

    public static boolean isResetBuild(String customId) {
        return customId != null && customId.endsWith(RESET_BUILD);
    }

    public static boolean isFlagship(String customId, String placePrefix) {
        return customId != null && customId.contains(placePrefix + FLAGSHIP);
    }

    public static boolean isTwoUnitProduction(String customId, String placePrefix) {
        return customId != null
                && (customId.contains(placePrefix + TWO_FIGHTERS) || customId.contains(placePrefix + TWO_INFANTRY));
    }
}
