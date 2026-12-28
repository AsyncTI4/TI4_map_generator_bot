package ti4.helpers.settingsFramework.menus;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.modals.Modal;
import net.dv8tion.jda.api.utils.FileUpload;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.helpers.MapTemplateHelper;
import ti4.helpers.settingsFramework.settings.ChoiceSetting;
import ti4.helpers.settingsFramework.settings.IntegerSetting;
import ti4.helpers.settingsFramework.settings.SettingInterface;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.model.MapTemplateModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.MiltyDraftEmojis;
import ti4.service.map.MapTemplateText;
import ti4.service.milty.MiltyDraftHelper;
import ti4.service.milty.MiltyDraftSlice;
import tools.jackson.databind.JsonNode;

@Getter
@JsonIgnoreProperties("messageId")
public class SliceDraftableSettings extends SettingsMenu {

    // TODO: Pre-made maps would be cool.
    public enum MapGenerationMode {
        Milty,
        Nucleus
    }

    // Setting
    private final IntegerSetting numSlices;
    private final ChoiceSetting<MapTemplateModel> mapTemplate;
    private final ChoiceSetting<MapGenerationMode> mapGenerationMode;
    // Categories
    private final NucleusSliceDraftableSettings nucleusSettings;
    private final MiltySliceDraftableSettings miltySettings;
    private final List<SettingsMenu> subMenus;
    // This is handled fully manually as there's a lot of validation to do
    private String presetSlices;

    @JsonIgnore
    private List<MiltyDraftSlice> parsedSlices;

    private int bpp;

    private static final String MENU_ID = "dsSlice";

    SliceDraftableSettings(Game game, JsonNode json, DraftSystemSettings parent) {
        super(
                MENU_ID,
                Msg.of("setup.menu.slices.title"),
                Msg.of("setup.menu.slices.description"),
                parent,
                Lang.of(game));

        // Initialize settings
        int players = game != null ? game.getPlayers().size() : 6;
        numSlices = new IntegerSetting("#Slices", draftText("setup.setting.Slices"), players + 1, 2, 13, 1);
        mapTemplate = new ChoiceSetting<>("Template", draftText("setup.setting.Template"), "6pStandard");
        mapGenerationMode = new ChoiceSetting<>("MapGenMode", draftText("setup.setting.MapGenMode"), "Milty");

        MapTemplateModel initialDefault = getDefaultTemplateForMode(players);
        if (initialDefault != null) {
            mapTemplate.setDefaultKey(initialDefault.getAlias());
            mapTemplate.setChosenKey(initialDefault.getAlias());
        }
        // For initialization, load all templates unfiltered. This helps the default/chosen key be found.
        // It will be filtered properly before offering choices in updateTransientSettings()
        mapTemplate.setAllValues(
                Mapper.getMapTemplates().stream().collect(Collectors.toMap(MapTemplateModel::getAlias, x -> x)));

        mapTemplate.setShow(template -> MapTemplateText.name(template, menuLanguage));
        mapTemplate.setGetExtraInfo(template -> MapTemplateText.description(template, menuLanguage));
        mapGenerationMode.setShow(MapGenerationMode::toString);
        mapGenerationMode.setAllValues(
                Map.of("Milty", MapGenerationMode.Milty, "Nucleus", MapGenerationMode.Nucleus), "Milty");

        // Emojis
        mapTemplate.setEmoji(MiltyDraftEmojis.sliceA);

        // Load JSON if applicable
        if (!(json == null
                || !json.has("menuId")
                || !MENU_ID.equals(json.get("menuId").asString("")))) {
            numSlices.initialize(json.get("numSlices"));
            mapTemplate.initialize(json.get("mapTemplate"));
            mapGenerationMode.initialize(json.get("mapGenerationMode"));

            MapTemplateModel loadedDefault = getDefaultTemplateForMode(players);
            if (loadedDefault != null) {
                mapTemplate.setDefaultKey(loadedDefault.getAlias());
            }

            if (json.has("presetSlices")) {
                setPresetSlices(json.get("presetSlices").asText(null));
            }
        }

        bpp = mapTemplate.getValue().bluePerPlayer();

        // Initialize sub-menus
        subMenus = new ArrayList<>();
        nucleusSettings =
                new NucleusSliceDraftableSettings(game, json != null ? json.get("nucleusSettings") : null, this);
        subMenus.add(nucleusSettings);
        miltySettings = new MiltySliceDraftableSettings(json != null ? json.get("miltySettings") : null, this);
        subMenus.add(miltySettings);
    }

