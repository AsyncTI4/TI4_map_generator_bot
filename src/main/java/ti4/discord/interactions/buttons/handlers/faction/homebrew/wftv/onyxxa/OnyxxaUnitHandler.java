package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa;

import java.util.ArrayList;
import java.util.List;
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
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class OnyxxaUnitHandler {

    public static final String IGNEOUS_KHAN = "onyxxa_flagship";
    public static final String IGNEOUS_KHAN_LEGACY = "onyxxa_flagship_legacy";

    public static int getObeliskCombatModifier(Player player, UnitHolder unitHolder) {
        int totalMechs = unitHolder.getUnitCount(UnitType.Mech, player.getColor());
        return Math.max(0, totalMechs - 1);
    }

    public static boolean isFlagshipInOrAdjacentSystem(Game game, Player player, Tile tile) {
        if (tile == null) {
            return false;
        }
        String flagship = player.hasUnit(IGNEOUS_KHAN_LEGACY) ? IGNEOUS_KHAN_LEGACY : IGNEOUS_KHAN;
        return Adjacency.of(game, player).forEffects().withSelf().into(tile.getPosition()).stream()
                .map(game::getTileByPosition)
                .anyMatch(nearbyTile -> ButtonHelper.doesPlayerHaveFSHere(flagship, player, nearbyTile));
    }

    public static void offerFlagshipToNearbyOwners(Game game, Tile tile, List<Player> combatants) {
        for (Player player : game.getRealPlayers()) {
            if (combatants.contains(player) || !player.hasUnit(IGNEOUS_KHAN)) continue;
            if (!isFlagshipInOrAdjacentSystem(game, player, tile)) continue;
            offerFlagshipButton(
                    player,
                    Msg.of("homebrew.onyxxaUnit.aSpaceCombatIsStartingIn")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("system", tile.getRepresentationForButtons(game, player))
                            .build(game));
        }
    }

    public static void offerFlagshipButton(Player player, String msg) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "onyxxaFlagshipWin",
                "Spend 1 Influence for Command Token",
                FactionEmojis.onyxxa));
        String timing = player.hasUnit(IGNEOUS_KHAN_LEGACY)
                ? "if you win this space combat"
                : "at the end of this space combat";
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                msg + ", a reminder that " + timing + ", you may spend 1 influence to gain 1 command token.",
                buttons);
    }

    @ButtonHandler("onyxxaFlagshipWin")
    public static void onyxxaFlagshipWin(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> spendButtons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), Msg.of("common.spend1Influence").build(game), spendButtons);
        List<Button> ccButtons = ButtonHelper.getGainCCButtons(player);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged()
                        + ", your current command tokens are "
                        + player.getCCRepresentation()
                        + ". Use buttons to gain 1 command token.",
                ccButtons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }
}
