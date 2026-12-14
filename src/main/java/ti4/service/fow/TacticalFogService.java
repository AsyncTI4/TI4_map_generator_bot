package ti4.service.fow;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.model.TileModel.TileBack;

@UtilityClass
public class TacticalFogService {

    static final String CHART_KEY = "tacticalFogChart";
    private static final String CHART_HOMES_KEY = "tacticalFogChartHomes";
    private static final String REMAP_KEY = "tacticalFogRemap";
    private static final String ENTRY_SEPARATOR = ";";
    private static final String POSITION_SEPARATOR = "=";

    public static final String PLAY_CHANGES = """
            - Every system on the map when setup ends is charted: players see its tile, but not what is in it, until they have vision of it
            - Systems added later (e.g. Age of Exploration) are not charted: they show as an unexplored tile, or not at all when unexplored tiles are hidden (FoW+ / Hide unexplored map)
            - Other players' home systems are charted only when "Chart home systems" is on
            - With "Remap changed tiles" on, a charted system whose tile changes (moved, swapped, flipped or removed) is updated on every player's map
            - Player stats are still revealed by the usual fog rules and options""";

    public static boolean isActive(Game game) {
        return game.isFowMode() && game.isTacticalFogMode();
    }

    public static boolean chartsHomeSystems(Game game) {
        return Boolean.parseBoolean(game.getStoredValue(CHART_HOMES_KEY));
    }

    public static boolean remapsChangedTiles(Game game) {
        return Boolean.parseBoolean(game.getStoredValue(REMAP_KEY));
    }

    public static boolean isCharted(Game game) {
        return !game.getStoredValue(CHART_KEY).isEmpty();
    }

