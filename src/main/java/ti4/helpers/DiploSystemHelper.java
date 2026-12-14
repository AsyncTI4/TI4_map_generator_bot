package ti4.helpers;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithBreakthroughHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.TileHelper;

@UtilityClass
public class DiploSystemHelper {

    public static boolean diploSystem(
            GenericInteractionCreateEvent event, Game game, Player player, String tileToResolve) {
        Tile tile = TileHelper.getTile(event, tileToResolve, game);
        if (tile == null) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.diploSystem.couldNotResolveTileidTile")
                                            .with("tileToResolve", String.valueOf(tileToResolve)),
                                    Lang.of(game),
                                    game));
            return false;
        }

        boolean placedOtherPlayersCommandToken = false;
        for (Player player_ : game.getPlayers().values()) {
            if (player_.hasAbility("diplomatic_immunity")) {
                continue;
            }
            if (player_ != player
                    && player_.isRealPlayer()
                    && !player.getAllianceMembers().contains(player_.getFaction())) {
                CommandCounterHelper.addCC(event, player_, tile);
                Helper.isCCCountCorrect(player_);
                placedOtherPlayersCommandToken = true;
            }
        }

        if (placedOtherPlayersCommandToken) {
            VerydithBreakthroughHandler.offerUnyieldingAccord(event, player, tile);
        }

        return true;
    }
}
