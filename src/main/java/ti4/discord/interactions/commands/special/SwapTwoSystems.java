package ti4.discord.interactions.commands.special;

import java.util.List;
import java.util.Set;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.helpers.RandomHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.fow.FowCommunicationThreadService;
import ti4.service.fow.RiftSetModeService;
import ti4.service.map.CustomHyperlaneService;

class SwapTwoSystems extends GameStateSubcommand {

    SwapTwoSystems() {
        super(Constants.SWAP_SYSTEMS, "Swap two systems", true, false);
        addOptions(new OptionData(OptionType.STRING, Constants.TILE_NAME, "System/Tile name to swap from or RND")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TILE_NAME_TO, "System/Tile name to swap to or RND")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        String from = event.getOption(Constants.TILE_NAME).getAsString();
        String to = event.getOption(Constants.TILE_NAME_TO).getAsString();

        Tile tileFrom = "RND".equalsIgnoreCase(from) ? getRandomTile() : CommandHelper.getTile(event, game);
        if (tileFrom == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.swapTwoSystems.couldNotFindTile")
                                            .with("from", String.valueOf(from)),
                                    Lang.of(game),
                                    game));
            return;
        }

        Tile tileTo = "RND".equalsIgnoreCase(to) ? getRandomTile() : CommandHelper.getTile(event, game, to);
        if (tileTo == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.swapTwoSystems.couldNotFindTileByTo")
                                            .with("to", String.valueOf(to)),
                                    Lang.of(game),
                                    game));
            return;
        }

        String positionFrom = tileFrom.getPosition();

        // tile exists, so swap
        String positionTo = tileTo.getPosition();
        tileTo.setPosition(positionFrom);
        game.setTile(tileTo);

        tileFrom.setPosition(positionTo);
        game.setTile(tileFrom);

        CustomHyperlaneService.moveCustomHyperlaneData(positionFrom, positionTo, game, true);

        game.rebuildTilePositionAutoCompleteList();
        FowCommunicationThreadService.checkAllCommThreads(game);
        MessageHelper.replyToMessage(event, "Swapped " + tileTo.getPosition() + " and " + tileFrom.getPosition());
        RiftSetModeService.swappedSystems(game);
    }

    private Tile getRandomTile() {
        Set<String> EXCLUDED_POSITIONS = Set.of("tl", "tr", "bl", "br");
        List<Tile> availableTiles = getGame().getTileMap().values().stream()
                .filter(tile -> !EXCLUDED_POSITIONS.contains(tile.getPosition()))
                .filter(tile -> !tile.getTileModel().isHyperlane())
                .toList();

        if (availableTiles.isEmpty()) {
            return null;
        }

        return RandomHelper.pickRandomFromList(availableTiles);
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
