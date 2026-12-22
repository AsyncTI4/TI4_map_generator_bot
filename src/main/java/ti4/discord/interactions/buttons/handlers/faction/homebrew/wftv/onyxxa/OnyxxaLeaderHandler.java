package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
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
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RelicHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.RemoveCommandCounterService;
import ti4.service.combat.StartCombatService;
import ti4.service.fow.FOWPlusService;
import ti4.service.leader.UnlockLeaderService;

@UtilityClass
public class OnyxxaLeaderHandler {

    public static final String KREEL = "onyxxacommander";
    public static final String KREEL_LEGACY = "onyxxacommander_legacy";

    public static List<Button> agentMoveShipButtons(Game game, Player targetPlayer) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasShipsInSystem(targetPlayer, tile)) {
                buttons.add(Buttons.green(
                        "moveShipToAdjacentSystemStep2_" + tile.getPosition() + "_agent",
                        tile.getRepresentationForButtons(game, targetPlayer)));
            }
        }
        return buttons;
    }

    // Commander: Strategist Kreel — unlock condition:
    // "Resolve the primary ability of a strategy card in 1 of your neighbors' play areas."
    public static void checkCommanderUnlock(Game game, Player player, Player holder) {
        if (!player.getAbilityNeighbours().contains(holder)) return;
        Stream.of(KREEL, KREEL_LEGACY)
                .filter(player::hasLeader)
                .filter(commander -> !player.hasLeaderUnlocked(commander))
                .findFirst()
                .ifPresent(commander -> UnlockLeaderService.unlockLeader(commander, game, player));
    }

    public static void onDrawRelic(Player player) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + ", gain 1 command token from _Strategist Kreel_.",
                ButtonHelper.getGainCCButtons(player));
    }

    public static void onGainFracturePlanet(
            GenericInteractionCreateEvent event, Player player, Game game, Player previousOwner) {
        if (previousOwner != null && "onyxxa".equals(previousOwner.getFaction())) return;
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation(false, false) + " gains 1 relic from _Strategist Kreel_.");
        RelicHelper.drawRelicAndNotify(player, event, game);
    }

    public static void postLegacyHeroMoveShipButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasActualShipsInSystem(player, tile)) {
                buttons.add(Buttons.green(
                        "moveShipToAdjacentSystemStep2_" + tile.getPosition() + "_combat",
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        buttons.add(Buttons.red("onyxxaHeroDone", "Done"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", please use buttons to resolve your _Continental Drift_ hero ability.",
                buttons);
    }

    @ButtonHandler("onyxxaHeroDone")
    public static void legacyHeroDone(ButtonInteractionEvent event, Player player, Game game) {
        ButtonHelper.deleteMessage(event);
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasActualShipsInSystem(player, tile)
                    && FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
                StartCombatService.combatCheck(game, event, tile);
            }
        }
    }

    public static void startHero(Game game, Player player) {
        List<Button> buttons = ButtonHelper.getTilesWithYourCC(player, game, null).stream()
                .filter(tile -> !FOWPlusService.preventRemovingCCFromTile(game, player, tile))
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + "onyxxaHeroRemoveToken_" + tile.getPosition(),
                        Msg.of("common.removeToken.button")
                                .with("system", tile.getRepresentationForButtons(game, player))
                                .build(game)))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " has no command tokens on the game board to remove, so _Petrification_ places no command tokens.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", please choose 1 of your command tokens to remove from the game board for _Petrification_.",
                buttons);
    }

    @ButtonHandler("onyxxaHeroRemoveToken_")
    public static void removeHeroToken(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.replace("onyxxaHeroRemoveToken_", ""));
        RemoveCommandCounterService.fromTile(player.getColor(), tile, game);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.onyxxaLeader.removedTheirCommandTokenFromWith")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game));
        offerHeroPlayerChoice(game, player, null);
    }

    private static void offerHeroPlayerChoice(Game game, Player player, String firstFaction) {
        String alreadyChosen = firstFaction == null ? "" : "_" + firstFaction;
        List<Button> buttons = new ArrayList<>();
        for (Player target : game.getRealPlayers()) {
            if (target == player || FoWHelper.factionOrColorForButtonId(target).equals(firstFaction)) continue;
            if (heroTokenSystems(game, player, target).isEmpty()) continue;
            buttons.add(FoWHelper.fogSafeTargetButton(
                    player.factionButtonChecker() + "onyxxaHeroChoosePlayer_"
                            + FoWHelper.factionOrColorForButtonId(target) + alreadyChosen,
                    "green",
                    target,
                    player));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " has no other player left whose command token can be placed in a system that contains their units.");
            return;
        }
        String which = firstFaction == null ? "first" : "second";
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", please choose the " + which
                        + " player to place a command token from their reinforcements.",
                buttons);
    }

    private static List<Tile> heroTokenSystems(Game game, Player player, Player target) {
        return game.getTileMap().values().stream()
                .filter(tile -> FoWHelper.playerHasUnitsInSystem(player, tile))
                .filter(tile -> !CommandCounterHelper.hasCC(target, tile))
                .toList();
    }

    @ButtonHandler("onyxxaHeroChoosePlayer_")
    public static void chooseHeroPlayer(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        String[] parts = buttonID.replace("onyxxaHeroChoosePlayer_", "").split("_");
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        String alreadyChosen = parts.length > 1 ? "_" + parts[1] : "";
        List<Button> buttons = heroTokenSystems(game, player, target).stream()
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + "onyxxaHeroPlaceToken_"
                                + FoWHelper.factionOrColorForButtonId(target) + "_" + tile.getPosition()
                                + alreadyChosen,
                        tile.getRepresentationForButtons(game, player)))
                .toList();
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", please choose a system that contains your units to place "
                        + targetName(game, target, player) + "'s command token in.",
                buttons);
    }

    @ButtonHandler("onyxxaHeroPlaceToken_")
    public static void placeHeroToken(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        String[] parts = buttonID.replace("onyxxaHeroPlaceToken_", "").split("_");
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        Tile tile = game.getTileByPosition(parts[1]);
        boolean firstPlacement = parts.length == 2;
        CommandCounterHelper.addCC(event, target, tile);
        Helper.isCCCountCorrect(target);
        ButtonHelper.deleteMessage(event);
        FoWHelper.notifyPlayerAndAffectedInFog(
                game,
                player,
                Msg.of("homebrew.onyxxaLeader.placedACommandTokenFromS")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with(
                                "player2",
                                (game.isFowMode() ? targetName(game, target, player) : target.getRepresentation()))
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game),
                target,
                Msg.of("homebrew.onyxxaLeader.placed1OfYourCommandTokens")
                        .withPlayer(target, PlayerForm.UNFOGGED)
                        .with("foWHelper", FoWHelper.actorOrAnon(game, player, "someone"))
                        .with("system", tile.getRepresentationForButtons(game, target))
                        .build(game));
        if (firstPlacement) {
            offerHeroPlayerChoice(game, player, FoWHelper.factionOrColorForButtonId(target));
        }
    }

    private static String targetName(Game game, Player target, Player viewer) {
        return FoWHelper.identityOrColorIfCanSeeStats(game, target, viewer, target.getRepresentationNoPing());
    }
}
