package ti4.discord.interactions.buttons;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.MapSegmentService;
import ti4.website.AsyncTi4WebsiteHelper;

public final class Buttons {

    public enum ButtonColor {
        green,
        red,
        gray,
        blue
    }

    public static final Button GET_A_TECH = green("acquireATech", "Get a Technology");
    public static final Button GET_A_UNIT_TECH_WITH_INF =
            green("acquireAUnitTechWithInf", "Get a Unit Upgrade Technology");
    public static final Button GET_A_FREE_TECH = green("acquireAFreeTech", "Get a Technology");
    public static final Button REDISTRIBUTE_CCs = green("redistributeCCButtons", "Redistribute Command Tokens");

    @Deprecated
    public static final Button DONE_DELETE_BUTTONS = gray("deleteButtons", "Done");

    @Deprecated
    public static final Button CANCEL = gray("deleteButtons", "Cancel");

    @Deprecated
    public static final Button DECLINE_DELETE_BUTTONS = red("deleteButtons", "Decline");

    @Deprecated
    public static final Button DONE_RED_DELETE_BUTTONS = red("deleteButtons", "Done");

    @Deprecated
    public static final Button DELETE_BUTTONS = red("deleteButtons", "Delete Buttons");

    @Deprecated
    public static final Button CANCEL_DELETE_BUTTONS = red("deleteButtons", "Cancel");

    @Deprecated
    public static final Button DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS = DoneButtonKind.EXHAUSTING.bareRed("");

    @Deprecated
    public static final Button DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT = DoneButtonKind.EXHAUSTING.red("spitItOut");

    @Deprecated
    public static final Button DONE_EXHAUSTING_PLANETS_FINISH_COMPONENT_ACTION =
            red("finishComponentAction_spitItOut", "Done Exhausting Planets");

    @Deprecated
    public static final Button DECLINE_DELETE_BUTTONS_GRAY = gray("deleteButtons", "Decline");

    public static final Button WARFARE_BUILD_AT_HOME = green("warfareBuild", "Build At Home");
    public static final Button WARFARE_TE_BUILD_AT_HOME = green("warfareTeBuild", "Build At Home");
    public static final Button SPEND_AND_GAIN_COMMAND_TOKENS =
            green("leadershipGenerateCCButtons", "Spend & Gain Command Tokens");
    public static final Button CONSTRUCTION_PLACE_1_PDS = green("construction_pds", "Place 1 PDS", UnitEmojis.pds);
    public static final Button CONSTRUCTION_PLACE_1_SPACE_DOCK =
            green("construction_spacedock", "Place 1 space dock", UnitEmojis.spacedock);
    public static final Button CONSTRUCTION_PLACE_A_MONUMENT =
            green("construction_agesmonument", "Place A Monument (Cost 5 TG)");
    public static final Button REPLENISH_COMMODITIES = gray("sc_refresh", "Replenish Commodities", MiscEmojis.comm);
    public static final Button DRAW_1_ABILITY = green("drawSingularNewSpliceCard_ability", "Draw 1 Ability");
    public static final Button DRAW_1_UNIT_UPGRADE = green("drawSingularNewSpliceCard_units", "Draw 1 Unit Upgrade");
    public static final Button NON_SC_DRAW_SECRET_OBJECTIVE =
            gray("non_sc_draw_so", "Draw Secret Objective", CardEmojis.SecretObjective);
    public static final Button SC_DRAW_SECRET_OBJECTIVE =
            gray("sc_draw_so", "Draw Secret Objective", CardEmojis.SecretObjective);
    public static final Button SC_DRAW_2_ACTION_CARDS =
            gray("sc_ac_draw", "Draw 2 Action Cards", CardEmojis.ActionCard);
    public static final Button DRAW_1_ACTION_CARD_DELETE = green("draw_1_ACDelete", "Draw 1 Action Card");
    public static final Button DIPLO_READY_2_PLANETS = green("diploRefresh2", "Ready 2 Planets");
    public static final Button DIPLO_READY_PLANETS = green("diploRefresh2", "Ready Planets");

    @Deprecated
    public static final Button TRANSACTION = blue("transaction", "Transaction");

    public static final Button USE_PRODUCTION_BIOMES =
            blue("useProductionBiomes", "Use Production Biomes", FactionEmojis.Hacan);

    @Deprecated
    public static final Button PASS_ON_AFTERS = blue("declineToQueueAnAfter", "Pass On \"After\"s");

