package ti4.image.playerarea;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import ti4.game.Player;
import ti4.service.VeiledHeartService.VeiledCardType;
import ti4.service.megagame.MegagameGroupService;

final class ClassicBlocks {

    private static final int GAP_BEFORE_ABILITIES = 20;

    record Strip(
            StripBlock block,
            @Nullable String tileCaption,
            @Nullable StripBlock tile) {
        Optional<Strip> asTile() {
            return tile == null ? Optional.empty() : Optional.of(this);
        }
    }

    record Right(
            RightBlock block,
            @Nullable String tileCaption,
            @Nullable RightBlock tile) {
        Optional<Right> asTile() {
            return tile == null ? Optional.empty() : Optional.of(this);
        }
    }

    static final List<Strip> STRIP = List.of(
            tile("Blueprints", HomebrewStripCards::drawBentorBlueprints),
            nativeWithTile(LeaderCards::draw, "Borrowed commanders", LeaderCards::drawBorrowedCommanders),
            nativeStrip(DebtPools::draw),
            nativeStrip(RelicCards::draw),
            tile("Omen dice", HomebrewStripCards::drawOmenDice),
            nativeStrip(PromissoryNotesInPlay::draw),
            nativeStrip(BreakthroughCards::draw),
            nativeWithTile(TechCards::draw, "Veiled cards", ClassicBlocks::drawVeiledCards),
            tile("Faction tech not researched", FactionTechCards::draw),
            nativeStrip((ctx, player, x, y) -> x + GAP_BEFORE_ABILITIES),
            nativeStrip(AbilityCards::draw),
            nativeStrip(OwnedPromissoryNotes::draw));

    static final List<Right> RIGHT_FIRST_ROW =
            List.of(nativeRight(UnitValues::draw), nativeRight(Nombox::draw), nativeRight(PlotCards::draw));

    static final List<Right> RIGHT_SECOND_ROW = List.of(
            nativeRight(Reinforcements::draw),
            tile("Monument", MonumentSlot::draw),
            tile("Gen synthesis", StasisCards::drawGenSynthesis),
            tile("Corsairs cove", StasisCards::drawCorsairsCove),
            nativeWithTile(SpeakerAndTyrant::draw, "Tyrant & group", ClassicBlocks::drawTyrantAndGroups),
            tile("Counters", HonorAndPathCounters::draw),
            tile("Vault", WinnuVault::draw),
            tile("Breach & sever", CrimsonRebellionTokens::draw),
            nativeRight(GalvanizeTokens::draw),
            tile("Hive tokens", TheodisiTokenSupplies::draw),
            tile("Dream nexus", DreamNexusTokens::draw),
            nativeRight(SleeperTokens::draw),
            nativeRight(CreussWormholeTokens::draw),
            tile("Valefar Z", ValefarZTokens::draw));

    private ClassicBlocks() {}

    static List<Strip> stripTiles() {
        return STRIP.stream().flatMap(block -> block.asTile().stream()).toList();
    }

    static List<Right> rightTiles() {
        return Stream.concat(RIGHT_FIRST_ROW.stream(), RIGHT_SECOND_ROW.stream())
                .flatMap(block -> block.asTile().stream())
                .toList();
    }

    private static Strip tile(String caption, StripBlock block) {
        return new Strip(block, caption, block);
    }

    private static Strip nativeStrip(StripBlock block) {
        return new Strip(block, null, null);
    }

    private static Strip nativeWithTile(StripBlock block, String caption, StripBlock tile) {
        return new Strip(block, caption, tile);
    }

    private static Right tile(String caption, RightBlock block) {
        return new Right(block, caption, block);
    }

    private static Right nativeRight(RightBlock block) {
        return new Right(block, null, null);
    }

    private static Right nativeWithTile(RightBlock block, String caption, RightBlock tile) {
        return new Right(block, caption, tile);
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
