package ti4.service.tactical.planet;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.emoji.UnitEmojis;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class KyroFlagshipLandingButton {
    private static final String LANDED = "kyroAurigaLanded_";

    public static void offer(Game game, Player player, Tile tile, String planet) {
        if (!ButtonHelper.doesPlayerHaveFSHere("kyro_flagship", player, tile)) return;
        String key = LANDED + player.getColor();
        String marker = "|" + planet + "|";
        String landed = game.getStoredValue(key);
        if (landed.contains(marker)) return;
        game.setStoredValue(key, landed + marker);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("homebrew.auriga.mayCommitInfantry")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("planet", Arg.raw(Helper.getPlanetRepresentation(planet, game)))
                        .build(game),
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "kyroAurigaLand_" + planet,
                                Msg.of("homebrew.auriga.landInfantry.button"),
                                game,
                                UnitEmojis.infantry),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    public static void clear(Game game) {
        for (Player player : game.getRealPlayersNDummies()) {
            game.removeStoredValue(LANDED + player.getColor());
        }
    }

    @ButtonHandler("kyroAurigaLand_")
    public static void landInfantry(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.substring("kyroAurigaLand_".length());
        Tile tile = game.getTileFromPlanet(planet);
        if (tile == null || !ButtonHelper.doesPlayerHaveFSHere("kyro_flagship", player, tile)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, Msg.of("homebrew.auriga.noLongerInSystem"), game);
            return;
        }
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 infantry " + planet);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.auriga.committedInfantry")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("infantry", Arg.emoji(UnitEmojis.infantry))
                        .with("planet", Arg.raw(Helper.getPlanetRepresentation(planet, game)))
                        .build(game));
        ButtonHelper.deleteTheOneButton(event);
    }
}
