package ti4.ai.keleres;

import java.util.ArrayList;
import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.FactionKit;
import ti4.ai.component.FreeTechnology;
import ti4.ai.component.Worth;
import ti4.ai.tactical.CombatForecast;
import ti4.game.Player;
import ti4.game.Tile;

public final class KeleresKit implements FactionKit {

    private static final double COMPONENT_CARD = 2.0;
    private static final double SAFE_WIN = 0.85;
    private static final double SMALL_STAKE = 4.0;

    @Override
    public List<ButtonChoice> choices() {
        List<ButtonChoice> choices = new ArrayList<>(AgencySupplyNetwork.choices());
        choices.addAll(List.of(
                ButtonChoice.of("choose starting technologies", "getKeleresTechOptions")
                        .when(KeleresKit::othersHaveTechnologies)
                        .then((context, argument) -> {
                            FreeTechnology.expect(context);
                            FreeTechnology.expect(context);
                        }),
                ButtonChoice.of("unlock Suffi An for a trade good", "pay1tgforKeleres")
                        .when(context ->
                                context.seat().getTg() > 0 && !context.seat().hasLeaderUnlocked("kelerescommander")),
                ButtonChoice.of("bring in reinforcements with Kuuasi Aun Jalatai", "purgeKeleresAHero")
                        .when(Common.unlocked("keleresherokuuasi"))
                        .scoredBy(KeleresKit::reinforcements)));
        return choices;
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(ComponentAbility.hero("Harka Leeds", "keleresheroharka", context -> 3 * COMPONENT_CARD));
    }

    private static boolean othersHaveTechnologies(AiTurnContext context) {
        return context.game().getRealPlayers().stream()
                .filter(other -> other != context.seat())
                .allMatch(KeleresKit::hasChosen);
    }

    private static boolean hasChosen(Player player) {
        Integer owed = player.getFactionModel() == null
                ? null
                : player.getFactionModel().getStartingTechAmount();
        return owed == null || player.getTechs().size() >= owed;
    }

    private static double reinforcements(AiTurnContext context, String argument) {
        Tile tile = context.game().getTileByPosition(context.game().getActiveSystem());
        if (tile == null) return 0;
        double win = CombatForecast.spaceOutlook(context.game(), context.seat(), tile.getPosition())
                .map(CombatForecast.SpaceOutlook::win)
                .orElse(1.0);
        double stake = Worth.damage(context.game(), context.seat(), tile, (other, where) -> Worth.fleet(other, where))
                + Worth.fleet(context.seat(), tile);
        return win < SAFE_WIN && stake >= SMALL_STAKE ? 1 : 0;
    }
}
