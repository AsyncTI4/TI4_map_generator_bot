package ti4.service.objectives;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumUnitHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.strategycard.ImperialDrawQueue;

@UtilityClass
public class DiscardSecretService {

    public static boolean discardSO(Player player, int soId, Game game) {
        String soIDString = "";
        for (Map.Entry<String, Integer> so : player.getSecrets().entrySet()) {
            if (so.getValue().equals(soId)) {
                soIDString = so.getKey();
            }
        }
        boolean removed = game.discardSecretObjective(player.getUserID(), soId);
        if (!removed) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(player, Msg.of("status.secret.discard.notFound"));
            return false;
        }
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, Msg.of("status.secret.discard.done"));

        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        if (!soIDString.isEmpty()) {
            SupportedLanguage lang = Lang.of(player);
            Arg.Value objective = Arg.raw(Mapper.getSecretObjective(soIDString).getName());
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.gray(
                    "drawSpecificSO_" + soIDString,
                    Msg.of("status.secret.discard.undo.button").with("objective", objective),
                    lang));
            buttons.add(Buttons.deleteButtons(lang));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    Msg.of("status.secret.discard.undo").with("objective", objective),
                    lang,
                    game,
                    buttons);
        }

        handleSecretObjectiveDrawOrder(game, player);
        String phase = game.getPhaseOfGame();
        boolean isInitialSetup = phase == null
                || phase.isBlank()
                || "miltydraft".equalsIgnoreCase(phase)
                || "playerSetup".equalsIgnoreCase(phase);
        if (!isInitialSetup) {
            if (player.hasUnlockedBreakthrough("lunariumbt")) {
                LunariumBreakthroughHandler.offerReadyPlanetButtons(game, player);
            }
            if (player.hasUnit("lunarium_mech")
                    && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech", true) < 4) {
                LunariumUnitHandler.offerDeployMechButton(game, player);
            }
        }
        return true;
    }

    private static void handleSecretObjectiveDrawOrder(Game game, Player player) {
        String key = "factionsThatAreNotDiscardingSOs";
        String key2 = "queueToDrawSOs";
        String key3 = "potentialBlockers";
        if (game.getStoredValue(key2).contains(player.getFaction() + "*")) {
            game.setStoredValue(key2, game.getStoredValue(key2).replace(player.getFaction() + "*", ""));
        }
        if (!game.getStoredValue(key).contains(player.getFaction() + "*")) {
            game.setStoredValue(key, game.getStoredValue(key) + player.getFaction() + "*");
        }
        if (game.getStoredValue(key3).contains(player.getFaction() + "*")) {
            game.setStoredValue(key3, game.getStoredValue(key3).replace(player.getFaction() + "*", ""));
        }
        ImperialDrawQueue.recordResponse(game, player);
        Helper.resolveQueueSavingFirst(game, "Imperial queue drawn after discarding a secret objective");
    }
}
