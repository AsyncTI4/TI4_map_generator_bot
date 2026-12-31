package ti4.discord.interactions.buttons.handlers.faction.thundersedge.keleres;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.leader.PurgeHeroService;
import ti4.service.unit.AddUnitService;

@UtilityClass
class KeleresButtonHandler {

    @ButtonHandler("useLawsOrder")
    public static void useLawsOrder(ButtonInteractionEvent event, Player player, Game game) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("faction.keleres.lawsOrder")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .build(game));
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
        Button doneExhausting = Buttons.doneExhaustingPlanetsSpitItOut(Lang.of(game));
        buttons.add(doneExhausting);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("faction.spend1Commodity1Trade").build(game),
                buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        game.setStoredValue("lawsDisabled", "yes");
    }

    @ButtonHandler("purgeKeleresAHero")
    public static void purgeKeleresAHero(ButtonInteractionEvent event, Player player, Game game) { // TODO: add service
        PurgeHeroService.purgeHeroPreamble(
                event, player, game, "keleresherokuuasi", "Kuuasi Aun Jalatai, the Keleres (Argent) hero");
        AddUnitService.addUnits(
                event,
                game.getTileByPosition(game.getActiveSystem()),
                game,
                player.getColor(),
                "2 cruiser, 1 flagship");
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("faction.keleres.hero.added")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with(
                                "system",
                                game.getTileByPosition(game.getActiveSystem()).getRepresentation(Lang.of(game)))
                        .build(game));
        ButtonHelper.checkFleetInEveryTile(player, game);
    }
}
