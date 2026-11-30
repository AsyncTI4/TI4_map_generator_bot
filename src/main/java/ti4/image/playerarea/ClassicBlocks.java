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
            shownAsTileInV2("Blueprints", HomebrewStripCards::drawBentorBlueprints),
            redrawnByV2PlusTile(LeaderCards::draw, "Borrowed commanders", LeaderCards::drawBorrowedCommanders),
            redrawnByV2(DebtPools::draw),
            redrawnByV2(RelicCards::draw),
            shownAsTileInV2("Omen dice", HomebrewStripCards::drawOmenDice),
            redrawnByV2(PromissoryNotesInPlay::draw),
            redrawnByV2(BreakthroughCards::draw),
            redrawnByV2PlusTile(TechCards::draw, "Veiled cards", ClassicBlocks::drawVeiledCards),
            shownAsTileInV2("Faction tech not researched", FactionTechCards::draw),
            redrawnByV2((ctx, player, x, y) -> x + GAP_BEFORE_ABILITIES),
            redrawnByV2(AbilityCards::draw),
            redrawnByV2(OwnedPromissoryNotes::draw));

    static final List<Right> RIGHT_FIRST_ROW =
            List.of(redrawnByV2(UnitValues::draw), redrawnByV2(Nombox::draw), redrawnByV2(PlotCards::draw));

    static final List<Right> RIGHT_SECOND_ROW = List.of(
            redrawnByV2(Reinforcements::draw),
            shownAsTileInV2("Monument", MonumentSlot::draw),
            shownAsTileInV2("Gen synthesis", StasisCards::drawGenSynthesis),
            shownAsTileInV2("Corsairs cove", StasisCards::drawCorsairsCove),
            redrawnByV2PlusTile(SpeakerAndTyrant::draw, "Tyrant & group", ClassicBlocks::drawTyrantAndGroups),
            shownAsTileInV2("Counters", HonorAndPathCounters::draw),
            shownAsTileInV2("Vault", WinnuVault::draw),
            shownAsTileInV2("Breach & sever", CrimsonRebellionTokens::draw),
            redrawnByV2(GalvanizeTokens::draw),
            shownAsTileInV2("Hallowed", HallowedTokens::draw),
            shownAsTileInV2("Hive tokens", TheodisiTokenSupplies::draw),
            shownAsTileInV2("Dream nexus", DreamNexusTokens::draw),
            redrawnByV2(SleeperTokens::draw),
            redrawnByV2(CreussWormholeTokens::draw),
            shownAsTileInV2("Valefar Z", ValefarZTokens::draw));

    private ClassicBlocks() {}

    static List<Strip> stripTiles() {
        return STRIP.stream().flatMap(block -> block.asTile().stream()).toList();
    }

    static List<Right> rightTiles() {
        return Stream.concat(RIGHT_FIRST_ROW.stream(), RIGHT_SECOND_ROW.stream())
                .flatMap(block -> block.asTile().stream())
                .toList();
    }

    private static Strip shownAsTileInV2(String caption, StripBlock block) {
        return new Strip(block, caption, block);
    }

    private static Strip redrawnByV2(StripBlock block) {
        return new Strip(block, null, null);
    }

    private static Strip redrawnByV2PlusTile(StripBlock block, String caption, StripBlock tile) {
        return new Strip(block, caption, tile);
    }

    private static Right shownAsTileInV2(String caption, RightBlock block) {
        return new Right(block, caption, block);
    }

    private static Right redrawnByV2(RightBlock block) {
        return new Right(block, null, null);
    }

    private static Right redrawnByV2PlusTile(RightBlock block, String caption, RightBlock tile) {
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
