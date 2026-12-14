package ti4.service.combat;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;

@UtilityClass
public class CombatHitButtons {

    public static Button autoAssign(String id, int hits, SupportedLanguage lang) {
        return Buttons.green(id, Msg.of("combat.hits.autoAssign.button").with("count", Arg.count(hits)), lang);
    }

    public static Button manualAssign(String id, int hits, SupportedLanguage lang) {
        return Buttons.red(id, Msg.of("combat.hits.manualAssign.button").with("count", Arg.count(hits)), lang);
    }

    public static Button cancelHit(String id, SupportedLanguage lang) {
        return Buttons.gray(id, Msg.of("combat.hits.cancel.button"), lang);
    }
}
