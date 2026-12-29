package ti4.discord.interactions.buttons.handlers.faction.discordantstars.veldyr;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.unit.MoveUnitService;

@UtilityClass
public class VeldyrUnitHandler {
    public static void offerMechReplacement(Game game, Tile tile) {
        if (tile == null) return;
        for (Player owner : game.getRealPlayers()) {
            if (!owner.hasUnit("veldyr_mech")
                    || tile.getPlanetUnitHolders().stream()
                            .noneMatch(planet -> planet.getUnitCount(UnitType.Mech, owner) > 0)) continue;
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCorrectChannel(),
                    Msg.of("homebrew.auroraStormcaller.offer").withPlayer(owner).build(game),
                    List.of(
                            Buttons.green(
                                    owner.factionButtonChecker() + "veldyrMechChoose_" + tile.getPosition(),
                                    Msg.of("homebrew.auroraStormcaller.replace.button"),
                                    Lang.of(game),
                                    FactionEmojis.veldyr),
                            Buttons.declineDeleteButtons(Lang.of(game))));
        }
    }

    @ButtonHandler("veldyrMechChoose_")
    public static void chooseMechs(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring("veldyrMechChoose_".length()));
        if (tile == null || !player.hasUnit("veldyr_mech")) return;
        List<Button> buttons = new ArrayList<>();
        for (Planet planet : tile.getPlanetUnitHolders()) {
            int count = planet.getUnitCount(UnitType.Mech, player);
            for (int i = 1; i <= count; i++) {
                String name = Helper.getPlanetRepresentation(planet.getName(), game);
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "veldyrMechReplace_" + tile.getPosition() + "|"
                                + planet.getName() + "|" + i,
                        Msg.of("homebrew.auroraStormcaller.replaceOn.button")
                                .with("planet", name)
                                .with("numbered", Arg.yesNo(count > 1))
                                .with("number", i),
                        Lang.of(game),
                        FactionEmojis.veldyr));
            }
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("homebrew.auroraStormcaller.chooseMechs")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("veldyrMechReplace_")
    public static void replaceMech(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("veldyrMechReplace_".length()).split("\\|", 3);
        Tile tile = parts.length == 3 ? game.getTileByPosition(parts[0]) : null;
        Planet planet = tile == null
                ? null
                : tile.getPlanetUnitHolders().stream()
                        .filter(holder -> holder.getName().equals(parts[1]))
                        .findFirst()
                        .orElse(null);
        if (!player.hasUnit("veldyr_mech") || planet == null || planet.getUnitCount(UnitType.Mech, player) < 1) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("homebrew.auroraStormcaller.mechUnavailable").build(game));
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        if (ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "pd", true) >= player.getUnitCap("pd")) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("homebrew.auroraStormcaller.noPds").build(game));
            return;
        }
        if (TwilightsFallMonumentsButtonHandler.blocksCoexistence(game, tile, "1 pd " + planet.getName())) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("homebrew.auroraStormcaller.noCoexistence").build(game));
            return;
        }
        MoveUnitService.replaceUnit(event, game, player, tile, planet, UnitType.Mech, UnitType.Pds);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.auroraStormcaller.replaced")
                        .withPlayer(player)
                        .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                        .build(game));
        ButtonHelper.deleteTheOneButton(event);
    }
}
