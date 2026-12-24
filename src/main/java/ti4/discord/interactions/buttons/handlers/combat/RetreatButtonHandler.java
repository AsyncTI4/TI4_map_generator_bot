package ti4.discord.interactions.buttons.handlers.combat;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.contest.replay.service.CombatReplayService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.vaylerian.VaylerianPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.WftvMonumentsHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thirtyk.ThirtyKExploreHooks;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.BreakthroughModel;
import ti4.model.Mapper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.fow.FOWCombatThreadMirroring;
import ti4.service.fow.LoreService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.planet.AsgardLegendaryService;
import ti4.service.tactical.TacticalMessages;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.spring.context.SpringContext;

@UtilityClass
class RetreatButtonHandler {

    @ButtonHandler("retreat_")
    public static void retreat(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String pos = buttonID.split("_")[1];
        boolean skilled = false;
        boolean feint = false;
        boolean ebbingFlow = buttonID.contains("hydromorphicEbbing");
        if (buttonID.contains("skilled")) {
            if (game.isTwilightsFallMode()) {
                feint = true;
            }
            skilled = true;
            ButtonHelper.deleteMessage(event);
        }
        if (ebbingFlow) {
            skilled = true;
            ButtonHelper.deleteMessage(event);
        }
        if (buttonID.contains("foresight")) {
            if (!game.isTwilightsFallMode()) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        text(
                                withPlayer(
                                                Msg.of("combat.retreat.foresight"),
                                                player,
                                                PlayerForm.FACTION_EMOJI_OR_COLOR)
                                        .with("emoji", Arg.raw(FactionEmojis.Naalu.toString())),
                                player,
                                game));
                player.setStrategicCC(player.getStrategicCC() - 1);
            }
            skilled = true;
        }

        if (buttonID.contains("gheminabt")) {
            String btID = "gheminabt";
            Player p1 = player;
            BreakthroughModel btModel = Mapper.getBreakthrough(btID);
            p1.getBreakthroughExhausted().put(btID, true);
            String message = p1.getRepresentation() + " exhausted _" + btModel.getName() + "_ to immediately retreat.";
            MessageHelper.sendMessageToChannelWithEmbed(
                    p1.getCorrectChannel(), message, btModel.getRepresentationEmbed());
        }

        String message =
                text(withPlayer(Msg.of("combat.retreat.chooseSystem"), player, PlayerForm.UNFOGGED), player, game);
        List<Button> retreatButtons =
                ButtonHelperModifyUnits.getRetreatSystemButtons(player, game, pos, skilled, feint);
        if (ebbingFlow) {
            retreatButtons = retreatButtons.stream()
                    .map(button -> button.withCustomId(button.getCustomId() + "_hydromorphicEbbing"))
                    .toList();
        }
        if (retreatButtons.isEmpty()) {
            message = text(
                    withPlayer(Msg.of("combat.retreat.noValidSystems"), player, PlayerForm.UNFOGGED), player, game);
        }
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, retreatButtons);

        if (game.getTileByPosition(pos).isGravityRift()
                && !AsgardLegendaryService.isBifrostBridgeActive(game, player)
                && !player.hasRelic("circletofthevoid")
                && !player.hasTech("tf-crucible")) {
            Button rift = Buttons.green(
                    player.factionButtonChecker() + "getRiftButtons_" + pos,
                    Msg.of("combat.retreat.riftUnits.button"),
                    TacticalMessages.lang(player),
                    MiscEmojis.GravityRift);
            List<Button> buttons = new ArrayList<>();
            buttons.add(rift);
            String message2 = text(
                    withPlayer(Msg.of("combat.retreat.riftBeforeRetreating"), player, PlayerForm.UNFOGGED),
                    player,
                    game);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message2, buttons);
        }
    }

    @ButtonHandler("retreatUnitsFrom_")
    public static void retreatUnitsFrom(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String both = buttonID.replace("retreatUnitsFrom_", "");
        String pos1 = both.split("_")[0];
        String pos2 = both.split("_")[1];
        if (player.hasUnlockedBreakthrough("kalorabt")) {
            KaloraBreakthroughHandler.bypassOperationsRetreat(player, game, game.getTileByPosition(pos1), event);
        }
        ThirtyKExploreHooks.beforeRetreatInto(game, player, game.getTileByPosition(pos2));
        WftvMonumentsHandler.resolveQueensMemoryOnRetreat(event, game, player, pos1, pos2);
        ButtonHelperModifyUnits.retreatSpaceUnits(buttonID, event, game, player);
        if (buttonID.contains(VaylerianPromissoryHandler.RETREAT_MARKER)) {
            Tile destination = game.getTileByPosition(pos2);
            if (destination != null && !CommandCounterHelper.hasCC(player, destination)) {
                CommandCounterHelper.addCC(event, player, destination);
            }
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                text(
                        withPlayer(Msg.of("combat.retreat.retreatedSpaceTo"), player, PlayerForm.REPRESENTATION_NO_PING)
                                .with(
                                        "system",
                                        Arg.raw(game.getTileByPosition(pos2)
                                                .getRepresentationForButtons(game, player))),
                        player,
                        game));
        SpringContext.getBean(CombatReplayService.class)
                .mirrorRetreatResolved(
                        game,
                        player,
                        game.getTileByPosition(pos2).getRepresentationForButtons(game, player),
                        event.getChannel().getName());
        LoreService.showSystemLore(player, game, pos2, LoreService.TRIGGER.CONTROLLED);
        CommanderUnlockCheckService.checkPlayer(player, "kalora");
        if (player.hasAbility("carapace_regeneration")) {
            KaloraAbilityHandler.carapaceRegeneration(player, game.getTileByPosition(pos2), event);
        }
        FOWCombatThreadMirroring.mirrorMessage(
                event,
                game,
                withPlayer(Msg.of("combat.mirror.retreatedSpace"), player, PlayerForm.REPRESENTATION_NO_PING));
        String message = text(
                withPlayer(Msg.of("combat.retreat.chooseGroundForces"), player, PlayerForm.UNFOGGED), player, game);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                message,
                ButtonHelperModifyUnits.getRetreatingGroundTroopsButtons(player, game, pos1, pos2));
        Tile oldTile = game.getTileFromPlanet("avernus");
        if (player.hasUnlockedBreakthrough("muaatbt")
                && CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Warsun)
                        .contains(game.getTileByPosition(pos2))
                && game.getTileByPosition(pos1) == oldTile) {

            List<Button> breakthroughButtons = new ArrayList<>();
            breakthroughButtons.add(Buttons.blue(
                    player.factionButtonChecker() + "moveAvernus_" + pos2,
                    Msg.of("combat.retreat.avernus.button"),
                    TacticalMessages.lang(player),
                    FactionEmojis.Muaat));
            breakthroughButtons.add(Buttons.DECLINE_DELETE_BUTTONS);
            String breakthroughMessage = text(
                    withPlayer(Msg.of("combat.retreat.moveAvernus"), player, PlayerForm.UNFOGGED)
                            .with(
                                    "system",
                                    Arg.raw(game.getTileByPosition(pos2).getRepresentationForButtons(game, player))),
                    player,
                    game);
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(), breakthroughMessage, breakthroughButtons);
        }

        if (player.ownsUnit("greentf_flagship")
                && CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Flagship)
                        .contains(game.getTileByPosition(pos2))
                && Helper.getProductionValue(player, game, game.getTileByPosition(pos1), false) > 0) {
            List<Button> flagButtons = new ArrayList<>();
            flagButtons.add(Buttons.blue(
                    player.factionButtonChecker() + "anarchy7Build_" + pos1,
                    Msg.of("combat.retreat.buildIn.button").with("tile", Arg.raw(pos1)),
                    TacticalMessages.lang(player),
                    FactionEmojis.Muaat));
            flagButtons.add(Buttons.DECLINE_DELETE_BUTTONS);
            String flagMessage = text(
                    withPlayer(Msg.of("combat.retreat.buildWhereFlagshipLeft"), player, PlayerForm.UNFOGGED),
                    player,
                    game);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), flagMessage, flagButtons);
        }

        ButtonHelper.deleteMessage(event);
    }

    private static Msg withPlayer(Msg msg, Player player, PlayerForm form) {
        return msg.with("player", Arg.player(player, form));
    }

    private static String text(Msg msg, Player player, Game game) {
        return TacticalMessages.build(msg, player);
    }
}
