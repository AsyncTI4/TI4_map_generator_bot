package ti4.service.tactical.postmovement;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.i18n.Msg;
import ti4.service.emoji.FactionEmojis;
import ti4.service.tactical.PostMovementAbilityButton;
import ti4.service.tactical.PostMovementButtonContext;
import ti4.service.tactical.TacticalMessages;

public final class SardakkHeroButton implements PostMovementAbilityButton {
    public boolean enabled(PostMovementButtonContext ctx) {
        return ctx.player().hasLeaderUnlocked("sardakkhero")
                && !ctx.tile().getPlanetUnitHolders().isEmpty();
    }

    public List<Button> build(PostMovementButtonContext ctx) {
        return List.of(Buttons.blue(
                ctx.player().factionButtonChecker() + "purgeSardakkHero",
                Msg.of("tactical.ability.sardakkHero.button"),
                TacticalMessages.lang(ctx.player()),
                FactionEmojis.Sardakk));
    }
}
