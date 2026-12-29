package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsTEButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.combat.StartCombatService;
import ti4.service.leader.CommanderUnlockCheckService;

@UtilityClass
public class ResonanceGeneratorService {

    private String resonanceRep(Game game) {
        return Mapper.getBreakthrough("crimsonbt").getNameRepresentation(Lang.of(game));
    }

    private void checkCrimsonCommanderUnlock(Game game, Player player, Tile tile) {
        if (player.hasLeader("crimsoncommander") && !player.hasLeaderUnlocked("crimsoncommander")) {
            for (Player p2 : game.getRealPlayersNNeutral()) {
                if (p2 == player) continue;
                if (tile.containsPlayersUnits(p2)) {
                    CommanderUnlockCheckService.checkPlayer(player, "crimson");
                    for (Player p : game.getRealPlayers()) {
                        StartCombatService.offerRedGhostCommanderButtons(p, game, tile);
                    }
                    break;
                }
            }
        }
    }

    private static Button deleteButton(Game game, Player player) {
        return Buttons.red(
                player.factionButtonChecker() + "deleteButtons",
                Msg.of("common.deleteTheseButtons.button"),
                Lang.of(game));
    }

    public void postInitialButtons(GenericInteractionCreateEvent event, Game game, Player player) {
        // not having a breach is not *technically* required, but like, why would you place an active breach if you can
        // instead flip the one there ??
        Predicate<Tile> unitsAndNoBreach = Tile.tileHasPlayerUnits(player)
                .and(Tile.tileHasBreach().negate())
                .and(tile -> !tile.isHomeSystem(game));
        List<Button> place =
                ButtonHelper.getTilesWithPredicateForAction(player, game, "placeBreach", unitsAndNoBreach, false);
        List<Button> flip =
                ButtonHelper.getTilesWithPredicateForAction(player, game, "flipBreach", Tile.tileHasBreach(), false);

        List<Button> buttons = new ArrayList<>();
        place.stream()
                .map(button -> button.withLabel(Msg.of("faction.resonanceGenerator.place.button")
                        .with("tile", button.getLabel())
                        .build(game)))
                .forEach(buttons::add);
        flip.stream()
                .map(button -> button.withLabel(Msg.of("faction.resonanceGenerator.flip.button")
                        .with("tile", button.getLabel())
                        .build(game)))
                .map(button -> button.withStyle(ButtonStyle.PRIMARY))
                .forEach(buttons::add);
        buttons.add(deleteButton(game, player));

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("faction.chooseTilePlaceFlipBreach").build(game),
                buttons);
    }

    @ButtonHandler("flipBreach_")
    private static void resolveFlipBreach(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String active = Constants.TOKEN_BREACH_ACTIVE, inactive = Constants.TOKEN_BREACH_INACTIVE;
        String pos = buttonID.replace("flipBreach_", "");
        Tile tile = game.getTileByPosition(pos);
        UnitHolder space = tile.getUnitHolders().get(Constants.SPACE);

        // TODO: JAZZ - idk if you can have multiple, but just prefer flipping inactive for now
        String oldState, newState;
        if (space.getTokenList().contains(inactive)) {
            space.removeToken(inactive);
            space.addToken(active);
            oldState = "inactive";
            newState = "active";
        } else {
            space.removeToken(active);
            space.addToken(inactive);
            oldState = "active";
            newState = "inactive";
        }

        String msg = Msg.of("faction.resonanceGenerator.flipped")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("from", oldState)
                .with("to", newState)
                .with("tile", tile.getRepresentationForButtons(game, player))
                .build(game);
        // msg += " using " + resonanceRep() + ".";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        if (Constants.TOKEN_BREACH_ACTIVE.equals(newState)) {
            MonumentsTEButtonHandler.offerCrimsonMonumentHit(game, tile);
        }
        ButtonHelper.deleteMessage(event);
    }

    public static void checkBreachLimit(Player player, Game game) {
        int totalBreaches = (int) game.getTileMap().values().stream()
                .flatMap(t -> t.getUnitHolders().values().stream())
                .flatMap(uh -> uh.getTokenList().stream())
                .filter(tok -> Constants.TOKEN_BREACH_ACTIVE.equals(tok) || Constants.TOKEN_BREACH_INACTIVE.equals(tok))
                .count();
        if (totalBreaches > 7) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("faction.resonanceGenerator.tooMany")
                            .withPlayer(player)
                            .build(game));
            sendRemoveBreachButtons(player, game);
        }
    }

    public static void sendRemoveBreachButtons(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_BREACH_INACTIVE)) {
                String pos = tile.getPosition();
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + "removeBreach_" + pos,
                        Msg.of("common.resonanceGenerator.remove.button")
                                .with("tile", tile.getRepresentationForButtons(game, player)),
                        Lang.of(game)));
            }
        }
        buttons.add(deleteButton(game, player));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("faction.resonanceGenerator.selectInactiveBreachRemove").build(game),
                buttons);
    }

    @ButtonHandler("placeBreach_")
    private static void resolvePlaceBreach(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.replace("placeBreach_", "");
        boolean exile = pos.contains("_");
        if (exile) {
            pos = pos.split("_")[0];
        }
        Tile tile = game.getTileByPosition(pos);
        UnitHolder space = tile.getUnitHolders().get(Constants.SPACE);

        // TODO: JAZZ - idk if you can have multiple, so don't double add for now
        boolean placedActive = !space.getTokenList().contains(Constants.TOKEN_BREACH_ACTIVE);
        if (placedActive) {
            space.addToken(Constants.TOKEN_BREACH_ACTIVE);
        }

        String msg = Msg.of("faction.resonanceGenerator.placedActive")
                .with("tile", tile.getDetailedDescription(Lang.of(game)))
                .with("exile", Arg.yesNo(exile))
                .with("name", exile ? "" : resonanceRep(game))
                .build(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        checkCrimsonCommanderUnlock(game, player, tile);
        if (placedActive) {
            MonumentsTEButtonHandler.offerCrimsonMonumentHit(game, tile);
        }
        ButtonHelper.deleteMessage(event);
        checkBreachLimit(player, game);
    }

    @ButtonHandler("placeInactiveBreach_")
    private static void resolvePlaceInactiveBreach(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.replace("placeInactiveBreach_", "");
        Tile tile = game.getTileByPosition(pos);
        UnitHolder space = tile.getUnitHolders().get(Constants.SPACE);

        // TODO: JAZZ - idk if you can have multiple, so don't double add for now
        if (!space.getTokenList().contains(Constants.TOKEN_BREACH_INACTIVE)) {
            space.addToken(Constants.TOKEN_BREACH_INACTIVE);
        }

        String msg = Msg.of("faction.resonanceGenerator.placedInactive")
                .with("tile", tile.getRepresentation(Lang.of(game)))
                .build(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        checkCrimsonCommanderUnlock(game, player, tile);
        ButtonHelper.deleteMessage(event);
        checkBreachLimit(player, game);
    }
}
