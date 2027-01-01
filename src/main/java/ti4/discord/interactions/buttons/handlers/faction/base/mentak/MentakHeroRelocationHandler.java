package ti4.discord.interactions.buttons.handlers.faction.base.mentak;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class MentakHeroRelocationHandler {

    private static final String RELOCATE = "mentakHeroRelocate_";

    public static void offerRelocation(Game game, Player mentak, Tile combatTile, UnitType shipType, int shipsOwed) {
        List<Tile> sources = findSourceTiles(game, mentak, combatTile, shipType);
        if (sources.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    mentak.getCorrectChannel(),
                    Msg.of("faction.mentakHero.noneAvailable")
                            .withPlayer(mentak)
                            .with("count", shipsOwed)
                            .with("unit", shipType.getUnitTypeEmoji()),
                    game);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Tile source : sources) {
            buttons.add(Buttons.green(
                    mentak.factionButtonChecker()
                            + RELOCATE
                            + String.join(
                                    "_",
                                    source.getPosition(),
                                    combatTile.getPosition(),
                                    shipType.value,
                                    String.valueOf(shipsOwed)),
                    source.getRepresentationForButtons(game, mentak),
                    FactionEmojis.Mentak));
        }
        buttons.add(
                Buttons.red(mentak.factionButtonChecker() + "deleteButtons", Msg.of("common.decline.button"), game));
        MessageHelper.sendMessageToChannelWithButtons(
                mentak.getCorrectChannel(),
                Msg.of("faction.mentakHero.chooseSystem")
                        .withPlayer(mentak)
                        .with("count", shipsOwed)
                        .with("unit", shipType.getUnitTypeEmoji()),
                game,
                buttons);
    }

    @ButtonHandler(RELOCATE)
    public static void relocateShip(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] choice = buttonID.replace(RELOCATE, "").split("_");
        Tile source = game.getTileByPosition(choice[0]);
        Tile combatTile = game.getTileByPosition(choice[1]);
        UnitType shipType = Units.findUnitType(choice[2]);
        int shipsOwed = Integer.parseInt(choice[3]);

        ButtonHelper.deleteMessage(event);
        if (!player.getFaction().equals(game.getStoredValue("mentakHero"))) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("faction.mentakHero.expired").withPlayer(player), game);
            return;
        }
        if (!findSourceTiles(game, player, combatTile, shipType).contains(source)) {
            offerRelocation(game, player, combatTile, shipType, shipsOwed);
            return;
        }

        RemoveUnitService.removeUnit(event, source, game, player, source.getSpaceUnitHolder(), shipType, 1);
        AddUnitService.addUnits(event, combatTile, game, player.getColor(), "1 " + shipType.value);
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("faction.mentakHero.relocated")
                        .withPlayer(player)
                        .with("unit", shipType.getUnitTypeEmoji())
                        .with("origin", source.getRepresentationForButtons(game, player))
                        .with("system", combatTile.getRepresentationForButtons(game, player)),
                game);
        if (shipsOwed > 1) {
            offerRelocation(game, player, combatTile, shipType, shipsOwed - 1);
        }
    }

    private static List<Tile> findSourceTiles(Game game, Player mentak, Tile combatTile, UnitType shipType) {
        return CheckUnitContainmentService.getTilesContainingPlayersUnits(game, mentak, shipType).stream()
                .filter(tile -> tile != combatTile)
                .filter(tile -> !tile.hasPlayerCC(mentak))
                .filter(tile -> tile.getSpaceUnitHolder() != null
                        && tile.getSpaceUnitHolder().getUnitCount(shipType, mentak) > 0)
                .toList();
    }
}
