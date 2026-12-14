package ti4.service.playerarea;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import ti4.ResourceHelper;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Constants;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.image.io.ImageResources;
import ti4.model.GenericCardModel;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.UnitEmojis;
import ti4.service.map.PlayerAreaSupplies;

public final class PlayerAreaExtras {

    private static final int SLEEPER_TOKENS = 5;
    private static final String HIDDEN_TARGET_COLOR = "gray";
    private static final List<String> CREUSS_WORMHOLES = List.of("creussalpha", "creussbeta", "creussgamma");
    private static final List<UnitType> CAPTURE_ORDER = List.of(
            UnitType.Flagship,
            UnitType.Warsun,
            UnitType.Dreadnought,
            UnitType.Carrier,
            UnitType.Cruiser,
            UnitType.Destroyer,
            UnitType.Mech,
            UnitType.Fighter,
            UnitType.Infantry,
            UnitType.Pds,
            UnitType.Spacedock,
            UnitType.Monument);

    public sealed interface Icon permits ColorToken, CapturedUnit, Token {}

    public record ColorToken(String color) implements Icon {}

    public record CapturedUnit(UnitKey key) implements Icon {}

    public record Token(String imagePath, TI4Emoji emoji) implements Icon {}

    public record Part(List<Icon> icons, String label, String value, boolean dim) {}

    public record Extra(String caption, List<Part> parts, boolean stacked) {}

    private PlayerAreaExtras() {}

    public static List<Extra> of(Game game, Player player, boolean hidePlotTargets) {
        List<Extra> extras = new ArrayList<>(debt(player));
        captured(player).ifPresent(extras::add);
        plots(game, player, hidePlotTargets).ifPresent(extras::add);
        sleepers(game, player).ifPresent(extras::add);
        galvanize(game, player).ifPresent(extras::add);
        creussWormholes(game, player).ifPresent(extras::add);
        genSynthesis(player).ifPresent(extras::add);
        corsairsCove(player).ifPresent(extras::add);
        return extras;
    }

    private static Optional<Extra> genSynthesis(Player player) {
        int infantry = player.getStasisInfantry();
        if (infantry < 1 || !ownsInfantryII(player)) {
            return Optional.empty();
        }
        return Optional.of(stasis("Gen synthesis", player, UnitType.Infantry, infantry + " to revive"));
    }

    private static boolean ownsInfantryII(Player player) {
        return player.getTechs().stream().anyMatch(tech -> {
            TechnologyModel model = Mapper.getTech(tech);
            return "inf2".equals(tech)
                    || model != null && "inf2".equals(model.getBaseUpgrade().orElse(""));
        });
    }

    private static Optional<Extra> corsairsCove(Player player) {
        int fighters = player.getStasisFighters();
        if (fighters < 1) {
            return Optional.empty();
        }
        return Optional.of(stasis("Corsairs' Cove", player, UnitType.Fighter, fighters + " in stasis"));
    }

    private static Extra stasis(String caption, Player player, UnitType type, String value) {
        UnitKey key = Units.getUnitKey(type, player.getColor());
        Part part = new Part(List.of(new CapturedUnit(key)), "", value, false);
        return new Extra(caption, List.of(part), false);
    }

    private static List<Extra> debt(Player player) {
        List<Extra> pools = new ArrayList<>();
        List<Map.Entry<String, Map<String, Integer>>> ordered =
                new ArrayList<>(player.getAllDebtTokens().entrySet());
        ordered.sort(
                Comparator.comparing((Map.Entry<String, Map<String, Integer>> pool) -> !isDefaultPool(pool.getKey()))
                        .thenComparing(Map.Entry::getKey));
        for (Map.Entry<String, Map<String, Integer>> pool : ordered) {
            List<Part> parts = pool.getValue().entrySet().stream()
                    .filter(token -> token.getValue() != null && token.getValue() > 0)
                    .filter(token -> !Mapper.getControlID(token.getKey()).contains("null"))
                    .map(token -> new Part(
                            List.of(new ColorToken(token.getKey())), "", String.valueOf(token.getValue()), false))
                    .toList();
            if (!parts.isEmpty()) {
                pools.add(new Extra(debtCaption(pool.getKey()), parts, false));
            }
        }
        return pools;
    }

    private static boolean isDefaultPool(String pool) {
        return Constants.DEBT_DEFAULT_POOL.equalsIgnoreCase(pool);
    }

    private static String debtCaption(String pool) {
        return isDefaultPool(pool) ? "Debt" : "Debt · " + StringUtils.capitalize(pool);
    }

