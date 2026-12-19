package ti4.discord.interactions.commands.combat;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.TileHelper;
import ti4.service.combat.StartCombatService;

class StartCombat extends GameStateSubcommand {

    public StartCombat() {
        super(Constants.START_COMBAT, "Start a new combat in a given tile.", true, false);
        addOptions(new OptionData(OptionType.STRING, Constants.TILE_NAME, "System/Tile to start combat")
                .setRequired(true)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        String tileID = event.getOption(Constants.TILE_NAME, null, OptionMapping::getAsString);

        Tile tile = TileHelper.getTile(event, tileID, game);
        if (tile == null) {
            MessageHelper.replyToMessage(
                    event,
                    Msg.of("common.command.badTile")
                            .with("tile", String.valueOf(tileID))
                            .build(game));
            return;
        }

        StartCombatService.combatCheck(game, event, tile);
    }
}
