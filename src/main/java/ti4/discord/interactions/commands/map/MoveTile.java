package ti4.discord.interactions.commands.map;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.MapPositionMapper;
import ti4.service.map.CustomHyperlaneService;

public class MoveTile extends GameStateSubcommand {

    public MoveTile() {
        super(Constants.MOVE_TILE, "Move a tile to another location", true, false);
        addOptions(new OptionData(OptionType.STRING, Constants.TILE_NAME, "System/Tile name to move")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.POSITION, "Position to move to (must have no tile)")
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();

        Tile movingTile = CommandHelper.getTile(event, game);
        if (movingTile == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.moveTile.couldNotFindSystemRe"), Lang.of(game), game));
            return;
        }

        String tileToPosition = event.getOption(Constants.POSITION).getAsString();
        String tileFromPosition = movingTile.getPosition();

        if (game.getTileMap().containsKey(tileToPosition)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.moveTile.oopsTileAlreadyExistsHere")
                                            .with("tileToPosition", String.valueOf(tileToPosition)),
                                    Lang.of(game),
                                    game));
            return;
        }
        if (!MapPositionMapper.isTilePositionValid(getGame(), tileToPosition)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.moveTile.invalidPosition")
                                            .with("tileToPosition", String.valueOf(tileToPosition)),
                                    Lang.of(game),
                                    game));
            return;
        }

        movingTile.setPosition(tileToPosition);
        game.setTile(movingTile);

        CustomHyperlaneService.moveCustomHyperlaneData(tileFromPosition, tileToPosition, game);

        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.moveTile.movedTileFrom")
                                        .with("movingTile", String.valueOf(movingTile.getRepresentation()))
                                        .with("tileFromPosition", String.valueOf(tileFromPosition))
                                        .with("tileToPosition", String.valueOf(tileToPosition)),
                                Lang.of(game),
                                game));

        game.rebuildTilePositionAutoCompleteList();
    }
}
