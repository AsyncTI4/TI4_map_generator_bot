package ti4.helpers.settingsFramework.menus;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import lombok.Getter;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.game.Game;
import ti4.helpers.EronousTiles;
import ti4.helpers.settingsFramework.settings.BooleanSetting;
import ti4.helpers.settingsFramework.settings.SettingInterface;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.SourceEmojis;
import ti4.service.game.ActionCardDeckAliases;
import tools.jackson.databind.JsonNode;

// This is a sub-menu
@Getter
@JsonIgnoreProperties("messageId")
public class SourceSettings extends SettingsMenu {
    private static final Pattern TOG = Pattern.compile("tog");
    // Old JSON key for the Thunder's Edge toggle. Only read, so drafts saved before the rename keep their setting.
    @Deprecated
    private static final String LEGACY_THUNDERS_EDGE_KEY = "teDemo";
    // ---------------------------------------------------------------------------------------------------------------------------------
    // Settings & Submenus
    // ---------------------------------------------------------------------------------------------------------------------------------
    private final BooleanSetting base;
    private final BooleanSetting pok;
    private final BooleanSetting codexes;
    private final BooleanSetting discoStars;
    private final BooleanSetting betaTestMode;
    private final BooleanSetting unchartedSpace;
    private final BooleanSetting lostLegaciesTiles;
    private final BooleanSetting blueReverie;
    private final BooleanSetting absol;
    private final BooleanSetting ignis;
    private final BooleanSetting eronous;
    private final BooleanSetting actionCardDeck2;
    private final BooleanSetting thundersEdge;
    private final BooleanSetting whispers;
    private final BooleanSetting deepreaches;
    private final BooleanSetting lostLegacies;
    private final BooleanSetting monuments;
    private final BooleanSetting echoesOfYggdrasil;
    private final BooleanSetting refracture;
    private final BooleanSetting restrategising;

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Constructor & Initialization
    // ---------------------------------------------------------------------------------------------------------------------------------
    SourceSettings(Game game, JsonNode json, SettingsMenu parent) {
        super(
                "source",
                Msg.of("setup.menu.sources.title"),
                Msg.of("setup.menu.sources.description"),
                parent,
                Lang.of(game));

        // Initialize Settings to default values
        base = new BooleanSetting("BaseGame", draftText("common.baseGame"), true);
        pok = new BooleanSetting("PoK", draftText("setup.setting.PoK"), true);
        codexes = new BooleanSetting("Codexes", draftText("setup.setting.Codexes"), true);
        betaTestMode = new BooleanSetting("Beta", draftText("setup.setting.Beta"), game.isTestBetaFeaturesMode());
        discoStars =
                new BooleanSetting("DiscoStars", draftText("setup.setting.DiscoStars"), game.isDiscordantStarsMode());
        thundersEdge =
                new BooleanSetting("ThundersEdge", draftText("setup.setting.ThundersEdge"), game.isThundersEdge());
        unchartedSpace = new BooleanSetting("UnchartSpace", "Uncharted Space", game.isUnchartedSpaceStuff());
        lostLegaciesTiles = new BooleanSetting(
                "LostLegaciesTiles", draftText("setup.setting.LostLegaciesTiles"), game.isLostLegaciesTiles());
        blueReverie = new BooleanSetting("BlueReverie", "Blue Reverie", game.isBlueReverieMode());
        absol = new BooleanSetting("Absol", draftText("setup.setting.Absol"), game.isAbsolMode());
        ignis = new BooleanSetting(
                "Ignis",
                draftText("setup.setting.Ignis"),
                game.getTechnologyDeckID().toLowerCase().contains("baldrick"));
        eronous = new BooleanSetting("Eronous", draftText("setup.setting.Eronous"), false);
        whispers = new BooleanSetting("WhispersVoid", "Whispers from the Void", false);
        deepreaches = new BooleanSetting("DeepReaches", "Deep Reaches", false);
        lostLegacies = new BooleanSetting("LostLegacies", "Lost Legacies", false);
        monuments = new BooleanSetting("Monuments", "Monuments+", game.isMonumentsMode());
        echoesOfYggdrasil = new BooleanSetting("EchoesOfYggdrasil", "Echoes of Yggdrasil", false);
        refracture = new BooleanSetting("Refracture", "Refracture", game.isRefractureMode());
        restrategising = new BooleanSetting(
                "Restrategising", draftText("setup.setting.Restrategising"), game.isRestrategisingMode());
        actionCardDeck2 =
                new BooleanSetting("ActionCardDeck2", draftText("setup.setting.ActionCardDeck2"), game.isAcd2());
        // Emojis
        base.setEmoji(SourceEmojis.TI4BaseGame);
        pok.setEmoji(SourceEmojis.TI4PoK);
        codexes.setEmoji(FactionEmojis.Keleres);
        discoStars.setEmoji(SourceEmojis.DiscordantStars);
        unchartedSpace.setEmoji(SourceEmojis.DiscordantStars);
        lostLegaciesTiles.setEmoji(SourceEmojis.Theodisi);
        blueReverie.setEmoji(SourceEmojis.BlueReverie);
        absol.setEmoji(SourceEmojis.Absol);
        eronous.setEmoji(SourceEmojis.Eronous);
        eronous.setDisabled(!EronousTiles.OFFERED);
        actionCardDeck2.setEmoji(SourceEmojis.ActionDeck2);
        deepreaches.setEmoji(SourceEmojis.DeepReaches);
        lostLegacies.setEmoji(SourceEmojis.Theodisi);
        monuments.setEmoji(SourceEmojis.Monuments);
        restrategising.setEmoji(SourceEmojis.Restrategising);

        // Other Initialization
        discoStars.setExtraInfo(draftText("setup.draft.ds.help"));
        blueReverie.setExtraInfo(draftText("setup.draft.br.help"));
        unchartedSpace.setExtraInfo(draftText("setup.draft.us.help"));
        lostLegaciesTiles.setExtraInfo(draftText("setup.draft.ll.help"));
        lostLegacies.setExtraInfo(draftText("setup.draft.llf.help"));
        monuments.setExtraInfo(draftText("setup.draft.mon.help"));
        echoesOfYggdrasil.setExtraInfo(draftText("setup.draft.echo.help"));
        refracture.setExtraInfo(draftText("setup.draft.ref.help"));
        // miltymod.setExtraInfo("NOTE: this is NOT \"milty draft\", this is a homebrew mod that replaces components in
        // the game");

        // Get the correct JSON node for initialization if applicable.
        // Add additional names here to support new generated JSON as needed.
        if (json != null && json.has("sourceSettings")) json = json.get("sourceSettings");

        // Verify this is the correct JSON node and continue initialization
        List<String> historicIDs = new ArrayList<>(List.of("source"));
        if (json != null
                && json.has("menuId")
                && historicIDs.contains(json.get("menuId").asString(""))) {
            base.initialize(json.get("base"));
            pok.initialize(json.get("pok"));
            codexes.initialize(json.get("codexes"));
            discoStars.initialize(json.get("discoStars"));
            thundersEdge.initialize(
                    json.has("thundersEdge") ? json.get("thundersEdge") : json.get(LEGACY_THUNDERS_EDGE_KEY));
            unchartedSpace.initialize(json.get("unchartedSpace"));
            lostLegaciesTiles.initialize(json.get("lostLegaciesTiles"));
            blueReverie.initialize(json.get("blueReverie"));
            absol.initialize(json.get("absol"));
            ignis.initialize(json.get("ignis"));
            eronous.initialize(json.get("eronous"));
            whispers.initialize(json.get("whispers"));
            deepreaches.initialize(json.get("deepreaches"));
            lostLegacies.initialize(json.get("lostLegacies"));
            monuments.initialize(json.get("monuments"));
            echoesOfYggdrasil.initialize(json.get("echoesOfYggdrasil"));
            refracture.initialize(json.get("refracture"));
            restrategising.initialize(json.get("restrategising"));
            actionCardDeck2.initialize(json.get("actionCardDeck2"));
        }
        base.setEditable(false);
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Overridden Implementation
    // ---------------------------------------------------------------------------------------------------------------------------------
    @Override
    public List<SettingInterface> settings() {
        List<SettingInterface> ls = new ArrayList<>();
        // Add settings to the list. Any marked 'disabled' will not show
        ls.add(base);
        ls.add(pok);
        ls.add(codexes);
        ls.add(thundersEdge);
        ls.add(discoStars);
        ls.add(blueReverie);
        ls.add(unchartedSpace);
        ls.add(lostLegaciesTiles);
        ls.add(absol);
        ls.add(ignis);
        ls.add(eronous);
        ls.add(whispers);
        ls.add(deepreaches);
        ls.add(lostLegacies);
        ls.add(monuments);
        ls.add(echoesOfYggdrasil);
        ls.add(refracture);
        ls.add(restrategising);
        ls.add(actionCardDeck2);
        return ls;
    }

    @Override
    protected String handleSpecialButtonAction(GenericInteractionCreateEvent event, String action) {
        if (action.startsWith("tog") && event instanceof ButtonInteractionEvent bEvent) {
            String setting = TOG.matcher(action).replaceFirst("");
            afterChangeSources(bEvent, setting);
        }
        return null;
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Specific Implementation / Helpers
    // ---------------------------------------------------------------------------------------------------------------------------------
    @JsonIgnore
    public List<ComponentSource> getTileSources() {
        List<ComponentSource> sources = new ArrayList<>();
        if (base.isVal()) sources.add(ComponentSource.base);
        if (pok.isVal()) sources.add(ComponentSource.pok);
        if (thundersEdge.isVal()) sources.add(ComponentSource.thunders_edge);
        if (codexes.isVal())
            sources.addAll(List.of(
                    ComponentSource.codex1, ComponentSource.codex2, ComponentSource.codex3, ComponentSource.codex4));
        if (discoStars.isVal()) sources.add(ComponentSource.ds);
        if (unchartedSpace.isVal()) sources.add(ComponentSource.uncharted_space);
        if (lostLegaciesTiles.isVal()) sources.add(ComponentSource.theodisi);
        if (absol.isVal()) sources.add(ComponentSource.absol);
        if (EronousTiles.OFFERED && eronous.isVal()) sources.add(ComponentSource.eronous);
        return sources;
    }

    @JsonIgnore
    public List<ComponentSource> getFactionSources() {
        List<ComponentSource> sources = new ArrayList<>();
        if (base.isVal()) sources.add(ComponentSource.base);
        if (pok.isVal()) sources.add(ComponentSource.pok);
        if (codexes.isVal())
            sources.addAll(List.of(
                    ComponentSource.codex1, ComponentSource.codex2, ComponentSource.codex3, ComponentSource.codex4));
        if (discoStars.isVal()) sources.add(ComponentSource.ds);
        if (blueReverie.isVal()) sources.add(ComponentSource.blue_reverie);
        if (absol.isVal()) sources.add(ComponentSource.absol);
        if (thundersEdge.isVal()) sources.add(ComponentSource.thunders_edge);
        if (eronous.isVal()) sources.add(ComponentSource.eronous);
        if (ignis.isVal()) sources.add(ComponentSource.ignis_aurora);
        if (whispers.isVal()) sources.add(ComponentSource.wftv);
        if (deepreaches.isVal()) sources.add(ComponentSource.beans);
        if (lostLegacies.isVal()) sources.add(ComponentSource.theodisi);
        return sources;
    }

    private void afterChangeSources(ButtonInteractionEvent event, String setting) {
        Game game = null;
        DeckSettings decks = null;
        if (parent instanceof MiltySettings ms) {
            game = ms.getGame();
            decks = ms.getGameSettings().getDecks();
        } else if (parent instanceof DraftSystemSettings dss) {
            game = dss.getGame();
            decks = dss.getGameSetupSettings().getDecks();
        }
        if (game == null || decks == null) return;

        switch (setting) {
            case "PoK" -> {
                game.setBaseGameMode(!pok.isVal());
                matchActionDeck2ToExpansions(decks);
                event.getHook()
                        .sendMessage(
                                "This setting doesn't fully change the decks, please resolve manually after starting the draft if you actually want to play base game mode. You can ping Bothelper for assistance.")
                        .setEphemeral(true)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case "Codexes" ->
                event.getHook()
                        .sendMessage("This setting doesn't really do much. It only disables Keleres.")
                        .setEphemeral(true)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            case "DiscoStars" ->
                event.getHook()
                        .sendMessage(
                                "This setting only controls factions. If you want technologies, relics, explores, etc, you need to also enable **__Uncharted Space__**.")
                        .setEphemeral(true)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            case "ThundersEdge" -> {
                game.setThundersEdge(thundersEdge.isVal());
                matchActionDeck2ToExpansions(decks);
            }
            case "ActionCardDeck2" -> {
                decks.getActionCards().setChosenKey(actionCardDeckAlias());
                Msg notice = Msg.of("setup.draft.actionCardDeckOnly")
                        .with("deck", decks.getActionCards().getValue().getName());
                event.getHook()
                        .sendMessage(notice.build(game))
                        .setEphemeral(true)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case "Ignis" -> {
                boolean ignis = this.ignis.isVal();

                // Decks with both
                String relic = ignis ? "relics_baldrick" : "relics_pok";
                String techs = ignis ? "techs_baldrick" : "techs_pok_c4";

                // Decks for ABSOL
                String agenda = ignis ? "agendas_baldrick" : "agendas_pok";

                String sc = ignis ? "ignis_aurora" : "pok";

                game.setStrategyCardSet(sc);
                game.setEventDeckID("events_baldrick");
                // set 'em up
                decks.getRelics().setChosenKey(relic);
                decks.getTechs().setChosenKey(techs);
                decks.getAgendas().setChosenKey(agenda);

                String absolDS = "Reset your decks to include all of the Ignis cards.";
                String pokStr = "Reset your decks to include only PoK cards.";
                event.getHook()
                        .sendMessage((ignis) ? absolDS : pokStr)
                        .setEphemeral(true)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case "UnchartSpace", "Absol" -> {
                boolean abs = absol.isVal();
                boolean us = unchartedSpace.isVal();
                boolean both = abs && us;
                boolean acd2 = actionCardDeck2.isVal();

                // Decks with both
                String relic = both ? "relics_absol_ds" : (abs ? "relics_absol" : (us ? "relics_ds" : "relics_pok"));
                String techs = both ? "techs_ds_absol" : (abs ? "techs_absol" : (us ? "techs_ds" : "techs_pok_c4"));

                // Decks for ABSOL
                String agenda = abs ? "agendas_absol" : "agendas_pok";

                // Decks for Uncharted Space
                String explore = us ? "explores_DS" : "explores_pok";
                String acs = acd2 ? actionCardDeckAlias() : (us ? "action_cards_ds" : "action_cards_pok");

                decks.getRelics().setChosenKey(relic);
                decks.getTechs().setChosenKey(techs);
                decks.getAgendas().setChosenKey(agenda);
                decks.getExplores().setChosenKey(explore);
                decks.getActionCards().setChosenKey(acs);

                var inclusions = new ArrayList<String>();
                if (abs) inclusions.add("Absol Mod");
                if (us) inclusions.add("Uncharted Space");
                if (acd2) inclusions.add("Action Deck 2");
                String message = inclusions.isEmpty()
                        ? "Reset your decks to include only PoK cards."
                        : "Reset your decks to include all of the " + String.join(" and ", inclusions) + " cards.";
                event.getHook()
                        .sendMessage(message)
                        .setEphemeral(true)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case "Eronous" -> {}
            case "Monuments" -> game.setMonumentsMode(monuments.isVal());
            case "Refracture" -> game.setRefractureMode(refracture.isVal());
            case "Restrategising" -> game.setRestrategisingMode(restrategising.isVal());
            case "EchoesOfYggdrasil" ->
                game.setStoredValue(
                        ti4.helpers.Constants.INCLUDE_ECHOES_OF_YGGDRASIL_TILES,
                        Boolean.toString(echoesOfYggdrasil.isVal()));
        }
        if (restrategising.isVal()
                && (("Restrategising".equals(setting) && hasEnabledHomebrew()) || enabledHomebrewSetting(setting))) {
            event.getHook()
                    .sendMessage(Msg.of("setup.setting.restrategisingHomebrewWarning")
                            .build(Lang.of(event, game)))
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private boolean hasEnabledHomebrew() {
        return discoStars.isVal()
                || unchartedSpace.isVal()
                || lostLegaciesTiles.isVal()
                || blueReverie.isVal()
                || absol.isVal()
                || ignis.isVal()
                || eronous.isVal()
                || whispers.isVal()
                || deepreaches.isVal()
                || lostLegacies.isVal()
                || monuments.isVal()
                || echoesOfYggdrasil.isVal()
                || refracture.isVal();
    }

    private boolean enabledHomebrewSetting(String setting) {
        return switch (setting) {
            case "DiscoStars" -> discoStars.isVal();
            case "UnchartSpace" -> unchartedSpace.isVal();
            case "LostLegaciesTiles" -> lostLegaciesTiles.isVal();
            case "BlueReverie" -> blueReverie.isVal();
            case "Absol" -> absol.isVal();
            case "Ignis" -> ignis.isVal();
            case "Eronous" -> eronous.isVal();
            case "WhispersVoid" -> whispers.isVal();
            case "DeepReaches" -> deepreaches.isVal();
            case "LostLegacies" -> lostLegacies.isVal();
            case "Monuments" -> monuments.isVal();
            case "EchoesOfYggdrasil" -> echoesOfYggdrasil.isVal();
            case "Refracture" -> refracture.isVal();
            default -> false;
        };
    }

    private void matchActionDeck2ToExpansions(DeckSettings decks) {
        if (actionCardDeck2.isVal()) decks.getActionCards().setChosenKey(actionCardDeckAlias());
    }

    private String actionCardDeckAlias() {
        if (actionCardDeck2.isVal()) return ActionCardDeckAliases.actionDeck2(pok.isVal(), thundersEdge.isVal());
        if (unchartedSpace.isVal()) return "action_cards_ds";
        return ActionCardDeckAliases.standard(pok.isVal(), thundersEdge.isVal());
    }
}
