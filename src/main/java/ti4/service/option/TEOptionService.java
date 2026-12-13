package ti4.service.option;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.section.Section;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.franken.ban.BanService;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.draft.TwilightsFallFrankenDraft;
import ti4.game.Game;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperTwilightsFall;
import ti4.helpers.Constants;
import ti4.helpers.RandomHelper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.message.componentsV2.MessageV2Builder;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.model.SourceModel;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.emoji.TI4Emoji;
import ti4.service.fow.GMService;
import ti4.service.franken.FrankenDraftBagService;
import ti4.service.game.MonumentsService;

@UtilityClass
public class TEOptionService {
    private static final String TOGGLE_TF_HOMEBREW_PREFIX = "toggleTfHomebrew_";

    /**
     * These homebrew-toggle confirmations were hardcoded to the public main channel regardless of where the
     * GM clicked from - in a FoW game that leaks setup chatter to every player, so route to the GM room instead.
     */
    private static MessageChannel homebrewChannel(Game game) {
        return game.isFowMode() ? GMService.getGMChannel(game) : game.getMainGameChannel();
    }

    @ButtonHandler("startTFGame")
    public static void startTFGame(Game game, ButtonInteractionEvent event) {
        // ButtonHelper.deleteMessage(event);
        String msg = Texts.getBean().render(Msg.of("setup.twilight.draft"), Lang.of(game), game);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.gray("startTFDraft_bag", Msg.of("setup.twilight.bag.button"), Lang.of(game)));
        // Milty/Nucleus draft slices, tiles and speaker order - in FoW the GM hand-builds the map and sets
        // seat/speaker order via `/fow setup` instead, and tile/draft-order categories are already forced to
        // 0 for FoW (FrankenDraft.isFowExcludedCategory), so those two drafts have nothing left to draft.
        if (!game.isFowMode()) {
            buttons.add(Buttons.gray(
                    "startDraftSystem_andcatPresetMilty", Msg.of("setup.twilight.milty.button"), Lang.of(game)));
            buttons.add(Buttons.gray(
                    "startDraftSystem_andcatPresetNucleus", Msg.of("setup.twilight.nucleus.button"), Lang.of(game)));
        } else {
            // The splice is normally phase 2 after a milty/nucleus draft. In FoW the wizard already does what
            // those drafts would (map, factions, positions, seat/speaker order), so the splice on its own is
            // the RAW-style option here - players still draft their abilities/units/genomes.
            buttons.add(Buttons.gray("startTFDraft_splice", Msg.of("setup.twilight.splice.button"), Lang.of(game)));
            msg += Texts.getBean().render(Msg.of("setup.twilight.fog"), Lang.of(game), game);
        }
        buttons.add(Buttons.red("editTFHomebrew", Msg.of("setup.twilight.options.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg, buttons);
    }

    @ButtonHandler("startTFDraft")
    public static void startTFDraft(ButtonInteractionEvent event, Game game, String buttonID) {
        game.setupTwilightsFallMode(event);
        if (buttonID.endsWith("_splice")) {
            // force=false so any player the GM already set up through the wizard keeps their faction, colour
            // and (crucially) their assigned home position - setUpFrankenFactions with force=true re-parks
            // everyone at the temporary off-map 50x anchors, which would undo the wizard's placements.
            FrankenDraftBagService.setUpFrankenFactions(game, event, false);
            FrankenDraftBagService.clearPlayerHands(game);
            // Same entry point the automatic post-milty splice uses; it deliberately skips seat-order
            // assignment in FoW, since the wizard owns that.
            ButtonHelperTwilightsFall.startInauguralSplice(game);
            ButtonHelper.deleteMessage(event);
            return;
        }
        FrankenDraftBagService.setUpFrankenFactions(game, event, true);
        FrankenDraftBagService.clearPlayerHands(game);
        game.setBagDraft(new TwilightsFallFrankenDraft(game));
        FrankenDraftBagService.startDraft(game);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(value = "editTFHomebrew", save = false)
    private static void postTwilightFallHomebrewOptions(ButtonInteractionEvent event, Game game) {
        String msg = Texts.getBean().render(Msg.of("setup.twilight.homebrew"), Lang.of(game), game);
        List<ContainerChildComponent> sections = getTFHomebrewInfo(game);
        MessageV2Builder builder = new MessageV2Builder(homebrewChannel(game));
        builder.append(msg);
        builder.append(Container.of(sections));
        builder.append(Buttons.doneDeleteButtons(Lang.of(game)));
        builder.send();

        // MessageHelper.sendMessageToChannelWithButtons(game.getMainGameChannel(), msg, buttons);
    }

    private static ContainerChildComponent getSingleTfHomebrewInfo(
            boolean isDisable, String sourceId, String buttonLabel) {
        List<TextDisplay> textDisplays = List.of(TextDisplay.of("invalid sourceId: " + sourceId));
        TI4Emoji sourceEmoji = null;

        SourceModel sourceModel = Mapper.getSource(sourceId);
        if (sourceModel != null) {
            textDisplays = sourceModel.getRepresentationTextDisplays();
            ComponentSource componentSource = sourceModel.getSource();
            if (componentSource != null) {
                sourceEmoji = componentSource.getRawEmoji();
            }
        }

        String buttonId = TOGGLE_TF_HOMEBREW_PREFIX + sourceId;
        Button button = Buttons.rgToggle(isDisable, buttonId, buttonLabel, sourceEmoji);
        return Section.of(button, textDisplays);
    }

    public static List<ContainerChildComponent> getTFHomebrewInfo(Game game) {
        return List.of(
                getSingleTfHomebrewInfo(
                        game.isTkDestroyerCup(), Constants.TK_DESTROYER_CUP, "Twilight Kart: Destroyer Cup"),
                getSingleTfHomebrewInfo(game.isTkNovaCup(), Constants.TK_NOVA_CUP, "Twilight Kart: Nova Cup"),
                getSingleTfHomebrewInfo(game.isTfBr(), Constants.TF_BR, "WhiteTF"),
                getSingleTfHomebrewInfo(game.isTwilightDS(), Constants.TWILIGHT_DS, "Discordant Stars"),
                getSingleTfHomebrewInfo(game.isMonumentsMode(), "monuments", "Monuments+"));
    }

    @ButtonHandler(TOGGLE_TF_HOMEBREW_PREFIX)
    private static void toggleTfHomebrew(ButtonInteractionEvent event, Game game, String buttonID) {
        String homebrew = buttonID.replace(TOGGLE_TF_HOMEBREW_PREFIX, "");
        switch (homebrew) {
            case Constants.TK_DESTROYER_CUP -> {
                game.setTkDestroyerCup(!game.isTkDestroyerCup());
                game.setupTwilightsFallMode(event);
                if (game.isTkDestroyerCup()) {
                    List<Button> buttons = new ArrayList<>();
                    game.removeStoredValue("bannedUnits");
                    buttons.add(Buttons.green(
                            "twilightDSSetup_pruned", Msg.of("setup.twilight.four.button"), Lang.of(game)));
                    buttons.add(Buttons.blue("deleteButtons", Msg.of("setup.twilight.all.button"), Lang.of(game)));
                    MessageHelper.sendMessageToChannel(
                            homebrewChannel(game),
                            Texts.getBean().render(Msg.of("setup.twilight.prune"), Lang.of(game), game),
                            buttons);
                }
            }
            case Constants.TK_NOVA_CUP -> {
                game.setTkNovaCup(!game.isTkNovaCup());
                game.setupTwilightsFallMode(event);
                if (game.isTkNovaCup()) {
                    game.setStoredValue(Constants.TK_NOVA_CUP + "_setup_option", "onePerColor");
                    postTkNovaSetupOptions(game);
                } else {
                    game.removeStoredValue(Constants.TK_NOVA_CUP + "_setup_option");
                }
            }
            case Constants.TF_BR -> {
                game.setTfBr(!game.isTfBr());
                if (game.isTfBr()) {
                    game.setHomebrew(true);
                }
            }
            case Constants.TWILIGHT_DS -> {
                game.setTwilightDS(!game.isTwilightDS());
                if (game.isTwilightDS()) {
                    game.setHomebrew(true);
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(
                            Buttons.green("twilightDSSetup_justds", Msg.of("setup.twilight.ds.button"), Lang.of(game)));
                    buttons.add(Buttons.blue(
                            "twilightDSSetup_mixture", Msg.of("setup.twilight.both.button"), Lang.of(game)));
                    MessageHelper.sendMessageToChannel(
                            homebrewChannel(game),
                            Texts.getBean().render(Msg.of("setup.twilight.choose"), Lang.of(game), game),
                            buttons);
                }
            }
            case "monuments" -> {
                game.setMonumentsMode(!game.isMonumentsMode());
                if (game.isMonumentsMode()) {
                    MonumentsService.applyTwilightsFallMonuments(game);
                    MessageHelper.sendMessageToChannel(
                            homebrewChannel(game),
                            Texts.getBean().render(Msg.of("setup.twilight.added"), Lang.of(game), game));
                }
            }
        }
        ButtonHelper.deleteMessage(event);
        postTwilightFallHomebrewOptions(event, game);
    }

    private static void postTkNovaSetupOptions(Game game) {
        String msg = Texts.getBean().render(Msg.of("setup.twilight.nova"), Lang.of(game), game);
        /*
        Not implemented:
               - **Both, but lock Colors:** Include all 16 Kings. However, when, for example, the
               red vanilla king is picked, the red Nova Cup king can no longer be picked (and vice versa).
               - **Both, but draft Color first:** Include all 16 Kings, but only draft the color at first.
               After everyone has drafted a color, each player can choose which king of that color they want to play.
        */
        List<Map.Entry<String, String>> options = List.of(
                Map.entry(
                        "onePerColor",
                        Texts.getBean().render(Msg.of("setup.twilight.onePerColor.button"), Lang.of(game), game)),
                Map.entry(
                        "unrestricted",
                        Texts.getBean().render(Msg.of("setup.twilight.unrestricted.button"), Lang.of(game), game)),
                Map.entry(
                        "onlyNova",
                        Texts.getBean().render(Msg.of("setup.twilight.onlyNova.button"), Lang.of(game), game)),
                Map.entry(
                        "onlyVanilla",
                        Texts.getBean().render(Msg.of("setup.twilight.onlyVanilla.button"), Lang.of(game), game)));
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, String> entry : options) {
            String buttonID = "tkNovaSetup_" + entry.getKey();
            String buttonLabel = entry.getValue();
            if (entry.getKey().equals(game.getStoredValue(Constants.TK_NOVA_CUP + "_setup_option"))) {
                buttons.add(Buttons.green(buttonID, buttonLabel));
            } else {
                buttons.add(Buttons.red(buttonID, buttonLabel));
            }
        }
        MessageHelper.sendMessageToChannel(homebrewChannel(game), msg, buttons);
    }

    @ButtonHandler("tkNovaSetup_")
    public static void tkNovaSetup(ButtonInteractionEvent event, Game game, String buttonID) {
        String optionId = buttonID.split("_")[1];
        if (optionId.equals(game.getStoredValue(Constants.TK_NOVA_CUP + "_setup_option"))) {
            return;
        }
        game.setStoredValue(Constants.TK_NOVA_CUP + "_setup_option", optionId);
        postTkNovaSetupOptions(game);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("twilightDSSetup_")
    public static void twilightDSSetup(ButtonInteractionEvent event, Game game, String buttonID) {
        String choice = buttonID.split("_")[1];
        switch (choice.toLowerCase()) {
            case "justds" -> {
                MessageHelper.sendMessageToChannel(
                        homebrewChannel(game),
                        Texts.getBean().render(Msg.of("setup.twilight.only"), Lang.of(game), game));
                List<String> allCards = Mapper.getDeck("techs_tf").getNewShuffledDeck();
                game.removeStoredValue("bannedTechs");
                for (String tech : allCards) {
                    BanService.appendStoredValue(game, "bannedTechs", tech);
                }
            }
            case "mixture" -> {
                MessageHelper.sendMessageToChannel(
                        homebrewChannel(game),
                        Texts.getBean().render(Msg.of("setup.twilight.mixed"), Lang.of(game), game));
                List<String> allCards = Mapper.getDeck("techs_tf").getNewShuffledDeck();
                game.removeStoredValue("bannedTechs");
                for (TechnologyModel tech : Mapper.getTechs().values()) {
                    if (tech.getSource() == ComponentSource.twilight_ds) {
                        allCards.add(tech.getID());
                    }
                }
                Collections.shuffle(allCards, RandomHelper.current());
                StringBuilder msg = new StringBuilder(
                        Texts.getBean().render(Msg.of("setup.twilight.abilities"), Lang.of(game), game));
                for (int x = 0; x < allCards.size() / 2; x++) {
                    BanService.appendStoredValue(game, "bannedTechs", allCards.get(x));
                    msg.append(Mapper.getTech(allCards.get(x)).getName()).append("\n");
                }
                MessageHelper.sendMessageToChannel(homebrewChannel(game), msg.toString());
            }
            case "pruned" -> {
                MessageHelper.sendMessageToChannel(
                        homebrewChannel(game),
                        Texts.getBean().render(Msg.of("setup.twilight.pruned"), Lang.of(game), game));
                List<String> allCards = Mapper.getDeck("twilight_kart_units").getNewShuffledDeck();
                game.removeStoredValue("bannedUnits");
                StringBuilder msg =
                        new StringBuilder(Texts.getBean().render(Msg.of("setup.twilight.units"), Lang.of(game), game));
                Map<UnitType, Integer> unitCount = new HashMap<>();

                for (String unit : allCards) {
                    UnitModel un = Mapper.getUnit(unit);
                    UnitType type = un.getUnitType();
                    unitCount.put(type, unitCount.getOrDefault(type, 0) + 1);
                    if (unitCount.get(type) > 4) {
                        BanService.appendStoredValue(game, "bannedUnits", unit);
                        msg.append(un.getName()).append("\n");
                    }
                }
                MessageHelper.sendMessageToChannel(homebrewChannel(game), msg.toString());
            }
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("chooseExp_")
    public static void chooseExp(ButtonInteractionEvent event, Game game, String buttonID) {
        String choice = buttonID.split("_")[1];
        switch (choice.toLowerCase()) {
            case "newpok" -> {
                game.removeStoredValue("useOldPok");
                game.setThundersEdge(false);
                game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_pok"));
            }
            case "oldpok" -> {
                game.setStoredValue("useOldPok", "true");
                game.setThundersEdge(false);
            }
            case "te" -> {
                game.setThundersEdge(true);
                game.removeStoredValue("useOldPok");
            }
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("setup.create.expansionSelected").with("expansion", choice.toLowerCase(Locale.ROOT)),
                game);
    }

    @ButtonHandler(value = "offerTEOptionButtons", save = false)
    public static void offerTEOptionButtons(Game game, MessageChannel channel) {
        List<Button> galacticEventButtons = getGalacticEventButtons(game);
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, Msg.of("setup.events.prompt"), Lang.of(game), game, galacticEventButtons);

        // String msg =
        //         "Thunder's Edge contains a new version of mecatol rex, which is legendary (it's ability allows you to
        // discard and then draw a secret objective). If you want to play with this new version of mecatol rex in your
        // game, press this button and it will be added to the map when secrets are dealt.";
        // List<Button> buttons = new ArrayList<>();
        // buttons.add(Buttons.green("addLegendaryMecatol", "Use Legendary Mecatol Rex"));
        // buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        // MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(channel, msg, buttons);

        // msg =
        //         "Thunder's Edge contains a new anomaly, called an entropic scar, which gives faction tech in status
        // phase at the cost of a strategy command token. If you want the bot's milty to potentially include this scar
        // (and other TE tiles), press this button.";
        // buttons = new ArrayList<>();
        // buttons.add(Buttons.green("addEntropicScar", "Use Entropic Scar & Other Tiles"));
        // buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        // MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(channel, msg, buttons);

        // msg =
        //         "Thunder's Edge contains two new strategy cards, Construction and Warfare. You can use them in this
        // game by pressing the button below.";

    }

    public static List<Button> getGalacticEventButtons(Game game) {
        List<Button> galacticEventButtons = new ArrayList<>();

        if (game.isMinorFactionsMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_minorFactions_disable",
                    Msg.of("setup.events.minorFactions.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_minorFactions_enable",
                    Msg.of("setup.events.minorFactions.enable.button"),
                    Lang.of(game)));
        }
        if (game.isHiddenAgendaMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_hiddenAgenda_disable",
                    Msg.of("setup.events.hiddenAgenda.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_hiddenAgenda_enable",
                    Msg.of("setup.events.hiddenAgenda.enable.button"),
                    Lang.of(game)));
        }
        if (game.isAgeOfExplorationMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_ageOfExploration_disable",
                    Msg.of("setup.events.ageOfExploration.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_ageOfExploration_enable",
                    Msg.of("setup.events.ageOfExploration.enable.button"),
                    Lang.of(game)));
        }
        if (game.isTotalWarMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_totalWar_disable", Msg.of("setup.events.totalWar.disable.button"), Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_totalWar_enable", Msg.of("setup.events.totalWar.enable.button"), Lang.of(game)));
        }
        if (game.isDangerousWildsMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_DangerousWilds_disable",
                    Msg.of("setup.events.dangerousWilds.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_DangerousWilds_enable",
                    Msg.of("setup.events.dangerousWilds.enable.button"),
                    Lang.of(game)));
        }
        if (game.isAgeOfFightersMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_AgeOfFighters_disable",
                    Msg.of("setup.events.ageOfFighters.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_AgeOfFighters_enable",
                    Msg.of("setup.events.ageOfFighters.enable.button"),
                    Lang.of(game)));
        }
        if (game.isMercenariesForHireMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_MercenariesForHire_disable",
                    Msg.of("setup.events.mercenariesForHire.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_MercenariesForHire_enable",
                    Msg.of("setup.events.mercenariesForHire.enable.button"),
                    Lang.of(game)));
        }
        if (game.isZealousOrthodoxyMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_ZealousOrthodoxy_disable",
                    Msg.of("setup.events.zealousOrthodoxy.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_ZealousOrthodoxy_enable",
                    Msg.of("setup.events.zealousOrthodoxy.enable.button"),
                    Lang.of(game)));
        }
        if (game.isCulturalExchangeProgramMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_CulturalExchangeProgram_disable",
                    Msg.of("setup.events.culturalExchangeProgram.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_CulturalExchangeProgram_enable",
                    Msg.of("setup.events.culturalExchangeProgram.enable.button"),
                    Lang.of(game)));
        }
        if (game.isRapidMobilizationMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_RapidMobilization_disable",
                    Msg.of("setup.events.rapidMobilization.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_RapidMobilization_enable",
                    Msg.of("setup.events.rapidMobilization.enable.button"),
                    Lang.of(game)));
        }
        if (game.isCosmicPhenomenaeMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_Cosmic_disable", Msg.of("setup.events.cosmic.disable.button"), Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_Cosmic_enable", Msg.of("setup.events.cosmic.enable.button"), Lang.of(game)));
        }
        if (game.isMonumentToTheAgesMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_Monument_disable", Msg.of("setup.events.monument.disable.button"), Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_Monument_enable", Msg.of("setup.events.monument.enable.button"), Lang.of(game)));
        }
        if (game.isWeirdWormholesMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_WeirdWormholes_disable",
                    Msg.of("setup.events.weirdWormholes.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_WeirdWormholes_enable",
                    Msg.of("setup.events.weirdWormholes.enable.button"),
                    Lang.of(game)));
        }
        if (game.isCosmicConvergenceMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_CosmicConvergence_disable",
                    Msg.of("setup.events.cosmicConvergence.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_CosmicConvergence_enable",
                    Msg.of("setup.events.cosmicConvergence.enable.button"),
                    Lang.of(game)));
        }
        if (game.isWildWildGalaxyMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_WildGalaxy_disable",
                    Msg.of("setup.events.wildGalaxy.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_WildGalaxy_enable",
                    Msg.of("setup.events.wildGalaxy.enable.button"),
                    Lang.of(game)));
        }
        if (game.isCallOfTheVoidMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_CallOfTheVoid_disable",
                    Msg.of("setup.events.callOfTheVoid.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_CallOfTheVoid_enable",
                    Msg.of("setup.events.callOfTheVoid.enable.button"),
                    Lang.of(game)));
        }
        if (game.isConventionsOfWarAbandonedMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_Conventions_disable",
                    Msg.of("setup.events.conventions.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_Conventions_enable",
                    Msg.of("setup.events.conventions.enable.button"),
                    Lang.of(game)));
        }
        if (game.isAdventOfTheWarsunMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_AdventOfTheWarsun_disable",
                    Msg.of("setup.events.adventOfTheWarsun.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_AdventOfTheWarsun_enable",
                    Msg.of("setup.events.adventOfTheWarsun.enable.button"),
                    Lang.of(game)));
        }
        if (game.isCivilizedSocietyMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_CivilizedSociety_disable",
                    Msg.of("setup.events.civilizedSociety.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_CivilizedSociety_enable",
                    Msg.of("setup.events.civilizedSociety.enable.button"),
                    Lang.of(game)));
        }
        if (game.isStellarAtomicsMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_StellarAtomics_disable",
                    Msg.of("setup.events.stellarAtomics.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_StellarAtomics_enable",
                    Msg.of("setup.events.stellarAtomics.enable.button"),
                    Lang.of(game)));
        }
        if (game.isAgeOfCommerceMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_ageOfCommerce_disable",
                    Msg.of("setup.events.ageOfCommerce.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_ageOfCommerce_enable",
                    Msg.of("setup.events.ageOfCommerce.enable.button"),
                    Lang.of(game)));
        }
        if (game.isPlayersChoiceMode()) {
            galacticEventButtons.add(Buttons.red(
                    "enableDaneMode_PlayersChoice_disable",
                    Msg.of("setup.events.playersChoice.disable.button"),
                    Lang.of(game)));
        } else {
            galacticEventButtons.add(Buttons.green(
                    "enableDaneMode_PlayersChoice_enable",
                    Msg.of("setup.events.playersChoice.enable.button"),
                    Lang.of(game)));
        }

        galacticEventButtons.add(Buttons.doneDeleteButtons(Lang.of(game)));

        return galacticEventButtons;
    }
}
