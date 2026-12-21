package ti4.helpers.settingsFramework.menus;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.helpers.settingsFramework.settings.BooleanSetting;
import ti4.helpers.settingsFramework.settings.IntegerRangeSetting;
import ti4.helpers.settingsFramework.settings.IntegerSetting;
import ti4.helpers.settingsFramework.settings.SettingInterface;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.MiltyDraftEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.milty.MiltyDraftHelper;
import ti4.service.milty.MiltyDraftSlice;
import tools.jackson.databind.JsonNode;

// This is a sub-menu
@Getter
@JsonIgnoreProperties("messageId")
public class SliceGenerationSettings extends SettingsMenu {
    // ---------------------------------------------------------------------------------------------------------------------------------
    // Settings & Submenus
    // ---------------------------------------------------------------------------------------------------------------------------------
    private final IntegerSetting numSlices;
    private final IntegerSetting numFactions;
    private final BooleanSetting extraWorms;
    private final IntegerSetting minimumRes;
    private final IntegerSetting minimumInf;
    private final IntegerRangeSetting totalValue;
    private final IntegerRangeSetting numLegends;

    // This is handled fully manually as there's a lot of validation to do
    private String presetSlices;

    @JsonIgnore
    private List<MiltyDraftSlice> parsedSlices;

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Constructor & Initialization
    // ---------------------------------------------------------------------------------------------------------------------------------
    public SliceGenerationSettings(Game game, JsonNode json, SettingsMenu parent) {
        super(
                "slice",
                Msg.of("setup.menu.quality.title"),
                Msg.of("setup.menu.quality.description"),
                parent,
                Lang.of(game));

        // Initialize Settings to default values
        int players = game != null ? game.getPlayers().size() : 6;
        numSlices = new IntegerSetting("#Slices", draftText("setup.setting.Slices"), players + 1, 2, 13, 1);
        numFactions = new IntegerSetting("#Factions", draftText("setup.setting.Factions"), players + 1, 2, 24, 1);
        minimumRes = new IntegerSetting("MinRes", draftText("setup.setting.MinRes"), 2, 0, 4, 1);
        minimumInf = new IntegerSetting("MinInf", draftText("setup.setting.MinInf"), 3, 0, 5, 1);
        totalValue = new IntegerRangeSetting("TotVal", draftText("setup.setting.TotVal"), 9, 0, 11, 13, 9, 20, 1);
        extraWorms = new BooleanSetting("ExtraWH", draftText("setup.setting.ExtraWH"), true);
        numLegends = new IntegerRangeSetting("Legends", draftText("setup.setting.Legends"), 1, 0, 6, 2, 0, 20, 1);

        // Emojis
        minimumRes.setEmoji(MiscEmojis.resources);
        minimumInf.setEmoji(MiscEmojis.influence);
        totalValue.setEmoji(MiscEmojis.ResInf);
        extraWorms.setEmoji(MiscEmojis.WHalpha);
        numLegends.setEmoji(MiscEmojis.LegendaryPlanet);

        // Other Initialization
        minimumRes.setExtraInfo(draftText("setup.draft.flex.help"));
        minimumInf.setExtraInfo(draftText("setup.draft.flex.help"));

        // Get the correct JSON node for initialization if applicable.
        // Add additional names here to support new generated JSON as needed.
        if (json != null && json.has("sliceSettings")) json = json.get("sliceSettings");

        // Verify this is the correct JSON node and continue initialization
        List<String> historicIDs = new ArrayList<>(List.of("slice"));
        if (json != null
                && json.has("menuId")
                && historicIDs.contains(json.get("menuId").asString(""))) {
            numSlices.initialize(json.get("numSlices"));
            numFactions.initialize(json.get("numFactions"));
            minimumRes.initialize(json.get("minimumRes"));
            minimumInf.initialize(json.get("minimumInf"));
            totalValue.initialize(json.get("totalValue"));
            extraWorms.initialize(json.get("extraWorms"));
            numLegends.initialize(json.get("numLegends"));

            if (json.has("presetSlices")) {
                setPresetSlices(json.get("presetSlices").asText(null));
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Overridden Implementation
    // ---------------------------------------------------------------------------------------------------------------------------------
    @Override
    public List<SettingInterface> settings() {
        List<SettingInterface> ls = new ArrayList<>();
        boolean randomSetup = parent instanceof MiltySettings ms && ms.isRandomSetup();
        if (!randomSetup) {
            ls.add(numFactions);
        }
        if (presetSlices != null) {
            return ls;
        }
        if (!randomSetup) {
            ls.add(numSlices);
        }
        ls.add(minimumRes);
        ls.add(minimumInf);
        ls.add(totalValue);
        ls.add(extraWorms);
        ls.add(numLegends);
        return ls;
    }

    @Override
    public List<Button> specialButtons() {
        String idPrefix = menuAction + "_" + navId() + "_";
        List<Button> ls = new ArrayList<>(super.specialButtons());
        ls.add(Buttons.gray(
                idPrefix + "scpt2025finals", draftText("setup.draft.finals.button"), "<:scpt:1289722139750039634>"));
        if (presetSlices == null) {
            ls.add(Buttons.red(idPrefix + "richPreset", draftText("setup.draft.rich.button"), MiscEmojis.tg));
            ls.add(Buttons.red(idPrefix + "poorPreset", draftText("setup.draft.poor.button"), MiscEmojis.comm));
        }
        ls.add(Buttons.blue(
                idPrefix + "presetSlices~MDL", draftText("setup.draft.slices.button"), MiltyDraftEmojis.sliceA));
        return ls;
    }

    @Override
    public String handleSpecialButtonAction(GenericInteractionCreateEvent event, String action) {
        String error = switch (action) {
            case "scpt2025finals" -> scpt2025finals(event);
            case "richPreset" -> richGalaxy();
            case "poorPreset" -> poorGalaxy();
            case "presetSlices~MDL" -> getPresetSlicesFromUser(event);
            case "presetSlices" -> setPresetSlices(event);
            default -> null;
        };

        return (error == null ? "success" : error);
    }

    @Override
    public String menuSummaryString(String lastSettingTouched) {
        StringBuilder sb = new StringBuilder("# **__").append(menuName).append(":__**");
        for (String line : description) sb.append("\n- *").append(line).append("*");
        sb.append('\n');

        int pad = enabledSettings().stream()
                .map(x -> x.getName().length())
                .max(Comparator.comparingInt(x -> x))
                .orElse(15);
        for (SettingInterface setting : enabledSettings()) {
            sb.append("> ");
            sb.append(setting.longSummary(pad, lastSettingTouched));
            sb.append('\n');
        }
        if (presetSlices != null)
            sb.append(draftText("setup.preset.presetSlices") + " ")
                    .append(presetSlices)
                    .append('\n');
        if (!enabledSettings().isEmpty()) sb.append('\n'); // extra line for formatting

        if (!categories().isEmpty()) {
            List<String> catStrings = new ArrayList<>();
            for (SettingsMenu cat : categories()) {
                catStrings.add(cat.shortSummaryString(false));
            }
            String catStr = String.join("\n\n", catStrings);
            if (sb.length() + catStr.length() > 1999) {
                List<String> shorterCatStrings = new ArrayList<>();
                for (SettingsMenu cat : categories()) {
                    shorterCatStrings.add(cat.shortSummaryString(true));
                }
                catStr = String.join("\n\n", shorterCatStrings);
                if (sb.length() + catStr.length() > 1999) catStr = ""; // give up
            }
            sb.append(catStr);
        }
        return sb.toString();
    }

    @Override
    public String shortSummaryString(boolean descrOnly) {
        StringBuilder sb = new StringBuilder("**__" + menuName + ":__**");
        if (presetSlices != null) {
            sb.append("\n" + draftText("setup.preset.presetSlices") + " ").append(presetSlices);
            return sb.toString();
        }
        return super.shortSummaryString(descrOnly);
    }

    @Override
    protected String resetSettings() {
        presetSlices = null;
        parsedSlices = null;
        return super.resetSettings();
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Specific Implementation
    // ---------------------------------------------------------------------------------------------------------------------------------
    private String scpt2025finals(GenericInteractionCreateEvent event) {
        Game game = null;
        if (getParent() instanceof MiltySettings ms) {
            game = ms.getGame();
            ms.getGameSettings().getMapTemplate().setChosenKey("2025scptFinals");
            List<String> factions = new ArrayList<>(List.of("sol", "xxcha", "jolnar", "keleresm", "ghost", "naalu"));
            ms.getPlayerSettings().getBanFactions().setKeys(Collections.emptyList());
            ms.getPlayerSettings().getPriFactions().setKeys(factions);
        }
        numSlices.setVal(6);
        numFactions.setVal(6);
        List<String> slices = new ArrayList<>(List.of(
                "64,22,45,75,70",
                "74,68,40,60,21",
                "62,39,67,72,38",
                "42,27,34,26,50",
                "41,30,29,80,63",
                "31,25,79,76,78"));
        String ttsString = String.join("|", slices);
        if (game != null) {
            String msg = "Howdy " + game.getPing()
                    + ",\nThis map is WEIRD!!!\nPlease note that the map template was updated to `2025scptFinals`, ";
            msg += "and the faction list was set to a default of: Sol, Xxcha, Jol Nar, Keleres, Creuss, and Naalu.";
            msg +=
                    "\nIf you wish to play instead on a normal map, or with different factions, feel free to edit those settings accordingly.";
            msg += "\nHave fun :)";
            MessageHelper.sendMessageToEventChannel(event, msg);
        }
        return setPresetSlices(ttsString);
    }

    private String richGalaxy() {
        numSlices.setVal(6);
        numFactions.setVal(6);
        minimumRes.setVal(4);
        minimumInf.setVal(5);
        totalValue.setValLow(11);
        totalValue.setValHigh(20);
        extraWorms.setVal(true);
        // oneWormholePerTypePerSlice.setVal(true);
        numLegends.setValLow(2);
        numLegends.setValHigh(20);
        return null;
    }

    private String poorGalaxy() {
        numSlices.setVal(6);
        numFactions.setVal(6);
        minimumRes.setVal(0);
        minimumInf.setVal(0);
        totalValue.setValLow(0);
        totalValue.setValHigh(9);
        extraWorms.setVal(false);
        // oneWormholePerTypePerSlice.setVal(false);
        numLegends.setValLow(0);
        numLegends.setValHigh(1);
        return null;
    }

    private String getPresetSlicesFromUser(GenericInteractionCreateEvent event) {
        String modalId = menuAction + "_" + navId() + "_presetSlices";
        TextInput ttsString = TextInput.create("sliceStrings", TextInputStyle.PARAGRAPH)
                .setPlaceholder("25,69,34,49,45;24,28,46,47,67;...")
                .setMinLength(1)
                .setRequired(true)
                .build();
        Modal modal = Modal.create(modalId, draftText("setup.preset.slices"))
                .addComponents(Label.of(draftText("setup.preset.tts"), ttsString))
                .build();
        if (event instanceof ButtonInteractionEvent buttonEvent) {
            buttonEvent.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
            return null;
        }
        return "Unknown Event";
    }

    private String setPresetSlices(GenericInteractionCreateEvent event) {
        if (event instanceof ModalInteractionEvent modalEvent) {
            String slices = modalEvent.getValue("sliceStrings").getAsString();
            return setPresetSlices(slices);
        }
        return "Unknown Event";
    }

    private String setPresetSlices(String sliceString) {
        if (sliceString == null || sliceString.isEmpty()) {
            return null;
        }

        List<ComponentSource> sources = new ArrayList<>();
        int players = 6;
        presetSlices = sliceString;
        if (parent instanceof MiltySettings mparent) {
            players = mparent.getPlayerSettings().getGamePlayers().getKeys().size();
            sources.addAll(mparent.getSourceSettings().getTileSources());
        }

        String error = null;
        try {
            parsedSlices = MiltyDraftHelper.parseSlices(sliceString, sources);
        } catch (Exception e) {
            error = e.getMessage();
        }
        if (parsedSlices == null || error != null) {
            presetSlices = null;
            if (error != null) return error;
            return draftText("setup.draft.invalid.help");
        } else if (parsedSlices.size() < players) {
            presetSlices = null;
            parsedSlices = null;
            return draftText("setup.draft.few.help");
        }
        return null;
    }
}
