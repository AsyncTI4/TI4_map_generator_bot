package ti4.discord.interactions.commands.special;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TileHelper;

class MoveCoatl extends GameStateSubcommand {

    public MoveCoatl() {
        super(Constants.MOVE_COATL, "Moves the Coatl token.", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.TILE_NAME, "Target System/Tile name")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();

        String tileName = StringUtils.substringBefore(
                event.getOption(Constants.TILE_NAME).getAsString().toLowerCase(), " ");
        Tile tile = TileHelper.getTile(event, tileName, game);
        if (tile == null) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("command.moveCoatl.couldNotResolveTileidTile")
                            .with("tileName", String.valueOf(tileName))
                            .build(game));
            return;
        }

        String tokenName = "custc1";
        if (ButtonHelper.isCoatlHealed(game)) {
            tokenName = "custvpc1";
        }
        tokenName = AliasHandler.resolveToken(tokenName);

        String origin = "";
        tile.addToken(Mapper.getTokenID(tokenName), Constants.SPACE);

        for (Tile tile_ : game.getTileMap().values()) {
            if (!tile.equals(tile_) && tile_.removeToken(Mapper.getTokenID(tokenName), Constants.SPACE)) {
                origin = tile_.getRepresentation(Lang.of(game));
                break;
            }
        }
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("command.moveCoatl.moved")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("system", tile.getRepresentation(Lang.of(game)))
                        .with("origin", origin)
                        .with("from", Arg.yesNo(!origin.isEmpty()))
                        .build(game));
    }
}
