package ti4.discord.interactions.buttons.handlers.faction.base.nekro;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

@UtilityClass
class NekroFollowTechButtonHandler {

    @ButtonHandler("nekroTechExhaust")
    public static void nekroTechExhaust(ButtonInteractionEvent event, Player player, Game game) {
        String message = Msg.of("common.choosePlanetsExhaust")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .build(player);
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
        List<Button> dwsCommanders = game.getPlayers().values().stream()
                .filter(p1 -> p1 != player)
                .filter(p1 -> game.playerHasLeaderUnlockedOrAlliance(p1, "deepwroughtcommander"))
                .map(p1 -> {
                    String id = "useDwsDiscount_" + FoWHelper.factionOrColorForButtonId(p1);
                    boolean anon = game.isFowMode() && !FoWHelper.canSeeStatsOfPlayer(game, p1, player);
                    String factionName = Mapper.getLocalizedText()
                            .shortName(
                                    ModelType.FACTION,
                                    p1.getFaction(),
                                    p1.getFactionModel().getShortName(),
                                    Lang.of(player));
                    String label = Msg.of("tech.aelloDiscountFrom.button")
                            .with("anonymous", Arg.yesNo(anon))
                            .with("faction", factionName)
                            .build(player);
                    String emoji = anon ? null : p1.getFactionEmoji();
                    return Buttons.gray(id, label, emoji);
                })
                .toList();
        buttons.addAll(dwsCommanders);
        Button doneExhausting = DoneButtonKind.EXHAUSTING.red("technology", Lang.of(player));
        buttons.add(doneExhausting);
        if (!game.isFowMode()) {
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
        } else {
            MessageHelper.sendMessageToChannelWithButtons(player.getPrivateChannel(), message, buttons);
        }
        ButtonHelper.deleteMessage(event);
    }
}
