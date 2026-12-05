package ti4.service.strategycard;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.service.emoji.TI4Emoji;

@UtilityClass
class StrategyCardPlayMessages {

    static Msg alreadyPlayed(String card) {
        return Msg.of("scs.play.alreadyPlayed").with("card", card);
    }

    static Msg header(String cardEmojiWord, StrategyCardPlayKind kind, Player player, boolean fogOfWar) {
        Msg msg = fogOfWar
                ? Msg.of("scs.play.header.fog")
                : Msg.of("scs.play.header").with("player", Arg.player(player, PlayerForm.REPRESENTATION));
        return msg.with("cardEmojiWord", Arg.raw(cardEmojiWord)).with("kind", kind.selector());
    }

    static Msg chooseWithButtons() {
        return Msg.of("scs.play.chooseWithButtons");
    }

    static Msg chooseWithButtons(String pings) {
        return Msg.of("scs.play.chooseWithButtons.ping").with("pings", Arg.raw(pings));
    }

    static Msg groupOverview(String card, Player player) {
        return Msg.of("scs.play.groupOverview")
                .with("card", card)
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING));
    }

    static Msg buttonsWorkInThread() {
        return Msg.of("scs.play.buttonsWorkInThread");
    }

    static Msg fogPlayed(String reactionEmoji) {
        return Msg.of("scs.play.fogPlayed").with("reaction", Arg.raw(reactionEmoji));
    }

    static Msg secondaryOrderHeader() {
        return Msg.of("scs.play.secondaryOrderHeader");
    }

    static Msg endTurnOrAnotherAction() {
        return Msg.of("scs.play.endTurnOrAnotherAction");
    }

    static Msg privateFollowOffer(Player player, String card) {
        return Msg.of("scs.play.privateFollowOffer")
                .with("player", unfogged(player))
                .with("card", card);
    }

    static Msg noQueueingForWinnuHero() {
        return Msg.of("scs.play.noQueueingForWinnuHero");
    }

    static Msg coupEndTurnPrompt(String card) {
        return Msg.of("scs.play.coup.endTurnPrompt").with("card", card);
    }

    static Msg coupNotice(Player player, String card) {
        return Msg.of("scs.play.coup.notice")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("card", card);
    }

    static Msg autoNoFollowNoStrategyTokens(String card) {
        return Msg.of("scs.autoNoFollow.noStrategyTokens").with("card", card);
    }

    static Msg autoNoFollowNoHomeSpaceDock(String card) {
        return Msg.of("scs.autoNoFollow.noHomeSpaceDock").with("card", card);
    }

    static Msg autoNoFollowAllSecretsScored(String card, int scoredSecrets) {
        return Msg.of("scs.autoNoFollow.allSecretsScored")
                .with("card", card)
                .with("count", String.valueOf(scoredSecrets));
    }

    static Msg autoNoFollowPreDeclined(String card) {
        return Msg.of("scs.autoNoFollow.preDeclined").with("card", card);
    }

    static Msg followWithEmelpar(Player player, String card, String relicName) {
        return Msg.of("scs.followWith.emelpar")
                .with("player", unfogged(player))
                .with("card", card)
                .with("relic", relicName);
    }

    static Msg followWithMahactAgent(Player player, String card, boolean cleverClever, boolean withYssaril) {
        return Msg.of("scs.followWith.mahactAgent")
                .with("player", unfogged(player))
                .with("card", card)
                .with("cleverClever", yesNo(cleverClever))
                .with("withYssaril", yesNo(withYssaril));
    }

    static Msg followWithAcquiescence(Player player) {
        return Msg.of("scs.followWith.acquiescence").with("player", unfogged(player));
    }

    static Msg ministerOfSciences(Player player) {
        return Msg.of("scs.followWith.ministerOfSciences")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    static Msg followSummaryHeader() {
        return Msg.of("scs.followSummary.header");
    }

    static Msg followSummaryPlayedTheCard(String representation) {
        return Msg.of("scs.followSummary.playedTheCard").with("player", Arg.raw(representation));
    }

    static Msg politicsChooseSpeaker(Player player, TI4Emoji speakerEmoji) {
        return Msg.of("scs.politics.chooseSpeaker")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("speakerEmoji", Arg.emoji(speakerEmoji));
    }

    static Msg executiveSanctionsReminder() {
        return Msg.of("scs.politics.executiveSanctions");
    }

    static Msg politicsDrawAgendas(Player player) {
        return Msg.of("scs.politics.drawAgendas").with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    static Msg tradeForceReplenish(Player player) {
        return Msg.of("scs.trade.forceReplenish").with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    static Msg tradeOwnAgreementElsewhere(Player player) {
        return Msg.of("scs.trade.ownAgreementElsewhere").with("player", unfogged(player));
    }

    static Msg tradeHoldAgreement(Player holder, String agreementColor, boolean holderIsTradePlayer) {
        String key = holderIsTradePlayer ? "scs.trade.holdAgreement.tradeHolder" : "scs.trade.holdAgreement.other";
        return Msg.of(key).with("player", unfogged(holder)).with("color", agreementColor);
    }

    static Msg tradeGuildShips() {
        return Msg.of("scs.trade.guildShips");
    }

    static Msg tradeConvoys() {
        return Msg.of("scs.trade.tradeConvoys");
    }

    static Msg tradeAgeOfCommerce() {
        return Msg.of("scs.trade.ageOfCommerce");
    }

    static Msg tradeNeighborsHeader() {
        return Msg.of("scs.trade.neighborsHeader");
    }

    static Msg tradeNotNeighborsHeader() {
        return Msg.of("scs.trade.notNeighborsHeader");
    }

    static Msg tradeNeighborsWithAll() {
        return Msg.of("scs.trade.neighborsWithAll");
    }

    static Msg tradeNeighborsWithNone() {
        return Msg.of("scs.trade.neighborsWithNone");
    }

    static Msg tradeSpaceStation(String factionEmojis) {
        return Msg.of("scs.trade.spaceStation").with("factions", Arg.raw(factionEmojis));
    }

    static Msg twilightsFallWarfareNote(String gamePing) {
        return Msg.of("scs.twilightsFall.warfareNote").with("gamePing", Arg.raw(gamePing));
    }

    static Button followButton(int sc, SupportedLanguage lang) {
        return Buttons.green("sc_follow_" + sc, Msg.of("scs.follow.spendToken.button"), lang);
    }

    static Button tradeFollowButton(SupportedLanguage lang) {
        return Buttons.green("sc_trade_follow", Msg.of("scs.follow.spendToken.button"), lang);
    }

    static Button noFollowButtonBlue(int sc, SupportedLanguage lang) {
        return Buttons.blue("sc_no_follow_" + sc, Msg.of("scs.follow.notFollowing.button"), lang);
    }

    static Button noFollowButtonRed(int sc, SupportedLanguage lang) {
        return Buttons.red("sc_no_follow_" + sc, Msg.of("scs.follow.notFollowing.button"), lang);
    }

    private static Arg.Value unfogged(Player player) {
        return Arg.player(player, PlayerForm.UNFOGGED);
    }

    private static String yesNo(boolean value) {
        return value ? "yes" : "no";
    }
}
