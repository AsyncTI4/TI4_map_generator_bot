package ti4.service.breakthrough;

import java.util.Map;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units.UnitKey;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.model.Mapper;
import ti4.model.UnitModel;

@UtilityClass
public class AutoFactoriesService {

    private Arg.Value autoFactories(Game game) {
        if (Lang.of(game).isEnglish()) {
            return Arg.raw(Mapper.getBreakthrough("hacanbt").getNameRepresentation());
        }
        return Arg.model(ModelType.BREAKTHROUGH, "hacanbt");
    }

    private static int getNumberOfProducedNonFighterShips(Player player) {
        int count = 0;
        Map<String, Integer> producedUnits = player.getCurrentProducedUnits();
        for (Map.Entry<String, Integer> entry : producedUnits.entrySet()) {
            String unit2 = entry.getKey().split("_")[0];
            UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit2), player.getColor());
            UnitModel producedUnit = player.getUnitsByAsyncID(unitKey.asyncID()).getFirst();

            if (producedUnit.getIsShip() && !"ff".equals(producedUnit.getAsyncId())) {
                count += entry.getValue();
            }
        }
        return count;
    }

    public void resolveAutoFactories(Game game, Player player, String buttonID) {
        if (!player.hasUnlockedBreakthrough("hacanbt")) return;
        if (getNumberOfProducedNonFighterShips(player) < 3) return;

        // Check if Fleet Regulations is in play and player already has 4+ effective fleet CC
        if (ButtonHelper.isLawInPlay(game, "regulations") && player.getEffectiveFleetCC() >= 4) {
            String msg = Msg.of("faction.autoFactories.regulations")
                    .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                    .with("breakthrough", autoFactories(game))
                    .with("law", Arg.model(ModelType.AGENDA, "regulations"))
                    .build(game);
            ButtonHelper.sendMessageToRightStratThread(player, game, msg, buttonID);
            return;
        }

        String message = Msg.of("faction.autoFactories.gained")
                .with("player", Arg.raw(player.getPing()))
                .with("breakthrough", autoFactories(game))
                .with("change", Arg.raw(player.gainFleetCC(1)))
                .build(game);

        ButtonHelper.sendMessageToRightStratThread(player, game, message, buttonID);
    }
}