    @Deprecated
    public static final Button PASS_ON_WHENS = blue("declineToQueueAWhen", "Pass On \"When\"s");

    public static final Button GAIN_1_COMMODITY = blue("gain_1_comms", "Gain 1 Commodity", MiscEmojis.comm);
    public static final Button FLIP_AGENDA = blue("flip_agenda", "Flip Agenda");

    @Deprecated
    public static final Button PRE_VOTE = green("preVote", "Pre-Vote");

    @Deprecated
    public static final Button PRE_ABSTAIN = blue("resolvePreassignment_Abstain On Agenda", "Pre-Abstain");

    public static final Button ERASE_MY_VOTE = red("eraseMyVote", "Erase my vote & have me vote again");
    public static final Button ERASE_MY_RIDERS = red("eraseMyRiders", "Erase my riders");
    public static final Button DONT_DO_ANYTHING = red("deleteButtons", "Don't do anything");
    public static final Button DONT_ROLL_ANYTHING = red("deleteButtons", "Don't Roll Anything");

    @Deprecated
    public static final Button PLAY_A_WHEN = red("queueAWhen", "Play A \"When\"");

    @Deprecated
    public static final Button CANCEL_THE_HIT = gray("deleteButtons", "Cancel The Hit");

    public static final Button PROCEED_TO_SCORING_OBJECTIVES =
            gray("proceed_to_scoring", "Proceed to Scoring Objectives");
    public static final Button RESEARCH_A_TECHNOLOGY = gray("acquireATech_deleteThisMessage", "Research a Technology");
    public static final Button PLACE_A_TOMB_TOKEN = green("startAncientEmpire", "Place a Tomb Token");
    public static final Button READY_A_COMPONENT = gray("anarchy2secondary", "Ready a Component");
    public static final Button FACTION_EMBED = green("factionEmbedRefresh", "Refresh Faction Display");
    public static final Button DEAL_2_SO =
            green("deal2SOToAll", "Deal 2 Secret Objectives To All", CardEmojis.SecretObjectiveAlt);

    // Cards Info Buttons
    @Deprecated
    public static final Button EDIT_SUMMARIES = blue("editEndOfRoundSummaries", "Edit Summaries");

    @Deprecated
    public static final Button EDIT_NOTEPAD = blue("notepadEdit~MDL", "Edit Notes");

    @Deprecated
    public static final Button POST_NOTEPAD = blue("notepadPost", "Post Notes");

    private static final Button REFRESH_AC_INFO = green("refreshACInfo", "Action Card Info", CardEmojis.ActionCard);
    private static final Button REFRESH_AC_INFO_TF =
            green("refreshACInfo", "Action Card Info", CardEmojis.TF_Action_Card);
    private static final Button REFRESH_PN_INFO = green("refreshPNInfo", "Promissory Notes Info", CardEmojis.PN);
    private static final Button REFRESH_SO_INFO =
            green("refreshSOInfo", "Secret Objectives Info", CardEmojis.SecretObjective);
    private static final Button REFRESH_ABILITY_INFO = green("refreshAbilityInfo", "Ability Info");
    public static final Button REFRESH_MONUMENT_INFO = green("refreshMonumentInfo", "Monument Info");
    private static final Button REFRESH_BREAKTHROUGH_INFO =
            green(Constants.REFRESH_BREAKTHROUGH_INFO, "Breakthrough Info");
    public static final Button REFRESH_RELIC_INFO =
            green(Constants.REFRESH_RELIC_INFO, "Relic Info", ExploreEmojis.Relic);
    public static final Button REFRESH_LEADER_INFO =
            green(Constants.REFRESH_LEADER_INFO, "Leader Info", LeaderEmojis.Hero);
    public static final Button REFRESH_UNIT_INFO =
            green(Constants.REFRESH_UNIT_INFO, "Unit Info", TechEmojis.UnitUpgradeTech);
    public static final Button REFRESH_ALL_UNIT_INFO = green(Constants.REFRESH_ALL_UNIT_INFO, "Show All Units");
    public static final Button REFRESH_TECH_INFO = green(Constants.REFRESH_TECH_INFO, "Technology Info");
    public static final Button REFRESH_PLANET_INFO =
            green(Constants.REFRESH_PLANET_INFO, "Planet Info", PlanetEmojis.SemLor);

    public static final Button OFFER_PING_OPTIONS_BUTTON =
            gray("playerPref_personalPingInterval", "Personal Ping Interval");

    // Map buttons
    public static final Button SHOW_DECKS = blue("offerDeckButtons", "Show Decks");
    public static final Button REFRESH_MAP = gray("showGameAgain", "Refresh Map");

