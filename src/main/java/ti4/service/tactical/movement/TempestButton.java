package ti4.service.tactical.movement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.service.emoji.MiscEmojis;
import ti4.service.tactical.MoveAbilityButton;
import ti4.service.tactical.MoveContext;

public final class TempestButton implements MoveAbilityButton {
    public boolean enabled(MoveContext ctx) {
        return ctx.player.hasPlanet("tempesta")
                && !ctx.player.getExhaustedPlanetsAbilities().contains("tempesta");
    }

    public List<Button> build(MoveContext ctx) {
        return List.of(Buttons.gray(
                "planetAbilityExhaust_tempesta",
                Msg.of("tactical.tempestButton.exhaustIonianFuelRefinery.button"),
                Lang.of(ctx.game),
                MiscEmojis.LegendaryPlanet));
    }
}
