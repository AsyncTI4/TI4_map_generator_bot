package ti4.helpers.thundersedge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.RegexHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.ActionCardModel;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ColorEmojis;
import ti4.service.regex.RegexService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

public final class TeHelperAgents {

    public static List<Button> drawRalNelAgentCards(Game game, Player player) {
        Map<String, Integer> acsBefore = new HashMap<>(player.getActionCards());
        ActionCardHelper.drawActionCards(player, 2);
        Map<String, Integer> acsAfter = new HashMap<>(player.getActionCards());

        List<Button> buttons = new ArrayList<>();
        List<String> newACs = acsAfter.keySet().stream()
                .filter(key -> !acsBefore.containsKey(key))
                .toList();
        for (String ac : newACs) {
            ActionCardModel model = Mapper.getActionCard(ac);
            buttons.add(Buttons.red(
                    "handleRalNelAgent_" + ac, model.localizedName(Lang.of(game)), CardEmojis.getACEmoji(game)));
        }
        return buttons;
    }

    @ButtonHandler("handleRalNelAgent_")
    private static void handleRalNelAgent(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String part1 = "handleRalNelAgent_" + RegexHelper.acRegex(game, player);
        RegexService.runMatcher(part1, buttonID, matcher -> {
            String acID = matcher.group("ac");
            String msg = Msg.of("faction.ralnelAgent.chooseRecipient")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .with("card", Arg.model(ModelType.ACTION_CARD, acID))
                    .build(game);
            List<Button> buttons = new ArrayList<>();
            String prefix = "handleRalNelAgentPt2_" + acID + "_";
            for (Player p2 : game.getRealPlayers()) {
                String label = game.isFowMode() ? p2.getColor() : p2.getFlexibleDisplayName();
                String emoji = game.isFowMode()
                        ? ColorEmojis.getColorEmoji(p2.getColor()).toString()
                        : p2.getFactionEmoji();
                buttons.add(Buttons.gray(prefix + p2.getFaction(), label, emoji));
            }
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
            ButtonHelper.deleteMessage(event);
        });
    }

