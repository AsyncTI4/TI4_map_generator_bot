package ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.HallowedService;

@UtilityClass
public class ValdyrjurLeadersHandler {

    private static final String HERO_PRODUCTION_SYSTEM = "valdyrjurHeroProduction_";
    private static final String HERO_HALLOW = "valdyrjurHeroHallow";
    private static final String HERO_HALLOW_DONE = "valdyrjurReturnToHeroHallow";
    private static final String HERO_FINISH_HALLOW = "valdyrjurHeroFinishHallow";

    public static void startHero(GenericInteractionCreateEvent event, Game game, Player player) {
        offerHeroProductionOrHallow(game, player);
    }

    public static void offerHeroProductionOrHallow(Game game, Player player) {
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + ", choose a system to resolve PRODUCTION with _Velkomin Heim_. You may produce up to 3 ships and 4 ground forces total, then HALLOW up to 3 of your units.",
                getHeroProductionSystemButtons(game, player),
                List.of(Buttons.red(player.factionButtonChecker() + HERO_HALLOW, "Continue to HALLOW Units")),
                player.factionButtonChecker() + HERO_PRODUCTION_SYSTEM);
    }

    @ButtonHandler(HERO_PRODUCTION_SYSTEM)
    public static void selectHeroProductionSystem(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                player.getRepresentationNoPing()
                        + ", choose a system to resolve PRODUCTION with _Velkomin Heim_. You may produce up to 3 ships and 4 ground forces total, then HALLOW up to 3 of your units.",
                () -> getHeroProductionSystemButtons(game, player),
                List.of(Buttons.red(player.factionButtonChecker() + HERO_HALLOW, "Continue to HALLOW Units")),
                player.factionButtonChecker() + HERO_PRODUCTION_SYSTEM)) {
            return;
        }

        Tile tile = game.getTileByPosition(buttonID.substring(HERO_PRODUCTION_SYSTEM.length()));
        if (tile == null || !hasProductionUnit(player, game, tile)) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("homebrew.valdyrjurLeaders.resolveProductionInWithVelkominHeim")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game),
                Helper.getPlaceUnitButtons(event, player, game, tile, "valdyrjurHero", "place"));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(HERO_HALLOW)
    public static void beginHeroHallowing(ButtonInteractionEvent event, Game game, Player player) {
        HallowedService.beginHeroHallowing(game, player);
        List<Button> buttons = HallowedService.getHallowTileButtons(player, game);
        if (buttons.isEmpty()) {
            HallowedService.finishHeroHallowing(game, player);
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", HALLOW up to 3 of your units with _Velkomin Heim_.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(HERO_HALLOW_DONE)
    public static void returnToHeroHallowSystemSelection(ButtonInteractionEvent event, Game game, Player player) {
        List<Button> buttons = HallowedService.getHallowTileButtons(player, game);
        if (buttons.isEmpty()) {
            HallowedService.finishHeroHallowing(game, player);
            ButtonHelper.deleteMessage(event);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", please choose another system to HALLOW a unit.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(HERO_FINISH_HALLOW)
    public static void finishHeroHallowing(ButtonInteractionEvent event, Game game, Player player) {
        HallowedService.finishHeroHallowing(game, player);
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getHeroProductionSystemButtons(Game game, Player player) {
        return game.getTileMap().values().stream()
                .filter(tile -> hasProductionUnit(player, game, tile))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + HERO_PRODUCTION_SYSTEM + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .toList();
    }

    private static boolean hasProductionUnit(Player player, Game game, Tile tile) {
        return tile.getUnitHolders().values().stream()
                .anyMatch(holder -> Helper.getProductionValueOfUnitHolder(player, game, tile, holder) > 0);
    }
}
