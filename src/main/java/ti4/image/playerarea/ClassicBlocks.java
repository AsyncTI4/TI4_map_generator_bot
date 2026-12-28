package ti4.image.playerarea;

import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.VeiledHeartService.VeiledCardType;
import ti4.service.megagame.MegagameGroupService;

final class ClassicBlocks {

    private static final String SYNTHETIC_PREFIX = "lambda$";
    private static final String UNKNOWN_CAPTION = "Other";

    record StripTile(String caption, StripBlock block) {}

    record RightTile(String caption, RightBlock block) {}

    static final Set<String> REDRAWN_BY_V2 = Set.of(
            "LeaderCards.draw",
            "DebtPools.draw",
            "RelicCards.draw",
            "PromissoryNotesInPlay.draw",
            "BreakthroughCards.draw",
            "TechCards.draw",
            "FactionTechCards.draw",
            "AbilityCards.draw",
            "OwnedPromissoryNotes.draw",
            "UnitValues.draw",
            "Nombox.draw",
            "PlotCards.draw",
            "Reinforcements.draw",
            "SpeakerAndTyrant.draw",
            "GalvanizeTokens.draw",
            "SleeperTokens.draw",
            "CreussWormholeTokens.draw",
            "StasisCards.drawGenSynthesis",
            "StasisCards.drawCorsairsCove");

    static final Map<String, String> CAPTIONS = Map.of(
            "HomebrewStripCards.drawBentorBlueprints", "Blueprints",
            "MonumentSlot.draw", "Monument",
            "HonorAndPathCounters.draw", "Counters",
            "WinnuVault.draw", "Vault",
            "CrimsonRebellionTokens.draw", "Breach & sever",
            "TheodisiTokenSupplies.draw", "Hive tokens",
            "DreamNexusTokens.draw", "Dream nexus",
            "ValefarZTokens.draw", "Valefar Z");

    private static final Map<String, Msg> CAPTION_LABELS = Map.ofEntries(
            Map.entry("Blueprints", Msg.of("image.tile.blueprints")),
            Map.entry("Monument", Msg.of("image.tile.monument")),
            Map.entry("Counters", Msg.of("image.tile.counters")),
            Map.entry("Vault", Msg.of("image.tile.vault")),
            Map.entry("Breach & sever", Msg.of("image.tile.breach")),
            Map.entry("Hive tokens", Msg.of("image.tile.hive")),
            Map.entry("Dream nexus", Msg.of("image.tile.dreamNexus")),
            Map.entry("Veiled cards", Msg.of("image.tile.veiledCards")),
            Map.entry("Tyrant & group", Msg.of("image.tile.tyrantAndGroup")),
            Map.entry("Hallowed tokens", Msg.of("image.tile.hallowed")),
            Map.entry("Omen dice", Msg.of("image.tile.omenDice")),
            Map.entry(UNKNOWN_CAPTION, Msg.of("image.scoring.other")));

    private static final List<StripTile> STRIP_TILES = stripTilesOf(CardStrip.BLOCKS);
    private static final List<RightTile> RIGHT_TILES =
            rightTilesOf(Stream.concat(RightBlocks.FIRST_ROW.stream(), RightBlocks.SECOND_ROW.stream())
                    .toList());

    private ClassicBlocks() {}

    static String localizedCaption(String caption, SupportedLanguage language) {
        Msg label = CAPTION_LABELS.get(caption);
        return label == null ? caption : label.build(language);
    }

    static List<StripTile> stripTiles() {
        return STRIP_TILES;
    }

    static List<RightTile> rightTiles() {
        return RIGHT_TILES;
    }

    static List<String> classicMethods() {
        return Stream.of(CardStrip.BLOCKS, RightBlocks.FIRST_ROW, RightBlocks.SECOND_ROW)
                .flatMap(List::stream)
                .map(block -> methodOf(block).orElse(UNKNOWN_CAPTION))
                .toList();
    }

    private static List<StripTile> stripTilesOf(List<StripBlock> blocks) {
        List<StripTile> tiles = new ArrayList<>();
        for (StripBlock block : blocks) {
            captionIfShownAsTile(block).ifPresent(caption -> tiles.add(new StripTile(caption, block)));
        }
        tiles.add(new StripTile("Veiled cards", ClassicBlocks::drawVeiledCards));
        return List.copyOf(tiles);
    }

    private static List<RightTile> rightTilesOf(List<RightBlock> blocks) {
        List<RightTile> tiles = new ArrayList<>();
        for (RightBlock block : blocks) {
            captionIfShownAsTile(block).ifPresent(caption -> tiles.add(new RightTile(caption, block)));
        }
        tiles.add(new RightTile("Tyrant & group", ClassicBlocks::drawTyrantAndGroups));
        return List.copyOf(tiles);
    }

    private static Optional<String> captionIfShownAsTile(Object block) {
        Optional<String> method = methodOf(block);
        if (method.isEmpty()) {
            return Optional.of(UNKNOWN_CAPTION);
        }
        String name = method.get();
        if (REDRAWN_BY_V2.contains(name) || isSynthetic(name)) {
            return Optional.empty();
        }
        return Optional.of(CAPTIONS.getOrDefault(name, captionFromMethod(name)));
    }

    static Optional<String> methodOf(Object block) {
        try {
            Method writeReplace = block.getClass().getDeclaredMethod("writeReplace");
            writeReplace.setAccessible(true);
            if (writeReplace.invoke(block) instanceof SerializedLambda lambda) {
                String implClass = lambda.getImplClass();
                String owner = implClass.substring(implClass.lastIndexOf('/') + 1);
                return Optional.of(owner + "." + lambda.getImplMethodName());
            }
            return Optional.empty();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private static boolean isSynthetic(String method) {
        return method.substring(method.indexOf('.') + 1).startsWith(SYNTHETIC_PREFIX);
    }

    static String captionFromMethod(String method) {
        String owner = method.substring(0, method.indexOf('.'));
        String name = method.substring(method.indexOf('.') + 1);
        String source = "draw".equals(name) ? owner : name.replaceFirst("^draw", "");
        String words = source.replaceAll("(?<=[a-z])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])", " ")
                .toLowerCase(Locale.ROOT);
        return words.isEmpty() ? UNKNOWN_CAPTION : Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    private static int drawVeiledCards(PlayerAreaContext ctx, Player player, int x, int y) {
        if (!ctx.game().isVeiledHeartMode()) {
            return x;
        }
        int deltaX = 0;
        for (VeiledCardType type : VeiledCardType.values()) {
            deltaX = VeiledCards.draw(ctx.g2(), x, y, type, deltaX, player);
        }
        return x + deltaX;
    }

    private static int drawTyrantAndGroups(
            PlayerAreaContext ctx, AreaSlot slot, Player player, int xDeltaFromRight, int y) {
        if (!player.isTyrant() && !MegagameGroupService.isActive(ctx.game())) {
            return xDeltaFromRight;
        }
        return SpeakerAndTyrant.draw(ctx, slot, player, xDeltaFromRight, y);
    }
}
