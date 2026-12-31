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
@JsonIncludeProperties({"id", "valLow", "valHigh"})
public class IntegerRangeSetting extends SettingInterface {
    private int valHigh;
    private int defaultHigh;
    private int minHigh;
    private int maxHigh;

    private int valLow;
    private int defaultLow;
    private int minLow;
    private int maxLow;

    private int delta;

    public IntegerRangeSetting(
            String id,
            String name,
            int valLow,
            int minLow,
            int maxLow,
            int valHigh,
            int minHigh,
            int maxHigh,
            int delta) {
        super(id, name);

        defaultHigh = this.valHigh = valHigh;
        defaultLow = this.valLow = valLow;
        this.minHigh = minHigh;
        this.maxHigh = maxHigh;
        this.minLow = minLow;
        this.maxLow = maxLow;
        this.delta = delta;
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Abstract Methods
    // ---------------------------------------------------------------------------------------------------------------------------------
    protected void init(JsonNode json) {
        if (json.has("valHigh")) valHigh = json.get("valHigh").asInt(valHigh);
        if (json.has("valLow")) valLow = json.get("valLow").asInt(valLow);
    }

    public String modify(GenericInteractionCreateEvent event, String action) {
        if (action.equals("incHigh" + id)) return incrementHigh();
        if (action.equals("decHigh" + id)) return decrementHigh();
        if (action.equals("incLow" + id)) return incrementLow();
        if (action.equals("decLow" + id)) return decrementLow();
        return "[invalid action: " + action + "]";
    }

    public void reset() {
        valHigh = defaultHigh;
        valLow = defaultLow;
    }

    protected String shortValue() {
        return "[" + valLow + "-" + valHigh + "]";
    }

    protected String longValue() {
        String def = "[" + defaultLow + "-" + defaultHigh + "]";
        return shortValue() + " "
                + display(Msg.of("setup.control.bounds")
                        .with("min", minLow)
                        .with("max", maxHigh)
                        .with("value", def));
    }

    protected List<Button> buttons(String idPrefix) {
        Button incLow = Buttons.green(idPrefix + "incLow" + id, control("setup.control.incMin.button"))
                .withEmoji(emojiUp);
        Button decLow = Buttons.red(idPrefix + "decLow" + id, control("setup.control.decMin.button"))
                .withEmoji(emojiDown);
        Button incHigh = Buttons.green(idPrefix + "incHigh" + id, control("setup.control.incMax.button"))
                .withEmoji(emojiUp);
        Button decHigh = Buttons.red(idPrefix + "decHigh" + id, control("setup.control.decMax.button"))
                .withEmoji(emojiDown);
        List<Button> ls = new ArrayList<>();
        if (valLow < maxLow && valLow < valHigh) ls.add(incLow);
        if (valLow > minLow) ls.add(decLow);
        if (valHigh < maxHigh) ls.add(incHigh);
        if (valHigh > minHigh && valHigh > valLow) ls.add(decHigh);
        return ls;
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Helper Methods
    // ---------------------------------------------------------------------------------------------------------------------------------
    private String incrementHigh() {
        if (valHigh + delta > maxHigh)
            return display(Msg.of("setup.limit.highMax").with("name", name).with("value", maxHigh));
        valHigh += delta;
        return null;
    }

    private String decrementHigh() {
        if (valHigh - delta < minHigh)
            return display(Msg.of("setup.limit.highMin").with("name", name).with("value", minHigh));
        if (valHigh - delta < valLow)
            return display(Msg.of("setup.limit.maxRange").with("name", name));
        valHigh -= delta;
        return null;
    }

    private String incrementLow() {
        if (valLow + delta > maxLow)
            return display(Msg.of("setup.limit.lowMax").with("name", name).with("value", maxLow));
        if (valHigh - delta < valLow)
            return display(Msg.of("setup.limit.minRange").with("name", name));
        valLow += delta;
        return null;
    }

    private String decrementLow() {
        if (valLow - delta < minLow)
            return display(Msg.of("setup.limit.lowMin").with("name", name).with("value", minLow));
        valLow -= delta;
        return null;
    }
}
