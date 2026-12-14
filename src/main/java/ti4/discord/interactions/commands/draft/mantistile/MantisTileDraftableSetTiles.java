package ti4.discord.interactions.commands.draft.mantistile;

import java.util.List;
import java.util.stream.Stream;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.draft.items.BlueTileDraftItem;
import ti4.draft.items.RedTileDraftItem;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.model.TileModel.TileBack;
import ti4.service.draft.draftables.MantisTileDraftable;

class MantisTileDraftableSetTiles extends GameStateSubcommand {
    protected MantisTileDraftableSetTiles() {
        super(Constants.DRAFT_MANTIS_TILE_SET_TILES, "Set tiles for the mantis tile draftable", true, false);
        addOption(OptionType.STRING, "tiles", "Which tiles to use for this draft (comma-separated)", true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        MantisTileDraftable draftable = MantisTileDraftableGroup.getDraftable(getGame());
        if (draftable == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.mantisRequired"), Lang.of(getGame()), getGame()));
            return;
        }
        if (event.getOption("tiles") == null) {
            return;
        }
        String commaSeparatedTiles = event.getOption("tiles").getAsString();
        if (commaSeparatedTiles.trim().isEmpty()) {
            return;
        }

        draftable.getBlueTiles().clear();
        draftable.getRedTiles().clear();

        List<String> tileIDs = Stream.of(commaSeparatedTiles.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        for (String tileID : tileIDs) {
            TileModel tile = TileHelper.getTileById(tileID);
            if (tile == null) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.mantisTileDraftableSetTiles.unknownTileId")
                                                .with("tileID", String.valueOf(tileID)),
                                        Lang.of(getGame()),
                                        getGame()));
                return;
            }
            if (tile.getTileBack() != TileBack.BLUE && tile.getTileBack() != TileBack.RED) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.mantisTileDraftableSetTiles.tileIdNotBlueOr")
                                                .with("tileID", String.valueOf(tileID)),
                                        Lang.of(getGame()),
                                        getGame()));
                return;
            }
            if (tile.getTileBack() == TileBack.BLUE) {
                draftable.getBlueTiles().add((BlueTileDraftItem) DraftItem.generate(DraftCategory.BLUETILE, tileID));
            } else {
                draftable.getRedTiles().add((RedTileDraftItem) DraftItem.generate(DraftCategory.REDTILE, tileID));
            }
        }

        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("setup.mantisTileDraftableSetTiles.setDraftUseProvidedTiles")
                                        .with("tileIDs", String.valueOf(tileIDs.size())),
                                Lang.of(getGame()),
                                getGame()));
    }
}
