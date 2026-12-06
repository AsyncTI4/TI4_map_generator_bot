package ti4.helpers;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;

@UtilityClass
class StrategyCardFollowMessages {

    static String render(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }

    static Msg notFollowing() {
        return Msg.of("scs.follow.notFollowing");
    }

    static Msg notFollowing(String card) {
        return Msg.of("scs.follow.notFollowingCard").with("card", card);
    }

    static Msg holdsCard(Player player) {
        return Msg.of("scs.follow.holdsCard").with("player", representation(player));
    }

    static Msg reactFailed() {
        return Msg.of("scs.follow.reactFailed");
    }

    static Msg diplomaticImmunity() {
        return Msg.of("scs.follow.diplomaticImmunity");
    }

    static Msg followToken(String key, String card) {
        return Msg.of(key).with("anyCard", card == null ? "yes" : "no").with("card", card == null ? "" : card);
    }

    static Msg noFollowToken() {
        return Msg.of("scs.followToken.noToken");
    }

    static Msg decidingLater(String card) {
        return Msg.of("scs.preDecline.decidingLater").with("card", card);
    }

    static Msg prePassing(String card) {
        return Msg.of("scs.preDecline.prePassing").with("card", card);
    }

    static Msg decideAgain() {
        return Msg.of("scs.preDecline.decideAgain");
    }

    static Button undoPreDecline(int sc, SupportedLanguage lang) {
        return Buttons.gray("getPreDeclineSCButtons_" + sc, Msg.of("scs.preDecline.undo.button"), lang);
    }

    static Button dontFollow(int sc, String card, SupportedLanguage lang) {
        return Buttons.red(
                "preDeclineSC_" + sc + "_yes",
                Msg.of("scs.preDecline.dontFollow.button").with("card", card),
                lang);
    }

    static Button decideLater(int sc, SupportedLanguage lang) {
        return Buttons.gray("preDeclineSC_" + sc + "_no", Msg.of("scs.preDecline.decideLater.button"), lang);
    }

    static Msg currentCommandTokens(Player player) {
        return Msg.of("scs.commandTokens.current")
                .with("player", unfogged(player))
                .with("tokens", Arg.raw(player.getCCRepresentation()));
    }

