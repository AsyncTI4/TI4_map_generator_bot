package ti4.service;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithUnitHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.image.io.ImageResources;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.ColorEmojis;

@UtilityClass
public class RemoveCommandCounterService {

    public static void fromTile(GenericInteractionCreateEvent event, Player player, Tile tile) {
        if (player == null) {
            BotLogger.warning(new LogOrigin(event), "Player cannot be found for removing command counter");
            return;
        }
        Game game = player.getGame();
        Player actor = game.getPlayer(event.getUser().getId());
        fromTile(player.getColor(), tile, game, actor == null ? player : actor);
    }

    public static void fromTile(String color, Tile tile, Game game) {
        fromTile(color, tile, game, game.getPlayerFromColorOrFaction(color));
    }

    public static void fromTile(String color, Tile tile, Game game, Player actor) {
        Player owner = game.getPlayerFromColorOrFaction(color);
        if (owner != null && CommandCounterHelper.hasCC(owner, tile)) {
            VerydithUnitHandler.offerMechChoice(game, actor, owner, tile);
        }
        fromTileWithoutMech(color, tile, game);
    }

    public static void fromTileWithoutMech(String color, Tile tile, Game game) {
        String ccID = Mapper.getCCID(color);
        String ccPath = ImageResources.commandToken(ccID);
        if (ccPath == null) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.commandCounter.commandCounterNotValidAndNot")
                                            .with("color", String.valueOf(color)),
                                    Lang.of(game),
                                    game));
        }
        if (game.isFowMode()) {
            String colorMention = ColorEmojis.getColorEmojiWithName(color);
            FoWHelper.pingSystem(
                    game, tile.getPosition(), colorMention + " command token has been removed from the system.");
        }
        tile.removeCC(ccID);
    }

    public static void fromTacticsPool(SlashCommandInteractionEvent event, String color, Tile tile, Game game) {
        for (Player player : game.getPlayers().values()) {
            if (color.equals(player.getColor())) {
                int cc = player.getTacticalCC();
                if (cc == 0) {
                    MessageHelper.sendMessageToChannel(
                            event.getChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("common.removeCommandCounter.donTCommandTokenTactic"),
                                            Lang.of(game),
                                            game));
                    break;
                } else if (!CommandCounterHelper.hasCC(event, color, tile)) {
                    cc -= 1;
                    player.setTacticalCC(cc);
                    break;
                }
            }
        }
    }
}
