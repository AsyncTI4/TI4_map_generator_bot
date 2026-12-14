package ti4.helpers.settingsFramework.menus;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Getter;
import ti4.game.Game;
import ti4.helpers.settingsFramework.settings.IntegerSetting;
import ti4.helpers.settingsFramework.settings.ListSetting;
import ti4.helpers.settingsFramework.settings.SettingInterface;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import tools.jackson.databind.JsonNode;

@Getter
@JsonIgnoreProperties("messageId")
public class BaseGameMiniMiltyFactionSettings extends SettingsMenu {

    private static final String MENU_ID = "dsFaction";
    private static final List<ComponentSource> FACTION_SOURCES = List.of(ComponentSource.base);

    private final IntegerSetting numFactions;
    private final ListSetting<FactionModel> banFactions;
    private final ListSetting<FactionModel> priFactions;

    public BaseGameMiniMiltyFactionSettings(Game game, JsonNode json, BaseGameMiniMiltySettings parent) {
        super(
                MENU_ID,
                Msg.of("setup.menu.factions.title"),
                Msg.of("setup.menu.factions.description"),
                parent,
                Lang.of(game));

        int players = parent.getPlayerUserIds().size();
        numFactions = new IntegerSetting("#Factions", draftText("setup.setting.Factions"), players + 1, 2, 30, 1);

        Set<String> empty = new HashSet<>();
        Set<Entry<String, FactionModel>> allFactions = new HashSet<>();
        banFactions = new ListSetting<>(
                "BanFactions",
                draftText("setup.setting.BanFactions"),
                draftText("setup.draft.ban.button"),
                draftText("setup.draft.unban.button"),
                allFactions,
                empty,
                empty);
        priFactions = new ListSetting<>(
                "PriFactions",
                draftText("setup.setting.PriFactions"),
                draftText("setup.draft.prefer.button"),
                draftText("setup.draft.unprefer.button"),
                allFactions,
                empty,
                empty);

        banFactions.setGetEmoji(FactionModel::getFactionEmoji);
        priFactions.setGetEmoji(FactionModel::getFactionEmoji);

        banFactions.setShow(this::factionLabel);
        priFactions.setShow(this::factionLabel);
        priFactions.setExtraInfo(draftText("setup.draft.priority.help"));

        // ListSetting only restores keys that are present in allValues.
        updateTransientSettings();
        if (!(json == null
                || !json.has("menuId")
                || !MENU_ID.equals(json.get("menuId").asString("")))) {
            numFactions.initialize(json.get("numFactions"));
            banFactions.initialize(json.get("banFactions"));
            priFactions.initialize(json.get("priFactions"));
        }
    }

    @Override
    public List<SettingInterface> settings() {
        List<SettingInterface> ls = new ArrayList<>();
        ls.add(numFactions);
        ls.add(banFactions);
        ls.add(priFactions);
        return ls;
    }

    @Override
    void updateTransientSettings() {
        Map<String, FactionModel> allFactions = getAvailableBaseFactions();
        banFactions.setAllValues(allFactions);
        priFactions.setAllValues(allFactions);
    }

    private static Map<String, FactionModel> getAvailableBaseFactions() {
        return Mapper.getFactionsValues().stream()
                .filter(model -> FACTION_SOURCES.contains(model.getSource()))
                .collect(Collectors.toMap(FactionModel::getAlias, f -> f));
    }
}
