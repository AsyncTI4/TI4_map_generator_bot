package ti4.service.draft;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.MapTemplateModel;
import ti4.model.Mapper;
import ti4.service.draft.draftables.MantisTileDraftable;
import ti4.service.draft.draftables.SpeakerOrderDraftable;

public record MantisMapBuildContext(
        @Nonnull Game game,
        @Nonnull MapTemplateModel mapTemplateModel,
        @Nonnull Integer mulliganLimit,
        @Nonnull Function<String, String> makeButtonId,
        @Nullable String drawnTileId,
        @Nullable String mulliganedTileId,
        @Nonnull Consumer<String> persistDrawnTile,
        @Nonnull Consumer<String> persistMulligan,
        @Nonnull Consumer<String> persistDiscard,
        // Player corresponding to the "playerNum" value in map templates
        @Nonnull Function<Integer, Optional<Player>> getPlayerForPosition,
        @Nonnull List<PlayerTiles> availablePlayerTiles,
        @Nonnull Supplier<List<PlayerTiles>> getAvailableTiles,
        @Nonnull Consumer<GenericInteractionCreateEvent> buildCompleteCallback) {

    public MantisMapBuildContext afterMulligan() {
        return new MantisMapBuildContext(
                game,
                mapTemplateModel,
                mulliganLimit,
                makeButtonId,
                null,
                drawnTileId, // mulliganedTileId = drawnTileId
                persistDrawnTile,
                persistMulligan,
                persistDiscard,
                getPlayerForPosition,
                getAvailableTiles.get(),
                getAvailableTiles,
                buildCompleteCallback);
    }

    public MantisMapBuildContext withRegeneratedPlayerTiles() {
        return new MantisMapBuildContext(
                game,
                mapTemplateModel,
                mulliganLimit,
                makeButtonId,
                drawnTileId,
                mulliganedTileId,
                persistDrawnTile,
                persistMulligan,
                persistDiscard,
                getPlayerForPosition,
                getAvailableTiles.get(),
                getAvailableTiles,
                buildCompleteCallback);
    }

    public MantisMapBuildContext afterTilePlaced() {
        persistDrawnTile().accept(null);
        return new MantisMapBuildContext(
                game,
                mapTemplateModel,
                mulliganLimit,
                makeButtonId,
                null,
                mulliganedTileId,
                persistDrawnTile,
                persistMulligan,
                persistDiscard,
                getPlayerForPosition,
                getAvailableTiles.get(),
                getAvailableTiles,
                buildCompleteCallback);
    }

    public static MantisMapBuildContext from(
            @Nonnull DraftManager draftManager, @Nonnull MantisTileDraftable mantisTileDraftable) {
        String mapTemplateId = draftManager.getGame().getMapTemplateID();
        if (mapTemplateId == null) {
            throw new IllegalStateException("Game does not have a map template ID set.");
        }
        MapTemplateModel mapTemplateModel = Mapper.getMapTemplate(mapTemplateId);
        if (mapTemplateModel == null) {
            throw new IllegalStateException("Could not find map template model for ID: " + mapTemplateId);
        }
        return new MantisMapBuildContext(
                draftManager.getGame(),
                mapTemplateModel,
                mantisTileDraftable.getMulligans(),
                mantisTileDraftable::makeButtonId,
                mantisTileDraftable.getDrawnTileId(),
                null,
                mantisTileDraftable::setDrawnTileId,
                (String tileId) -> mantisTileDraftable.getMulliganTileIDs().add(tileId),
                (String tileId) -> mantisTileDraftable.getDiscardedTileIDs().add(tileId),
                (Integer playerNum) -> getPlayerBySpeakerOrder(draftManager, playerNum),
                getPlayerTileState(draftManager, mantisTileDraftable),
                () -> getPlayerTileState(draftManager, mantisTileDraftable),
                draftManager::trySetupPlayers);
    }

    /**
     * Get the player at a given map position, based on speaker order.
     * @param draftManager The draft manager
     * @param playerNum The player number from the map template
     */
    private static Optional<Player> getPlayerBySpeakerOrder(DraftManager draftManager, int playerNum) {

        if (draftManager.getDraftable(SpeakerOrderDraftable.TYPE) == null) {
            MessageHelper.sendMessageToChannel(
                    draftManager.getGame().getMainGameChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.mantisMapBuildContext.errorSpeakerOrderDraftableNot"),
                                    Lang.of(draftManager.getGame()),
                                    draftManager.getGame()));
            return Optional.empty();
        }

        Game game = draftManager.getGame();

        // Find the player with the given speaker order position
        for (Entry<String, PlayerDraftState> entry :
                draftManager.getPlayerStates().entrySet()) {
            String playerId = entry.getKey();
            PlayerDraftState pState = entry.getValue();
            List<DraftChoice> picks = pState.getPicks(SpeakerOrderDraftable.TYPE);
            if (picks == null || picks.isEmpty()) {
                continue;
            }
            // This is 1-based
            Integer playerPosition = SpeakerOrderDraftable.getSpeakerOrderFromChoiceKey(
                    picks.getFirst().choiceKey());

            if (playerPosition != null && playerPosition == playerNum) {
                if (game.getPlayer(playerId) == null) {
                    return Optional.empty();
                }
                return Optional.of(game.getPlayer(playerId));
            }
        }
        return Optional.empty();
    }

    private static List<PlayerTiles> getPlayerTileState(
            DraftManager draftManager, MantisTileDraftable mantisDraftable) {
        List<PlayerTiles> result = new ArrayList<>();
        Set<String> placedTiles = draftManager.getGame().getTileMap().values().stream()
                .map(Tile::getTileID)
                .collect(Collectors.toSet());
        Set<String> discardedTiles = new HashSet<>(mantisDraftable.getDiscardedTileIDs());
        for (Entry<String, PlayerDraftState> entry :
                draftManager.getPlayerStates().entrySet()) {
            String playerId = entry.getKey();
            List<DraftChoice> mantisPicks = new ArrayList<>(entry.getValue().getPicks(MantisTileDraftable.TYPE));

            // Remove tiles that are placed on the game board
            mantisPicks.removeIf(pick -> placedTiles.contains(MantisTileDraftable.getItemId(pick.choiceKey())));

            // Remove tiles that are discarded
            mantisPicks.removeIf(pick -> discardedTiles.contains(MantisTileDraftable.getItemId(pick.choiceKey())));

            // Collect unplaced picks as separate lists of BlueTileDraftItems and
            // RedTileDraftItems
            result.add(PlayerTiles.create(playerId, mantisDraftable, mantisPicks));
        }
        return result;
    }

    public record PlayerTiles(
            String playerUserId, List<String> blueTileIds, List<String> redTileIds, Integer mulligansUsed) {
        public static PlayerTiles create(
                String playerUserId, MantisTileDraftable mantisDraftable, List<DraftChoice> playerPicks) {

            int mulligansUsed = 0;
            List<String> blueTileIds = new ArrayList<>();
            List<String> redTileIds = new ArrayList<>();
            for (DraftChoice choice : playerPicks) {

                // Add choice to the correct list
                DraftCategory category = mantisDraftable.getItemCategory(choice.choiceKey());
                String tileId = MantisTileDraftable.getItemId(choice.choiceKey());
                if (category == DraftCategory.BLUETILE) {
                    blueTileIds.add(tileId);
                } else if (category == DraftCategory.REDTILE) {
                    redTileIds.add(tileId);
                }

                // For each time the tile was mulliganed, add to the count
                if (mantisDraftable.getMulliganTileIDs().contains(tileId)) {
                    mulligansUsed += (int) mantisDraftable.getMulliganTileIDs().stream()
                            .filter(mulliganId -> mulliganId.equals(tileId))
                            .count();
                }
            }
            return new PlayerTiles(playerUserId, blueTileIds, redTileIds, mulligansUsed);
        }

        public static PlayerTiles create(String playerUserId, List<DraftItem> allTiles, Integer mulligansUsed) {
            List<String> blueTileIds = allTiles.stream()
                    .filter(item -> item.getItemCategory() == DraftCategory.BLUETILE)
                    .map(DraftItem::getItemId)
                    .collect(Collectors.toList());
            List<String> redTileIds = allTiles.stream()
                    .filter(item -> item.getItemCategory() == DraftCategory.REDTILE)
                    .map(DraftItem::getItemId)
                    .collect(Collectors.toList());
            return new PlayerTiles(playerUserId, blueTileIds, redTileIds, mulligansUsed);
        }
    }
}