    public static final List<Button> REFRESH_INFO_BUTTONS = List.of(
            REFRESH_AC_INFO,
            REFRESH_PN_INFO,
            REFRESH_SO_INFO,
            REFRESH_ABILITY_INFO,
            REFRESH_RELIC_INFO,
            REFRESH_LEADER_INFO,
            REFRESH_UNIT_INFO,
            REFRESH_TECH_INFO,
            REFRESH_PLANET_INFO,
            FACTION_EMBED);
    public static final List<Button> REFRESH_INFO_BUTTONS_TE = List.of(
            REFRESH_AC_INFO,
            REFRESH_PN_INFO,
            REFRESH_SO_INFO,
            REFRESH_ABILITY_INFO,
            REFRESH_RELIC_INFO,
            REFRESH_LEADER_INFO,
            REFRESH_UNIT_INFO,
            REFRESH_TECH_INFO,
            REFRESH_BREAKTHROUGH_INFO,
            REFRESH_PLANET_INFO,
            FACTION_EMBED);
    public static final List<Button> REFRESH_INFO_BUTTONS_TF = List.of(
            REFRESH_AC_INFO,
            REFRESH_SO_INFO,
            REFRESH_ABILITY_INFO,
            REFRESH_RELIC_INFO,
            REFRESH_LEADER_INFO,
            REFRESH_UNIT_INFO,
            REFRESH_TECH_INFO,
            REFRESH_PLANET_INFO,
            FACTION_EMBED);

    public static Button refreshPlotInfo(Player player) {
        TI4Emoji plotFaction = player.hasAbility("bladesorchestra") ? FactionEmojis.Obsidian : FactionEmojis.Firmament;
        return green("refreshPlotInfo", "Plot Info", plotFaction);
    }

    public static Button localizedInfoButton(Button button, SupportedLanguage language) {
        if (language.isEnglish()) return button;
        Msg label = switch (button.getCustomId()) {
            case "refreshACInfo" -> Msg.of("cardsinfo.refresh.ac.button");
            case "refreshPNInfo" -> Msg.of("cardsinfo.refresh.pn.button");
            case "refreshSOInfo" -> Msg.of("cardsinfo.refresh.so.button");
            case "refreshAbilityInfo" -> Msg.of("cardsinfo.refresh.ability.button");
            case Constants.REFRESH_RELIC_INFO -> Msg.of("cardsinfo.refresh.relic.button");
            case Constants.REFRESH_LEADER_INFO -> Msg.of("cardsinfo.refresh.leader.button");
            case Constants.REFRESH_UNIT_INFO -> Msg.of("cardsinfo.refresh.unit.button");
            case Constants.REFRESH_ALL_UNIT_INFO -> Msg.of("cardsinfo.refresh.all.button");
            case Constants.REFRESH_TECH_INFO -> Msg.of("cardsinfo.refresh.tech.button");
            case Constants.REFRESH_BREAKTHROUGH_INFO -> Msg.of("cardsinfo.refresh.breakthrough.button");
            case Constants.REFRESH_PLANET_INFO -> Msg.of("cardsinfo.refresh.planet.button");
            case "factionEmbedRefresh" -> Msg.of("common.refreshFactionDisplay.button");
            case "refreshMonumentInfo" -> Msg.of("cardsinfo.refresh.monument.button");
            case "refreshPlotInfo" -> Msg.of("cardsinfo.refresh.plot.button");
            default -> null;
        };
        return label == null ? button : button.withLabel(label.build(language));
    }

    public static List<Button> mapImageButtons(Game game, @Nullable String segment) {
        List<Button> buttons = mapImageButtons(game);
        if (segment != null) {
            buttons.replaceAll(button -> "showGameAgain".equals(button.getCustomId())
                    ? gray(MapSegmentService.withSegment("showGameAgain", segment), button.getLabel())
                    : button);
        }
        return buttons;
    }

