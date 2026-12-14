package ti4.cron;

import lombok.experimental.UtilityClass;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;

@UtilityClass
class CronMessages {

    static final int ROTATING_PING_COUNT = 42;

    static Msg turnPing(Player player, int pingNumber) {
        String key =
                pingNumber > ROTATING_PING_COUNT ? "cron.autoping.ping.overflow" : "cron.autoping.ping." + pingNumber;
        return Msg.of(key).with("player", unfogged(player));
    }

    static Msg quickNudge(Player player) {
        return Msg.of("cron.autoping.quickNudge").with("player", unfogged(player));
    }

    static Msg gaveUp() {
        return Msg.of("cron.autoping.gaveUp");
    }

    static Msg fogPinged(int pingNumber) {
        return Msg.of("cron.autoping.fogPinged").with("pingNumber", String.valueOf(pingNumber));
    }

    static Msg combatReminder(Player player) {
        return Msg.of("cron.autoping.combat").with("player", unfogged(player));
    }

    static Msg disablePingOffer(Player player) {
        return Msg.of("cron.autoping.disableOffer")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING));
    }

    static Msg disablePingButton() {
        return Msg.of("cron.autoping.disableOffer.disable.button");
    }

    static Msg deleteTheseButtons() {
        return Msg.of("cron.autoping.disableOffer.delete.button");
    }

    static Msg replacementReminder(String gamePing) {
        return Msg.of("cron.autoping.replacement").with("gamePing", Arg.raw(gamePing));
    }

    static Msg scorePublicReminder(Player player) {
        return Msg.of("cron.autoping.scoring.public").with("player", unfogged(player));
    }

    static Msg scoreSecretReminder(Player player) {
        return Msg.of("cron.autoping.scoring.secret").with("player", unfogged(player));
    }

    static Msg scorePublicGroupReminder(String playerPings) {
        return Msg.of("cron.autoping.scoring.publicGroup").with("players", Arg.raw(playerPings));
    }

    static Msg scoreSecretGroupReminder(String playerPings) {
        return Msg.of("cron.autoping.scoring.secretGroup").with("players", Arg.raw(playerPings));
    }

    static Msg allocateTokensGroupReminder(String playerPings) {
        return Msg.of("cron.autoping.homework.group").with("players", Arg.raw(playerPings));
    }

    static Msg homeworkWaitingOn(String playerNames) {
        return Msg.of("cron.autoping.homework.gmWaitingOn").with("players", Arg.raw(playerNames));
    }

    static Msg readyForNextPhaseReminder(Player player, boolean agendaNext) {
        String key = agendaNext ? "cron.autoping.homework.readyForAgenda" : "cron.autoping.homework.readyForStrategy";
        return Msg.of(key).with("player", unfogged(player));
    }

    static Msg drawActionCardsReminder(Player player) {
        return Msg.of("cron.autoping.homework.drawActionCards").with("player", unfogged(player));
    }

    static Msg whensReminder(Player player) {
        return Msg.of("cron.autoping.agenda.whens").with("player", unfogged(player));
    }

    static Msg playWhenButton() {
        return Msg.of("cron.autoping.agenda.whens.play.button");
    }

    static Msg aftersReminder(Player player) {
        return Msg.of("cron.autoping.agenda.afters").with("player", unfogged(player));
    }

    static Msg playAfterButton() {
        return Msg.of("cron.autoping.agenda.afters.play.button");
    }

    static Msg voteReminder(Player player) {
        return Msg.of("cron.autoping.agenda.vote").with("player", unfogged(player));
    }

    static Msg strategyCardHalfTime(Player player, String strategyCardName) {
        return Msg.of("cron.fastScFollow.halfTime")
                .with("player", unfogged(player))
                .with("strategyCard", Arg.raw(strategyCardName));
    }

    static Msg strategyCardMessageLink(String jumpLink) {
        return Msg.of("cron.fastScFollow.messageLink").with("link", Arg.raw(jumpLink));
    }

    static Msg markedNotFollowing(Player player, String strategyCardName) {
        return Msg.of("cron.fastScFollow.markedNotFollowing")
                .with("player", unfogged(player))
                .with("strategyCard", Arg.raw(strategyCardName));
    }

    static Msg techSummaryHeader(int round) {
        return Msg.of("cron.techSummary.header").with("round", String.valueOf(round));
    }

    static Msg techSummaryResearchAgreement() {
        return Msg.of("cron.techSummary.researchAgreement");
    }

    static Msg techSummaryNoTechnology() {
        return Msg.of("cron.techSummary.noTechnology");
    }

    private static Arg.Value unfogged(Player player) {
        return Arg.player(player, PlayerForm.UNFOGGED);
    }
}
