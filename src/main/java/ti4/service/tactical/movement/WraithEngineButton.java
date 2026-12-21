package ti4.service.tactical.movement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tactical.MoveAbilityButton;
import ti4.service.tactical.MoveContext;

public final class WraithEngineButton implements MoveAbilityButton {
    public boolean enabled(MoveContext ctx) {
        return ctx.active != null && ctx.player.hasTech("dslizhb") && !ctx.active.isHomeSystem(ctx.game);
    }

    public List<Button> build(MoveContext ctx) {
        return List.of(Buttons.gray(
                "exhaustTech_dslizhb",
                Msg.of("tactical.wraithEngineButton.exhaustWraithEngine.button"),
                Lang.of(ctx.game),
                FactionEmojis.lizho));
    }
}
