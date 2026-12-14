package ti4.discord.interactions.buttons.handlers.edict.resolver;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.RandomHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.emoji.DiceEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.map.FractureService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.DestroyUnitService;

public class TkCatalyzeResolver implements EdictResolver {

    @Getter
    public String edict = "tk-catalyze";

    private static List<Button> buttons(Player player) {
        List<Button> buttons = new ArrayList<>();
        String draw = player.factionButtonChecker() + "drawSingularNewSpliceCard_";
        buttons.add(Buttons.green(
                draw + "ability",
                Msg.of("agenda.edict.ability.button"),
                Lang.of(player.getGame()),
                MiscEmojis.tf_ability));
        buttons.add(Buttons.green(
                draw + "units",
                Msg.of("agenda.edict.upgrade.button"),
                Lang.of(player.getGame()),
                TechEmojis.UnitUpgradeTech));
        buttons.add(Buttons.green(
                draw + "genome",
                Msg.of("agenda.edict.genome.button"),
                Lang.of(player.getGame()),
                MiscEmojis.tf_genome));

        buttons.add(Buttons.red(
                player.factionButtonChecker() + "rollCatalyze",
                Msg.of("agenda.edict.roll.button"),
                Lang.of(player.getGame())));
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        return buttons;
    }

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), playerPing(player), buttons(player));
    }

    @ButtonHandler("rollCatalyze")
    private static void rollCatalyze(ButtonInteractionEvent event, Game game, Player player) {
        int result = new Die(0).getResult();
        if (result == 1 || result == 10) { // success
            Tile styx = game.getTileFromPlanet("styx");
            if (styx != null) {
                // Destroy Styx
                String msg = Texts.getBean()
                        .render(
                                Msg.of("agenda.edict.wiped")
                                        .with("player", player.getRepresentation(false, false))
                                        .with("die", DiceEmojis.getGreenDieEmoji(result)),
                                Lang.of(game),
                                game);
                DestroyUnitService.destroyAllUnitsInSystem(event, styx, game, false);
                AddUnitService.addUnits(event, styx, game, game.getNeutralColor(), "2 dn, 1 dd, 3 inf s");
            } else if (FractureService.canFractureEnterPlay(game)) {
                String msg = Texts.getBean()
                        .render(
                                Msg.of("agenda.edict.fracture")
                                        .with("player", player.getRepresentation(false, false))
                                        .with("die", DiceEmojis.getGreenDieEmoji(result)),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                FractureService.spawnFracture(event, game);
                FractureService.spawnIngressTokens(event, game, player, null);
            } else {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(), FractureService.whyFractureCannotEnterPlay(game));
            }
        } else if (result == 6 && RandomHelper.isOneInX(10)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "> \"Thunder rolled...\n> It rolled a " + DiceEmojis.getGrayDieEmoji(6)
                            + ".\"\n> \\- Terry Pratchett, _Guards! Guards!_");
        } else { // fail
            String msg = Texts.getBean()
                    .render(
                            Msg.of("agenda.edict.unlucky")
                                    .with("player", player.getRepresentation(true, false))
                                    .with("die", DiceEmojis.getGrayDieEmoji(result)),
                            Lang.of(game),
                            game);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }
}
