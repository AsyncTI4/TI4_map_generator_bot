package ti4.discord.interactions.commands.special;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.TileHelper;

class IonFlip extends GameStateSubcommand {

    IonFlip() {
        super(Constants.ION_TOKEN_FLIP, "Flip ION Storm Token", true, false);
        addOptions(new OptionData(OptionType.STRING, Constants.TILE_NAME, "System/Tile name")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();

        OptionMapping tileOption = event.getOption(Constants.TILE_NAME);
        if (tileOption == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Texts.getBean().render(Msg.of("common.game.tileSpecify"), Lang.of(game), game));
            return;
        }
        String tileID = tileOption.getAsString().toLowerCase();
        Tile tile = TileHelper.getTile(event, tileID, game);
        if (tile == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.checkDistance.couldNotResolveTileidTile")
                                            .with("tileID", String.valueOf(tileID)),
                                    Lang.of(game),
                                    game));
            return;
        }
        UnitHolder spaceUnitHolder = tile.getUnitHolders().get(Constants.SPACE);
        if (spaceUnitHolder == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Texts.getBean().render(Msg.of("common.game.space"), Lang.of(game), game));
            return;
        }
        if (spaceUnitHolder.getTokenList().contains(Constants.TOKEN_ION_ALPHA_PNG)) {
            tile.removeToken(Constants.TOKEN_ION_ALPHA_PNG, spaceUnitHolder.getName());
            tile.addToken(Constants.TOKEN_ION_BETA_PNG, spaceUnitHolder.getName());
        } else if (spaceUnitHolder.getTokenList().contains(Constants.TOKEN_ION_BETA_PNG)) {
            tile.removeToken(Constants.TOKEN_ION_BETA_PNG, spaceUnitHolder.getName());
            tile.addToken(Constants.TOKEN_ION_ALPHA_PNG, spaceUnitHolder.getName());
        }
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
