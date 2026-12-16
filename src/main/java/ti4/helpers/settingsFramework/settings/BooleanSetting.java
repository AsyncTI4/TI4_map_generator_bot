package ti4.helpers.settingsFramework.settings;

import com.fasterxml.jackson.annotation.JsonIncludeProperties;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.i18n.Msg;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
@JsonIncludeProperties({"id", "val"})
public class BooleanSetting extends SettingInterface {
    private boolean val;
    private String whenFalse;
    private String whenTrue;
    private boolean defaultValue;

    public BooleanSetting(String id, String name, boolean val) {
        super(id, name);

        defaultValue = val;
        this.val = val;
        whenFalse = "Enable";
        whenTrue = "Disable";
    }

    BooleanSetting(String id, String name, boolean val, String whenFalse, String whenTrue) {
        super(id, name);

        defaultValue = val;
        this.val = val;
        this.whenFalse = whenFalse;
        this.whenTrue = whenTrue;
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Abstract Methods
    // ---------------------------------------------------------------------------------------------------------------------------------
    protected void init(JsonNode json) {
        if (json.has("val")) val = json.get("val").asBoolean(val);
    }

    public String modify(GenericInteractionCreateEvent event, String action) {
        if (action.equals("tog" + id)) return toggle();
        return "[invalid action: " + action + "]";
    }

    public void reset() {
        val = defaultValue;
    }

    protected String shortValue() {
        return val ? "✅" : "❌";
    }

    protected String longValue() {
        String val = shortValue();
        val += " " + display(Msg.of("setup.control.defaultValue").with("value", defaultValue ? "✅" : "❌"));
        return val;
    }

    protected List<Button> buttons(String idPrefix) {
        ButtonStyle style = val ? ButtonStyle.DANGER : ButtonStyle.SUCCESS;
        String labelPre = (val ? whenTrue : whenFalse);
        String label = displayLanguage.isEnglish()
                ? (labelPre == null ? "Toggle" : labelPre) + " " + name
                : val ? control("setup.control.disable") : control("setup.control.enable");

        Button tog = Button.of(style, idPrefix + "tog" + id, label, emojiToggle);
        return new ArrayList<>(List.of(tog));
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Helper Methods
    // ---------------------------------------------------------------------------------------------------------------------------------
    private String toggle() {
        val = !val;
        return null;
    }
}