    @Override
    public List<SettingInterface> settings() {
        List<SettingInterface> ls = new ArrayList<>();
        ls.add(mapTemplate);
        ls.add(mapGenerationMode);
        if (presetSlices != null) {
            return ls;
        }
        ls.add(numSlices);
        ls.addAll(getCurrentModeSettings().settings());
        return ls;
    }

    @Override
    public List<Button> specialButtons() {
        String idPrefix = menuAction + "_" + navId() + "_";
        List<Button> ls = new ArrayList<>(super.specialButtons());
        List<Button> proxiedButtons = getCurrentModeSettings().specialButtons();
        for (Button b : proxiedButtons) {
            String customId = b.getCustomId();
            String[] idParts = customId.split("_");
            if (idParts.length < 3) continue;
            String proxyId = idPrefix + idParts[2];
            ls.add(b.withCustomId(proxyId));
        }
        if (!isNucleusMode()) {
            ls.add(Buttons.blue(
                    idPrefix + "presetSlices~MDL", draftText("setup.draft.slices.button"), MiltyDraftEmojis.sliceA));
        } else {
            ls.add(Buttons.blue(
                    idPrefix + "nucleusPresetSlicesAndMap~MDL",
                    draftText("setup.draft.map.button"),
                    MiltyDraftEmojis.sliceA));
        }
        return ls;
    }

    @Override
    public String handleSpecialButtonAction(GenericInteractionCreateEvent event, String action) {
        String error = switch (action) {
            case "presetSlices~MDL" -> getPresetSlicesFromUser(event);
            case "presetSlices" -> setPresetSlices(event);
            case "nucleusPresetSlicesAndMap~MDL" -> getNucleusPresetSlicesAndMapFromUser(event);
            case "nucleusPresetSlicesAndMap" -> setNucleusPresetSlicesAndMapFromEvent(event);
            default -> getCurrentModeSettings().handleSpecialButtonAction(event, action);
        };

        if (action.startsWith("changeTemplate_") && event instanceof StringSelectInteractionEvent sEvent) {
            afterChangeMapTemplateHandler(sEvent);
        }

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
        if (isNucleusMode()) {
            if (nucleusSettings.getPresetSlices() != null)
                sb.append(draftText("setup.preset.presetSlices") + " ")
                        .append(nucleusSettings.getPresetSlices())
                        .append('\n');
            if (nucleusSettings.getPresetMapString() != null)
                sb.append(draftText("setup.preset.presetMap") + " ")
                        .append(nucleusSettings.getPresetMapString())
                        .append('\n');
        }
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
        if (isNucleusMode()) {
            boolean hasNucleusPresets =
                    nucleusSettings.getPresetSlices() != null || nucleusSettings.getPresetMapString() != null;
            if (hasNucleusPresets) {
                if (nucleusSettings.getPresetSlices() != null)
                    sb.append("\n" + draftText("setup.preset.presetSlices") + " ")
                            .append(nucleusSettings.getPresetSlices());
                if (nucleusSettings.getPresetMapString() != null)
                    sb.append("\n" + draftText("setup.preset.presetMap") + " ")
                            .append(nucleusSettings.getPresetMapString());
                return sb.toString();
            }
        }
        return super.shortSummaryString(descrOnly);
    }

    @Override
    protected String resetSettings() {
        presetSlices = null;
        parsedSlices = null;
        subMenus.forEach(SettingsMenu::resetSettings);
        return super.resetSettings();
    }