    public static List<Button> mapImageButtons(Game game) {
        SupportedLanguage language = game == null ? SupportedLanguage.EN : Lang.of(game);
        List<Button> buttonsWeb = new ArrayList<>();
        if (game != null && !game.isFowMode()) {
            if (AsyncTi4WebsiteHelper.uploadsEnabled()) {
                String url = "https://asyncti4.com/game/" + game.getName() + "/newui";
                buttonsWeb.add(Button.link(
                        url, Msg.of("common.mapImage.website.button").build(language)));
            }
            buttonsWeb.add(green("gameInfoButtons", Msg.of("common.mapImage.playerInfo.button"), language));
        }
        buttonsWeb.add(green("cardsInfo", Msg.of("common.mapImage.cardsInfo.button"), language));
        buttonsWeb.add(blue("offerDeckButtons", Msg.of("fow.gm.decks.button"), language));
        if (game != null && game.isTwilightsFallMode()) {
            buttonsWeb.add(green("showSpliceDecks", Msg.of("common.mapImage.spliceDecks.button"), language));
        }
        if (game != null
                && game.isMercenariesForHireMode()
                && game.getRealPlayers().size() > 0) {
            buttonsWeb.add(green("showTopOfMercDeck", Msg.of("common.mapImage.mercenaryDeck.button"), language));
        }
        buttonsWeb.add(gray("showGameAgain", Msg.of("common.refreshMap.button"), language));
        return buttonsWeb;
    }

    private static final int PAGE_SIZE = 20;

    /** A blue button (primary style) */
    public static Button blue(String buttonID, String buttonLabel) {
        return makeButton(ButtonStyle.PRIMARY, buttonID, buttonLabel, null);
    }

    /** A blue button (primary style) with an emoji */
    public static Button blue(String buttonID, String buttonLabel, String emoji) {
        return makeButton(ButtonStyle.PRIMARY, buttonID, buttonLabel, emoji);
    }

    /** A blue button (primary style) with an emoji */
    public static Button blue(String buttonID, String buttonLabel, TI4Emoji emoji) {
        return makeButton(ButtonStyle.PRIMARY, buttonID, buttonLabel, emoji == null ? null : emoji.toString());
    }

    /** A gray button (secondary style) */
    public static Button gray(String buttonID, String buttonLabel) {
        return makeButton(ButtonStyle.SECONDARY, buttonID, buttonLabel, null);
    }

    /** A gray button (secondary style) with an emoji */
    public static Button gray(String buttonID, String buttonLabel, String emoji) {
        return makeButton(ButtonStyle.SECONDARY, buttonID, buttonLabel, emoji);
    }

    /** A gray button (secondary style) with an emoji */
    public static Button gray(String buttonID, String buttonLabel, TI4Emoji emoji) {
        return makeButton(ButtonStyle.SECONDARY, buttonID, buttonLabel, emoji == null ? null : emoji.toString());
    }

    /** A green button (success style) */
    public static Button green(String buttonID, String buttonLabel) {
        return makeButton(ButtonStyle.SUCCESS, buttonID, buttonLabel, null);
    }

    /** A green button (success style) with an emoji */
    public static Button green(String buttonID, String buttonLabel, String emoji) {
        return makeButton(ButtonStyle.SUCCESS, buttonID, buttonLabel, emoji);
    }

    /** A green button (success style) with an emoji */
    public static Button green(String buttonID, String buttonLabel, TI4Emoji emoji) {
        return makeButton(ButtonStyle.SUCCESS, buttonID, buttonLabel, emoji == null ? null : emoji.toString());
    }

    /** A red button (danger style) */
    public static Button red(String buttonID, String buttonLabel) {
        return makeButton(ButtonStyle.DANGER, buttonID, buttonLabel, null);
    }

    /** A red button (danger style) with an emoji */
    public static Button red(String buttonID, String buttonLabel, String emoji) {
        return makeButton(ButtonStyle.DANGER, buttonID, buttonLabel, emoji);
    }

    /** A red button (danger style) with an emoji */
    public static Button red(String buttonID, String buttonLabel, TI4Emoji emoji) {
        return makeButton(ButtonStyle.DANGER, buttonID, buttonLabel, emoji == null ? null : emoji.toString());
    }

    public static Button blue(String buttonID, Msg label, SupportedLanguage lang) {
        return makeLocalizedButton(ButtonStyle.PRIMARY, buttonID, label, lang, null);
    }

    public static Button blue(String buttonID, Msg label, SupportedLanguage lang, TI4Emoji emoji) {
        return makeLocalizedButton(ButtonStyle.PRIMARY, buttonID, label, lang, emojiText(emoji));
    }

    public static Button blue(String buttonID, Msg label, SupportedLanguage lang, String emoji) {
        return makeLocalizedButton(ButtonStyle.PRIMARY, buttonID, label, lang, emoji);
    }

    public static Button gray(String buttonID, Msg label, SupportedLanguage lang) {
        return makeLocalizedButton(ButtonStyle.SECONDARY, buttonID, label, lang, null);
    }

