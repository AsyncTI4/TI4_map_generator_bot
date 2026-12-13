package ti4.discord.interactions.buttons.handlers.faction.base.yin;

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
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.ParsedUnit;

@UtilityClass
public class YinImpulseCoreButtonHandler {

    private static final String START_IMPULSE_CORE = "startImpulseCore_";
    private static final String RESOLVE_IMPULSE_CORE = "resolveImpulseCore_";
    private static final String BASE_IMPULSE_CORE = "ic";
    private static final String MILTYMOD_IMPULSE_CORE = "miltymod_ic";
    private static final List<UnitType> SACRIFICEABLE_SHIPS = List.of(UnitType.Cruiser, UnitType.Destroyer);

    public static Button getImpulseCoreButton(Player player, Tile tile) {
        if (!hasStartOfCombatImpulseCore(player)
                || getSacrificeableShips(player, tile).isEmpty()) return null;
        return Buttons.gray(
                player.factionButtonChecker() + START_IMPULSE_CORE + tile.getPosition(),
                Msg.of("common.faction.yin.use.button"),
                Lang.of(player),
                FactionEmojis.Yin);
    }

    private static boolean hasStartOfCombatImpulseCore(Player player) {
        return player.hasTech(BASE_IMPULSE_CORE) || player.hasTech(MILTYMOD_IMPULSE_CORE);
    }

    private static List<UnitKey> getSacrificeableShips(Player player, Tile tile) {
        UnitHolder space = tile.getSpaceUnitHolder();
        if (space == null) return List.of();
        List<UnitKey> ships = new ArrayList<>();
        for (UnitType unitType : SACRIFICEABLE_SHIPS) {
            UnitKey unitKey = Units.getUnitKey(unitType, player.getColor());
            if (unitKey != null && space.getUnitCount(unitKey) > 0) ships.add(unitKey);
        }
        return ships;
    }

    @ButtonHandler(START_IMPULSE_CORE)
    public static void startImpulseCore(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring(START_IMPULSE_CORE.length()));
        List<UnitKey> ships = tile == null ? List.of() : getSacrificeableShips(player, tile);
        if (ships.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.faction.yin.none"), Lang.of(game), game));
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (UnitKey ship : ships) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + RESOLVE_IMPULSE_CORE + tile.getPosition() + "_"
                            + ship.unitTypeVal(),
                    Msg.of("common.faction.yin.destroy.button").with("ship", ship.humanReadableName()),
                    Lang.of(game),
                    ship.unitEmoji()));
        }
        buttons.add(Buttons.CANCEL);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.faction.yin.choose").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler(RESOLVE_IMPULSE_CORE)
    public static void resolveImpulseCore(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(RESOLVE_IMPULSE_CORE.length()).split("_");
        Tile tile = game.getTileByPosition(parts[0]);
        UnitKey ship = Units.getUnitKey(parts[1], player.getColor());
        if (tile == null || ship == null || !getSacrificeableShips(player, tile).contains(ship)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.faction.yin.missing"), Lang.of(game), game));
            return;
        }
        ButtonHelper.deleteMessage(event);
        DestroyUnitService.destroyUnit(event, tile, game, new ParsedUnit(ship), true);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.faction.yin.result")
                                        .with("player", player.getRepresentationNoPing())
                                        .with("ship", ship.unitEmoji())
                                        .with("system", tile.getRepresentationForButtons(game, player)),
                                Lang.of(game),
                                game));

        if (player.hasTech(MILTYMOD_IMPULSE_CORE)) {
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.faction.yin.target").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game),
                    ButtonHelperModifyUnits.getOpposingUnitsToHit(player, game, tile, false));
            return;
        }

        Player opponent = findOpponent(game, player, tile);
        if (opponent == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.faction.yin.opponent"), Lang.of(game), game));
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.faction.yin.hit").with("player", opponent.getRepresentationUnfogged()),
                                Lang.of(game),
                                game),
                ButtonHelper.getButtonsForRemovingAllUnitsInSystem(opponent, game, tile, "spacecombat"));
    }

    private static Player findOpponent(Game game, Player player, Tile tile) {
        for (Player p2 : game.getRealPlayersNNeutral()) {
            if (p2 != player
                    && FoWHelper.playerHasShipsInSystem(p2, tile)
                    && !player.getAllianceMembers().contains(p2.getFaction())) {
                return p2;
            }
        }
        return null;
    }
}
