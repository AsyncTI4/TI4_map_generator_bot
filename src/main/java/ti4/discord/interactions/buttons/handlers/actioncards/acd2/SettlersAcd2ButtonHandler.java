package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
class SettlersAcd2ButtonHandler {

    private static final UnitType[] GROUND_UNITS = {UnitType.Infantry, UnitType.Mech, UnitType.Pds, UnitType.Spacedock};

    @ButtonHandler("resolveSettlers")
    public static void resolveSettlers(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player target : game.getRealPlayers()) {
            if (target != player && !settlersPlanets(game, target).isEmpty()) {
                buttons.add(FoWHelper.fogSafeTargetButton(
                        player.factionButtonChecker() + "settlersPlayer_" + target.getFaction(), "gray", target));
            }
        }
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.settlersAcd2.noTargets")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.settlersAcd2.chooseTarget")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("settlersPlayer_")
    public static void resolveSettlersPlayer(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player target = game.getPlayerFromColorOrFaction(buttonID.replace("settlersPlayer_", ""));
        ButtonHelper.deleteMessage(event);
        if (target == null || target == player) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "settlers")),
                    game);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (String planet : settlersPlanets(game, target)) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "settlersChoose_" + target.getFaction() + "_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.settlersAcd2.targetHasNoPlanets")
                            .withPlayer(target, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game));
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.settlersAcd2.choosePlanet")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game),
                buttons);
    }

    @ButtonHandler("settlersChoose_")
    public static void resolveSettlersChoose(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("settlersChoose_", "").split("_", 2);
        Player target = parts.length < 2 ? null : game.getPlayerFromColorOrFaction(parts[0]);
        String planet = parts.length < 2 ? null : parts[1];
        ButtonHelper.deleteMessage(event);
        if (target == null || target == player || !settlersPlanets(game, target).contains(planet)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.there").with("card", Arg.model(ModelType.ACTION_CARD, "settlers")),
                    game);
            return;
        }

        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                target.factionButtonChecker() + "settlersConsent_allow_" + player.getFaction() + "_" + planet,
                Msg.of("ac.settlersAcd2.allow.button"),
                game));
        buttons.add(Buttons.red(
                target.factionButtonChecker() + "settlersConsent_refuse_" + player.getFaction() + "_" + planet,
                Msg.of("ac.settlersAcd2.refuse.button"),
                game));
        MessageHelper.sendMessageToChannelWithButtons(
                target.getCorrectChannel(),
                Msg.of("ac.settlersAcd2.playedSettlersTargetingYourUnitsOn")
                        .withPlayer(target, PlayerForm.UNFOGGED)
                        .with("player2", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game),
                buttons);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.settlersAcd2.waiting")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game));
    }

    @ButtonHandler("settlersConsent_")
    public static void resolveSettlersConsent(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("settlersConsent_", "").split("_", 3);
        if (parts.length < 3) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String choice = parts[0];
        Player acting = game.getPlayerFromColorOrFaction(parts[1]);
        String planet = parts[2];
        Tile tile = game.getTileFromPlanet(planet);
        ButtonHelper.deleteMessage(event);
        if (acting == null || tile == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "settlers")),
                    game);
            return;
        }

        if ("allow".equals(choice)) {
            game.setStoredValue("coexistFlag", "yes");
            AddUnitService.addUnits(event, tile, game, acting.getColor(), "2 infantry " + planet);
            game.removeStoredValue("coexistFlag");
            ButtonHelperAbilities.oceanBoundCheck(game);
            MessageHelper.sendMessageToChannel(
                    acting.getCorrectChannel(),
                    Msg.of("ac.settlersAcd2.allowedSettlersPlaced2InfantryInto")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("player2", Arg.player(acting, PlayerForm.REPRESENTATION_NO_PING))
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game));
            return;
        }

        Player controller = game.getPlayerThatControlsPlanet(planet);
        if (controller != null) {
            controller.exhaustPlanet(planet);
        }
        MessageHelper.sendMessageToChannel(
                acting.getCorrectChannel(),
                Msg.of("ac.settlersAcd2.refusedSettlersAndExhausted")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game));
        sendSettlersDestroyButtons(acting, game, player, planet, 2);
    }

    @ButtonHandler("settlersDestroy_")
    public static void resolveSettlersDestroy(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("settlersDestroy_", "").split("_", 4);
        if (parts.length < 4) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        int remaining;
        try {
            remaining = Integer.parseInt(parts[0]);
        } catch (NumberFormatException e) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        Player target = game.getPlayerFromColorOrFaction(parts[1]);
        UnitType type = UnitType.valueOf(parts[2]);
        String planet = parts[3];
        Tile tile = game.getTileFromPlanet(planet);
        Planet uH = game.getUnitHolderFromPlanet(planet);
        ButtonHelper.deleteMessage(event);
        if (target == null || tile == null || uH == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "settlers")),
                    game);
            return;
        }

        RemoveUnitService.removeUnit(event, tile, game, target, uH, type, 1);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.settlersAcd2.destroyed1BelongingToOnFor")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with(
                                "unit",
                                Msg.of("common.unitType.name")
                                        .with("unit", type.plainName())
                                        .with("name", type.humanReadableName()))
                        .with("player2", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING))
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game));

        if (remaining > 1) {
            sendSettlersDestroyButtons(player, game, target, planet, remaining - 1);
        }
    }

    private static void sendSettlersDestroyButtons(
            Player acting, Game game, Player target, String planet, int remaining) {
        Planet uH = game.getUnitHolderFromPlanet(planet);
        if (uH == null) {
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (UnitType type : GROUND_UNITS) {
            int count = uH.getUnitCount(type, target);
            if (count > 0) {
                buttons.add(Buttons.red(
                        acting.factionButtonChecker() + "settlersDestroy_" + remaining + "_" + target.getFaction() + "_"
                                + type.name() + "_" + planet,
                        Msg.of("ac.settlersAcd2.destroy.button")
                                .with(
                                        "unit",
                                        Msg.of("common.unitType.name")
                                                .with("unit", type.plainName())
                                                .with("name", type.humanReadableName()))
                                .with("count", count),
                        game));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    acting.getCorrectChannel(),
                    Msg.of("ac.settlersAcd2.hasNoUnitsLeftToDestroy")
                            .withPlayer(target, PlayerForm.REPRESENTATION_NO_PING)
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game));
            return;
        }
        buttons.add(Buttons.gray("deleteButtons", Msg.of("ac.effect.done.button"), Lang.of(game)));

        MessageHelper.sendMessageToChannelWithButtons(
                acting.getCorrectChannel(),
                Msg.of("ac.settlersAcd2.chooseOfSUnitsToDestroy")
                        .withPlayer(acting, PlayerForm.UNFOGGED)
                        .with("count", remaining)
                        .with("player2", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING))
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game),
                buttons);
    }

    private static Set<String> settlersPlanets(Game game, Player target) {
        Set<String> planets = new LinkedHashSet<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile == null) continue;
            for (Planet uH : tile.getPlanetUnitHolders()) {
                if (!uH.isHomePlanet(game)
                        && ButtonHelper.getPlayersWithUnitsOnAPlanet(game, uH).contains(target)) {
                    planets.add(uH.getName());
                }
            }
        }
        return planets;
    }
}
