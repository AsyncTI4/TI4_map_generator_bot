package ti4.helpers.thundersedge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.BlueReverieRelicHandler;
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Expeditions;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.planet.AddPlanetService;
import ti4.service.relic.TriadService;
import ti4.service.tech.BastionTechService;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class TeHelperGeneral {

    public static void checkTransientInfo(Game game) {
        TriadService.checkAndUpdateTriad(game);
        BastionTechService.checkHeliosAttachment(game);
    }

    public static void checkCoexistTransfer(Game game) {
        for (Player player : game.getRealPlayers()) {
            if (player.hasAbility("evasive")) {
                continue;
            }
            List<String> susPlanets = new ArrayList<>();
            for (String planet : game.getPlanetsPlayerIsCoexistingOn(player)) {
                UnitHolder uH = game.getUnitHolderFromPlanet(planet);
                boolean otherPresent = false;
                for (Player p2 : game.getRealPlayersNNeutral()) {
                    if (p2 == player) {
                        continue;
                    }
                    if (FoWHelper.playerHasUnitsOnPlanet(p2, uH)) {
                        otherPresent = true;
                        break;
                    }
                }
                if (!otherPresent) {
                    susPlanets.add(planet);
                }
            }
            for (String planet : susPlanets) {
                AddPlanetService.addPlanet(player, planet, game);
            }
        }
    }

    @ButtonHandler(value = "expeditionInfo", save = false)
    private static void expeditionInfo(ButtonInteractionEvent event, Game game, Player player) {
        String info = game.getExpeditions().printExpeditionInfo(game, player);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), info);
    }

    @ButtonHandler(value = "expeditionInfoAndButtons", save = false)
    private static void expeditionInfoWithButtons(ButtonInteractionEvent event, Game game, Player player) {
        String info = game.getExpeditions().printExpeditionInfo(game, player);
        List<Button> butts = game.getExpeditions().getRemainingExpeditionButtons(player);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), info, butts);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static void addStationsToPlayArea(GenericInteractionCreateEvent event, Game game, Tile tile) {
        List<Player> playersInSpace = tile.getSpaceUnitHolder().getUnitColorsOnHolder().stream()
                .map(game::getPlayerFromColorOrFaction)
                .filter(Objects::nonNull)
                .toList();
        if (playersInSpace.isEmpty()) return;

        Player newOwner = game.getPlayerThatControlsTile(tile);
        if (newOwner == null) {
            return;
        }

        for (Planet station : tile.getSpaceStations(game)) {
            Player prevOwner = game.getPlayerThatControlsPlanet(station.getName());
            if (newOwner == prevOwner) {
                continue;
            }
            if (prevOwner != null && FoWHelper.playerHasActualShipsInSystem(prevOwner, tile)) continue;

            AddPlanetService.addPlanet(newOwner, station.getName(), game, event, false);
            if (prevOwner != null) {
                prevOwner.setCommodities(prevOwner.getCommodities());
            }
            MessageHelper.sendMessageToChannel(
                    newOwner.getCorrectChannel(),
                    Msg.of("common.teGeneral.stationAcquired")
                            .withPlayer(newOwner, PlayerForm.REPRESENTATION)
                            .with("station", station.getRepresentation(game))
                            .build(game));
        }
        BlueReverieRelicHandler.transferGeduStationIfNecessary(event, game, tile, newOwner);
    }

    @ButtonHandler("placeThundersEdge")
    public static void resolvePlaceThundersEdge(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Expeditions exp = game.getExpeditions();
        String part1 = "placeThundersEdge";
        String part2 = part1 + "_" + RegexHelper.posRegex(game);
        String part3 = part2 + "_" + RegexHelper.factionRegex(game);

        Matcher matcher;
        String newMessage = null;
        List<Button> newButtons = new ArrayList<>();
        if ((matcher = Pattern.compile(part1).matcher(buttonID)).matches()) {
            Set<String> visiblePositions = FoWHelper.getTilePositionsToShow(game, player);
            List<Tile> tiles = game.getTileMap().entrySet().stream()
                    .filter(entry -> Tile.tileMayHaveThundersEdge().test(entry.getValue()))
                    .filter(entry -> !game.isFowMode() || visiblePositions.contains(entry.getKey()))
                    .map(Map.Entry::getValue)
                    .toList();
            tiles.stream()
                    .map(t -> Buttons.green(
                            "placeThundersEdge_" + t.getPosition(), t.getRepresentationForButtons(game, player)))
                    .forEach(newButtons::add);
            newMessage = Msg.of("common.teGeneral.thundersEdge.chooseSystem")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .build(game);

        } else if ((matcher = Pattern.compile(part2).matcher(buttonID)).matches()) {
            String pos = matcher.group("pos");
            Tile tile = game.getTileByPosition(pos);
            String prefix = player.factionButtonChecker() + "placeThundersEdge_" + pos + "_";

            int most = exp.getMostCompleteByAny();
            newMessage = Msg.of("common.teGeneral.thundersEdge.choosePlayer")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .with("tile", tile.getRepresentationForButtons(game, player))
                    .with("count", most)
                    .build(game);
            exp.getFactionsWithMostComplete().forEach(faction -> {
                Player p2 = game.getPlayerFromColorOrFaction(faction);
                if (p2 != null) newButtons.add(Buttons.blue(prefix + faction, p2.getFactionNameOrColor()));
            });

        } else if ((matcher = Pattern.compile(part3).matcher(buttonID)).matches()) {
            String pos = matcher.group("pos");
            Tile tile = game.getTileByPosition(pos);
            String faction = matcher.group("faction");
            Player p2 = game.getPlayerFromColorOrFaction(faction);

            if (p2 != null) {
                AddTokenCommand.addToken(event, tile, Constants.THUNDERSEDGE, game);
                game.clearPlanetsCache();

                int most = exp.getMostCompleteByAny();
                AddUnitService.addUnits(event, tile, game, p2.getColor(), most + " inf thundersedge");
                ButtonHelper.deleteMessage(event);
                String message = Msg.of("common.teGeneral.thundersEdge.placed")
                        .with("tile", tile.getRepresentationForButtons(game, player))
                        .with("count", most)
                        .withPlayer(p2, PlayerForm.REPRESENTATION)
                        .build(game);
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
                CommanderUnlockCheckService.checkPlayer(
                        p2, "arborec", "sol", "ghost", "naalu", "sardakk", "xxcha", "cabal");
                CommanderUnlockCheckService.checkAllPlayersInGame(game, "empyrean");
                CommanderUnlockCheckService.checkPlayer(p2, "cymiae", "kyro", "nivyn");
                if (p2 == player) {
                    List<Button> buttons2 = new ArrayList<>();
                    buttons2.add(Buttons.green(
                            player.factionButtonChecker() + "planetAbilityExhaust_thundersedge",
                            Msg.of("common.teGeneral.thundersEdge.ability.button"),
                            Lang.of(game)));
                    buttons2.add(Buttons.declineDeleteButtons(Lang.of(game)));
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Msg.of("common.canUseButtonUseTe").build(game),
                            buttons2);
                }
            }
        }

        if (newMessage != null) {
            List<List<ActionRow>> partitions = MessageHelper.getPartitionedButtonLists(newButtons);
            if (partitions.size() > 1) {
                // too many buttons to fit one message's component limit, so send them split up instead
                ButtonHelper.deleteMessage(event);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), newMessage, newButtons);
            } else {
                // edit the message with the new partX buttons
                event.getMessage()
                        .editMessage(newMessage)
                        .setComponents(ButtonHelper.turnButtonListIntoActionRowList(newButtons))
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
    }
}