    public static Button gray(String buttonID, Msg label, SupportedLanguage lang, TI4Emoji emoji) {
        return makeLocalizedButton(ButtonStyle.SECONDARY, buttonID, label, lang, emojiText(emoji));
    }

    public static Button gray(String buttonID, Msg label, SupportedLanguage lang, String emoji) {
        return makeLocalizedButton(ButtonStyle.SECONDARY, buttonID, label, lang, emoji);
    }

    public static Button green(String buttonID, Msg label, SupportedLanguage lang) {
        return makeLocalizedButton(ButtonStyle.SUCCESS, buttonID, label, lang, null);
    }

    public static Button green(String buttonID, Msg label, SupportedLanguage lang, TI4Emoji emoji) {
        return makeLocalizedButton(ButtonStyle.SUCCESS, buttonID, label, lang, emojiText(emoji));
    }

    public static Button green(String buttonID, Msg label, SupportedLanguage lang, String emoji) {
        return makeLocalizedButton(ButtonStyle.SUCCESS, buttonID, label, lang, emoji);
    }

    public static Button red(String buttonID, Msg label, SupportedLanguage lang) {
        return makeLocalizedButton(ButtonStyle.DANGER, buttonID, label, lang, null);
    }

    public static Button red(String buttonID, Msg label, SupportedLanguage lang, TI4Emoji emoji) {
        return makeLocalizedButton(ButtonStyle.DANGER, buttonID, label, lang, emojiText(emoji));
    }

    public static Button red(String buttonID, Msg label, SupportedLanguage lang, String emoji) {
        return makeLocalizedButton(ButtonStyle.DANGER, buttonID, label, lang, emoji);
    }

    public static Button blue(String buttonID, Msg label, @Nullable Game game) {
        return blue(buttonID, label, Lang.of(game));
    }

    public static Button blue(String buttonID, Msg label, @Nullable Game game, TI4Emoji emoji) {
        return blue(buttonID, label, Lang.of(game), emoji);
    }

    public static Button blue(String buttonID, Msg label, @Nullable Game game, String emoji) {
        return blue(buttonID, label, Lang.of(game), emoji);
    }

    public static Button blue(String buttonID, Msg label, @Nullable Player player) {
        return blue(buttonID, label, Lang.of(player));
    }

    public static Button blue(String buttonID, Msg label, @Nullable Player player, TI4Emoji emoji) {
        return blue(buttonID, label, Lang.of(player), emoji);
    }

    public static Button blue(String buttonID, Msg label, @Nullable Player player, String emoji) {
        return blue(buttonID, label, Lang.of(player), emoji);
    }

    public static Button gray(String buttonID, Msg label, @Nullable Game game) {
        return gray(buttonID, label, Lang.of(game));
    }

    public static Button gray(String buttonID, Msg label, @Nullable Game game, TI4Emoji emoji) {
        return gray(buttonID, label, Lang.of(game), emoji);
    }

    public static Button gray(String buttonID, Msg label, @Nullable Game game, String emoji) {
        return gray(buttonID, label, Lang.of(game), emoji);
    }

    public static Button gray(String buttonID, Msg label, @Nullable Player player) {
        return gray(buttonID, label, Lang.of(player));
    }

    public static Button gray(String buttonID, Msg label, @Nullable Player player, TI4Emoji emoji) {
        return gray(buttonID, label, Lang.of(player), emoji);
    }

    public static Button gray(String buttonID, Msg label, @Nullable Player player, String emoji) {
        return gray(buttonID, label, Lang.of(player), emoji);
    }

    public static Button green(String buttonID, Msg label, @Nullable Game game) {
        return green(buttonID, label, Lang.of(game));
    }

    public static Button green(String buttonID, Msg label, @Nullable Game game, TI4Emoji emoji) {
        return green(buttonID, label, Lang.of(game), emoji);
    }

    public static Button green(String buttonID, Msg label, @Nullable Game game, String emoji) {
        return green(buttonID, label, Lang.of(game), emoji);
    }

    public static Button green(String buttonID, Msg label, @Nullable Player player) {
        return green(buttonID, label, Lang.of(player));
    }

    public static Button green(String buttonID, Msg label, @Nullable Player player, TI4Emoji emoji) {
        return green(buttonID, label, Lang.of(player), emoji);
    }

    public static Button green(String buttonID, Msg label, @Nullable Player player, String emoji) {
        return green(buttonID, label, Lang.of(player), emoji);
    }