    public static void setActiveAndAnnounce(GenericInteractionCreateEvent event, Game game, boolean active) {
        setActive(game, active);
        if (!active) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("fow.tacticalFog.tacticalFogDisabledSystemsPlayers"), Lang.of(game), game));
            return;
        }
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean().render(Msg.of("fow.tacticalFog.tacticalFogEnabledSettingsWere"), Lang.of(game), game));
        TacticalFogPanel.post(game);
    }

    public static void setActive(Game game, boolean active) {
        if (active == game.isTacticalFogMode()) return;
        if (active) {
            game.setTacticalFogMode(true);
            if (game.hasSetupEnded()) chart(game);
            return;
        }
        forgetChartForAll(game);
        game.setTacticalFogMode(false);
        game.removeStoredValue(CHART_KEY);
    }

    public static void setChartsHomeSystems(Game game, boolean chartHomes) {
        game.setStoredValue(CHART_HOMES_KEY, String.valueOf(chartHomes));
        if (isActive(game) && isCharted(game)) {
            reapplyChart(game);
        }
    }

    public static void setRemapsChangedTiles(Game game, boolean remap) {
        game.setStoredValue(REMAP_KEY, String.valueOf(remap));
        if (remap) remapChangedTiles(game);
    }

    public static void refreshChart(Game game) {
        if (!isActive(game)) return;
        if (!isCharted(game)) {
            if (game.hasSetupEnded()) chart(game);
            return;
        }
        if (remapsChangedTiles(game)) remapChangedTiles(game);
    }

    static void remapChangedTiles(Game game) {
        if (!isActive(game) || !isCharted(game)) return;
        Map<String, String> chart = chartedSystems(game);
        boolean changed = false;
        for (Map.Entry<String, String> entry : new LinkedHashMap<>(chart).entrySet()) {
            String position = entry.getKey();
            String currentTileId = currentTileId(game, position);
            if (entry.getValue().equals(currentTileId)) continue;
            changed = true;
            if (currentTileId == null) {
                chart.remove(position);
                forgetPosition(game, position);
            } else {
                chart.put(position, currentTileId);
                remapPosition(game, position, currentTileId);
            }
        }
        if (!changed) return;
        game.setStoredValue(CHART_KEY, encode(chart));
        for (Player player : game.getRealPlayersNDummies()) {
            applyChart(game, player);
        }
    }

    private static String currentTileId(Game game, String position) {
        Tile tile = game.getTileByPosition(position);
        return tile == null || tile.getTileModel() == null ? null : tile.getTileID();
    }

    private static void forgetPosition(Game game, String position) {
        for (Player player : game.getRealPlayersNDummies()) {
            player.removeFogTile(position);
        }
    }

    private static void remapPosition(Game game, String position, String tileId) {
        boolean chartHomes = chartsHomeSystems(game);
        for (Player player : game.getRealPlayersNDummies()) {
            if (!player.getFogTiles().containsKey(position)) continue;
            if (isChartedOnly(game, player, position)) {
                player.removeFogTile(position);
                continue;
            }
            boolean hiddenHome = !chartHomes
                    && isOthersHome(position, tileId, othersHomePositions(game, player), homePosition(player));
            if (!hiddenHome) {
                player.addFogTile(tileId, position, player.getFogLabels().get(position));
            }
        }
    }

    public static void chart(Game game) {
        if (!isActive(game)) return;
        forgetChartForAll(game);
        game.setStoredValue(CHART_KEY, encode(snapshot(game)));
        for (Player player : game.getRealPlayersNDummies()) {
            applyChart(game, player);
        }
    }

    public static void chartAndAnnounce(Game game) {
        chart(game);
        MessageHelper.sendMessageToChannel(
                GMService.getGMChannel(game),
                Texts.getBean()
                        .render(
                                Msg.of("fow.tacticalFog.tacticalFogChartedSystemsEvery")
                                        .with(
                                                "chartedSystems",
                                                String.valueOf(
                                                        chartedSystems(game).size())),
                                Lang.of(game),
                                game));
    }

    public static boolean isChartedOnly(Game game, Player player, String position) {
        return isActive(game)
                && player.getFogTiles().containsKey(position)
                && StringUtils.isBlank(player.getFogLabels().get(position));
    }

    public static Map<String, String> chartedSystems(Game game) {
        return decode(game.getStoredValue(CHART_KEY));
    }

    static void applyChart(Game game, Player player) {
        boolean chartHomes = chartsHomeSystems(game);
        Set<String> othersHomes = chartHomes ? Set.of() : othersHomePositions(game, player);
        String ownHome = homePosition(player);
        chartedSystems(game).forEach((position, tileId) -> {
            if (player.getFogTiles().containsKey(position)) return;
            if (!chartHomes && isOthersHome(position, tileId, othersHomes, ownHome)) return;
            player.addFogTile(tileId, position, null);
        });
    }

    private static boolean isOthersHome(String position, String tileId, Set<String> othersHomes, String ownHome) {
        if (position.equals(ownHome)) return false;
        return othersHomes.contains(position) || isGreenBack(tileId);
    }

    private static void reapplyChart(Game game) {
        forgetChartForAll(game);
        for (Player player : game.getRealPlayersNDummies()) {
            applyChart(game, player);
        }
    }

    private static void forgetChartForAll(Game game) {
        Set<String> charted = chartedSystems(game).keySet();
        for (Player player : game.getRealPlayersNDummies()) {
            for (String position : charted) {
                if (isChartedOnly(game, player, position)) {
                    player.removeFogTile(position);
                }
            }
        }
    }

    private static Map<String, String> snapshot(Game game) {
        Map<String, String> chart = new LinkedHashMap<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getTileModel() != null) {
                chart.put(tile.getPosition(), tile.getTileID());
            }
        }
        return chart;
    }

    private static Set<String> othersHomePositions(Game game, Player viewer) {
        return game.getRealAndEliminatedPlayers().stream()
                .filter(other -> other != viewer)
                .map(TacticalFogService::homePosition)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private static String homePosition(Player player) {
        Tile home = player.getHomeSystemTile();
        return home == null ? player.getHomeSystemPosition() : home.getPosition();
    }

    private static boolean isGreenBack(String tileId) {
        TileModel model = TileHelper.getTileById(tileId);
        return model != null && model.getTileBack() == TileBack.GREEN;
    }

    static String encode(Map<String, String> chart) {
        return chart.entrySet().stream()
                .map(entry -> entry.getKey() + POSITION_SEPARATOR + entry.getValue())
                .collect(Collectors.joining(ENTRY_SEPARATOR));
    }

    static Map<String, String> decode(String encoded) {
        Map<String, String> chart = new LinkedHashMap<>();
        for (String entry : StringUtils.split(StringUtils.defaultString(encoded), ENTRY_SEPARATOR)) {
            String[] parts = entry.split(POSITION_SEPARATOR, 2);
            if (parts.length == 2 && !parts[0].isBlank() && !parts[1].isBlank()) {
                chart.put(parts[0], parts[1]);
            }
        }
        return chart;
    }
}
