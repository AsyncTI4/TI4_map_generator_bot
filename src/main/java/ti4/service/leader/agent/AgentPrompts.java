package ti4.service.leader.agent;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.unit.CheckUnitContainmentService;

@UtilityClass
public class AgentPrompts {

    private static final String ORIGINAL_COMMAND_TOKENS_KEY_PREFIX = "originalCCsFor";

    public static Message gainCommandTokens(Game game, Player target) {
        game.setStoredValue(ORIGINAL_COMMAND_TOKENS_KEY_PREFIX + target.getFaction(), target.getCCRepresentation());
        return Message.addressedTo(
                target,
                Msg.of("common.agenda.currentCommandTokensGainCommandTokens")
                        .with("tokens", target.getCCRepresentation()),
                ButtonHelper.getGainCCButtons(target));
    }

    public static Message loseCommandTokens(Game game, Player target) {
        game.setStoredValue(ORIGINAL_COMMAND_TOKENS_KEY_PREFIX + target.getFaction(), target.getCCRepresentation());
        return Message.addressedTo(
                target,
                Msg.of("leader.prompts.loseTokens").with("tokens", target.getCCRepresentation()),
                ButtonHelper.getLoseCCButtons(target));
    }

    public static Message removeInfantry(Game game, Player target) {
        return Message.addressedTo(
                target, Msg.of("leader.prompts.removeInfantry"), infantryRemovalButtons(game, target));
    }

    private static List<Button> infantryRemovalButtons(Game game, Player target) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : CheckUnitContainmentService.getTilesContainingPlayersUnits(game, target, UnitType.Infantry)) {
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                if (unitHolder.getUnitCount(UnitType.Infantry, target.getColor()) > 0) {
                    buttons.add(Buttons.green(
                            target.factionButtonChecker() + "jolNarAgentRemoval_" + tile.getPosition() + "_"
                                    + unitHolder.getName(),
                            Msg.of("leader.prompts.removeInfantryFrom.button")
                                    .with("place", ButtonHelper.getUnitHolderRep(unitHolder, tile, game)),
                            Lang.of(game)));
                }
            }
        }
        buttons.add(Buttons.red(
                target.factionButtonChecker() + "deleteButtons", Msg.of("common.done.button"), Lang.of(game)));
        return buttons;
    }
}
