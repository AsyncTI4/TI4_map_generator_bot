package ti4.discord.interactions.commands.units;

import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.RemoveCommandCounterService;
import ti4.service.ShowGameService;

@UtilityClass
class UnitCommandHelper {

    public void handleGenerateMapOption(SlashCommandInteractionEvent event, Game game) {
        boolean generateMap = !event.getOption(Constants.NO_MAPGEN, Boolean.FALSE, OptionMapping::getAsBoolean);
        if (generateMap) {
            ShowGameService.simpleShowGame(game, event);
        } else {
            MessageHelper.replyToMessage(
                    event, Msg.of("command.updateCompleted").build(game));
        }
    }

    public void handleCcUseOption(SlashCommandInteractionEvent event, Tile tile, String color, Game game) {
        OptionMapping ccUseOption = event.getOption(Constants.CC_USE);
        if (ccUseOption == null) {
            return;
        }
        String value = ccUseOption.getAsString().toLowerCase();
        switch (value) {
            case "t/tactic", "t", "tactic", "tac", "tact" -> {
                RemoveCommandCounterService.fromTacticsPool(event, color, tile, game);
                CommandCounterHelper.addCC(event, game, color, tile);
                Helper.isCCCountCorrect(game, color);
            }
            case "r/retreat/reinforcements", "r", "retreat", "reinforcements" -> {
                CommandCounterHelper.addCC(event, game, color, tile);
                Helper.isCCCountCorrect(game, color);
            }
        }
    }

    @Nullable
    static String getTargetColor(SlashCommandInteractionEvent event, Game game) {
        Player otherPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (otherPlayer != null) {
            return otherPlayer.getColor();
        }
        MessageHelper.replyToMessage(
                event,
                Msg.of("command.optionNotValidNeutrals")
                        .with("option", Constants.TARGET_FACTION_OR_COLOR)
                        .build(game));
        return null;
    }
}