    @ButtonHandler("handleRalNelAgentPt2_")
    private static void handleRalNelAgentPart2(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex =
                "handleRalNelAgentPt2_" + RegexHelper.acRegex(game, player) + "_" + RegexHelper.factionRegex(game);
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String acID = matcher.group("ac");
            String faction = matcher.group("faction");
            Player p2 = game.getPlayerFromColorOrFaction(faction);
            if (p2 != null) {
                ActionCardHelper.sendActionCard(event, game, player, game.getPlayerFromColorOrFaction(faction), acID);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("faction.ralnelAgent.sentCard")
                                .withPlayer(player, PlayerForm.UNFOGGED)
                                .with("target", Arg.player(p2))
                                .build(game));
                if (game.isFowMode())
                    MessageHelper.sendMessageToChannel(
                            p2.getCorrectChannel(),
                            Msg.of("faction.ralnelAgent.sentCard")
                                    .with(
                                            "player",
                                            FoWHelper.identityOrColorIfCanSeeStats(
                                                    game, player, p2, player.getRepresentation()))
                                    .with("target", Arg.player(p2, PlayerForm.UNFOGGED))
                                    .build(game));
            } else {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("leader.errorPlayer2Null").build(game));
            }
            ButtonHelper.deleteMessage(event);
        });
    }

    @ButtonHandler("handleCrimsonAgent_")
    private static void handleCrimsonAgent(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String prefix = buttonID + "_";
        Predicate<Tile> pred = t -> t.containsPlayersUnitsWithModelCondition(player, UnitModel::getIsShip);

        String part1 = "handleCrimsonAgent";
        String part2 = part1 + "_" + RegexHelper.posRegex(game, "tileA");
        String part3 = part2 + "_" + RegexHelper.unitTypeRegex("unitA");
        String part4 = part3 + "_" + RegexHelper.posRegex(game, "tileB");
        String part5 = part4 + "_" + RegexHelper.unitTypeRegex("unitB");

        Matcher matcher;
        String newMessage = null;
        List<Button> newButtons = new ArrayList<>();
        if ((matcher = Pattern.compile(part2).matcher(buttonID)).matches()) {
            Tile from = game.getTileByPosition(matcher.group("tileA"));
            newMessage = Msg.of("leader.youAreSwappingFromPleaseChoose")
                    .withPlayer(player)
                    .with("system", from.getRepresentationForButtons(game, player))
                    .build(game);

            UnitHolder space = from.getSpaceUnitHolder();
            Set<UnitKey> keys = space.getUnitsByState().keySet().stream()
                    .filter(unit -> space.getUnitCount(unit) > 0)
                    .filter(player::unitBelongsToPlayer)
                    .filter(uk -> player.getUnitFromUnitKey(uk).getIsShip())
                    .collect(Collectors.toSet());
            keys.stream()
                    .map(uk -> Buttons.blue(prefix + uk.asyncID(), uk.unitType().humanReadableName(), uk.unitEmoji()))
                    .forEach(newButtons::add);

        } else if ((matcher = Pattern.compile(part3).matcher(buttonID)).matches()) {
            Tile from = game.getTileByPosition(matcher.group("tileA"));
            UnitType unitType = Units.findUnitType(matcher.group("unitA"));

            newMessage = Msg.of("leader.youAreSwappingAFrom")
                    .withPlayer(player)
                    .with(
                            "unit",
                            Msg.of("common.unitType.name")
                                    .with("unit", unitType.plainName())
                                    .with("name", unitType.humanReadableName()))
                    .with("system", from.getRepresentationForButtons(game, player))
                    .build(game);
            newMessage += Msg.of("leader.otherSystem").build(game);
            newButtons = ButtonHelper.getTilesWithPredicateForAction(player, game, buttonID, pred, false);

        } else if ((matcher = Pattern.compile(part4).matcher(buttonID)).matches()) {
            Tile from = game.getTileByPosition(matcher.group("tileA"));
            UnitType unitType = Units.findUnitType(matcher.group("unitA"));
            Tile to = game.getTileByPosition(matcher.group("tileB"));

            newMessage = Msg.of("leader.youAreSwappingAFrom2")
                    .withPlayer(player)
                    .with(
                            "unit",
                            Msg.of("common.unitType.name")
                                    .with("unit", unitType.plainName())
                                    .with("name", unitType.humanReadableName()))
                    .with("system", from.getRepresentationForButtons(game, player))
                    .build(game);
            newMessage += Msg.of("leader.nyouAreSwappingToPleaseChoose")
                    .with("system", to.getRepresentationForButtons(game, player))
                    .build(game);

            UnitHolder space = to.getSpaceUnitHolder();
            Set<UnitKey> keys = space.getUnitsByState().keySet().stream()
                    .filter(unit -> space.getUnitCount(unit) > 0)
                    .filter(player::unitBelongsToPlayer)
                    .filter(uk -> player.getUnitFromUnitKey(uk).getIsShip())
                    .collect(Collectors.toSet());
            keys.stream()
                    .map(uk -> Buttons.blue(prefix + uk.asyncID(), uk.unitType().humanReadableName(), uk.unitEmoji()))
                    .forEach(newButtons::add);

        } else if ((matcher = Pattern.compile(part5).matcher(buttonID)).matches()) {
            Tile tileA = game.getTileByPosition(matcher.group("tileA"));
            Tile tileB = game.getTileByPosition(matcher.group("tileB"));
            String unitA = matcher.group("unitA");
            String unitB = matcher.group("unitB");
            UnitType unitTypeA = Units.findUnitType(unitA);
            UnitType unitTypeB = Units.findUnitType(unitB);

            // remove the units
            RemoveUnitService.removeUnits(event, tileA, game, player.getColor(), unitA);
            RemoveUnitService.removeUnits(event, tileB, game, player.getColor(), unitB);

            // add the units
            AddUnitService.addUnits(event, tileB, game, player.getColor(), unitA);
            AddUnitService.addUnits(event, tileA, game, player.getColor(), unitB);

            String message = Msg.of("leader.swapped").withPlayer(player).build(game);
            message += Msg.of("leader.shipLocation")
                    .with(
                            "unit",
                            Msg.of("common.unitType.name")
                                    .with("unit", unitTypeA.plainName())
                                    .with("name", unitTypeA.humanReadableName()))
                    .with("system", tileA.getRepresentationForButtons(game, player))
                    .build(game);
            message += Msg.of("leader.shipLocation")
                    .with(
                            "unit",
                            Msg.of("common.unitType.name")
                                    .with("unit", unitTypeB.plainName())
                                    .with("name", unitTypeB.humanReadableName()))
                    .with("system", tileB.getRepresentationForButtons(game, player))
                    .build(game);

            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            ButtonHelper.deleteMessage(event);
        }

        if (newMessage != null) {
            // edit the message with the new partX buttons
            event.getMessage()
                    .editMessage(newMessage)
                    .setComponents(ButtonHelper.turnButtonListIntoActionRowList(newButtons))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }
}
