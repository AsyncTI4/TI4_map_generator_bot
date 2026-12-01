package ti4.service.fow;

import java.util.Arrays;
import java.util.List;
import ti4.game.Game;
import ti4.image.map.CompactOverviewGenerator;
import ti4.image.map.CompactOverviewGenerator.Style;
import ti4.settings.users.OverviewPlayerArea;
import ti4.settings.users.PlayerAreaLayout;
import ti4.settings.users.PlayerAreaStyle;

public record GmViewSettings(
        Style overviewStyle,
        boolean codes,
        int reach,
        OverviewPlayerArea playerInfo,
        PlayerAreaStyle areaStyle,
        PlayerAreaLayout areaLayout) {

    public static final GmViewSettings DEFAULT = new GmViewSettings(
            Style.BOXES,
            true,
            CompactOverviewGenerator.Options.DEFAULT_REACH,
            OverviewPlayerArea.NONE,
            PlayerAreaStyle.ORIGINAL,
            PlayerAreaLayout.AUTO);

    public static final List<OverviewPlayerArea> PLAYER_INFO_CHOICES =
            List.of(OverviewPlayerArea.NONE, OverviewPlayerArea.GLANCE, OverviewPlayerArea.GLANCE_AND_AREA);

    private static final String CODES = "codes";
    private static final String NAMES = "names";

    public enum Setting {
        LAYOUT("Layout"),
        LABELS("Labels"),
        ISLANDS("Islands"),
        PLAYER_INFO("PlayerInfo"),
        AREA_STYLE("AreaStyle"),
        AREA_LAYOUT("AreaLayout");

        private final String key;

        Setting(String suffix) {
            this.key = "fowGmView" + suffix;
        }

        String key() {
            return key;
        }
    }

    public static GmViewSettings of(Game game) {
        return new GmViewSettings(
                styleOf(game.getStoredValue(Setting.LAYOUT.key())),
                codesOf(game.getStoredValue(Setting.LABELS.key())),
                reachOf(game.getStoredValue(Setting.ISLANDS.key())),
                playerInfoOf(game.getStoredValue(Setting.PLAYER_INFO.key())),
                PlayerAreaStyle.parse(game.getStoredValue(Setting.AREA_STYLE.key())),
                PlayerAreaLayout.parse(game.getStoredValue(Setting.AREA_LAYOUT.key())));
    }

    public static void set(Game game, Setting setting, String value) {
        String normalized = switch (setting) {
            case LAYOUT -> styleOf(value).name();
            case LABELS -> codesOf(value) ? CODES : NAMES;
            case ISLANDS -> String.valueOf(reachOf(value));
            case PLAYER_INFO -> playerInfoOf(value).name();
            case AREA_STYLE -> PlayerAreaStyle.parse(value).name();
            case AREA_LAYOUT -> PlayerAreaLayout.parse(value).name();
        };
        game.setStoredValue(setting.key(), normalized);
    }

    public CompactOverviewGenerator.Options overviewOptions() {
        return new CompactOverviewGenerator.Options(overviewStyle, reach, codes);
    }

    public String labelsValue() {
        return codes ? CODES : NAMES;
    }

    private static Style styleOf(String value) {
        return Arrays.stream(Style.values())
                .filter(style -> style.name().equalsIgnoreCase(value))
                .findFirst()
                .orElse(DEFAULT.overviewStyle());
    }

    private static boolean codesOf(String value) {
        return value == null || value.isBlank() ? DEFAULT.codes() : CODES.equalsIgnoreCase(value);
    }

    private static int reachOf(String value) {
        if (value == null || !value.matches("\\d")) {
            return DEFAULT.reach();
        }
        int reach = Integer.parseInt(value);
        return FogViewService.reachChoices().containsKey(reach) ? reach : DEFAULT.reach();
    }

    private static OverviewPlayerArea playerInfoOf(String value) {
        OverviewPlayerArea parsed = OverviewPlayerArea.parse(value);
        return PLAYER_INFO_CHOICES.contains(parsed) ? parsed : DEFAULT.playerInfo();
    }
}
