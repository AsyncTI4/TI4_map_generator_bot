package ti4.service.planet;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;

@UtilityClass
public class IndustrexService {

    public static List<Button> getIndustrexButtonsPart1(Game game, Player player) {
        SortedSet<UnitType> typesAvailable = new TreeSet<>();
        for (String tech : player.getTechs()) {
            TechnologyModel model = Mapper.getTech(tech);
            if (!model.isUnitUpgrade()) continue;
            UnitModel unitModel = Mapper.getUnitModelByTechUpgrade(tech);
            if (unitModel != null && unitModel.getIsShip()) {
                typesAvailable.add(unitModel.getUnitType());
            }
        }
        for (String unitID : player.getUnitsOwned()) {
            UnitModel unit = Mapper.getUnit(unitID);
            if (unit != null && unit.getSource().isTwilightFallish() && unit.getIsUpgrade() && unit.getIsShip()) {
                typesAvailable.add(unit.getUnitType());
            }
        }

        List<Button> buttons = new ArrayList<>();
        for (UnitType type : typesAvailable) {
            String id = player.factionButtonChecker() + "industrexPickType_" + type.getValue();
            Msg label = Msg.of("common.industrex.place.button")
                    .with("type", type.plainName())
                    .with("name", type.humanReadableName());
            buttons.add(Buttons.green(id, label, Lang.of(game), type.getUnitTypeEmoji()));
        }
        return buttons;
    }

    public static List<Button> getIndustrexButtonsPart2(Game game, Player player, UnitType typeChosen) {
        return Helper.getTileWithShipsPlaceUnitButtons(player, game, typeChosen.plainName(), "placeOneNDone_skipbuild");
    }
}