    public static Button red(String buttonID, Msg label, @Nullable Game game) {
        return red(buttonID, label, Lang.of(game));
    }

    public static Button red(String buttonID, Msg label, @Nullable Game game, TI4Emoji emoji) {
        return red(buttonID, label, Lang.of(game), emoji);
    }

    public static Button red(String buttonID, Msg label, @Nullable Game game, String emoji) {
        return red(buttonID, label, Lang.of(game), emoji);
    }

    public static Button red(String buttonID, Msg label, @Nullable Player player) {
        return red(buttonID, label, Lang.of(player));
    }

    public static Button red(String buttonID, Msg label, @Nullable Player player, TI4Emoji emoji) {
        return red(buttonID, label, Lang.of(player), emoji);
    }

    public static Button red(String buttonID, Msg label, @Nullable Player player, String emoji) {
        return red(buttonID, label, Lang.of(player), emoji);
    }

    public static Button doneDeleteButtons(SupportedLanguage lang) {
        return gray("deleteButtons", Msg.of("common.done.button"), lang);
    }

    public static Button cancelTheHit(SupportedLanguage lang) {
        return gray("deleteButtons", Msg.of("combat.hits.cancelTheHit.button"), lang);
    }

    public static Button doneExhaustingPlanets(SupportedLanguage lang) {
        return DoneButtonKind.EXHAUSTING.bareRed("", lang);
    }

    public static Button doneExhaustingPlanetsSpitItOut(SupportedLanguage lang) {
        return DoneButtonKind.EXHAUSTING.red("spitItOut", lang);
    }

    public static Button doneExhaustingPlanetsFinishComponentAction(SupportedLanguage lang) {
        return red("finishComponentAction_spitItOut", DoneButtonKind.EXHAUSTING.labelMsg(), lang);
    }

    public static Button cancel(SupportedLanguage lang) {
        return gray("deleteButtons", Msg.of("common.cancel.button"), lang);
    }

    public static Button transaction(SupportedLanguage lang) {
        return blue("transaction", Msg.of("common.transaction.button"), lang);
    }

    public static Button editSummaries(SupportedLanguage lang) {
        return blue("editEndOfRoundSummaries", Msg.of("common.editSummaries.button"), lang);
    }

    public static Button editNotepad(SupportedLanguage lang) {
        return blue("notepadEdit~MDL", Msg.of("common.editNotepad.button"), lang);
    }

    public static Button postNotepad(SupportedLanguage lang) {
        return blue("notepadPost", Msg.of("common.postNotepad.button"), lang);
    }

    public static Button refreshInfo(SupportedLanguage lang) {
        return green("refreshInfoButtons", Msg.of("common.refreshInfo.button"), lang);
    }

    public static Button declineDeleteButtons(SupportedLanguage lang) {
        return red("deleteButtons", Msg.of("common.decline.button"), lang);
    }

    public static Button doneRedDeleteButtons(SupportedLanguage lang) {
        return red("deleteButtons", Msg.of("common.done.button"), lang);
    }

    public static Button deleteButtons(SupportedLanguage lang) {
        return red("deleteButtons", Msg.of("common.deleteButtons.button"), lang);
    }

    public static Button cancelDeleteButtons(SupportedLanguage lang) {
        return red("deleteButtons", Msg.of("common.cancel.button"), lang);
    }

    public static Button declineDeleteButtonsGray(SupportedLanguage lang) {
        return gray("deleteButtons", Msg.of("common.decline.button"), lang);
    }

    public static Button dontDoAnything(SupportedLanguage lang) {
        return red("deleteButtons", Msg.of("common.dontDoAnything.button"), lang);
    }

    public static Button passOnWhens(SupportedLanguage lang) {
        return blue("declineToQueueAWhen", Msg.of("agenda.whens.passOnWhens.button"), lang);
    }

    public static Button passOnAfters(SupportedLanguage lang) {
        return blue("declineToQueueAnAfter", Msg.of("agenda.afters.passOnAfters.button"), lang);
    }

    public static Button playAWhen(SupportedLanguage lang) {
        return red("queueAWhen", Msg.of("common.playWhen.button"), lang);
    }

    public static Button preVote(SupportedLanguage lang) {
        return green("preVote", Msg.of("agenda.preVote.preVote.button"), lang);
    }

    public static Button preAbstain(SupportedLanguage lang) {
        return blue("resolvePreassignment_Abstain On Agenda", Msg.of("agenda.preVote.preAbstain.button"), lang);
    }

