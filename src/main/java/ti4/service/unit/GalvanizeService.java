package ti4.service.unit;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.helpers.Units.UnitKey;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.regex.RegexService;

@UtilityClass
public class GalvanizeService {

    @ButtonHandler("getToggleGalvanizeTiles")
    public static void postToggleGalvanizeTiles(Game game, Player player) {
        List<Button> buttons = ButtonHelper.getTilesWithUnitsForAction(player, game, "toggleGalvanize", true);
        String message = Msg.of("common.galvanize.chooseSystem")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    @ButtonHandler("toggleGalvanize_")
    public static void postToggleGalvanizeButtons(
            ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.replace("toggleGalvanize_", ""));
        List<Button> buttons = getToggleGalvanizeButtons(player, game, tile);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("tech.resolve").withPlayer(player, PlayerForm.UNFOGGED).build(game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getToggleGalvanizeButtons(Player player, Game game, Tile tile) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        String pos = tile.getPosition() + "_";
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            String uhName = unitHolder.getName();
            boolean space = "space".equalsIgnoreCase(uhName);
            String place = space ? tile.getPosition() : Helper.getPlanetRepresentation(uhName, game);
            for (UnitKey unit : unitHolder.getUnitsByState().keySet()) {
                int total = unitHolder.getUnitCount(unit);
                if (!player.unitBelongsToPlayer(unit) || total <= 0) {
                    continue;
                }
                int galvanized = unitHolder.getGalvanizedUnitCount(unit);
                int ungalvanized = total - galvanized;

                String unitIdPart = pos + unit.asyncID() + "_" + uhName;
                if (ungalvanized > 0)
                    buttons.add(Buttons.green(
                            factionChecker + "galvanize_" + unitIdPart,
                            toggleLabel(true, unit, space, place),
                            Lang.of(game),
                            unit.unitEmoji()));
                if (galvanized > 0)
                    buttons.add(Buttons.red(
                            factionChecker + "ungalvanize_" + unitIdPart,
                            toggleLabel(false, unit, space, place),
                            Lang.of(game),
                            unit.unitEmoji()));
            }
        }
        buttons.add(
                Buttons.blue("deleteButtons", Msg.of("common.galvanize.doneGalvanizingUnits.button"), Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("ungalvanize_") // ungalvanize_pos_unit(_planet)?
    public static void ungalvanize(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "ungalvanize_" + RegexHelper.posRegex(game) + "_" + RegexHelper.unitTypeRegex() + "_"
                + RegexHelper.unitHolderRegex(game, "holder");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            UnitKey unitKey = Mapper.getUnitKey(matcher.group("unittype"), player.getColorID());
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            UnitHolder uh = tile.getUnitHolders().get(matcher.group("holder"));
            resolveGalvanize(event, game, player, tile, uh, unitKey, false);
        });
    }

    @ButtonHandler("galvanize_")
    public static void galvanize(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "galvanize_" + RegexHelper.posRegex(game) + "_" + RegexHelper.unitTypeRegex() + "_"
                + RegexHelper.unitHolderRegex(game, "holder");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            UnitKey unitKey = Mapper.getUnitKey(matcher.group("unittype"), player.getColorID());
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            UnitHolder uh = tile.getUnitHolders().get(matcher.group("holder"));
            resolveGalvanize(event, game, player, tile, uh, unitKey, true);
            CommanderUnlockCheckService.checkAllPlayersInGame(game, "bastion");
        });
    }

    public static Msg toggleLabel(boolean add, UnitKey unit, boolean space, String place) {
        return Msg.of("common.galvanize.toggle.button")
                .with("add", Arg.yesNo(add))
                .with("unit", unit.unitName())
                .with("where", Arg.spaceOrPlanet(space))
                .with("place", place);
    }

    private static void resolveGalvanize(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            Tile tile,
            UnitHolder uh,
            UnitKey unit,
            boolean add) {
        if (add) uh.addGalvanizedUnit(unit, 1);
        if (!add) uh.removeGalvanizedUnit(unit, 1);
        refreshGalvanizeButtons(event, game, player, tile);
        String msg = Msg.of("common.galvanize.toggled")
                .withPlayer(player)
                .with("add", Arg.yesNo(add))
                .with(
                        "unit",
                        Msg.of("common.unitType.name")
                                .with("unit", unit.unitType().plainName())
                                .with("name", unit.unitType().humanReadableName()))
                .with("where", Arg.spaceOrPlanet(!(uh instanceof Planet)))
                .with("holder", uh.getRepresentation(game))
                .with("tile", tile.getRepresentationForButtons(game, player))
                .build(game);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
    }

    // TODO: Jazz make it use paginator instead
    private static void refreshGalvanizeButtons(ButtonInteractionEvent event, Game game, Player player, Tile tile) {
        List<Button> systemButtons = getToggleGalvanizeButtons(player, game, tile);
        if (systemButtons.size() > 25) systemButtons = systemButtons.subList(0, 25);
        event.getMessage()
                .editMessageComponents(ActionRow.partitionOf(systemButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