    private static Optional<Extra> captured(Player player) {
        UnitHolder nombox = player.getNomboxTile().getSpaceUnitHolder();
        if (nombox == null) {
            return Optional.empty();
        }
        List<Part> parts = nombox.getUnitKeys().stream()
                .filter(key -> nombox.getUnitCount(key) > 0)
                .sorted(Comparator.comparingInt((UnitKey key) -> captureRank(key.unitType()))
                        .thenComparing(UnitKey::colorID))
                .map(key ->
                        new Part(List.of(new CapturedUnit(key)), "", String.valueOf(nombox.getUnitCount(key)), false))
                .toList();
        return parts.isEmpty() ? Optional.empty() : Optional.of(new Extra("Captured", parts, false));
    }

    private static int captureRank(UnitType type) {
        int rank = CAPTURE_ORDER.indexOf(type);
        return rank < 0 ? CAPTURE_ORDER.size() : rank;
    }

    private static Optional<Extra> plots(Game game, Player player, boolean hideTargets) {
        boolean faceUp = player.hasAbility("bladesorchestra");
        if (!faceUp && !player.hasAbility("plotsplots")) {
            return Optional.empty();
        }
        List<Map.Entry<String, Integer>> plots =
                new ArrayList<>(player.getPlotCardsRaw().entrySet());
        plots.sort(faceUp ? Map.Entry.comparingByKey() : Map.Entry.comparingByValue());
        List<Part> parts = plots.stream()
                .map(plot -> plotPart(game, player, plot, faceUp, hideTargets))
                .toList();
        return parts.isEmpty() ? Optional.empty() : Optional.of(new Extra("Plots", parts, true));
    }

    private static Part plotPart(
            Game game, Player player, Map.Entry<String, Integer> plot, boolean faceUp, boolean hideTargets) {
        String name = faceUp ? plotName(game, plot.getKey()) : "Plot " + plot.getValue();
        List<Icon> targets = player.getPlotCardsFactionsRaw().getOrDefault(plot.getKey(), List.of()).stream()
                .map(game::getPlayerFromColorOrFaction)
                .filter(Objects::nonNull)
                .map(target -> (Icon) new ColorToken(hideTargets ? HIDDEN_TARGET_COLOR : target.getColor()))
                .toList();
        return new Part(targets, name, "", false);
    }

    private static String plotName(Game game, String alias) {
        GenericCardModel plot = Mapper.getPlot(alias);
        return plot == null ? alias : plot.localizedName(Lang.of(game));
    }

    private static Optional<Extra> sleepers(Game game, Player player) {
        if (!player.hasAbility("awaken") || player.hasTech("tf-awaken")) {
            return Optional.empty();
        }
        int left = SLEEPER_TOKENS - game.getSleeperTokensPlacedCount();
        return Optional.of(
                supply("Sleepers", ImageResources.token(Constants.TOKEN_SLEEPER_PNG), MiscEmojis.Sleeper, left));
    }

    private static Optional<Extra> galvanize(Game game, Player player) {
        if (!player.hasAbility("galvanize")) {
            return Optional.empty();
        }
        int left = PlayerAreaSupplies.GALVANIZE_TOKENS - PlayerAreaSupplies.galvanizedCount(game);
        String image = ResourceHelper.getResourceFromFolder("extra/", "marker_galvanize.png");
        return Optional.of(supply("Galvanize", image, UnitEmojis.Galvanized, left));
    }

    private static Extra supply(String caption, String image, TI4Emoji emoji, int left) {
        int shown = Math.max(0, left);
        Part part = new Part(List.of(new Token(image, emoji)), "", shown + " left", shown == 0);
        return new Extra(caption, List.of(part), false);
    }

    private static Optional<Extra> creussWormholes(Game game, Player player) {
        if (!"ghost".equalsIgnoreCase(player.getFaction())) {
            return Optional.empty();
        }
        Set<String> onMap = spaceTokens(game);
        List<Part> parts = CREUSS_WORMHOLES.stream()
                .map(wormhole -> creussPart(game, wormhole, onMap))
                .toList();
        return Optional.of(new Extra("Creuss wormholes", parts, false));
    }

    private static Part creussPart(Game game, String wormhole, Set<String> onMap) {
        String tokenID = Mapper.getTokenID(wormhole);
        String image = ImageResources.tokenOrAttachment(tokenID);
        if (image != null && game.isLiberationC4Mode()) {
            image = image.replace("token_creuss", "token_crimsoncreuss");
        }
        boolean placed = onMap.contains(tokenID);
        Token token = new Token(image, MiscEmojis.getCreussWormhole(wormhole));
        return new Part(List.of(token), "", placed ? "on map" : "", placed);
    }

    private static Set<String> spaceTokens(Game game) {
        Set<String> tokens = new HashSet<>();
        for (Tile tile : game.getTileMap().values()) {
            UnitHolder space = tile.getSpaceUnitHolder();
            if (space != null) {
                tokens.addAll(space.getTokenList());
            }
        }
        return tokens;
    }
}
