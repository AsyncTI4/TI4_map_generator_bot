package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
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
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.combat.CombatUnitSelectionHelper;

@UtilityClass
class ClassifiedWeaponsAcd2ButtonHandler {

    @ButtonHandler("resolveClassifiedWeapons")
    public static void resolveClassifiedWeapons(Player player, Game game, ButtonInteractionEvent event) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        Tile activeTile = game.getTileByPosition(game.getActiveSystem());
        if (activeTile != null) {
            UnitHolder spaceHolder = activeTile.getUnitHolders().get(Constants.SPACE);
            if (spaceHolder != null) {
                Map<UnitModel, Integer> combatUnits =
                        CombatUnitSelectionHelper.collectCombatRoundUnits(activeTile, spaceHolder, player);
                for (UnitModel unit : combatUnits.keySet()) {
                    buttons.add(Buttons.gray(
                            factionChecker + "resolveClassifiedWeaponsUnit_" + unit.getAsyncId(),
                            unit.localizedName(Lang.of(game)),
                            unit.getUnitEmoji()));
                }
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.classifiedWeaponsAcd2.declareUnit")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.classifiedWeaponsAcd2.chooseUnit")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveClassifiedWeaponsUnit_")
    public static void resolveClassifiedWeaponsUnit(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String unitAsyncId = buttonID.replace("resolveClassifiedWeaponsUnit_", "");
        UnitModel unit = player.getUnitFromAsyncID(unitAsyncId);

        game.setCurrentReacts("classifiedWeapons", player.getFaction() + ";" + unitAsyncId);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.classifiedWeaponsAcd2.chosen")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("unit", unit != null ? Arg.model(ModelType.UNIT, unit.getId()) : Arg.raw(unitAsyncId))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }
}
