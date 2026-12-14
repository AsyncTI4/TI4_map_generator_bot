package ti4.discord.interactions.commands.tokens;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithUnitHandler;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.image.io.ImageResources;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.ColorEmojis;

public class RemoveCCCommand extends AddRemoveTokenCommand {

    @Override
    public List<OptionData> getOptions() {
        return List.of(
                new OptionData(OptionType.STRING, Constants.TILE_NAME, "System/Tile name")
                        .setRequired(true)
                        .setAutoComplete(true),
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color").setAutoComplete(true));
    }

    @Override
    void doAction(SlashCommandInteractionEvent event, List<String> colors, Tile tile, Game game) {
        for (String color : colors) {
            String ccID = Mapper.getCCID(color);
            String ccPath = ImageResources.commandToken(ccID);
            if (ccPath == null) {
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.removeCCCommand.commandTokenNotValidAnd")
                                                .with("color", String.valueOf(color)),
                                        Lang.of(game),
                                        game));
            }
            if (game.isFowMode()) {
                String colorMention = ColorEmojis.getColorEmojiWithName(color);
                FoWHelper.pingSystem(
                        game, tile.getPosition(), colorMention + " has removed a command token in the system.");
            }

            ti4.game.Player owner = game.getPlayerFromColorOrFaction(color);
            if (owner != null && tile.hasCC(ccID)) {
                VerydithUnitHandler.offerMechChoice(
                        game, game.getPlayer(event.getUser().getId()), owner, tile);
            }
            tile.removeCC(ccID);
            Helper.isCCCountCorrect(game, color);
        }
    }

    @Override
    public String getDescription() {
        return "Remove command tokens from tile/system";
    }

    @Override
    public String getName() {
        return Constants.REMOVE_CC;
    }
}
