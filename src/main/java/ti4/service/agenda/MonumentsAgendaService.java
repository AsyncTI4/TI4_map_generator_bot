package ti4.service.agenda;

import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
public class MonumentsAgendaService {
    private static final String CATHEDRAL_OF_IXTH = "cathedralofixth";
    private static final String MINISTER_OF_CULTURE = "ministerofculture";

    public static boolean playerControlsMonument(Game game, Player player) {
        if (game == null || !game.isMonumentsMode() || player == null) {
            return false;
        }

        for (String planetName : player.getPlanets()) {
            UnitHolder holder = game.getUnitHolderFromPlanet(planetName);
            if (holder != null && holder.getUnitCount(UnitType.Monument, player) > 0) {
                return true;
            }
        }
        return false;
    }

    public static void resolveCathedralOfIxthPlacement(Game game, Player player, String planetName) {
        if (game == null
                || !game.isMonumentsMode()
                || player == null
                || planetName == null
                || !ButtonHelper.isLawInPlay(game, CATHEDRAL_OF_IXTH)
                || !planetName.equals(game.getLawsInfo().get(CATHEDRAL_OF_IXTH))) {
            return;
        }

        UnitHolder holder = game.getUnitHolderFromPlanet(planetName);
        if (holder == null || holder.getUnitCount(UnitType.Monument, player) < 1) {
            return;
        }

        String objectiveName = game.customPONameFor(player, "Cathedral Of Ixth");
        if (!game.getCustomPublicVP().containsKey(objectiveName)) {
            game.addCustomPO(objectiveName, 1);
        }

        if (game.scorePublicObjective(
                player.getUserID(), game.getRevealedPublicObjectives().get(objectiveName))) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("agenda.monumentsAgenda.gained1VictoryPointFromCathedral")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("planet", Helper.getPlanetRepresentation(planetName, game))
                            .build(game));
            Helper.checkEndGame(game, player);
        }
    }

    public static void resolveCathedralOfIxthRemoval(Game game, Player player, String planetName) {
        if (game == null
                || !game.isMonumentsMode()
                || player == null
                || planetName == null
                || !ButtonHelper.isLawInPlay(game, CATHEDRAL_OF_IXTH)
                || !planetName.equals(game.getLawsInfo().get(CATHEDRAL_OF_IXTH))) {
            return;
        }

        UnitHolder holder = game.getUnitHolderFromPlanet(planetName);
        if (holder != null && holder.getUnitCount(UnitType.Monument, player) > 0) {
            return;
        }

        String objectiveName = game.customPONameFor(player, "Cathedral Of Ixth");
        if (game.getCustomPublicVP().containsKey(objectiveName)
                && game.unscorePublicObjective(player.getUserID(), objectiveName)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("agenda.monumentsAgenda.lost1VictoryPointFromCathedral")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("planet", Helper.getPlanetRepresentation(planetName, game))
                            .build(game));
        }
    }

    public static boolean hasMinisterOfCultureBonus(Game game, Player player) {
        return game != null
                && game.isMonumentsMode()
                && player != null
                && ButtonHelper.isLawInPlay(game, MINISTER_OF_CULTURE)
                && player.getFaction().equals(game.getLawsInfo().get(MINISTER_OF_CULTURE))
                && playerControlsMonument(game, player);
    }
}
