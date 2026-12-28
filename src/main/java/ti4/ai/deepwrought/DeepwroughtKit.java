package ti4.ai.deepwrought;

import java.util.ArrayList;
import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.FactionKit;
import ti4.ai.component.FreeTechnology;
import ti4.ai.component.KitLeaders;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.ai.tactical.TacticalRules;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.model.FactionModel;

public final class DeepwroughtKit implements FactionKit {

    private static final int SPARE_GOODS = 5;
    private static final double BUYER_VALUE = 3.0;

    @Override
    public List<ButtonChoice> choices() {
        List<ButtonChoice> choices = new ArrayList<>(KitLeaders.whenOn(TaZern.choices()));
        choices.addAll(KitLeaders.whenOn(DoctorCarrina.choices()));
        choices.addAll(List.of(
                ButtonChoice.of("choose a starting technology", "acquireAFreeTech")
                        .when(DeepwroughtKit::owesStartingTechnology)
                        .then((context, argument) -> FreeTechnology.expectBasic(context)),
                ButtonChoice.of("coexist instead of losing the ground combat", "enterCoexistence_")
                        .scoredBy(DeepwroughtKit::coexistence)
                        .then(TacticalRules::chooseCoexistence)
                        .otherwise(ButtonChoice.DELETE),
                ButtonChoice.of("research with Visionaria Select", "acquireATechWithDwsBt")
                        .when(context -> !context.seat().hasUnlockedBreakthrough("deepwroughtbt"))
                        .when(DeepwroughtKit::owesAnswer)
                        .openToAnyone()
                        .scoredBy((context, argument) ->
                                argument.isEmpty() && context.seat().getTg() >= SPARE_GOODS ? 1 : 0)
                        .otherwise("declineVisionaria")
                        .then((context, argument) -> FreeTechnology.expect(context)),
                ButtonChoice.of("end the turn once everyone answered Visionaria Select", "endTurnAfterVisionaria")
                        .when(Common.breakthrough("deepwroughtbt")),
                ButtonChoice.of("put infantry into coexistence", "exchangeProgramPart3_")
                        .scoredBy(Common::structureSite)));
        return choices;
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                KitLeaders.whenOn(TaZern.ability()),
                ComponentAbility.breakthrough(
                        "Visionaria Select",
                        "deepwroughtbt",
                        context -> Net.free(context.game().getRealPlayers().stream()
                                        .filter(other -> other != context.seat() && other.getTg() >= SPARE_GOODS)
                                        .count()
                                * BUYER_VALUE)));
    }

    private static boolean owesStartingTechnology(AiTurnContext context) {
        FactionModel model = context.seat().getFactionModel();
        return context.game().getRound() <= 1
                && model != null
                && model.getStartingTechAmount() != null
                && (model.getStartingTechOptions() == null
                        || model.getStartingTechOptions().isEmpty())
                && context.seat().getTechs().size() < model.getStartingTechAmount();
    }

    private static boolean owesAnswer(AiTurnContext context) {
        String answered = context.game().getStoredValue("VisionariaResponded");
        return !answered.isEmpty() && !answered.contains("|" + context.faction());
    }

    private static double coexistence(AiTurnContext context, String planetName) {
        return Worth.planet(context.game(), planetName)
                .map(planet -> {
                    Player seat = context.seat();
                    double own = strength(seat, planet);
                    double enemy = context.game().getRealPlayers().stream()
                            .filter(other -> other != seat)
                            .mapToDouble(other -> strength(other, planet))
                            .sum();
                    return enemy > own ? 1.0 : 0.0;
                })
                .orElse(0.0);
    }

    private static double strength(Player owner, Planet planet) {
        return BoardView.count(planet, owner, UnitType.Infantry) + 3.0 * BoardView.count(planet, owner, UnitType.Mech);
    }
}
