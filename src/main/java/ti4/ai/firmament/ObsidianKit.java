package ti4.ai.firmament;

import java.util.ArrayList;
import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.FactionKit;
import ti4.ai.component.FreeTechnology;
import ti4.ai.component.KitLeaders;
import ti4.ai.component.Worth;
import ti4.game.Planet;
import ti4.helpers.Units.UnitType;

public final class ObsidianKit implements FactionKit {

    private static final List<UnitType> GARRISON =
            List.of(UnitType.Infantry, UnitType.Mech, UnitType.Pds, UnitType.Spacedock);

    @Override
    public List<ButtonChoice> choices() {
        List<ButtonChoice> choices = new ArrayList<>(KitLeaders.whenOn(VosHollow.choices()));
        choices.addAll(List.of(
                ButtonChoice.of("resolve the revealed plot", "revealSeethe_").upTo(9),
                ButtonChoice.of("take a technology with Extract", "revealExtract_")
                        .upTo(9)
                        .then((context, argument) -> FreeTechnology.expect(context)),
                ButtonChoice.of("destroy the strongest garrison", "resolveSeethe_")
                        .scoredBy(ObsidianKit::garrison),
                ButtonChoice.of("collect with The Reaping", "theReapingAddTg").when(Common.breakthrough("obsidianbt")),
                ButtonChoice.of("move an ingress token next to its fleet", "planesplitterStep1_", "planesplitterStep2_")
                        .scoredBy((context, position) -> Worth.tile(context.game(), position)
                                .map(tile -> 1 + Worth.fleet(context.seat(), tile))
                                .orElse(0.0))));
        return choices;
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(ComponentAbility.hero(
                "Sharsiss Hollow",
                "obsidianhero",
                context -> context.seat().getExhaustedPlanets().stream()
                        .mapToDouble(planet -> Worth.planet(context.game(), planet)
                                .map(ObsidianKit::income)
                                .orElse(0.0))
                        .sum()));
    }

    private static double income(Planet planet) {
        return Worth.PER_COST * Math.max(planet.getResources(), planet.getInfluence());
    }

    private static double garrison(AiTurnContext context, String name) {
        return Worth.planet(context.game(), name)
                .map(planet -> 0.1
                        + Worth.rivals(
                                context.game(),
                                context.seat(),
                                (other, weight) -> weight * Worth.units(other, planet, GARRISON)))
                .orElse(0.0);
    }
}
