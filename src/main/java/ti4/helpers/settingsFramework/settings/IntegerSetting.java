package ti4.helpers.settingsFramework.settings;

import com.fasterxml.jackson.annotation.JsonIncludeProperties;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.i18n.Msg;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
@JsonIncludeProperties({"id", "val"})
public class IntegerSetting extends SettingInterface {
    private int val;
    private int defaultValue;
    private int min;
    private int max;
    private int delta;

    public IntegerSetting(String id, String name, int val, int min, int max, int delta) {
        super(id, name);

        defaultValue = this.val = val;
        this.min = min;
        this.max = max;
        this.delta = delta;
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Abstract Methods
    // ---------------------------------------------------------------------------------------------------------------------------------
    protected void init(JsonNode json) {
        if (json.has("val")) val = json.get("val").asInt(val);
    }

    public String modify(GenericInteractionCreateEvent event, String action) {
        if (action.equals("inc" + id)) return increment();
        if (action.equals("dec" + id)) return decrement();
        return "[invalid action: " + action + "]";
    }

    public void reset() {
        val = defaultValue;
    }

    protected String shortValue() {
        return "" + val;
    }

    protected String longValue() {
        return val + " "
                + display(Msg.of("setup.control.bounds")
                        .with("min", min)
                        .with("max", max)
                        .with("value", defaultValue));
    }

    protected List<Button> buttons(String idPrefix) {
        Button inc = Buttons.green(idPrefix + "inc" + id, control("setup.control.increase.button"))
                .withEmoji(emojiUp);
        Button dec = Buttons.red(idPrefix + "dec" + id, control("setup.control.decrease.button"))
                .withEmoji(emojiDown);
        List<Button> ls = new ArrayList<>();
        if (val + delta <= max) ls.add(inc);
        if (val - delta >= min) ls.add(dec);
        return ls;
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Helper Methods
    // ---------------------------------------------------------------------------------------------------------------------------------
    private String increment() {
        if (val + delta > max)
            return display(Msg.of("setup.limit.max").with("name", name).with("value", max));
        val += delta;
        return null;
    }

    private String decrement() {
        if (val - delta < min)
            return display(Msg.of("setup.limit.min").with("name", name).with("value", min));
        val -= delta;
        return null;
    }
}