    public static Button getATech(SupportedLanguage lang) {
        return green("acquireATech", Msg.of("common.getTechnology.button"), lang);
    }

    public static Button getAFreeTech(SupportedLanguage lang) {
        return green("acquireAFreeTech", Msg.of("common.getTechnology.button"), lang);
    }

    public static Button getAUnitTechWithInf(SupportedLanguage lang) {
        return green("acquireAUnitTechWithInf", Msg.of("common.researchUnitUpgradeTechnology.button"), lang);
    }

    public static Button researchATechnology(SupportedLanguage lang) {
        return gray("acquireATech_deleteThisMessage", Msg.of("common.researchTechnology.button"), lang);
    }

    public static Button warfareBuildAtHome(SupportedLanguage lang) {
        return green("warfareBuild", Msg.of("common.buildHome.button"), lang);
    }

    public static Button warfareTeBuildAtHome(SupportedLanguage lang) {
        return green("warfareTeBuild", Msg.of("common.buildHome.button"), lang);
    }

    public static Button spendAndGainCommandTokens(SupportedLanguage lang) {
        return green("leadershipGenerateCCButtons", Msg.of("common.spendGainCommandTokens.button"), lang);
    }

    public static Button replenishCommodities(SupportedLanguage lang) {
        return gray("sc_refresh", Msg.of("common.replenishCommodities.button"), lang, MiscEmojis.comm);
    }

    public static Button drawOneAbility(SupportedLanguage lang) {
        return green("drawSingularNewSpliceCard_ability", Msg.of("common.draw1Ability.button"), lang);
    }

    public static Button drawOneUnitUpgrade(SupportedLanguage lang) {
        return green("drawSingularNewSpliceCard_units", Msg.of("common.draw1UnitUpgrade.button"), lang);
    }

    public static Button nonScDrawSecretObjective(SupportedLanguage lang) {
        return gray("non_sc_draw_so", Msg.of("common.drawSecretObjective.button"), lang, CardEmojis.SecretObjective);
    }

    public static Button scDrawSecretObjective(SupportedLanguage lang) {
        return gray("sc_draw_so", Msg.of("common.drawSecretObjective.button"), lang, CardEmojis.SecretObjective);
    }

    public static Button scDrawTwoActionCards(SupportedLanguage lang) {
        return gray("sc_ac_draw", Msg.of("common.draw2ActionCards.button"), lang, CardEmojis.ActionCard);
    }

    public static Button drawOneActionCardDelete(SupportedLanguage lang) {
        return green("draw_1_ACDelete", Msg.of("common.draw1ActionCard.button"), lang);
    }

    public static Button diploReadyTwoPlanets(SupportedLanguage lang) {
        return green("diploRefresh2", Msg.of("common.ready2Planets.button"), lang);
    }

    public static Button diploReadyPlanets(SupportedLanguage lang) {
        return green("diploRefresh2", Msg.of("common.readyPlanets.button"), lang);
    }

    public static Button useProductionBiomes(SupportedLanguage lang) {
        return blue(
                "useProductionBiomes",
                Msg.of("common.use.button").with("tech", Arg.model(ModelType.TECHNOLOGY, "pm")),
                lang,
                FactionEmojis.Hacan);
    }

    public static Button gainOneCommodity(SupportedLanguage lang) {
        return blue("gain_1_comms", Msg.of("common.gain1Commodity.button"), lang, MiscEmojis.comm);
    }

    public static Button flipAgenda(SupportedLanguage lang) {
        return blue("flip_agenda", Msg.of("common.flipAgenda.button"), lang);
    }

    public static Button eraseMyVote(SupportedLanguage lang) {
        return red("eraseMyVote", Msg.of("common.eraseMyVoteMeVote.button"), lang);
    }

    public static Button eraseMyRiders(SupportedLanguage lang) {
        return red("eraseMyRiders", Msg.of("common.eraseMyRiders.button"), lang);
    }

    public static Button dontRollAnything(SupportedLanguage lang) {
        return red("deleteButtons", Msg.of("common.dontRollAnything.button"), lang);
    }

    public static Button readyAComponent(SupportedLanguage lang) {
        return gray("anarchy2secondary", Msg.of("common.readyComponent.button"), lang);
    }

    public static Button factionEmbed(SupportedLanguage lang) {
        return green("factionEmbedRefresh", Msg.of("common.refreshFactionDisplay.button"), lang);
    }

