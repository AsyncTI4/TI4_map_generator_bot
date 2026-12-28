package ti4.ai.deepwrought;

import java.util.List;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.AiSeats;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.KitLeaders;
import ti4.ai.eval.BoardView;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;

@UtilityClass
public class DoctorCarrina {

    private static final String AGENT = "deepwroughtagent";
    private static final String REQUEST_KEY = "doctorCarrinaRequest";
    private static final String FIELD = "|";

    public static boolean helps(Game game, Player researcher) {
        return !game.isFowMode()
                && KitLeaders.on(researcher)
                && game.getRealPlayers().stream()
                        .anyMatch(other -> other != researcher
                                && AiSeats.isAiSeat(other)
                                && other.hasUnexhaustedLeader(AGENT)
                                && KitLeaders.on(other))
                && researcher.getPlanets().stream().anyMatch(name -> canHost(game, researcher, name));
    }

    public static void request(Game game, Player researcher) {
        game.setStoredValue(REQUEST_KEY, researcher.getFaction() + FIELD + game.getRound());
    }

    static List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("lend Doctor Carrina to a researcher", "getAgentSelection_deepwroughtagent")
                        .when(Common.leader(AGENT))
                        .scoredBy(
                                (context, argument) -> requester(context.game()).isEmpty() ? 0 : 1),
                ButtonChoice.of("let the researcher ignore a prerequisite", "exhaustAgent_deepwroughtagent_")
                        .when(Common.leader(AGENT))
                        .scoredBy((context, faction) -> faction.equals(requester(context.game())) ? 1 : 0)
                        .then((context, faction) -> context.game().removeStoredValue(REQUEST_KEY)));
    }

    private static String requester(Game game) {
        String request = game.getStoredValue(REQUEST_KEY);
        return StringUtils.substringAfter(request, FIELD).equals(String.valueOf(game.getRound()))
                ? StringUtils.substringBefore(request, FIELD)
                : "";
    }

    private static boolean canHost(Game game, Player researcher, String name) {
        return game.getUnitHolderFromPlanet(name) instanceof Planet planet
                && !planet.isHomePlanet(game)
                && BoardView.groundForces(planet, researcher) > 0;
    }
}