    @Override
    protected void updateTransientSettings() {
        if (parent instanceof DraftSystemSettings dss) {
            int players = dss.getPlayerUserIds().size();
            Map<String, MapTemplateModel> allowed = Mapper.getMapTemplatesForPlayerCount(players).stream()
                    .filter(getNucleusTemplatePredicate())
                    .collect(Collectors.toMap(MapTemplateModel::getAlias, x -> x));
            MapTemplateModel defaultTemplate = getDefaultTemplateForMode(players);
            if (defaultTemplate != null) {
                mapTemplate.setAllValues(allowed, defaultTemplate.getAlias());
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Helper functions
    // ---------------------------------------------------------------------------------------------------------------------------------

    private void afterChangeMapTemplateHandler(StringSelectInteractionEvent event) {
        FileUpload preview = null;
        if (parent != null && parent instanceof DraftSystemSettings dsparent)
            preview = MapTemplateHelper.generateTemplatePreviewImage(event, dsparent.getGame(), mapTemplate.getValue());
        if (preview != null)
            event.getHook()
                    .sendMessage(draftText("setup.draft.preview.help"))
                    .addFiles(preview)
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        if (mapTemplate.getValue() != null && mapTemplate.getValue().bluePerPlayer() != bpp) {
            if (isNucleusMode()) {
                nucleusSettings.setDefaultsForTemplate(event, mapTemplate.getValue());
                bpp = mapTemplate.getValue().bluePerPlayer();
            } else {
                miltySettings.setDefaultsForTemplate(event, mapTemplate.getValue());
                bpp = mapTemplate.getValue().bluePerPlayer();
            }
        }
    }

    private MapTemplateModel getDefaultTemplateForMode(int players) {
        if (isNucleusMode()) {
            return Mapper.getDefaultNucleusTemplate(players);
        }
        return Mapper.getDefaultMapTemplateForPlayerCount(players);
    }

    private Predicate<MapTemplateModel> getNucleusTemplatePredicate() {
        if (isNucleusMode()) {
            return (MapTemplateModel::isNucleusTemplate);
        }
        return (t -> !t.isNucleusTemplate());
    }

    private SettingsMenu getCurrentModeSettings() {
        return isNucleusMode() ? nucleusSettings : miltySettings;
    }

    private String getPresetSlicesFromUser(GenericInteractionCreateEvent event) {
        if (isNucleusMode()) {
            return draftText("setup.draft.presetError.help");
        }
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
        if (isNucleusMode()) {
            return draftText("setup.draft.presetError.help");
        }
        if (event instanceof ModalInteractionEvent modalEvent) {
            String slices = modalEvent.getValue("sliceStrings").getAsString();
            return setPresetSlices(slices);
        }
        return "Unknown Event";
    }

    public String setPresetSlices(String sliceString) {
        if (sliceString == null || sliceString.isEmpty()) {
            return null;
        }

        if (isNucleusMode()) {
            return draftText("setup.draft.presetError.help");
        }

        List<ComponentSource> sources = new ArrayList<>();
        int players = 6;
        presetSlices = sliceString;
        if (parent instanceof DraftSystemSettings dparent) {
            players = dparent.getPlayerUserIds().size();
            sources.addAll(dparent.getSourceSettings().getTileSources());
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

    private String getNucleusPresetSlicesAndMapFromUser(GenericInteractionCreateEvent event) {
        String modalId = menuAction + "_" + navId() + "_nucleusPresetSlicesAndMap";
        TextInput sliceString = TextInput.create("sliceString", TextInputStyle.PARAGRAPH)
                .setPlaceholder("25,69,34|24,28,46|...")
                .setMinLength(1)
                .setRequired(true)
                .build();
        TextInput mapString = TextInput.create("mapString", TextInputStyle.PARAGRAPH)
                .setPlaceholder("{112} 25 30 -1 -1 -1 83a 35 40 ...")
                .setMinLength(1)
                .setRequired(true)
                .build();
        Modal modal = Modal.create(modalId, draftText("setup.preset.nucleus"))
                .addComponents(
                        Label.of(draftText("setup.preset.triple"), sliceString),
                        Label.of(draftText("setup.preset.map"), mapString))
                .build();
        if (event instanceof ButtonInteractionEvent buttonEvent) {
            buttonEvent.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
            return null;
        }
        return "Unknown Event";
    }

    private String setNucleusPresetSlicesAndMapFromEvent(GenericInteractionCreateEvent event) {
        if (event instanceof ModalInteractionEvent modalEvent) {
            String sliceString = modalEvent.getValue("sliceString").getAsString();
            String mapString = modalEvent.getValue("mapString").getAsString();
            String sliceStringError = nucleusSettings.setPresetSlices(sliceString);
            String mapStringError = nucleusSettings.setPresetMapString(mapString);
            if (sliceStringError == null && mapStringError == null) {
                return null;
            }
            StringBuilder errorSb = new StringBuilder();
            if (sliceStringError != null) {
                errorSb.append(sliceStringError);
            }
            if (!errorSb.isEmpty()) {
                errorSb.append('\n');
            }
            if (mapStringError != null) {
                errorSb.append(mapStringError);
            }
            return errorSb.toString();
        }
        return "Unknown Event";
    }

    public boolean isNucleusMode() {
        return mapGenerationMode.getValue() == MapGenerationMode.Nucleus;
    }
}
