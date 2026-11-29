package ti4.helpers.settingsFramework.menus;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import ti4.game.Game;
import ti4.helpers.EronousTiles;
import ti4.helpers.settingsFramework.settings.BooleanSetting;
import ti4.helpers.settingsFramework.settings.SettingInterface;
import ti4.service.emoji.SourceEmojis;
import tools.jackson.databind.JsonNode;

@Getter
@JsonIgnoreProperties("messageId")
class FrankenHomebrewSettings extends SettingsMenu {

    private final BooleanSetting discoStars;
    private final BooleanSetting blueReverie;
    private final BooleanSetting unchartedSpace;
    private final BooleanSetting lostLegaciesTiles;
    private final BooleanSetting eronous;
    private final BooleanSetting lostLegacies;
    private final BooleanSetting monuments;
    private final BooleanSetting echoesOfYggdrasil;
    private final BooleanSetting wftv;
    private final BooleanSetting refracture;

    FrankenHomebrewSettings(Game game, JsonNode json, SettingsMenu parent) {
        super(
                "homebrewSettings",
                "Franken Homebrew",
                "Adjust the homebrew options used for this Franken draft",
                parent);

        discoStars = new BooleanSetting("DiscoStars", "Discordant Stars", game.isDiscordantStarsMode());
        blueReverie = new BooleanSetting("BlueReverie", "Blue Reverie", game.isBlueReverieMode());
        unchartedSpace = new BooleanSetting("UnchartSpace", "Uncharted Space", game.isUnchartedSpaceStuff());
        lostLegaciesTiles = new BooleanSetting("LostLegaciesTiles", "Lost Legacies Tiles", game.isLostLegaciesTiles());
        eronous = new BooleanSetting("Eronous", "Eronous Tiles", false);
        lostLegacies = new BooleanSetting("LostLegacies", "Lost Legacies", false);
        monuments = new BooleanSetting("Monuments", "Monuments+", game.isMonumentsMode());
        echoesOfYggdrasil = new BooleanSetting("EchoesOfYggdrasil", "Echoes of Yggdrasil", false);
        wftv = new BooleanSetting("Wftv", "WFTV", false);
        refracture = new BooleanSetting("Refracture", "Refracture", game.isRefractureMode());

        discoStars.setEmoji(SourceEmojis.DiscordantStars);
        unchartedSpace.setEmoji(SourceEmojis.DiscordantStars);
        lostLegaciesTiles.setEmoji(SourceEmojis.Theodisi);
        eronous.setEmoji(SourceEmojis.Eronous);
        eronous.setDisabled(!EronousTiles.OFFERED);
        monuments.setEmoji(SourceEmojis.Monuments);
        discoStars.setExtraInfo("Adds Discordant Stars faions only.");
        blueReverie.setExtraInfo("Adds Blue Reverie factions only.");
        unchartedSpace.setExtraInfo("Adds Uncharted Space content.");
        lostLegaciesTiles.setExtraInfo("Adds Lost Legacies tiles to the draft tile pool.");
        lostLegacies.setExtraInfo("Adds Lost Legacies factions only.");
        monuments.setExtraInfo("Adds Monuments+ cards and enables Monument drafting.");
        echoesOfYggdrasil.setExtraInfo("Adds the nine Echoes of Yggdrasil tiles to the draft tile pool.");
        wftv.setExtraInfo("Adds WFTV factions.");
        refracture.setExtraInfo("Enables Refracture layouts and Neutral Reference II.");

        if (json != null && json.has("homebrewSettings")) json = json.get("homebrewSettings");
        if (json != null
                && json.has("menuId")
                && "homebrewSettings".equals(json.get("menuId").asString(""))) {
            discoStars.initialize(json.get("discoStars"));
            blueReverie.initialize(json.get("blueReverie"));
            unchartedSpace.initialize(json.get("unchartedSpace"));
            lostLegaciesTiles.initialize(json.get("lostLegaciesTiles"));
            eronous.initialize(json.get("eronous"));
            lostLegacies.initialize(json.get("lostLegacies"));
            monuments.initialize(json.get("monuments"));
            echoesOfYggdrasil.initialize(json.get("echoesOfYggdrasil"));
            wftv.initialize(json.get("wftv"));
            refracture.initialize(json.get("refracture"));
        }
    }

    @Override
    public String menuSummaryString(String lastSettingTouched) {
        if (parent instanceof FrankenSettings fs) {
            fs.syncFrankendrazDsBrState(lastSettingTouched);
        }
        return super.menuSummaryString(lastSettingTouched) + homebrewNotes();
    }

    @Override
    protected List<SettingInterface> settings() {
        return new ArrayList<>(List.of(
                discoStars,
                blueReverie,
                unchartedSpace,
                lostLegaciesTiles,
                eronous,
                lostLegacies,
                monuments,
                echoesOfYggdrasil,
                wftv,
                refracture));
    }

    @Override
    protected String resetSettings() {
        String err = super.resetSettings();
        if (err != null) return err;
        if (parent instanceof FrankenSettings fs && fs.isFrankendrazMode()) {
            discoStars.setVal(true);
            blueReverie.setVal(true);
        }
        return null;
    }

    private String homebrewNotes() {
        StringBuilder sb = new StringBuilder("""

                > These toggles determine which homebrew Franken will use when the draft starts.

                > Select "New PoK", "Old PoK", or "Thunder's Edge + New PoK" above to set official factions.
                """);

        if (parent instanceof FrankenSettings fs && fs.isFrankendrazMode()) {
            sb.append("""

                > Discordant Stars and Blue Reverie are enabled by default in FrankenDraz. Disable them using the "Disable DS Factions" and "Disable BR Factions" toggles in the main menu.
                > **NOTE**: If you do not have DS/BR on, the max amount of factions per player is 5 for a 6 player game and 7 for a 4 player game.""");
        }
        return sb.toString();
    }
}