    public static Button rgToggle(boolean isDisable, String buttonID, String buttonLabel, TI4Emoji emoji) {
        if (isDisable) return red(buttonID, "Disable " + buttonLabel, emoji);
        return green(buttonID, "Enable " + buttonLabel, emoji);
    }

    @Nullable
    private static String emojiText(@Nullable TI4Emoji emoji) {
        return emoji == null ? null : emoji.toString();
    }

    private static Button makeLocalizedButton(
            ButtonStyle style, String id, Msg label, SupportedLanguage lang, @Nullable String emoji) {
        String text = label.build(lang);
        return makeButton(style, id, text, emoji, "label key [" + label.key() + "] (" + lang.tag() + ")");
    }

    private static Button makeButton(ButtonStyle style, String id, String label, String emoji) {
        return makeButton(style, id, label, emoji, "label");
    }

    private static Button makeButton(ButtonStyle style, String id, String label, String emoji, String labelSource) {
        Emoji e = getEmoji(emoji);
        if (id == null || id.isBlank()) {
            BotLogger.error("Illegal button attempt", new Throwable("Illegal button attempt"));
            return null;
        }
        if (e == null && (label == null || label.isBlank())) {
            // BotLogger.log("Button sanitized: " + id);
            return Button.of(style, id, " ", null);
        }
        if (label != null && label.length() > 80 && label.contains("Mez Lo Orz Fei Zsha/Rep Lo Orz Qet")) {
            label = label.replace("Mez Lo Orz Fei Zsha/Rep Lo Orz Qet", "Mez Lo O.F.Z./Rep Lo O.Q.");
        }
        if (label != null && label.length() > 80) {
            BotLogger.info(
                    "Button [" + id + "] " + labelSource + " too long (" + label.length() + "), truncating: " + label);
            label = label.substring(0, 77) + "...";
        }
        return Button.of(style, id, label, e);
    }

    private static Emoji getEmoji(String emoji) {
        if (StringUtils.isBlank(emoji)) return null; // no need to error on null/blank
        try {
            return Emoji.fromFormatted(emoji);
        } catch (Exception e) {
            BotLogger.error("Failed to load emoji [" + emoji + "]", e);
        }
        return null;
    }

    public static List<ActionRow> paginateButtons(
            List<Button> mainButtons,
            List<Button> persistentButtons,
            int page,
            String pageButtonId,
            SupportedLanguage lang) {
        Page pagination = paginate(mainButtons, page);

        List<ActionRow> rows = new ArrayList<>(partitionIntoRows(pagination.items()));

        List<Button> navRow = buildPersistentAndNavigationButtonsRow(persistentButtons, pagination, pageButtonId, lang);
        if (!navRow.isEmpty()) {
            rows.add(ActionRow.of(navRow));
        }

        return rows;
    }

    private static Page paginate(List<Button> buttons, int page) {
        if (buttons.isEmpty()) return new Page(1, 0, List.of());

        int total = (int) Math.ceil((double) buttons.size() / PAGE_SIZE);
        int current = Math.clamp(page, 1, total);
        int from = (current - 1) * PAGE_SIZE;
        int to = Math.min(from + PAGE_SIZE, buttons.size());
        return new Page(current, total, buttons.subList(from, to));
    }

    private static List<ActionRow> partitionIntoRows(List<Button> buttons) {
        List<ActionRow> rows = new ArrayList<>();
        for (int i = 0; i < buttons.size(); i += 5) {
            rows.add(ActionRow.of(buttons.subList(i, Math.min(i + 5, buttons.size()))));
        }
        return rows;
    }

    private static List<Button> buildPersistentAndNavigationButtonsRow(
            List<Button> persistentButtons, Page page, String pageButtonId, SupportedLanguage lang) {
        List<Button> navRow = new ArrayList<>();

        if (persistentButtons != null) {
            persistentButtons.stream().limit(3).forEach(navRow::add);
        }

        if (page.isMultiPage()) {
            if (page.hasPrevious()) {
                navRow.add(gray(
                        pageButtonId + "_page" + (page.current() - 1), Msg.of("setup.navigation.prev"), lang, "⏪"));
            }
            if (page.hasNext()) {
                navRow.add(gray(
                        pageButtonId + "_page" + (page.current() + 1), Msg.of("setup.navigation.next"), lang, "⏩"));
            }
        }

        return navRow;
    }

    private record Page(int current, int total, List<Button> items) {
        boolean hasPrevious() {
            return current > 1;
        }

        boolean hasNext() {
            return current < total;
        }

        boolean isMultiPage() {
            return total > 1;
        }
    }
}
