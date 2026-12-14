package ti4.service.tactical;

import java.util.List;
import ti4.service.tactical.planet.BlackPyramidDeployButton;
import ti4.service.tactical.planet.CrimsonDeployButton;
import ti4.service.tactical.planet.DihmohnAgentPlanetButton;
import ti4.service.tactical.planet.NatauDeployButton;
import ti4.service.tactical.planet.TnelisDeployButton;
import ti4.service.tactical.planet.ValhavnPdsCommitButton;

public final class PlanetAbilityButtons {
    private PlanetAbilityButtons() {}

    public static final List<PlanetAbilityButton> ABILITIES = List.of(
            new DihmohnAgentPlanetButton(),
            new TnelisDeployButton(),
            new NatauDeployButton(),
            new CrimsonDeployButton(),
            new BlackPyramidDeployButton(),
            new ValhavnPdsCommitButton());
}