    static List<Button> gainCommandTokenButtons(String prefix, SupportedLanguage lang) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(prefix + "increase_tactic_cc", Msg.of("scs.commandTokens.gainTactic.button"), lang));
        buttons.add(Buttons.green(prefix + "increase_fleet_cc", Msg.of("scs.commandTokens.gainFleet.button"), lang));
        buttons.add(
                Buttons.green(prefix + "increase_strategy_cc", Msg.of("scs.commandTokens.gainStrategy.button"), lang));
        return buttons;
    }

    static Button resetCommandTokens(Player player, SupportedLanguage lang) {
        return Buttons.gray(player.factionButtonChecker() + "resetCCs", Msg.of("scs.commandTokens.reset.button"), lang);
    }

    static Msg choosePlanetsToExhaust(Player player) {
        return Msg.of("scs.leadership.choosePlanetsToExhaust").with("player", unfogged(player));
    }

    static Msg reinforcements(int commandTokens, int tradeGoods) {
        return Msg.of("scs.leadership.reinforcements")
                .with("tokens", Arg.count(commandTokens))
                .with("tradeGoods", Arg.count(tradeGoods));
    }

    static Msg choosePlanetsToReady(Player player) {
        return Msg.of("scs.diplomacy.choosePlanetsToReady").with("player", unfogged(player));
    }

    static Button doneReadying(Player player, SupportedLanguage lang) {
        return Buttons.red(
                player.factionButtonChecker() + "deleteButtons_diplomacy",
                Msg.of("scs.diplomacy.doneReadying.button"),
                lang);
    }

    static Msg peaceAccords(Player player) {
        return Msg.of("scs.diplomacy.peaceAccords").with("player", unfogged(player));
    }

    static Msg drewActionCards(boolean scheming) {
        return Msg.of(scheming ? "scs.politics.drewActionCardsScheming" : "scs.politics.drewActionCards");
    }

    static Msg autoneticMemory(Player player) {
        return Msg.of("scs.politics.autoneticMemory").with("emoji", Arg.raw(player.getFactionEmoji()));
    }

    static Button exhaustPlanets(SupportedLanguage lang) {
        return Buttons.red("nekroTechExhaust", Msg.of("scs.technology.exhaustPlanets.button"), lang);
    }

    static Msg exhaustPlanetsPrompt(Player player) {
        return Msg.of("scs.technology.exhaustPlanetsPrompt").with("player", representation(player));
    }

    static Msg notMecatolController() {
        return Msg.of("scs.imperial.notMecatolController");
    }

    static Msg drewSecret() {
        return Msg.of("scs.imperial.drewSecret");
    }

    static Msg drewSecondSecret() {
        return Msg.of("scs.imperial.drewSecondSecret");
    }

    static Msg secretQueued() {
        return Msg.of("scs.imperial.queued");
    }

    static Msg secretQueueWaitingOn(Player blocker) {
        return Msg.of("scs.imperial.queuedWaitingOn").with("player", unfogged(blocker));
    }

    static Msg secretQueueMustDiscard() {
        return Msg.of("scs.imperial.queuedMustDiscard");
    }

    static Msg blockingSecretQueue(Player blocker) {
        return Msg.of("scs.imperial.blockingQueue")
                .with("player", Arg.player(blocker, PlayerForm.REPRESENTATION_NO_PING));
    }

    static Msg replenished() {
        return Msg.of("scs.trade.replenished");
    }

    static Msg replenishedWithoutTrade(Player player) {
        return Msg.of("scs.trade.replenishedWithoutTrade")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING));
    }

    static Msg replenishingAndWashing() {
        return Msg.of("scs.trade.replenishingAndWashing");
    }

    static Msg tradeNotFound() {
        return Msg.of("scs.trade.notFound");
    }

    static Msg washMilitaryIndustrialComplex(Player player) {
        return Msg.of("scs.trade.washMilitaryIndustrialComplex").with("player", unfogged(player));
    }

    static Msg washWhileHoldingTrade(Player player) {
        return Msg.of("scs.trade.washWhileHoldingTrade").with("player", unfogged(player));
    }

    static Msg washWithoutTradeAgreement(Player player) {
        return Msg.of("scs.trade.washWithoutTradeAgreement").with("player", unfogged(player));
    }

    static Msg commoditiesWashedSome(Player holder, int count, Player washer) {
        return Msg.of("scs.trade.commoditiesWashedSome")
                .with("player", unfogged(holder))
                .with("count", String.valueOf(count))
                .with("washer", Arg.player(washer, PlayerForm.REPRESENTATION_NO_PING));
    }

    static Msg commoditiesWashed(Player holder, Player washer) {
        return Msg.of("scs.trade.commoditiesWashed")
                .with("player", unfogged(holder))
                .with("washer", Arg.raw(washer.getFactionEmojiOrColor()));
    }

    static Msg darkPactUndo(Player player) {
        return Msg.of("scs.trade.darkPactUndo").with("player", unfogged(player));
    }

    static Msg productionPromptConstruction(Player player, String spendable) {
        return Msg.of("scs.production.promptConstruction")
                .with("player", representation(player))
                .with("spendable", Arg.raw(spendable));
    }

    static Msg productionPrompt(Player player, String spendable) {
        return Msg.of("scs.production.prompt")
                .with("player", representation(player))
                .with("spendable", Arg.raw(spendable));
    }

    static Msg productionPromptUnits(Player player) {
        return Msg.of("scs.production.promptUnits").with("player", representation(player));
    }

    static Msg productionValue(int value) {
        return Msg.of("scs.production.value").with("value", String.valueOf(value));
    }

    static Msg oneSpaceDock() {
        return Msg.of("scs.production.oneSpaceDock");
    }

    static Msg cabalCommander() {
        return Msg.of("scs.production.cabalCommander");
    }

    static Msg prophecyOfIxth() {
        return Msg.of("scs.production.prophecy");
    }

    static Msg produceUnits() {
        return Msg.of("scs.production.produceUnits");
    }

    static Msg productionBiomes(Player player) {
        return Msg.of("scs.production.productionBiomes").with("player", representation(player));
    }

    static Msg chooseProductionSystem(Player player) {
        return Msg.of("scs.construction.chooseProductionSystem").with("player", representation(player));
    }

    static Msg constructionBuilding(Player player, String system) {
        return Msg.of("scs.construction.building")
                .with("faction", Arg.raw(player.getFactionEmoji()))
                .with("system", Arg.raw(system));
    }

    static Msg constructionChoosePlanet(Player player, String unitName) {
        return Msg.of("scs.construction.choosePlanet")
                .with("player", unfogged(player))
                .with("unit", unitName);
    }

    static Msg placesCommandToken() {
        return Msg.of("scs.construction.placesCommandToken");
    }

    static Msg noEligiblePlanet() {
        return Msg.of("scs.construction.noEligiblePlanet");
    }

    static Msg unknownUnit() {
        return Msg.of("scs.construction.unknownUnit");
    }

    static Msg warfareNoHomeSystem(Player player) {
        return Msg.of("scs.warfare.noHomeSystem").with("player", representation(player));
    }

    private static Arg.Value representation(Player player) {
        return Arg.player(player, PlayerForm.REPRESENTATION);
    }

    private static Arg.Value unfogged(Player player) {
        return Arg.player(player, PlayerForm.UNFOGGED);
    }
}
