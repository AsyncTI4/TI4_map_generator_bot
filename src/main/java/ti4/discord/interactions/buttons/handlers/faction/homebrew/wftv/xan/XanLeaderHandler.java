package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.xan;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
public class XanLeaderHandler {

    private static final String OFFERED_KEY = "xanCommanderOffered";

    public static void offerStructureMoveButton(Game game, Player player) {
        String activeSystem = game.getActiveSystem();
        if (activeSystem == null || activeSystem.isEmpty()) return;
        String offer = game.getRound() + "_" + activeSystem;
        if (offer.equals(game.getStoredValue(OFFERED_KEY + player.getFaction()))) return;

        List<Button> buttons = new ArrayList<>();
        for (Tile tile : ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock, UnitType.Pds)) {
            if (CommandCounterHelper.hasCC(player, tile) || activeSystem.equals(tile.getPosition())) {
                continue;
            }
            for (Planet planet : tile.getPlanetUnitHolders()) {
                if (planet.getUnitCount(UnitType.Spacedock, player) > 0) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "xanCommanderFrom_sd_" + planet.getName(),
                            Msg.of("homebrew.xanLeader.moveSpaceDockFrom.button")
                                    .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                                    .build(game)));
                }
                if (planet.getUnitCount(UnitType.Pds, player) > 0) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "xanCommanderFrom_pds_" + planet.getName(),
                            Msg.of("homebrew.jotunnBreakthrough.movePdsFrom.button")
                                    .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                                    .build(game)));
                }
            }
        }
        if (buttons.isEmpty()) {
            return;
        }
        game.setStoredValue(OFFERED_KEY + player.getFaction(), offer);
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", due to Pospician Meraldo, the Xan commander, you may remove 1 of your structures from a"
                        + " system that doesn't contain 1 of your command tokens and place it on a planet you control"
                        + " in the active system.",
                buttons);
    }

    @ButtonHandler("xanCommanderFrom_")
    public static void chooseDestination(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.replace("xanCommanderFrom_", "").split("_");
        String unitAlias = parts[0];
        String fromPlanet = parts[1];
        Tile activeTile = game.getTileByPosition(game.getActiveSystem());
        if (activeTile == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Planet planet : activeTile.getPlanetUnitHolders()) {
            if (!player.getPlanets().contains(planet.getName())) continue;
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "xanCommanderMove_" + unitAlias + "_" + fromPlanet + "_"
                            + planet.getName(),
                    Msg.of("homebrew.dreamUnits.placeOn.button")
                            .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                            .build(game)));
        }
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) return;
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", choose the planet in the active system to place it on.",
                buttons);
    }

    @ButtonHandler("xanCommanderMove_")
    public static void resolveStructureMove(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.replace("xanCommanderMove_", "").split("_");
        String unitAlias = parts[0];
        String fromPlanet = parts[1];
        String toPlanet = parts[2];
        Tile fromTile = game.getTileFromPlanet(fromPlanet);
        Tile toTile = game.getTileFromPlanet(toPlanet);
        UnitHolder fromHolder = fromTile == null ? null : fromTile.getUnitHolderFromPlanet(fromPlanet);
        UnitHolder toHolder = toTile == null ? null : toTile.getUnitHolderFromPlanet(toPlanet);
        UnitType structure = "sd".equals(unitAlias) ? UnitType.Spacedock : UnitType.Pds;
        if (fromHolder == null || toHolder == null || fromHolder.getUnitCount(structure, player) <= 0) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<RemovedUnit> removed =
                RemoveUnitService.removeUnit(event, fromTile, game, player, fromHolder, structure, 1, false);
        AddUnitService.addUnits(
                event,
                game,
                removed.stream().map(unit -> unit.onUnitHolder(toHolder)).toList());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.xanLeader.movedAStructureFromTo")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", Helper.getPlanetRepresentation(fromPlanet, game))
                        .with("planet2", Helper.getPlanetRepresentation(toPlanet, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }
}
