package ti4.helpers.settingsFramework.menus;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.settingsFramework.settings.BooleanSetting;
import ti4.helpers.settingsFramework.settings.ListSetting;
import ti4.helpers.settingsFramework.settings.SettingInterface;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import tools.jackson.databind.JsonNode;

// This is a sub-menu
@Getter
@JsonIgnoreProperties("messageId")
public class PlayerFactionSettings extends SettingsMenu {
    // ---------------------------------------------------------------------------------------------------------------------------------
    // Settings & Submenus
    // ---------------------------------------------------------------------------------------------------------------------------------
    private final BooleanSetting presetDraftOrder;
    private final BooleanSetting dsBrFactionsOnly;
    private ListSetting<Player> gamePlayers;
    private final ListSetting<FactionModel> banFactions;
    private final ListSetting<FactionModel> priFactions;
    private final FactionSourceSettings factionSourceSettings;

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Constructor & Initialization
    // ---------------------------------------------------------------------------------------------------------------------------------
    public PlayerFactionSettings(Game game, JsonNode json, SettingsMenu parent) {
        super(
                "players",
                Msg.of("setup.menu.players.title"),
                Msg.of("setup.menu.players.description"),
                parent,
                Lang.of(game));

        // Initialize Settings to default values
        presetDraftOrder = new BooleanSetting("StaticOrder", draftText("setup.setting.StaticOrder"), false);
        dsBrFactionsOnly = new BooleanSetting("DsBrFactionsOnly", draftText("setup.setting.DsBrFactionsOnly"), false);

        // Initialize values & keys for gamePlayers
        Set<Entry<String, Player>> allPlayers = game.getPlayers().entrySet();
        Set<String> defaultPlayers =
                game.getPlayers().values().stream().map(Player::getUserID).collect(Collectors.toSet());
        Set<String> players =
                Optional.ofNullable(gamePlayers).map(ListSetting::getKeys).orElse(defaultPlayers);
        gamePlayers = new ListSetting<>(
                "Players",
                draftText("setup.setting.Players"),
                draftText("setup.draft.add.button"),
                draftText("setup.draft.remove.button"),
                allPlayers,
                players,
                defaultPlayers);

        // Initialize values & keys for ban/priority factions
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

        // Emojis
        banFactions.setGetEmoji(FactionModel::getFactionEmoji);
        priFactions.setGetEmoji(FactionModel::getFactionEmoji);

        // Other Initialization
        banFactions.setShow(this::factionLabel);
        gamePlayers.setShow(Player::getUserName);
        priFactions.setShow(this::factionLabel);
        priFactions.setExtraInfo(draftText("setup.draft.priority.help"));
        presetDraftOrder.setExtraInfo(draftText("setup.draft.order.help"));

        // Finish initializing transient settings here
        updateTransientSettings();

        // Get the correct JSON node for initialization if applicable.
        // Add additional names here to support new generated JSON as needed.
        if (json != null && json.has("playerSettings")) json = json.get("playerSettings");

        // Verify this is the correct JSON node and continue initialization
        List<String> historicIDs = new ArrayList<>(List.of("players"));
        if (json != null
                && json.has("menuId")
                && historicIDs.contains(json.get("menuId").asString(""))) {
            presetDraftOrder.initialize(json.get("presetDraftOrder"));
            dsBrFactionsOnly.initialize(json.get("dsBrFactionsOnly"));
            gamePlayers.initialize(json.get("gamePlayers"));
            banFactions.initialize(json.get("banFactions"));
            priFactions.initialize(json.get("priFactions"));
        }

        factionSourceSettings = new FactionSourceSettings(json, this);
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Overridden Implementation
    // ---------------------------------------------------------------------------------------------------------------------------------
    @Override
    protected List<SettingsMenu> categories() {
        return List.of(factionSourceSettings);
    }

    @Override
    public List<SettingInterface> settings() {
        List<SettingInterface> ls = new ArrayList<>();
        ls.add(gamePlayers);
        ls.add(presetDraftOrder);
        ls.add(dsBrFactionsOnly);
        ls.add(banFactions);
        ls.add(priFactions);
        return ls;
    }

    @Override
    protected void updateTransientSettings() {
        if (parent instanceof MiltySettings m) {
            List<ComponentSource> sources = m.getSourceSettings().getFactionSources();
            boolean dsOrBrEnabled =
                    sources.contains(ComponentSource.ds) || sources.contains(ComponentSource.blue_reverie);
            dsBrFactionsOnly.setDisabled(!dsOrBrEnabled);
            if (!dsOrBrEnabled) {
                dsBrFactionsOnly.setVal(false);
            }
            List<String> nonDraftable = List.of("obsidian", "neutral", "keleresa", "keleresx");

            Map<String, FactionModel> allFactions = Mapper.getFactionsValues().stream()
                    .filter(model -> sources.contains(model.getSource()))
                    .filter(model -> !nonDraftable.contains(model.getAlias()))
                    .collect(Collectors.toMap(FactionModel::getAlias, f -> f));
            banFactions.setAllValues(allFactions);
            priFactions.setAllValues(allFactions);

            if (m.getGame().getPlayers().size() != gamePlayers.getAllValues().size())
                gamePlayers.setAllValues(m.getGame().getPlayers());
        }
    }

    @Override
    public List<Button> specialButtons() {
        String idPrefix = menuAction + "_" + navId() + "_";
        List<Button> ls = new ArrayList<>(super.specialButtons());

        ls.add(Buttons.green(idPrefix + "teFactions", draftText("setup.draft.prioritize.button")));
        return ls;
    }

    @Override
    public String handleSpecialButtonAction(GenericInteractionCreateEvent event, String action) {
        String error = switch (action) {
            case "teFactions" -> prioritizeTEFactions();
            default -> null;
        };

        return (error == null ? "success" : error);
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Specific Implementation
    // ---------------------------------------------------------------------------------------------------------------------------------
    private String prioritizeTEFactions() {
        if (parent != null && parent instanceof MiltySettings) {

            List<String> newKeys = new ArrayList<>();
            for (FactionModel model : priFactions.getAllValues().values()) {
                if (model.getSource() == ComponentSource.thunders_edge) newKeys.add(model.getAlias());
            }
            priFactions.setKeys(newKeys);
        }
        return null;
    }
}
